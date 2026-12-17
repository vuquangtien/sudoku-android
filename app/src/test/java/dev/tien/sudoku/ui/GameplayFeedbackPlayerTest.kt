package dev.tien.sudoku.ui

import dev.tien.sudoku.ui.viewmodel.GameplayAction
import org.junit.Assert.assertEquals
import org.junit.Test

class GameplayFeedbackPlayerTest {
    @Test
    fun gameplayEventsMapToDistinctFeedbackCues() {
        assertEquals(FeedbackCue.TAP, cueFor(GameplayAction.CELL_SELECTED))
        assertEquals(FeedbackCue.CORRECT, cueFor(GameplayAction.VALUE_ENTERED))
        assertEquals(FeedbackCue.INCORRECT, cueFor(GameplayAction.INCORRECT_ENTRY))
        assertEquals(FeedbackCue.NOTE, cueFor(GameplayAction.NOTE_TOGGLED))
        assertEquals(FeedbackCue.HINT, cueFor(GameplayAction.HINT_APPLIED))
        assertEquals(FeedbackCue.UNIT, cueFor(GameplayAction.UNIT_COMPLETED))
        assertEquals(FeedbackCue.COMPLETE, cueFor(GameplayAction.GAME_COMPLETED))
        assertEquals(FeedbackCue.FAIL, cueFor(GameplayAction.GAME_FAILED))
        assertEquals(FeedbackCue.TAP, cueFor(GameplayAction.UNDONE))
        assertEquals(FeedbackCue.TAP, cueFor(GameplayAction.REDONE))
    }
}
