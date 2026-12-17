package dev.tien.sudoku.data.room

import androidx.room.withTransaction
import dev.tien.sudoku.data.CompletedGame
import dev.tien.sudoku.data.CompletionWriteResult
import dev.tien.sudoku.data.CurrentGameLoad
import dev.tien.sudoku.data.GameHistoryStatistics
import dev.tien.sudoku.data.DifficultyStatistics
import dev.tien.sudoku.data.ModeStatistics
import dev.tien.sudoku.data.GameRepository
import dev.tien.sudoku.data.PersistenceWriteResult
import dev.tien.sudoku.data.progression.AchievementCatalog
import dev.tien.sudoku.data.progression.ProgressionData
import dev.tien.sudoku.data.progression.ProgressionFacts
import dev.tien.sudoku.data.progression.ProgressionRepository
import dev.tien.sudoku.data.progression.ProgressionRules
import dev.tien.sudoku.data.progression.TutorialWriteResult
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.game.GameModeId
import dev.tien.sudoku.game.GameSession
import dev.tien.sudoku.game.GameSessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneOffset

private data class ProgressionRows(
    val profile: PlayerProfileEntity?,
    val attempts: List<GameAttemptEntity>,
    val daily: List<DailyCompletionEntity>,
    val achievementRows: List<AchievementProgressEntity>,
    val tutorials: List<TutorialProgressEntity>,
)

