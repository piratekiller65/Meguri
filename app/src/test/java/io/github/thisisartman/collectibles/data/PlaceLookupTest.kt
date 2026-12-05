package io.github.thisisartman.collectibles.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceLookupTest {
    @Test fun parsesNominatimResults() {
        val json = """[{"osm_type":"node","osm_id":123,"lat":"37.6703","lon":"138.8794","name":"南吉田駅",
            "display_name":"南吉田駅, 燕市, 新潟県, 日本"},
            {"osm_type":"way","osm_id":0,"lat":"37.7","lon":"138.8","name":"","display_name":"彌彦神社, 弥彦村"}]"""
        val hits = PlaceLookup.parse(json)
        assertEquals(2, hits.size)
        assertEquals("南吉田駅", hits[0].name)
        // Trial 0.8.2 (F25.6): the address no longer starts with the name again
        assertEquals("燕市, 新潟県, 日本", hits[0].address)
        assertEquals("弥彦村", hits[1].address)
        assertEquals(37.6703, hits[0].lat, 1e-9)
        assertEquals("https://www.openstreetmap.org/node/123", hits[0].osmUrl)
        assertEquals("彌彦神社", hits[1].name)
        assertNull(hits[1].osmUrl)
    }

    // B1: the box is built around a position rounded to about 1 km, never the exact one
    @Test fun viewboxIsAroundARoundedPosition() {
        assertEquals("&viewbox=138.38,38.17,139.38,37.17", PlaceLookup.viewbox(37.670349, 138.879449))
        assertEquals(PlaceLookup.viewbox(37.6712, 138.8788), PlaceLookup.viewbox(37.6698, 138.8803))
    }

    @Test fun viewboxIsTheSameInEveryLocale() {
        val before = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY)
            assertEquals("&viewbox=138.38,38.17,139.38,37.17", PlaceLookup.viewbox(37.670349, 138.879449))
        } finally {
            java.util.Locale.setDefault(before)
        }
    }

    // #281: no network reads "You're offline", not "No place found"; a bad answer from the server is not offline
    @Test fun noConnectionIsOfflineAndABadAnswerIsNot() {
        assertEquals(true, PlaceLookup.isOffline(java.net.UnknownHostException("nominatim.openstreetmap.org")))
        assertEquals(true, PlaceLookup.isOffline(java.net.SocketTimeoutException()))
        assertEquals(true, PlaceLookup.isOffline(java.net.ConnectException()))
        assertEquals(false, PlaceLookup.isOffline(java.io.IOException("Server returned HTTP response code: 429")))
        assertEquals(false, PlaceLookup.isOffline(org.json.JSONException("not JSON")))
    }
}
