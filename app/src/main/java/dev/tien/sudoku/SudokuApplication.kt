package dev.tien.sudoku

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dev.tien.sudoku.data.room.RoomGameRepository
import dev.tien.sudoku.data.room.SudokuDatabase
import dev.tien.sudoku.data.settings.DataStoreSettingsRepository
import dev.tien.sudoku.ui.viewmodel.GameViewModel
import dev.tien.sudoku.ui.viewmodel.HistoryViewModel
import dev.tien.sudoku.ui.viewmodel.StatisticsViewModel
import dev.tien.sudoku.ui.viewmodel.ProgressionViewModel
import dev.tien.sudoku.game.EngineGamePuzzleGenerator

class SudokuApplication : Application() {
    val container: SudokuAppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        SudokuAppContainer(this)
    }
}

/** Small application-scoped dependency container; no DI framework is needed for this project. */
class SudokuAppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = Room.databaseBuilder(
        appContext,
        SudokuDatabase::class.java,
        "sudoku_local.db",
    ).addMigrations(
        SudokuDatabase.MIGRATION_1_2,
        SudokuDatabase.MIGRATION_2_3,
        SudokuDatabase.MIGRATION_3_4,
    ).build()

    val gameRepository = RoomGameRepository(database)
    val progressionRepository = gameRepository
    val settingsRepository = DataStoreSettingsRepository(appContext)

    val historyViewModelFactory: ViewModelProvider.Factory = factoryFor(HistoryViewModel::class.java) { HistoryViewModel(gameRepository) }
    val statisticsViewModelFactory: ViewModelProvider.Factory = factoryFor(StatisticsViewModel::class.java) { StatisticsViewModel(gameRepository) }
    val progressionViewModelFactory: ViewModelProvider.Factory = factoryFor(ProgressionViewModel::class.java) { ProgressionViewModel(progressionRepository) }

    val gameViewModelFactory: ViewModelProvider.Factory = factoryFor(GameViewModel::class.java) {
            GameViewModel(
                puzzleGenerator = EngineGamePuzzleGenerator(),
                gameRepository = gameRepository,
            )
    }
}

private fun <T : ViewModel> factoryFor(type: Class<T>, create: () -> T): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM {
            if (!modelClass.isAssignableFrom(type)) throw IllegalArgumentException("Unsupported ViewModel: ${modelClass.name}")
            return create() as VM
        }
    }
