package com.github.sor2171.audiodetectiontool.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.end_time
import audiodetectiontool.shared.generated.resources.invalid_time_range
import audiodetectiontool.shared.generated.resources.loudness_playhead_readout
import audiodetectiontool.shared.generated.resources.loudness_timeline_hint
import audiodetectiontool.shared.generated.resources.select_full_range
import audiodetectiontool.shared.generated.resources.selected_duration
import audiodetectiontool.shared.generated.resources.start_time
import audiodetectiontool.shared.generated.resources.zoom_fit
import io.github.sor2171.kaudioanalyser.entity.LoudnessTargetPreset
import io.github.sor2171.kaudioanalyser.entity.LoudnessUnit
import com.github.sor2171.audiodetectiontool.core.service.AudioFileAnalyzer
import io.github.sor2171.kaudioanalyser.entity.LoudnessTimelinePoint
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

private val LoudnessViewportBg = Color(0xFF0E1117)
private val ShortTermColor = Color(0xFF4CC9F0)
private val MomentaryColor = Color(0xFF72EFDD)
private val RmsCurveColor = Color(0xFFFFB703)
private val AWeightedCurveColor = Color(0xFFB388FF)
private val TargetLineColor = Color(0xFFFF595E)

private const val MIN_DB = -60f
private const val MAX_DB = 0f
private const val MIN_SPAN_SEC = 0.2f
private const val MAX_ZOOM = 32f

private enum class LoudnessDragMode {
    None,
    StartHandle,
    EndHandle,
    PanOrScrub
}

