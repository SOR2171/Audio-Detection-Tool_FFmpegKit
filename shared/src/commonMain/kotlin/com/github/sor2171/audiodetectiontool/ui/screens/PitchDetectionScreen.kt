package com.github.sor2171.audiodetectiontool.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.pitch_detector
import com.github.sor2171.audiodetectiontool.core.utils.Const
import io.github.sor2171.kaudioanalyser.entity.NoteData
import io.github.sor2171.kaudioanalyser.entity.NoteNameStyle
import io.github.sor2171.kaudioanalyser.service.PitchDetector
import io.github.sor2171.kaudioanalyser.utils.NoteNameFormatter
import com.github.sor2171.audiodetectiontool.getPlatform
import com.github.sor2171.audiodetectiontool.ui.component.PitchTrackerDisplayCard
import com.github.sor2171.audiodetectiontool.ui.component.RecordButtons
import com.github.sor2171.audiodetectiontool.ui.component.RecorderController
import com.github.sor2171.audiodetectiontool.ui.component.SettingCard
import com.github.sor2171.audiodetectiontool.ui.component.SettingsDialog
import com.github.sor2171.audiodetectiontool.ui.component.ToolScreenLayout
import com.github.sor2171.audiodetectiontool.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import space.kodio.core.AudioQuality

@Composable
fun PitchTrackerScreen(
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
    var detectedFrequency by remember { mutableFloatStateOf(0f) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val detector = remember(audioQuality, bufferSize) {
        PitchDetector(audioQuality.format.sampleRate, bufferSize)
    }

    RecorderController(
        isRecording = isRecording,
        isPausing = isPausing,
        audioQuality = audioQuality,
        bufferSize = bufferSize,
        performOnWindow = { floatWindow ->
            val frequency = detector.detectPitchYIN(floatWindow)
            withContext(Dispatchers.Main) {
                detectedFrequency = if (frequency > 0f) {
                    if (detectedFrequency == 0f) frequency
                    else detectedFrequency * 0.5f + frequency * 0.5f
                } else {
                    0f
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

    val styleSymbol = Const.symbolOfNoteStyle[noteStyle] ?: "A4"
    val freqLabel = if (a4Frequency % 1f == 0f) "${a4Frequency.toInt()}" else "$a4Frequency"
    val subtitle = "${audioQuality.format.sampleRate} Hz · $bufferSize · $styleSymbol=$freqLabel Hz"

    val noteData = if (detectedFrequency > 20f) {
        NoteNameFormatter.getNoteData(detectedFrequency, a4Frequency, noteStyle)
    } else {
        NoteData(name = "--", cent = 0.0f)
    }
    val noteName = noteData.name ?: "--"
    val cents = noteData.cent

    val handleStop = {
        onStopRecording()
        detectedFrequency = 0f
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val showSideSettings = maxWidth >= 780.dp && maxWidth > maxHeight

        ToolScreenLayout(
            title = stringResource(Res.string.pitch_detector),
            subtitle = subtitle,
            onBack = onBack,
            onOpenSettings = if (showSideSettings) null else {
                { showSettingsDialog = true }
            }
        ) {
            if (showSideSettings) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.35f)
                            .fillMaxHeight(),
                        contentAlignment = BiasAlignment(0f, -0.35f)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PitchTrackerDisplayCard(
                                noteName = noteName,
                                cents = cents,
                                hz = detectedFrequency,
                                isRecording = isRecording,
                                isPausing = isPausing,
                                modifier = Modifier.widthIn(max = 560.dp)
                            )

                            RecordButtons(
                                isRecording = isRecording,
                                isPausing = isPausing,
                                onStartRecording = onStartRecording,
                                onStopRecording = handleStop,
                                onPauseRecording = onPauseRecording,
                                modifier = Modifier.widthIn(max = 560.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = BiasAlignment(0f, -0.35f)
                    ) {
                        SettingCard(
                            selectedBufferSize = bufferSize,
                            selectedQuality = audioQuality,
                            selectedStyle = noteStyle,
                            a4Frequency = a4Frequency,
                            onStyleChange = onStyleChange,
                            onQualityChange = onQualityChange,
                            onBufferSizeChange = onBufferSizeChange,
                            onFrequencyChange = onFrequencyChange,
                            modifier = Modifier.widthIn(max = 380.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = BiasAlignment(0f, -0.35f)
                    ) {
                        PitchTrackerDisplayCard(
                            noteName = noteName,
                            cents = cents,
                            hz = detectedFrequency,
                            isRecording = isRecording,
                            isPausing = isPausing,
                            modifier = Modifier.widthIn(max = 520.dp)
                        )
                    }

                    RecordButtons(
                        isRecording = isRecording,
                        isPausing = isPausing,
                        onStartRecording = onStartRecording,
                        onStopRecording = handleStop,
                        onPauseRecording = onPauseRecording,
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .padding(top = 12.dp, bottom = 4.dp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PitchTrackerScreenPreview() {
    val platformData = getPlatform()
    AppTheme(platformData) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            PitchTrackerScreen(
                bufferSize = 4096,
                audioQuality = AudioQuality.Standard,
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
