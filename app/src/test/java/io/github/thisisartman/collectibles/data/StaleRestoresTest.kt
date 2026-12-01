package io.github.thisisartman.collectibles.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * #263 (review C3): leaving Settings while a backup file is checked left the whole unzipped backup in Meguri's
 * storage, as nothing came back to discard it. At start, an unzipped backup over an hour old goes.
 */
class StaleRestoresTest {
    private val dir: File = Files.createTempDirectory("no-backup").toFile()
    private val now = 1_780_000_000_000L
    private val hour = 3_600_000L

    @After fun clean() { dir.deleteRecursively() }

    private fun unzipped(name: String, ageMs: Long): File = File(dir, name).apply {
        File(this, "photos").mkdirs()
        File(this, "photos/p1").writeBytes(ByteArray(1_000))
        File(this, CollectiblesDb.NAME).writeBytes(ByteArray(100))
        setLastModified(now - ageMs)
    }

    @Test fun anUnzippedBackupLeftBehindGoesAndARecentOneStays() {
        val left = unzipped("restore-0b6f", 3 * hour)
        val checking = unzipped("restore-77aa", 5 * 60_000L)
        val other = File(dir, "export-1.db").apply { writeBytes(ByteArray(10)); setLastModified(now - 3 * hour) }
        assertEquals(1, StaleRestores.clear(dir, now))
        assertFalse(left.exists())
        assertTrue(checking.isDirectory)
        assertTrue(other.isFile)
    }

    @Test fun nothingThereIsFine() {
        assertEquals(0, StaleRestores.clear(File(dir, "missing"), now))
    }
}
