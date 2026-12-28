package com.github.sor2171.audiodetectiontool.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.loudness_bar_dbfs
import audiodetectiontool.shared.generated.resources.loudness_bar_k
import audiodetectiontool.shared.generated.resources.loudness_crest
import audiodetectiontool.shared.generated.resources.loudness_elapsed
import audiodetectiontool.shared.generated.resources.loudness_integrated
import audiodetectiontool.shared.generated.resources.loudness_lra
import audiodetectiontool.shared.generated.resources.loudness_max_m
import audiodetectiontool.shared.generated.resources.loudness_max_s
import audiodetectiontool.shared.generated.resources.loudness_momentary
import audiodetectiontool.shared.generated.resources.loudness_on_target
import audiodetectiontool.shared.generated.resources.loudness_peak_clip
import audiodetectiontool.shared.generated.resources.loudness_peak_ok
import audiodetectiontool.shared.generated.resources.loudness_plr
import audiodetectiontool.shared.generated.resources.loudness_reset
import audiodetectiontool.shared.generated.resources.loudness_rms
import audiodetectiontool.shared.generated.resources.loudness_sample_peak
import audiodetectiontool.shared.generated.resources.loudness_short_term
import audiodetectiontool.shared.generated.resources.loudness_too_loud
import audiodetectiontool.shared.generated.resources.loudness_too_quiet
import audiodetectiontool.shared.generated.resources.loudness_trend_empty
import audiodetectiontool.shared.generated.resources.loudness_trend_title
import audiodetectiontool.shared.generated.resources.loudness_true_peak
import audiodetectiontool.shared.generated.resources.realtime_loudness
import audiodetectiontool.shared.generated.resources.status_listening
import audiodetectiontool.shared.generated.resources.status_paused
import audiodetectiontool.shared.generated.resources.status_standby
import io.github.sor2171.kaudioanalyser.entity.LoudnessTargetPreset
import io.github.sor2171.kaudioanalyser.entity.LoudnessUnit
import io.github.sor2171.kaudioanalyser.entity.NoteNameStyle
import com.github.sor2171.audiodetectiontool.core.service.AudioFileAnalyzer
import com.github.sor2171.audiodetectiontool.ui.component.ContinuousAudioRecorderController
import com.github.sor2171.audiodetectiontool.ui.component.LoudnessConfigBar
import com.github.sor2171.audiodetectiontool.ui.component.LoudnessLevelBar
import com.github.sor2171.audiodetectiontool.ui.component.LoudnessMetricGrid
import com.github.sor2171.audiodetectiontool.ui.component.LoudnessMetricTile
import com.github.sor2171.audiodetectiontool.ui.component.RecordButtons
import com.github.sor2171.audiodetectiontool.ui.component.SettingsDialog
import com.github.sor2171.audiodetectiontool.ui.component.ToolScreenLayout
import com.github.sor2171.audiodetectiontool.ui.component.WeightingSplCard
import com.github.sor2171.audiodetectiontool.ui.component.formatDbValue
import com.github.sor2171.audiodetectiontool.ui.component.formatDeltaLu
import com.github.sor2171.audiodetectiontool.ui.component.formatPositiveValue
import io.github.sor2171.kaudioanalyser.entity.LoudnessSnapshot
import io.github.sor2171.kaudioanalyser.entity.LoudnessTimelinePoint
import io.github.sor2171.kaudioanalyser.service.RealtimeLoudnessMeter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import space.kodio.core.AudioQuality
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

private const val MAX_TREND_POINTS = 60 // 60 seconds at 100 ms resolution
private val TrendBg = Color(0xFF0E1117)
private val TrendShortTermColor = Color(0xFF4CC9F0)
private val TrendMomentaryColor = Color(0xFF72EFDD)
private val TrendRmsColor = Color(0xFFFFB703)
private val TrendTargetColor = Color(0xFFFF595E)

