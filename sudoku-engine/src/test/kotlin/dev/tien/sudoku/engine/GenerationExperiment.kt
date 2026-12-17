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
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

/** Dedicated, deterministic CLI experiment. It is intentionally not part of the quick JUnit suite. */
object GenerationExperiment {
    private const val SEED_COUNT_PER_DIFFICULTY = 100
    private const val ALGORITHM_VERSION = "m02-v5"

    @JvmStatic
    fun main(args: Array<String>) {
        val output = Path.of(args.firstOrNull() ?: "reports/m02/generation-experiment.csv")
        val rows = mutableListOf<ExperimentRow>()
        val seenPuzzles = mutableSetOf<String>()
        val solver = SudokuSolver()
        val generator = SudokuGenerator(solver)
        val rater = DifficultyRater(solver)

        for (difficulty in SudokuDifficulty.entries) {
            for (seed in 0L until SEED_COUNT_PER_DIFFICULTY.toLong()) {
                val configuration = GenerationConfiguration(
                    difficulty = difficulty,
                    seed = seed,
                    maxAttempts = 32,
                    maxCandidateChecksPerAttempt = CellIndex.CELL_COUNT,
                    minimumEmptyCells = 30,
                    maxNodesPerUniquenessCheck = 100_000,
                    maxNodesForDifficultyRating = 100_000,
                    maxNodesToGenerateSolution = 100_000,
                )
                val startNanos = System.nanoTime()
                val result = generator.generate(configuration)
                val durationMillis = (System.nanoTime() - startNanos) / 1_000_000.0

                when (result) {
                    is GenerationResult.Success -> {
                        val puzzle = result.puzzle
                        val countAudit = solver.countSolutions(
                            board = puzzle.givens,
                            limit = 2,
                            maxSearchNodes = 2_000_000,
                        )
                        val solutionCount = when (countAudit) {
                            is SolutionCountResult.Completed -> countAudit.solutionCount
                            is SolutionCountResult.LimitReached -> countAudit.limit
                            is SolutionCountResult.InvalidBoard,
                            is SolutionCountResult.Cancelled,
                            is SolutionCountResult.SearchBudgetExceeded,
                            -> null
                        }
                        val actualDifficulty = when (val rating = rater.assess(puzzle.givens)) {
                            is DifficultyAssessmentResult.Rated -> rating.assessment.difficulty
                            else -> null
                        }
                        val givensValid = SudokuValidator.validate(puzzle.givens) !is BoardValidation.Invalid
                        val solutionValid = SudokuValidator.validate(puzzle.solution.board) is BoardValidation.Complete
                        val givensMatch = (0 until CellIndex.CELL_COUNT).all { index ->
                            val cell = CellIndex.fromFlatIndex(index)
                            puzzle.givens[cell] == SudokuBoard.EMPTY_VALUE ||
                                puzzle.givens[cell] == puzzle.solution.board[cell]
                        }
                        val integrity = when {
                            !givensValid || !solutionValid || !givensMatch -> IntegrityStatus.INVALID
                            solutionCount == 0 -> IntegrityStatus.INVALID
                            solutionCount != null && solutionCount > 1 -> IntegrityStatus.NON_UNIQUE
                            solutionCount != 1 -> IntegrityStatus.UNVERIFIED
                            else -> IntegrityStatus.VALID
                        }
                        val duplicate = !seenPuzzles.add(puzzle.givens.toCompactString())
                        val puzzleFingerprint = sha256(puzzle.givens.toCompactString())
                        rows += ExperimentRow(
                            requestedDifficulty = difficulty,
                            seed = seed,
                            success = true,
                            actualDifficulty = actualDifficulty,
                            givenCells = CellIndex.CELL_COUNT - puzzle.givens.emptyCellCount,
                            solutionCount = solutionCount,
                            durationMillis = durationMillis,
                            solverNodes = result.metrics.searchNodes,
                            ratingSearchNodes = result.assessment.searchNodes,
                            generationAttempts = result.metrics.attempts,
                            uniquenessChecks = result.metrics.uniquenessChecks,
                            duplicatePuzzle = duplicate,
                            puzzleFingerprint = puzzleFingerprint,
                            puzzleCompact = puzzle.givens.toCompactString(),
                            integrity = integrity,
                            failureReason = "",
                            maxAttempts = configuration.maxAttempts,
                            maxCandidateChecks = configuration.maxCandidateChecksPerAttempt,
                            minimumEmptyCells = configuration.minimumEmptyCells,
                            uniquenessNodeBudget = configuration.maxNodesPerUniquenessCheck,
                        )
                    }
                    is GenerationResult.Failure -> rows += ExperimentRow(
                        requestedDifficulty = difficulty,
                        seed = seed,
                        success = false,
                        actualDifficulty = result.metrics.lastAssessment?.difficulty,
                        givenCells = result.metrics.lastAttemptGivenCells,
                        solutionCount = result.metrics.lastAttemptSolutionCount,
                        durationMillis = durationMillis,
                        solverNodes = result.metrics.searchNodes,
                        ratingSearchNodes = result.metrics.lastAssessment?.searchNodes,
                        generationAttempts = result.metrics.attempts,
                        uniquenessChecks = result.metrics.uniquenessChecks,
                        duplicatePuzzle = false,
                        puzzleFingerprint = "",
                        puzzleCompact = "",
                        integrity = IntegrityStatus.NOT_RETURNED,
                        failureReason = result.reason.name,
                        maxAttempts = configuration.maxAttempts,
                        maxCandidateChecks = configuration.maxCandidateChecksPerAttempt,
                        minimumEmptyCells = configuration.minimumEmptyCells,
                        uniquenessNodeBudget = configuration.maxNodesPerUniquenessCheck,
                    )
                }
            }
        }

        writeCsv(output, rows)
        printSummary(rows)
        println("CSV: ${output.toAbsolutePath()}")

        val invalidReturned = rows.count { it.success && it.integrity == IntegrityStatus.INVALID }
        val unverifiedReturned = rows.count { it.success && it.integrity == IntegrityStatus.UNVERIFIED }
        val nonUniqueReturned = rows.count { it.success && it.solutionCount != null && it.solutionCount > 1 }
        val difficultyMismatches = rows.count {
            it.success && it.actualDifficulty != it.requestedDifficulty
        }
        check(invalidReturned == 0) { "Release-blocking defect: $invalidReturned invalid returned puzzles" }
        check(nonUniqueReturned == 0) { "Release-blocking defect: $nonUniqueReturned non-unique returned puzzles" }
        check(unverifiedReturned == 0) { "Could not independently verify $unverifiedReturned returned puzzles" }
        check(difficultyMismatches == 0) { "Difficulty label mismatch count: $difficultyMismatches" }
    }

