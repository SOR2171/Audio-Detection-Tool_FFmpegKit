package com.github.sor2171.audiodetectiontool

import com.github.sor2171.audiodetectiontool.core.entity.TempFileDeletionPolicy
import com.github.sor2171.audiodetectiontool.core.service.AudioFileAnalyzer
import com.github.sor2171.audiodetectiontool.core.service.decodeAudioFile
import com.github.sor2171.audiodetectiontool.core.utils.FFmpegRunner
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AudioLoudnessJvmTest {

    private fun writeStereoWav(file: File, sampleRate: Int, left: FloatArray, right: FloatArray) {
        val frames = minOf(left.size, right.size)
        val dataSize = frames * 2 * 2 // stereo 16-bit PCM
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)

        buffer.put("RIFF".toByteArray())
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray())
        buffer.put("fmt ".toByteArray())
        buffer.putInt(16) // PCM chunk size
        buffer.putShort(1) // PCM format
        buffer.putShort(2) // stereo
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 4) // byte rate
        buffer.putShort(4) // block align
        buffer.putShort(16) // bits per sample
        buffer.put("data".toByteArray())
        buffer.putInt(dataSize)

        for (i in 0 until frames) {
            val l = (left[i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
            val r = (right[i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
            buffer.putShort(l)
            buffer.putShort(r)
        }
        file.writeBytes(buffer.array())
    }

    @Test
    fun testCrossValidateStereoLoudnessWithFfmpegEbur128() = runBlocking {
        val sr = 48000
        // 2s silence + 4s stereo 1kHz @ -20 dBFS peak + 4s stereo 1kHz @ -10 dBFS peak
        val ampQuiet = 10.0.pow(-20.0 / 20.0)
        val ampLoud = 10.0.pow(-10.0 / 20.0)

        val totalFrames = sr * 10
        val left = FloatArray(totalFrames)
        val right = FloatArray(totalFrames)
        val omega = 2.0 * PI * 1000.0 / sr

        for (i in (sr * 2) until (sr * 6)) {
            val s = (ampQuiet * sin(omega * i)).toFloat()
            left[i] = s
            right[i] = s
        }
        for (i in (sr * 6) until (sr * 10)) {
            val s = (ampLoud * sin(omega * i)).toFloat()
            left[i] = s
            right[i] = s
        }

        val tempWav = File.createTempFile("adt_loudness_ref_", ".wav")
        try {
            writeStereoWav(tempWav, sr, left, right)

            // 1. Decode via full ADT pipeline (Kodio 0.3.0 + extractChannelSamples) and analyze loudness
            val decoded = decodeAudioFile(
                fileName = tempWav.name,
                fileBytes = tempWav.readBytes(),
                deletionPolicy = TempFileDeletionPolicy.AutoOnSwitch
            )
            assertTrue(decoded.isSuccess, "decodeAudioFile failed: ${decoded.exceptionOrNull()}")
            val report = AudioFileAnalyzer.analyzeLoudness(decoded.getOrThrow())
            val summary = report.summary

            // 2. Cross-validate with FFmpeg ebur128 filter
            val ffmpegOut = FFmpegRunner.executeWithOutput(
                "-i", "\"${tempWav.absolutePath}\"",
                "-af", "ebur128=peak=true",
                "-f", "null", "-"
            )
            assertNotNull(ffmpegOut, "FFmpeg ebur128 output should not be null")

            val summaryBlock = ffmpegOut.substringAfterLast("Summary:", "")
            assertTrue(summaryBlock.isNotEmpty(), "FFmpeg ebur128 Summary not found in output:\n${ffmpegOut.takeLast(800)}")

            val iMatch = Regex("""I:\s*([+-]?\d+(?:\.\d+)?)\s*LUFS""").find(summaryBlock)
            val lraMatch = Regex("""LRA:\s*([+-]?\d+(?:\.\d+)?)\s*LU""").find(summaryBlock)
            val peakMatch = Regex("""Peak:\s*([+-]?\d+(?:\.\d+)?)\s*dBFS""").find(summaryBlock)

            val ffmpegI = iMatch?.groupValues?.get(1)?.toFloatOrNull()
            val ffmpegLra = lraMatch?.groupValues?.get(1)?.toFloatOrNull()
            val ffmpegTp = peakMatch?.groupValues?.get(1)?.toFloatOrNull()

            assertNotNull(ffmpegI, "Could not parse FFmpeg I: from:\n$summaryBlock")
            assertNotNull(ffmpegLra, "Could not parse FFmpeg LRA: from:\n$summaryBlock")
            assertNotNull(ffmpegTp, "Could not parse FFmpeg Peak: from:\n$summaryBlock")

            println(
                "Cross-check vs FFmpeg ebur128 | " +
                    "I: ours=${summary.integratedLufs} vs ffmpeg=$ffmpegI | " +
                    "LRA: ours=${summary.loudnessRangeLu} vs ffmpeg=$ffmpegLra | " +
                    "TP: ours=${summary.maxTruePeakDbTp} vs ffmpeg=$ffmpegTp | " +
                    "RMS=${summary.rmsDb}, LAeq=${summary.aWeightedLeqDb}, LCeq=${summary.cWeightedLeqDb}, LZeq=${summary.zWeightedLeqDb}, Crest=${summary.crestFactorDb}"
            )

            assertTrue(
                abs(summary.integratedLufs - ffmpegI) <= 0.35f,
                "Integrated LUFS mismatch: ours=${summary.integratedLufs}, ffmpeg=$ffmpegI"
            )
            assertTrue(
                abs(summary.loudnessRangeLu - ffmpegLra) <= 0.6f,
                "LRA mismatch: ours=${summary.loudnessRangeLu}, ffmpeg=$ffmpegLra"
            )
            assertTrue(
                abs(summary.maxTruePeakDbTp - ffmpegTp) <= 0.35f,
                "True Peak mismatch: ours=${summary.maxTruePeakDbTp}, ffmpeg=$ffmpegTp"
            )
            assertTrue(summary.aWeightedLeqDb > -30f && summary.aWeightedLeqDb < 0f)
            assertTrue(summary.cWeightedLeqDb > -30f && summary.cWeightedLeqDb < 0f)
            assertTrue(summary.zWeightedLeqDb > -30f && summary.zWeightedLeqDb < 0f)
            assertTrue(summary.crestFactorDb > 0f)
        } finally {
            tempWav.delete()
        }
    }
}
