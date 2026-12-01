package io.github.thisisartman.collectibles.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Review St5 (#324): Ekitag notes read in the app's voice, with a readable date and no map credit. */
class EkitagNoteTest {
    private val raw = "Ekitag since 2024-07-12 (JR East Niigata branch). Where the tag is and when it can be read: the 'i' mark in the Ekitag app. Map data © OpenStreetMap contributors."

    @Test fun englishAndJapanese() {
        assertEquals("Ekitag since Jul 12, 2024 (JR East Niigata branch). The Ekitag app shows where to tap it.", localNote(raw, false))
        assertEquals("2024年7月12日からエキタグあり（JR East Niigata branch）。タッチする場所はエキタグアプリで確認できます。", localNote(raw, true))
    }

    @Test fun otherNotesStayAsWritten() {
        assertNull(ekitagNote("Open 9-17. Closed Mondays.", false))
        assertEquals("Open 9-17.", localNote("Open 9-17.", false))
        assertEquals("Ekitag since Jan 5, 2025. The Ekitag app shows where to tap it.", ekitagNote("Ekitag since 2025-01-05.", false))
    }
}
