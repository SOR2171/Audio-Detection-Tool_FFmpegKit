package com.github.sor2171.audiodetectiontool.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.file_loudness
import audiodetectiontool.shared.generated.resources.loudness_analyzing
import audiodetectiontool.shared.generated.resources.loudness_crest
import audiodetectiontool.shared.generated.resources.loudness_integrated
import audiodetectiontool.shared.generated.resources.loudness_lra
import audiodetectiontool.shared.generated.resources.loudness_max_m
import audiodetectiontool.shared.generated.resources.loudness_max_s
import audiodetectiontool.shared.generated.resources.loudness_on_target
import audiodetectiontool.shared.generated.resources.loudness_peak_clip
import audiodetectiontool.shared.generated.resources.loudness_peak_ok
import audiodetectiontool.shared.generated.resources.loudness_plr
import audiodetectiontool.shared.generated.resources.loudness_range_full
import audiodetectiontool.shared.generated.resources.loudness_range_selected
import audiodetectiontool.shared.generated.resources.loudness_rms
import audiodetectiontool.shared.generated.resources.loudness_sample_peak
import audiodetectiontool.shared.generated.resources.loudness_too_loud
import audiodetectiontool.shared.generated.resources.loudness_too_quiet
import audiodetectiontool.shared.generated.resources.loudness_true_peak
import audiodetectiontool.shared.generated.resources.pause_audio
import audiodetectiontool.shared.generated.resources.play_audio
import audiodetectiontool.shared.generated.resources.stop_audio
import com.github.sor2171.audiodetectiontool.core.entity.LoadedAudioFile
import com.github.sor2171.audiodetectiontool.core.service.AudioFileAnalyzer
import com.github.sor2171.audiodetectiontool.ui.component.AudioFileBrowserContainer
import com.github.sor2171.audiodetectiontool.ui.component.AudioFilePlaybackEffect
import com.github.sor2171.audiodetectiontool.ui.component.LoudnessConfigBar
import com.github.sor2171.audiodetectiontool.ui.component.LoudnessLevelBar
import com.github.sor2171.audiodetectiontool.ui.component.LoudnessMetricGrid
import com.github.sor2171.audiodetectiontool.ui.component.LoudnessMetricTile
import com.github.sor2171.audiodetectiontool.ui.component.LoudnessTimelineCard
import com.github.sor2171.audiodetectiontool.ui.component.SettingsDialog
import com.github.sor2171.audiodetectiontool.ui.component.ToolScreenLayout
import com.github.sor2171.audiodetectiontool.ui.component.WeightingSplCard
import com.github.sor2171.audiodetectiontool.ui.component.formatDbValue
import com.github.sor2171.audiodetectiontool.ui.component.formatDeltaLu
import com.github.sor2171.audiodetectiontool.ui.component.formatPositiveValue
import io.github.sor2171.kaudioanalyser.entity.FileLoudnessReport
import io.github.sor2171.kaudioanalyser.entity.LoudnessSnapshot
import io.github.sor2171.kaudioanalyser.entity.LoudnessTargetPreset
import io.github.sor2171.kaudioanalyser.entity.LoudnessUnit
import io.github.sor2171.kaudioanalyser.entity.NoteNameStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import space.kodio.core.AudioQuality
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun FileLoudnessScreen(
    loadedAudio: LoadedAudioFile?,
    cachedFullReport: FileLoudnessReport? = null,
    onFullReportComputed: (FileLoudnessReport?) -> Unit = {},
    isLoading: Boolean,
    errorMessage: String?,
    bufferSize: Int,
    audioQuality: AudioQuality,
    a4Frequency: Float,
    noteStyle: NoteNameStyle,
    loudnessUnit: LoudnessUnit,
    loudnessTarget: LoudnessTargetPreset,
    splCalibrationOffset: Float,
    onPickFile: () -> Unit,
    onOpenFileControl: () -> Unit,
    onBufferSizeChange: (Int) -> Unit,
    onQualityChange: (AudioQuality) -> Unit,
    onStyleChange: (NoteNameStyle) -> Unit,
    onFrequencyChange: (Float) -> Unit,
    onLoudnessUnitChange: (LoudnessUnit) -> Unit,
    onLoudnessTargetChange: (LoudnessTargetPreset) -> Unit,
    onSplOffsetChange: (Float) -> Unit,
    onBack: (() -> Unit)? = null
) {
    var showSettingsDialog by remember { mutableStateOf(false) }

    var fullReport by remember { mutableStateOf(cachedFullReport) }
    var selectedReport by remember { mutableStateOf(cachedFullReport) }
    var isAnalyzing by remember { mutableStateOf(false) }

    var selectionStartSec by remember { mutableFloatStateOf(0f) }
    var selectionEndSec by remember { mutableFloatStateOf(loadedAudio?.durationSec ?: 0f) }

    var currentTimeSec by remember { mutableFloatStateOf(0f) }
    var playOriginSec by remember { mutableFloatStateOf(0f) }
    var isPlaying by remember { mutableStateOf(false) }
    var seekGeneration by remember { mutableIntStateOf(0) }

    // Reuse cached full-file loudness report across tab switches; compute once per loadedAudio
    LaunchedEffect(loadedAudio, cachedFullReport) {
        isPlaying = false
        currentTimeSec = 0f
        playOriginSec = 0f
        if (loadedAudio == null) {
            fullReport = null
            selectedReport = null
            selectionStartSec = 0f
            selectionEndSec = 0f
            isAnalyzing = false
            return@LaunchedEffect
        }
        selectionStartSec = 0f
        selectionEndSec = loadedAudio.durationSec
        if (cachedFullReport != null) {
            fullReport = cachedFullReport
            selectedReport = cachedFullReport
            isAnalyzing = false
            return@LaunchedEffect
        }
        isAnalyzing = true
        val report = withContext(Dispatchers.Default) {
            AudioFileAnalyzer.analyzeLoudness(
                audio = loadedAudio,
                startSec = 0f,
                endSec = loadedAudio.durationSec,
                maxTimelinePoints = 600
            )
        }
        fullReport = report
        selectedReport = report
        onFullReportComputed(report)
        isAnalyzing = false
    }

    // Recompute summary when user narrows the selected range (debounced for smooth handle dragging)
    LaunchedEffect(loadedAudio, selectionStartSec, selectionEndSec, fullReport) {
        val audio = loadedAudio ?: return@LaunchedEffect
        val base = fullReport ?: return@LaunchedEffect
        val isFullRange = selectionStartSec <= 0.05f && selectionEndSec >= audio.durationSec - 0.05f
        if (isFullRange) {
            selectedReport = base
            return@LaunchedEffect
        }
        delay(120.milliseconds)
        isAnalyzing = true
        selectedReport = withContext(Dispatchers.Default) {
            AudioFileAnalyzer.analyzeLoudness(
                audio = audio,
                startSec = selectionStartSec,
                endSec = selectionEndSec,
                maxTimelinePoints = 400
            )
        }
        isAnalyzing = false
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

    val headerSubtitle = loadedAudio?.let { audio ->
        "${audio.codecName} · ${audio.originalSampleRate} Hz · ${audio.channels}ch · ${AudioFileAnalyzer.formatTime(audio.durationSec)}"
    } ?: loudnessUnit.label

    ToolScreenLayout(
        title = stringResource(Res.string.file_loudness),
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
            emptyIcon = Icons.Rounded.Equalizer,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { audio ->
            val isFullRange = selectionStartSec <= 0.05f && selectionEndSec >= audio.durationSec - 0.05f
            val summary = selectedReport?.summary ?: LoudnessSnapshot.Empty

            LoudnessConfigBar(
                unit = loudnessUnit,
                targetPreset = loudnessTarget,
                onUnitChange = onLoudnessUnitChange,
                onTargetChange = { preset ->
                    onLoudnessTargetChange(preset)
                    onLoudnessUnitChange(preset.defaultUnit)
                }
            )

            FileLoudnessSummaryCard(
                summary = summary,
                isAnalyzing = isAnalyzing,
                isFullRange = isFullRange,
                rangeStartSec = selectionStartSec,
                rangeEndSec = selectionEndSec,
                loudnessUnit = loudnessUnit,
                targetPreset = loudnessTarget
            )

            LoudnessTimelineCard(
                timeline = fullReport?.timeline.orEmpty(),
                durationSec = audio.durationSec,
                selectionStartSec = selectionStartSec,
                selectionEndSec = selectionEndSec,
                currentTimeSec = currentTimeSec,
                isPlaying = isPlaying,
                loudnessUnit = loudnessUnit,
                targetPreset = loudnessTarget,
                onSelectionChange = { start, end ->
                    selectionStartSec = start
                    selectionEndSec = end
                },
                onSeek = { targetSec ->
                    val clamped = targetSec.coerceIn(0f, audio.durationSec)
                    currentTimeSec = clamped
                    playOriginSec = clamped
                    if (isPlaying) seekGeneration++
                }
            )

            // Playback transport buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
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
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp),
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
                    onClick = {
                        isPlaying = false
                        currentTimeSec = 0f
                        playOriginSec = 0f
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.stop_audio),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            WeightingSplCard(
                snapshot = summary,
                splOffsetDb = splCalibrationOffset,
                onSplOffsetChange = onSplOffsetChange
            )
        }
    }
}