@Composable
fun RealtimeLoudnessScreen(
    bufferSize: Int,
    audioQuality: AudioQuality,
    a4Frequency: Float,
    noteStyle: NoteNameStyle,
    loudnessUnit: LoudnessUnit,
    loudnessTarget: LoudnessTargetPreset,
    splCalibrationOffset: Float,
    isRecording: Boolean,
    isPausing: Boolean,
    onBufferSizeChange: (Int) -> Unit,
    onQualityChange: (AudioQuality) -> Unit,
    onStyleChange: (NoteNameStyle) -> Unit,
    onFrequencyChange: (Float) -> Unit,
    onLoudnessUnitChange: (LoudnessUnit) -> Unit,
    onLoudnessTargetChange: (LoudnessTargetPreset) -> Unit,
    onSplOffsetChange: (Float) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onPauseRecording: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val meter = remember(audioQuality) {
        RealtimeLoudnessMeter(
            sampleRate = audioQuality.format.sampleRate,
            channelCount = audioQuality.format.channels.count
        )
    }
    val meterMutex = remember(meter) { Mutex() }
    var snapshot by remember(meter) { mutableStateOf(LoudnessSnapshot.Empty) }
    val trendHistory = remember(meter) { mutableStateListOf<LoudnessTimelinePoint>() }
    var lastUiUpdateMark by remember(meter) { mutableStateOf(TimeSource.Monotonic.markNow()) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val resetStats: () -> Unit = {
        scope.launch {
            meterMutex.withLock {
                meter.reset()
            }
            snapshot = LoudnessSnapshot.Empty
            trendHistory.clear()
        }
    }

    ContinuousAudioRecorderController(
        isRecording = isRecording,
        isPausing = isPausing,
        audioQuality = audioQuality,
        onAudioBlock = { channels ->
            val completedPoints = ArrayList<LoudnessTimelinePoint>(4)
            val updated = meterMutex.withLock {
                meter.processBlock(
                    channels = channels,
                    onBlockCompleted = { pt -> completedPoints.add(pt) }
                )
            }
            val shouldEmit = completedPoints.isNotEmpty() || lastUiUpdateMark.elapsedNow() >= 50.milliseconds
            if (shouldEmit) {
                lastUiUpdateMark = TimeSource.Monotonic.markNow()
                withContext(Dispatchers.Main) {
                    snapshot = updated
                    if (completedPoints.isNotEmpty()) {
                        trendHistory.addAll(completedPoints)
                        val overflow = trendHistory.size - MAX_TREND_POINTS
                        if (overflow > 0) {
                            trendHistory.removeRange(0, overflow)
                        }
                    }
                }
            }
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

    val unitLabel = loudnessUnit.label
    val chCount = audioQuality.format.channels.count
    val subtitle = "${audioQuality.format.sampleRate} Hz · ${chCount}ch · $unitLabel"

    ToolScreenLayout(
        title = stringResource(Res.string.realtime_loudness),
        subtitle = subtitle,
        onBack = onBack,
        onOpenSettings = { showSettingsDialog = true },
        headerActions = {
            FilledTonalIconButton(
                onClick = resetStats,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = stringResource(Res.string.loudness_reset),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LoudnessConfigBar(
                unit = loudnessUnit,
                targetPreset = loudnessTarget,
                onUnitChange = onLoudnessUnitChange,
                onTargetChange = { preset ->
                    onLoudnessTargetChange(preset)
                    onLoudnessUnitChange(preset.defaultUnit)
                }
            )

            // Main real-time loudness dashboard card
            RealtimeLoudnessHeroCard(
                snapshot = snapshot,
                loudnessUnit = loudnessUnit,
                targetPreset = loudnessTarget,
                isRecording = isRecording,
                isPausing = isPausing
            )

            // Rolling 60-second real-time loudness trend chart
            RealtimeLoudnessTrendCard(
                history = trendHistory,
                targetPreset = loudnessTarget,
                unitLabel = unitLabel
            )

            // IEC 61672-1 A/C/Z weightings + calibrated approximate SPL
            WeightingSplCard(
                snapshot = snapshot,
                splOffsetDb = splCalibrationOffset,
                onSplOffsetChange = onSplOffsetChange
            )
        }

        RecordButtons(
            isRecording = isRecording,
            isPausing = isPausing,
            onStartRecording = onStartRecording,
            onStopRecording = onStopRecording,
            onPauseRecording = onPauseRecording,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 420.dp)
                .padding(top = 4.dp, bottom = 4.dp)
        )
    }
}

@Composable
private fun RealtimeLoudnessHeroCard(
    snapshot: LoudnessSnapshot,
    loudnessUnit: LoudnessUnit,
    targetPreset: LoudnessTargetPreset,
    isRecording: Boolean,
    isPausing: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val unitLabel = loudnessUnit.label
    val hasIntegrated = snapshot.integratedLufs > -99.5f
    val deltaLu = if (hasIntegrated) snapshot.integratedLufs - targetPreset.targetLufs else 0f
    val tpOver = snapshot.maxTruePeakDbTp > targetPreset.truePeakCeilingDbTp && snapshot.maxTruePeakDbTp > -99.5f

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
            // Top badges row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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

                if (hasIntegrated || snapshot.maxTruePeakDbTp > -99.5f) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (hasIntegrated) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = complianceColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = complianceText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = complianceColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (snapshot.maxTruePeakDbTp > -99.5f) {
                            val tpColor = if (tpOver) clipRed else okGreen
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = tpColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = stringResource(if (tpOver) Res.string.loudness_peak_clip else Res.string.loudness_peak_ok),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tpColor
                                )
                            }
                        }
                    }
                }
            }

            // Three primary hero loudness readouts: M / S / I
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compactHero = maxWidth < 360.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(if (compactHero) 8.dp else 10.dp)
                ) {
                    HeroLoudnessBox(
                        label = stringResource(Res.string.loudness_momentary),
                        value = formatDbValue(snapshot.momentaryLufs),
                        unit = unitLabel,
                        containerColor = colorScheme.surfaceContainerHigh,
                        valueColor = colorScheme.onSurface,
                        compact = compactHero,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    HeroLoudnessBox(
                        label = stringResource(Res.string.loudness_short_term),
                        value = formatDbValue(snapshot.shortTermLufs),
                        unit = unitLabel,
                        containerColor = colorScheme.surfaceContainerHigh,
                        valueColor = colorScheme.onSurface,
                        compact = compactHero,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    HeroLoudnessBox(
                        label = stringResource(Res.string.loudness_integrated),
                        value = formatDbValue(snapshot.integratedLufs),
                        unit = unitLabel,
                        containerColor = colorScheme.primaryContainer.copy(alpha = 0.65f),
                        valueColor = colorScheme.onPrimaryContainer,
                        compact = compactHero,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            // Dual dynamic level bars
            LoudnessLevelBar(
                label = stringResource(Res.string.loudness_bar_k),
                valueDb = snapshot.momentaryLufs,
                peakHoldDb = snapshot.maxMomentaryLufs,
                targetDb = targetPreset.targetLufs,
                unitLabel = unitLabel
            )
            LoudnessLevelBar(
                label = stringResource(Res.string.loudness_bar_dbfs),
                valueDb = snapshot.rmsDb,
                peakHoldDb = snapshot.maxTruePeakDbTp,
                ceilingDb = targetPreset.truePeakCeilingDbTp,
                unitLabel = "dBFS"
            )

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))

            // Responsive metrics grid (2x4 on phones, 4x2 on wide screens; uniform height across all tiles)
            LoudnessMetricGrid(
                items = listOf(
                    { tileModifier ->
                        LoudnessMetricTile(
                            label = stringResource(Res.string.loudness_rms),
                            value = formatDbValue(snapshot.rmsDb),
                            unit = "dBFS",
                            reserveSubLabelSpace = true,
                            modifier = tileModifier
                        )
                    },
                    { tileModifier ->
                        LoudnessMetricTile(
                            label = stringResource(Res.string.loudness_sample_peak),
                            value = formatDbValue(snapshot.samplePeakDb),
                            unit = "dBFS",
                            subLabel = "Max ${formatDbValue(snapshot.maxSamplePeakDb)}",
                            reserveSubLabelSpace = true,
                            modifier = tileModifier
                        )
                    },
                    { tileModifier ->
                        LoudnessMetricTile(
                            label = stringResource(Res.string.loudness_true_peak),
                            value = formatDbValue(snapshot.maxTruePeakDbTp),
                            unit = "dBTP",
                            accentColor = if (tpOver) clipRed else colorScheme.onSurface,
                            subLabel = "Cur ${formatDbValue(snapshot.truePeakDbTp)}",
                            reserveSubLabelSpace = true,
                            modifier = tileModifier
                        )
                    },
                    { tileModifier ->
                        LoudnessMetricTile(
                            label = stringResource(Res.string.loudness_lra),
                            value = formatPositiveValue(snapshot.loudnessRangeLu),
                            unit = "LU",
                            reserveSubLabelSpace = true,
                            modifier = tileModifier
                        )
                    },
                    { tileModifier ->
                        LoudnessMetricTile(
                            label = stringResource(Res.string.loudness_max_m),
                            value = formatDbValue(snapshot.maxMomentaryLufs),
                            unit = unitLabel,
                            reserveSubLabelSpace = true,
                            modifier = tileModifier
                        )
                    },
                    { tileModifier ->
                        LoudnessMetricTile(
                            label = stringResource(Res.string.loudness_max_s),
                            value = formatDbValue(snapshot.maxShortTermLufs),
                            unit = unitLabel,
                            reserveSubLabelSpace = true,
                            modifier = tileModifier
                        )
                    },
                    { tileModifier ->
                        LoudnessMetricTile(
                            label = stringResource(Res.string.loudness_crest),
                            value = formatPositiveValue(snapshot.crestFactorDb),
                            unit = "dB",
                            reserveSubLabelSpace = true,
                            modifier = tileModifier
                        )
                    },
                    { tileModifier ->
                        LoudnessMetricTile(
                            label = stringResource(Res.string.loudness_plr),
                            value = formatPositiveValue(snapshot.plrLu),
                            unit = "LU",
                            subLabel = "${stringResource(Res.string.loudness_elapsed)} ${AudioFileAnalyzer.formatTime(snapshot.elapsedSec)}",
                            reserveSubLabelSpace = true,
                            modifier = tileModifier
                        )
                    }
                )
            )
        }
    }
}

