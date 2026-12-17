package dev.tien.sudoku.engine

import dev.tien.sudoku.engine.generator.GenerationConfiguration
import dev.tien.sudoku.engine.generator.GenerationFailureReason
import dev.tien.sudoku.engine.generator.GenerationResult
import dev.tien.sudoku.engine.generator.GenerationSeedMixer
import dev.tien.sudoku.engine.generator.SudokuGenerator
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.rating.DifficultyAssessmentResult
import dev.tien.sudoku.engine.rating.DifficultyRater
import dev.tien.sudoku.engine.solver.SolutionCountResult
import dev.tien.sudoku.engine.solver.SudokuSolver
import dev.tien.sudoku.engine.validation.BoardValidation
import dev.tien.sudoku.engine.validation.SudokuValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuGeneratorTest {
    private val generator = SudokuGenerator()

    @Test
    fun generatedEasyPuzzleHasMatchingSolutionAndExactlyOneSolution() {
        val result = generator.generate(easyConfiguration(seed = 42L))
        assertTrue("Expected success, got $result", result is GenerationResult.Success)
        val success = result as GenerationResult.Success

        assertEquals(SudokuDifficulty.EASY, success.assessment.difficulty)
        assertEquals(SudokuDifficulty.EASY, success.puzzle.difficulty)
        assertTrue(success.puzzle.givens.emptyCellCount >= 30)
        assertTrue(success.puzzle.givens.emptyCellCount < 81)
        assertEquals(BoardValidation.Complete, SudokuValidator.validate(success.puzzle.solution.board))
        assertGivenCellsMatch(success)
        val independentlyCounted = SudokuSolver().countSolutions(success.puzzle.givens, limit = 2)
        assertTrue(independentlyCounted is SolutionCountResult.Completed)
        assertEquals(1, (independentlyCounted as SolutionCountResult.Completed).solutionCount)
    }

    @Test
    fun generatedDifficultyLevelsMatchTheirDocumentedSearchProfiles() {
        for (difficulty in SudokuDifficulty.entries) {
            val result = generator.generate(
                GenerationConfiguration(difficulty = difficulty, seed = 0L),
            )
            assertTrue("Expected $difficulty generation success, got $result", result is GenerationResult.Success)
            val success = result as GenerationResult.Success
            assertEquals(difficulty, success.assessment.difficulty)
            assertTrue(success.puzzle.givens.emptyCellCount >= 30)
            when (difficulty) {
                SudokuDifficulty.EASY -> {
                    assertTrue(!success.assessment.requiredGuessing)
                    assertEquals(0L, success.assessment.searchNodes)
                }
                SudokuDifficulty.MEDIUM -> {
                    assertTrue(success.assessment.requiredGuessing)
                    assertTrue(success.assessment.searchNodes in 1L..DifficultyRater.MEDIUM_MAX_SEARCH_NODES)
                }
                SudokuDifficulty.HARD -> {
                    assertTrue(success.assessment.requiredGuessing)
                    assertTrue(success.assessment.searchNodes > DifficultyRater.MEDIUM_MAX_SEARCH_NODES)
                }
            }
            val uniqueness = SudokuSolver().countSolutions(success.puzzle.givens, limit = 2)
            assertTrue(uniqueness is SolutionCountResult.Completed)
            assertEquals(1, (uniqueness as SolutionCountResult.Completed).solutionCount)
        }
    }

    @Test
    fun sameSeedAndConfigurationReproducePuzzleAndSolution() {
        val configuration = easyConfiguration(seed = 773L)
        val first = generator.generate(configuration) as GenerationResult.Success
        val second = generator.generate(configuration) as GenerationResult.Success

        assertEquals(first.puzzle.givens, second.puzzle.givens)
        assertEquals(first.puzzle.solution.board, second.puzzle.solution.board)
        assertEquals(first.assessment, second.assessment)
    }

    @Test
    fun differentSeedsProduceDifferentPuzzleBoards() {
        val first = generator.generate(easyConfiguration(seed = 1201L)) as GenerationResult.Success
        val second = generator.generate(easyConfiguration(seed = 1202L)) as GenerationResult.Success
        assertNotEquals(first.puzzle.givens, second.puzzle.givens)
    }

    @Test
    fun rootSeedAndAttemptIndexDoNotCollapseToTheSameSeedStream() {
        val derivedSeeds = (0L until 100L).flatMap { seed ->
            (0L until 6L).map { attempt -> GenerationSeedMixer.derive(seed, attempt) }
        }
        assertEquals(600, derivedSeeds.toSet().size)
    }

    @Test
    fun reportsBoundedDifficultyFailureWithoutReturningAnUnratedPuzzle() {
        val result = generator.generate(
            GenerationConfiguration(
                difficulty = SudokuDifficulty.HARD,
                seed = 19L,
                maxAttempts = 1,
                maxCandidateChecksPerAttempt = 1,
                minimumEmptyCells = 80,
            ),
        )
        assertTrue(result is GenerationResult.Failure)
        result as GenerationResult.Failure
        assertEquals(GenerationFailureReason.DIFFICULTY_NOT_REACHED, result.reason)
        assertEquals(1, result.metrics.attempts)
        assertEquals(1, result.metrics.candidateChecks)
    }

    @Test
    fun ratingLabelsFollowTheDocumentedSolverProfileRules() {
        val result = DifficultyRater().assess(SudokuFixtures.uniquePuzzle)
        assertTrue(result is DifficultyAssessmentResult.Rated)
        val assessment = (result as DifficultyAssessmentResult.Rated).assessment
        assertEquals(SudokuDifficulty.EASY, assessment.difficulty)
        assertTrue(assessment.emptyCells == SudokuFixtures.uniquePuzzle.emptyCellCount)
    }

    private fun easyConfiguration(seed: Long) = GenerationConfiguration(
        difficulty = SudokuDifficulty.EASY,
        seed = seed,
    )

    private fun assertGivenCellsMatch(success: GenerationResult.Success) {
        for (index in 0 until CellIndex.CELL_COUNT) {
            val cell = CellIndex.fromFlatIndex(index)
            val given = success.puzzle.givens[cell]
            if (given != 0) assertEquals(given, success.puzzle.solution.board[cell])
        }
    }
}
