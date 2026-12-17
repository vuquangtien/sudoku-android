package dev.tien.sudoku.game

import dev.tien.sudoku.engine.CellIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingTutorialTest {
    @Test
    fun fiveLessonsUseEngineValidatedCandidatesAndDeductions() {
        val lessons = TrainingTutorial.lessons()
        assertEquals(TrainingTutorial.CHECKPOINT_COUNT, lessons.size)
        assertEquals(listOf("RULES", "NOTES", "NAKED_SINGLE", "HIDDEN_SINGLE", "NAKED_PAIR"), lessons.map { it.id })
        lessons.drop(2).take(2).forEach { lesson ->
            assertEquals(1, lesson.focusCells.size)
            assertTrue(lesson.requiredDigit in lesson.selectableDigits)
            assertTrue(lesson.explanation.isNotBlank())
        }
        val pair = lessons.last()
        assertEquals(3, pair.focusCells.size)
        assertTrue(pair.selectableDigits.isNotEmpty())
        assertEquals(null, pair.requiredDigit)
        assertTrue(pair.explanation.contains("eliminate"))
    }

    @Test
    fun tutorialObjectivesRequireTheExpectedCellsAndDigit() {
        val lessons = TrainingTutorial.lessons()
        val naked = lessons[2]
        val target = naked.focusCells.single()
        assertFalse(TrainingTutorial.isObjectiveComplete(naked, setOf(target), null))
        assertTrue(TrainingTutorial.isObjectiveComplete(naked, setOf(target), naked.requiredDigit))

        val pair = lessons.last()
        assertFalse(TrainingTutorial.isObjectiveComplete(pair, pair.focusCells.drop(1).toSet(), pair.selectableDigits.first()))
        assertTrue(TrainingTutorial.isObjectiveComplete(pair, pair.focusCells.toSet(), pair.selectableDigits.first()))
        assertTrue(TrainingTutorial.isObjectiveComplete(lessons.first(), setOf(CellIndex(0, 2)), null))
    }
}
