package com.github.sor2171.audiodetectiontool.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.change_audio_file
import audiodetectiontool.shared.generated.resources.file_empty_hint
import audiodetectiontool.shared.generated.resources.file_empty_title
import audiodetectiontool.shared.generated.resources.loading_audio
import audiodetectiontool.shared.generated.resources.open_audio_file
import com.github.sor2171.audiodetectiontool.core.entity.LoadedAudioFile
import com.github.sor2171.audiodetectiontool.core.service.AudioFileAnalyzer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import space.kodio.core.AudioFlow
import space.kodio.core.Channels
import space.kodio.core.DefaultRecordingInt16
import space.kodio.core.Kodio
import kotlin.math.roundToInt

/**
 * Shared container for audio-file analysis screens (`FileSpectrogramScreen`, `FileLoudnessScreen`).
 *
 * Handles error banners, decoding progress, the empty import card, and the scrollable
 * loaded-file header bar above screen-specific [content].
 */
@Composable
fun AudioFileBrowserContainer(
    loadedAudio: LoadedAudioFile?,
    isLoading: Boolean,
    errorMessage: String?,
    onPickFile: () -> Unit,
    modifier: Modifier = Modifier,
    emptyIcon: ImageVector = Icons.Rounded.AudioFile,
    content: @Composable ColumnScope.(LoadedAudioFile) -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                        imageVector = emptyIcon,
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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LoadedAudioFileBar(
                        audio = loadedAudio,
                        onPickFile = onPickFile
                    )
                    content(loadedAudio)
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

/**
 * Compact header card displaying the currently loaded audio file metadata and a quick button
 * to switch to another file.
 */
@Composable
fun LoadedAudioFileBar(
    audio: LoadedAudioFile,
    onPickFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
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
                        text = "${audio.codecName} · ${audio.originalSampleRate} Hz · ${audio.channels}ch · ${AudioFileAnalyzer.formatTime(audio.durationSec)}",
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
}

/**
 * Shared Kodio PCM playback effect for file-analysis screens.
 *
 * Caches `playbackRecording.toByteArray()` once per loaded [LoadedAudioFile] so seeking,
 * pausing, and resuming do not re-allocate or copy the full audio byte array on every seek.
 */
@Composable
fun AudioFilePlaybackEffect(
    audio: LoadedAudioFile?,
    isPlaying: Boolean,
    playOriginSec: Float,
    seekGeneration: Int,
    onPositionUpdate: (Float) -> Unit,
    onPlaybackFinished: () -> Unit
) {
    val cachedRawBytes = remember(audio) { audio?.playbackRecording?.toByteArray() }

    LaunchedEffect(audio, isPlaying, seekGeneration) {
        val currentAudio = audio ?: return@LaunchedEffect
        if (!isPlaying) return@LaunchedEffect

        val recording = currentAudio.playbackRecording
        val audioFlow = if (recording != null && cachedRawBytes != null) {
            val fmt = recording.format
            val bytesPerFrame = fmt.bytesPerFrame.coerceAtLeast(1)
            val totalFrames = cachedRawBytes.size / bytesPerFrame
            val startFrame = (playOriginSec * fmt.sampleRate)
                .toInt()
                .coerceIn(0, (totalFrames - 1).coerceAtLeast(0))
            val startByte = startFrame * bytesPerFrame
            val remainingBytes = cachedRawBytes.size - startByte
            if (remainingBytes <= 0) {
                onPlaybackFinished()
                return@LaunchedEffect
            }
            val chunkBytes = (4096 * bytesPerFrame).coerceAtLeast(bytesPerFrame)
            AudioFlow(
                format = fmt,
                data = flow {
                    var offset = startByte
                    while (offset < cachedRawBytes.size) {
                        val end = minOf(offset + chunkBytes, cachedRawBytes.size)
                        emit(cachedRawBytes.copyOfRange(offset, end))
                        offset = end
                    }
                },
                knownByteCount = remainingBytes.toLong()
            )
        } else {
            val startSample = (playOriginSec * currentAudio.analysisSampleRate)
                .toInt()
                .coerceIn(0, (currentAudio.samples.size - 1).coerceAtLeast(0))
            val remainingSamples = currentAudio.samples.size - startSample
            if (remainingSamples <= 0) {
                onPlaybackFinished()
                return@LaunchedEffect
            }
            val pcmFormat = DefaultRecordingInt16.copy(
                sampleRate = currentAudio.analysisSampleRate,
                channels = Channels.Mono
            )
            val totalBytes = remainingSamples.toLong() * 2L
            val chunkFrames = 2048
            AudioFlow(
                format = pcmFormat,
                data = flow {
                    var idx = startSample
                    while (idx < currentAudio.samples.size) {
                        val count = minOf(chunkFrames, currentAudio.samples.size - idx)
                        val bytes = ByteArray(count * 2)
                        for (i in 0 until count) {
                            val s = (currentAudio.samples[idx + i].coerceIn(-1f, 1f) * 32767f)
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
            while (true) {
                val elapsedSec = player.position.value.inWholeMilliseconds / 1000f
                val nextPos = (playOriginSec + elapsedSec).coerceIn(0f, currentAudio.durationSec)
                onPositionUpdate(nextPos)
                if (nextPos >= currentAudio.durationSec - 0.05f && player.isFinished) {
                    onPlaybackFinished()
                    break
                }
                delay(33)
            }
        }
        try {
            player.loadAudioFlow(audioFlow)
            player.start()
            player.awaitComplete()
            onPositionUpdate(currentAudio.durationSec)
            onPlaybackFinished()
        } finally {
            positionJob.cancel()
            runCatching { player.stop() }
            runCatching { player.release() }
        }
    }
}