@Composable
private fun FileLoudnessSummaryCard(
    summary: LoudnessSnapshot,
    isAnalyzing: Boolean,
    isFullRange: Boolean,
    rangeStartSec: Float,
    rangeEndSec: Float,
    loudnessUnit: LoudnessUnit,
    targetPreset: LoudnessTargetPreset
) {
    val colorScheme = MaterialTheme.colorScheme
    val unitLabel = loudnessUnit.label
    val hasIntegrated = summary.integratedLufs > -99.5f
    val deltaLu = if (hasIntegrated) summary.integratedLufs - targetPreset.targetLufs else 0f
    val tpOver = summary.maxTruePeakDbTp > targetPreset.truePeakCeilingDbTp && summary.maxTruePeakDbTp > -99.5f

    val okGreen = Color(0xFF2EA043)
    val warnAmber = Color(0xFFD29922)
    val clipRed = Color(0xFFE5484D)

    val complianceColor = when {
        !hasIntegrated -> colorScheme.onSurfaceVariant
        abs(deltaLu) <= 1.0f -> okGreen
        deltaLu > 1.0f -> clipRed
        else -> warnAmber
    }
    val complianceText = when {
        !hasIntegrated -> "--"
        abs(deltaLu) <= 1.0f -> "${stringResource(Res.string.loudness_on_target)} (${formatDeltaLu(deltaLu)})"
        deltaLu > 1.0f -> "${stringResource(Res.string.loudness_too_loud)} (${formatDeltaLu(deltaLu)})"
        else -> "${stringResource(Res.string.loudness_too_quiet)} (${formatDeltaLu(deltaLu)})"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.surfaceContainerHigh
                ) {
                    val scopeLabel = if (isFullRange) {
                        stringResource(Res.string.loudness_range_full)
                    } else {
                        "${stringResource(Res.string.loudness_range_selected)} · ${AudioFileAnalyzer.formatTime(rangeStartSec)}–${AudioFileAnalyzer.formatTime(rangeEndSec)}"
                    }
                    Text(
                        text = if (isAnalyzing) stringResource(Res.string.loudness_analyzing) else scopeLabel,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                if (isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }

            // Primary summary row: Integrated Loudness & True Peak
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compactSummary = maxWidth < 380.dp
                val valueStyle = if (compactSummary) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.headlineLarge
                }
                val boxPadding = if (compactSummary) 12.dp else 14.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(if (compactSummary) 8.dp else 12.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(if (compactSummary) 1f else 1.15f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(20.dp),
                        color = colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        Column(
                            modifier = Modifier.padding(boxPadding),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.loudness_integrated),
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = formatDbValue(summary.integratedLufs),
                                    style = valueStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = unitLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                    modifier = Modifier.padding(bottom = 3.dp),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (hasIntegrated) {
                                Text(
                                    text = complianceText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = complianceColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(if (compactSummary) 1f else 0.85f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(20.dp),
                        color = if (tpOver) clipRed.copy(alpha = 0.14f) else colorScheme.surfaceContainerHigh
                    ) {
                        Column(
                            modifier = Modifier.padding(boxPadding),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.loudness_true_peak),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (tpOver) clipRed else colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = formatDbValue(summary.maxTruePeakDbTp),
                                    style = valueStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tpOver) clipRed else colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "dBTP",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (tpOver) clipRed else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 3.dp),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (summary.maxTruePeakDbTp > -99.5f) {
                                Text(
                                    text = stringResource(if (tpOver) Res.string.loudness_peak_clip else Res.string.loudness_peak_ok) +
                                        " (${formatDbValue(targetPreset.truePeakCeilingDbTp)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (tpOver) clipRed else okGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            LoudnessLevelBar(
                label = stringResource(Res.string.loudness_integrated),
                valueDb = summary.integratedLufs,
                peakHoldDb = summary.maxMomentaryLufs,
                targetDb = targetPreset.targetLufs,
                unitLabel = unitLabel
            )

            LoudnessLevelBar(
                label = stringResource(Res.string.loudness_rms),
                valueDb = summary.rmsDb,
                peakHoldDb = summary.maxTruePeakDbTp,
                ceilingDb = targetPreset.truePeakCeilingDbTp,
                unitLabel = "dBFS"
            )

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth >= 520.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LoudnessMetricTile(
                                label = stringResource(Res.string.loudness_rms),
                                value = formatDbValue(summary.rmsDb),
                                unit = "dBFS",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            LoudnessMetricTile(
                                label = stringResource(Res.string.loudness_sample_peak),
                                value = formatDbValue(summary.maxSamplePeakDb),
                                unit = "dBFS",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            LoudnessMetricTile(
                                label = stringResource(Res.string.loudness_lra),
                                value = formatPositiveValue(summary.loudnessRangeLu),
                                unit = "LU",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LoudnessMetricTile(
                                label = stringResource(Res.string.loudness_max_m),
                                value = formatDbValue(summary.maxMomentaryLufs),
                                unit = unitLabel,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            LoudnessMetricTile(
                                label = stringResource(Res.string.loudness_max_s),
                                value = formatDbValue(summary.maxShortTermLufs),
                                unit = unitLabel,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            LoudnessMetricTile(
                                label = stringResource(Res.string.loudness_crest),
                                value = formatPositiveValue(summary.crestFactorDb),
                                unit = "dB",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            LoudnessMetricTile(
                                label = stringResource(Res.string.loudness_plr),
                                value = formatPositiveValue(summary.plrLu),
                                unit = "LU",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                } else {
                    LoudnessMetricGrid(
                        items = listOf(
                            { tileModifier ->
                                LoudnessMetricTile(
                                    label = stringResource(Res.string.loudness_rms),
                                    value = formatDbValue(summary.rmsDb),
                                    unit = "dBFS",
                                    modifier = tileModifier
                                )
                            },
                            { tileModifier ->
                                LoudnessMetricTile(
                                    label = stringResource(Res.string.loudness_sample_peak),
                                    value = formatDbValue(summary.maxSamplePeakDb),
                                    unit = "dBFS",
                                    modifier = tileModifier
                                )
                            },
                            { tileModifier ->
                                LoudnessMetricTile(
                                    label = stringResource(Res.string.loudness_lra),
                                    value = formatPositiveValue(summary.loudnessRangeLu),
                                    unit = "LU",
                                    modifier = tileModifier
                                )
                            },
                            { tileModifier ->
                                LoudnessMetricTile(
                                    label = stringResource(Res.string.loudness_max_m),
                                    value = formatDbValue(summary.maxMomentaryLufs),
                                    unit = unitLabel,
                                    modifier = tileModifier
                                )
                            },
                            { tileModifier ->
                                LoudnessMetricTile(
                                    label = stringResource(Res.string.loudness_max_s),
                                    value = formatDbValue(summary.maxShortTermLufs),
                                    unit = unitLabel,
                                    modifier = tileModifier
                                )
                            },
                            { tileModifier ->
                                LoudnessMetricTile(
                                    label = stringResource(Res.string.loudness_crest),
                                    value = formatPositiveValue(summary.crestFactorDb),
                                    unit = "dB",
                                    modifier = tileModifier
                                )
                            },
                            { tileModifier ->
                                LoudnessMetricTile(
                                    label = stringResource(Res.string.loudness_plr),
                                    value = formatPositiveValue(summary.plrLu),
                                    unit = "LU",
                                    modifier = tileModifier
                                )
                            }
                        )
                    )
                }
            }
        }
    }
}
