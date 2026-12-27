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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.github.sor2171.audiodetectiontool.core.entity.AppSettings
import com.github.sor2171.audiodetectiontool.core.entity.LoadedAudioFile
import com.github.sor2171.audiodetectiontool.core.entity.Screens
import com.github.sor2171.audiodetectiontool.core.service.SettingsRepository
import com.github.sor2171.audiodetectiontool.core.service.decodeAudioFile
import io.github.sor2171.kaudioanalyser.entity.FileLoudnessReport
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

private val SupportedAudioExtensions = listOf(
    "wav", "mp3", "flac", "ogg", "m4a", "aac", "opus", "aif", "aiff", "au", "wma"
)

@Composable
@Preview
fun App() {
    val platformData = getPlatform()
    val scope = rememberCoroutineScope()

    val storedSettings by SettingsRepository.settings.collectAsState()
    val appSettings = storedSettings ?: AppSettings.Default

    LaunchedEffect(Unit) {
        SettingsRepository.load()
    }

    var isRecording by rememberSaveable { mutableStateOf(false) }
    var isPausing by rememberSaveable { mutableStateOf(false) }

    var currentScreen by rememberSaveable { mutableStateOf(Screens.PitchDetector) }

    // Shared audio file & temp file control state
    var loadedAudio by remember { mutableStateOf<LoadedAudioFile?>(null) }
    var cachedLoudnessReport by remember { mutableStateOf<FileLoudnessReport?>(null) }
    var isDecodingAudio by remember { mutableStateOf(false) }
    var audioDecodeError by remember { mutableStateOf<String?>(null) }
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
                    deletionPolicy = appSettings.tempDeletionPolicy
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
                deletionPolicy = appSettings.tempDeletionPolicy,
                onDeletionPolicyChange = { v -> SettingsRepository.update { it.copy(tempDeletionPolicy = v) } },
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
                            bufferSize = appSettings.bufferSize,
                            audioQuality = appSettings.audioQuality,
                            a4Frequency = appSettings.a4Frequency,
                            noteStyle = appSettings.noteStyle,
                            isRecording = isRecording,
                            isPausing = isPausing,
                            onBufferSizeChange = { v -> SettingsRepository.update { it.copy(bufferSize = v) } },
                            onQualityChange = { v -> SettingsRepository.update { it.copy(audioQuality = v) } },
                            onStyleChange = { v -> SettingsRepository.update { it.copy(noteStyle = v) } },
                            onFrequencyChange = { v -> SettingsRepository.update { it.copy(a4Frequency = v) } },
                            onStartRecording = { isRecording = true },
                            onStopRecording = { isRecording = false; isPausing = false },
                            onPauseRecording = { isPausing = !isPausing },
                            onBack = backToTools
                        )

                        Screens.RealtimeLoudness -> RealtimeLoudnessScreen(
                            bufferSize = appSettings.bufferSize,
                            audioQuality = appSettings.audioQuality,
                            a4Frequency = appSettings.a4Frequency,
                            noteStyle = appSettings.noteStyle,
                            loudnessUnit = appSettings.loudnessUnit,
                            loudnessTarget = appSettings.loudnessTarget,
                            splCalibrationOffset = appSettings.splCalibrationOffset,
                            isRecording = isRecording,
                            isPausing = isPausing,
                            onBufferSizeChange = { v -> SettingsRepository.update { it.copy(bufferSize = v) } },
                            onQualityChange = { v -> SettingsRepository.update { it.copy(audioQuality = v) } },
                            onStyleChange = { v -> SettingsRepository.update { it.copy(noteStyle = v) } },
                            onFrequencyChange = { v -> SettingsRepository.update { it.copy(a4Frequency = v) } },
                            onLoudnessUnitChange = { v -> SettingsRepository.update { it.copy(loudnessUnit = v) } },
                            onLoudnessTargetChange = { v -> SettingsRepository.update { it.copy(loudnessTarget = v) } },
                            onSplOffsetChange = { v -> SettingsRepository.update { it.copy(splCalibrationOffset = v) } },
                            onStartRecording = { isRecording = true },
                            onStopRecording = { isRecording = false; isPausing = false },
                            onPauseRecording = { isPausing = !isPausing },
                            onBack = backToTools
                        )

                        Screens.Spectrum -> SpectrumScreen(
                            bufferSize = appSettings.bufferSize,
                            audioQuality = appSettings.audioQuality,
                            a4Frequency = appSettings.a4Frequency,
                            noteStyle = appSettings.noteStyle,
                            isRecording = isRecording,
                            isPausing = isPausing,
                            onBufferSizeChange = { v -> SettingsRepository.update { it.copy(bufferSize = v) } },
                            onQualityChange = { v -> SettingsRepository.update { it.copy(audioQuality = v) } },
                            onStyleChange = { v -> SettingsRepository.update { it.copy(noteStyle = v) } },
                            onFrequencyChange = { v -> SettingsRepository.update { it.copy(a4Frequency = v) } },
                            onStartRecording = { isRecording = true },
                            onStopRecording = { isRecording = false; isPausing = false },
                            onPauseRecording = { isPausing = !isPausing },
                            onBack = backToTools
                        )

                        Screens.FileSpectrogram -> FileSpectrogramScreen(
                            loadedAudio = loadedAudio,
                            isLoading = isDecodingAudio,
                            errorMessage = audioDecodeError,
                            bufferSize = appSettings.bufferSize,
                            audioQuality = appSettings.audioQuality,
                            a4Frequency = appSettings.a4Frequency,
                            noteStyle = appSettings.noteStyle,
                            onPickFile = { filePicker.launch() },
                            onOpenFileControl = { showFileControlDialog = true },
                            onBufferSizeChange = { v -> SettingsRepository.update { it.copy(bufferSize = v) } },
                            onQualityChange = { v -> SettingsRepository.update { it.copy(audioQuality = v) } },
                            onStyleChange = { v -> SettingsRepository.update { it.copy(noteStyle = v) } },
                            onFrequencyChange = { v -> SettingsRepository.update { it.copy(a4Frequency = v) } },
                            onBack = backToTools
                        )

                        Screens.FileLoudness -> FileLoudnessScreen(
                            loadedAudio = loadedAudio,
                            cachedFullReport = cachedLoudnessReport,
                            onFullReportComputed = { cachedLoudnessReport = it },
                            isLoading = isDecodingAudio,
                            errorMessage = audioDecodeError,
                            bufferSize = appSettings.bufferSize,
                            audioQuality = appSettings.audioQuality,
                            a4Frequency = appSettings.a4Frequency,
                            noteStyle = appSettings.noteStyle,
                            loudnessUnit = appSettings.loudnessUnit,
                            loudnessTarget = appSettings.loudnessTarget,
                            splCalibrationOffset = appSettings.splCalibrationOffset,
                            onPickFile = { filePicker.launch() },
                            onOpenFileControl = { showFileControlDialog = true },
                            onBufferSizeChange = { v -> SettingsRepository.update { it.copy(bufferSize = v) } },
                            onQualityChange = { v -> SettingsRepository.update { it.copy(audioQuality = v) } },
                            onStyleChange = { v -> SettingsRepository.update { it.copy(noteStyle = v) } },
                            onFrequencyChange = { v -> SettingsRepository.update { it.copy(a4Frequency = v) } },
                            onLoudnessUnitChange = { v -> SettingsRepository.update { it.copy(loudnessUnit = v) } },
                            onLoudnessTargetChange = { v -> SettingsRepository.update { it.copy(loudnessTarget = v) } },
                            onSplOffsetChange = { v -> SettingsRepository.update { it.copy(splCalibrationOffset = v) } },
                            onBack = backToTools
                        )

                        Screens.AllFeatures -> ToolsHubScreen(
                            bufferSize = appSettings.bufferSize,
                            audioQuality = appSettings.audioQuality,
                            a4Frequency = appSettings.a4Frequency,
                            noteStyle = appSettings.noteStyle,
                            isRecording = isRecording,
                            isPausing = isPausing,
                            loadedAudio = loadedAudio,
                            deletionPolicy = appSettings.tempDeletionPolicy,
                            onOpenFileControl = { showFileControlDialog = true },
                            onSelectFeature = { target -> currentScreen = target },
                            onBufferSizeChange = { v -> SettingsRepository.update { it.copy(bufferSize = v) } },
                            onQualityChange = { v -> SettingsRepository.update { it.copy(audioQuality = v) } },
                            onStyleChange = { v -> SettingsRepository.update { it.copy(noteStyle = v) } },
                            onFrequencyChange = { v -> SettingsRepository.update { it.copy(a4Frequency = v) } }
                        )
                    }
                }
            }
        }
    }
}
