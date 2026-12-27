package com.github.sor2171.audiodetectiontool.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.cent
import audiodetectiontool.shared.generated.resources.file_spectrogram
import audiodetectiontool.shared.generated.resources.melody_pitch
import audiodetectiontool.shared.generated.resources.pause_audio
import audiodetectiontool.shared.generated.resources.play_audio
import audiodetectiontool.shared.generated.resources.stop_audio
import com.github.sor2171.audiodetectiontool.core.entity.LoadedAudioFile
import com.github.sor2171.audiodetectiontool.core.service.AudioFileAnalyzer
import com.github.sor2171.audiodetectiontool.core.utils.Const
import com.github.sor2171.audiodetectiontool.ui.component.AudioFileBrowserContainer
import com.github.sor2171.audiodetectiontool.ui.component.AudioFilePlaybackEffect
import com.github.sor2171.audiodetectiontool.ui.component.SettingsDialog
import com.github.sor2171.audiodetectiontool.ui.component.SpectrogramPlaybackTimelineCard
import com.github.sor2171.audiodetectiontool.ui.component.ToolScreenLayout
import io.github.sor2171.kaudioanalyser.entity.NoteData as KaNoteData
import io.github.sor2171.kaudioanalyser.entity.NoteNameStyle
import io.github.sor2171.kaudioanalyser.entity.PianoSpectrogramWindow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import space.kodio.core.AudioQuality
import kotlin.math.abs
import kotlin.math.roundToInt

private fun formatOneDecimal(value: Float): String {
    val scaled = (value * 10f).roundToInt()
    val sign = if (scaled < 0) "-" else ""
    val absVal = abs(scaled)
    return "$sign${absVal / 10}.${absVal % 10}"
}

