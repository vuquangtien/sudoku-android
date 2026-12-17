package dev.tien.sudoku.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.tien.sudoku.data.CompletedGame
import dev.tien.sudoku.data.GameHistoryStatistics
import dev.tien.sudoku.data.GameRepository
import dev.tien.sudoku.data.progression.ProgressionData
import dev.tien.sudoku.data.progression.ProgressionRepository
import dev.tien.sudoku.data.progression.TutorialWriteResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryUiState(
    val isLoading: Boolean = true,
    val games: List<CompletedGame> = emptyList(),
    val difficultyFilter: String? = null,
    val error: String? = null,
    val modeFilter: String? = null,
    val newestFirst: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(private val repository: GameRepository) : ViewModel() {
    private val filter = MutableStateFlow<String?>(null)
    private val modeFilter = MutableStateFlow<String?>(null)
    private val newestFirst = MutableStateFlow(true)
    private val refresh = MutableStateFlow(0)
    private val mutableState = MutableStateFlow(HistoryUiState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(filter, modeFilter, newestFirst, refresh) { difficulty, mode, descending, _ -> Triple(difficulty, mode, descending) }
                .flatMapLatest { (difficulty, mode, descending) ->
                    repository.observeHistory()
                        .map { games ->
                            val selected = games.filter { (difficulty == null || it.difficulty == difficulty) && (mode == null || it.modeId == mode) }
                                .sortedWith(if (descending) compareByDescending<CompletedGame> { it.completedAtEpochMillis } else compareBy { it.completedAtEpochMillis })
                            HistoryUiState(isLoading = false, games = selected, difficultyFilter = difficulty, modeFilter = mode, newestFirst = descending)
                        }
                        .catch { failure ->
                            if (failure is CancellationException) throw failure
                            mutableState.update { it.copy(isLoading = false, error = failure.message ?: "Couldn't load game history") }
                        }
                }
                .collect { mutableState.value = it }
        }
    }

    fun setDifficultyFilter(value: String?) {
        mutableState.update { it.copy(isLoading = true, error = null, difficultyFilter = value) }
        filter.value = value
    }

    fun setModeFilter(value: String?) {
        mutableState.update { it.copy(isLoading = true, error = null, modeFilter = value) }
        modeFilter.value = value
    }

    fun toggleSort() {
        newestFirst.value = !newestFirst.value
        mutableState.update { it.copy(newestFirst = newestFirst.value) }
    }

    fun retry() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        refresh.value += 1
    }
}

data class StatisticsUiState(
    val isLoading: Boolean = true,
    val statistics: GameHistoryStatistics? = null,
    val error: String? = null,
)

class StatisticsViewModel(private val repository: GameRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(StatisticsUiState())
    val state = mutableState.asStateFlow()
    private var observationJob: Job? = null

    init {
        observe()
    }

    private fun observe() {
        observationJob?.cancel()
        observationJob = viewModelScope.launch {
            mutableState.update { it.copy(isLoading = true, error = null) }
            repository.observeStatistics()
                .catch { failure ->
                    if (failure is CancellationException) throw failure
                    mutableState.update { it.copy(isLoading = false, error = failure.message ?: "Couldn't load statistics") }
                }
                .collect { mutableState.value = StatisticsUiState(isLoading = false, statistics = it) }
        }
    }

    fun retry() = observe()
}

data class ProgressionUiState(
    val isLoading: Boolean = true,
    val data: ProgressionData? = null,
    val error: String? = null,
)

class ProgressionViewModel(private val repository: ProgressionRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(ProgressionUiState())
    val state = mutableState.asStateFlow()
    private val noticeChannel = Channel<String>(Channel.BUFFERED)
    val notices = noticeChannel.receiveAsFlow()
    private var previousLevel: Int? = null
    private val seenUnlocked = mutableSetOf<String>()
    private var initialized = false
    private var observationJob: Job? = null

    init {
        observe()
    }

    private fun observe() {
        observationJob?.cancel()
        observationJob = viewModelScope.launch {
            repository.observeProgression()
                .catch { failure ->
                    if (failure is CancellationException) throw failure
                    mutableState.update { it.copy(isLoading = false, error = failure.message ?: "Couldn't load player progress") }
                }
                .collect { data ->
                    val unlocked = data.achievements.filter { it.unlocked }.map { it.definition.id }.toSet()
                    if (initialized) (unlocked - seenUnlocked).forEach { id ->
                        data.achievements.firstOrNull { it.definition.id == id }?.let { noticeChannel.send("Achievement unlocked: ${it.definition.title}") }
                    }
                    seenUnlocked += unlocked
                    initialized = true
                    val level = data.level.level
                    previousLevel?.takeIf { level > it }?.let { noticeChannel.send("Level up! You reached level $level.") }
                    previousLevel = level
                    mutableState.value = ProgressionUiState(isLoading = false, data = data)
                }
        }
    }

    suspend fun saveTutorialCheckpoint(checkpoints: Int, completed: Boolean, nowEpochMillis: Long): TutorialWriteResult =
        repository.saveTutorialProgress("guided-basics-v1", checkpoints, completed, nowEpochMillis)

    fun retry() {
        mutableState.update { it.copy(isLoading = true, error = null) }
        observe()
    }
}
