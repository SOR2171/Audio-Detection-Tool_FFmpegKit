package com.github.sor2171.audiodetectiontool.core.service

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.github.sor2171.audiodetectiontool.core.entity.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import okio.Path.Companion.toPath

/**
 * Persistent application settings backed by Jetpack DataStore Preferences (KMP) with an
 * in-memory [StateFlow] cache.
 *
 * Uses zero `expect/actual` declarations: platform entry points (`MainActivity` and
 * `desktopApp/main.kt`) pass the storage file path once via [initialize].
 */
object SettingsRepository {
    const val DATA_STORE_FILE_NAME = "adt_settings.preferences_pb"

    private val KEY_BUFFER_SIZE = intPreferencesKey("buffer_size")
    private val KEY_AUDIO_QUALITY = stringPreferencesKey("audio_quality")
    private val KEY_A4_FREQUENCY = floatPreferencesKey("a4_frequency")
    private val KEY_NOTE_STYLE = stringPreferencesKey("note_style")
    private val KEY_LOUDNESS_UNIT = stringPreferencesKey("loudness_unit")
    private val KEY_LOUDNESS_TARGET = stringPreferencesKey("loudness_target")
    private val KEY_SPL_OFFSET = floatPreferencesKey("spl_calibration_offset")
    private val KEY_TEMP_DELETION_POLICY = stringPreferencesKey("temp_deletion_policy")

    private var storeScope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var dataStore: DataStore<Preferences>? = null
    private var initializedPath: String? = null

    private val _settings = MutableStateFlow<AppSettings?>(null)
    val settings: StateFlow<AppSettings?> = _settings.asStateFlow()

    /**
     * Initializes the backing DataStore file at [filePath]. Safe to call multiple times
     * with the same path (idempotent).
     */
    fun initialize(filePath: String) {
        if (dataStore != null && initializedPath == filePath) return
        dataStore = PreferenceDataStoreFactory.createWithPath(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            scope = storeScope,
            produceFile = { filePath.toPath() }
        )
        initializedPath = filePath
    }

    /**
     * Loads settings from memory cache if already loaded, otherwise reads once from DataStore.
     * Falls back to [AppSettings.Default] when uninitialized (e.g. Compose previews).
     */
    suspend fun load(): AppSettings {
        _settings.value?.let { return it }
        val store = dataStore ?: return AppSettings.Default.also { _settings.value = it }
        val prefs = store.data
            .catch { emit(emptyPreferences()) }
            .first()
        return fromPreferences(prefs).also { _settings.value = it }
    }

    /**
     * Updates the in-memory cache immediately and writes the latest settings asynchronously
     * through DataStore's atomic transaction pipeline.
     */
    fun save(value: AppSettings) {
        val sanitized = value.sanitized()
        _settings.value = sanitized
        val store = dataStore ?: return
        storeScope.launch {
            store.edit { prefs ->
                writeToPreferences(prefs, _settings.value ?: sanitized)
            }
        }
    }

    /**
     * Applies [transform] to the current cached settings (or [AppSettings.Default] if not
     * yet loaded) and persists the result.
     */
    fun update(transform: (AppSettings) -> AppSettings) {
        val current = _settings.value ?: AppSettings.Default
        save(transform(current))
    }

    internal suspend fun closeAndResetForTest() {
        storeScope.coroutineContext.job.cancelAndJoin()
        storeScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStore = null
        initializedPath = null
        _settings.value = null
    }

    internal fun fromPreferences(prefs: Preferences): AppSettings {
        val defaults = AppSettings.Default
        return AppSettings(
            bufferSize = prefs[KEY_BUFFER_SIZE] ?: defaults.bufferSize,
            audioQuality = enumByName(prefs[KEY_AUDIO_QUALITY], defaults.audioQuality),
            a4Frequency = prefs[KEY_A4_FREQUENCY] ?: defaults.a4Frequency,
            noteStyle = enumByName(prefs[KEY_NOTE_STYLE], defaults.noteStyle),
            loudnessUnit = enumByName(prefs[KEY_LOUDNESS_UNIT], defaults.loudnessUnit),
            loudnessTarget = enumByName(prefs[KEY_LOUDNESS_TARGET], defaults.loudnessTarget),
            splCalibrationOffset = prefs[KEY_SPL_OFFSET] ?: defaults.splCalibrationOffset,
            tempDeletionPolicy = enumByName(
                prefs[KEY_TEMP_DELETION_POLICY],
                defaults.tempDeletionPolicy
            )
        ).sanitized()
    }

    internal fun writeToPreferences(prefs: MutablePreferences, settings: AppSettings) {
        prefs[KEY_BUFFER_SIZE] = settings.bufferSize
        prefs[KEY_AUDIO_QUALITY] = settings.audioQuality.name
        prefs[KEY_A4_FREQUENCY] = settings.a4Frequency
        prefs[KEY_NOTE_STYLE] = settings.noteStyle.name
        prefs[KEY_LOUDNESS_UNIT] = settings.loudnessUnit.name
        prefs[KEY_LOUDNESS_TARGET] = settings.loudnessTarget.name
        prefs[KEY_SPL_OFFSET] = settings.splCalibrationOffset
        prefs[KEY_TEMP_DELETION_POLICY] = settings.tempDeletionPolicy.name
    }

    private inline fun <reified T : Enum<T>> enumByName(name: String?, fallback: T): T {
        if (name.isNullOrBlank()) return fallback
        return enumValues<T>().firstOrNull { it.name == name } ?: fallback
    }
}
