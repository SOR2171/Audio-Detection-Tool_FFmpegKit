package com.github.sor2171.audiodetectiontool.core.entity

import space.kodio.core.AudioRecording

data class LoadedAudioFile(
    val fileName: String,
    val durationSec: Float,
    val originalSampleRate: Int,
    val channels: Int,
    val codecName: String,
    val analysisSampleRate: Int,
    val samples: FloatArray,
    val waveformPeaks: FloatArray,
    val channelSampleRate: Int = analysisSampleRate,
    val channelSamples: Array<FloatArray> = arrayOf(samples),
    val tempFilePath: String? = null,
    val playbackRecording: AudioRecording? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as LoadedAudioFile

        if (durationSec != other.durationSec) return false
        if (originalSampleRate != other.originalSampleRate) return false
        if (channels != other.channels) return false
        if (analysisSampleRate != other.analysisSampleRate) return false
        if (channelSampleRate != other.channelSampleRate) return false
        if (fileName != other.fileName) return false
        if (codecName != other.codecName) return false
        if (!samples.contentEquals(other.samples)) return false
        if (!waveformPeaks.contentEquals(other.waveformPeaks)) return false
        if (!channelSamples.contentDeepEquals(other.channelSamples)) return false
        if (tempFilePath != other.tempFilePath) return false

        return true
    }

    override fun hashCode(): Int {
        var result = durationSec.hashCode()
        result = 31 * result + originalSampleRate
        result = 31 * result + channels
        result = 31 * result + analysisSampleRate
        result = 31 * result + channelSampleRate
        result = 31 * result + fileName.hashCode()
        result = 31 * result + codecName.hashCode()
        result = 31 * result + samples.contentHashCode()
        result = 31 * result + waveformPeaks.contentHashCode()
        result = 31 * result + channelSamples.contentDeepHashCode()
        result = 31 * result + tempFilePath.hashCode()
        return result
    }
}
