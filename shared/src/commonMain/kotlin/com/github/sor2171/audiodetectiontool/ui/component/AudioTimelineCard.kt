package com.github.sor2171.audiodetectiontool.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.end_time
import audiodetectiontool.shared.generated.resources.invalid_time_range
import audiodetectiontool.shared.generated.resources.select_full_range
import audiodetectiontool.shared.generated.resources.selected_duration
import audiodetectiontool.shared.generated.resources.start_time
import audiodetectiontool.shared.generated.resources.timeline_hint
import audiodetectiontool.shared.generated.resources.zoom_fit
import com.github.sor2171.audiodetectiontool.core.service.AudioFileAnalyzer
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private val TimelineViewportBackground = Color(0xFF0E1117)
private const val MIN_SELECTION_SPAN_SEC = 0.1f
private const val MAX_ZOOM = 32f

private enum class TimelineDragMode {
    None,
    StartHandle,
    EndHandle,
    MoveSelection,
    PanTimeline,
    SelectRange
}

@Composable
fun AudioTimelineCard(
    waveformPeaks: FloatArray,
    durationSec: Float,
    selectionStartSec: Float,
    selectionEndSec: Float,
    onSelectionChange: (startSec: Float, endSec: Float) -> Unit,
    modifier: Modifier = Modifier,
    spectrogramColumns: List<FloatArray> = emptyList()
) {
    val colorScheme = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    var zoom by remember(durationSec) { mutableFloatStateOf(1f) }
    var viewStartSec by remember(durationSec) { mutableFloatStateOf(0f) }
    var canvasWidthPx by remember { mutableFloatStateOf(1f) }

    val safeDuration = durationSec.coerceAtLeast(MIN_SELECTION_SPAN_SEC)
    val visibleDuration = (safeDuration / zoom).coerceIn(MIN_SELECTION_SPAN_SEC, safeDuration)
    val maxViewStart = (safeDuration - visibleDuration).coerceAtLeast(0f)
    val clampedViewStart = viewStartSec.coerceIn(0f, maxViewStart)
    val viewEndSec = (clampedViewStart + visibleDuration).coerceAtMost(safeDuration)

    // Keep latest values accessible inside pointerInput lambdas
    val latestDuration by rememberUpdatedState(safeDuration)
    val latestStart by rememberUpdatedState(selectionStartSec)
    val latestEnd by rememberUpdatedState(selectionEndSec)
    val latestZoom by rememberUpdatedState(zoom)
    val latestViewStart by rememberUpdatedState(clampedViewStart)
    val latestOnSelectionChange by rememberUpdatedState(onSelectionChange)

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

    fun applyZoom(newZoom: Float, anchorFraction: Float = 0.5f) {
        val clampedZoom = newZoom.coerceIn(1f, MAX_ZOOM)
        val oldVisible = (latestDuration / latestZoom).coerceIn(MIN_SELECTION_SPAN_SEC, latestDuration)
        val newVisible = (latestDuration / clampedZoom).coerceIn(MIN_SELECTION_SPAN_SEC, latestDuration)
        val anchorTime = latestViewStart + anchorFraction.coerceIn(0f, 1f) * oldVisible
        val nextStart = (anchorTime - anchorFraction.coerceIn(0f, 1f) * newVisible)
            .coerceIn(0f, (latestDuration - newVisible).coerceAtLeast(0f))
        zoom = clampedZoom
        viewStartSec = nextStart
    }

    fun ensureTimeVisible(timeSec: Float) {
        val vis = (latestDuration / zoom).coerceIn(MIN_SELECTION_SPAN_SEC, latestDuration)
        if (timeSec < viewStartSec) {
            viewStartSec = timeSec.coerceIn(0f, (latestDuration - vis).coerceAtLeast(0f))
        } else if (timeSec > viewStartSec + vis) {
            viewStartSec = (timeSec - vis).coerceIn(0f, (latestDuration - vis).coerceAtLeast(0f))
        }
    }

    val handleHitSlopPx = with(density) { 26.dp.toPx() }
    val minSpan = MIN_SELECTION_SPAN_SEC.coerceAtMost(safeDuration)
    val hasSpectrogram = spectrogramColumns.isNotEmpty()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top timeline bar: visible range + zoom controls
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
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Zoom out",
                            modifier = Modifier.size(18.dp)
                        )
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
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Zoom in",
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            zoom = 1f
                            viewStartSec = 0f
                        },
                        enabled = zoom > 1.01f,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FitScreen,
                            contentDescription = stringResource(Res.string.zoom_fit),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Interactive Spectrogram / Waveform & Timeline Viewport
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (hasSpectrogram) 240.dp else 190.dp),
                shape = RoundedCornerShape(18.dp),
                color = TimelineViewportBackground,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { size ->
                            canvasWidthPx = size.width.toFloat().coerceAtLeast(1f)
                        }
                        // Mouse wheel scrolling & Ctrl+Wheel zooming (commonMain!)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.type == PointerEventType.Scroll) {
                                        val change = event.changes.firstOrNull() ?: continue
                                        val scrollDelta = change.scrollDelta
                                        val primaryDelta = if (abs(scrollDelta.x) > abs(scrollDelta.y)) {
                                            scrollDelta.x
                                        } else {
                                            scrollDelta.y
                                        }
                                        if (primaryDelta == 0f) continue

                                        if (event.keyboardModifiers.isCtrlPressed) {
                                            val anchor = (change.position.x / canvasWidthPx).coerceIn(0f, 1f)
                                            val factor = if (primaryDelta < 0f) 1.25f else 0.8f
                                            applyZoom(latestZoom * factor, anchor)
                                        } else {
                                            val vis = (latestDuration / latestZoom)
                                                .coerceIn(MIN_SELECTION_SPAN_SEC, latestDuration)
                                            if (latestZoom > 1.01f) {
                                                val shift = primaryDelta * vis * 0.14f
                                                val maxStart = (latestDuration - vis).coerceAtLeast(0f)
                                                viewStartSec = (latestViewStart + shift).coerceIn(0f, maxStart)
                                            } else {
                                                val span = latestEnd - latestStart
                                                if (span < latestDuration - 0.05f) {
                                                    val shift = primaryDelta * latestDuration * 0.04f
                                                    val nextStart = (latestStart + shift)
                                                        .coerceIn(0f, (latestDuration - span).coerceAtLeast(0f))
                                                    latestOnSelectionChange(nextStart, nextStart + span)
                                                }
                                            }
                                        }
                                        change.consume()
                                    }
                                }
                            }
                        }
                        // Touch & mouse drag: handles, timeline pan, or range selection (1:1 pointer-locked)
                        .pointerInput(Unit) {
                            var dragMode = TimelineDragMode.None
                            var dragAnchorSec = 0f
                            var dragStartPointerX = 0f
                            var dragStartViewStart = 0f
                            var dragStartSelStart = 0f
                            var dragStartSelEnd = 0f

                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    val vis = (latestDuration / latestZoom)
                                        .coerceIn(MIN_SELECTION_SPAN_SEC, latestDuration)
                                    val startX = ((latestStart - latestViewStart) / vis) * canvasWidthPx
                                    val endX = ((latestEnd - latestViewStart) / vis) * canvasWidthPx
                                    val distStart = abs(offset.x - startX)
                                    val distEnd = abs(offset.x - endX)

                                    dragStartPointerX = offset.x
                                    dragStartViewStart = latestViewStart
                                    dragStartSelStart = latestStart
                                    dragStartSelEnd = latestEnd

                                    dragMode = when {
                                        distStart <= handleHitSlopPx && distStart <= distEnd ->
                                            TimelineDragMode.StartHandle
                                        distEnd <= handleHitSlopPx ->
                                            TimelineDragMode.EndHandle
                                        latestZoom > 1.01f ->
                                            TimelineDragMode.PanTimeline
                                        offset.x in startX..endX && (latestEnd - latestStart) < latestDuration - 0.05f ->
                                            TimelineDragMode.MoveSelection
                                        else -> {
                                            dragAnchorSec = (latestViewStart + (offset.x / canvasWidthPx) * vis)
                                                .coerceIn(0f, latestDuration)
                                            TimelineDragMode.SelectRange
                                        }
                                    }
                                },
                                onDragEnd = { dragMode = TimelineDragMode.None },
                                onDragCancel = { dragMode = TimelineDragMode.None },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val vis = (latestDuration / latestZoom)
                                        .coerceIn(MIN_SELECTION_SPAN_SEC, latestDuration)
                                    val totalDeltaSec = ((change.position.x - dragStartPointerX) / canvasWidthPx) * vis
                                    val pointerSec = (dragStartViewStart + (change.position.x / canvasWidthPx) * vis)
                                        .coerceIn(0f, latestDuration)
                                    val safeMinSpan = MIN_SELECTION_SPAN_SEC.coerceAtMost(latestDuration)

                                    when (dragMode) {
                                        TimelineDragMode.StartHandle -> {
                                            val nextStart = pointerSec
                                                .coerceIn(0f, (dragStartSelEnd - safeMinSpan).coerceAtLeast(0f))
                                            latestOnSelectionChange(nextStart, dragStartSelEnd)
                                        }
                                        TimelineDragMode.EndHandle -> {
                                            val nextEnd = pointerSec
                                                .coerceIn((dragStartSelStart + safeMinSpan).coerceAtMost(latestDuration), latestDuration)
                                            latestOnSelectionChange(dragStartSelStart, nextEnd)
                                        }
                                        TimelineDragMode.MoveSelection -> {
                                            val span = dragStartSelEnd - dragStartSelStart
                                            val nextStart = (dragStartSelStart + totalDeltaSec)
                                                .coerceIn(0f, (latestDuration - span).coerceAtLeast(0f))
                                            latestOnSelectionChange(nextStart, nextStart + span)
                                        }
                                        TimelineDragMode.PanTimeline -> {
                                            val maxStart = (latestDuration - vis).coerceAtLeast(0f)
                                            viewStartSec = (dragStartViewStart - totalDeltaSec).coerceIn(0f, maxStart)
                                        }
                                        TimelineDragMode.SelectRange -> {
                                            val lo = minOf(dragAnchorSec, pointerSec)
                                            val hi = maxOf(dragAnchorSec, pointerSec)
                                            if (hi - lo >= safeMinSpan) {
                                                latestOnSelectionChange(lo, hi)
                                            }
                                        }
                                        TimelineDragMode.None -> Unit
                                    }
                                }
                            )
                        }
                ) {
                    val primaryColor = colorScheme.primary
                    val rulerTextStyle = TextStyle(
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                    val octaveLabelStyle = TextStyle(
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        background = Color.Black.copy(alpha = 0.52f)
                    )
                    val middleCLabelStyle = octaveLabelStyle.copy(
                        color = Color.White.copy(alpha = 0.96f),
                        fontWeight = FontWeight.SemiBold
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val rulerHeight = 26.dp.toPx()
                        val contentTop = rulerHeight
                        val contentBottom = size.height
                        val contentHeight = (contentBottom - contentTop).coerceAtLeast(1f)
                        val waveTop = rulerHeight + 6.dp.toPx()
                        val waveBottom = size.height - 10.dp.toPx()
                        val waveHeight = (waveBottom - waveTop).coerceAtLeast(1f)
                        val waveCenterY = waveTop + waveHeight / 2f

                        // Spectrogram heatmap (88 piano keys) or fallback waveform bars
                        if (hasSpectrogram) {
                            // Base color matching jet colormap at v = 0
                            drawRect(
                                color = Color(red = 0f, green = 0f, blue = 0.5f),
                                topLeft = Offset(0f, contentTop),
                                size = Size(size.width, contentHeight)
                            )

                            val numCols = spectrogramColumns.size
                            val startCol = floor((clampedViewStart / safeDuration) * numCols)
                                .toInt().coerceIn(0, numCols - 1)
                            val endCol = ceil((viewEndSec / safeDuration) * numCols)
                                .toInt().coerceIn(startCol + 1, numCols)
                            val binHeight = contentHeight / 88f

                            for (colIdx in startCol until endCol) {
                                val col = spectrogramColumns[colIdx]
                                val colStartSec = (colIdx.toFloat() / numCols) * safeDuration
                                val colEndSec = ((colIdx + 1).toFloat() / numCols) * safeDuration
                                val x0 = ((colStartSec - clampedViewStart) / visibleDuration) * size.width
                                val x1 = ((colEndSec - clampedViewStart) / visibleDuration) * size.width
                                val drawX = x0.coerceAtLeast(0f)
                                val drawW = (x1.coerceAtMost(size.width) - drawX).coerceAtLeast(0f)
                                if (drawW <= 0f) continue

                                val keyCount = minOf(col.size, 88)
                                for (pianoIndex in 0 until keyCount) {
                                    val v = col[pianoIndex].coerceIn(0f, 1f)
                                    if (v <= 0.002f) continue
                                    val r = (1.5f - abs(4f * v - 3f)).coerceIn(0f, 1f)
                                    val g = (1.5f - abs(4f * v - 2f)).coerceIn(0f, 1f)
                                    val b = (1.5f - abs(4f * v - 1f)).coerceIn(0f, 1f)
                                    val y = contentBottom - (pianoIndex + 1) * binHeight
                                    drawRect(
                                        color = Color(red = r, green = g, blue = b),
                                        topLeft = Offset(x = drawX, y = y),
                                        size = Size(width = drawW + 1f, height = binHeight + 1f)
                                    )
                                }
                            }

                            // C1..C7 octave guide lines & labels on left edge
                            for (octave in 1..7) {
                                val cIndex = 3 + 12 * (octave - 1)
                                val lineY = contentBottom - cIndex * binHeight
                                val isMiddleC = octave == 4
                                drawLine(
                                    color = if (isMiddleC) {
                                        Color.White.copy(alpha = 0.65f)
                                    } else {
                                        Color.White.copy(alpha = 0.24f)
                                    },
                                    start = Offset(0f, lineY),
                                    end = Offset(size.width, lineY),
                                    strokeWidth = if (isMiddleC) 1.5f else 1f
                                )

                                val labelLayout = textMeasurer.measure(
                                    " C$octave ",
                                    style = if (isMiddleC) middleCLabelStyle else octaveLabelStyle
                                )
                                drawText(
                                    textLayoutResult = labelLayout,
                                    topLeft = Offset(
                                        x = 6.dp.toPx(),
                                        y = (lineY - labelLayout.size.height - 2.dp.toPx())
                                            .coerceIn(contentTop, contentBottom - labelLayout.size.height)
                                    )
                                )
                            }
                        } else {
                            // Center baseline for waveform mode
                            drawLine(
                                color = Color.White.copy(alpha = 0.10f),
                                start = Offset(0f, waveCenterY),
                                end = Offset(size.width, waveCenterY),
                                strokeWidth = 1f
                            )

                            // Waveform bars for visible time window
                            if (waveformPeaks.isNotEmpty()) {
                                val barCount = (size.width / 3.dp.toPx()).toInt().coerceIn(40, 320)
                                val barStepPx = size.width / barCount
                                val barWidthPx = (barStepPx * 0.62f).coerceAtLeast(1.5f)

                                for (i in 0 until barCount) {
                                    val barStartSec = clampedViewStart + (i.toFloat() / barCount) * visibleDuration
                                    val barEndSec = clampedViewStart + ((i + 1).toFloat() / barCount) * visibleDuration
                                    val peakStartIdx = floor((barStartSec / safeDuration) * waveformPeaks.size)
                                        .toInt().coerceIn(0, waveformPeaks.lastIndex)
                                    val peakEndIdx = ceil((barEndSec / safeDuration) * waveformPeaks.size)
                                        .toInt().coerceIn(peakStartIdx + 1, waveformPeaks.size)

                                    var peak = 0f
                                    for (k in peakStartIdx until peakEndIdx) {
                                        if (waveformPeaks[k] > peak) peak = waveformPeaks[k]
                                    }

                                    val midSec = (barStartSec + barEndSec) * 0.5f
                                    val inSelection = midSec in selectionStartSec..selectionEndSec
                                    val barHalfH = (peak * (waveHeight * 0.46f)).coerceAtLeast(1.5f)
                                    val x = i * barStepPx + (barStepPx - barWidthPx) / 2f

                                    drawRoundRect(
                                        color = if (inSelection) {
                                            primaryColor.copy(alpha = 0.92f)
                                        } else {
                                            Color.White.copy(alpha = 0.32f)
                                        },
                                        topLeft = Offset(x, waveCenterY - barHalfH),
                                        size = Size(barWidthPx, barHalfH * 2f),
                                        cornerRadius = CornerRadius(barWidthPx / 2f)
                                    )
                                }
                            }
                        }

                        // Ruler background & separator
                        drawRect(
                            color = Color.White.copy(alpha = 0.05f),
                            topLeft = Offset.Zero,
                            size = Size(size.width, rulerHeight)
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.16f),
                            start = Offset(0f, rulerHeight),
                            end = Offset(size.width, rulerHeight),
                            strokeWidth = 1f
                        )

                        // Adaptive time ruler ticks
                        val tickStep = chooseTickInterval(visibleDuration)
                        val firstTick = ceil(clampedViewStart / tickStep) * tickStep
                        var tickSec = firstTick
                        while (tickSec <= viewEndSec + 0.001f) {
                            val x = ((tickSec - clampedViewStart) / visibleDuration) * size.width
                            drawLine(
                                color = Color.White.copy(alpha = 0.25f),
                                start = Offset(x, rulerHeight - 7.dp.toPx()),
                                end = Offset(x, rulerHeight),
                                strokeWidth = 1f
                            )
                            drawLine(
                                color = Color.White.copy(alpha = if (hasSpectrogram) 0.10f else 0.06f),
                                start = Offset(x, rulerHeight),
                                end = Offset(x, size.height),
                                strokeWidth = 1f
                            )
                            val label = AudioFileAnalyzer.formatTime(tickSec)
                            val layout = textMeasurer.measure(label, style = rulerTextStyle)
                            val labelX = (x + 3.dp.toPx()).coerceIn(2.dp.toPx(), size.width - layout.size.width - 2.dp.toPx())
                            drawText(
                                textLayoutResult = layout,
                                topLeft = Offset(labelX, 5.dp.toPx())
                            )
                            tickSec += tickStep
                        }

                        // Selected range highlight / dimmed non-selected masks & draggable handles
                        val selLeftX = ((selectionStartSec - clampedViewStart) / visibleDuration) * size.width
                        val selRightX = ((selectionEndSec - clampedViewStart) / visibleDuration) * size.width
                        val clampedLeft = selLeftX.coerceIn(0f, size.width)
                        val clampedRight = selRightX.coerceIn(0f, size.width)

                        if (hasSpectrogram) {
                            if (clampedLeft > 0f) {
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.58f),
                                    topLeft = Offset(0f, rulerHeight),
                                    size = Size(clampedLeft, contentHeight)
                                )
                            }
                            if (clampedRight < size.width) {
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.58f),
                                    topLeft = Offset(clampedRight, rulerHeight),
                                    size = Size(size.width - clampedRight, contentHeight)
                                )
                            }
                        } else if (clampedRight > clampedLeft) {
                            drawRect(
                                color = primaryColor.copy(alpha = 0.16f),
                                topLeft = Offset(clampedLeft, rulerHeight),
                                size = Size(clampedRight - clampedLeft, contentHeight)
                            )
                        }

                        // Start handle
                        if (selLeftX in -8f..(size.width + 8f)) {
                            drawLine(
                                color = primaryColor,
                                start = Offset(selLeftX, rulerHeight),
                                end = Offset(selLeftX, size.height),
                                strokeWidth = 2.5.dp.toPx()
                            )
                            drawRoundRect(
                                color = primaryColor,
                                topLeft = Offset(selLeftX - 5.dp.toPx(), waveCenterY - 18.dp.toPx()),
                                size = Size(10.dp.toPx(), 36.dp.toPx()),
                                cornerRadius = CornerRadius(5.dp.toPx())
                            )
                        }

                        // End handle
                        if (selRightX in -8f..(size.width + 8f)) {
                            drawLine(
                                color = primaryColor,
                                start = Offset(selRightX, rulerHeight),
                                end = Offset(selRightX, size.height),
                                strokeWidth = 2.5.dp.toPx()
                            )
                            drawRoundRect(
                                color = primaryColor,
                                topLeft = Offset(selRightX - 5.dp.toPx(), waveCenterY - 18.dp.toPx()),
                                size = Size(10.dp.toPx(), 36.dp.toPx()),
                                cornerRadius = CornerRadius(5.dp.toPx())
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(Res.string.timeline_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )

            // Direct Start / End time inputs + Full range button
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
                    } else {
                        null
                    },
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
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colorScheme.surface,
                        unfocusedContainerColor = colorScheme.surface
                    )
                )
            }

            // Selected duration summary + select full button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(Res.string.selected_duration)}: ${AudioFileAnalyzer.formatTime((selectionEndSec - selectionStartSec).coerceAtLeast(0f))}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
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

private fun chooseTickInterval(visibleDurationSec: Float): Float {
    val candidates = floatArrayOf(0.5f, 1f, 2f, 5f, 10f, 15f, 30f, 60f, 120f, 300f)
    val targetTicks = 6f
    val ideal = visibleDurationSec / targetTicks
    return candidates.firstOrNull { it >= ideal } ?: 300f
}