@Composable
fun FileSpectrogramScreen(
    loadedAudio: LoadedAudioFile?,
    isLoading: Boolean,
    errorMessage: String?,
    bufferSize: Int,
    audioQuality: AudioQuality,
    a4Frequency: Float,
    noteStyle: NoteNameStyle,
    onPickFile: () -> Unit,
    onOpenFileControl: () -> Unit,
    onBufferSizeChange: (Int) -> Unit,
    onQualityChange: (AudioQuality) -> Unit,
    onStyleChange: (NoteNameStyle) -> Unit,
    onFrequencyChange: (Float) -> Unit,
    onBack: (() -> Unit)? = null
) {
    var showSettingsDialog by remember { mutableStateOf(false) }

    var currentTimeSec by remember { mutableFloatStateOf(0f) }
    var playOriginSec by remember { mutableFloatStateOf(0f) }
    var isPlaying by remember { mutableStateOf(false) }
    var seekGeneration by remember { mutableIntStateOf(0) }

    var visibleStartSec by remember { mutableFloatStateOf(0f) }
    var visibleEndSec by remember { mutableFloatStateOf(0f) }
    var spectrogramWindow by remember { mutableStateOf<PianoSpectrogramWindow?>(null) }
    var liveNoteData by remember { mutableStateOf<KaNoteData?>(null) }

    // Reset playback state whenever a new audio file is loaded
    LaunchedEffect(loadedAudio) {
        isPlaying = false
        currentTimeSec = 0f
        playOriginSec = 0f
        liveNoteData = null
        visibleStartSec = 0f
        visibleEndSec = loadedAudio?.durationSec ?: 0f
        if (loadedAudio == null) {
            spectrogramWindow = null
        }
    }

    // Compute 88-key spectrogram on demand for the currently visible [visibleStartSec, visibleEndSec]
    // using exact hopSize = bufferSize / 2 stepping
    LaunchedEffect(loadedAudio, visibleStartSec, visibleEndSec, a4Frequency, bufferSize) {
        val audio = loadedAudio ?: run {
            spectrogramWindow = null
            return@LaunchedEffect
        }
        val reqStart = visibleStartSec.coerceIn(0f, audio.durationSec)
        val reqEnd = visibleEndSec.coerceIn(reqStart, audio.durationSec)
        if (reqEnd - reqStart <= 0f) return@LaunchedEffect

        // Brief debounce during rapid pinch/pan so UI stays 60fps
        delay(30)
        spectrogramWindow = withContext(Dispatchers.Default) {
            AudioFileAnalyzer.computeSpectrogramRange(
                audio = audio,
                startSec = reqStart,
                endSec = reqEnd,
                a4Frequency = a4Frequency,
                bufferSize = bufferSize
            )
        }
    }

    AudioFilePlaybackEffect(
        audio = loadedAudio,
        isPlaying = isPlaying,
        playOriginSec = playOriginSec,
        seekGeneration = seekGeneration,
        onPositionUpdate = { currentTimeSec = it },
        onPlaybackFinished = {
            playOriginSec = 0f
            isPlaying = false
        }
    )

    // Live melody pitch directly from the computed viewport FFT spectrogram (O(88), zero redundant FFT/YIN)
    liveNoteData = remember(spectrogramWindow, currentTimeSec, a4Frequency, noteStyle) {
        val window = spectrogramWindow ?: return@remember null
        if (window.columns.isEmpty()) return@remember null
        AudioFileAnalyzer.detectPitchFromSpectrogram(
            window = window,
            timeSec = currentTimeSec,
            a4Frequency = a4Frequency,
            noteStyle = noteStyle
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            selectedBufferSize = bufferSize,
            selectedQuality = audioQuality,
            selectedStyle = noteStyle,
            a4Frequency = a4Frequency,
            onStyleChange = onStyleChange,
            onQualityChange = onQualityChange,
            onBufferSizeChange = onBufferSizeChange,
            onFrequencyChange = onFrequencyChange,
            onDismissRequest = { showSettingsDialog = false }
        )
    }

    val styleSymbol = Const.symbolOfNoteStyle[noteStyle] ?: "A4"
    val freqLabel = if (a4Frequency % 1f == 0f) "${a4Frequency.toInt()}" else "$a4Frequency"
    val headerSubtitle = loadedAudio?.let { audio ->
        "${audio.codecName} · ${audio.originalSampleRate} Hz · ${audio.channels}ch · ${AudioFileAnalyzer.formatTime(audio.durationSec)}"
    } ?: "$styleSymbol=$freqLabel Hz"

    ToolScreenLayout(
        title = stringResource(Res.string.file_spectrogram),
        subtitle = headerSubtitle,
        onBack = onBack,
        showFileButton = true,
        onOpenFileControl = onOpenFileControl,
        onOpenSettings = { showSettingsDialog = true }
    ) {
        AudioFileBrowserContainer(
            loadedAudio = loadedAudio,
            isLoading = isLoading,
            errorMessage = errorMessage,
            onPickFile = onPickFile,
            emptyIcon = Icons.Rounded.AudioFile,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { audio ->
            // Spacious 88-key Spectrogram Timeline with viewport-on-demand FFT (hopSize = bufferSize/2)
            SpectrogramPlaybackTimelineCard(
                spectrogramWindow = spectrogramWindow,
                waveformPeaks = audio.waveformPeaks,
                durationSec = audio.durationSec,
                currentTimeSec = currentTimeSec,
                isPlaying = isPlaying,
                onSeek = { targetSec ->
                    val clamped = targetSec.coerceIn(0f, audio.durationSec)
                    currentTimeSec = clamped
                    playOriginSec = clamped
                    if (isPlaying) {
                        seekGeneration++
                    }
                },
                onVisibleRangeChange = { startSec, endSec ->
                    visibleStartSec = startSec
                    visibleEndSec = endSec
                }
            )

            // Playback controls + Real-time melody pitch readout
            PlaybackMelodyCard(
                noteData = liveNoteData,
                currentTimeSec = currentTimeSec,
                durationSec = audio.durationSec,
                isPlaying = isPlaying,
                onTogglePlay = {
                    if (isPlaying) {
                        playOriginSec = currentTimeSec
                        isPlaying = false
                    } else {
                        if (currentTimeSec >= audio.durationSec - 0.05f) {
                            currentTimeSec = 0f
                            playOriginSec = 0f
                        } else {
                            playOriginSec = currentTimeSec
                        }
                        seekGeneration++
                        isPlaying = true
                    }
                },
                onStop = {
                    isPlaying = false
                    currentTimeSec = 0f
                    playOriginSec = 0f
                }
            )
        }
    }
}

@Composable
private fun PlaybackMelodyCard(
    noteData: KaNoteData?,
    currentTimeSec: Float,
    durationSec: Float,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val freqHz = noteData?.frequency ?: 0f
    val hasPitch = freqHz > 20f
    val noteName = noteData?.name ?: "--"
    val cents = noteData?.cent ?: 0f

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(Res.string.melody_pitch),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface
                    )
                }

                Text(
                    text = "${AudioFileAnalyzer.formatTime(currentTimeSec)} / ${AudioFileAnalyzer.formatTime(durationSec)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }

            // Live melody readout row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (hasPitch) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(width = 104.dp, height = 72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = noteName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (hasPitch) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (hasPitch) "${formatOneDecimal(freqHz)} Hz" else "-- Hz",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface
                    )
                    val centsText = if (hasPitch) {
                        val sign = if (cents > 0.05f) "+" else ""
                        "$sign${formatOneDecimal(cents)} ${stringResource(Res.string.cent)}"
                    } else {
                        "-- ${stringResource(Res.string.cent)}"
                    }
                    Text(
                        text = centsText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            // Playback transport controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(if (isPlaying) Res.string.pause_audio else Res.string.play_audio),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                FilledTonalButton(
                    onClick = onStop,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colorScheme.errorContainer,
                        contentColor = colorScheme.onErrorContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.stop_audio),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