    private fun writeCsv(path: Path, rows: List<ExperimentRow>) {
        path.parent?.let(Files::createDirectories)
        Files.newBufferedWriter(path).use { writer ->
            writer.appendLine(
                "algorithm_version,requested_difficulty,seed,success,actual_assessed_difficulty," +
                    "given_cells,solution_count,generation_duration_ms,solver_search_nodes," +
                    "rating_search_nodes,generation_attempts,uniqueness_checks,duplicate_puzzle," +
                    "puzzle_sha256,puzzle_compact,integrity_status,failure_reason,max_attempts,max_candidate_checks," +
                    "minimum_empty_cells,uniqueness_node_budget",
            )
            rows.forEach { row ->
                writer.appendLine(
                    listOf(
                        ALGORITHM_VERSION,
                        row.requestedDifficulty.name,
                        row.seed.toString(),
                        row.success.toString(),
                        row.actualDifficulty?.name.orEmpty(),
                        row.givenCells?.toString().orEmpty(),
                        row.solutionCount?.toString().orEmpty(),
                        String.format(Locale.ROOT, "%.3f", row.durationMillis),
                        row.solverNodes.toString(),
                        row.ratingSearchNodes?.toString().orEmpty(),
                        row.generationAttempts.toString(),
                        row.uniquenessChecks.toString(),
                        row.duplicatePuzzle.toString(),
                        row.puzzleFingerprint,
                        row.puzzleCompact,
                        row.integrity.name,
                        row.failureReason,
                        row.maxAttempts.toString(),
                        row.maxCandidateChecks.toString(),
                        row.minimumEmptyCells.toString(),
                        row.uniquenessNodeBudget.toString(),
                    ).joinToString(","),
                )
            }
        }
    }

