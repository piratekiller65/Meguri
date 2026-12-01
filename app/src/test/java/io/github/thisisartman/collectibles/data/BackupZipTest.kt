package io.github.thisisartman.collectibles.data

import io.github.thisisartman.collectibles.photo.PhotoNames
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * #263 (review C4): checking a backup Meguri has just written must not need room for every photo unzipped, and a
 * phone short of space must hear that, not that its backup is damaged.
 */
class BackupZipTest {
    private val dir: File = Files.createTempDirectory("backup-zip").toFile()

    @After fun clean() { dir.deleteRecursively() }

    /** A "with photos" backup: the database, two pictures of [photoBytes] each, and backup.json. */
    private fun zip(photoBytes: Int = 4_000): ByteArray = ByteArrayOutputStream().also { bytes ->
        ZipOutputStream(bytes).use { z ->
            z.putNextEntry(ZipEntry(CollectiblesDb.NAME)); z.write(ByteArray(500) { 1 }); z.closeEntry()
            // Pictures barely compress: random bytes keep the zip about as big as what it holds
            val random = java.util.Random(1)
            z.putNextEntry(ZipEntry(PhotoNames.backupPhoto("p1"))); z.write(ByteArray(photoBytes).also(random::nextBytes)); z.closeEntry()
            z.putNextEntry(ZipEntry(PhotoNames.backupOriginal("p1"))); z.write(ByteArray(photoBytes).also(random::nextBytes)); z.closeEntry()
            z.putNextEntry(ZipEntry("backup.json")); z.write("""{"created_ms":1780000000000}""".toByteArray()); z.closeEntry()
        }
    }.toByteArray()

    @Test fun checkingOnlyWritesTheDatabaseAndSizesThePhotos() {
        // Room for the database but nowhere near the photos: a phone with little space checking its own new backup
        val budget = SafeFiles.Budget(1_000, 10, spaceBound = true)
        val created = BackupZip.unpack(zip().inputStream(), dir, budget, photos = false)
        assertEquals(1_780_000_000_000L, created)
        assertEquals(500L, File(dir, CollectiblesDb.NAME).length())
        assertFalse(File(dir, "photos").exists())
        assertFalse(File(dir, "originals").exists())
        assertEquals(4, budget.entries)
    }

    @Test fun aRestoreStillUnpacksThePhotos() {
        BackupZip.unpack(zip().inputStream(), dir, SafeFiles.Budget(100_000, 10), photos = true)
        assertEquals(4_000L, File(dir, "photos/p1").length())
        assertEquals(4_000L, File(dir, "originals/p1").length())
    }

    @Test fun shortOfSpaceIsNotDamaged() {
        // The space left on the phone runs out partway through the photos
        try {
            BackupZip.unpack(zip().inputStream(), dir, SafeFiles.Budget(3_000, 10, spaceBound = true), photos = true)
            fail()
        } catch (e: SafeFiles.NoSpace) {
        }
    }

    @Test fun overTheFixedLimitIsStillTooBig() {
        try {
            BackupZip.unpack(zip().inputStream(), dir, SafeFiles.Budget(3_000, 10, spaceBound = false), photos = true)
            fail()
        } catch (e: SafeFiles.NoSpace) {
            fail("not a space problem")
        } catch (e: SafeFiles.TooBig) {
        }
    }

    @Test fun aCutOffPhotoIsCaughtWhenOnlyChecking() {
        val whole = zip()
        // The end of the file is missing, as after a write that was cut off
        try {
            BackupZip.unpack(whole.copyOf(whole.size * 6 / 10).inputStream(), dir, SafeFiles.Budget(100_000, 10), photos = false)
            fail()
        } catch (e: java.io.IOException) {
            assertTrue(e !is SafeFiles.NoSpace)
        }
    }
}
