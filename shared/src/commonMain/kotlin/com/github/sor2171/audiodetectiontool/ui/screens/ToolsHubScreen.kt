package com.github.sor2171.audiodetectiontool.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.all_features_subtitle
import audiodetectiontool.shared.generated.resources.all_features_title
import audiodetectiontool.shared.generated.resources.engine_config
import audiodetectiontool.shared.generated.resources.file_card_empty
import audiodetectiontool.shared.generated.resources.file_card_title
import audiodetectiontool.shared.generated.resources.status_listening
import audiodetectiontool.shared.generated.resources.status_paused
import audiodetectiontool.shared.generated.resources.status_standby
import com.github.sor2171.audiodetectiontool.core.entity.LoadedAudioFile
import com.github.sor2171.audiodetectiontool.core.entity.NoteNameStyle
import com.github.sor2171.audiodetectiontool.core.entity.Screens
import com.github.sor2171.audiodetectiontool.core.entity.TempFileDeletionPolicy
import com.github.sor2171.audiodetectiontool.core.service.AudioFileAnalyzer
import com.github.sor2171.audiodetectiontool.core.utils.Const
import com.github.sor2171.audiodetectiontool.getPlatform
import com.github.sor2171.audiodetectiontool.ui.component.SettingsDialog
import com.github.sor2171.audiodetectiontool.ui.component.ToolScreenLayout
import com.github.sor2171.audiodetectiontool.ui.component.tempPolicyLabel
import com.github.sor2171.audiodetectiontool.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import space.kodio.core.AudioQuality

@Composable
fun ToolsHubScreen(
    bufferSize: Int,
    audioQuality: AudioQuality,
    a4Frequency: Float,
    noteStyle: NoteNameStyle,
    isRecording: Boolean,
    isPausing: Boolean,
    onSelectFeature: (Screens) -> Unit,
    onBufferSizeChange: (Int) -> Unit,
    onQualityChange: (AudioQuality) -> Unit,
    onStyleChange: (NoteNameStyle) -> Unit,
    onFrequencyChange: (Float) -> Unit,
    loadedAudio: LoadedAudioFile? = null,
    deletionPolicy: TempFileDeletionPolicy = TempFileDeletionPolicy.AutoAfterParse,
    onOpenFileControl: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showSettingsDialog by remember { mutableStateOf(false) }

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

    val categorizedFeatures = remember {
        Screens.featureEntries.groupBy { it.category }
    }

    ToolScreenLayout(
        title = stringResource(Res.string.all_features_title),
        subtitle = stringResource(Res.string.all_features_subtitle),
        onOpenSettings = { showSettingsDialog = true },
        modifier = modifier
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 240.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                AudioEngineSummaryCard(
                    bufferSize = bufferSize,
                    audioQuality = audioQuality,
                    a4Frequency = a4Frequency,
                    noteStyle = noteStyle,
                    isRecording = isRecording,
                    isPausing = isPausing,
                    onClick = { showSettingsDialog = true }
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                AudioFileSummaryCard(
                    loadedAudio = loadedAudio,
                    deletionPolicy = deletionPolicy,
                    onClick = onOpenFileControl
                )
            }

            categorizedFeatures.forEach { (category, features) ->
                if (category != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = category.title(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                }

                itemsIndexed(
                    items = features,
                    key = { _, screen -> screen.name }
                ) { index, screen ->
                    val colorScheme = MaterialTheme.colorScheme
                    val (containerColor, iconTint) = when (index % 3) {
                        0 -> colorScheme.primaryContainer to colorScheme.onPrimaryContainer
                        1 -> colorScheme.secondaryContainer to colorScheme.onSecondaryContainer
                        else -> colorScheme.tertiaryContainer to colorScheme.onTertiaryContainer
                    }
                    FeatureCard(
                        screen = screen,
                        iconContainerColor = containerColor,
                        iconTint = iconTint,
                        onClick = { onSelectFeature(screen) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioEngineSummaryCard(
    bufferSize: Int,
    audioQuality: AudioQuality,
    a4Frequency: Float,
    noteStyle: NoteNameStyle,
    isRecording: Boolean,
    isPausing: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val statusText = when {
        isRecording && !isPausing -> stringResource(Res.string.status_listening)
        isRecording && isPausing -> stringResource(Res.string.status_paused)
        else -> stringResource(Res.string.status_standby)
    }
    val statusDotColor = when {
        isRecording && !isPausing -> colorScheme.primary
        isRecording && isPausing -> colorScheme.tertiary
        else -> colorScheme.outline
    }
    val styleSymbol = Const.symbolOfNoteStyle[noteStyle] ?: "A4"
    val freqLabel = if (a4Frequency % 1f == 0f) "${a4Frequency.toInt()}" else "$a4Frequency"

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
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
                    color = colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(Res.string.engine_config),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "${audioQuality.format.sampleRate} Hz · $bufferSize · $styleSymbol=$freqLabel Hz",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioFileSummaryCard(
    loadedAudio: LoadedAudioFile?,
    deletionPolicy: TempFileDeletionPolicy,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val subtitleText = if (loadedAudio != null) {
        "${loadedAudio.fileName} · ${AudioFileAnalyzer.formatTime(loadedAudio.durationSec)}"
    } else {
        stringResource(Res.string.file_card_empty)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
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
                    color = colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(Res.string.file_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = tempPolicyLabel(deletionPolicy),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun FeatureCard(
    screen: Screens,
    iconContainerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = iconContainerColor,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = screen.selectedIcon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = screen.title(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = screen.description(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview
@Composable
private fun ToolsHubScreenPreview() {
    val platformData = getPlatform()
    AppTheme(platformData) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            ToolsHubScreen(
                bufferSize = 4096,
                audioQuality = AudioQuality.Standard,
                a4Frequency = 440f,
                noteStyle = NoteNameStyle.Scientific,
                isRecording = false,
                isPausing = false,
                onSelectFeature = {},
                onBufferSizeChange = {},
                onQualityChange = {},
                onStyleChange = {},
                onFrequencyChange = {}
            )
        }
    }
}
