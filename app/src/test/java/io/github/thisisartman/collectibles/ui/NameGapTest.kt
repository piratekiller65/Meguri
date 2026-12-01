package io.github.thisisartman.collectibles.ui

import io.github.thisisartman.collectibles.data.Item
import io.github.thisisartman.collectibles.data.ItemType
import io.github.thisisartman.collectibles.data.Origin
import io.github.thisisartman.collectibles.data.PlaceHit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** #297 (owner, 2026-11-30): a thing with only one of its two names is offered the other from OpenStreetMap. */
class NameGapTest {
    private fun item(ja: String, en: String? = null) =
        Item(id = "x", type = ItemType.PLACE, nameJa = ja, nameRomaji = en, origin = Origin.USER, createdAt = 1, updatedAt = 1)

    private fun hit(name: String, ja: String? = null, en: String? = null) =
        PlaceHit(name = name, address = null, lat = 37.0, lng = 139.0, osmUrl = null, nameJa = ja, nameEn = en)

    @Test fun onlyJapaneseMissesEnglish() {
        assertEquals(MissingName.ENGLISH, NameGap.missing(item("八海山ロープウェー")))
        assertEquals(MissingName.ENGLISH, NameGap.missing(item("八海山ロープウェー", " ")))
    }

    @Test fun anEnglishNameInTheJapaneseFieldMissesJapanese() {
        assertEquals(MissingName.JAPANESE, NameGap.missing(item("Hakkaisan Ropeway")))
        assertEquals(MissingName.JAPANESE, NameGap.missing(item("Hakkaisan", "Hakkaisan Ropeway")))
    }

    @Test fun bothNamesHideTheLine() {
        assertNull(NameGap.missing(item("八海山ロープウェー", "Hakkaisan Ropeway")))
    }

    @Test fun theSearchStartsFromTheNameItHas() {
        assertEquals("八海山ロープウェー", NameGap.query(item("八海山ロープウェー")))
        assertEquals("Hakkaisan Ropeway", NameGap.query(item("Hakkaisan", "Hakkaisan Ropeway")))
        assertEquals("Hakkaisan Ropeway", NameGap.query(item("Hakkaisan Ropeway")))
    }

    @Test fun addingJapaneseKeepsTheEnglishName() {
        val h = hit("八海山ロープウェー", ja = "八海山ロープウェー", en = "Hakkaisan Ropeway")
        assertEquals("八海山ロープウェー" to "Hakkaisan Ropeway", NameGap.fill(MissingName.JAPANESE, "Hakkaisan Ropeway", "", h))
        // An English name already in its own field stays as typed
        assertEquals("八海山ロープウェー" to "Mt Hakkai Ropeway", NameGap.fill(MissingName.JAPANESE, "Hakkaisan", "Mt Hakkai Ropeway", h))
    }

    @Test fun addingEnglishChangesOnlyEnglish() {
        val h = hit("八海山ロープウェー", ja = "八海山ロープウェー", en = "Hakkaisan Ropeway")
        assertEquals("八海山ロープウェー山麓駅" to "Hakkaisan Ropeway", NameGap.fill(MissingName.ENGLISH, "八海山ロープウェー山麓駅", "", h))
    }

    @Test fun aResultWithoutThatNameFillsNothing() {
        assertNull(NameGap.fill(MissingName.ENGLISH, "八海山", "", hit("八海山")))
        assertNull(NameGap.fill(MissingName.JAPANESE, "Hakkaisan", "", hit("Hakkaisan")))
        // Its plain name counts when written in that script
        assertEquals("八海山" to "Hakkaisan", NameGap.fill(MissingName.JAPANESE, "Hakkaisan", "", hit("八海山")))
    }

    @Test fun `the search leaves out a part in brackets`() {
        assertEquals("八海神社", NameGap.searchable("八海神社 (八海山ロープウェー)"))
        assertEquals("長谷寺", NameGap.searchable("長谷寺（鎌倉）"))
        assertEquals("Tokyo Station", NameGap.searchable("Tokyo Station"))
        assertEquals("(only)", NameGap.searchable("(only)"))
    }
}
