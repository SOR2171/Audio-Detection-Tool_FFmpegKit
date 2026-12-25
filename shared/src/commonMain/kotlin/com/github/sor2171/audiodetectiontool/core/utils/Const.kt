package com.github.sor2171.audiodetectiontool.core.utils

import com.github.sor2171.audiodetectiontool.core.entity.NoteNameStyle

object Const {
    const val ANALYSIS_SAMPLE_RATE = 22050
    const val WAVEFORM_PEAK_COUNT = 1200
    val symbolOfNoteStyle = mapOf(
        NoteNameStyle.Scientific to "A4",
        NoteNameStyle.Helmholtz to "a'",
        NoteNameStyle.Solfege to "La4"
    )

    val noteNamesSharp = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    val noteNamesFlat = arrayOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")
    val solfegeNames =
        arrayOf("Do", "Do#", "Re", "Re#", "Mi", "Fa", "Fa#", "Sol", "Sol#", "La", "La#", "Si")

    val bufferSizes = Array(5) { 2048 shl it }
}