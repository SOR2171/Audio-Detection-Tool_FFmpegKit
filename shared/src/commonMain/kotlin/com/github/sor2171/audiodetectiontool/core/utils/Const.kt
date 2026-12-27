package com.github.sor2171.audiodetectiontool.core.utils

import io.github.sor2171.kaudioanalyser.entity.NoteNameStyle

object Const {
    const val ANALYSIS_SAMPLE_RATE = 22050
    const val WAVEFORM_PEAK_COUNT = 1200
    val symbolOfNoteStyle = mapOf(
        NoteNameStyle.Scientific to "A4",
        NoteNameStyle.Helmholtz to "a'",
        NoteNameStyle.Solfege to "La4"
    )

    val bufferSizes = Array(5) { 2048 shl it }
}