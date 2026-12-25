package com.github.sor2171.audiodetectiontool.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.change_audio_file
import audiodetectiontool.shared.generated.resources.clear_temp_files
import audiodetectiontool.shared.generated.resources.done
import audiodetectiontool.shared.generated.resources.file_card_empty
import audiodetectiontool.shared.generated.resources.file_control_title
import audiodetectiontool.shared.generated.resources.loading_audio
import audiodetectiontool.shared.generated.resources.open_audio_file
import audiodetectiontool.shared.generated.resources.temp_file_policy
import audiodetectiontool.shared.generated.resources.temp_files_empty
import audiodetectiontool.shared.generated.resources.temp_files_section
import audiodetectiontool.shared.generated.resources.temp_policy_auto_after_parse
import audiodetectiontool.shared.generated.resources.temp_policy_auto_on_switch
import audiodetectiontool.shared.generated.resources.temp_policy_manual
import com.github.sor2171.audiodetectiontool.core.entity.LoadedAudioFile
import com.github.sor2171.audiodetectiontool.core.entity.TempFileDeletionPolicy
import com.github.sor2171.audiodetectiontool.core.service.AudioFileAnalyzer
import com.github.sor2171.audiodetectiontool.core.service.TempFileManager
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val MAX_VISIBLE_TEMP_FILES = 4

@Composable
internal fun tempPolicyLabel(policy: TempFileDeletionPolicy): String {
    return when (policy) {
        TempFileDeletionPolicy.AutoAfterParse -> stringResource(Res.string.temp_policy_auto_after_parse)
        TempFileDeletionPolicy.AutoOnSwitch -> stringResource(Res.string.temp_policy_auto_on_switch)
        TempFileDeletionPolicy.ManualOnly -> stringResource(Res.string.temp_policy_manual)
    }
}

private fun formatFileSize(bytes: Long): String {
    val safeBytes = bytes.coerceAtLeast(0L)
    if (safeBytes < 1024L * 1024L) {
        val kb = safeBytes / 1024.0
        val tenths = (kb * 10.0).roundToInt()
        return "${tenths / 10}.${tenths % 10} KB"
    }
    val mb = safeBytes / (1024.0 * 1024.0)
    val tenths = (mb * 10.0).roundToInt()
    return "${tenths / 10}.${tenths % 10} MB"
}

@Composable
fun FileControlDialog(
    loadedAudio: LoadedAudioFile?,
    isDecoding: Boolean,
    deletionPolicy: TempFileDeletionPolicy,
    onDeletionPolicyChange: (TempFileDeletionPolicy) -> Unit,
    onPickFile: () -> Unit,
    onDismissRequest: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var refreshTick by remember { mutableIntStateOf(0) }
    val tempFiles = remember(refreshTick, loadedAudio?.tempFilePath, isDecoding) {
        TempFileManager.listTempFiles()
    }
    val totalSizeBytes = remember(tempFiles) {
        tempFiles.sumOf { it.sizeBytes }
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(Res.string.file_control_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = onDismissRequest) {
                        Text(stringResource(Res.string.done))
                    }
                }

                HorizontalDivider(
                    color = colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                // Current audio file card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isDecoding) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = colorScheme.onPrimaryContainer
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AudioFile,
                                            contentDescription = null,
                                            tint = colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = when {
                                        isDecoding -> stringResource(Res.string.loading_audio)
                                        loadedAudio != null -> loadedAudio.fileName
                                        else -> stringResource(Res.string.file_card_empty)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (loadedAudio != null && !isDecoding) {
                                    Text(
                                        text = "${AudioFileAnalyzer.formatTime(loadedAudio.durationSec)} · ${loadedAudio.originalSampleRate} Hz · ${loadedAudio.channels}ch · ${loadedAudio.codecName.uppercase()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onPickFile,
                            enabled = !isDecoding,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (loadedAudio != null) {
                                        Res.string.change_audio_file
                                    } else {
                                        Res.string.open_audio_file
                                    }
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                // Temp file deletion policy
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.temp_file_policy),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TempFileDeletionPolicy.entries.forEach { policy ->
                            FilterChip(
                                selected = deletionPolicy == policy,
                                onClick = { onDeletionPolicyChange(policy) },
                                label = {
                                    Text(
                                        text = tempPolicyLabel(policy),
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                elevation = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colorScheme.surface
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                // Managed temp files
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(Res.string.temp_files_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.onSurfaceVariant
                        )
                        if (tempFiles.isNotEmpty()) {
                            Text(
                                text = "${tempFiles.size} · ${formatFileSize(totalSizeBytes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (tempFiles.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = stringResource(Res.string.temp_files_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            tempFiles.take(MAX_VISIBLE_TEMP_FILES).forEach { file ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorScheme.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = file.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatFileSize(file.sizeBytes),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                TempFileManager.deleteTempFile(file.path)
                                                refreshTick++
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (tempFiles.size > MAX_VISIBLE_TEMP_FILES) {
                                Text(
                                    text = "+${tempFiles.size - MAX_VISIBLE_TEMP_FILES}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                TempFileManager.clearAllTempFiles()
                                refreshTick++
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(Res.string.clear_temp_files))
                        }
                    }
                }
            }
        }
    }
}
