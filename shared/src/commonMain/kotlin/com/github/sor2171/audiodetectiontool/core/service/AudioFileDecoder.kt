package com.github.sor2171.audiodetectiontool.core.service

import com.github.sor2171.audiodetectiontool.core.entity.LoadedAudioFile
import com.github.sor2171.audiodetectiontool.core.entity.TempFileDeletionPolicy
import com.github.sor2171.audiodetectiontool.core.utils.Const.ANALYSIS_SAMPLE_RATE
import io.github.sor2171.kaudioanalyser.service.AudioSegmentAnalyzer
import space.kodio.core.AudioRecording
import space.kodio.core.Endianness
import space.kodio.core.FloatPrecision
import space.kodio.core.IntBitDepth
import space.kodio.core.SampleEncoding
import space.kodio.core.SampleLayout

expect suspend fun decodeAudioFile(
    fileName: String,
    fileBytes: ByteArray,
    deletionPolicy: TempFileDeletionPolicy = TempFileDeletionPolicy.AutoOnSwitch
): Result<LoadedAudioFile>

/**
 * Converts a Kodio-decoded [AudioRecording] into a mono [FloatArray] normalized to `-1f..1f`
 * and packages it into a [LoadedAudioFile]. If the recording sample rate exceeds 48 kHz, it is
 * downsampled to [ANALYSIS_SAMPLE_RATE]; otherwise the original sample rate is preserved for
 * accurate pitch detection and FFT analysis.
 */
internal fun audioRecordingToLoadedAudioFile(
    fileName: String,
    recording: AudioRecording,
    codecName: String,
    originalSampleRate: Int = recording.format.sampleRate,
    originalChannels: Int = recording.format.channels.count,
    tempFilePath: String? = null
): LoadedAudioFile {
    val (srcRate, channelSamples) = extractChannelSamples(recording)
    val channelCount = channelSamples.size
    val frameCount = channelSamples.firstOrNull()?.size ?: 0

    // Single-pass decode: reuse channel 0 for mono, or average decoded float arrays for multi-channel.
    val monoSamples = if (channelCount == 1) {
        channelSamples[0]
    } else {
        FloatArray(frameCount) { frame ->
            var sum = 0f
            for (ch in 0 until channelCount) {
                sum += channelSamples[ch][frame]
            }
            (sum / channelCount).coerceIn(-1f, 1f)
        }
    }

    val (analysisRate, finalSamples) = if (srcRate > 48000 && monoSamples.size > 1) {
        ANALYSIS_SAMPLE_RATE to AudioSegmentAnalyzer.downsampleLinear(monoSamples, srcRate, ANALYSIS_SAMPLE_RATE)
    } else {
        srcRate to monoSamples
    }

    val durationSec = finalSamples.size.toFloat() / analysisRate
    val peaks = AudioFileAnalyzer.buildWaveformPeaks(finalSamples)

    return LoadedAudioFile(
        fileName = fileName,
        durationSec = durationSec,
        originalSampleRate = originalSampleRate,
        channels = originalChannels,
        codecName = codecName,
        analysisSampleRate = analysisRate,
        samples = finalSamples,
        waveformPeaks = peaks,
        channelSampleRate = srcRate,
        channelSamples = channelSamples,
        tempFilePath = tempFilePath,
        playbackRecording = recording
    )
}

/**
 * Extracts per-channel normalized PCM samples (`-1f..1f`) from [recording] without downmixing,
 * preserving stereo / surround balance required by ITU-R BS.1770-4 loudness measurement.
 */
