package com.github.sor2171.audiodetectiontool.core.entity

import androidx.compose.runtime.Composable
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.category_file_analysis
import audiodetectiontool.shared.generated.resources.category_realtime_analysis
import org.jetbrains.compose.resources.stringResource

enum class FeatureCategory(
    val title: @Composable () -> String
) {
    RealTimeAnalysis(
        title = { stringResource(Res.string.category_realtime_analysis) }
    ),
    FileAnalysis(
        title = { stringResource(Res.string.category_file_analysis) }
    )
}
