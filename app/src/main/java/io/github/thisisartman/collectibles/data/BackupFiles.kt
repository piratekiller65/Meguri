package io.github.thisisartman.collectibles.data

import io.github.thisisartman.collectibles.photo.PhotoNames
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream

/** A backup zip opened into a folder, kept apart from Android so it can be tested (#263). */
internal object BackupZip {
    const val MAX_DB_BYTES = 256L * 1024 * 1024
    const val MAX_PHOTO_BYTES = 64L * 1024 * 1024
    /** A6: a whole backup unzipped, its number of files, and backup.json (a few hundred bytes today). */
    const val MAX_TOTAL_BYTES = 8L * 1024 * 1024 * 1024
    const val MAX_ENTRIES = 50_000
    const val MAX_JSON_BYTES = 64L * 1024
    /** Free space left on the phone after a backup is unzipped. */
    const val FREE_MARGIN = 200L * 1024 * 1024
    private val CREATED_MS = Regex("\"created_ms\":(\\d+)")

    /** The budget for unzipping into [dir]: the fixed limits, or the phone's free space less a margin when that is less. */
    fun budget(dir: File): SafeFiles.Budget {
        val free = dir.usableSpace - FREE_MARGIN
        return SafeFiles.Budget(minOf(MAX_TOTAL_BYTES, free), MAX_ENTRIES, spaceBound = free < MAX_TOTAL_BYTES)
    }

    /**
     * Unzips the backup in [input] into [dir]: its database, and with [photos] its pictures (#66) and their originals
     * (#208) under `photos/` and `originals/`. Without [photos] (checking a backup Meguri has just written, #263) each
     * picture is only read through and sized, so the check needs room for the database alone. Returns backup.json's
     * created_ms, or null. Throws [SafeFiles.TooBig], [SafeFiles.NoSpace] or the zip's own errors.
     */
    fun unpack(input: InputStream, dir: File, budget: SafeFiles.Budget, photos: Boolean): Long? {
        var createdMs: Long? = null
        val dbFile = File(dir, CollectiblesDb.NAME)
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                budget.entry()
                val picture = PhotoNames.parseBackup(entry.name)
                when {
                    entry.name == CollectiblesDb.NAME -> dbFile.outputStream().use { budget.copy(zip, it, MAX_DB_BYTES) }
                    // The name is a photo id only
                    picture != null && photos -> {
                        val (id, original) = picture
                        val dirP = File(dir, if (original) "originals" else "photos").apply { mkdirs() }
                        File(dirP, id).outputStream().use { budget.copy(zip, it, MAX_PHOTO_BYTES) }
                    }
                    picture != null -> budget.skip(zip, MAX_PHOTO_BYTES)
                    entry.name == "backup.json" -> createdMs = CREATED_MS.find(SafeFiles.readCapped(zip, MAX_JSON_BYTES).toString(Charsets.UTF_8))?.groupValues?.get(1)?.toLongOrNull()
                }
                entry = zip.nextEntry
            }
        }
        return createdMs
    }
}

/**
 * #263 (review C3): a backup file is unzipped into `restore-<id>` while it is checked, and its confirm dialog discards
 * it. Leaving Settings meanwhile lost the dialog and left the whole backup behind. At start, any over an hour old go.
 */
internal object StaleRestores {
    private const val MAX_AGE_MS = 60 * 60_000L

    /** Deletes the unzipped backups in [dir] older than an hour at [now]; returns how many went. */
    fun clear(dir: File, now: Long): Int =
        (dir.listFiles() ?: emptyArray())
            .filter { it.isDirectory && it.name.startsWith("restore-") && now - it.lastModified() > MAX_AGE_MS }
            .count { it.deleteRecursively() }
}

/**
 * #263 (review C5): the one-file (Google Drive) weekly backup writes over the only copy, as Android's file picker
 * gives no way to swap a new file in. The checked backup is moved to [keep] in Meguri's own storage first and stays
 * there until a write reads back whole, so a write that is cut off never leaves no good copy anywhere; the next run
 * writes it again.
 */
internal object OneFileWrite {
    enum class Result { GOOD, BAD, NO_ACCESS }

    /**
     * Writes [checked] (a backup of [finds] finds, already checked) through [write], twice at most, and reads it
     * back with [readBack] (its finds, or null when broken). [write] returns false when there is no access to the
     * file any more. [checked] may be [keep] itself: the next run's retry. Inline, so the two can suspend.
     */
    inline fun write(checked: File, keep: File, finds: Int, write: (File) -> Boolean, readBack: () -> Int?): Result {
        if (checked.absoluteFile != keep.absoluteFile) {
            keep.parentFile?.mkdirs()
            // The same storage on a phone, so a move; a copy where it isn't
            if (!checked.renameTo(keep)) { checked.copyTo(keep, overwrite = true); checked.delete() }
        }
        repeat(2) {
            val wrote = try {
                if (!write(keep)) return Result.NO_ACCESS
                true
            } catch (e: IOException) {
                false
            }
            if (wrote && readBack() == finds) {
                keep.delete()
                return Result.GOOD
            }
        }
        return Result.BAD
    }
}
