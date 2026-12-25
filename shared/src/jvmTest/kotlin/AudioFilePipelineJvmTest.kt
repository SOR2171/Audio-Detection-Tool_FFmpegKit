package com.github.sor2171.audiodetectiontool

import com.github.sor2171.audiodetectiontool.core.entity.NoteNameStyle
import com.github.sor2171.audiodetectiontool.core.entity.TempFileDeletionPolicy
import com.github.sor2171.audiodetectiontool.core.service.AudioFileAnalyzer
import com.github.sor2171.audiodetectiontool.core.service.TempFileManager
import com.github.sor2171.audiodetectiontool.core.service.decodeAudioFile
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AudioFilePipelineJvmTest {

    private val wavFile = File("D:\\Media\\Music\\CloudMusic\\ZUN.wav")
    private val flacFile = File("D:\\Media\\Music\\CloudMusic\\ZUN.flac")

    @Test
    fun testDecodeRealWavDirectlyWithKodio() = runBlocking {
        if (!wavFile.isFile) return@runBlocking
        TempFileManager.clearAllTempFiles()

        val result = decodeAudioFile(
            fileName = wavFile.name,
            fileBytes = wavFile.readBytes(),
            deletionPolicy = TempFileDeletionPolicy.ManualOnly
        )
        assertTrue(result.isSuccess, "Decoding ZUN.wav should succeed: ${result.exceptionOrNull()}")
        val audio = result.getOrThrow()

        assertTrue(audio.durationSec > 1f, "Duration should be > 1s, got ${audio.durationSec}")
        assertTrue(audio.samples.isNotEmpty(), "PCM samples should be non-empty")
        assertTrue(audio.waveformPeaks.isNotEmpty(), "Waveform peaks should be non-empty")
        assertNull(
            audio.tempFilePath,
            "Native WAV parsed directly by Kodio should not create a temp file"
        )
        assertEquals(
            0,
            TempFileManager.listTempFiles().size,
            "No managed temp file expected for native WAV"
        )

        val spectrogram =
            AudioFileAnalyzer.computeSpectrogram(audio, a4Frequency = 440f, maxColumns = 120)
        assertTrue(spectrogram.isNotEmpty(), "Spectrogram columns should be non-empty")
        assertEquals(
            88,
            spectrogram.first().size,
            "Each spectrogram column should have 88 piano keys"
        )

        val segment = AudioFileAnalyzer.analyzeSegment(
            audio = audio,
            startSec = 1f,
            endSec = minOf(5f, audio.durationSec),
            a4Frequency = 440f,
            noteStyle = NoteNameStyle.Scientific
        )
        assertTrue(segment.peakDb > -80f, "Peak dB should reflect real audio signal")
        println(
            "ZUN.wav decoded via Kodio: codec=${audio.codecName}, " +
                    "sr=${audio.originalSampleRate}, ch=${audio.channels}, " +
                    "dur=${AudioFileAnalyzer.formatTime(audio.durationSec)}, " +
                    "rms=${segment.rmsDb}dB, peak=${segment.peakDb}dB, " +
                    "pitch=${segment.noteName}(${segment.dominantFrequencyHz}Hz)"
        )
    }

    @Test
    fun testDecodeRealFlacViaFfmpegToKodioAndTempFileLifecycle() = runBlocking {
        if (!flacFile.isFile) return@runBlocking
        TempFileManager.clearAllTempFiles()

        // 1. AutoAfterParse: temp file should be cleaned up automatically
        val autoResult = decodeAudioFile(
            fileName = flacFile.name,
            fileBytes = flacFile.readBytes(),
            deletionPolicy = TempFileDeletionPolicy.AutoAfterParse
        )
        assertTrue(
            autoResult.isSuccess,
            "Decoding ZUN.flac (AutoAfterParse) should succeed: ${autoResult.exceptionOrNull()}"
        )
        val autoAudio = autoResult.getOrThrow()
        assertTrue(autoAudio.durationSec > 1f, "FLAC duration should be > 1s")
        assertNull(autoAudio.tempFilePath, "AutoAfterParse should not retain tempFilePath")
        assertEquals(
            0,
            TempFileManager.listTempFiles().size,
            "AutoAfterParse should leave 0 temp files"
        )

        // 2. ManualOnly: temp file should be retained, listed, and manually deletable
        val manualResult = decodeAudioFile(
            fileName = flacFile.name,
            fileBytes = flacFile.readBytes(),
            deletionPolicy = TempFileDeletionPolicy.ManualOnly
        )
        assertTrue(
            manualResult.isSuccess,
            "Decoding ZUN.flac (ManualOnly) should succeed: ${manualResult.exceptionOrNull()}"
        )
        val manualAudio = manualResult.getOrThrow()
        assertNotNull(manualAudio.tempFilePath, "ManualOnly should retain tempFilePath")
        val tempFiles = TempFileManager.listTempFiles()
        assertEquals(1, tempFiles.size, "ManualOnly should retain 1 managed temp file")
        println(
            "ZUN.flac transcoded temp file: ${tempFiles.first().name} (${tempFiles.first().sizeBytes / 1024} KB), dur=${
                AudioFileAnalyzer.formatTime(
                    manualAudio.durationSec
                )
            }"
        )

        val cleared = TempFileManager.clearAllTempFiles()
        assertEquals(1, cleared, "Manual clearAllTempFiles should remove the 1 temp file")
        assertEquals(
            0,
            TempFileManager.listTempFiles().size,
            "Temp directory should be empty after clear"
        )
    }
}