    private fun printSummary(rows: List<ExperimentRow>) {
        println(
            "difficulty,attempted,successful,failed,success_rate,invalid,non_unique," +
                "difficulty_mismatch,duplicates,median_ms,p95_ms,max_ms,failure_reasons",
        )
        for (difficulty in SudokuDifficulty.entries) {
            val group = rows.filter { it.requestedDifficulty == difficulty }
            val successes = group.filter { it.success }
            val durations = successes.map { it.durationMillis }.sorted()
            val failures = group.filterNot { it.success }
                .groupingBy { it.failureReason }
                .eachCount()
                .entries
                .sortedBy { it.key }
                .joinToString(";") { "${it.key}:${it.value}" }
            val invalid = successes.count { it.integrity == IntegrityStatus.INVALID }
            val nonUnique = successes.count { it.solutionCount != null && it.solutionCount > 1 }
            val mismatches = successes.count { it.actualDifficulty != difficulty }
            val duplicates = successes.count { it.duplicatePuzzle }
            val successRate = successes.size.toDouble() / group.size
            println(
                listOf(
                    difficulty.name,
                    group.size.toString(),
                    successes.size.toString(),
                    (group.size - successes.size).toString(),
                    String.format(Locale.ROOT, "%.3f", successRate),
                    invalid.toString(),
                    nonUnique.toString(),
                    mismatches.toString(),
                    duplicates.toString(),
                    formatMillis(median(durations)),
                    formatMillis(percentile95(durations)),
                    formatMillis(durations.maxOrNull()),
                    failures,
                ).joinToString(","),
            )
        }
        val allSuccessDurations = rows.filter { it.success }.map { it.durationMillis }.sorted()
        println(
            "TOTAL,${rows.size},${rows.count { it.success }},${rows.count { !it.success }}," +
                "${String.format(Locale.ROOT, "%.3f", rows.count { it.success }.toDouble() / rows.size)}," +
                "${rows.count { it.success && it.integrity == IntegrityStatus.INVALID }}," +
                "${rows.count { it.success && it.solutionCount != null && it.solutionCount > 1 }}," +
                "${rows.count { it.success && it.actualDifficulty != it.requestedDifficulty }}," +
                "${rows.count { it.success && it.duplicatePuzzle }}," +
                "${formatMillis(median(allSuccessDurations))}," +
                "${formatMillis(percentile95(allSuccessDurations))}," +
                "${formatMillis(allSuccessDurations.maxOrNull())},",
        )
    }

    private fun median(values: List<Double>): Double? = when {
        values.isEmpty() -> null
        values.size % 2 == 1 -> values[values.size / 2]
        else -> (values[values.size / 2 - 1] + values[values.size / 2]) / 2.0
    }

    /** Nearest-rank p95 (rank = ceil(0.95 × n), one-based). */
    private fun percentile95(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val oneBasedRank = kotlin.math.ceil(PERCENTILE * values.size).toInt().coerceAtLeast(1)
        return values[oneBasedRank - 1]
    }

    private fun formatMillis(value: Double?): String =
        value?.let { String.format(Locale.ROOT, "%.3f", it) } ?: ""

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(StandardCharsets.UTF_8))
        .joinToString(separator = "") { byte -> "%02x".format(byte) }

    private enum class IntegrityStatus {
        VALID,
        INVALID,
        NON_UNIQUE,
        UNVERIFIED,
        NOT_RETURNED,
    }

    private data class ExperimentRow(
        val requestedDifficulty: SudokuDifficulty,
        val seed: Long,
        val success: Boolean,
        val actualDifficulty: SudokuDifficulty?,
        val givenCells: Int?,
        val solutionCount: Int?,
        val durationMillis: Double,
        val solverNodes: Long,
        val ratingSearchNodes: Long?,
        val generationAttempts: Int,
        val uniquenessChecks: Int,
        val duplicatePuzzle: Boolean,
        val puzzleFingerprint: String,
        val puzzleCompact: String,
        val integrity: IntegrityStatus,
        val failureReason: String,
        val maxAttempts: Int,
        val maxCandidateChecks: Int,
        val minimumEmptyCells: Int,
        val uniquenessNodeBudget: Long,
    )

    private const val PERCENTILE = 0.95
}
