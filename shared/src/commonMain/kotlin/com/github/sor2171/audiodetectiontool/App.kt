package com.github.sor2171.audiodetectiontool

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.decode_failed
import audiodetectiontool.shared.generated.resources.open_audio_file
import com.github.sor2171.audiodetectiontool.core.entity.LoadedAudioFile
import com.github.sor2171.audiodetectiontool.core.entity.Screens
import io.github.sor2171.kaudioanalyser.entity.FileLoudnessReport
import io.github.sor2171.kaudioanalyser.entity.LoudnessTargetPreset
import io.github.sor2171.kaudioanalyser.entity.LoudnessUnit
import io.github.sor2171.kaudioanalyser.entity.NoteNameStyle
import com.github.sor2171.audiodetectiontool.core.entity.TempFileDeletionPolicy
import com.github.sor2171.audiodetectiontool.core.service.decodeAudioFile
import com.github.sor2171.audiodetectiontool.ui.component.FileControlDialog
import com.github.sor2171.audiodetectiontool.ui.screens.FileLoudnessScreen
import com.github.sor2171.audiodetectiontool.ui.screens.FileSpectrogramScreen
import com.github.sor2171.audiodetectiontool.ui.screens.PitchTrackerScreen
import com.github.sor2171.audiodetectiontool.ui.screens.RealtimeLoudnessScreen
import com.github.sor2171.audiodetectiontool.ui.screens.SpectrumScreen
import com.github.sor2171.audiodetectiontool.ui.screens.ToolsHubScreen
import com.github.sor2171.audiodetectiontool.ui.theme.AppTheme
import io.github.vinceglb.filekit.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.core.PickerMode
import io.github.vinceglb.filekit.core.PickerType
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import space.kodio.core.AudioQuality

private val SupportedAudioExtensions = listOf(
    "wav", "mp3", "flac", "ogg", "m4a", "aac", "opus", "aif", "aiff", "au", "wma"
)

