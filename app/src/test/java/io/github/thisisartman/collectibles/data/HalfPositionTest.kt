package io.github.thisisartman.collectibles.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Review C6: a catalogue row's place position is both numbers or none, so Share never meets half of one. */
class HalfPositionTest {
    private fun row(extra: Map<String, String>) =
        CatalogRow.from(mapOf("type" to "MUSEUM_STAMP", "name_ja" to "テスト館") + extra).getOrThrow()

    @Test fun bothNumbersAreKept() {
        val r = row(mapOf("lat" to "37.44", "lng" to "138.85"))
        assertEquals(37.44, r.lat!!, 0.0)
        assertEquals(138.85, r.lng!!, 0.0)
    }

    @Test fun aLatitudeAloneIsDropped() {
        val r = row(mapOf("lat" to "37.44", "lng" to ""))
        assertNull(r.lat)
        assertNull(r.lng)
    }

    @Test fun aLongitudeAloneIsDropped() {
        val r = row(mapOf("lng" to "138.85"))
        assertNull(r.lat)
        assertNull(r.lng)
    }
}
