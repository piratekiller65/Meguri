package io.github.thisisartman.collectibles.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tile size reads as a size: + is bigger (fewer per row), and the number goes up with it (owner, 2026-12-01). */
class TileSizeTest {
    @Test fun `bigger tiles have a bigger number`() {
        assertEquals(1, SheetLayout.sizeLevel(SheetLayout.MAX_COLUMNS))
        assertEquals(SheetLayout.SIZES, SheetLayout.sizeLevel(SheetLayout.MIN_COLUMNS))
        assertEquals(4, SheetLayout.SIZES)
    }

    @Test fun `plus takes a column away, so tiles grow, and stops at the biggest`() {
        val bigger = SheetLayout.step(4, -1)
        assertEquals(SheetLayout.sizeLevel(4) + 1, SheetLayout.sizeLevel(bigger))
        assertEquals(SheetLayout.MIN_COLUMNS, SheetLayout.step(SheetLayout.MIN_COLUMNS, -1))
    }
}
