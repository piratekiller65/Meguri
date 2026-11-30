package io.github.thisisartman.collectibles.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** #295: the edit screen's Filter choice on a photo, in the database (schema v8) and in a backup's photo list. */
class PhotoFilterSchemaTest {
    @Test fun v8AddsOneNullableColumnToPhotos() {
        assertEquals("ALTER TABLE `photo` ADD COLUMN `cleaned` INTEGER", CollectiblesDb.SQL_7_8)
        // No NOT NULL and no default: every older photo has no choice yet, and opens as it was cut
        assertTrue("NOT NULL" !in CollectiblesDb.SQL_7_8 && "DEFAULT" !in CollectiblesDb.SQL_7_8)
        assertEquals(7 to 8, CollectiblesDb.MIGRATION_7_8.startVersion to CollectiblesDb.MIGRATION_7_8.endVersion)
    }

    @Test fun theExportedV8SchemaHasTheColumnAsTheMigrationAddsIt() {
        val f = File("schemas/io.github.thisisartman.collectibles.data.CollectiblesDb/8.json")
        org.junit.Assume.assumeTrue("schema not exported yet", f.isFile)
        val photo = f.readText().substringAfter("\"tableName\": \"photo\"").substringBefore("\"tableName\"")
        assertTrue(photo.contains("`cleaned` INTEGER,") || photo.contains("`cleaned` INTEGER)"))
        val field = photo.substringAfter("\"columnName\": \"cleaned\"").substringBefore("}")
        assertTrue(field.contains("\"affinity\": \"INTEGER\""))
        assertTrue("nullable", !field.contains("\"notNull\": true"))
        val v7 = File("schemas/io.github.thisisartman.collectibles.data.CollectiblesDb/7.json").readText()
        assertTrue("`cleaned`" !in v7)
    }

    @Test fun theBackupsPhotoListCarriesTheFilter() {
        val p = Photo(id = "p1", acquisitionId = "f1", contentUri = "app:photos/p1.webp", createdAt = 1, cleaned = false)
        val t = CatalogAndBackup.photosCsv(listOf(p, p.copy(id = "p2", cleaned = true), p.copy(id = "p3", cleaned = null)))
            .trimEnd('\n').split("\n").map { Csv.parse(it).single() }
        val col = t[0].indexOf("cleaned")
        assertTrue(col >= 0)
        assertEquals("false", t[1][col])
        assertEquals("true", t[2][col])
        assertEquals("", t[3][col])
    }
}
