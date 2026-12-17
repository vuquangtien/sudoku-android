package dev.tien.sudoku.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.CancellationException

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class VisualPalette { CLASSIC_LIGHT, CLASSIC_DARK, OCEAN, FOREST, WARM_PAPER, HIGH_CONTRAST }

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val visualPalette: VisualPalette = VisualPalette.CLASSIC_LIGHT,
    val showErrorFeedback: Boolean = true,
    val highlightRelatedCells: Boolean = true,
    val highlightMatchingNumbers: Boolean = true,
    val showAutomaticCandidates: Boolean = false,
    val autoRemoveInvalidNotes: Boolean = true,
    val soundEnabled: Boolean = false,
    val vibrationEnabled: Boolean = false,
    val reducedMotion: Boolean = false,
    val readError: String? = null,
)

sealed interface PreferenceWriteResult {
    data object Saved : PreferenceWriteResult
    data class Failed(val reason: String) : PreferenceWriteResult
}

interface SettingsRepository {
    val preferences: Flow<AppPreferences>
    suspend fun setThemeMode(mode: ThemeMode): PreferenceWriteResult
    suspend fun setVisualPalette(palette: VisualPalette): PreferenceWriteResult
    suspend fun setSoundEnabled(enabled: Boolean): PreferenceWriteResult
    suspend fun setVibrationEnabled(enabled: Boolean): PreferenceWriteResult
    suspend fun setReducedMotion(enabled: Boolean): PreferenceWriteResult
    suspend fun setShowErrorFeedback(enabled: Boolean): PreferenceWriteResult
    suspend fun setHighlightRelatedCells(enabled: Boolean): PreferenceWriteResult
    suspend fun setHighlightMatchingNumbers(enabled: Boolean): PreferenceWriteResult
    suspend fun setShowAutomaticCandidates(enabled: Boolean): PreferenceWriteResult
    suspend fun setAutoRemoveInvalidNotes(enabled: Boolean): PreferenceWriteResult
}

private val Context.sudokuPreferences by preferencesDataStore(name = "sudoku_settings")

/** One application-scoped Preferences DataStore; invalid values safely fall back to SYSTEM. */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {
    constructor(context: Context) : this(context.applicationContext.sudokuPreferences)

    override val preferences: Flow<AppPreferences> = dataStore.data
        .map { values ->
            val mode = values[THEME_MODE]
                ?.let { value -> ThemeMode.entries.firstOrNull { it.name == value } }
                ?: ThemeMode.SYSTEM
            val palette = values[VISUAL_PALETTE]
                ?.let { value -> VisualPalette.entries.firstOrNull { it.name == value } }
                ?: VisualPalette.CLASSIC_LIGHT
            AppPreferences(
                themeMode = mode,
                visualPalette = palette,
                showErrorFeedback = values[SHOW_ERROR_FEEDBACK] ?: true,
                highlightRelatedCells = values[HIGHLIGHT_RELATED] ?: true,
                highlightMatchingNumbers = values[HIGHLIGHT_MATCHING] ?: true,
                showAutomaticCandidates = values[SHOW_AUTOMATIC_CANDIDATES] ?: false,
                autoRemoveInvalidNotes = values[AUTO_REMOVE_INVALID_NOTES] ?: true,
                soundEnabled = values[SOUND_ENABLED_BOOL] ?: false,
                vibrationEnabled = values[VIBRATION_ENABLED] ?: false,
                reducedMotion = values[REDUCED_MOTION] ?: false,
            )
        }
        .distinctUntilChanged()
        .catch { failure ->
            emit(AppPreferences(readError = failure.message ?: "Couldn't read saved preferences"))
        }

    override suspend fun setThemeMode(mode: ThemeMode): PreferenceWriteResult = try {
        dataStore.edit { values -> values[THEME_MODE] = mode.name }
        PreferenceWriteResult.Saved
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: IOException) {
        PreferenceWriteResult.Failed(failure.message ?: "Couldn't save the appearance preference")
    } catch (failure: Exception) {
        PreferenceWriteResult.Failed(failure.message ?: "Couldn't update the appearance preference")
    }

    override suspend fun setVisualPalette(palette: VisualPalette): PreferenceWriteResult = write(VISUAL_PALETTE, palette.name)
    override suspend fun setSoundEnabled(enabled: Boolean): PreferenceWriteResult = write(SOUND_ENABLED_BOOL, enabled)
    override suspend fun setVibrationEnabled(enabled: Boolean): PreferenceWriteResult = write(VIBRATION_ENABLED, enabled)
    override suspend fun setReducedMotion(enabled: Boolean): PreferenceWriteResult = write(REDUCED_MOTION, enabled)

    override suspend fun setShowErrorFeedback(enabled: Boolean): PreferenceWriteResult = write(SHOW_ERROR_FEEDBACK, enabled)
    override suspend fun setHighlightRelatedCells(enabled: Boolean): PreferenceWriteResult = write(HIGHLIGHT_RELATED, enabled)
    override suspend fun setHighlightMatchingNumbers(enabled: Boolean): PreferenceWriteResult = write(HIGHLIGHT_MATCHING, enabled)
    override suspend fun setShowAutomaticCandidates(enabled: Boolean): PreferenceWriteResult = write(SHOW_AUTOMATIC_CANDIDATES, enabled)
    override suspend fun setAutoRemoveInvalidNotes(enabled: Boolean): PreferenceWriteResult = write(AUTO_REMOVE_INVALID_NOTES, enabled)

    private suspend fun write(key: androidx.datastore.preferences.core.Preferences.Key<Boolean>, value: Boolean): PreferenceWriteResult = try {
        dataStore.edit { it[key] = value }
        PreferenceWriteResult.Saved
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        PreferenceWriteResult.Failed(failure.message ?: "Couldn't save this preference")
    }

    private suspend fun write(key: androidx.datastore.preferences.core.Preferences.Key<String>, value: String): PreferenceWriteResult = try {
        dataStore.edit { it[key] = value }
        PreferenceWriteResult.Saved
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        PreferenceWriteResult.Failed(failure.message ?: "Couldn't save this preference")
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VISUAL_PALETTE = stringPreferencesKey("visual_palette")
        val SHOW_ERROR_FEEDBACK = androidx.datastore.preferences.core.booleanPreferencesKey("show_error_feedback")
        val HIGHLIGHT_RELATED = androidx.datastore.preferences.core.booleanPreferencesKey("highlight_related_cells")
        val HIGHLIGHT_MATCHING = androidx.datastore.preferences.core.booleanPreferencesKey("highlight_matching_numbers")
        val SHOW_AUTOMATIC_CANDIDATES = androidx.datastore.preferences.core.booleanPreferencesKey("show_automatic_candidates")
        val AUTO_REMOVE_INVALID_NOTES = androidx.datastore.preferences.core.booleanPreferencesKey("auto_remove_invalid_notes")
        val SOUND_ENABLED_BOOL = androidx.datastore.preferences.core.booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = androidx.datastore.preferences.core.booleanPreferencesKey("vibration_enabled")
        val REDUCED_MOTION = androidx.datastore.preferences.core.booleanPreferencesKey("reduced_motion")
    }
}
