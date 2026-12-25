package com.github.sor2171.audiodetectiontool.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.cent
import audiodetectiontool.shared.generated.resources.status_flat
import audiodetectiontool.shared.generated.resources.status_in_tune
import audiodetectiontool.shared.generated.resources.status_listening
import audiodetectiontool.shared.generated.resources.status_paused
import audiodetectiontool.shared.generated.resources.status_sharp
import audiodetectiontool.shared.generated.resources.status_standby
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

private fun formatDecimal(value: Float, decimals: Int): String {
    val factor = when (decimals) {
        1 -> 10f
        else -> 100f
    }
    val scaled = (value * factor).roundToInt()
    val sign = if (scaled < 0) "-" else ""
    val absScaled = abs(scaled)
    val integerPart = absScaled / factor.toInt()
    val fracPart = (absScaled % factor.toInt()).toString().padStart(decimals, '0')
    return "$sign$integerPart.$fracPart"
}

@Composable
fun PitchTrackerDisplayCard(
    noteName: String,
    cents: Float,
    hz: Float,
    modifier: Modifier = Modifier,
    isRecording: Boolean = false,
    isPausing: Boolean = false
) {
    val hasSignal = hz > 20f
    val clampedCents = cents.coerceIn(-50f, 50f)
    val animatedCents by animateFloatAsState(
        targetValue = if (hasSignal) clampedCents else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "CentsAnimation"
    )

    val colorScheme = MaterialTheme.colorScheme
    val absCents = abs(clampedCents)

    val targetAccentColor = when {
        !hasSignal -> colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        absCents < 5f -> colorScheme.primary
        absCents < 20f -> colorScheme.tertiary
        else -> colorScheme.error
    }
    val accentColor by animateColorAsState(
        targetValue = targetAccentColor,
        label = "TuningAccentColor"
    )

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

    val tuningVerdict = when {
        !hasSignal -> null
        absCents < 5f -> stringResource(Res.string.status_in_tune)
        clampedCents < 0f -> stringResource(Res.string.status_flat)
        else -> stringResource(Res.string.status_sharp)
    }

    val textMeasurer = rememberTextMeasurer()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top status & verdict row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (tuningVerdict != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = tuningVerdict,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                    }
                }
            }

            // Hero note display
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (hasSignal) {
                    accentColor.copy(alpha = 0.10f)
                } else {
                    colorScheme.surfaceContainer
                },
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (hasSignal) {
                        accentColor.copy(alpha = 0.35f)
                    } else {
                        colorScheme.outlineVariant.copy(alpha = 0.4f)
                    }
                ),
                modifier = Modifier.size(width = 168.dp, height = 112.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = noteName,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 56.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (hasSignal) accentColor else colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                }
            }

            // Precision cent gauge
            val tickLabelStyle = TextStyle(
                color = colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
            ) {
                val horizontalInset = 14.dp.toPx()
                val trackLeft = horizontalInset
                val trackRight = size.width - horizontalInset
                val trackWidth = (trackRight - trackLeft).coerceAtLeast(1f)
                val centerX = trackLeft + trackWidth / 2f
                val trackCenterY = 28.dp.toPx()

                // Base track
                drawRoundRect(
                    color = colorScheme.surfaceContainerHighest,
                    topLeft = Offset(trackLeft, trackCenterY - 5.dp.toPx()),
                    size = Size(trackWidth, 10.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx())
                )

                // In-tune sweet spot band (±5 cents)
                val sweetSpotHalfWidth = (5f / 50f) * (trackWidth / 2f)
                drawRoundRect(
                    color = colorScheme.primary.copy(alpha = 0.18f),
                    topLeft = Offset(centerX - sweetSpotHalfWidth, trackCenterY - 14.dp.toPx()),
                    size = Size(sweetSpotHalfWidth * 2f, 28.dp.toPx()),
                    cornerRadius = CornerRadius(8.dp.toPx())
                )

                // Ticks every 5 cents
                for (centTick in -50..50 step 5) {
                    val x = centerX + (centTick / 50f) * (trackWidth / 2f)
                    val isCenter = centTick == 0
                    val isMajor = centTick % 25 == 0
                    val tickHeight = when {
                        isCenter -> 30.dp.toPx()
                        isMajor -> 20.dp.toPx()
                        else -> 11.dp.toPx()
                    }
                    val strokeWidth = when {
                        isCenter -> 2.5.dp.toPx()
                        isMajor -> 1.8.dp.toPx()
                        else -> 1.dp.toPx()
                    }
                    val tickColor = when {
                        isCenter -> colorScheme.primary
                        isMajor -> colorScheme.outline
                        else -> colorScheme.outlineVariant
                    }

                    drawLine(
                        color = tickColor,
                        start = Offset(x, trackCenterY - tickHeight / 2f),
                        end = Offset(x, trackCenterY + tickHeight / 2f),
                        strokeWidth = strokeWidth
                    )

                    if (isMajor) {
                        val label = when {
                            centTick > 0 -> "+$centTick"
                            else -> "$centTick"
                        }
                        val layoutResult = textMeasurer.measure(label, style = tickLabelStyle)
                        drawText(
                            textLayoutResult = layoutResult,
                            topLeft = Offset(
                                x = (x - layoutResult.size.width / 2f).coerceIn(
                                    0f,
                                    size.width - layoutResult.size.width
                                ),
                                y = trackCenterY + 22.dp.toPx()
                            )
                        )
                    }
                }

                // Active indicator needle & halo
                if (hasSignal) {
                    val indicatorX = centerX + (animatedCents / 50f) * (trackWidth / 2f)
                    drawCircle(
                        color = accentColor.copy(alpha = 0.22f),
                        radius = 15.dp.toPx(),
                        center = Offset(indicatorX, trackCenterY)
                    )
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(indicatorX - 3.dp.toPx(), trackCenterY - 17.dp.toPx()),
                        size = Size(6.dp.toPx(), 34.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx())
                    )
                }
            }

            // Bottom numeric metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val centsLabel = if (hasSignal) {
                    val prefix = if (clampedCents > 0.05f) "+" else ""
                    "$prefix${formatDecimal(clampedCents, 1)} ${stringResource(Res.string.cent)}"
                } else {
                    "-- ${stringResource(Res.string.cent)}"
                }
                val hzLabel = if (hasSignal) {
                    "${formatDecimal(hz, 2)} Hz"
                } else {
                    "-- Hz"
                }

                MetricPill(
                    value = centsLabel,
                    accent = if (hasSignal) accentColor else colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    value = hzLabel,
                    accent = colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricPill(
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Preview
@Composable
private fun PitchTrackerDisplayCardPreview() {
    MaterialTheme {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PitchTrackerDisplayCard(
                noteName = "A4",
                cents = 1.2f,
                hz = 440.3f,
                isRecording = true,
                isPausing = false
            )
            PitchTrackerDisplayCard(
                noteName = "--",
                cents = 0f,
                hz = 0f,
                isRecording = false,
                isPausing = false
            )
        }
    }
}
