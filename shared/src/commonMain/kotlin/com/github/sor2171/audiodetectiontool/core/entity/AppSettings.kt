package com.github.sor2171.audiodetectiontool.core.entity

import com.github.sor2171.audiodetectiontool.core.utils.Const
import io.github.sor2171.kaudioanalyser.entity.LoudnessTargetPreset
import io.github.sor2171.kaudioanalyser.entity.LoudnessUnit
import io.github.sor2171.kaudioanalyser.entity.NoteNameStyle
import space.kodio.core.AudioQuality

data class AppSettings(
    val bufferSize: Int = 4096,
    val audioQuality: AudioQuality = AudioQuality.Standard,
    val a4Frequency: Float = 440f,
    val noteStyle: NoteNameStyle = NoteNameStyle.Scientific,
    val loudnessUnit: LoudnessUnit = LoudnessUnit.LUFS,
    val loudnessTarget: LoudnessTargetPreset = LoudnessTargetPreset.Streaming,
    val splCalibrationOffset: Float = 94f,
    val tempDeletionPolicy: TempFileDeletionPolicy = TempFileDeletionPolicy.AutoOnSwitch
) {
    /**
     * Clamps numeric settings and validates buffer size so corrupted or hand-edited
     * configuration files never put the app in an invalid state.
     */
    fun sanitized(): AppSettings = copy(
        bufferSize = if (bufferSize in Const.bufferSizes) bufferSize else Default.bufferSize,
        a4Frequency = if (a4Frequency.isFinite() && a4Frequency in 200f..1000f) a4Frequency else Default.a4Frequency,
        splCalibrationOffset = if (splCalibrationOffset.isFinite()) splCalibrationOffset.coerceIn(60f, 130f) else Default.splCalibrationOffset
    )

    companion object {
        val Default = AppSettings()
    }
}
