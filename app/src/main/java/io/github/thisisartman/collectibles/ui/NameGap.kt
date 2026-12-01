package io.github.thisisartman.collectibles.ui

import io.github.thisisartman.collectibles.data.Item
import io.github.thisisartman.collectibles.data.PlaceHit

/** The name a thing is missing (#297): its Japanese name, or its English one. */
enum class MissingName { JAPANESE, ENGLISH }

/**
 * A thing with only an English or only a Japanese name (#297, owner 2026-11-30): its page offers the other one from
 * OpenStreetMap. The Japanese name is required, so a thing added with an English name keeps that in [Item.nameJa]
 * with no [Item.nameRomaji]. Pure, for tests.
 */
object NameGap {
    /** Kana or kanji (the same test the place search uses for a hit's own name). */
    fun hasJapanese(s: String): Boolean = s.any { it.code >= 0x3000 }

    /** Which name is missing, or null when it has both (or neither, which the edit sheet does not allow). */
    fun missing(item: Item): MissingName? {
        val ja = item.nameJa.trim()
        val en = item.nameRomaji?.trim().orEmpty()
        return when {
            ja.isEmpty() -> null
            hasJapanese(ja) -> if (en.isEmpty()) MissingName.ENGLISH else null
            hasJapanese(en) -> null
            else -> MissingName.JAPANESE
        }
    }

    /**
     * What the search starts from: the name it has, without any part in brackets. OpenStreetMap finds nothing for
     * "八海神社 (八海山ロープウェー)" but finds "八海神社" (checked on the Poco, 2026-12-01).
     */
    fun query(item: Item): String = searchable(item.nameRomaji?.trim()?.takeIf { it.isNotEmpty() } ?: item.nameJa.trim())

    /** [name] without bracketed parts, (…) or （…）, and the spaces they leave; the whole name if nothing would be left. */
    fun searchable(name: String): String {
        val cut = name.replace(Regex("\\s*[(（][^)）]*[)）]\\s*"), " ").trim().replace(Regex("\\s{2,}"), " ")
        return cut.ifEmpty { name.trim() }
    }

    /** A result's name in the missing language: its own Japanese or English name on OpenStreetMap, else its name when written in that script. */
    fun nameFrom(hit: PlaceHit, missing: MissingName): String? = when (missing) {
        MissingName.JAPANESE -> hit.nameJa ?: hit.name.takeIf { hasJapanese(it) }
        MissingName.ENGLISH -> hit.nameEn ?: hit.name.takeIf { it.isNotBlank() && !hasJapanese(it) }
    }?.trim()?.takeIf { it.isNotEmpty() }

    /**
     * The two name fields after picking [hit]: only the missing one changes. A Japanese name goes in the Japanese
     * field, and the English name that stood there moves to the English field when that is empty, so it is kept.
     * Null when the result has no name in that language.
     */
    fun fill(missing: MissingName, nameJa: String, nameEn: String, hit: PlaceHit): Pair<String, String>? {
        val name = nameFrom(hit, missing) ?: return null
        return when (missing) {
            MissingName.JAPANESE -> name to nameEn.ifBlank { nameJa.takeIf { !hasJapanese(it) }.orEmpty() }
            MissingName.ENGLISH -> nameJa to name
        }
    }
}
