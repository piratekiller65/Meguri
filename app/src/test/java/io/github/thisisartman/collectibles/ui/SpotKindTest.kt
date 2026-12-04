package io.github.thisisartman.collectibles.ui

import io.github.thisisartman.collectibles.data.EditedFields
import io.github.thisisartman.collectibles.data.Item
import io.github.thisisartman.collectibles.data.ItemRow
import io.github.thisisartman.collectibles.data.ItemType
import io.github.thisisartman.collectibles.data.Origin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Owner, 2026-12-05 (option A): a Spot given a place kind shows and groups as that kind. */
class SpotKindTest {
    private fun item(id: String, type: ItemType, kind: String? = null, lat: Double = 35.8146, lng: Double = 139.5868) = Item(
        id = id, type = type, nameJa = id, origin = Origin.USER, lat = lat, lng = lng, createdAt = 1, updatedAt = 1, placeKind = kind,
    )
    private fun row(i: Item) = ItemRow(i, findCount = 0, lastAt = null, photoUri = null)

    @Test fun aSpotWithAKindIsThatKind() {
        assertEquals(PlaceKind.STATION, item("s", ItemType.PLACE, "STATION").spotKind())
        assertEquals(PlaceKind.STATION, Places.group(listOf(row(item("s", ItemType.PLACE, "STATION")))).single().kind)
        assertEquals(PlaceKind.DAM, Places.kindOfRows(listOf(row(item("d", ItemType.PLACE, "DAM")))))
    }

    @Test fun aPlainSpotAndAnUnknownValueStayASpot() {
        assertNull(item("s", ItemType.PLACE).spotKind())
        assertNull(item("s", ItemType.PLACE, "VOLCANO").spotKind())
        assertNull(item("s", ItemType.PLACE, "OTHER").spotKind())
        assertEquals(PlaceKind.OTHER, Places.kindOfRows(listOf(row(item("s", ItemType.PLACE)))))
    }

    @Test fun onlyASpotCarriesAKind() {
        assertNull(item("c", ItemType.MANHOLE_CARD, "STATION").spotKind())
    }

    @Test fun aRealStationStaysAStationWhateverASpotThereSays() {
        val rows = listOf(row(item("stamp", ItemType.EKI_STAMP)), row(item("spot", ItemType.PLACE, "SHRINE")))
        assertEquals(PlaceKind.STATION, Places.kindOfRows(rows))
    }

    @Test fun aSpotKindedAsAShrineOutranksAGoshuinThere() {
        val rows = listOf(row(item("g", ItemType.GOSHUIN)), row(item("spot", ItemType.PLACE, "ROADSIDE")))
        assertEquals(PlaceKind.ROADSIDE, Places.kindOfRows(rows))
    }

    @Test fun editDetailsSavesTheKind() {
        val now = item("s", ItemType.PLACE)
        assertEquals("CITY", EditedFields.onto(now, now.copy(placeKind = "CITY")).placeKind)
        assertNull(EditedFields.onto(now.copy(placeKind = "CITY"), now.copy(placeKind = null)).placeKind)
    }

    @Test fun eachKindHasAnIcon() {
        assertEquals(spotIcon(null), spotIcon(PlaceKind.CITY))
        PlaceKind.entries.forEach { spotIcon(it) }
    }
}
