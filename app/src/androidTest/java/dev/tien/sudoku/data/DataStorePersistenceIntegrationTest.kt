package dev.tien.sudoku.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tien.sudoku.data.settings.AppPreferences
import dev.tien.sudoku.data.settings.DataStoreSettingsRepository
import dev.tien.sudoku.data.settings.PreferenceWriteResult
import dev.tien.sudoku.data.settings.ThemeMode
import dev.tien.sudoku.data.settings.VisualPalette
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DataStorePersistenceIntegrationTest {
    @Test
    fun realPreferencesStoreDefaultsUpdatesAndReopensFromTemporaryFile() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "settings-${UUID.randomUUID()}.preferences_pb")
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val firstStore = PreferenceDataStoreFactory.create(
            scope = firstScope,
            produceFile = { file },
        )
        val firstRepository = DataStoreSettingsRepository(firstStore)

        assertEquals(AppPreferences(ThemeMode.SYSTEM), firstRepository.preferences.first())
        assertEquals(PreferenceWriteResult.Saved, firstRepository.setThemeMode(ThemeMode.DARK))
        assertEquals(PreferenceWriteResult.Saved, firstRepository.setVisualPalette(VisualPalette.OCEAN))
        assertEquals(PreferenceWriteResult.Saved, firstRepository.setSoundEnabled(true))
        assertEquals(PreferenceWriteResult.Saved, firstRepository.setVibrationEnabled(true))
        assertEquals(PreferenceWriteResult.Saved, firstRepository.setReducedMotion(true))
        assertEquals(PreferenceWriteResult.Saved, firstRepository.setShowErrorFeedback(false))
        assertEquals(PreferenceWriteResult.Saved, firstRepository.setHighlightRelatedCells(false))
        assertEquals(PreferenceWriteResult.Saved, firstRepository.setHighlightMatchingNumbers(true))
        assertEquals(PreferenceWriteResult.Saved, firstRepository.setShowAutomaticCandidates(true))
        assertEquals(PreferenceWriteResult.Saved, firstRepository.setAutoRemoveInvalidNotes(false))
        assertEquals(
            AppPreferences(ThemeMode.DARK, visualPalette = VisualPalette.OCEAN, showErrorFeedback = false, highlightRelatedCells = false, highlightMatchingNumbers = true, showAutomaticCandidates = true, autoRemoveInvalidNotes = false, soundEnabled = true, vibrationEnabled = true, reducedMotion = true),
            firstRepository.preferences.first(),
        )
        assertTrue(file.exists())
        firstScope.cancel()

        val reopenedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val reopenedStore = PreferenceDataStoreFactory.create(
            scope = reopenedScope,
            produceFile = { file },
        )
        try {
            val reopenedRepository = DataStoreSettingsRepository(reopenedStore)
            assertEquals(
                AppPreferences(ThemeMode.DARK, visualPalette = VisualPalette.OCEAN, showErrorFeedback = false, highlightRelatedCells = false, highlightMatchingNumbers = true, showAutomaticCandidates = true, autoRemoveInvalidNotes = false, soundEnabled = true, vibrationEnabled = true, reducedMotion = true),
                reopenedRepository.preferences.first(),
            )
            reopenedStore.edit { values ->
                values[stringPreferencesKey("theme_mode")] = "INVALID"
                values[stringPreferencesKey("visual_palette")] = "INVALID"
            }
            assertEquals(
                AppPreferences(ThemeMode.SYSTEM, showErrorFeedback = false, highlightRelatedCells = false, highlightMatchingNumbers = true, showAutomaticCandidates = true, autoRemoveInvalidNotes = false, soundEnabled = true, vibrationEnabled = true, reducedMotion = true),
                reopenedRepository.preferences.first(),
            )
        } finally {
            reopenedScope.cancel()
            file.delete()
        }
    }
}
