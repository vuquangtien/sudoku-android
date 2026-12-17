package dev.tien.sudoku.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CellIndexTest {
    @Test
    fun flatIndexRoundTripsEveryBoardCell() {
        for (index in 0 until CellIndex.CELL_COUNT) {
            assertEquals(index, CellIndex.fromFlatIndex(index).flatIndex)
        }
    }

    @Test
    fun rejectsCoordinatesOutsideTheBoard() {
        assertThrows(IllegalArgumentException::class.java) { CellIndex(-1, 0) }
        assertThrows(IllegalArgumentException::class.java) { CellIndex(0, 9) }
    }

    @Test
    fun rejectsFlatIndicesOutsideTheBoard() {
        assertThrows(IllegalArgumentException::class.java) { CellIndex.fromFlatIndex(-1) }
        assertThrows(IllegalArgumentException::class.java) { CellIndex.fromFlatIndex(81) }
    }
}
