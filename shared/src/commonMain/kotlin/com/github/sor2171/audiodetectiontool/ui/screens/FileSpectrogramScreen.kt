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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.cent
import audiodetectiontool.shared.generated.resources.change_audio_file
import audiodetectiontool.shared.generated.resources.file_empty_hint
import audiodetectiontool.shared.generated.resources.file_empty_title
import audiodetectiontool.shared.generated.resources.file_spectrogram
import audiodetectiontool.shared.generated.resources.loading_audio
import audiodetectiontool.shared.generated.resources.melody_pitch
import audiodetectiontool.shared.generated.resources.open_audio_file
import audiodetectiontool.shared.generated.resources.pause_audio
import audiodetectiontool.shared.generated.resources.play_audio
import audiodetectiontool.shared.generated.resources.stop_audio
import com.github.sor2171.audiodetectiontool.core.entity.LoadedAudioFile
import com.github.sor2171.audiodetectiontool.core.entity.NoteNameStyle
import com.github.sor2171.audiodetectiontool.core.service.AudioFileAnalyzer
import com.github.sor2171.audiodetectiontool.core.utils.Const
import com.github.sor2171.audiodetectiontool.ui.component.SettingsDialog
import com.github.sor2171.audiodetectiontool.ui.component.SpectrogramPlaybackTimelineCard
import com.github.sor2171.audiodetectiontool.ui.component.ToolScreenLayout
import io.github.sor2171.kaudioanalyser.entity.NoteData as KaNoteData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import space.kodio.core.AudioFlow
import space.kodio.core.AudioQuality
import space.kodio.core.Channels
import space.kodio.core.DefaultRecordingInt16
import space.kodio.core.Kodio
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

    var spectrogramColumns by remember { mutableStateOf<List<FloatArray>>(emptyList()) }
    var liveNoteData by remember { mutableStateOf<KaNoteData?>(null) }

    // Reset playback state whenever a new audio file is loaded
    LaunchedEffect(loadedAudio) {
        isPlaying = false
        currentTimeSec = 0f
        playOriginSec = 0f
        liveNoteData = null
        if (loadedAudio == null) {
            spectrogramColumns = emptyList()
        }
    }

    // Compute 88-key spectrogram off the main thread
    LaunchedEffect(loadedAudio, a4Frequency, bufferSize) {
        val audio = loadedAudio ?: run {
            spectrogramColumns = emptyList()
            return@LaunchedEffect
        }
        spectrogramColumns = withContext(Dispatchers.Default) {
            AudioFileAnalyzer.computeSpectrogram(
                audio = audio,
                a4Frequency = a4Frequency,
                bufferSize = bufferSize
            )
        }
    }

    // Real-time full-quality Kodio PCM playback starting from playOriginSec
    LaunchedEffect(loadedAudio, isPlaying, seekGeneration) {
        val audio = loadedAudio ?: return@LaunchedEffect
        if (!isPlaying) return@LaunchedEffect

        val recording = audio.playbackRecording
        val audioFlow = if (recording != null) {
            val rawBytes = recording.toByteArray()
            val fmt = recording.format
            val bytesPerFrame = fmt.bytesPerFrame.coerceAtLeast(1)
            val totalFrames = rawBytes.size / bytesPerFrame
            val startFrame = (playOriginSec * fmt.sampleRate)
                .toInt()
                .coerceIn(0, (totalFrames - 1).coerceAtLeast(0))
            val startByte = startFrame * bytesPerFrame
            val remainingBytes = rawBytes.size - startByte
            if (remainingBytes <= 0) {
                isPlaying = false
                return@LaunchedEffect
            }
            val chunkBytes = (4096 * bytesPerFrame).coerceAtLeast(bytesPerFrame)
            AudioFlow(
                format = fmt,
                data = flow {
                    var offset = startByte
                    while (offset < rawBytes.size) {
                        val end = minOf(offset + chunkBytes, rawBytes.size)
                        emit(rawBytes.copyOfRange(offset, end))
                        offset = end
                    }
                },
                knownByteCount = remainingBytes.toLong()
            )
        } else {
            val startSample = (playOriginSec * audio.analysisSampleRate)
                .toInt()
                .coerceIn(0, (audio.samples.size - 1).coerceAtLeast(0))
            val remainingSamples = audio.samples.size - startSample
            if (remainingSamples <= 0) {
                isPlaying = false
                return@LaunchedEffect
            }
            val pcmFormat = DefaultRecordingInt16.copy(
                sampleRate = audio.analysisSampleRate,
                channels = Channels.Mono
            )
            val totalBytes = remainingSamples.toLong() * 2L
            val chunkFrames = 2048
            AudioFlow(
                format = pcmFormat,
                data = flow {
                    var idx = startSample
                    while (idx < audio.samples.size) {
                        val count = minOf(chunkFrames, audio.samples.size - idx)
                        val bytes = ByteArray(count * 2)
                        for (i in 0 until count) {
                            val s = (audio.samples[idx + i].coerceIn(-1f, 1f) * 32767f)
                                .roundToInt()
                                .coerceIn(-32768, 32767)
                            bytes[i * 2] = (s and 0xFF).toByte()
                            bytes[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                        }
                        emit(bytes)
                        idx += count
                    }
                },
                knownByteCount = totalBytes
            )
        }

        val player = Kodio.player()
        val positionJob = launch {
            while (isPlaying) {
                val elapsedSec = player.position.value.inWholeMilliseconds / 1000f
                val nextPos = (playOriginSec + elapsedSec).coerceIn(0f, audio.durationSec)
                currentTimeSec = nextPos
                if (nextPos >= audio.durationSec - 0.05f && player.isFinished) {
                    isPlaying = false
                    break
                }
                delay(33)
            }
        }
        try {
            player.loadAudioFlow(audioFlow)
            player.start()
            player.awaitComplete()
            currentTimeSec = audio.durationSec
            playOriginSec = 0f
            isPlaying = false
        } finally {
            positionJob.cancel()
            runCatching { player.stop() }
            runCatching { player.release() }
        }
    }

    // Live melody pitch directly from the computed FFT spectrogram (O(88), zero redundant FFT/YIN)
    liveNoteData = remember(spectrogramColumns, loadedAudio, currentTimeSec, a4Frequency, noteStyle) {
        val audio = loadedAudio ?: return@remember null
        if (spectrogramColumns.isEmpty()) return@remember null
        AudioFileAnalyzer.detectPitchFromSpectrogram(
            spectrogramColumns = spectrogramColumns,
            durationSec = audio.durationSec,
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
        if (errorMessage != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = errorMessage,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(Res.string.loading_audio),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            loadedAudio == null -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(60.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AudioFile,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }

                            Text(
                                text = stringResource(Res.string.file_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(Res.string.file_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(Modifier.height(4.dp))

                            Button(
                                onClick = onPickFile,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.height(50.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(Res.string.open_audio_file))
                            }
                        }
                    }
                }
            }

            else -> {
                val audio = loadedAudio
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Compact loaded file info bar
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AudioFile,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = audio.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${audio.codecName} · ${audio.originalSampleRate} Hz · ${AudioFileAnalyzer.formatTime(audio.durationSec)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            FilledTonalButton(
                                onClick = onPickFile,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(Res.string.change_audio_file))
                            }
                        }
                    }

                    // Spacious 88-key Spectrogram Timeline with pinch-zoom, tap-to-seek, and direct current time input
                    SpectrogramPlaybackTimelineCard(
                        spectrogramColumns = spectrogramColumns,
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

                    Spacer(Modifier.height(4.dp))
                }
            }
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
