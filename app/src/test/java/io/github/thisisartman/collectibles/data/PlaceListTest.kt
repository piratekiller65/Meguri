package io.github.thisisartman.collectibles.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** #326: reading a place list file, its mistakes by spreadsheet row, the template and an export. Invented places only. */
class PlaceListTest {
    private val header = "list,name,name_en,lat,lng,prefecture,town,notes,link\n"

    @Test fun aFilledTemplateReadsItsRows() {
        val r = PlaceList.read(header + "Covers,Park A,,37.1,139.2,Niigata,Sanjo,North gate,https://example.com\nCovers,Park B,Park B,,,Niigata,Sanjo,,\n")
        assertEquals(listOf("Park A", "Park B"), r.rows.map { it.name })
        assertEquals(37.1, r.rows[0].lat!!, 0.0)
        assertNull(r.rows[1].lat)
        assertEquals(listOf(2, 3), r.rows.map { it.row })
        assertTrue(r.skipped.isEmpty())
    }

    @Test fun mistakesAreToldBySpreadsheetRowAndTheRestIsRead() {
        val text = header +
            "Covers,Park A,,37.1,139.2,,,,\n" + // row 2: fine
            "\n" + // row 3: blank, not a mistake
            ",Park B,,,,,,,\n" + // row 4: no list
            "Covers,,,,,,,,\n" + // row 5: no name
            "Covers,Park C,,95,139,,,,\n" + // row 6: latitude out of range
            "Covers,Park D,,37.1,,,,,\n" + // row 7: half a position
            "Covers,Park A,,37.1,139.2,,,,\n" // row 8: the same entry again
        val r = PlaceList.read(text)
        assertEquals(listOf("Park A"), r.rows.map { it.name })
        assertEquals(
            listOf(4 to PlaceList.Problem.NO_LIST, 5 to PlaceList.Problem.NO_NAME, 6 to PlaceList.Problem.BAD_POSITION,
                7 to PlaceList.Problem.BAD_POSITION, 8 to PlaceList.Problem.REPEATED),
            r.skipped.map { it.row to it.problem },
        )
    }

    @Test fun aFileWithoutTheListOrNameColumnReadsNothing() {
        val r = PlaceList.read("title,lat,lng\nPark,1,2\n")
        assertEquals(listOf("list", "name"), r.missingColumns)
        assertTrue(r.rows.isEmpty())
    }

    @Test fun columnsMayComeInAnyOrderAndCaseWithExtrasIgnored() {
        val r = PlaceList.read("Name,EXTRA,List\nPark A,x,Covers\n")
        assertEquals("Covers", r.rows.single().list)
        assertEquals("Park A", r.rows.single().name)
    }

    @Test fun theSamePlaceInTwoListsOrTwoTownsIsTwoEntries() {
        val a = PlaceList.keyOf("Covers", "Station", "Niigata", "Sanjo")
        assertTrue(a != PlaceList.keyOf("Rally", "Station", "Niigata", "Sanjo"))
        assertTrue(a != PlaceList.keyOf("Covers", "Station", "Niigata", "Tsubame"))
        assertTrue(PlaceList.isListKey(a))
        assertTrue(!PlaceList.isListKey("EKI_STAMP:浦佐駅"))
    }

    @Test fun shiftJisFromJapaneseExcelIsReadAsWellAsUtf8() {
        val text = header + "マンホール,公園,,,,新潟県,三条市,,\n"
        assertEquals("公園", PlaceList.read(PlaceList.decode(text.toByteArray(charset("windows-31j")))).rows.single().name)
        assertEquals("公園", PlaceList.read(PlaceList.decode(("﻿" + text).toByteArray())).rows.single().name)
    }

    @Test fun fullWidthNumbersAreRead() {
        val r = PlaceList.read(header + "Covers,Park,,３７．１,１３９．２,,,,\n")
        assertEquals(37.1, r.rows.single().lat!!, 1e-9)
    }

    @Test fun theTemplateReadsBackAsOneRow() {
        val r = PlaceList.read(PlaceList.template())
        assertEquals(PlaceList.COLUMNS, Csv.parse(PlaceList.template()).first())
        assertEquals(1, r.rows.size)
        assertTrue(r.skipped.isEmpty())
    }

    private fun merge(text: String, existing: List<Item>, now: Long = 100): PlaceList.Merge {
        var n = 0
        return PlaceList.merge(PlaceList.read(text).rows, existing.associateBy { it.catalogKey!! }, { "cat-$it" }, now) { "new-${n++}" }
    }

    @Test fun aFirstImportAddsEachEntryToItsListsCategory() {
        val m = merge(header + "Covers,Park A,,37.1,139.2,Niigata,Sanjo,,\nRally,Station,,,,Niigata,,,\n", emptyList())
        assertEquals(2 to 0, m.added to m.updated)
        assertEquals(listOf("cat-Covers", "cat-Rally"), m.toWrite.map { it.customTypeId })
        assertTrue(m.toWrite.all { it.type == ItemType.CUSTOM && it.origin == Origin.CSV_IMPORT })
        assertEquals("Sanjo", m.toWrite[0].municipality)
    }

    @Test fun importingAgainUpdatesInsteadOfDuplicatingAndLeavesYourEditsAlone() {
        val first = merge(header + "Covers,Park A,,37.1,139.2,,,old note,\nCovers,Park B,,,,,,,\nCovers,Park C,,,,,,,\n", emptyList()).toWrite
        // Park B you edited; Park C you collected and gave a cover, in a category you renamed
        val here = listOf(first[0], first[1].copy(editedAt = 50, notes = "mine"), first[2].copy(coverPhotoId = "p", customTypeId = "renamed"))
        val again = merge(header + "Covers,Park A,,37.1,139.2,,,new note,\nCovers,Park B,,,,,,their note,\nCovers,Park C,,,,,,,\n", here, now = 200)
        assertEquals(listOf(0, 1, 2), listOf(again.added, again.updated, again.unchanged))
        val a = again.toWrite.single()
        assertEquals(first[0].id to "new note", a.id to a.notes)
        // Nothing new for Park B or C: the edit and the cover stay as they are
        val same = merge(header + "Covers,Park C,,1,2,,,,\n", here)
        assertEquals("renamed" to "p", same.toWrite.single().customTypeId to same.toWrite.single().coverPhotoId)
    }

    @Test fun theSameFileTwiceChangesNothing() {
        val text = header + "Covers,Park A,,37.1,139.2,Niigata,Sanjo,note,https://example.com\n"
        val first = merge(text, emptyList()).toWrite
        val again = merge(text, first, now = 999)
        assertTrue(again.toWrite.isEmpty())
        assertEquals(1, again.unchanged)
    }

    @Test fun anExportReadsBackAsTheSameEntries() {
        fun item(id: String, name: String, lat: Double?) = Item(
            id = id, type = ItemType.CUSTOM, nameJa = name, nameRomaji = null, prefecture = "Niigata", municipality = "Sanjo",
            lat = lat, lng = lat?.let { 139.0 }, notes = "a, \"quoted\" note", origin = Origin.USER, createdAt = 1, updatedAt = 1,
        )
        val r = PlaceList.read(PlaceList.export("Covers", listOf(item("1", "Park B", null), item("2", "Park A", 37.0))))
        assertEquals(listOf("Park A", "Park B"), r.rows.map { it.name })
        assertEquals("a, \"quoted\" note", r.rows[0].notes)
        assertEquals(setOf("Covers"), r.rows.map { it.list }.toSet())
    }
}
