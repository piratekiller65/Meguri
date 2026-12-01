package io.github.thisisartman.collectibles.data

import io.github.thisisartman.collectibles.data.StampRoute.Route
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** #296 (owner 2026-12-01, (a) + (b)): a Place's stamp or goshuin photo goes to the thing at the place that collects it. */
class StampRouteTest {
    private val lat = 37.0989
    private val lng = 138.9335
    private val m = 1.0 / 111_195.0

    private fun item(id: String, type: ItemType, name: String = id, at: Double? = lat, romaji: String? = null) =
        Item(id = id, type = type, nameJa = name, nameRomaji = romaji, lat = at, lng = at?.let { lng }, origin = Origin.USER, createdAt = 1, updatedAt = 1)

    private val ropeway = item("ropeway", ItemType.PLACE, "八海山ロープウェー", romaji = "Mt. Hakkai Ropeway")
    private val goshuin = item("goshuin", ItemType.GOSHUIN, "八海神社", at = lat + 20 * m)
    private val stamp = item("stamp", ItemType.MUSEUM_STAMP, "八海山ロープウェー スタンプ", at = lat + 10 * m)

    @Test fun aStampGoesToTheStampAtThePlaceAsItsMainPhoto() {
        assertEquals(Route.To("stamp", PhotoKind.STAMP), StampRoute.route(ropeway, PhotoKind.STAMP, listOf(ropeway, goshuin, stamp)))
        // A goshuin goes to the goshuin, into its own square (its main photo is the stamp kind)
        assertEquals(Route.To("goshuin", PhotoKind.STAMP), StampRoute.route(ropeway, PhotoKind.GOSHUIN, listOf(ropeway, goshuin, stamp)))
    }

    @Test fun aStationOrRoadsideStampCollectsAStampTooAndTheFirstAtThePlaceIsChosen() {
        val station = item("st", ItemType.EKI_STAMP)
        val roadside = item("rs", ItemType.ROADSIDE_STATION)
        assertEquals(Route.To("st", PhotoKind.STAMP), StampRoute.route(ropeway, PhotoKind.STAMP, listOf(station, ropeway, roadside)))
        assertEquals(Route.To("rs", PhotoKind.STAMP), StampRoute.route(ropeway, PhotoKind.STAMP, listOf(ropeway, goshuin, roadside)))
        // A goshuin never goes to a stamp, nor a stamp to a goshuin or a card
        assertEquals(Route.Offer(ItemType.GOSHUIN, PhotoKind.STAMP), StampRoute.route(ropeway, PhotoKind.GOSHUIN, listOf(ropeway, station)))
        assertEquals(
            Route.Offer(ItemType.MUSEUM_STAMP, PhotoKind.STAMP),
            StampRoute.route(ropeway, PhotoKind.STAMP, listOf(ropeway, goshuin, item("card", ItemType.MANHOLE_CARD))),
        )
    }

    @Test fun withNothingThereYourOwnStampOrGoshuinIsOffered() {
        assertEquals(Route.Offer(ItemType.MUSEUM_STAMP, PhotoKind.STAMP), StampRoute.route(ropeway, PhotoKind.STAMP, listOf(ropeway)))
        assertEquals(Route.Offer(ItemType.GOSHUIN, PhotoKind.STAMP), StampRoute.route(ropeway, "Goshuin", emptyList()))
        assertEquals("八海山ロープウェーのスタンプ", StampRoute.ownName(PhotoKind.STAMP, "八海山ロープウェー", japanese = true))
        assertEquals("八海山ロープウェーの御朱印", StampRoute.ownName(PhotoKind.GOSHUIN, "八海山ロープウェー", japanese = true))
        assertEquals("Mt. Hakkai Ropeway stamp", StampRoute.ownName(PhotoKind.STAMP, "Mt. Hakkai Ropeway", japanese = false))
    }

    @Test fun anythingElseStaysWhereItWasMeant() {
        // Not a stamp or a goshuin, or not your own Place: as before
        for (k in listOf(PhotoKind.PLACE, PhotoKind.OTHER, "other:Gundam", PhotoKind.EKITAG)) {
            assertEquals(Route.Stay, StampRoute.route(ropeway, k, listOf(ropeway, goshuin, stamp)))
        }
        assertEquals(Route.Stay, StampRoute.route(goshuin, PhotoKind.STAMP, listOf(ropeway, goshuin, stamp)))
        assertEquals(Route.Stay, StampRoute.route(stamp, PhotoKind.STAMP, listOf(ropeway, goshuin, stamp)))
    }

    private fun fileRow(photo: String, kind: String, target: PhotoBundle.Target = PhotoBundle.Target.Own(ItemType.PLACE, "八海山ロープウェー")) =
        PhotoBundle.Row(photo, kind, target, null)

    @Test fun aPhotoFilesPlaceRowsAreRoutedByWhatIsAtThePlace() {
        val own = mapOf((ItemType.PLACE to "八海山ロープウェー") to ropeway)
        val all = listOf(ItemRow(ropeway, 1, null, null), ItemRow(goshuin, 1, null, null))
        val rows = listOf(
            fileRow("g1.jpg", PhotoKind.GOSHUIN), fileRow("g2.jpg", PhotoKind.GOSHUIN), fileRow("s.jpg", PhotoKind.STAMP),
            fileRow("view.jpg", PhotoKind.PLACE),
            // A Place the file itself adds has nothing beside it yet: left as it is
            fileRow("new.jpg", PhotoKind.STAMP, PhotoBundle.Target.Own(ItemType.PLACE, "新しい場所")),
            fileRow("c.jpg", PhotoKind.STAMP, PhotoBundle.Target.Catalogue("GOSHUIN:1")),
        )
        val plan = StampRoute.plan(rows, own, all).associateBy { it.kind }
        assertEquals(2, plan.size)
        val g = plan.getValue(PhotoKind.GOSHUIN)
        assertEquals("goshuin", g.to?.id)
        assertEquals(2, g.photos)
        assertNull(g.offer)
        val s = plan.getValue(PhotoKind.STAMP)
        assertNull(s.to)
        assertEquals(ItemType.MUSEUM_STAMP, s.offer)
        assertEquals(StampRoute.key("ropeway", "stamp"), s.key)
        // A goshuin far from the Place is not at its place
        val far = listOf(ItemRow(ropeway, 1, null, null), ItemRow(goshuin.copy(lat = lat + 500 * m), 1, null, null))
        assertTrue(StampRoute.plan(rows.take(1), own, far).single().to == null)
    }
}
