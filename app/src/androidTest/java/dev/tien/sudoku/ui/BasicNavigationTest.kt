package dev.tien.sudoku.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tien.sudoku.MainActivity
import dev.tien.sudoku.engine.generator.GenerationConfiguration
import dev.tien.sudoku.engine.generator.GenerationMetrics
import dev.tien.sudoku.engine.generator.GenerationResult
import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.PuzzleCreationResult
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.model.SudokuPuzzle
import dev.tien.sudoku.engine.rating.DifficultyAssessment
import dev.tien.sudoku.engine.solver.CancellationSignal
import dev.tien.sudoku.game.GamePuzzleGenerator
import dev.tien.sudoku.game.GameSeedSource
import dev.tien.sudoku.game.GameSessionIdSource
import dev.tien.sudoku.ui.theme.SudokuTheme
import dev.tien.sudoku.ui.viewmodel.GameViewModel
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BasicNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeStartsPuzzleNumberInputPauseAndContinuePreserveBoard() {
        composeRule.setContent { SudokuTheme { SudokuApp(providedGameViewModel = testViewModel(easyPuzzle())) } }
        composeRule.onNodeWithText("SUDOKU").assertIsDisplayed()
        composeRule.onNodeWithText("Start a new game").performClick()
        composeRule.onNodeWithTag("difficulty-easy").performClick()
        composeRule.onNodeWithTag("sudoku-board").assertIsDisplayed()

        val emptyCell = "Row 1, column 3, empty, editable"
        composeRule.onNodeWithContentDescription(emptyCell).performClick()
        composeRule.onNodeWithTag("number-1").performScrollTo().performClick()
        val enteredValue = "Row 1, column 3, value 1, editable, selected, differs from the solution"
        composeRule.onNodeWithContentDescription(enteredValue).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Pause puzzle").performClick()
        composeRule.onNodeWithText("Your puzzle is paused and the timer has stopped.").assertIsDisplayed()
        composeRule.onNodeWithText("Resume puzzle").performClick()
        composeRule.onNodeWithContentDescription("Pause puzzle").assertIsDisplayed()

        composeRule.onNodeWithText("←  Home").performClick()
        composeRule.onNodeWithText("Continue puzzle").performClick()
        composeRule.onNodeWithContentDescription(enteredValue).assertIsDisplayed()
    }

    @Test
    fun statisticsHistoryHelpAndSettingsDestinationsReturnHome() {
        composeRule.setContent { SudokuTheme { SudokuApp(providedGameViewModel = testViewModel(easyPuzzle())) } }
        composeRule.onNodeWithText("Statistics").performClick()
        composeRule.onNodeWithText("Your statistics").assertIsDisplayed()
        composeRule.onNodeWithText("No completed games yet. Your statistics will appear after you finish a puzzle.").assertIsDisplayed()
        composeRule.onNodeWithText("←  Home").performClick()

        composeRule.onNodeWithText("History").performClick()
        composeRule.onNodeWithText("Game history").assertIsDisplayed()
        composeRule.onNodeWithText("No completed games yet. Finish a puzzle and its result will appear here.").assertIsDisplayed()
        composeRule.onNodeWithText("←  Home").performClick()

        composeRule.onNodeWithText("How to play").performClick()
        composeRule.onNodeWithText("The goal").assertIsDisplayed()
        composeRule.onNodeWithText("←  Back").performClick()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
        composeRule.onNodeWithText("System default").assertIsDisplayed()
        composeRule.onNodeWithText("Classic Light").assertIsDisplayed()
        composeRule.onNodeWithText("Classic Dark").assertIsDisplayed()
        composeRule.onNodeWithText("Ocean").assertIsDisplayed()
        composeRule.onNodeWithText("Forest").assertIsDisplayed()
        composeRule.onNodeWithText("Warm Paper").assertIsDisplayed()
        composeRule.onNodeWithText("High Contrast").assertIsDisplayed()
        composeRule.onNodeWithText("Sound effects").assertIsDisplayed()
        composeRule.onNodeWithText("Vibration").assertIsDisplayed()
        composeRule.onNodeWithText("Reduce motion").assertIsDisplayed()
        composeRule.onNodeWithText("Highlight related cells").assertIsDisplayed()
        composeRule.onNodeWithText("←  Home").performClick()
        composeRule.onNodeWithText("SUDOKU").assertIsDisplayed()
    }

    @Test
    fun oneBlankPuzzleCompletesAndNavigatesToAnAccurateResult() {
        val puzzle = oneBlankPuzzle()
        composeRule.setContent { SudokuTheme { SudokuApp(providedGameViewModel = testViewModel(puzzle)) } }

        composeRule.onNodeWithText("Start a new game").performClick()
        composeRule.onNodeWithTag("difficulty-easy").performClick()
        composeRule.onNodeWithTag("sudoku-cell-0-2").performClick()
        composeRule.onNodeWithTag("number-4").performScrollTo().performClick()

        composeRule.onNodeWithText("Beautifully solved.").assertIsDisplayed()
        composeRule.onNodeWithText("Active time").assertIsDisplayed()
        composeRule.onNodeWithText("Mistakes").assertIsDisplayed()
        composeRule.onNodeWithText("Hints used").assertIsDisplayed()
        composeRule.onNodeWithText("History").assertIsDisplayed()
        composeRule.onNodeWithText("Statistics").assertIsDisplayed()
        composeRule.onNodeWithText("History").performClick()
        composeRule.onNodeWithText("Game history").assertIsDisplayed()
    }

    private fun testViewModel(puzzle: SudokuPuzzle) = GameViewModel(
        puzzleGenerator = GamePuzzleGenerator { _: GenerationConfiguration, _: CancellationSignal ->
            GenerationResult.Success(
                puzzle = puzzle,
                assessment = DifficultyAssessment(
                    difficulty = puzzle.difficulty,
                    logicalSteps = puzzle.givens.emptyCellCount,
                    techniquesUsed = emptySet(),
                    searchNodes = 0,
                    emptyCells = puzzle.givens.emptyCellCount,
                    requiredGuessing = false,
                ),
                metrics = GenerationMetrics(1, 1, 1, 1, 1, null),
            )
        },
        workerDispatcher = Dispatchers.Main.immediate,
        seedSource = GameSeedSource { 52L },
        sessionIdSource = GameSessionIdSource { "compose-test" },
    )

    private fun easyPuzzle() = puzzle(
        board(
            "530070000", "600195000", "098000060", "800060003", "400803001",
            "700020006", "060000280", "000419005", "000080079",
        ),
        solution(),
    )

    private fun oneBlankPuzzle() = puzzle(
        board(
            "530678912", "672195348", "198342567", "859761423", "426853791",
            "713924856", "961537284", "287419635", "345286179",
        ),
        solution(),
    )

    private fun solution() = board(
        "534678912", "672195348", "198342567", "859761423", "426853791",
        "713924856", "961537284", "287419635", "345286179",
    )

    private fun puzzle(givens: SudokuBoard, solution: SudokuBoard): SudokuPuzzle =
        when (val result = SudokuPuzzle.verify(givens, solution, SudokuDifficulty.EASY, seed = 3L)) {
            is PuzzleCreationResult.Created -> result.puzzle
            else -> error("UI test fixture must verify: $result")
        }

    private fun board(vararg rows: String): SudokuBoard =
        (SudokuBoard.fromValues(rows.flatMap { row -> row.map(Char::digitToInt) }) as BoardCreationResult.Created).board
}
