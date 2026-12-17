package dev.tien.sudoku.game

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.gameplay.CompletionResult
import dev.tien.sudoku.engine.gameplay.SudokuGameplay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSessionTest {
    @Test
    fun modeRulesShareSessionAndEnforceTimeAndMistakeLimits() {
        val cell = CellIndex(0, 2)
        val survival = GameSession.create(
            GameFixtures.easyPuzzle, "survival", 0L,
            modeConfig = GameModeConfig.survival(GameFixtures.easyPuzzle.difficulty, mistakes = 1),
        ).select(cell).enterDigit(1, 1_000L)
        assertEquals(GameSessionStatus.FAILED, survival.status)
        assertEquals(GameFailureReason.MISTAKE_LIMIT_REACHED, survival.failureReason)
        assertEquals(1, survival.mistakeCount)
        assertSame(survival, survival.enterDigit(4, 20_000L))

        val zen = GameSession.create(
            GameFixtures.easyPuzzle, "zen", 0L,
            modeConfig = GameModeConfig(GameModeId.ZEN, GameFixtures.easyPuzzle.difficulty),
        ).select(cell).enterDigit(1, 1_000L)
        assertEquals(0, zen.mistakeCount)
        assertEquals(GameSessionStatus.PLAYING, zen.status)

        val timed = GameSession.create(
            GameFixtures.easyPuzzle, "timed", 0L,
            modeConfig = GameModeConfig.timeAttack(GameFixtures.easyPuzzle.difficulty, 5_000L),
        )
        assertEquals(GameFailureReason.TIME_EXPIRED, timed.expireIfTimeLimitReached(5_000L).failureReason)
        assertEquals(GameFailureReason.TIME_EXPIRED, timed.pause(5_000L).failureReason)
        val expired = timed.expireIfTimeLimitReached(5_000L)
        assertEquals(GameSessionStatus.FAILED, expired.status)
        assertSame(expired, expired.erase())
    }

    @Test
    fun dailySeedIsStableByUtcDateAndDifficulty() {
        val date = java.time.LocalDate.parse("2026-12-17")
        assertEquals(dailyChallengeSeed(date, GameFixtures.easyPuzzle.difficulty), dailyChallengeSeed(date, GameFixtures.easyPuzzle.difficulty))
        assertTrue(dailyChallengeSeed(date, GameFixtures.easyPuzzle.difficulty) != dailyChallengeSeed(date.plusDays(1), GameFixtures.easyPuzzle.difficulty))
    }

    @Test
    fun modeScoreIsDeterministicAndTerminalFailureHasNoVictoryPoints() {
        val daily = GameSession.create(
            GameFixtures.oneBlankPuzzle, "daily-score", 0L,
            modeConfig = GameModeConfig.daily(GameFixtures.oneBlankPuzzle.difficulty, java.time.LocalDate.parse("2026-12-17")),
        ).select(CellIndex(0, 2)).enterDigit(4, 2_000L)
        assertEquals(GameSessionStatus.COMPLETED, daily.status)
        assertEquals(1_250, GameModeScoring.score(daily))

        val failed = GameSession.create(
            GameFixtures.easyPuzzle, "survival-score", 0L,
            modeConfig = GameModeConfig.survival(GameFixtures.easyPuzzle.difficulty, 1),
        ).select(CellIndex(0, 2)).enterDigit(1, 1_000L)
        assertEquals(0, GameModeScoring.score(failed))
    }

    @Test
    fun modeConfigurationSurvivesSessionSnapshotRestore() {
        val config = GameModeConfig.daily(GameFixtures.easyPuzzle.difficulty, java.time.LocalDate.parse("2026-12-17"))
        val original = GameSession.create(GameFixtures.easyPuzzle, "daily", 100L, modeConfig = config)
        val restored = GameSession.restore(original.snapshotForPersistence(900L))
        assertEquals(config, restored.modeConfig)
        assertEquals(GameSessionStatus.PAUSED, restored.status)
    }

    @Test
    fun trainingGuidanceChangesWithSelectedCellNotesAndEnteredValue() {
        val training = GameSession.create(
            GameFixtures.easyPuzzle,
            "training-guidance",
            0L,
            modeConfig = GameModeConfig(GameModeId.TRAINING, GameFixtures.easyPuzzle.difficulty),
        )
        assertTrue(training.trainingGuidance.contains("choose an empty square"))

        val clue = training.select(CellIndex(0, 0))
        assertTrue(clue.trainingGuidance.contains("fixed clue"))

        val empty = clue.select(CellIndex(0, 2))
        assertTrue(empty.trainingGuidance.contains("Legal candidates"))
        val notes = empty.toggleInputMode()
        assertTrue(notes.trainingGuidance.contains("Practice notes"))

        val withNote = notes.enterDigit(4, 1_000L)
        val valueMode = withNote.toggleInputMode()
        val entered = valueMode.enterDigit(4, 2_000L)
        assertTrue(entered.trainingGuidance.contains("Review your entry"))
        assertEquals(0, entered.mistakeCount)
    }

    @Test
    fun givenCellsCannotBeEditedAndSelectionIsOnlyInspection() {
        val initial = session()
        val given = CellIndex(0, 0)
        val selected = initial.select(given)

        assertEquals(given, selected.selectedCell)
        assertSame(selected, selected.enterDigit(9, 1_000))
        assertSame(selected, selected.erase())
        assertEquals(5, selected.currentBoard[given])
        assertEquals(0, selected.mistakeCount)
    }

    @Test
    fun wrongSolutionValueCanRemainRuleLegalAndMistakeCountOnlyTracksChangedEntries() {
        val cell = CellIndex(0, 2)
        val initial = session().select(cell)
        val wrong = initial.enterDigit(1, 1_500)

        assertEquals(1, wrong.currentBoard[cell])
        assertEquals(1, wrong.mistakeCount)
        assertTrue(SudokuGameplay.conflicts(wrong.currentBoard).isEmpty())
        assertSame(wrong, wrong.enterDigit(1, 1_700))
        assertEquals(1, wrong.select(cell).mistakeCount)
        val corrected = wrong.enterDigit(4, 2_000)
        assertEquals(1, corrected.mistakeCount)
        assertEquals(4, corrected.currentBoard[cell])
    }

    @Test
    fun ruleConflictAndSolutionMismatchAreSeparateAndSelectionDoesNotCountAgain() {
        val cell = CellIndex(0, 2)
        val conflicting = session().select(cell).enterDigit(5, 1_000)

        assertFalse(SudokuGameplay.conflicts(conflicting.currentBoard).isEmpty())
        assertEquals(1, conflicting.mistakeCount)
        assertEquals(1, conflicting.select(cell).mistakeCount)
        assertEquals(5, conflicting.currentBoard[cell])
    }

    @Test
    fun notesToggleInEmptyCellAndValueEntryClearsOnlyThatCellsNotes() {
        val first = CellIndex(0, 2)
        val peer = CellIndex(1, 2)
        val notesMode = session().select(first).toggleInputMode()
        val withFirstNote = notesMode.enterDigit(4, 1_000)
        val withPeerNote = withFirstNote.select(peer).enterDigit(7, 1_100)
            .select(first).enterDigit(2, 1_200)

        assertEquals(setOf(2, 4), withPeerNote.noteDigitsAt(first))
        assertEquals(setOf(7), withPeerNote.noteDigitsAt(peer))

        val valueMode = withPeerNote.toggleInputMode().enterDigit(4, 1_300)
        assertEquals(4, valueMode.currentBoard[first])
        assertTrue(valueMode.noteDigitsAt(first).isEmpty())
        assertEquals(setOf(7), valueMode.noteDigitsAt(peer))
    }

    @Test
    fun eraseAndUndoRestoreBoardAndNotesButNotHistoricalCountersOrTime() {
        val cell = CellIndex(0, 2)
        val initial = session().select(cell).enterDigit(1, 1_000)
        val afterWrongMove = initial
        val erased = afterWrongMove.erase()
        assertEquals(0, erased.currentBoard[cell])
        assertEquals(1, erased.mistakeCount)

        val undone = erased.undo()
        assertEquals(1, undone.currentBoard[cell])
        assertEquals(1, undone.mistakeCount)
        assertEquals(1_000L, undone.elapsedActiveTimeAt(1_000))
    }

    @Test
    fun undoRestoresNotesAndNoOpEraseDoesNotAddHistory() {
        val cell = CellIndex(0, 2)
        val empty = session().select(cell)
        assertSame(empty, empty.erase())

        val notes = session().select(cell).toggleInputMode().enterDigit(6, 1_000)
        val withNotes = notes.noteDigitsAt(cell)
        val cleared = notes.toggleInputMode().enterDigit(2, 1_100)
        assertTrue(cleared.noteDigitsAt(cell).isEmpty())
        val restored = cleared.undo()
        assertEquals(withNotes, restored.noteDigitsAt(cell))
        assertEquals(SudokuInputMode.VALUE, restored.inputMode)
    }

    @Test
    fun redoRestoresBoardAndNotesAndNewMutationBranchesHistory() {
        val cell = CellIndex(0, 2)
        val entered = session().select(cell).enterDigit(1, 1_000L)
        val undone = entered.undo()
        assertTrue(undone.canRedo)
        assertEquals(0, undone.currentBoard[cell])
        val redone = undone.redo()
        assertEquals(1, redone.currentBoard[cell])
        assertEquals(1, redone.mistakeCount)
        assertFalse(redone.canRedo)
        assertEquals(1, redone.undoDepth)

        val branch = undone.enterDigit(2, 2_000L)
        assertFalse(branch.canRedo)
        assertEquals(2, branch.currentBoard[cell])
        assertEquals(2, branch.mistakeCount)
    }

    @Test
    fun redoHistoryAndNotesSurviveSnapshotRestore() {
        val cell = CellIndex(0, 2)
        val withNotes = session().select(cell).toggleInputMode().enterDigit(4, 1_000L)
        val afterValue = withNotes.toggleInputMode().enterDigit(1, 2_000L)
        val undone = afterValue.undo()
        assertTrue(undone.canRedo)
        val restored = GameSession.restore(undone.snapshotForPersistence(3_000L))
        assertFalse(restored.canRedo) // Restored sessions are paused; resume enables gameplay actions.
        val resumed = restored.resume(4_000L)
        assertTrue(resumed.canRedo)
        val redone = resumed.redo()
        assertEquals(1, redone.currentBoard[cell])
        assertTrue(redone.noteDigitsAt(cell).isEmpty())
        assertEquals(withNotes.noteDigitsAt(cell), redone.undo().noteDigitsAt(cell))
        assertEquals(1, redone.mistakeCount)
        assertEquals(0, redone.hintCount)
    }

    @Test
    fun automaticCandidatesAndConfigurableCleanupTrackBoardMutations() {
        val notedCell = CellIndex(0, 2)
        val moveCell = CellIndex(0, 5)
        val empty = session()
        assertEquals(empty.candidatesAt(notedCell), empty.noteDigitsAt(notedCell, showAutomaticCandidates = true))
        val game = session().select(notedCell).toggleInputMode().enterDigit(1, 100L)
        val withManualNote = game.enterDigit(4, 200L).toggleInputMode().select(moveCell).enterDigit(1, 300L)
        assertEquals(setOf(4), withManualNote.noteDigitsAt(notedCell))
        assertEquals(setOf(1, 4), withManualNote.undo().noteDigitsAt(notedCell))

        val noCleanup = game.enterDigit(4, 200L).toggleInputMode().select(moveCell)
            .enterDigit(1, 300L, cleanupInvalidNotes = false)
        assertEquals(setOf(1, 4), noCleanup.noteDigitsAt(notedCell))
        assertEquals(setOf(1, 4), noCleanup.undo().noteDigitsAt(notedCell))
    }

    @Test
    fun logicalHintExplainsDeductionAndNeverRewindsHistoricalCounters() {
        val session = GameSession.create(GameFixtures.easyPuzzle, "logical", 0L)
            .select(CellIndex(0, 2))
        val result = session.requestHint(100L) as HintActionResult.Applied
        assertEquals(GameFixtures.easyPuzzle.solution.board[result.cell], result.value)
        assertTrue(result.logicalHint?.explanation?.isNotBlank() == true)
        assertEquals(1, result.session.hintCount)
        assertEquals(0, result.session.undo().currentBoard[result.cell])
        assertEquals(1, result.session.undo().hintCount)
    }

    @Test
    fun hintFillsSelectedOrNextEligibleCellAndHintCounterDoesNotRewind() {
        val session = session().select(CellIndex(0, 2)).enterDigit(1, 500L) // A wrong entry triggers an explicit solution-based hint.
        val result = session.requestHint(1_000) as HintActionResult.Applied

        assertEquals(CellIndex(0, 2), result.cell)
        assertEquals(4, result.value)
        assertEquals(null, result.logicalHint)
        assertEquals(1, result.session.hintCount)
        assertEquals(4, result.session.currentBoard[result.cell])

        val undone = result.session.undo()
        assertEquals(1, undone.currentBoard[result.cell])
        assertEquals(1, undone.mistakeCount)
        assertEquals(1, undone.hintCount)
    }

    @Test
    fun completionStopsTimerAndLocksFurtherChanges() {
        val cell = CellIndex(0, 2)
        val initial = GameSession.create(GameFixtures.oneBlankPuzzle, "last-cell", 10_000L)
            .select(cell)
        val complete = initial.enterDigit(4, 12_500L)

        assertEquals(GameSessionStatus.COMPLETED, complete.status)
        assertTrue(SudokuGameplay.checkCompletion(complete.puzzle, complete.currentBoard) is CompletionResult.Complete)
        assertEquals(2_500L, complete.elapsedActiveTimeAt(80_000L))
        assertSame(complete, complete.enterDigit(3, 90_000L))
        assertSame(complete, complete.erase())
        assertFalse(complete.canUndo)
    }

    @Test
    fun pauseResumeUsesMonotonicElapsedTimeAndRestartCreatesCleanSession() {
        val initial = session()
        val paused = initial.pause(5_000L)
        assertEquals(GameSessionStatus.PAUSED, paused.status)
        assertEquals(5_000L, paused.elapsedActiveTimeAt(100_000L))
        val resumed = paused.resume(20_000L)
        assertEquals(7_000L, resumed.elapsedActiveTimeAt(22_000L))

        val restarted = resumed.select(CellIndex(0, 2)).enterDigit(1, 23_000L)
            .restart("restart", 30_000L)
        assertEquals("restart", restarted.id)
        assertEquals(GameFixtures.givens, restarted.currentBoard)
        assertEquals(0, restarted.mistakeCount)
        assertEquals(0, restarted.hintCount)
        assertEquals(0, restarted.undoDepth)
    }

    @Test
    fun undoHistoryIsBounded() {
        var game = session().select(CellIndex(0, 2)).toggleInputMode()
        repeat(GameSession.MAX_UNDO_DEPTH + 12) { index -> game = game.enterDigit(1 + index % 9, index.toLong()) }

        assertEquals(GameSession.MAX_UNDO_DEPTH, game.undoDepth)
    }

    @Test
    fun persistedSessionSnapshotRestoresPausedWithElapsedTimeNotesAndUndo() {
        val cell = CellIndex(0, 2)
        val active = session().select(cell).toggleInputMode().enterDigit(4, 5_000L)
        val stored = active.snapshotForPersistence(7_250L)

        val restored = GameSession.restore(stored)

        assertEquals(GameSessionStatus.PAUSED, restored.status)
        assertEquals(active.currentBoard, restored.currentBoard)
        assertEquals(setOf(4), restored.noteDigitsAt(cell))
        assertEquals(7_250L, restored.elapsedActiveTimeAt(900_000L))
        assertEquals(active.mistakeCount, restored.mistakeCount)
        assertEquals(active.hintCount, restored.hintCount)
        assertEquals(active.undoDepth, restored.undoDepth)
        val undone = restored.resume(10_000L).undo()
        assertTrue(undone.noteDigitsAt(cell).isEmpty())
        assertEquals(GameSessionStatus.PLAYING, undone.status)
    }

    private fun session() = GameSession.create(GameFixtures.easyPuzzle, "game-1", 0L)
}
