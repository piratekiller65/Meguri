package io.github.thisisartman.collectibles.ui

import io.github.thisisartman.collectibles.data.ItemType
import org.junit.Assert.assertEquals
import org.junit.Test

/** #136: what the map frames first. */
class MapFramingTest {
    @Test fun aDownloadingPrefectureFillsInAsItGoes() {
        // #300: no level is the usual shade; a level goes from faint to that shade, and never past it
        assertEquals(0.28f, highlightOpacity(null), 1e-6f)
        assertEquals(0.06f, highlightOpacity(0f), 1e-6f)
        assertEquals(0.17f, highlightOpacity(0.5f), 1e-6f)
        assertEquals(0.28f, highlightOpacity(1f), 1e-6f)
        assertEquals(0.28f, highlightOpacity(3f), 1e-6f)
    }

    private val niigata = (0 until 12).map { MapPin("p$it", 37.9 + it * 0.01, 139.0 + it * 0.01, ItemType.MANHOLE_CARD, false) }
    private val nearNiigata = 37.85 to 138.95
    private val california = 37.42 to -122.08

    private fun ids(points: List<org.maplibre.android.geometry.LatLng>) = points.map { it.latitude to it.longitude }

    @Test fun nearYouFramesYouAndTheEightNearest() {
        val f = framing(niigata, nearNiigata, all = false)
        assertEquals(9, f.size)
        assertEquals(nearNiigata, ids(f).last())
    }

    @Test fun farFromEveryPinFramesThePinsOnly() {
        assertEquals(niigata.map { it.lat to it.lng }, ids(framing(niigata, california, all = false)))
    }

    // Trial 0.8.2 (S24 F6.1): Urasa's stamp and Ekitag at one spot gave a grey map with no streets
    @Test fun pinsAtOnePlaceAreFramedAsOnePoint() {
        val urasa = listOf(
            MapPin("stamp", 37.16695, 138.92145, ItemType.EKI_STAMP, true),
            MapPin("tag", 37.16695, 138.92145, ItemType.EKITAG, true),
        )
        assertEquals(listOf(37.16695 to 138.92145), ids(framing(urasa, null, all = true)))
        // Standing at the station too
        assertEquals(1, framing(urasa, 37.1670 to 138.9215, all = true).size)
        // Two places 1 km apart stay a frame of two
        assertEquals(2, framing(urasa.take(1) + MapPin("far", 37.17595, 138.92145, ItemType.MANHOLE_CARD, true), null, all = true).size)
    }

    @Test fun yourFindsFramesEveryPin() {
        assertEquals(12, framing(niigata, nearNiigata, all = true).size)
    }

    @Test fun noPositionFramesThePinsAndNoPinsFramesYou() {
        assertEquals(12, framing(niigata, null, all = false).size)
        assertEquals(listOf(nearNiigata), ids(framing(emptyList(), nearNiigata, all = false)))
    }
}
