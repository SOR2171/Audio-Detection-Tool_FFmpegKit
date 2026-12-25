package com.github.sor2171.audiodetectiontool.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import audiodetectiontool.shared.generated.resources.clear
import audiodetectiontool.shared.generated.resources.spectrum
import audiodetectiontool.shared.generated.resources.spectrum_empty_hint
import audiodetectiontool.shared.generated.resources.spectrum_empty_title
import com.github.sor2171.audiodetectiontool.core.entity.NoteNameStyle
import com.github.sor2171.audiodetectiontool.core.service.SpectrumAnalyzer
import com.github.sor2171.audiodetectiontool.core.utils.Const
import com.github.sor2171.audiodetectiontool.getPlatform
import com.github.sor2171.audiodetectiontool.ui.component.RecordButtons
import com.github.sor2171.audiodetectiontool.ui.component.RecorderController
import com.github.sor2171.audiodetectiontool.ui.component.SettingsDialog
import com.github.sor2171.audiodetectiontool.ui.component.ToolScreenLayout
import com.github.sor2171.audiodetectiontool.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import space.kodio.core.AudioQuality
import kotlin.math.abs
import kotlin.math.pow

private val SpectrogramBackground = Color(0xFF0E1117)

@Composable
fun SpectrumScreen(
    bufferSize: Int,
    audioQuality: AudioQuality,
    a4Frequency: Float,
    noteStyle: NoteNameStyle,
    isRecording: Boolean,
    isPausing: Boolean,
    onBufferSizeChange: (Int) -> Unit,
    onQualityChange: (AudioQuality) -> Unit,
    onStyleChange: (NoteNameStyle) -> Unit,
    onFrequencyChange: (Float) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onPauseRecording: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val analyzer = remember(bufferSize) { SpectrumAnalyzer(bufferSize) }
    val spectrumData by analyzer.spectrumState.collectAsState()
    val historyBuffer = remember { mutableStateListOf<List<Float>>() }
    val textMeasurer = rememberTextMeasurer()

    var showSettingDialog by remember { mutableStateOf(false) }
    val historySize = 64

    val pianoBinRanges = remember(audioQuality, bufferSize, a4Frequency) {
        val ranges = mutableListOf<IntRange>()
        val resolution = audioQuality.format.sampleRate.toFloat() / bufferSize
        for (n in 1..88) {
            val fLow = a4Frequency * 2f.pow((n - 0.5f - 49) / 12f)
            val fHigh = a4Frequency * 2f.pow((n + 0.5f - 49) / 12f)

            val maxBin = bufferSize / 2 - 1
            val binLow = (fLow / resolution).toInt().coerceIn(0, maxBin)
            val binHigh = (fHigh / resolution).toInt().coerceIn(0, maxBin)
            if (binLow > binHigh) {
                val fCenter = a4Frequency * 2f.pow((n - 49) / 12f)
                val binCenter = (fCenter / resolution).toInt().coerceIn(0, maxBin)
                ranges.add(binCenter..binCenter)
            } else {
                ranges.add(binLow..binHigh)
            }
        }
        ranges
    }

    RecorderController(
        isRecording = isRecording,
        isPausing = isPausing,
        audioQuality = audioQuality,
        bufferSize = bufferSize,
        performOnWindow = { floatWindow ->
            analyzer.processAudioWindow(floatWindow)
        }
    )

    if (showSettingDialog) {
        SettingsDialog(
            selectedBufferSize = bufferSize,
            selectedQuality = audioQuality,
            selectedStyle = noteStyle,
            a4Frequency = a4Frequency,
            onStyleChange = onStyleChange,
            onQualityChange = onQualityChange,
            onBufferSizeChange = onBufferSizeChange,
            onFrequencyChange = onFrequencyChange,
            onDismissRequest = { showSettingDialog = false }
        )
    }

    LaunchedEffect(spectrumData) {
        if (spectrumData.isEmpty()) return@LaunchedEffect
        val pianoData = pianoBinRanges.map { binRange ->
            var maxEnergy = -80f
            for (i in binRange) {
                if (i < spectrumData.size && spectrumData[i] > maxEnergy) {
                    maxEnergy = spectrumData[i]
                }
            }
            maxEnergy
        }
        historyBuffer.add(pianoData)
        if (historyBuffer.size > historySize) {
            historyBuffer.removeAt(0)
        }
    }

    val styleSymbol = Const.symbolOfNoteStyle[noteStyle] ?: "A4"
    val freqLabel = if (a4Frequency % 1f == 0f) "${a4Frequency.toInt()}" else "$a4Frequency"
    val subtitle = "${audioQuality.format.sampleRate} Hz · $bufferSize · $styleSymbol=$freqLabel Hz"

    ToolScreenLayout(
        title = stringResource(Res.string.spectrum),
        subtitle = subtitle,
        onBack = onBack,
        onOpenSettings = { showSettingDialog = true },
        headerActions = {
            if (historyBuffer.isNotEmpty()) {
                FilledTonalIconButton(
                    onClick = { historyBuffer.clear() },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(Res.string.clear),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    ) {

        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = SpectrogramBackground,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sliceWidth = size.width / historySize
                    val binHeight = size.height / 88f

                    if (historyBuffer.isNotEmpty()) {
                        historyBuffer.forEachIndexed { timeIndex, pianoSlice ->
                            val x = timeIndex * sliceWidth
                            pianoSlice.forEachIndexed { pianoIndex, dbValue ->
                                val r = (1.5f - abs(4f * dbValue - 3f)).coerceIn(0f, 1f)
                                val g = (1.5f - abs(4f * dbValue - 2f)).coerceIn(0f, 1f)
                                val b = (1.5f - abs(4f * dbValue - 1f)).coerceIn(0f, 1f)

                                val color = Color(red = r, green = g, blue = b)
                                val y = size.height - (pianoIndex + 1) * binHeight
                                drawRect(
                                    color = color,
                                    topLeft = Offset(x = x, y = y),
                                    size = Size(width = sliceWidth + 1f, height = binHeight + 1f)
                                )
                            }
                        }
                    }

                    // Octave separators and labels (C1 .. C8)
                    val labelStyle = TextStyle(
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        background = Color.Black.copy(alpha = 0.45f)
                    )
                    for (octave in 1..7) {
                        val cIndex = 3 + 12 * (octave - 1) // 0-based index of C1..C7 on 88-key piano
                        val lineY = size.height - cIndex * binHeight
                        val isMiddleC = octave == 4
                        drawLine(
                            color = if (isMiddleC) {
                                Color.White.copy(alpha = 0.55f)
                            } else {
                                Color.White.copy(alpha = 0.22f)
                            },
                            start = Offset(0f, lineY),
                            end = Offset(size.width, lineY),
                            strokeWidth = if (isMiddleC) 1.5f else 1f
                        )

                        val labelResult = textMeasurer.measure(" C$octave ", style = labelStyle)
                        drawText(
                            textLayoutResult = labelResult,
                            topLeft = Offset(
                                x = 8.dp.toPx(),
                                y = (lineY - labelResult.size.height - 2.dp.toPx())
                                    .coerceIn(0f, size.height - labelResult.size.height)
                            )
                        )
                    }
                }

                if (historyBuffer.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = stringResource(Res.string.spectrum_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Text(
                            text = stringResource(Res.string.spectrum_empty_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        RecordButtons(
            isRecording = isRecording,
            isPausing = isPausing,
            onStartRecording = onStartRecording,
            onStopRecording = {
                onStopRecording()
                historyBuffer.clear()
            },
            onPauseRecording = onPauseRecording,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 360.dp)
                .padding(bottom = 4.dp)
        )
    }
}

@Preview
@Composable
private fun SpectrumScreenPreview() {
    val platformData = getPlatform()
    AppTheme(platformData) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            SpectrumScreen(
                bufferSize = 4096,
                audioQuality = AudioQuality.High,
                a4Frequency = 440f,
                noteStyle = NoteNameStyle.Scientific,
                isRecording = false,
                isPausing = false,
                onBufferSizeChange = {},
                onQualityChange = {},
                onStyleChange = {},
                onFrequencyChange = {},
                onStartRecording = {},
                onStopRecording = {},
                onPauseRecording = {}
            )
        }
    }
}
