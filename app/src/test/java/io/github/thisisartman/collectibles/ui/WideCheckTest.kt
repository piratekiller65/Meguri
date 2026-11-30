package io.github.thisisartman.collectibles.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Collection check on a tablet (#151): which prefecture's deck shows, and what Back does. */
class WideCheckTest {
    private val prefs = listOf("Niigata", "Saitama", "Tokyo")

    @Test fun `upright Back goes deck, prefectures, categories, then out`() {
        assertEquals(CheckBack.PREFECTURES, WideLayout.checkBack(portrait = true, categoryOpen = true, prefectureOpen = true))
        assertEquals(CheckBack.CATEGORIES, WideLayout.checkBack(portrait = true, categoryOpen = true, prefectureOpen = false))
        assertEquals(CheckBack.LEAVE, WideLayout.checkBack(portrait = true, categoryOpen = false, prefectureOpen = false))
    }

    @Test fun `sideways the deck is beside its prefectures, so Back goes to the categories`() {
        assertEquals(CheckBack.CATEGORIES, WideLayout.checkBack(portrait = false, categoryOpen = true, prefectureOpen = true))
        assertEquals(CheckBack.CATEGORIES, WideLayout.checkBack(portrait = false, categoryOpen = true, prefectureOpen = false))
        assertEquals(CheckBack.LEAVE, WideLayout.checkBack(portrait = false, categoryOpen = false, prefectureOpen = false))
    }

    @Test fun `sideways the first prefecture's deck shows until one is chosen`() {
        assertEquals("Niigata", WideLayout.paneDetail(null, prefs, portrait = false))
        assertEquals("Tokyo", WideLayout.paneDetail("Tokyo", prefs, portrait = false))
    }

    @Test fun `upright the prefectures show until one is chosen, and a turn keeps the choice`() {
        assertNull(WideLayout.paneDetail(null, prefs, portrait = true))
        listOf(true, false).forEach { assertEquals("Saitama", WideLayout.paneDetail("Saitama", prefs, portrait = it)) }
    }
}
