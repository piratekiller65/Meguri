package io.github.thisisartman.collectibles.ui

import io.github.thisisartman.collectibles.data.Item
import io.github.thisisartman.collectibles.data.ItemType
import io.github.thisisartman.collectibles.data.Origin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** New item's "Already in Meguri" (#281): the same name in the same type, before a second tile is made. */
class SameNameItemTest {
    private fun item(id: String, type: ItemType, ja: String, romaji: String? = null, custom: String? = null) =
        Item(id = id, type = type, nameJa = ja, nameRomaji = romaji, origin = Origin.USER, createdAt = 1, updatedAt = 1, customTypeId = custom)

    private val items = listOf(
        item("shrine", ItemType.GOSHUIN, "彌彦神社", "Yahiko shrine goshuin"),
        item("station", ItemType.EKI_STAMP, "新津駅", "Niitsu"),
        item("museum", ItemType.CUSTOM, "鉄道資料館", "Railway museum", custom = "c1"),
    )

    @Test fun theSameNameInTheSameTypeIsFoundInEitherLanguage() {
        assertEquals("shrine", sameNameItem(items, ItemType.GOSHUIN, null, listOf("  yahiko Shrine goshuin ", ""))?.id)
        assertEquals("station", sameNameItem(items, ItemType.EKI_STAMP, null, listOf("Niitsu Station", "新津駅"))?.id)
    }

    @Test fun anotherTypeOrANearNameIsNotTheSameItem() {
        assertNull(sameNameItem(items, ItemType.MUSEUM_STAMP, null, listOf("新津駅")))
        assertNull(sameNameItem(items, ItemType.EKI_STAMP, null, listOf("新津")))
        assertNull(sameNameItem(items, ItemType.EKI_STAMP, null, listOf(" ", "")))
    }

    @Test fun yourOwnTypesMatchOnlyWithinTheSameType() {
        assertEquals("museum", sameNameItem(items, ItemType.CUSTOM, "c1", listOf("Railway museum"))?.id)
        assertNull(sameNameItem(items, ItemType.CUSTOM, "c2", listOf("Railway museum")))
    }
}
