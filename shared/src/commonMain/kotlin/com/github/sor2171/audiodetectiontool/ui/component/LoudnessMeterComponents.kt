package com.github.sor2171.audiodetectiontool.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.loudness_leq
import audiodetectiontool.shared.generated.resources.loudness_lmax
import audiodetectiontool.shared.generated.resources.loudness_lpeak
import audiodetectiontool.shared.generated.resources.loudness_spl_approx
import audiodetectiontool.shared.generated.resources.loudness_spl_offset
import audiodetectiontool.shared.generated.resources.loudness_spl_offset_hint
import audiodetectiontool.shared.generated.resources.loudness_spl_reset
import audiodetectiontool.shared.generated.resources.loudness_target
import audiodetectiontool.shared.generated.resources.loudness_unit
import audiodetectiontool.shared.generated.resources.loudness_weighting_a
import audiodetectiontool.shared.generated.resources.loudness_weighting_c
import audiodetectiontool.shared.generated.resources.loudness_weighting_section
import audiodetectiontool.shared.generated.resources.loudness_weighting_z
import audiodetectiontool.shared.generated.resources.preset_atsc_a85
import audiodetectiontool.shared.generated.resources.preset_ebu_r128
import audiodetectiontool.shared.generated.resources.preset_podcast
import audiodetectiontool.shared.generated.resources.preset_streaming
import io.github.sor2171.kaudioanalyser.entity.LoudnessTargetPreset
import io.github.sor2171.kaudioanalyser.entity.LoudnessUnit
import io.github.sor2171.kaudioanalyser.entity.LoudnessSnapshot
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SILENCE_THRESHOLD_DB = -99.5f

fun formatDbValue(value: Float, decimals: Int = 1): String {
    if (!value.isFinite() || value <= SILENCE_THRESHOLD_DB) return "-∞"
    val factor = if (decimals == 2) 100f else 10f
    val scaled = (value * factor).roundToInt()
    val sign = if (scaled < 0) "-" else ""
    val absScaled = abs(scaled)
    val intPart = absScaled / factor.toInt()
    val fracPart = (absScaled % factor.toInt()).toString().padStart(decimals, '0')
    return "$sign$intPart.$fracPart"
}

fun formatSplValue(dbfs: Float, offsetDb: Float): String {
    if (!dbfs.isFinite() || dbfs <= SILENCE_THRESHOLD_DB) return "--.-"
    val spl = (dbfs + offsetDb).coerceAtLeast(0f)
    return formatPositiveValue(spl, 1)
}

fun formatPositiveValue(value: Float, decimals: Int = 1): String {
    if (!value.isFinite()) return "--"
    val factor = if (decimals == 2) 100f else 10f
    val scaled = (value.coerceAtLeast(0f) * factor).roundToInt()
    val intPart = scaled / factor.toInt()
    val fracPart = (scaled % factor.toInt()).toString().padStart(decimals, '0')
    return "$intPart.$fracPart"
}

fun formatDeltaLu(delta: Float): String {
    if (!delta.isFinite()) return "-- LU"
    val scaled = (delta * 10f).roundToInt()
    val sign = when {
        scaled > 0 -> "+"
        scaled < 0 -> "-"
        else -> ""
    }
    val absVal = abs(scaled)
    return "$sign${absVal / 10}.${absVal % 10} LU"
}

private val OrderedTargetPresets = listOf(
    LoudnessTargetPreset.Streaming,
    LoudnessTargetPreset.Podcast,
    LoudnessTargetPreset.EbuR128,
    LoudnessTargetPreset.AtscA85
)

@Composable
fun targetPresetLabel(preset: LoudnessTargetPreset): String = when (preset) {
    LoudnessTargetPreset.Streaming -> stringResource(Res.string.preset_streaming)
    LoudnessTargetPreset.Podcast -> stringResource(Res.string.preset_podcast)
    LoudnessTargetPreset.EbuR128 -> stringResource(Res.string.preset_ebu_r128)
    LoudnessTargetPreset.AtscA85 -> stringResource(Res.string.preset_atsc_a85)
}