class RoomGameRepository(
    private val database: SudokuDatabase,
    private val epochTimeMillis: () -> Long = System::currentTimeMillis,
    private val ioDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.IO,
    private val validationDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Default,
) : GameRepository, ProgressionRepository {
    private val activeDao = database.activeGameDao()
    private val undoDao = database.activeGameUndoDao()
    private val historyDao = database.gameHistoryDao()
    private val attemptDao = database.gameAttemptDao()
    private val profileDao = database.playerProfileDao()
    private val achievementDao = database.achievementProgressDao()
    private val dailyDao = database.dailyCompletionDao()
    private val tutorialDao = database.tutorialProgressDao()

    override suspend fun loadCurrentGame(): CurrentGameLoad {
        val stored = try {
            withContext(ioDispatcher) {
                database.withTransaction {
                    activeDao.getCurrent()?.let { active ->
                        active to undoDao.getForSession(active.sessionId)
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            return CurrentGameLoad.Failed(failure.message ?: "Couldn't read the saved game")
        } ?: return CurrentGameLoad.None
        val (entity, undo) = stored

        return try {
            val restored = withContext(validationDispatcher) {
                GameEntityMapper.restoreSession(entity, undo)
            }
            CurrentGameLoad.Restored(restored)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            CurrentGameLoad.InvalidSnapshot(
                sessionId = entity.sessionId,
                reason = failure.message ?: "The saved game failed validation",
            )
        }
    }

    override suspend fun installNewGame(
        session: GameSession,
        nowMonotonicMillis: Long,
    ): PersistenceWriteResult = try {
        withContext(ioDispatcher) {
            val nowEpoch = epochTimeMillis().coerceAtLeast(0L)
            val (active, undo) = GameEntityMapper.toActiveEntities(
                snapshot = session.snapshotForPersistence(nowMonotonicMillis),
                createdAtEpochMillis = nowEpoch,
                updatedAtEpochMillis = nowEpoch,
                revision = 0L,
            )
            database.withTransaction {
                val previous = activeDao.getCurrent()
                if (previous != null && previous.sessionId != session.id) {
                    attemptDao.abandon(
                        previous.sessionId,
                        nowEpoch,
                        previous.elapsedActiveMillis,
                        previous.mistakeCount,
                        previous.hintCount,
                    )
                }
                activeDao.deleteAll()
                activeDao.insert(active)
                if (undo.isNotEmpty()) undoDao.insertAll(undo)
                attemptDao.insertIfAbsent(
                    GameAttemptEntity(
                        sessionId = session.id,
                        modeId = session.modeConfig.mode.name,
                        difficulty = session.requestedDifficulty.name,
                        status = "IN_PROGRESS",
                        startedAtEpochMillis = nowEpoch,
                        endedAtEpochMillis = null,
                        elapsedActiveMillis = session.elapsedActiveTimeAt(nowMonotonicMillis),
                        mistakeCount = session.mistakeCount,
                        hintCount = session.hintCount,
                        dailyUtcDate = session.modeConfig.dailyUtcDate,
                    ),
                )
            }
            PersistenceWriteResult.Saved
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        PersistenceWriteResult.Failed(failure.message ?: "Couldn't save the new game")
    }

    override suspend fun saveCurrentGame(
        session: GameSession,
        nowMonotonicMillis: Long,
    ): PersistenceWriteResult = try {
        withContext(ioDispatcher) {
            val snapshot = session.snapshotForPersistence(nowMonotonicMillis)
            database.withTransaction {
                val current = activeDao.getCurrent()
                if (current == null || current.sessionId != session.id) {
                    return@withTransaction PersistenceWriteResult.StaleSession
                }
                val (replacement, undo) = GameEntityMapper.toActiveEntities(
                    snapshot = snapshot,
                    createdAtEpochMillis = current.createdAtEpochMillis,
                    updatedAtEpochMillis = maxOf(epochTimeMillis(), current.updatedAtEpochMillis),
                    revision = current.revision + 1L,
                )
                if (activeDao.update(replacement) != 1) return@withTransaction PersistenceWriteResult.StaleSession
                undoDao.deleteForSession(session.id)
                if (undo.isNotEmpty()) undoDao.insertAll(undo)
                attemptDao.get(session.id)?.takeIf { it.status == "IN_PROGRESS" }?.let { attempt ->
                    attemptDao.update(attempt.copy(
                        elapsedActiveMillis = snapshot.elapsedActiveMillis,
                        mistakeCount = session.mistakeCount,
                        hintCount = session.hintCount,
                    ))
                }
                PersistenceWriteResult.Saved
            }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        PersistenceWriteResult.Failed(failure.message ?: "Couldn't save the game")
    }

    override suspend fun recordCompletion(
        session: GameSession,
        completedAtEpochMillis: Long,
    ): CompletionWriteResult = try {
        withContext(ioDispatcher) {
            val history = GameEntityMapper.toHistoryEntity(session, completedAtEpochMillis)
            database.withTransaction {
                val insertedId = historyDao.insertIfAbsent(history)
                if (insertedId == -1L) {
                    activeDao.deleteBySessionId(session.id)
                    return@withTransaction CompletionWriteResult.AlreadyRecorded
                }
                val attempt = attemptDao.get(session.id)
                var xpAwarded = 0
                var dailyBonusXp = 0
                if (attempt?.status == "IN_PROGRESS") {
                    val completed = session.status == GameSessionStatus.COMPLETED
                    attemptDao.update(attempt.copy(
                        status = if (completed) "COMPLETED" else "FAILED_${session.failureReason?.name ?: "UNKNOWN"}",
                        endedAtEpochMillis = completedAtEpochMillis,
                        elapsedActiveMillis = session.elapsedBeforeCurrentRunMillis,
                        mistakeCount = session.mistakeCount,
                        hintCount = session.hintCount,
                    ))
                    if (completed) {
                        val firstDaily = if (session.modeConfig.mode == GameModeId.DAILY_CHALLENGE) {
                            val date = requireNotNull(session.modeConfig.dailyUtcDate)
                            val bonus = 25
                            val inserted = dailyDao.insertIfAbsent(
                                DailyCompletionEntity(
                                    utcDate = date,
                                    difficulty = session.requestedDifficulty.name,
                                    sessionId = session.id,
                                    elapsedActiveMillis = session.elapsedBeforeCurrentRunMillis,
                                    mistakeCount = session.mistakeCount,
                                    hintCount = session.hintCount,
                                    completedAtEpochMillis = completedAtEpochMillis,
                                    dailyBonusXp = bonus,
                                ),
                            )
                            if (inserted != -1L) dailyBonusXp = bonus
                            inserted != -1L
                        } else false
                        xpAwarded = ProgressionRules.rewardXp(session.requestedDifficulty, session.modeConfig.mode, firstDaily)
                        val profile = profileDao.get() ?: PlayerProfileEntity()
                        profileDao.save(profile.copy(
                            totalXp = if (profile.totalXp > Long.MAX_VALUE - xpAwarded) Long.MAX_VALUE else profile.totalXp + xpAwarded,
                            updatedAtEpochMillis = completedAtEpochMillis,
                        ))
                    }
                }
                historyDao.setProgressionReward(session.id, xpAwarded, dailyBonusXp)
                activeDao.deleteBySessionId(session.id)
                refreshAchievementProgress(completedAtEpochMillis)
                CompletionWriteResult.Recorded
            }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        CompletionWriteResult.Failed(failure.message ?: "Couldn't record the completed game")
    }

    override suspend fun abandonCurrentGame(sessionId: String): PersistenceWriteResult =
        deleteActiveSession(sessionId)

    override suspend fun discardInvalidGame(sessionId: String): PersistenceWriteResult =
        deleteActiveSession(sessionId)

    private suspend fun deleteActiveSession(sessionId: String): PersistenceWriteResult = try {
        withContext(ioDispatcher) {
            database.withTransaction {
                val current = activeDao.getCurrent() ?: return@withTransaction PersistenceWriteResult.Saved
                if (current.sessionId != sessionId) return@withTransaction PersistenceWriteResult.StaleSession
                attemptDao.abandon(
                    sessionId,
                    epochTimeMillis().coerceAtLeast(0L),
                    current.elapsedActiveMillis,
                    current.mistakeCount,
                    current.hintCount,
                )
                activeDao.deleteBySessionId(sessionId)
                PersistenceWriteResult.Saved
            }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        PersistenceWriteResult.Failed(failure.message ?: "Couldn't remove the saved game")
    }

    override fun observeHistory(): Flow<List<CompletedGame>> = observeHistoryRows(historyDao.observeAll())

    override fun observeHistoryFiltered(difficulty: String?): Flow<List<CompletedGame>> =
        observeHistoryRows(historyDao.observeByDifficulty(difficulty))

    private fun observeHistoryRows(rowsFlow: Flow<List<GameHistoryEntity>>): Flow<List<CompletedGame>> = rowsFlow.map { rows ->
        rows.map { row ->
            CompletedGame(
                sessionId = row.sessionId,
                difficulty = row.difficulty,
                elapsedMillis = row.elapsedActiveMillis,
                mistakes = row.mistakeCount,
                hints = row.hintCount,
                completedAtEpochMillis = row.completedAtEpochMillis,
                status = row.status,
                modeId = row.modeId,
                score = row.score.takeIf { row.scoreCalculated },
                xpAwarded = row.xpAwarded,
                dailyBonusXp = row.dailyBonusXp,
            )
        }
    }

    override fun observeStatistics(): Flow<GameHistoryStatistics> {
        val today = LocalDate.now(ZoneOffset.UTC)
        val from = today.minusDays(34).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val until = today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val history = combine(
        historyDao.observeAggregate(),
        historyDao.observeDifficultyStatistics(),
        historyDao.observeModeStatistics(),
    ) { aggregate, difficultyRows, modeRows -> Triple(aggregate, difficultyRows, modeRows) }
        val attempts = combine(
            attemptDao.observeAggregate(),
            attemptDao.observeModeBreakdown(),
            attemptDao.observeDifficultyBreakdown(),
            attemptDao.observeActivity(from, until),
        ) { aggregate, modes, difficulties, activity -> listOf(aggregate, modes, difficulties, activity) }
        return combine(history, attempts) { old, tracked ->
        val aggregate = old.first
        val difficultyRows = old.second
        val modeRows = old.third
        val attemptAggregate = tracked[0] as AttemptAggregateRow
        @Suppress("UNCHECKED_CAST")
        val attemptModes = tracked[1] as List<AttemptBreakdownRow>
        @Suppress("UNCHECKED_CAST")
        val attemptDifficulties = tracked[2] as List<AttemptBreakdownRow>
        @Suppress("UNCHECKED_CAST")
        val activity = tracked[3] as List<ActivityDayRow>
        val byDifficulty = difficultyRows.associate { row ->
            row.difficulty to DifficultyStatistics(
                gameCount = row.gameCount,
                averageElapsedMillis = row.averageElapsedMillis?.toLong(),
                bestElapsedMillis = row.bestElapsedMillis,
            )
        }
        GameHistoryStatistics(
            completedGames = aggregate.completedGames,
            averageElapsedMillis = aggregate.averageElapsedMillis?.toLong(),
            bestElapsedMillis = aggregate.bestElapsedMillis,
            totalMistakes = aggregate.totalMistakes,
            totalHints = aggregate.totalHints,
            gamesByDifficulty = byDifficulty.mapValues { it.value.gameCount },
            totalActiveMillis = aggregate.totalActiveMillis,
            averageMistakes = aggregate.averageMistakes,
            averageHints = aggregate.averageHints,
            byDifficulty = byDifficulty,
            gamesByMode = modeRows.associate { it.modeId to it.gameCount },
            byMode = modeRows.associate { row ->
                row.modeId to ModeStatistics(
                    completedGames = row.gameCount,
                    averageElapsedMillis = row.averageElapsedMillis?.toLong(),
                    bestElapsedMillis = row.bestElapsedMillis,
                )
            },
            totalAttempts = attemptAggregate.totalAttempts,
            trackedVictories = attemptAggregate.victories,
            winRate = attemptAggregate.totalAttempts.takeIf { it > 0 }?.let { attemptAggregate.victories.toDouble() / it },
            failedAttempts = attemptAggregate.failed,
            abandonedAttempts = attemptAggregate.abandoned,
            attemptsByMode = attemptModes.associate { it.groupKey to it.attempts },
            attemptsByDifficulty = attemptDifficulties.associate { it.groupKey to it.attempts },
            attemptsByUtcDate = activity.associate { it.utcDate to it.attempts },
            trackedTotalMistakes = attemptAggregate.totalMistakes,
            trackedTotalHints = attemptAggregate.totalHints,
            trackedAverageMistakes = attemptAggregate.averageMistakes,
            trackedAverageHints = attemptAggregate.averageHints,
        )
    }
    }

    override fun observeProgression(): Flow<ProgressionData> {
        val progressionRows = combine(
            profileDao.observe(),
            attemptDao.observeAll(),
            dailyDao.observeAll(),
            achievementDao.observeAll(),
            tutorialDao.observeAll(),
        ) { profile, attempts, daily, achievementRows, tutorials ->
            ProgressionRows(profile, attempts, daily, achievementRows, tutorials)
        }
        return combine(progressionRows, historyDao.observeDailyBestTimes()) { rows, dailyBests ->
        val views = AchievementCatalog.evaluate(
            ProgressionFacts(rows.attempts, rows.daily, rows.tutorials),
            rows.achievementRows,
            System.currentTimeMillis(),
        )
        ProgressionData(
            totalXp = rows.profile?.totalXp ?: 0L,
            attempts = rows.attempts,
            dailyCompletions = rows.daily,
            achievements = views,
            tutorials = rows.tutorials,
            dailyPersonalBestByDifficulty = dailyBests.associate { it.difficulty to it.bestElapsedMillis },
        )
        }
    }

    override suspend fun saveTutorialProgress(
        tutorialId: String,
        completedCheckpoints: Int,
        isCompleted: Boolean,
        updatedAtEpochMillis: Long,
    ): TutorialWriteResult = try {
        require(tutorialId == "guided-basics-v1")
        require(completedCheckpoints in 0..dev.tien.sudoku.game.TrainingTutorial.CHECKPOINT_COUNT && updatedAtEpochMillis >= 0L)
        withContext(ioDispatcher) {
            database.withTransaction {
                val old = tutorialDao.getAll().firstOrNull { it.tutorialId == tutorialId }
                val progress = TutorialProgressEntity(
                    tutorialId,
                    maxOf(old?.completedCheckpoints ?: 0, completedCheckpoints),
                    (old?.isCompleted == true) || isCompleted,
                    maxOf(old?.updatedAtEpochMillis ?: 0L, updatedAtEpochMillis),
                )
                tutorialDao.save(progress)
                refreshAchievementProgress(updatedAtEpochMillis)
            }
            TutorialWriteResult.Saved
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        TutorialWriteResult.Failed(failure.message ?: "Couldn't save tutorial progress")
    }

    private suspend fun refreshAchievementProgress(nowEpochMillis: Long) {
        val facts = ProgressionFacts(attemptDao.getAll(), dailyDao.getAll(), tutorialDao.getAll())
        val previous = achievementDao.getAll()
        val newRows = AchievementCatalog.evaluate(facts, previous, nowEpochMillis).map { view ->
            AchievementProgressEntity(
                achievementId = view.definition.id,
                progress = view.progress,
                unlockedAtEpochMillis = view.unlockedAtEpochMillis,
                updatedAtEpochMillis = nowEpochMillis,
            )
        }
        achievementDao.saveAll(newRows)
    }
}
