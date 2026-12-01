package io.github.thisisartman.collectibles.data

import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

/**
 * #263 (review C5): the one-file (Google Drive) weekly backup writes over the only copy. A write that is cut off
 * must leave the checked backup in Meguri's own storage, to be written again on the next run.
 */
class OneFileWriteTest {
    private val dir: File = Files.createTempDirectory("one-file").toFile()
    private val good = ByteArray(10_000) { (it % 251).toByte() }
    private val keep = File(dir, "kept.zip")
    /** The one backup file, as the provider holds it. */
    private var target = ByteArray(0)

    @After fun clean() { dir.deleteRecursively() }

    private fun checked() = File(dir, "weekly-${System.nanoTime()}.zip").apply { writeBytes(good) }

    /** Reads the target back: its finds when it is whole, null when it is broken. */
    private fun readBack(): Int? = if (target.contentEquals(good)) 42 else null

    @Test fun aCutOffWriteKeepsTheCheckedBackup() {
        var tries = 0
        val result = OneFileWrite.write(checked(), keep, finds = 42, write = { f ->
            tries++
            // The network drops halfway through Drive's copy
            target = f.readBytes().copyOf(4_000)
            throw IOException("connection reset")
        }, readBack = ::readBack)
        assertEquals(OneFileWrite.Result.BAD, result)
        assertEquals(2, tries)
        assertTrue(keep.isFile)
        assertArrayEquals(good, keep.readBytes())
    }

    @Test fun aWriteThatDoesNotReadBackKeepsTheCheckedBackup() {
        val result = OneFileWrite.write(checked(), keep, finds = 42, write = { f -> target = f.readBytes().copyOf(100); true }, readBack = ::readBack)
        assertEquals(OneFileWrite.Result.BAD, result)
        assertArrayEquals(good, keep.readBytes())
    }

    @Test fun theNextRunWritesTheKeptBackupAndLetsItGo() {
        OneFileWrite.write(checked(), keep, finds = 42, write = { throw IOException("cut off") }, readBack = ::readBack)
        assertTrue(keep.isFile)
        // Next week: the kept copy is written first, and reads back whole
        val result = OneFileWrite.write(keep, keep, finds = 42, write = { f -> target = f.readBytes(); true }, readBack = ::readBack)
        assertEquals(OneFileWrite.Result.GOOD, result)
        assertArrayEquals(good, target)
        assertFalse(keep.exists())
    }

    @Test fun aGoodWriteLeavesNothingBehind() {
        val tmp = checked()
        val result = OneFileWrite.write(tmp, keep, finds = 42, write = { f -> target = f.readBytes(); true }, readBack = ::readBack)
        assertEquals(OneFileWrite.Result.GOOD, result)
        assertFalse(keep.exists())
        assertFalse(tmp.exists())
    }

    @Test fun noAccessIsSaidAtOnceAndTheBackupIsKept() {
        val result = OneFileWrite.write(checked(), keep, finds = 42, write = { false }, readBack = ::readBack)
        assertEquals(OneFileWrite.Result.NO_ACCESS, result)
        assertTrue(keep.isFile)
    }
}