@Composable
fun LoudnessConfigBar(
    unit: LoudnessUnit,
    targetPreset: LoudnessTargetPreset,
    onUnitChange: (LoudnessUnit) -> Unit,
    onTargetChange: (LoudnessTargetPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.loudness_unit),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
                LoudnessUnit.entries.forEach { option ->
                    FilterChip(
                        selected = unit == option,
                        onClick = { onUnitChange(option) },
                        label = { Text(option.label, style = MaterialTheme.typography.labelMedium) },
                        elevation = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colorScheme.surface
                        ),
                        modifier = Modifier.height(32.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.loudness_target),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
                OrderedTargetPresets.forEach { preset ->
                    FilterChip(
                        selected = targetPreset == preset,
                        onClick = { onTargetChange(preset) },
                        label = {
                            Text(
                                text = "${targetPresetLabel(preset)} ${preset.targetLufs.toInt()}",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        },
                        elevation = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colorScheme.surface
                        ),
                        modifier = Modifier.height(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LoudnessLevelBar(
    label: String,
    valueDb: Float,
    unitLabel: String,
    modifier: Modifier = Modifier,
    peakHoldDb: Float = LoudnessSnapshot.SILENCE_DB,
    minDb: Float = -60f,
    maxDb: Float = 0f,
    targetDb: Float? = null,
    ceilingDb: Float? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val span = (maxDb - minDb).coerceAtLeast(1f)
    val targetFraction = ((valueDb - minDb) / span).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = if (valueDb <= SILENCE_THRESHOLD_DB) 0f else targetFraction,
        animationSpec = tween(durationMillis = 80),
        label = "LoudnessBarFill"
    )
    val peakFraction = if (peakHoldDb > SILENCE_THRESHOLD_DB) {
        ((peakHoldDb - minDb) / span).coerceIn(0f, 1f)
    } else {
        -1f
    }
    val isOverCeiling = ceilingDb != null && peakHoldDb > ceilingDb && peakHoldDb > SILENCE_THRESHOLD_DB
    val trackColor = colorScheme.surfaceContainerHighest
    val okGreen = Color(0xFF2EA043)
    val warnAmber = Color(0xFFD29922)
    val clipRed = Color(0xFFE5484D)
    val primaryBlue = colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant
            )
            Text(
                text = "${formatDbValue(valueDb)} $unitLabel",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (isOverCeiling) clipRed else colorScheme.onSurface
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val radius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
            drawRoundRect(color = trackColor, cornerRadius = radius)

            val fillWidth = size.width * animatedFraction
            if (fillWidth > 1f) {
                val brush = Brush.horizontalGradient(
                    0.0f to primaryBlue,
                    0.62f to okGreen,
                    0.85f to warnAmber,
                    1.0f to clipRed,
                    startX = 0f,
                    endX = size.width
                )
                drawRoundRect(
                    brush = brush,
                    size = Size(fillWidth, size.height),
                    cornerRadius = radius
                )
            }

            // Target loudness vertical tick
            if (targetDb != null) {
                val tx = (((targetDb - minDb) / span).coerceIn(0f, 1f)) * size.width
                drawLine(
                    color = colorScheme.onSurface.copy(alpha = 0.85f),
                    start = Offset(tx, -2.dp.toPx()),
                    end = Offset(tx, size.height + 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )
            }

            // Ceiling line (e.g. True Peak limit)
            if (ceilingDb != null) {
                val cx = (((ceilingDb - minDb) / span).coerceIn(0f, 1f)) * size.width
                drawLine(
                    color = clipRed.copy(alpha = 0.9f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, size.height),
                    strokeWidth = 1.5.dp.toPx()
                )
            }

            // Peak hold marker
            if (peakFraction >= 0f) {
                val px = (peakFraction * size.width).coerceIn(1.dp.toPx(), size.width - 1.dp.toPx())
                drawRect(
                    color = if (isOverCeiling) clipRed else colorScheme.onSurface,
                    topLeft = Offset(px - 1.5.dp.toPx(), -1.dp.toPx()),
                    size = Size(3.dp.toPx(), size.height + 2.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun LoudnessMetricTile(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.onSurface,
    subLabel: String? = null,
    reserveSubLabelSpace: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    softWrap = false
                )
                if (unit.isNotEmpty()) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (reserveSubLabelSpace) {
                Text(
                    text = " ",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
        }
    }
}

@Composable
fun LoudnessMetricGrid(
    items: List<@Composable (Modifier) -> Unit>,
    modifier: Modifier = Modifier,
    wideColumns: Int = 4,
    compactColumns: Int = 2,
    wideBreakpoint: Dp = 520.dp,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= wideBreakpoint) wideColumns else compactColumns
        val rows = items.chunked(columns)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing)
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(horizontalSpacing)
                ) {
                    rowItems.forEach { item ->
                        item(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun WeightingSplCard(
    snapshot: LoudnessSnapshot,
    splOffsetDb: Float,
    onSplOffsetChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val leqLabel = stringResource(Res.string.loudness_leq)
    val lmaxLabel = stringResource(Res.string.loudness_lmax)
    val lpeakLabel = stringResource(Res.string.loudness_lpeak)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(Res.string.loudness_weighting_section),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface
                    )
                }
            }

            // A / C / Z responsive cards (3 columns on wide screens, stacked horizontal rows on narrow phones)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useColumns = maxWidth >= 420.dp
                if (useColumns) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WeightingColumnTile(
                            title = stringResource(Res.string.loudness_weighting_a),
                            splText = formatSplValue(snapshot.aWeightedRmsDb, splOffsetDb),
                            splUnit = "dB(A)",
                            dbfsText = "${formatDbValue(snapshot.aWeightedRmsDb)} dBFS(A)",
                            stat1 = "$leqLabel ${formatDbValue(snapshot.aWeightedLeqDb)}",
                            stat2 = "$lmaxLabel ${formatDbValue(snapshot.aWeightedMaxDb)}",
                            accent = colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        WeightingColumnTile(
                            title = stringResource(Res.string.loudness_weighting_c),
                            splText = formatSplValue(snapshot.cWeightedRmsDb, splOffsetDb),
                            splUnit = "dB(C)",
                            dbfsText = "${formatDbValue(snapshot.cWeightedRmsDb)} dBFS(C)",
                            stat1 = "$leqLabel ${formatDbValue(snapshot.cWeightedLeqDb)}",
                            stat2 = "$lpeakLabel ${formatDbValue(snapshot.cWeightedMaxPeakDb)}",
                            accent = colorScheme.secondary,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        WeightingColumnTile(
                            title = stringResource(Res.string.loudness_weighting_z),
                            splText = formatSplValue(snapshot.rmsDb, splOffsetDb),
                            splUnit = "dB(Z)",
                            dbfsText = "${formatDbValue(snapshot.rmsDb)} dBFS(Z)",
                            stat1 = "$leqLabel ${formatDbValue(snapshot.zWeightedLeqDb)}",
                            stat2 = "$lpeakLabel ${formatDbValue(snapshot.maxSamplePeakDb)}",
                            accent = colorScheme.tertiary,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeightingRowTile(
                            title = stringResource(Res.string.loudness_weighting_a),
                            splText = formatSplValue(snapshot.aWeightedRmsDb, splOffsetDb),
                            splUnit = "dB(A)",
                            dbfsText = "${formatDbValue(snapshot.aWeightedRmsDb)} dBFS(A)",
                            stat1 = "$leqLabel ${formatDbValue(snapshot.aWeightedLeqDb)}",
                            stat2 = "$lmaxLabel ${formatDbValue(snapshot.aWeightedMaxDb)}",
                            accent = colorScheme.primary
                        )
                        WeightingRowTile(
                            title = stringResource(Res.string.loudness_weighting_c),
                            splText = formatSplValue(snapshot.cWeightedRmsDb, splOffsetDb),
                            splUnit = "dB(C)",
                            dbfsText = "${formatDbValue(snapshot.cWeightedRmsDb)} dBFS(C)",
                            stat1 = "$leqLabel ${formatDbValue(snapshot.cWeightedLeqDb)}",
                            stat2 = "$lpeakLabel ${formatDbValue(snapshot.cWeightedMaxPeakDb)}",
                            accent = colorScheme.secondary
                        )
                        WeightingRowTile(
                            title = stringResource(Res.string.loudness_weighting_z),
                            splText = formatSplValue(snapshot.rmsDb, splOffsetDb),
                            splUnit = "dB(Z)",
                            dbfsText = "${formatDbValue(snapshot.rmsDb)} dBFS(Z)",
                            stat1 = "$leqLabel ${formatDbValue(snapshot.zWeightedLeqDb)}",
                            stat2 = "$lpeakLabel ${formatDbValue(snapshot.maxSamplePeakDb)}",
                            accent = colorScheme.tertiary
                        )
                    }
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))

            // Calibration offset bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${stringResource(Res.string.loudness_spl_offset)}: +${splOffsetDb.roundToInt()} dB",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(Res.string.loudness_spl_offset_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onSplOffsetChange((splOffsetDb - 1f).coerceIn(60f, 130f)) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease offset", modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { onSplOffsetChange((splOffsetDb + 1f).coerceIn(60f, 130f)) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase offset", modifier = Modifier.size(16.dp))
                        }
                        TextButton(onClick = { onSplOffsetChange(94f) }) {
                            Text(
                                text = stringResource(Res.string.loudness_spl_reset),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                Slider(
                    value = splOffsetDb,
                    onValueChange = { onSplOffsetChange(it.roundToInt().toFloat().coerceIn(60f, 130f)) },
                    valueRange = 60f..130f,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun WeightingColumnTile(
    title: String,
    splText: String,
    splUnit: String,
    dbfsText: String,
    stat1: String,
    stat2: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(Res.string.loudness_spl_approx),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = splText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(Modifier.width(1.dp))
                Text(
                    text = splUnit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 1.dp),
                    maxLines = 1
                )
            }
            Text(
                text = dbfsText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stat1,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stat2,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WeightingRowTile(
    title: String,
    splText: String,
    splUnit: String,
    dbfsText: String,
    stat1: String,
    stat2: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(Res.string.loudness_spl_approx),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1
                    )
                }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = splText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = splUnit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = dbfsText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = stat1,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1
                )
                Text(
                    text = stat2,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }
    }
}