@Composable
private fun HeroLoudnessBox(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    unit: String,
    containerColor: Color,
    valueColor: Color,
    compact: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 10.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = valueColor.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = valueColor.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RealtimeLoudnessTrendCard(
    history: List<LoudnessTimelinePoint>,
    targetPreset: LoudnessTargetPreset,
    unitLabel: String
) {
    val colorScheme = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(Res.string.loudness_trend_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TrendLegendItem("S ($unitLabel)", TrendShortTermColor)
                    TrendLegendItem("M ($unitLabel)", TrendMomentaryColor)
                    TrendLegendItem("RMS", TrendRmsColor)
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
                shape = RoundedCornerShape(16.dp),
                color = TrendBg
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val yLabelStyle = TextStyle(
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val minDb = -60f
                        val maxDb = 0f
                        val plotTop = 10.dp.toPx()
                        val plotBottom = size.height - 10.dp.toPx()
                        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)

                        fun dbToY(db: Float): Float {
                            val norm = (db.coerceIn(minDb, maxDb) - minDb) / (maxDb - minDb)
                            return plotBottom - norm * plotHeight
                        }

                        val ticks = floatArrayOf(0f, -14f, -23f, -36f, -50f)
                        for (db in ticks) {
                            val y = dbToY(db)
                            drawLine(Color.White.copy(alpha = 0.1f), Offset(0f, y), Offset(size.width, y), 1f)
                            val lbl = textMeasurer.measure("${db.toInt()}", style = yLabelStyle)
                            drawText(lbl, topLeft = Offset(6.dp.toPx(), (y - lbl.size.height - 1f).coerceAtLeast(2f)))
                        }

                        val targetY = dbToY(targetPreset.targetLufs)
                        drawLine(
                            color = TrendTargetColor.copy(alpha = 0.8f),
                            start = Offset(0f, targetY),
                            end = Offset(size.width, targetY),
                            strokeWidth = 1.4.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )

                        if (history.size >= 2) {
                            val stepX = size.width / (MAX_TREND_POINTS - 1).coerceAtLeast(1)
                            val startOffsetIdx = (MAX_TREND_POINTS - history.size).coerceAtLeast(0)

                            fun drawSeries(color: Color, strokePx: Float, selector: (LoudnessTimelinePoint) -> Float) {
                                val path = Path()
                                var started = false
                                history.forEachIndexed { idx, p ->
                                    val v = selector(p)
                                    if (v <= -99f) {
                                        started = false
                                        return@forEachIndexed
                                    }
                                    val x = (startOffsetIdx + idx) * stepX
                                    val y = dbToY(v)
                                    if (!started) {
                                        path.moveTo(x, y)
                                        started = true
                                    } else {
                                        path.lineTo(x, y)
                                    }
                                }
                                drawPath(path, color, style = Stroke(strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }

                            drawSeries(TrendRmsColor.copy(alpha = 0.7f), 1.4.dp.toPx()) { it.rmsDb }
                            drawSeries(TrendMomentaryColor.copy(alpha = 0.65f), 1.5.dp.toPx()) { it.momentaryLufs }
                            drawSeries(TrendShortTermColor, 2.3.dp.toPx()) { it.shortTermLufs }
                        }
                    }

                    if (history.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.loudness_trend_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendLegendItem(label: String, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
