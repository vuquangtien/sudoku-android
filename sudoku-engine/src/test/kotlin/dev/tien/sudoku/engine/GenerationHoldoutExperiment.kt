package dev.tien.sudoku.engine

import dev.tien.sudoku.engine.generator.GenerationConfiguration
import dev.tien.sudoku.engine.generator.GenerationResult
import dev.tien.sudoku.engine.generator.SudokuGenerator
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.rating.DifficultyAssessmentResult
import dev.tien.sudoku.engine.rating.DifficultyRater
import dev.tien.sudoku.engine.solver.SolutionCountResult
import dev.tien.sudoku.engine.solver.SudokuSolver
import dev.tien.sudoku.engine.validation.BoardValidation
import dev.tien.sudoku.engine.validation.SudokuValidator
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.Locale

/** One-pass M03 regression check. Its seeds are outside the canonical M02 seed range. */
object GenerationHoldoutExperiment {
    private const val FIRST_SEED = 1_000L
    private const val SEED_COUNT = 10
    private const val NODE_BUDGET = 100_000L

    @JvmStatic
    fun main(args: Array<String>) {
        val output = Path.of(args.firstOrNull() ?: "reports/m03/engine-holdout.csv")
        val solver = SudokuSolver()
        val generator = SudokuGenerator(solver)
        val rater = DifficultyRater(solver)
        val fingerprints = mutableSetOf<String>()
        val rows = mutableListOf<String>()
        val header = "requested_difficulty,seed,success,actual_difficulty,given_cells,solution_count," +
            "generation_ms,search_nodes,attempts,uniqueness_checks,duplicate,integrity,failure_reason"

        for (difficulty in SudokuDifficulty.entries) {
            for (seed in FIRST_SEED until FIRST_SEED + SEED_COUNT) {
                val configuration = GenerationConfiguration(
                    difficulty = difficulty,
                    seed = seed,
                    maxAttempts = 32,
                    maxCandidateChecksPerAttempt = CellIndex.CELL_COUNT,
                    minimumEmptyCells = 30,
                    maxNodesPerUniquenessCheck = NODE_BUDGET,
                    maxNodesForDifficultyRating = NODE_BUDGET,
                    maxNodesToGenerateSolution = NODE_BUDGET,
                )
                val start = System.nanoTime()
                val result = generator.generate(configuration)
                val elapsedMillis = (System.nanoTime() - start) / 1_000_000.0

                when (result) {
                    is GenerationResult.Success -> {
                        val puzzle = result.puzzle
                        val solutionCount = when (
                            val count = solver.countSolutions(puzzle.givens, limit = 2, maxSearchNodes = 2_000_000)
                        ) {
                            is SolutionCountResult.Completed -> count.solutionCount
                            is SolutionCountResult.LimitReached -> count.limit
                            is SolutionCountResult.InvalidBoard,
                            is SolutionCountResult.Cancelled,
                            is SolutionCountResult.SearchBudgetExceeded,
                            -> -1
                        }
                        val rating = rater.assess(puzzle.givens)
                        val actualDifficulty = (rating as? DifficultyAssessmentResult.Rated)?.assessment?.difficulty
                        val clueMatch = (0 until CellIndex.CELL_COUNT).all { flatIndex ->
                            val cell = CellIndex.fromFlatIndex(flatIndex)
                            puzzle.givens[cell] == SudokuBoard.EMPTY_VALUE ||
                                puzzle.givens[cell] == puzzle.solution.board[cell]
                        }
                        val integrity = when {
                            SudokuValidator.validate(puzzle.solution.board) !is BoardValidation.Complete -> "INVALID"
                            SudokuValidator.validate(puzzle.givens) is BoardValidation.Invalid -> "INVALID"
                            !clueMatch -> "INVALID"
                            solutionCount == 0 -> "INVALID"
                            solutionCount > 1 -> "NON_UNIQUE"
                            solutionCount != 1 -> "UNVERIFIED"
                            actualDifficulty != difficulty -> "DIFFICULTY_MISMATCH"
                            else -> "VALID"
                        }
                        val fingerprint = sha256(puzzle.givens.toCompactString())
                        val duplicate = !fingerprints.add(fingerprint)
                        rows += listOf(
                            difficulty.name,
                            seed.toString(),
                            "true",
                            actualDifficulty?.name.orEmpty(),
                            (CellIndex.CELL_COUNT - puzzle.givens.emptyCellCount).toString(),
                            solutionCount.toString(),
                            String.format(Locale.ROOT, "%.3f", elapsedMillis),
                            result.metrics.searchNodes.toString(),
                            result.metrics.attempts.toString(),
                            result.metrics.uniquenessChecks.toString(),
                            duplicate.toString(),
                            integrity,
                            "",
                        ).joinToString(",")
                    }
                    is GenerationResult.Failure -> rows += listOf(
                        difficulty.name,
                        seed.toString(),
                        "false",
                        result.metrics.lastAssessment?.difficulty?.name.orEmpty(),
                        result.metrics.lastAttemptGivenCells?.toString().orEmpty(),
                        result.metrics.lastAttemptSolutionCount?.toString().orEmpty(),
                        String.format(Locale.ROOT, "%.3f", elapsedMillis),
                        result.metrics.searchNodes.toString(),
                        result.metrics.attempts.toString(),
                        result.metrics.uniquenessChecks.toString(),
                        "false",
                        "NOT_RETURNED",
                        result.reason.name,
                    ).joinToString(",")
                }
            }
        }

        output.parent?.let(Files::createDirectories)
        Files.newBufferedWriter(output).use { writer ->
            writer.appendLine(header)
            rows.forEach(writer::appendLine)
        }
        println("rows=${rows.size}; output=${output.toAbsolutePath()}")
        rows.groupBy { it.substringBefore(',') }.forEach { (difficulty, difficultyRows) ->
            val successful = difficultyRows.count { it.split(',')[2] == "true" }
            val invalid = difficultyRows.count { it.split(',')[11] in setOf("INVALID", "NON_UNIQUE", "UNVERIFIED", "DIFFICULTY_MISMATCH") }
            println("$difficulty attempted=${difficultyRows.size} successful=$successful invalid_or_mismatch=$invalid")
        }
        val returnedDefects = rows.count { row ->
            val values = row.split(',')
            values[2] == "true" && values[11] != "VALID"
        }
        check(returnedDefects == 0) { "Holdout returned $returnedDefects invalid or mismatched puzzles" }
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte) }
}
