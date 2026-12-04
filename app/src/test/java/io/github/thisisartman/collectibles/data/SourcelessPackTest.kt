package io.github.thisisartman.collectibles.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Region packs without sources (owner, 2026-12-03): a reload clears the link and credit notes an older pack left. */
class SourcelessPackTest {
    private fun stamp(extra: Map<String, String>) =
        CatalogRow.from(mapOf("type" to "EKI_STAMP", "name_ja" to "越後湯沢駅", "lat" to "36.93", "lng" to "138.81") + extra).getOrThrow()

    private val old = stamp(
        mapOf("source_url" to "https://example.org/list", "notes" to "Map data © OpenStreetMap contributors."),
    ).toItem(null, "i1", 1)

    @Test fun aPackWithAvailabilityClearsTheOldSourceAndNotes() {
        val again = stamp(mapOf("availability" to "unconfirmed")).toItem(old, "other", 2)
        assertNull(again.sourceUrl)
        assertNull(again.notes)
        assertEquals("i1", again.id)
    }

    @Test fun aPackWithAvailabilityKeepsItsOwnNotes() {
        val again = stamp(mapOf("availability" to "confirmed", "notes" to "At the ticket gate.")).toItem(old, "other", 2)
        assertEquals("At the ticket gate.", again.notes)
    }

    @Test fun anOlderFileWithoutTheColumnStillKeepsWhatWasThere() {
        val again = stamp(emptyMap()).toItem(old, "other", 2)
        assertEquals("https://example.org/list", again.sourceUrl)
        assertEquals("Map data © OpenStreetMap contributors.", again.notes)
    }

    @Test fun availabilityIsRead() {
        assertEquals("unconfirmed", stamp(mapOf("availability" to "unconfirmed")).availability)
        assertNull(stamp(emptyMap()).availability)
    }
}
