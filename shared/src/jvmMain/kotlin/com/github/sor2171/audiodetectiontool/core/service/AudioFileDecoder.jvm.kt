package com.github.sor2171.audiodetectiontool.core.service

import com.github.sor2171.audiodetectiontool.core.entity.LoadedAudioFile
import com.github.sor2171.audiodetectiontool.core.entity.TempFileDeletionPolicy
import com.github.sor2171.audiodetectiontool.core.utils.Const.ANALYSIS_SAMPLE_RATE
import com.github.sor2171.audiodetectiontool.core.utils.FFmpegRunner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import space.kodio.core.io.files.AudioFileFormat
import space.kodio.core.io.files.AudioFileReader
import java.io.File

actual suspend fun decodeAudioFile(
    fileName: String,
    fileBytes: ByteArray,
    deletionPolicy: TempFileDeletionPolicy
): Result<LoadedAudioFile> = withContext(Dispatchers.IO) {
    runCatching {
        // 1. Try native Kodio 0.3.0 decoding first (WAV, MP3, AU, AIFF) — zero transcoding, zero temp file.
        val nativeFormat = AudioFileFormat.detect(fileBytes)
        if (nativeFormat != null) {
            val nativeResult = runCatching {
                val recording = AudioFileReader.read(fileBytes, fileName)
                audioRecordingToLoadedAudioFile(
                    fileName = fileName,
                    recording = recording,
                    codecName = nativeFormat.extension.uppercase()
                )
            }
            if (nativeResult.isSuccess) {
                if (deletionPolicy == TempFileDeletionPolicy.AutoOnSwitch) {
                    TempFileManager.clearAllTempFiles()
                }
                return@runCatching nativeResult.getOrThrow()
            }
        }

        // 2. Transcode via FFmpeg into the smallest format supported by Kodio 0.3.0.
        if (deletionPolicy == TempFileDeletionPolicy.AutoOnSwitch) {
            TempFileManager.clearAllTempFiles()
        }

        val ext = fileName.substringAfterLast('.', "")
            .filter { it.isLetterOrDigit() }
            .take(8)
            .let { if (it.isNotEmpty()) ".$it" else ".bin" }

        val inputFile = File.createTempFile("adt_in_", ext)
        var transcodedFile: File? = null
        try {
            inputFile.writeBytes(fileBytes)

            val probeJson = FFmpegRunner.ffprobe(
                "-v", "quiet",
                "-print_format", "json",
                "-show_streams",
                "-select_streams", "a:0",
                "\"${inputFile.absolutePath}\""
            ).orEmpty()

            val codecName = Regex("\"codec_name\"\\s*:\\s*\"([^\"]+)\"")
                .find(probeJson)?.groupValues?.get(1)?.uppercase()
                ?: ext.removePrefix(".").uppercase()
            val originalSampleRate = Regex("\"sample_rate\"\\s*:\\s*\"?(\\d+)\"?")
                .find(probeJson)?.groupValues?.get(1)?.toIntOrNull()
                ?: ANALYSIS_SAMPLE_RATE
            val channels = Regex("\"channels\"\\s*:\\s*(\\d+)")
                .find(probeJson)?.groupValues?.get(1)?.toIntOrNull()
                ?: 1

            // Smallest high-quality fallback chain supported by Kodio 0.3.0 (preserves original stereo & sample rate):
            // MP3 (libmp3lame VBR -q:a 2, transparent quality) -> AU 16-bit PCM -> WAV 16-bit PCM.
            val attempts = listOf(
                TranscodeAttempt(
                    extension = "mp3",
                    args = arrayOf(
                        "-y", "-i", "\"${inputFile.absolutePath}\"",
                        "-vn", "-c:a", "libmp3lame", "-q:a", "2"
                    )
                ),
                TranscodeAttempt(
                    extension = "au",
                    args = arrayOf(
                        "-y", "-i", "\"${inputFile.absolutePath}\"",
                        "-vn", "-c:a", "pcm_s16be", "-f", "au"
                    )
                ),
                TranscodeAttempt(
                    extension = "wav",
                    args = arrayOf(
                        "-y", "-i", "\"${inputFile.absolutePath}\"",
                        "-vn", "-c:a", "pcm_s16le", "-f", "wav"
                    )
                )
            )

            var lastError: Throwable? = null
            for (attempt in attempts) {
                val candidateFile = createManagedTempFile(fileName, attempt.extension)
                val output = FFmpegRunner.executeWithOutput(*attempt.args, "\"${candidateFile.absolutePath}\"")
                if (output != null && candidateFile.isFile && candidateFile.length() > 0L) {
                    val decoded = runCatching {
                        val recording = AudioFileReader.read(candidateFile.readBytes(), candidateFile.name)
                        transcodedFile = candidateFile
                        val retainedPath = if (deletionPolicy == TempFileDeletionPolicy.AutoAfterParse) {
                            null
                        } else {
                            candidateFile.absolutePath
                        }
                        audioRecordingToLoadedAudioFile(
                            fileName = fileName,
                            recording = recording,
                            codecName = codecName,
                            originalSampleRate = originalSampleRate,
                            originalChannels = channels,
                            tempFilePath = retainedPath
                        )
                    }
                    if (decoded.isSuccess) {
                        return@runCatching decoded.getOrThrow()
                    }
                    lastError = decoded.exceptionOrNull()
                }
                candidateFile.delete()
            }

            throw IllegalStateException(
                "FFmpeg/Kodio failed to decode $fileName",
                lastError
            )
        } finally {
            inputFile.delete()
            if (deletionPolicy == TempFileDeletionPolicy.AutoAfterParse) {
                transcodedFile?.delete()
            }
        }
    }
}

private class TranscodeAttempt(
    val extension: String,
    val args: Array<String>
)
