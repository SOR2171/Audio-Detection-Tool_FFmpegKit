package com.github.sor2171.audiodetectiontool.core.service

import com.github.sor2171.audiodetectiontool.core.entity.LoadedAudioFile
import com.github.sor2171.audiodetectiontool.core.utils.Const.WAVEFORM_PEAK_COUNT
import io.github.sor2171.kaudioanalyser.entity.FileLoudnessReport
import io.github.sor2171.kaudioanalyser.entity.NoteData as KaNoteData
import io.github.sor2171.kaudioanalyser.entity.NoteNameStyle
import io.github.sor2171.kaudioanalyser.entity.PianoSpectrogramWindow
import io.github.sor2171.kaudioanalyser.entity.SegmentAnalysisResult
import io.github.sor2171.kaudioanalyser.service.AudioSegmentAnalyzer
import io.github.sor2171.kaudioanalyser.service.LoudnessAnalyzer
import kotlin.math.roundToInt

/**
 * Application-layer facade over [AudioSegmentAnalyzer] and [LoudnessAnalyzer] (from
 * `third_party/KaudioAnalyser`) for [LoadedAudioFile] instances, plus timeline time
 * formatting/parsing helpers.
 */
object AudioFileAnalyzer {

    fun buildWaveformPeaks(samples: FloatArray, peakCount: Int = WAVEFORM_PEAK_COUNT): FloatArray =
        AudioSegmentAnalyzer.buildWaveformPeaks(samples, peakCount)

    fun analyzeSegment(
        audio: LoadedAudioFile,
        startSec: Float,
        endSec: Float,
        a4Frequency: Float,
        noteStyle: NoteNameStyle,
        spectrumBandCount: Int = 48
    ): SegmentAnalysisResult = AudioSegmentAnalyzer.analyzeSegment(
        samples = audio.samples,
        sampleRate = audio.analysisSampleRate,
        startSec = startSec,
        endSec = endSec,
        a4Frequency = a4Frequency,
        noteStyle = noteStyle,
        spectrumBandCount = spectrumBandCount
    )

    fun computeSpectrogram(
        audio: LoadedAudioFile,
        a4Frequency: Float,
        bufferSize: Int = 2048,
        maxColumns: Int = 240
    ): List<FloatArray> = AudioSegmentAnalyzer.computePianoSpectrogram(
        samples = audio.samples,
        sampleRate = audio.analysisSampleRate,
        a4Frequency = a4Frequency,
        bufferSize = bufferSize,
        maxColumns = maxColumns
    )

    fun computeSpectrogramRange(
        audio: LoadedAudioFile,
        startSec: Float,
        endSec: Float,
        a4Frequency: Float,
        bufferSize: Int = 2048,
        maxColumns: Int = 480
    ): PianoSpectrogramWindow = AudioSegmentAnalyzer.computePianoSpectrogramRange(
        samples = audio.samples,
        sampleRate = audio.analysisSampleRate,
        startSec = startSec,
        endSec = endSec,
        a4Frequency = a4Frequency,
        bufferSize = bufferSize,
        maxColumns = maxColumns
    )

    fun detectPitchFromSpectrogram(
        window: PianoSpectrogramWindow,
        timeSec: Float,
        a4Frequency: Float,
        noteStyle: NoteNameStyle
    ): KaNoteData = AudioSegmentAnalyzer.detectPitchFromSpectrogram(
        window = window,
        timeSec = timeSec,
        a4Frequency = a4Frequency,
        noteStyle = noteStyle
    )

    fun analyzeLoudness(
        audio: LoadedAudioFile,
        startSec: Float = 0f,
        endSec: Float = audio.durationSec,
        maxTimelinePoints: Int = 600
    ): FileLoudnessReport = LoudnessAnalyzer.analyze(
        channels = audio.channelSamples,
        sampleRate = audio.channelSampleRate,
        startSec = startSec,
        endSec = endSec,
        maxTimelinePoints = maxTimelinePoints
    )

    fun formatTime(seconds: Float): String {
        val clamped = seconds.coerceAtLeast(0f)
        val totalTenths = (clamped * 10f).roundToInt()
        val tenths = totalTenths % 10
        val totalSecs = totalTenths / 10
        val mins = totalSecs / 60
        val secs = totalSecs % 60
        val minStr = mins.toString().padStart(2, '0')
        val secStr = secs.toString().padStart(2, '0')
        return "$minStr:$secStr.$tenths"
    }

    /**
     * Parses time input in formats:
     * - "mm:ss.S" / "mm:ss" (e.g. "01:23.5", "00:10")
     * - "hh:mm:ss.S"
     * - raw seconds (e.g. "12.5", "5")
     */
    fun parseTime(input: String): Float? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split(":")
        return when (parts.size) {
            1 -> parts[0].toFloatOrNull()?.takeIf { it >= 0f }
            2 -> {
                val mins = parts[0].toIntOrNull()?.takeIf { it >= 0 } ?: return null
                val secs = parts[1].toFloatOrNull()?.takeIf { it in 0f..<60f } ?: return null
                mins * 60f + secs
            }
            3 -> {
                val hours = parts[0].toIntOrNull()?.takeIf { it >= 0 } ?: return null
                val mins = parts[1].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
                val secs = parts[2].toFloatOrNull()?.takeIf { it in 0f..<60f } ?: return null
                hours * 3600f + mins * 60f + secs
            }
            else -> null
        }
    }
}
