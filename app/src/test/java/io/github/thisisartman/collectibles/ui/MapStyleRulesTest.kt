package io.github.thisisartman.collectibles.ui

import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** #266: which map style Nearby draws, and a style load that was cancelled. */
class MapStyleRulesTest {
    // Only Tokyo downloaded
    private fun inTokyo(lat: Double, lng: Double) = lat in 35.5..35.9 && lng in 139.5..140.0
    private val niigata = 37.9162 to 139.0364

    @Test fun aColdStartInNiigataTurnsToTheOnlineMapOnceThePositionComes() {
        // Review C7: no position and no pins yet, so the Tokyo pack is picked...
        assertTrue(MapStyleRules.offline(available = true, at = null, covers = ::inTokyo))
        // ...and the position arriving must change the key the choice is remembered under, so it is made again
        assertNotEquals(MapStyleRules.rough(null), MapStyleRules.rough(niigata))
        assertFalse(MapStyleRules.offline(available = true, at = niigata, covers = ::inTokyo))
        assertTrue(MapStyleRules.offline(available = true, at = 35.6812 to 139.7671, covers = ::inTokyo))
        assertFalse(MapStyleRules.offline(available = false, at = 35.6812 to 139.7671, covers = ::inTokyo))
        // With a connection, the online map even inside a downloaded one: the offline style is blank past its edges
        assertFalse(MapStyleRules.offline(available = true, at = 35.6812 to 139.7671, online = true, covers = ::inTokyo))
        assertFalse(MapStyleRules.offline(available = true, at = null, online = true, covers = ::inTokyo))
    }

    @Test fun walkingAroundKeepsTheSameKey() {
        // A few hundred metres between fixes: the style is not worked out again on every fix
        assertEquals(MapStyleRules.rough(37.9162 to 139.0364), MapStyleRules.rough(37.9140 to 139.0391))
    }

    @Test fun aCancelledStyleLoadStopsThere() = runBlocking {
        // Review C13: a cancelled load must not go on to set the style on the map
        var setStyle = false
        val job = launch {
            MapStyleRules.loadOrNull { delay(10_000); "{}" }
            setStyle = true
        }
        delay(50)
        job.cancelAndJoin()
        assertFalse(setStyle)
    }

    @Test fun aStyleThatFailsToLoadIsNull() = runBlocking {
        assertNull(MapStyleRules.loadOrNull<String> { throw java.io.IOException("no pack") })
        assertEquals("{}", MapStyleRules.loadOrNull { "{}" })
    }
}
