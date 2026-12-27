package com.github.sor2171.audiodetectiontool.core.entity

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.all_features
import audiodetectiontool.shared.generated.resources.file_loudness
import audiodetectiontool.shared.generated.resources.file_loudness_desc
import audiodetectiontool.shared.generated.resources.file_spectrogram
import audiodetectiontool.shared.generated.resources.file_spectrogram_desc
import audiodetectiontool.shared.generated.resources.pitch_detector
import audiodetectiontool.shared.generated.resources.pitch_detector_desc
import audiodetectiontool.shared.generated.resources.realtime_loudness
import audiodetectiontool.shared.generated.resources.realtime_loudness_desc
import audiodetectiontool.shared.generated.resources.spectrum
import audiodetectiontool.shared.generated.resources.spectrum_desc
import org.jetbrains.compose.resources.stringResource

enum class Screens(
    val title: @Composable () -> String,
    val description: @Composable () -> String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val category: FeatureCategory? = null,
    val pinnedInNavBar: Boolean = false
) {
    PitchDetector(
        title = { stringResource(Res.string.pitch_detector) },
        description = { stringResource(Res.string.pitch_detector_desc) },
        icon = Icons.Outlined.Tune,
        selectedIcon = Icons.Filled.Tune,
        category = FeatureCategory.RealTimeAnalysis,
        pinnedInNavBar = true
    ),

    RealtimeLoudness(
        title = { stringResource(Res.string.realtime_loudness) },
        description = { stringResource(Res.string.realtime_loudness_desc) },
        icon = Icons.Outlined.Speed,
        selectedIcon = Icons.Filled.Speed,
        category = FeatureCategory.RealTimeAnalysis,
        pinnedInNavBar = true
    ),

    Spectrum(
        title = { stringResource(Res.string.spectrum) },
        description = { stringResource(Res.string.spectrum_desc) },
        icon = Icons.Outlined.GraphicEq,
        selectedIcon = Icons.Filled.GraphicEq,
        category = FeatureCategory.RealTimeAnalysis,
        pinnedInNavBar = false
    ),

    FileSpectrogram(
        title = { stringResource(Res.string.file_spectrogram) },
        description = { stringResource(Res.string.file_spectrogram_desc) },
        icon = Icons.Outlined.AudioFile,
        selectedIcon = Icons.Filled.AudioFile,
        category = FeatureCategory.FileAnalysis,
        pinnedInNavBar = false
    ),

    FileLoudness(
        title = { stringResource(Res.string.file_loudness) },
        description = { stringResource(Res.string.file_loudness_desc) },
        icon = Icons.Outlined.Equalizer,
        selectedIcon = Icons.Filled.Equalizer,
        category = FeatureCategory.FileAnalysis,
        pinnedInNavBar = false
    ),

    AllFeatures(
        title = { stringResource(Res.string.all_features) },
        description = { "" },
        icon = Icons.Outlined.Apps,
        selectedIcon = Icons.Filled.Apps,
        category = null,
        pinnedInNavBar = true
    );

    val isFeature: Boolean
        get() = category != null

    companion object {
        val navBarEntries: List<Screens>
            get() = entries.filter { it.pinnedInNavBar }

        val featureEntries: List<Screens>
            get() = entries.filter { it.isFeature }
    }
}
