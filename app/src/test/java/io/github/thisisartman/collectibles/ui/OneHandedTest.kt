package io.github.thisisartman.collectibles.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** One-handed mode on a tablet (#306): the island's order, where the sheet sits, and what the camera keeps clear of. */
class OneHandedTest {
    @Test fun `the island runs + at the top to Settings at the bottom, the same for either hand`() {
        val order = listOf(
            IslandButton.PLUS, IslandButton.SEARCH, IslandButton.BOOK, IslandButton.LOCATION, IslandButton.NEARBY, IslandButton.SETTINGS,
        )
        assertEquals(order, OneHanded.islandOrder(Hand.RIGHT))
        assertEquals(order, OneHanded.islandOrder(Hand.LEFT))
        assertEquals(IslandButton.entries.toSet(), order.toSet())
    }

    @Test fun `the sheet is a panel wide, narrower only to leave some map`() {
        assertEquals(420, OneHanded.sheetWidthDp(800))
        assertEquals(420, OneHanded.sheetWidthDp(1280))
        // A 600 dp window upright leaves 600 - 104 - 420 = 76 dp of map, more than the least, so a full panel
        assertEquals(420, OneHanded.sheetWidthDp(600))
        assertEquals(500 - 104 - 64, OneHanded.sheetWidthDp(500))
        assertEquals(0, OneHanded.sheetWidthDp(100))
    }

    @Test fun `the sheet sits right beside the island on the hand's side`() {
        // Right hand, 800 dp upright: the island takes 696 to 800, the sheet 276 to 696
        assertEquals(276 to 696, OneHanded.sheetSpanDp(Hand.RIGHT, 800))
        // Left hand: the island 0 to 104, the sheet 104 to 524
        assertEquals(104 to 524, OneHanded.sheetSpanDp(Hand.LEFT, 800))
        // Never under the island: it ends where the island starts
        val (_, end) = OneHanded.sheetSpanDp(Hand.RIGHT, 1280)
        assertEquals(1280 - WideLayout.CORNER_W_DP, end)
    }

    @Test fun `search on the island brings a stowed sheet up to half and leaves a taller one`() {
        assertEquals(SheetStop.HALF, OneHanded.raiseForSearch(SheetStop.STOWED))
        assertEquals(SheetStop.HALF, OneHanded.raiseForSearch(SheetStop.HALF))
        assertEquals(SheetStop.FULL, OneHanded.raiseForSearch(SheetStop.FULL))
    }

    @Test fun `upright the sheet's search bar shows only once opened or while something is typed`() {
        assertFalse(OneHanded.sheetSearchShown(portrait = true, opened = false, query = ""))
        assertTrue(OneHanded.sheetSearchShown(portrait = true, opened = true, query = ""))
        assertTrue(OneHanded.sheetSearchShown(portrait = true, opened = false, query = "urasa"))
        // Sideways it stays at the top of the sheet
        assertTrue(OneHanded.sheetSearchShown(portrait = false, opened = false, query = ""))
    }

    @Test fun `sideways the camera keeps clear of the island and the sheet beside it`() {
        for (stop in SheetStop.entries) assertEquals(0f to 524f, OneHanded.mapCoverDp(portrait = false, stop, 1280, 800))
    }

    @Test fun `upright the camera uses the bigger free part, above a half sheet and beside a full one`() {
        // 800 by 1280: above a half sheet 800 x 704 beats beside it 276 x 1280
        assertEquals(576f to 0f, OneHanded.mapCoverDp(portrait = true, SheetStop.HALF, 800, 1280))
        // Above a full sheet is only 800 x 128; beside it 276 x 1280 is bigger
        assertEquals(0f to 524f, OneHanded.mapCoverDp(portrait = true, SheetStop.FULL, 800, 1280))
        // Down to its handle, only the handle
        assertEquals(36f to 0f, OneHanded.mapCoverDp(portrait = true, SheetStop.STOWED, 800, 1280))
    }

    @Test fun `one-handed mode shows one pane at a time sideways too`() {
        assertFalse(Wide(portrait = false).singlePane)
        assertTrue(Wide(portrait = true).singlePane)
        assertTrue(Wide(portrait = false, oneHanded = true).singlePane)
    }
}
