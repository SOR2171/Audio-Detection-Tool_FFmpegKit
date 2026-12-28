package com.github.sor2171.audiodetectiontool

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import com.github.sor2171.audiodetectiontool.core.entity.AppSettings
import com.github.sor2171.audiodetectiontool.core.entity.TempFileDeletionPolicy
import com.github.sor2171.audiodetectiontool.core.service.SettingsRepository
import io.github.sor2171.kaudioanalyser.entity.LoudnessTargetPreset
import io.github.sor2171.kaudioanalyser.entity.LoudnessUnit
import io.github.sor2171.kaudioanalyser.entity.NoteNameStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import space.kodio.core.AudioQuality
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class SettingsRepositoryJvmTest {

    @Test
    fun testPreferencesRoundtripWithNonDefaultValues() {
        val original = AppSettings(
            bufferSize = 8192,
            audioQuality = AudioQuality.High,
            a4Frequency = 432f,
            noteStyle = NoteNameStyle.Solfege,
            loudnessUnit = LoudnessUnit.LKFS,
            loudnessTarget = LoudnessTargetPreset.AtscA85,
            splCalibrationOffset = 102f,
            tempDeletionPolicy = TempFileDeletionPolicy.ManualOnly
        )

        val prefs = mutablePreferencesOf()
        SettingsRepository.writeToPreferences(prefs, original)
        val decoded = SettingsRepository.fromPreferences(prefs)
        assertEquals(original, decoded)
    }

    @Test
    fun testInvalidAndOutOfRangePreferencesSanitized() {
        val prefs = mutablePreferencesOf(
            intPreferencesKey("buffer_size") to 999,
            stringPreferencesKey("audio_quality") to "NonExistentQuality",
            floatPreferencesKey("a4_frequency") to 9999f,
            stringPreferencesKey("note_style") to "Helmholtz",
            floatPreferencesKey("spl_calibration_offset") to 200f
        )

        val decoded = SettingsRepository.fromPreferences(prefs)
        assertEquals(4096, decoded.bufferSize)
        assertEquals(AudioQuality.Standard, decoded.audioQuality)
        assertEquals(440f, decoded.a4Frequency)
        assertEquals(NoteNameStyle.Helmholtz, decoded.noteStyle)
        assertEquals(130f, decoded.splCalibrationOffset)
        assertEquals(AppSettings.Default.tempDeletionPolicy, decoded.tempDeletionPolicy)
    }

    @Test
    fun testDataStoreDiskPersistenceAcrossRestart() = runBlocking {
        val tempDir = Files.createTempDirectory("adt_datastore_test_").toFile()
        val storeFile = File(tempDir, SettingsRepository.DATA_STORE_FILE_NAME)
        try {
            SettingsRepository.closeAndResetForTest()
            SettingsRepository.initialize(storeFile.absolutePath)

            val initial = SettingsRepository.load()
            assertEquals(AppSettings.Default, initial)
            assertEquals(LoudnessTargetPreset.Streaming, initial.loudnessTarget)

            SettingsRepository.update {
                it.copy(
                    bufferSize = 16384,
                    a4Frequency = 442f,
                    loudnessUnit = LoudnessUnit.LKFS,
                    loudnessTarget = LoudnessTargetPreset.Podcast,
                    splCalibrationOffset = 88f,
                    tempDeletionPolicy = TempFileDeletionPolicy.AutoAfterParse
                )
            }
            delay(400.milliseconds)
            assertTrue(storeFile.isFile, "Expected DataStore file to be written to disk")

            // Simulate app restart by closing the DataStore scope and re-initializing on same path
            SettingsRepository.closeAndResetForTest()
            SettingsRepository.initialize(storeFile.absolutePath)

            val reloaded = SettingsRepository.load()
            assertEquals(16384, reloaded.bufferSize)
            assertEquals(442f, reloaded.a4Frequency)
            assertEquals(LoudnessUnit.LKFS, reloaded.loudnessUnit)
            assertEquals(LoudnessTargetPreset.Podcast, reloaded.loudnessTarget)
            assertEquals(88f, reloaded.splCalibrationOffset)
            assertEquals(TempFileDeletionPolicy.AutoAfterParse, reloaded.tempDeletionPolicy)
        } finally {
            SettingsRepository.closeAndResetForTest()
            tempDir.deleteRecursively()
        }
    }
}
