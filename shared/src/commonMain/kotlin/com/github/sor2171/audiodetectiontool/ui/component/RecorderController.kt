package com.github.sor2171.audiodetectiontool.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import io.github.sor2171.kaudioanalyser.utils.toAudioWindows
import io.github.sor2171.kaudioanalyser.utils.toChannelFloatArrays
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext
import space.kodio.core.AudioQuality
import space.kodio.core.Kodio
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun RecorderController(
    isRecording: Boolean,
    isPausing: Boolean,
    audioQuality: AudioQuality = AudioQuality.Standard,
    bufferSize: Int = 2048,
    performOnWindow: suspend (FloatArray) -> Unit
) {
    LaunchedEffect(
        isRecording,
        isPausing,
        audioQuality,
        bufferSize
    ) {
        if (isRecording && !isPausing) {
            withContext(Dispatchers.Default) {
                val recorder = Kodio.recorder(quality = audioQuality)
                try {
                    delay(500.milliseconds) // wait for the recorder to be released
                    recorder.start()
                    recorder.liveAudioFlow?.toAudioWindows(
                        windowSize = bufferSize,
                        hopSize = bufferSize / 2,
                        channels = audioQuality.format.channels.count,
                        bytesPerSample = audioQuality.format.bytesPerSample
                    )?.conflate()?.collect(performOnWindow)
                } finally {
                    recorder.release()
                }
            }
        }
    }
}

/**
 * Captures continuous, non-overlapping multi-channel PCM audio blocks without dropping frames
 * via `conflate()`, preserving IIR filter state and gating statistics for loudness metering.
 */
@Composable
fun ContinuousAudioRecorderController(
    isRecording: Boolean,
    isPausing: Boolean,
    audioQuality: AudioQuality = AudioQuality.Standard,
    onAudioBlock: suspend (Array<FloatArray>) -> Unit
) {
    LaunchedEffect(isRecording, isPausing, audioQuality) {
        if (isRecording && !isPausing) {
            withContext(Dispatchers.Default) {
                val recorder = Kodio.recorder(quality = audioQuality)
                val channels = audioQuality.format.channels.count
                val bytesPerSample = audioQuality.format.bytesPerSample
                try {
                    delay(500.milliseconds) // wait for the recorder to be released
                    recorder.start()
                    recorder.liveAudioFlow?.collect { bytes ->
                        val channelBlock = bytes.toChannelFloatArrays(
                            channels = channels,
                            bytesPerSample = bytesPerSample
                        )
                        if (channelBlock.isNotEmpty() && channelBlock[0].isNotEmpty()) {
                            onAudioBlock(channelBlock)
                        }
                    }
                } finally {
                    recorder.release()
                }
            }
        }
    }
}