@Composable
fun LoudnessTimelineCard(
    timeline: List<LoudnessTimelinePoint>,
    durationSec: Float,
    selectionStartSec: Float,
    selectionEndSec: Float,
    currentTimeSec: Float,
    isPlaying: Boolean,
    loudnessUnit: LoudnessUnit,
    targetPreset: LoudnessTargetPreset,
    onSelectionChange: (startSec: Float, endSec: Float) -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    var zoom by remember(durationSec) { mutableFloatStateOf(1f) }
    var viewStartSec by remember(durationSec) { mutableFloatStateOf(0f) }
    var canvasWidthPx by remember { mutableFloatStateOf(1f) }

    var showShortTerm by remember { mutableStateOf(true) }
    var showMomentary by remember { mutableStateOf(true) }
    var showRms by remember { mutableStateOf(true) }
    var showAWeighted by remember { mutableStateOf(false) }

    val safeDuration = durationSec.coerceAtLeast(MIN_SPAN_SEC)
    val visibleDuration = (safeDuration / zoom).coerceIn(MIN_SPAN_SEC, safeDuration)
    val maxViewStart = (safeDuration - visibleDuration).coerceAtLeast(0f)
    val clampedViewStart = viewStartSec.coerceIn(0f, maxViewStart)
    val viewEndSec = (clampedViewStart + visibleDuration).coerceAtMost(safeDuration)

    val latestDuration by rememberUpdatedState(safeDuration)
    val latestStart by rememberUpdatedState(selectionStartSec)
    val latestEnd by rememberUpdatedState(selectionEndSec)
    val latestZoom by rememberUpdatedState(zoom)
    val latestViewStart by rememberUpdatedState(clampedViewStart)
    val latestOnSelectionChange by rememberUpdatedState(onSelectionChange)
    val latestOnSeek by rememberUpdatedState(onSeek)

    var startText by remember(durationSec) { mutableStateOf(AudioFileAnalyzer.formatTime(selectionStartSec)) }
    var endText by remember(durationSec) { mutableStateOf(AudioFileAnalyzer.formatTime(selectionEndSec)) }
    var startError by remember { mutableStateOf(false) }
    var endError by remember { mutableStateOf(false) }

    LaunchedEffect(selectionStartSec) {
        val parsed = AudioFileAnalyzer.parseTime(startText)
        if (parsed == null || abs(parsed - selectionStartSec) > 0.05f) {
            startText = AudioFileAnalyzer.formatTime(selectionStartSec)
            startError = false
        }
    }

    LaunchedEffect(selectionEndSec) {
        val parsed = AudioFileAnalyzer.parseTime(endText)
        if (parsed == null || abs(parsed - selectionEndSec) > 0.05f) {
            endText = AudioFileAnalyzer.formatTime(selectionEndSec)
            endError = false
        }
    }

    LaunchedEffect(currentTimeSec, isPlaying, zoom) {
        if (isPlaying && zoom > 1.01f) {
            val vis = (safeDuration / zoom).coerceIn(MIN_SPAN_SEC, safeDuration)
            val maxStart = (safeDuration - vis).coerceAtLeast(0f)
            if (currentTimeSec > viewStartSec + vis * 0.92f) {
                viewStartSec = (currentTimeSec - vis * 0.15f).coerceIn(0f, maxStart)
            } else if (currentTimeSec < viewStartSec) {
                viewStartSec = currentTimeSec.coerceIn(0f, maxStart)
            }
        }
    }

    fun applyZoom(newZoom: Float, anchorFraction: Float = 0.5f) {
        val clampedZoom = newZoom.coerceIn(1f, MAX_ZOOM)
        val oldVisible = (latestDuration / latestZoom).coerceIn(MIN_SPAN_SEC, latestDuration)
        val newVisible = (latestDuration / clampedZoom).coerceIn(MIN_SPAN_SEC, latestDuration)
        val anchor = anchorFraction.coerceIn(0f, 1f)
        val anchorTime = latestViewStart + anchor * oldVisible
        val nextStart = (anchorTime - anchor * newVisible)
            .coerceIn(0f, (latestDuration - newVisible).coerceAtLeast(0f))
        zoom = clampedZoom
        viewStartSec = nextStart
    }

    fun ensureTimeVisible(timeSec: Float) {
        val vis = (latestDuration / zoom).coerceIn(MIN_SPAN_SEC, latestDuration)
        val maxStart = (latestDuration - vis).coerceAtLeast(0f)
        if (timeSec < viewStartSec || timeSec > viewStartSec + vis) {
            viewStartSec = (timeSec - vis * 0.3f).coerceIn(0f, maxStart)
        }
    }

    val handleHitSlopPx = with(density) { 26.dp.toPx() }
    val minSpan = MIN_SPAN_SEC.coerceAtMost(safeDuration)

    // Nearest timeline point at playhead for live cursor readout
    val cursorPoint = remember(timeline, currentTimeSec) {
        if (timeline.isEmpty()) null
        else timeline.minByOrNull { abs(it.timeSec - currentTimeSec) }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top controls row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "${AudioFileAnalyzer.formatTime(clampedViewStart)} – ${AudioFileAnalyzer.formatTime(viewEndSec)}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { applyZoom(zoom / 1.5f) },
                        enabled = zoom > 1.01f,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "${((zoom * 10f).roundToInt() / 10f)}x",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { applyZoom(zoom * 1.5f) },
                        enabled = zoom < MAX_ZOOM - 0.01f,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            zoom = 1f
                            viewStartSec = 0f
                        },
                        enabled = zoom > 1.01f,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Rounded.FitScreen, contentDescription = stringResource(Res.string.zoom_fit), modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Curve legend toggle chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CurveLegendChip("S (${loudnessUnit.label})", ShortTermColor, showShortTerm) { showShortTerm = !showShortTerm }
                CurveLegendChip("M (${loudnessUnit.label})", MomentaryColor, showMomentary) { showMomentary = !showMomentary }
                CurveLegendChip("RMS (dBFS)", RmsCurveColor, showRms) { showRms = !showRms }
                CurveLegendChip("dBFS(A)", AWeightedCurveColor, showAWeighted) { showAWeighted = !showAWeighted }
            }

            // Interactive Dark Canvas Viewport
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                shape = RoundedCornerShape(18.dp),
                color = LoudnessViewportBg,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { size ->
                            canvasWidthPx = size.width.toFloat().coerceAtLeast(1f)
                        }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.type == PointerEventType.Scroll) {
                                        val change = event.changes.firstOrNull() ?: continue
                                        val delta = if (abs(change.scrollDelta.x) > abs(change.scrollDelta.y)) {
                                            change.scrollDelta.x
                                        } else {
                                            change.scrollDelta.y
                                        }
                                        if (delta == 0f) continue
                                        if (event.keyboardModifiers.isCtrlPressed) {
                                            val anchor = (change.position.x / canvasWidthPx).coerceIn(0f, 1f)
                                            applyZoom(latestZoom * if (delta < 0f) 1.25f else 0.8f, anchor)
                                        } else {
                                            val vis = (latestDuration / latestZoom).coerceIn(MIN_SPAN_SEC, latestDuration)
                                            if (latestZoom > 1.01f) {
                                                val maxStart = (latestDuration - vis).coerceAtLeast(0f)
                                                viewStartSec = (latestViewStart + delta * vis * 0.14f).coerceIn(0f, maxStart)
                                            }
                                        }
                                        change.consume()
                                    }
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                val downX = firstDown.position.x
                                val vis0 = (latestDuration / latestZoom).coerceIn(MIN_SPAN_SEC, latestDuration)
                                val startX0 = ((latestStart - latestViewStart) / vis0) * canvasWidthPx
                                val endX0 = ((latestEnd - latestViewStart) / vis0) * canvasWidthPx
                                val distStart = abs(downX - startX0)
                                val distEnd = abs(downX - endX0)
                                val dragStartSelStart = latestStart
                                val dragStartSelEnd = latestEnd
                                val dragStartViewStart = latestViewStart

                                var mode = when {
                                    distStart <= handleHitSlopPx && distStart <= distEnd -> LoudnessDragMode.StartHandle
                                    distEnd <= handleHitSlopPx -> LoudnessDragMode.EndHandle
                                    else -> LoudnessDragMode.PanOrScrub
                                }
                                var isDragging = false
                                var hadMultiTouch = false

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount == 0) {
                                        if (!isDragging && !hadMultiTouch && mode == LoudnessDragMode.PanOrScrub) {
                                            val vis = (latestDuration / latestZoom).coerceIn(MIN_SPAN_SEC, latestDuration)
                                            val clickedSec = (latestViewStart + (downX / canvasWidthPx) * vis)
                                                .coerceIn(0f, latestDuration)
                                            latestOnSeek(clickedSec)
                                        }
                                        break
                                    }

                                    if (pressedCount >= 2) {
                                        hadMultiTouch = true
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        val centroid = event.calculateCentroid(useCurrent = false)
                                        if (abs(zoomChange - 1f) > 0.001f && centroid != Offset.Unspecified) {
                                            applyZoom(latestZoom * zoomChange, (centroid.x / canvasWidthPx).coerceIn(0f, 1f))
                                        }
                                        if (abs(panChange.x) > 0.5f && latestZoom > 1.01f) {
                                            val vis = (latestDuration / latestZoom).coerceIn(MIN_SPAN_SEC, latestDuration)
                                            val maxStart = (latestDuration - vis).coerceAtLeast(0f)
                                            viewStartSec = (latestViewStart - (panChange.x / canvasWidthPx) * vis).coerceIn(0f, maxStart)
                                        }
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    } else if (!hadMultiTouch) {
                                        val change = event.changes.firstOrNull { it.pressed } ?: continue
                                        val dx = change.position.x - downX
                                        if (!isDragging && abs(dx) > touchSlop) {
                                            isDragging = true
                                        }
                                        if (isDragging) {
                                            change.consume()
                                            val vis = (latestDuration / latestZoom).coerceIn(MIN_SPAN_SEC, latestDuration)
                                            val safeMinSpan = MIN_SPAN_SEC.coerceAtMost(latestDuration)
                                            val pointerSec = (dragStartViewStart + (change.position.x / canvasWidthPx) * vis)
                                                .coerceIn(0f, latestDuration)
                                            when (mode) {
                                                LoudnessDragMode.StartHandle -> {
                                                    val nextStart = pointerSec.coerceIn(0f, (dragStartSelEnd - safeMinSpan).coerceAtLeast(0f))
                                                    latestOnSelectionChange(nextStart, dragStartSelEnd)
                                                }
                                                LoudnessDragMode.EndHandle -> {
                                                    val nextEnd = pointerSec.coerceIn((dragStartSelStart + safeMinSpan).coerceAtMost(latestDuration), latestDuration)
                                                    latestOnSelectionChange(dragStartSelStart, nextEnd)
                                                }
                                                LoudnessDragMode.PanOrScrub -> {
                                                    if (latestZoom > 1.01f) {
                                                        val maxStart = (latestDuration - vis).coerceAtLeast(0f)
                                                        viewStartSec = (dragStartViewStart - (dx / canvasWidthPx) * vis).coerceIn(0f, maxStart)
                                                    } else {
                                                        latestOnSeek(pointerSec)
                                                    }
                                                }
                                                LoudnessDragMode.None -> Unit
                                            }
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    val primaryColor = colorScheme.primary
                    val rulerTextStyle = TextStyle(
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                    val yLabelStyle = TextStyle(
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val rulerHeight = 24.dp.toPx()
                        val plotTop = rulerHeight + 6.dp.toPx()
                        val plotBottom = size.height - 8.dp.toPx()
                        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)

                        fun dbToY(db: Float): Float {
                            val norm = ((db.coerceIn(MIN_DB, MAX_DB) - MIN_DB) / (MAX_DB - MIN_DB))
                            return plotBottom - norm * plotHeight
                        }

                        // Ruler background
                        drawRect(color = Color.White.copy(alpha = 0.05f), size = Size(size.width, rulerHeight))
                        drawLine(
                            color = Color.White.copy(alpha = 0.16f),
                            start = Offset(0f, rulerHeight),
                            end = Offset(size.width, rulerHeight),
                            strokeWidth = 1f
                        )

                        // Horizontal dB grid lines
                        val dbTicks = floatArrayOf(0f, -14f, -23f, -36f, -50f)
                        for (db in dbTicks) {
                            val y = dbToY(db)
                            drawLine(
                                color = Color.White.copy(alpha = 0.10f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1f
                            )
                            val labelLayout = textMeasurer.measure("${db.toInt()}", style = yLabelStyle)
                            drawText(
                                textLayoutResult = labelLayout,
                                topLeft = Offset(6.dp.toPx(), (y - labelLayout.size.height - 1f).coerceAtLeast(rulerHeight + 1f))
                            )
                        }

                        // Target loudness dashed line
                        val targetY = dbToY(targetPreset.targetLufs)
                        drawLine(
                            color = TargetLineColor.copy(alpha = 0.8f),
                            start = Offset(0f, targetY),
                            end = Offset(size.width, targetY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )

                        // Helper to draw a curve across visible range
                        fun drawCurve(
                            color: Color,
                            strokeWidthPx: Float,
                            selector: (LoudnessTimelinePoint) -> Float
                        ) {
                            if (timeline.size < 2) return
                            val path = Path()
                            var started = false
                            for (p in timeline) {
                                if (p.timeSec < clampedViewStart - visibleDuration * 0.1f ||
                                    p.timeSec > viewEndSec + visibleDuration * 0.1f
                                ) continue
                                val valDb = selector(p)
                                if (valDb <= -99f) {
                                    started = false
                                    continue
                                }
                                val x = ((p.timeSec - clampedViewStart) / visibleDuration) * size.width
                                val y = dbToY(valDb)
                                if (!started) {
                                    path.moveTo(x, y)
                                    started = true
                                } else {
                                    path.lineTo(x, y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }

                        if (showAWeighted) drawCurve(AWeightedCurveColor.copy(alpha = 0.8f), 1.6.dp.toPx()) { it.aWeightedDb }
                        if (showRms) drawCurve(RmsCurveColor.copy(alpha = 0.72f), 1.5.dp.toPx()) { it.rmsDb }
                        if (showMomentary) drawCurve(MomentaryColor.copy(alpha = 0.6f), 1.6.dp.toPx()) { it.momentaryLufs }
                        if (showShortTerm) drawCurve(ShortTermColor, 2.4.dp.toPx()) { it.shortTermLufs }

                        // Time ruler ticks
                        val tickStep = chooseLoudnessTickInterval(visibleDuration)
                        var tickSec = ceil(clampedViewStart / tickStep) * tickStep
                        while (tickSec <= viewEndSec + 0.001f) {
                            val x = ((tickSec - clampedViewStart) / visibleDuration) * size.width
                            drawLine(
                                color = Color.White.copy(alpha = 0.25f),
                                start = Offset(x, rulerHeight - 6.dp.toPx()),
                                end = Offset(x, rulerHeight),
                                strokeWidth = 1f
                            )
                            val layout = textMeasurer.measure(AudioFileAnalyzer.formatTime(tickSec), style = rulerTextStyle)
                            drawText(
                                textLayoutResult = layout,
                                topLeft = Offset((x + 3.dp.toPx()).coerceIn(2f, size.width - layout.size.width - 2f), 4.dp.toPx())
                            )
                            tickSec += tickStep
                        }

                        // Dim unselected regions and draw handles
                        val selLeftX = ((selectionStartSec - clampedViewStart) / visibleDuration) * size.width
                        val selRightX = ((selectionEndSec - clampedViewStart) / visibleDuration) * size.width
                        val clampedLeft = selLeftX.coerceIn(0f, size.width)
                        val clampedRight = selRightX.coerceIn(0f, size.width)

                        if (clampedLeft > 0f) {
                            drawRect(Color.Black.copy(alpha = 0.45f), Offset(0f, rulerHeight), Size(clampedLeft, size.height - rulerHeight))
                        }
                        if (clampedRight < size.width) {
                            drawRect(Color.Black.copy(alpha = 0.45f), Offset(clampedRight, rulerHeight), Size(size.width - clampedRight, size.height - rulerHeight))
                        }

                        val midY = plotTop + plotHeight / 2f
                        if (selLeftX in -8f..(size.width + 8f)) {
                            drawLine(primaryColor, Offset(selLeftX, rulerHeight), Offset(selLeftX, size.height), strokeWidth = 2.dp.toPx())
                            drawRoundRect(primaryColor, Offset(selLeftX - 4.dp.toPx(), midY - 16.dp.toPx()), Size(8.dp.toPx(), 32.dp.toPx()), CornerRadius(4.dp.toPx()))
                        }
                        if (selRightX in -8f..(size.width + 8f)) {
                            drawLine(primaryColor, Offset(selRightX, rulerHeight), Offset(selRightX, size.height), strokeWidth = 2.dp.toPx())
                            drawRoundRect(primaryColor, Offset(selRightX - 4.dp.toPx(), midY - 16.dp.toPx()), Size(8.dp.toPx(), 32.dp.toPx()), CornerRadius(4.dp.toPx()))
                        }

                        // Playhead
                        val playheadX = ((currentTimeSec - clampedViewStart) / visibleDuration) * size.width
                        if (playheadX in -4f..(size.width + 4f)) {
                            drawLine(Color.White, Offset(playheadX, rulerHeight), Offset(playheadX, size.height), strokeWidth = 1.8.dp.toPx())
                            val tri = 5.dp.toPx()
                            val p = Path().apply {
                                moveTo(playheadX - tri, rulerHeight - 8.dp.toPx())
                                lineTo(playheadX + tri, rulerHeight - 8.dp.toPx())
                                lineTo(playheadX, rulerHeight + 1.dp.toPx())
                                close()
                            }
                            drawPath(p, Color.White)
                        }
                    }
                }
            }

            // Live cursor readout bar
            if (cursorPoint != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${stringResource(Res.string.loudness_playhead_readout)} ${AudioFileAnalyzer.formatTime(currentTimeSec)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary
                        )
                        Text("M ${formatDbValue(cursorPoint.momentaryLufs)}", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurface)
                        Text("S ${formatDbValue(cursorPoint.shortTermLufs)}", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurface)
                        Text("RMS ${formatDbValue(cursorPoint.rmsDb)}", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                        Text("Pk ${formatDbValue(cursorPoint.peakDb)}", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                        Text("A ${formatDbValue(cursorPoint.aWeightedDb)}", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                        Text("C ${formatDbValue(cursorPoint.cWeightedDb)}", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                    }
                }
            }

            Text(
                text = stringResource(Res.string.loudness_timeline_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )

            // Direct Start/End time fields
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = startText,
                    onValueChange = { input ->
                        startText = input
                        val parsed = AudioFileAnalyzer.parseTime(input)
                        if (parsed != null && parsed >= 0f && parsed <= selectionEndSec - minSpan) {
                            startError = false
                            onSelectionChange(parsed, selectionEndSec)
                            ensureTimeVisible(parsed)
                        } else {
                            startError = true
                        }
                    },
                    label = { Text(stringResource(Res.string.start_time)) },
                    placeholder = { Text("00:00.0") },
                    singleLine = true,
                    isError = startError,
                    supportingText = if (startError) {
                        { Text(stringResource(Res.string.invalid_time_range)) }
                    } else null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colorScheme.surface,
                        unfocusedContainerColor = colorScheme.surface
                    )
                )

                OutlinedTextField(
                    value = endText,
                    onValueChange = { input ->
                        endText = input
                        val parsed = AudioFileAnalyzer.parseTime(input)
                        if (parsed != null && parsed >= selectionStartSec + minSpan && parsed <= safeDuration + 0.05f) {
                            val clamped = parsed.coerceAtMost(safeDuration)
                            endError = false
                            onSelectionChange(selectionStartSec, clamped)
                            ensureTimeVisible(clamped)
                        } else {
                            endError = true
                        }
                    },
                    label = { Text(stringResource(Res.string.end_time)) },
                    placeholder = { Text(AudioFileAnalyzer.formatTime(safeDuration)) },
                    singleLine = true,
                    isError = endError,
                    supportingText = if (endError) {
                        { Text(stringResource(Res.string.invalid_time_range)) }
                    } else null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colorScheme.surface,
                        unfocusedContainerColor = colorScheme.surface
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(Res.string.selected_duration)}: ${AudioFileAnalyzer.formatTime((selectionEndSec - selectionStartSec).coerceAtLeast(0f))}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.primary
                )

                FilledTonalButton(
                    onClick = {
                        onSelectionChange(0f, safeDuration)
                        startText = AudioFileAnalyzer.formatTime(0f)
                        endText = AudioFileAnalyzer.formatTime(safeDuration)
                        startError = false
                        endError = false
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(Res.string.select_full_range))
                }
            }
        }
    }
}

@Composable
private fun CurveLegendChip(
    label: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (selected) dotColor else dotColor.copy(alpha = 0.35f))
            )
        },
        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
        elevation = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.height(30.dp)
    )
}

private fun chooseLoudnessTickInterval(visibleDurationSec: Float): Float {
    val candidates = floatArrayOf(0.5f, 1f, 2f, 5f, 10f, 15f, 30f, 60f, 120f, 300f)
    val ideal = visibleDurationSec / 6f
    return candidates.firstOrNull { it >= ideal } ?: 300f
}