@Composable
@Preview
fun App() {
    val platformData = getPlatform()
    val scope = rememberCoroutineScope()

    var bufferSize by rememberSaveable { mutableStateOf(4096) }
    var audioQuality by rememberSaveable { mutableStateOf(AudioQuality.Standard) }
    var a4Frequency by rememberSaveable { mutableStateOf(440f) }
    var noteStyle by rememberSaveable { mutableStateOf(NoteNameStyle.Scientific) }

    var loudnessUnit by rememberSaveable { mutableStateOf(LoudnessUnit.LUFS) }
    var loudnessTarget by rememberSaveable { mutableStateOf(LoudnessTargetPreset.EbuR128) }
    var splCalibrationOffset by rememberSaveable { mutableStateOf(94f) }

    var isRecording by rememberSaveable { mutableStateOf(false) }
    var isPausing by rememberSaveable { mutableStateOf(false) }

    var currentScreen by rememberSaveable { mutableStateOf(Screens.PitchDetector) }

    // Shared audio file & temp file control state
    var loadedAudio by remember { mutableStateOf<LoadedAudioFile?>(null) }
    var cachedLoudnessReport by remember { mutableStateOf<FileLoudnessReport?>(null) }
    var isDecodingAudio by remember { mutableStateOf(false) }
    var audioDecodeError by remember { mutableStateOf<String?>(null) }
    var tempDeletionPolicy by rememberSaveable {
        mutableStateOf(TempFileDeletionPolicy.AutoOnSwitch)
    }
    var showFileControlDialog by remember { mutableStateOf(false) }

    val decodeFailedPrefix = stringResource(Res.string.decode_failed)
    val filePicker = rememberFilePickerLauncher(
        type = PickerType.File(extensions = SupportedAudioExtensions),
        mode = PickerMode.Single,
        title = stringResource(Res.string.open_audio_file)
    ) { platformFile ->
        if (platformFile == null) return@rememberFilePickerLauncher
        scope.launch {
            isDecodingAudio = true
            audioDecodeError = null
            try {
                val bytes = platformFile.readBytes()
                val result = decodeAudioFile(
                    fileName = platformFile.name,
                    fileBytes = bytes,
                    deletionPolicy = tempDeletionPolicy
                )
                result.onSuccess { audio ->
                    loadedAudio = audio
                    cachedLoudnessReport = null
                }.onFailure { err ->
                    audioDecodeError = "$decodeFailedPrefix: ${err.message.orEmpty()}"
                }
            } catch (e: Exception) {
                audioDecodeError = "$decodeFailedPrefix: ${e.message.orEmpty()}"
            } finally {
                isDecodingAudio = false
            }
        }
    }

    val navBarItems = Screens.navBarEntries
    val activeNavItem = if (currentScreen.pinnedInNavBar) currentScreen else Screens.AllFeatures

    AppTheme(platformData) {
        if (showFileControlDialog) {
            FileControlDialog(
                loadedAudio = loadedAudio,
                isDecoding = isDecodingAudio,
                deletionPolicy = tempDeletionPolicy,
                onDeletionPolicyChange = { tempDeletionPolicy = it },
                onPickFile = { filePicker.launch() },
                onDismissRequest = { showFileControlDialog = false }
            )
        }

        NavigationSuiteScaffold(
            primaryActionContent = { Spacer(Modifier.height(16.dp)) },
            navigationItems = {
                navBarItems.forEach { screen ->
                    val selected = activeNavItem == screen
                    NavigationSuiteItem(
                        icon = {
                            Icon(
                                imageVector = if (selected) screen.selectedIcon else screen.icon,
                                contentDescription = screen.title()
                            )
                        },
                        label = { Text(screen.title()) },
                        selected = selected,
                        onClick = { currentScreen = screen }
                    )
                }
            }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                color = MaterialTheme.colorScheme.background
            ) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(180)) togetherWith
                            fadeOut(animationSpec = tween(140))
                    },
                    label = "ScreenTransition"
                ) { screen ->
                    val backToTools: (() -> Unit)? = if (!screen.pinnedInNavBar) {
                        { currentScreen = Screens.AllFeatures }
                    } else {
                        null
                    }

                    when (screen) {
                        Screens.PitchDetector -> PitchTrackerScreen(
                            bufferSize = bufferSize,
                            audioQuality = audioQuality,
                            a4Frequency = a4Frequency,
                            noteStyle = noteStyle,
                            isRecording = isRecording,
                            isPausing = isPausing,
                            onBufferSizeChange = { bufferSize = it },
                            onQualityChange = { audioQuality = it },
                            onStyleChange = { noteStyle = it },
                            onFrequencyChange = { a4Frequency = it },
                            onStartRecording = { isRecording = true },
                            onStopRecording = { isRecording = false; isPausing = false },
                            onPauseRecording = { isPausing = !isPausing },
                            onBack = backToTools
                        )

                        Screens.RealtimeLoudness -> RealtimeLoudnessScreen(
                            bufferSize = bufferSize,
                            audioQuality = audioQuality,
                            a4Frequency = a4Frequency,
                            noteStyle = noteStyle,
                            loudnessUnit = loudnessUnit,
                            loudnessTarget = loudnessTarget,
                            splCalibrationOffset = splCalibrationOffset,
                            isRecording = isRecording,
                            isPausing = isPausing,
                            onBufferSizeChange = { bufferSize = it },
                            onQualityChange = { audioQuality = it },
                            onStyleChange = { noteStyle = it },
                            onFrequencyChange = { a4Frequency = it },
                            onLoudnessUnitChange = { loudnessUnit = it },
                            onLoudnessTargetChange = { loudnessTarget = it },
                            onSplOffsetChange = { splCalibrationOffset = it },
                            onStartRecording = { isRecording = true },
                            onStopRecording = { isRecording = false; isPausing = false },
                            onPauseRecording = { isPausing = !isPausing },
                            onBack = backToTools
                        )

                        Screens.Spectrum -> SpectrumScreen(
                            bufferSize = bufferSize,
                            audioQuality = audioQuality,
                            a4Frequency = a4Frequency,
                            noteStyle = noteStyle,
                            isRecording = isRecording,
                            isPausing = isPausing,
                            onBufferSizeChange = { bufferSize = it },
                            onQualityChange = { audioQuality = it },
                            onStyleChange = { noteStyle = it },
                            onFrequencyChange = { a4Frequency = it },
                            onStartRecording = { isRecording = true },
                            onStopRecording = { isRecording = false; isPausing = false },
                            onPauseRecording = { isPausing = !isPausing },
                            onBack = backToTools
                        )

                        Screens.FileSpectrogram -> FileSpectrogramScreen(
                            loadedAudio = loadedAudio,
                            isLoading = isDecodingAudio,
                            errorMessage = audioDecodeError,
                            bufferSize = bufferSize,
                            audioQuality = audioQuality,
                            a4Frequency = a4Frequency,
                            noteStyle = noteStyle,
                            onPickFile = { filePicker.launch() },
                            onOpenFileControl = { showFileControlDialog = true },
                            onBufferSizeChange = { bufferSize = it },
                            onQualityChange = { audioQuality = it },
                            onStyleChange = { noteStyle = it },
                            onFrequencyChange = { a4Frequency = it },
                            onBack = backToTools
                        )

                        Screens.FileLoudness -> FileLoudnessScreen(
                            loadedAudio = loadedAudio,
                            cachedFullReport = cachedLoudnessReport,
                            onFullReportComputed = { cachedLoudnessReport = it },
                            isLoading = isDecodingAudio,
                            errorMessage = audioDecodeError,
                            bufferSize = bufferSize,
                            audioQuality = audioQuality,
                            a4Frequency = a4Frequency,
                            noteStyle = noteStyle,
                            loudnessUnit = loudnessUnit,
                            loudnessTarget = loudnessTarget,
                            splCalibrationOffset = splCalibrationOffset,
                            onPickFile = { filePicker.launch() },
                            onOpenFileControl = { showFileControlDialog = true },
                            onBufferSizeChange = { bufferSize = it },
                            onQualityChange = { audioQuality = it },
                            onStyleChange = { noteStyle = it },
                            onFrequencyChange = { a4Frequency = it },
                            onLoudnessUnitChange = { loudnessUnit = it },
                            onLoudnessTargetChange = { loudnessTarget = it },
                            onSplOffsetChange = { splCalibrationOffset = it },
                            onBack = backToTools
                        )

                        Screens.AllFeatures -> ToolsHubScreen(
                            bufferSize = bufferSize,
                            audioQuality = audioQuality,
                            a4Frequency = a4Frequency,
                            noteStyle = noteStyle,
                            isRecording = isRecording,
                            isPausing = isPausing,
                            loadedAudio = loadedAudio,
                            deletionPolicy = tempDeletionPolicy,
                            onOpenFileControl = { showFileControlDialog = true },
                            onSelectFeature = { target -> currentScreen = target },
                            onBufferSizeChange = { bufferSize = it },
                            onQualityChange = { audioQuality = it },
                            onStyleChange = { noteStyle = it },
                            onFrequencyChange = { a4Frequency = it }
                        )
                    }
                }
            }
        }
    }
}
