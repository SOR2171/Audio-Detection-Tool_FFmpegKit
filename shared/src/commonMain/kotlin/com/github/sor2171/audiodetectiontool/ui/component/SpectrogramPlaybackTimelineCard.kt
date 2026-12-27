package com.github.sor2171.audiodetectiontool.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.current_time
import audiodetectiontool.shared.generated.resources.invalid_time_range
import audiodetectiontool.shared.generated.resources.timeline_playback_hint
import audiodetectiontool.shared.generated.resources.zoom_fit
import com.github.sor2171.audiodetectiontool.core.service.AudioFileAnalyzer
import io.github.sor2171.kaudioanalyser.entity.PianoSpectrogramWindow
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private val PlaybackViewportBackground = Color(0xFF0E1117)
private const val MIN_VISIBLE_SPAN_SEC = 0.2f
private const val MAX_PLAYBACK_ZOOM = 32f

@Composable
fun SpectrogramPlaybackTimelineCard(
    spectrogramWindow: PianoSpectrogramWindow?,
    waveformPeaks: FloatArray,
    durationSec: Float,
    currentTimeSec: Float,
    isPlaying: Boolean,
    onSeek: (Float) -> Unit,
    onVisibleRangeChange: (startSec: Float, endSec: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()
    val touchSlop = LocalViewConfiguration.current.touchSlop

    var zoom by remember(durationSec) { mutableFloatStateOf(1f) }
    var viewStartSec by remember(durationSec) { mutableFloatStateOf(0f) }
    var canvasWidthPx by remember { mutableFloatStateOf(1f) }

    val safeDuration = durationSec.coerceAtLeast(MIN_VISIBLE_SPAN_SEC)
    val visibleDuration = (safeDuration / zoom).coerceIn(MIN_VISIBLE_SPAN_SEC, safeDuration)
    val maxViewStart = (safeDuration - visibleDuration).coerceAtLeast(0f)
    val clampedViewStart = viewStartSec.coerceIn(0f, maxViewStart)
    val viewEndSec = (clampedViewStart + visibleDuration).coerceAtMost(safeDuration)

    // Notify parent of visible time window changes for on-demand spectrogram computation
    LaunchedEffect(clampedViewStart, viewEndSec) {
        onVisibleRangeChange(clampedViewStart, viewEndSec)
    }

    // Keep latest state accessible inside pointerInput closures
    val latestDuration by rememberUpdatedState(safeDuration)
    val latestCurrentTime by rememberUpdatedState(currentTimeSec)
    val latestZoom by rememberUpdatedState(zoom)
    val latestViewStart by rememberUpdatedState(clampedViewStart)
    val latestOnSeek by rememberUpdatedState(onSeek)

    var timeText by remember(durationSec) { mutableStateOf(AudioFileAnalyzer.formatTime(currentTimeSec)) }
    var timeInputError by remember { mutableStateOf(false) }

    // Sync external playhead updates into the direct-input text field
    LaunchedEffect(currentTimeSec) {
        val parsed = AudioFileAnalyzer.parseTime(timeText)
        if (parsed == null || abs(parsed - currentTimeSec) > 0.06f) {
            timeText = AudioFileAnalyzer.formatTime(currentTimeSec)
            timeInputError = false
        }
    }

    // Auto-follow playhead when playing in zoomed view
    LaunchedEffect(currentTimeSec, isPlaying, zoom) {
        if (isPlaying && zoom > 1.01f) {
            val vis = (safeDuration / zoom).coerceIn(MIN_VISIBLE_SPAN_SEC, safeDuration)
            val maxStart = (safeDuration - vis).coerceAtLeast(0f)
            if (currentTimeSec > viewStartSec + vis * 0.92f) {
                viewStartSec = (currentTimeSec - vis * 0.15f).coerceIn(0f, maxStart)
            } else if (currentTimeSec < viewStartSec) {
                viewStartSec = currentTimeSec.coerceIn(0f, maxStart)
            }
        }
    }

    fun applyZoom(newZoom: Float, anchorFraction: Float = 0.5f) {
        val clampedZoom = newZoom.coerceIn(1f, MAX_PLAYBACK_ZOOM)
        val oldVisible = (latestDuration / latestZoom).coerceIn(MIN_VISIBLE_SPAN_SEC, latestDuration)
        val newVisible = (latestDuration / clampedZoom).coerceIn(MIN_VISIBLE_SPAN_SEC, latestDuration)
        val anchor = anchorFraction.coerceIn(0f, 1f)
        val anchorTime = latestViewStart + anchor * oldVisible
        val nextStart = (anchorTime - anchor * newVisible)
            .coerceIn(0f, (latestDuration - newVisible).coerceAtLeast(0f))
        zoom = clampedZoom
        viewStartSec = nextStart
    }

    fun ensureTimeVisible(timeSec: Float) {
        val vis = (latestDuration / zoom).coerceIn(MIN_VISIBLE_SPAN_SEC, latestDuration)
        val maxStart = (latestDuration - vis).coerceAtLeast(0f)
        if (timeSec < viewStartSec || timeSec > viewStartSec + vis) {
            viewStartSec = (timeSec - vis * 0.3f).coerceIn(0f, maxStart)
        }
    }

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
            // Top bar: visible time range + zoom controls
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
                        enabled = zoom < MAX_PLAYBACK_ZOOM - 0.01f,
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

            // Spacious Spectrogram Timeline Viewport (360dp tall!)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                shape = RoundedCornerShape(18.dp),
                color = PlaybackViewportBackground,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { size ->
                            canvasWidthPx = size.width.toFloat().coerceAtLeast(1f)
                        }
                        // Mouse wheel scroll along timeline & Ctrl+Wheel zoom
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
                                                .coerceIn(MIN_VISIBLE_SPAN_SEC, latestDuration)
                                            if (latestZoom > 1.01f) {
                                                val shift = primaryDelta * vis * 0.14f
                                                val maxStart = (latestDuration - vis).coerceAtLeast(0f)
                                                viewStartSec = (latestViewStart + shift).coerceIn(0f, maxStart)
                                            } else {
                                                val step = primaryDelta * latestDuration * 0.025f
                                                val nextTime = (latestCurrentTime + step).coerceIn(0f, latestDuration)
                                                latestOnSeek(nextTime)
                                            }
                                        }
                                        change.consume()
                                    }
                                }
                            }
                        }
                        // Unified multi-touch pinch-to-zoom + 1:1 drag pan/scrub + tap-to-seek
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                val downX = firstDown.position.x
                                val downY = firstDown.position.y
                                val startView = latestViewStart
                                var isDragging = false
                                var hadMultiTouch = false

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount == 0) {
                                        // Tap / Click -> jump playhead to exact clicked timestamp
                                        if (!isDragging && !hadMultiTouch) {
                                            val vis = (latestDuration / latestZoom)
                                                .coerceIn(MIN_VISIBLE_SPAN_SEC, latestDuration)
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
                                            val anchor = (centroid.x / canvasWidthPx).coerceIn(0f, 1f)
                                            applyZoom(latestZoom * zoomChange, anchor)
                                        }
                                        if (abs(panChange.x) > 0.5f && latestZoom > 1.01f) {
                                            val vis = (latestDuration / latestZoom)
                                                .coerceIn(MIN_VISIBLE_SPAN_SEC, latestDuration)
                                            val maxStart = (latestDuration - vis).coerceAtLeast(0f)
                                            val deltaSec = (panChange.x / canvasWidthPx) * vis
                                            viewStartSec = (latestViewStart - deltaSec).coerceIn(0f, maxStart)
                                        }
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    } else if (!hadMultiTouch) {
                                        val change = event.changes.firstOrNull { it.pressed } ?: continue
                                        val dx = change.position.x - downX
                                        val dy = change.position.y - downY

                                        if (!isDragging && abs(dx) > touchSlop && abs(dx) >= abs(dy)) {
                                            isDragging = true
                                        }

                                        if (isDragging) {
                                            change.consume()
                                            val vis = (latestDuration / latestZoom)
                                                .coerceIn(MIN_VISIBLE_SPAN_SEC, latestDuration)
                                            if (latestZoom > 1.01f) {
                                                // 1:1 pixel-locked timeline pan
                                                val totalDeltaSec = (dx / canvasWidthPx) * vis
                                                val maxStart = (latestDuration - vis).coerceAtLeast(0f)
                                                viewStartSec = (startView - totalDeltaSec).coerceIn(0f, maxStart)
                                            } else {
                                                // 1:1 pixel-locked playhead scrub
                                                val scrubSec = (startView + (change.position.x / canvasWidthPx) * vis)
                                                    .coerceIn(0f, latestDuration)
                                                latestOnSeek(scrubSec)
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
                    val octaveLabelStyle = TextStyle(
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        background = Color.Black.copy(alpha = 0.5f)
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val rulerHeight = 26.dp.toPx()
                        val contentTop = rulerHeight
                        val contentHeight = (size.height - contentTop).coerceAtLeast(1f)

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

                        // 88-key Spectrogram heatmap (viewport-scoped, exact hopSize = bufferSize / 2)
                        val specCols = spectrogramWindow?.columns.orEmpty()
                        val specStart = spectrogramWindow?.startSec ?: 0f
                        val specEnd = spectrogramWindow?.endSec ?: safeDuration
                        val specSpan = (specEnd - specStart).coerceAtLeast(0f)

                        if (specCols.isNotEmpty() && specSpan > 0f) {
                            val totalCols = specCols.size
                            val colDuration = specSpan / totalCols
                            val binHeight = contentHeight / 88f

                            for (colIdx in 0 until totalCols) {
                                val colStartSec = specStart + colIdx * colDuration
                                val colEndSec = specStart + (colIdx + 1) * colDuration
                                if (colEndSec < clampedViewStart || colStartSec > viewEndSec) continue

                                val slice = specCols[colIdx]
                                val xLeft = ((colStartSec - clampedViewStart) / visibleDuration) * size.width
                                val xRight = ((colEndSec - clampedViewStart) / visibleDuration) * size.width
                                val drawLeft = xLeft.coerceIn(0f, size.width)
                                val drawRight = xRight.coerceIn(0f, size.width)
                                val drawWidth = (drawRight - drawLeft) + 1f
                                if (drawWidth <= 0f) continue

                                val keyCount = minOf(88, slice.size)
                                for (pianoIndex in 0 until keyCount) {
                                    val v = slice[pianoIndex].coerceIn(0f, 1f)
                                    val r = (1.5f - abs(4f * v - 3f)).coerceIn(0f, 1f)
                                    val g = (1.5f - abs(4f * v - 2f)).coerceIn(0f, 1f)
                                    val b = (1.5f - abs(4f * v - 1f)).coerceIn(0f, 1f)
                                    val y = contentTop + contentHeight - (pianoIndex + 1) * binHeight
                                    drawRect(
                                        color = Color(red = r, green = g, blue = b),
                                        topLeft = Offset(x = drawLeft, y = y),
                                        size = Size(width = drawWidth, height = binHeight + 1f)
                                    )
                                }
                            }

                            // Octave guide lines & labels (C1..C7)
                            for (octave in 1..7) {
                                val cIndex = 3 + 12 * (octave - 1)
                                val lineY = contentTop + contentHeight - cIndex * binHeight
                                val isMiddleC = octave == 4
                                drawLine(
                                    color = if (isMiddleC) Color.White.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.24f),
                                    start = Offset(0f, lineY),
                                    end = Offset(size.width, lineY),
                                    strokeWidth = if (isMiddleC) 1.5f else 1f
                                )
                                val labelResult = textMeasurer.measure(" C$octave ", style = octaveLabelStyle)
                                drawText(
                                    textLayoutResult = labelResult,
                                    topLeft = Offset(
                                        x = 6.dp.toPx(),
                                        y = (lineY - labelResult.size.height - 2.dp.toPx())
                                            .coerceIn(contentTop + 2f, size.height - labelResult.size.height)
                                    )
                                )
                            }
                        } else if (waveformPeaks.isNotEmpty()) {
                            val waveCenterY = contentTop + contentHeight / 2f
                            val barCount = (size.width / 3.dp.toPx()).toInt().coerceIn(40, 320)
                            val barStepPx = size.width / barCount
                            val barWidthPx = (barStepPx * 0.62f).coerceAtLeast(1.5f)
                            for (i in 0 until barCount) {
                                val barStartSec = clampedViewStart + (i.toFloat() / barCount) * visibleDuration
                                val barEndSec = clampedViewStart + ((i + 1).toFloat() / barCount) * visibleDuration
                                val pStart = floor((barStartSec / safeDuration) * waveformPeaks.size)
                                    .toInt().coerceIn(0, waveformPeaks.lastIndex)
                                val pEnd = ceil((barEndSec / safeDuration) * waveformPeaks.size)
                                    .toInt().coerceIn(pStart + 1, waveformPeaks.size)
                                var peak = 0f
                                for (k in pStart until pEnd) if (waveformPeaks[k] > peak) peak = waveformPeaks[k]
                                val halfH = (peak * contentHeight * 0.44f).coerceAtLeast(1.5f)
                                drawRect(
                                    color = primaryColor.copy(alpha = 0.8f),
                                    topLeft = Offset(i * barStepPx, waveCenterY - halfH),
                                    size = Size(barWidthPx, halfH * 2f)
                                )
                            }
                        }

                        // Adaptive time ruler ticks
                        val tickStep = choosePlaybackTickInterval(visibleDuration)
                        val firstTick = ceil(clampedViewStart / tickStep) * tickStep
                        var tickSec = firstTick
                        while (tickSec <= viewEndSec + 0.001f) {
                            val x = ((tickSec - clampedViewStart) / visibleDuration) * size.width
                            drawLine(
                                color = Color.White.copy(alpha = 0.28f),
                                start = Offset(x, rulerHeight - 7.dp.toPx()),
                                end = Offset(x, rulerHeight),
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

                        // Playhead line + top indicator triangle
                        val playheadX = ((currentTimeSec - clampedViewStart) / visibleDuration) * size.width
                        if (playheadX in -4f..(size.width + 4f)) {
                            drawLine(
                                color = Color.Black.copy(alpha = 0.55f),
                                start = Offset(playheadX, rulerHeight),
                                end = Offset(playheadX, size.height),
                                strokeWidth = 4.dp.toPx()
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(playheadX, rulerHeight),
                                end = Offset(playheadX, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                            val triHalf = 6.dp.toPx()
                            val triPath = Path().apply {
                                moveTo(playheadX - triHalf, rulerHeight - 9.dp.toPx())
                                lineTo(playheadX + triHalf, rulerHeight - 9.dp.toPx())
                                lineTo(playheadX, rulerHeight + 1.dp.toPx())
                                close()
                            }
                            drawPath(path = triPath, color = Color.White)
                        }
                    }
                }
            }

            Text(
                text = stringResource(Res.string.timeline_playback_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )

            // Direct current time input + total duration
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = timeText,
                    onValueChange = { input ->
                        timeText = input
                        val parsed = AudioFileAnalyzer.parseTime(input)
                        if (parsed != null && parsed in 0f..(safeDuration + 0.05f)) {
                            val clamped = parsed.coerceIn(0f, safeDuration)
                            timeInputError = false
                            onSeek(clamped)
                            ensureTimeVisible(clamped)
                        } else {
                            timeInputError = true
                        }
                    },
                    label = { Text(stringResource(Res.string.current_time)) },
                    placeholder = { Text("00:00.0") },
                    singleLine = true,
                    isError = timeInputError,
                    supportingText = if (timeInputError) {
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

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "/ ${AudioFileAnalyzer.formatTime(safeDuration)}",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun choosePlaybackTickInterval(visibleDurationSec: Float): Float {
    val candidates = floatArrayOf(0.5f, 1f, 2f, 5f, 10f, 15f, 30f, 60f, 120f, 300f)
    val ideal = visibleDurationSec / 6f
    return candidates.firstOrNull { it >= ideal } ?: 300f
}
