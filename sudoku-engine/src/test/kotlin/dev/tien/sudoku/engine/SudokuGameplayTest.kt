package dev.tien.sudoku.engine

import dev.tien.sudoku.engine.gameplay.CompletionResult
import dev.tien.sudoku.engine.gameplay.HintResult
import dev.tien.sudoku.engine.gameplay.LogicalHintAdvisor
import dev.tien.sudoku.engine.gameplay.LogicalTechnique
import dev.tien.sudoku.engine.gameplay.MoveEvaluation
import dev.tien.sudoku.engine.gameplay.MoveRejection
import dev.tien.sudoku.engine.gameplay.SolutionCheckingPolicy
import dev.tien.sudoku.engine.gameplay.SolutionMatch
import dev.tien.sudoku.engine.gameplay.SudokuGameplay
import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.SudokuBoard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuGameplayTest {
    private val puzzle = SudokuFixtures.puzzle()

    @Test
    fun refusesToModifyGivenCells() {
        val result = SudokuGameplay.proposeMove(
            puzzle,
            puzzle.givens,
            CellIndex(0, 0),
            9,
        )
        assertEquals(MoveEvaluation.Rejected(MoveRejection.GIVEN_CELL), result)
    }

    @Test
    fun validPlayerMoveReturnsAnImmutableRuleValidProposal() {
        val original = puzzle.givens
        val result = SudokuGameplay.proposeMove(
            puzzle,
            original,
            CellIndex(0, 2),
            4,
            SolutionCheckingPolicy.ALSO_COMPARE_WITH_SOLUTION,
        ) as MoveEvaluation.Proposed

        assertTrue(result.followsSudokuRules)
        assertEquals(SolutionMatch.MATCHES_SOLUTION, result.solutionMatch)
        assertEquals(4, result.board[CellIndex(0, 2)])
        assertEquals(0, original[CellIndex(0, 2)])
    }

    @Test
    fun ruleConflictIsReportedSeparatelyFromSolutionChecking() {
        val result = SudokuGameplay.proposeMove(
            puzzle,
            puzzle.givens,
            CellIndex(0, 2),
            5,
            SolutionCheckingPolicy.RULES_ONLY,
        ) as MoveEvaluation.Proposed

        assertFalse(result.followsSudokuRules)
        assertTrue(result.conflicts.any { it.unit.name == "ROW" })
        assertEquals(SolutionMatch.NOT_CHECKED, result.solutionMatch)
    }

    @Test
    fun locallyLegalButWrongValueIsDistinguishedFromRuleConflict() {
        val result = SudokuGameplay.proposeMove(
            puzzle,
            puzzle.givens,
            CellIndex(0, 2),
            1,
            SolutionCheckingPolicy.ALSO_COMPARE_WITH_SOLUTION,
        ) as MoveEvaluation.Proposed

        assertTrue(result.followsSudokuRules)
        assertTrue(result.conflicts.isEmpty())
        assertEquals(SolutionMatch.DIFFERS_FROM_SOLUTION, result.solutionMatch)
    }

    @Test
    fun rejectsValuesOutsideTheBoardDomain() {
        val result = SudokuGameplay.proposeMove(
            puzzle,
            puzzle.givens,
            CellIndex(0, 2),
            10,
        )
        assertEquals(MoveEvaluation.Rejected(MoveRejection.INVALID_VALUE), result)
    }

    @Test
    fun detectsCurrentBoardThatChangedAnOriginalGiven() {
        val changedGiven = (puzzle.givens.withValue(CellIndex(0, 0), 9) as BoardCreationResult.Created).board
        val moveResult = SudokuGameplay.proposeMove(puzzle, changedGiven, CellIndex(0, 2), 4)
        assertEquals(MoveEvaluation.Rejected(MoveRejection.GIVEN_INVARIANT_BROKEN), moveResult)
        assertTrue(SudokuGameplay.checkCompletion(puzzle, changedGiven) is CompletionResult.GivenInvariantBroken)
    }

    @Test
    fun hintUsesKnownSolutionAndPrefersTheRequestedEligibleCell() {
        val result = SudokuGameplay.hint(puzzle, puzzle.givens, preferredCell = CellIndex(0, 2))
        assertEquals(HintResult.Available(dev.tien.sudoku.engine.gameplay.SudokuHint(CellIndex(0, 2), 4)), result)
    }

    @Test
    fun completedBoardHasNoRemainingHint() {
        assertEquals(HintResult.NoEligibleCell, SudokuGameplay.hint(puzzle, puzzle.solution.board))
    }

    @Test
    fun completionRequiresAllValuesToMatchTheUniqueSolution() {
        assertEquals(CompletionResult.Complete, SudokuGameplay.checkCompletion(puzzle, puzzle.solution.board))
        assertTrue(SudokuGameplay.checkCompletion(puzzle, puzzle.givens) is CompletionResult.Incomplete)

        val incorrectFullBoard = (
            SudokuFixtures.knownSolution.withValue(CellIndex(0, 2), 1) as BoardCreationResult.Created
            ).board
        val result = SudokuGameplay.checkCompletion(puzzle, incorrectFullBoard)
        assertTrue(result is CompletionResult.Incomplete)
        assertEquals(0, (result as CompletionResult.Incomplete).emptyCells)
        assertFalse(result.cellsDifferingFromSolution.isEmpty())
        assertFalse(result.conflicts.isEmpty())
    }

    @Test
    fun logicalAdvisorOnlyReturnsDeductionConsistentWithKnownSolution() {
        val hint = LogicalHintAdvisor.next(puzzle.givens) ?: error("Expected an elementary deduction")
        assertTrue(hint.involvedCells.isNotEmpty())
        when (hint.technique) {
            LogicalTechnique.NAKED_SINGLE, LogicalTechnique.HIDDEN_SINGLE -> {
                assertEquals(puzzle.solution.board[hint.target], hint.digit)
                assertTrue(hint.digit in SudokuGameplay.candidates(puzzle.givens, hint.target))
            }
            LogicalTechnique.NAKED_PAIR -> {
                assertTrue(hint.eliminatedCandidates.isNotEmpty())
                assertFalse(hint.digit in hint.eliminatedCandidates)
            }
        }
        assertTrue(hint.explanation.isNotBlank())
    }

    @Test
    fun logicalAdvisorDoesNotClaimDeductionOnRuleConflictingBoard() {
        val conflicting = (puzzle.givens.withValue(CellIndex(0, 2), 5) as BoardCreationResult.Created).board
        assertEquals(null, LogicalHintAdvisor.next(conflicting))
    }

    @Test
    fun nakedPairEliminatesOnlyThePairDigitsFromAnotherCellInItsUnit() {
        val board = SudokuFixtures.board(
            "001203456",
            "700000000",
            "000000000",
            "000000000",
            "000000000",
            "000000000",
            "000000000",
            "000000000",
            "000000000",
        )
        val pair = LogicalHintAdvisor.findNakedPair(board) ?: error("Expected naked pair")
        assertEquals(LogicalTechnique.NAKED_PAIR, pair.technique)
        assertEquals(listOf(CellIndex(0, 0), CellIndex(0, 1), CellIndex(0, 4)), pair.involvedCells)
        assertEquals(setOf(8, 9), pair.eliminatedCandidates)
        assertEquals(setOf(7, 8, 9), SudokuGameplay.candidates(board, pair.target))
        assertEquals(setOf(7), SudokuGameplay.candidates(board, pair.target) - pair.eliminatedCandidates)
        assertTrue(pair.explanation.contains("r1c1") && pair.explanation.contains("r1c2") && pair.explanation.contains("r1c5"))
        assertTrue(pair.explanation.contains("eliminate 8, 9"))
    }
}
