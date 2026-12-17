package dev.tien.sudoku.ui.viewmodel

import androidx.lifecycle.ViewModelStore
import dev.tien.sudoku.data.CompletedGame
import dev.tien.sudoku.data.GameHistoryStatistics
import dev.tien.sudoku.data.GameRepository
import dev.tien.sudoku.data.NoOpGameRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModelsTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun historyReflectsRepositoryUpdatesAndDifficultyFilter() = runTest(mainDispatcherRule.dispatcher) {
        val recentEasy = game("easy-new", "EASY", 300_000L)
        val olderHard = game("hard-old", "HARD", 200_000L)
        val source = MutableStateFlow(listOf(recentEasy, olderHard))
        val repository = object : GameRepository by NoOpGameRepository {
            override fun observeHistory() = source
            override fun observeHistoryFiltered(difficulty: String?): Flow<List<CompletedGame>> =
                source.map { games -> if (difficulty == null) games else games.filter { it.difficulty == difficulty } }
        }
        val viewModel = HistoryViewModel(repository)
        val store = ViewModelStore().also { it.put("history", viewModel) }
        try {
            runCurrent()
            assertEquals(listOf("easy-new", "hard-old"), viewModel.state.value.games.map { it.sessionId })
            viewModel.setDifficultyFilter("HARD")
            runCurrent()
            assertEquals("HARD", viewModel.state.value.difficultyFilter)
            assertEquals(listOf("hard-old"), viewModel.state.value.games.map { it.sessionId })
            source.value = listOf(recentEasy.copy(sessionId = "easy-newer", completedAtEpochMillis = 400_000L), olderHard)
            runCurrent()
            assertEquals(listOf("hard-old"), viewModel.state.value.games.map { it.sessionId })
        } finally {
            store.clear()
        }
    }

    @Test
    fun historyFailureIsVisibleAndRetryResubscribes() = runTest(mainDispatcherRule.dispatcher) {
        var shouldFail = true
        val repository = object : GameRepository by NoOpGameRepository {
            override fun observeHistory(): Flow<List<CompletedGame>> = if (shouldFail) {
                flow { error("database unavailable") }
            } else flowOf(listOf(game("recovered", "EASY", 1L)))
        }
        val viewModel = HistoryViewModel(repository)
        val store = ViewModelStore().also { it.put("history", viewModel) }
        try {
            runCurrent()
            assertEquals("database unavailable", viewModel.state.value.error)
            shouldFail = false
            viewModel.retry()
            runCurrent()
            assertEquals(null, viewModel.state.value.error)
            assertEquals("recovered", viewModel.state.value.games.single().sessionId)
        } finally {
            store.clear()
        }
    }

    @Test
    fun historyFiltersByModeAndCanSortOldestFirst() = runTest(mainDispatcherRule.dispatcher) {
        val daily = game("daily", "EASY", 400L).copy(modeId = "DAILY_CHALLENGE")
        val classic = game("classic", "EASY", 200L).copy(modeId = "CLASSIC")
        val repository = object : GameRepository by NoOpGameRepository {
            override fun observeHistory() = flowOf(listOf(daily, classic))
        }
        val viewModel = HistoryViewModel(repository)
        val store = ViewModelStore().also { it.put("history-mode-sort", viewModel) }
        try {
            runCurrent()
            assertEquals(listOf("daily", "classic"), viewModel.state.value.games.map { it.sessionId })
            viewModel.toggleSort()
            runCurrent()
            assertEquals(listOf("classic", "daily"), viewModel.state.value.games.map { it.sessionId })
            viewModel.setModeFilter("DAILY_CHALLENGE")
            runCurrent()
            assertEquals(listOf("daily"), viewModel.state.value.games.map { it.sessionId })
        } finally {
            store.clear()
        }
    }

    @Test
    fun statisticsViewModelObservesUpdatedAggregates() = runTest(mainDispatcherRule.dispatcher) {
        val values = MutableStateFlow(GameHistoryStatistics(0, null, null, 0, 0, emptyMap()))
        val repository = object : GameRepository by NoOpGameRepository {
            override fun observeStatistics() = values
        }
        val viewModel = StatisticsViewModel(repository)
        val store = ViewModelStore().also { it.put("statistics", viewModel) }
        try {
            runCurrent()
            assertFalse(viewModel.state.value.isLoading)
            assertEquals(0, viewModel.state.value.statistics?.completedGames)
            values.value = GameHistoryStatistics(
                completedGames = 2,
                averageElapsedMillis = 30_000L,
                bestElapsedMillis = 20_000L,
                totalMistakes = 3,
                totalHints = 1,
                gamesByDifficulty = mapOf("EASY" to 2),
                totalActiveMillis = 60_000L,
                averageMistakes = 1.5,
                averageHints = 0.5,
            )
            runCurrent()
            assertEquals(2, viewModel.state.value.statistics?.completedGames)
            assertEquals(60_000L, viewModel.state.value.statistics?.totalActiveMillis)
            assertNotNull(viewModel.state.value.statistics?.bestElapsedMillis)
        } finally {
            store.clear()
        }
    }

    private fun game(id: String, difficulty: String, completedAt: Long) = CompletedGame(
        sessionId = id,
        difficulty = difficulty,
        elapsedMillis = 120_000L,
        mistakes = 1,
        hints = 0,
        completedAtEpochMillis = completedAt,
    )
}
