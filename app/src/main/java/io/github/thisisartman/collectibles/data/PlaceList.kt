package io.github.thisisartman.collectibles.data

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/**
 * Your own place lists (#326): a CSV from the template, one category per `list`. Reading the file, telling its mistakes
 * by spreadsheet row, the template itself and a category written back out as a list. No Android here, so it is tested
 * on its own.
 */
object PlaceList {
    /** The template's columns, in its order (#326). */
    val COLUMNS = listOf("list", "name", "name_en", "lat", "lng", "prefecture", "town", "notes", "link")

    /** One entry as read. [row] is its row in the spreadsheet, the header being row 1. */
    data class Row(
        val row: Int, val list: String, val name: String, val nameEn: String?,
        val lat: Double?, val lng: Double?, val prefecture: String?, val town: String?,
        val notes: String?, val link: String?,
    ) {
        /** What a re-import recognises it by: its list, name, prefecture and town. */
        val key: String get() = keyOf(list, name, prefecture, town)
    }

    /** Why a row was left out. */
    enum class Problem { NO_LIST, NO_NAME, BAD_POSITION, REPEATED }

    data class Skipped(val row: Int, val problem: Problem)

    /** A file as read: its entries, the rows left out, and the required columns it lacks (then nothing is read). */
    data class Read(val rows: List<Row>, val skipped: List<Skipped>, val missingColumns: List<String>)

    private const val KEY_PREFIX = "LIST:"

    fun keyOf(list: String, name: String, prefecture: String?, town: String?): String =
        KEY_PREFIX + listOf(list, name, prefecture.orEmpty(), town.orEmpty()).joinToString("|") { it.trim() }

    /** Whether a catalogue key is one of a list's entries. */
    fun isListKey(key: String?): Boolean = key?.startsWith(KEY_PREFIX) == true

    /**
     * The file's text: UTF-8 (with or without a BOM); a file that isn't valid UTF-8 is read as Shift_JIS, as Japanese
     * Excel saves CSV.
     */
    fun decode(bytes: ByteArray): String {
        val utf8 = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            utf8.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            String(bytes, Charset.forName("windows-31j"))
        }
    }

    fun read(text: String): Read {
        val table = Csv.parse(text, keepBlank = true)
        val headerAt = table.indexOfFirst { r -> r.any { it.isNotBlank() } }
        if (headerAt < 0) return Read(emptyList(), emptyList(), listOf("list", "name"))
        val header = table[headerAt].map { it.trim().lowercase() }
        val missing = listOf("list", "name").filter { it !in header }
        if (missing.isNotEmpty()) return Read(emptyList(), emptyList(), missing)
        val rows = mutableListOf<Row>()
        val skipped = mutableListOf<Skipped>()
        val seen = HashSet<String>()
        for (i in headerAt + 1 until table.size) {
            val cells = table[i]
            if (cells.all { it.isBlank() }) continue
            val rowNo = i + 1
            fun v(col: String): String? = header.indexOf(col).takeIf { it >= 0 }?.let { cells.getOrNull(it)?.trim() }?.ifEmpty { null }
            val list = v("list")
            val name = v("name")
            val latText = v("lat")
            val lngText = v("lng")
            val lat = latText?.let { number(it) }
            val lng = lngText?.let { number(it) }
            val problem = when {
                list == null -> Problem.NO_LIST
                name == null -> Problem.NO_NAME
                (latText != null || lngText != null) && !validPosition(lat, lng) -> Problem.BAD_POSITION
                else -> null
            }
            if (problem != null) { skipped += Skipped(rowNo, problem); continue }
            val row = Row(rowNo, list!!, name!!, v("name_en"), lat, lng, v("prefecture"), v("town"), v("notes"), v("link"))
            if (!seen.add(row.key)) { skipped += Skipped(rowNo, Problem.REPEATED); continue }
            rows += row
        }
        return Read(rows, skipped, emptyList())
    }

    /** A number as a spreadsheet writes it; full-width digits too. */
    private fun number(s: String): Double? {
        val ascii = buildString { for (c in s) append(if (c in '０'..'９') '0' + (c - '０') else if (c == '．') '.' else if (c == '－') '-' else c) }
        return ascii.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    private fun validPosition(lat: Double?, lng: Double?): Boolean =
        lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0 && !(lat == 0.0 && lng == 0.0)

    /** What an import writes: the entries new or changed, and how many were added, updated and left alone. */
    data class Merge(val toWrite: List<Item>, val added: Int, val updated: Int, val unchanged: Int)

    /**
     * The entries [rows] make, against those already here by key ([existing]): a new one goes in [categoryOf]'s
     * category, one already here keeps its category, finds, cover and marks, and one you edited is left as you made it.
     */
    fun merge(rows: List<Row>, existing: Map<String, Item>, categoryOf: (String) -> String, now: Long, newId: () -> String): Merge {
        val toWrite = mutableListOf<Item>()
        var added = 0
        var updated = 0
        var unchanged = 0
        for (r in rows) {
            val before = existing[r.key]
            if (before?.editedAt != null) { unchanged++; continue }
            val made = (
                before ?: Item(
                    id = newId(), type = ItemType.CUSTOM, nameJa = r.name, origin = Origin.CSV_IMPORT,
                    createdAt = now, updatedAt = now, customTypeId = categoryOf(r.list),
                )
            ).copy(
                catalogKey = r.key, nameJa = r.name, nameRomaji = r.nameEn, prefecture = r.prefecture, municipality = r.town,
                lat = r.lat, lng = r.lng, notes = r.notes, sourceUrl = r.link, updatedAt = now,
            )
            if (!catalogRowChanges(before, made)) { unchanged++; continue }
            toWrite += made
            if (before == null) added++ else updated++
        }
        return Merge(toWrite, added, updated, unchanged)
    }

    /** The template: the header and one example row (invented). */
    fun template(): String =
        Csv.line(*COLUMNS.toTypedArray()) +
            Csv.line("My manhole covers", "Example Park cover", "Example Park cover", "37.9161", "139.0364", "Niigata", "Niigata City", "Near the north gate", "https://example.com")

    /** A category written out as a list file: [listName] in every row, each item's details in the template's columns. */
    fun export(listName: String, items: List<Item>): String = buildString {
        append(Csv.line(*COLUMNS.toTypedArray()))
        for (i in items.sortedBy { it.nameJa }) {
            append(Csv.line(listName, i.nameJa, i.nameRomaji, i.lat, i.lng, i.prefecture, i.municipality, i.notes, i.sourceUrl))
        }
    }
}
