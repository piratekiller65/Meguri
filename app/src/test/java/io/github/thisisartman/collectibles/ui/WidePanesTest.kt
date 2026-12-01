package io.github.thisisartman.collectibles.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** My book and Settings on a tablet (#151): which page shows beside the list, what Back does, and the highlight. */
class WidePanesTest {
    private val kinds = listOf("manhole", "eki", "dam")

    @Test fun `sideways the first page shows until one is chosen`() {
        assertEquals("manhole", WideLayout.paneDetail(null, kinds, portrait = false))
        assertEquals("dam", WideLayout.paneDetail("dam", kinds, portrait = false))
    }

    @Test fun `upright the list shows until a page is chosen`() {
        assertNull(WideLayout.paneDetail(null, kinds, portrait = true))
        assertEquals("eki", WideLayout.paneDetail("eki", kinds, portrait = true))
    }

    @Test fun `a chosen page that is gone falls back`() {
        // A category of your own removed while it was open: sideways the first, upright the list
        assertEquals("manhole", WideLayout.paneDetail("mine", kinds, portrait = false))
        assertNull(WideLayout.paneDetail("mine", kinds, portrait = true))
        // An empty book has no page to show
        assertNull(WideLayout.paneDetail(null, emptyList<String>(), portrait = false))
    }

    @Test fun `the choice survives a turn of the tablet`() {
        // The same saved choice shows the same page both ways
        listOf(false, true).forEach { assertEquals("eki", WideLayout.paneDetail("eki", kinds, portrait = it)) }
    }

    @Test fun `back steps out of a page upright, and only out of an inner page sideways`() {
        assertTrue(WideLayout.paneBackInside(portrait = true, pageOpen = true, innerPage = false))
        assertFalse(WideLayout.paneBackInside(portrait = true, pageOpen = false, innerPage = false))
        // Sideways the list is on screen beside the page: Back leaves, unless an inner page goes back to its section
        assertFalse(WideLayout.paneBackInside(portrait = false, pageOpen = true, innerPage = false))
        assertTrue(WideLayout.paneBackInside(portrait = false, pageOpen = true, innerPage = true))
    }

    @Test fun `settings opens on Appearance sideways`() {
        assertEquals("look", WideLayout.paneDetail(null, SettingsPages.all, portrait = false))
        assertNull(WideLayout.paneDetail(null, SettingsPages.all, portrait = true))
        // Every inner page is a page too (Download a region from an empty My book opens Regions)
        assertEquals("regions", WideLayout.paneDetail("regions", SettingsPages.all, portrait = false))
    }

    @Test fun `an inner settings page highlights its section`() {
        assertEquals("catalogue", SettingsPages.topOf("regions"))
        assertEquals("help", SettingsPages.topOf("privacy"))
        assertEquals("help", SettingsPages.topOf("about"))
        assertEquals("data", SettingsPages.topOf("weekly"))
        assertEquals("alerts", SettingsPages.topOf("alert_categories"))
        assertEquals("look", SettingsPages.topOf("look"))
        // #300: Shortcuts and a tablet's What's new are pages under Help and about, so a sideways tablet shows them
        assertEquals("help", SettingsPages.topOf("shortcuts"))
        assertEquals("help", SettingsPages.topOf("whats_new"))
        assertEquals("whats_new", WideLayout.paneDetail("whats_new", SettingsPages.all, portrait = false))
        assertEquals("shortcuts", WideLayout.paneDetail("shortcuts", SettingsPages.all, portrait = true))
        assertNull(SettingsPages.topOf(null))
    }
}