internal fun extractChannelSamples(recording: AudioRecording): Pair<Int, Array<FloatArray>> {
    val format = recording.format
    val rawBytes = recording.toByteArray()
    val channelCount = format.channels.count.coerceAtLeast(1)
    val bytesPerSample = format.bytesPerSample.coerceAtLeast(1)
    val frameCount = rawBytes.size / (bytesPerSample * channelCount)

    val channels = Array(channelCount) { FloatArray(frameCount) }
    when (val encoding = format.encoding) {
        is SampleEncoding.PcmInt -> {
            val isLittle = encoding.endianness == Endianness.Little
            val isPlanar = encoding.layout == SampleLayout.Planar
            val signed = encoding.signed
            for (frame in 0 until frameCount) {
                for (ch in 0 until channelCount) {
                    val byteOffset = if (isPlanar) {
                        (ch * frameCount + frame) * bytesPerSample
                    } else {
                        (frame * channelCount + ch) * bytesPerSample
                    }
                    channels[ch][frame] = readPcmIntSample(
                        rawBytes, byteOffset, encoding.bitDepth, isLittle, signed
                    ).coerceIn(-1f, 1f)
                }
            }
        }
        is SampleEncoding.PcmFloat -> {
            val isPlanar = encoding.layout == SampleLayout.Planar
            for (frame in 0 until frameCount) {
                for (ch in 0 until channelCount) {
                    val byteOffset = if (isPlanar) {
                        (ch * frameCount + frame) * bytesPerSample
                    } else {
                        (frame * channelCount + ch) * bytesPerSample
                    }
                    channels[ch][frame] = when (encoding.precision) {
                        FloatPrecision.F32 -> Float.fromBits(readInt32Le(rawBytes, byteOffset))
                        FloatPrecision.F64 -> Double.fromBits(readInt64Le(rawBytes, byteOffset)).toFloat()
                    }.coerceIn(-1f, 1f)
                }
            }
        }
    }
    return format.sampleRate.coerceAtLeast(1) to channels
}

private fun readPcmIntSample(
    bytes: ByteArray,
    offset: Int,
    bitDepth: IntBitDepth,
    isLittle: Boolean,
    signed: Boolean
): Float = when (bitDepth) {
    IntBitDepth.Eight -> {
        val raw = bytes[offset].toInt()
        if (signed) raw / 128f else ((raw and 0xFF) - 128) / 128f
    }
    IntBitDepth.Sixteen -> {
        val value = if (isLittle) {
            (bytes[offset].toInt() and 0xFF) or (bytes[offset + 1].toInt() shl 8)
        } else {
            (bytes[offset + 1].toInt() and 0xFF) or (bytes[offset].toInt() shl 8)
        }
        value.toShort() / 32768f
    }
    IntBitDepth.TwentyFour -> {
        val unsigned = if (isLittle) {
            (bytes[offset].toInt() and 0xFF) or
                ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
                ((bytes[offset + 2].toInt() and 0xFF) shl 16)
        } else {
            (bytes[offset + 2].toInt() and 0xFF) or
                ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
                ((bytes[offset].toInt() and 0xFF) shl 16)
        }
        val signedValue = if ((unsigned and 0x800000) != 0) unsigned or 0xFF000000.toInt() else unsigned
        signedValue / 8388608f
    }
    IntBitDepth.ThirtyTwo -> {
        val value = if (isLittle) {
            readInt32Le(bytes, offset)
        } else {
            ((bytes[offset].toInt() and 0xFF) shl 24) or
                ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
                ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
                (bytes[offset + 3].toInt() and 0xFF)
        }
        (value / 2147483648.0).toFloat()
    }
}

private fun readInt32Le(bytes: ByteArray, offset: Int): Int =
    (bytes[offset].toInt() and 0xFF) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 3].toInt() and 0xFF) shl 24)

private fun readInt64Le(bytes: ByteArray, offset: Int): Long =
    (bytes[offset].toLong() and 0xFFL) or
        ((bytes[offset + 1].toLong() and 0xFFL) shl 8) or
        ((bytes[offset + 2].toLong() and 0xFFL) shl 16) or
        ((bytes[offset + 3].toLong() and 0xFFL) shl 24) or
        ((bytes[offset + 4].toLong() and 0xFFL) shl 32) or
        ((bytes[offset + 5].toLong() and 0xFFL) shl 40) or
        ((bytes[offset + 6].toLong() and 0xFFL) shl 48) or
        ((bytes[offset + 7].toLong() and 0xFFL) shl 56)
