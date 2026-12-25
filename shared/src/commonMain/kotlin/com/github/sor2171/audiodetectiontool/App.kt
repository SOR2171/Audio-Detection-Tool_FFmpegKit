package com.github.sor2171.audiodetectiontool

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.sor2171.audiodetectiontool.core.entity.NoteNameStyle
import com.github.sor2171.audiodetectiontool.core.entity.Screens
import com.github.sor2171.audiodetectiontool.ui.screens.PitchTrackerScreen
import com.github.sor2171.audiodetectiontool.ui.screens.SpectrumScreen
import com.github.sor2171.audiodetectiontool.ui.screens.ToolsHubScreen
import com.github.sor2171.audiodetectiontool.ui.theme.AppTheme
import space.kodio.core.AudioQuality

@Composable
@Preview
fun App() {
    val platformData = getPlatform()

    var bufferSize by rememberSaveable { mutableStateOf(4096) }
    var audioQuality by rememberSaveable { mutableStateOf(AudioQuality.Standard) }
    var a4Frequency by rememberSaveable { mutableStateOf(440f) }
    var noteStyle by rememberSaveable { mutableStateOf(NoteNameStyle.Scientific) }

    var isRecording by rememberSaveable { mutableStateOf(false) }
    var isPausing by rememberSaveable { mutableStateOf(false) }

    var currentScreen by rememberSaveable { mutableStateOf(Screens.PitchDetector) }

    val navBarItems = Screens.navBarEntries
    val activeNavItem = if (currentScreen.pinnedInNavBar) currentScreen else Screens.AllFeatures

    @Composable
    fun NavigationRailItems() {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            navBarItems.forEach { screen ->
                val selected = activeNavItem == screen
                NavigationRailItem(
                    selected = selected,
                    onClick = { currentScreen = screen },
                    icon = {
                        Icon(
                            imageVector = if (selected) screen.selectedIcon else screen.icon,
                            contentDescription = screen.title()
                        )
                    },
                    label = { Text(screen.title()) }
                )
            }
        }
    }

    @Composable
    fun RowScope.NavigationBarItems() {
        navBarItems.forEach { screen ->
            val selected = activeNavItem == screen
            NavigationBarItem(
                selected = selected,
                onClick = { currentScreen = screen },
                icon = {
                    Icon(
                        imageVector = if (selected) screen.selectedIcon else screen.icon,
                        contentDescription = screen.title()
                    )
                },
                label = { Text(screen.title()) }
            )
        }
    }

    AppTheme(platformData) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val showNavigationRail = maxWidth > maxHeight

            Row(modifier = Modifier.fillMaxSize()) {
                if (showNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        NavigationRailItems()
                    }
                    VerticalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        if (!showNavigationRail) {
                            Column {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    tonalElevation = 0.dp
                                ) {
                                    NavigationBarItems()
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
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

                                Screens.AllFeatures -> ToolsHubScreen(
                                    bufferSize = bufferSize,
                                    audioQuality = audioQuality,
                                    a4Frequency = a4Frequency,
                                    noteStyle = noteStyle,
                                    isRecording = isRecording,
                                    isPausing = isPausing,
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
    }
}
