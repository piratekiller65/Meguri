package io.github.thisisartman.collectibles.mockup

import io.github.thisisartman.collectibles.data.UserAgent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A name found for a place: where it came from, and whether it was matched by name alone (no saved position). */
internal data class NameHit(val name: String, val source: String, val byNameOnly: Boolean)

/** What a lookup came back with; [offline] when neither source could be reached. */
internal data class NameResult(val hit: NameHit?, val offline: Boolean = false)

/**
 * Owner, 2026-12-02: names for places that have one only. OpenStreetMap first (skipping bus stops and the like), then
 * Wikidata, the database behind Wikipedia: free to use and to keep. On 39 real places Wikidata named 25 that
 * OpenStreetMap could not. A station keeps its "Station" / 駅 (OpenStreetMap calls 長谷駅 just "Hase").
 */
internal object NameSources {
    private fun bracket(name: String) = Regex("[(（]([^)）]*)[)）]").find(name)?.groupValues?.get(1)?.trim()
    fun core(name: String) = name.replace(Regex("\\s*[(（][^)）]*[)）]"), "").trim().ifBlank { name }

    /** The station word, in the language the name was missing in. */
    fun keepStation(have: String, found: String, wantEnglish: Boolean): String {
        val station = core(have).endsWith("駅") || core(have).endsWith("Station", ignoreCase = true)
        if (!station) return found
        return if (wantEnglish) (if (found.endsWith("Station", ignoreCase = true) || found.endsWith("Sta.")) found else "$found Station")
        else (if (found.endsWith("駅")) found else found + "駅")
    }

    suspend fun lookup(have: String, lat: Double?, lng: Double?, wantEnglish: Boolean): NameResult = withContext(Dispatchers.IO) {
        var reached = false
        val osm = runCatching { osm(have, lat, lng, wantEnglish).also { reached = true } }.getOrNull()
        if (osm != null) return@withContext NameResult(NameHit(keepStation(have, osm, wantEnglish), "OpenStreetMap", false))
        val wd = runCatching { wikidata(have, lat, lng, wantEnglish).also { reached = true } }.getOrNull()
        if (wd != null) return@withContext NameResult(wd.copy(name = keepStation(have, wd.name, wantEnglish)))
        NameResult(null, offline = !reached)
    }

    private fun read(url: String): String {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000; readTimeout = 8_000
            setRequestProperty("User-Agent", UserAgent.value)
        }
        if (c.responseCode == 429) { Thread.sleep(3_000); return read(url) }
        return c.inputStream.bufferedReader().use { it.readText() }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun osm(have: String, lat: Double?, lng: Double?, wantEnglish: Boolean): String? {
        val near = if (lat != null && lng != null) String.format(java.util.Locale.US, "&viewbox=%.2f,%.2f,%.2f,%.2f", lng - 0.5, lat + 0.5, lng + 0.5, lat - 0.5) else ""
        val a = JSONArray(read("https://nominatim.openstreetmap.org/search?q=${enc(core(have))}&format=jsonv2&limit=8&countrycodes=jp&namedetails=1$near"))
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            // A bus stop or road named after the station is not the station
            if (o.optString("category") in setOf("highway", "amenity") && o.optString("type") in setOf("bus_stop", "platform", "parking")) continue
            // With a saved position, only something near it (OpenStreetMap ranks nearby first but still returns far ones:
            // "Hakusan Shrine" came back as 小泊白山神社, another Hakusan shrine)
            if (lat != null && lng != null && km(lat, lng, o.optString("lat").toDoubleOrNull() ?: continue, o.optString("lon").toDoubleOrNull() ?: continue) > 5) continue
            val d = o.optJSONObject("namedetails") ?: continue
            val n = if (wantEnglish) d.optString("name:en") else d.optString("name:ja").ifBlank { d.optString("name").takeIf { s -> s.any { it.code >= 0x3000 } } ?: "" }
            if (n.isNotBlank()) return n
        }
        return null
    }

    private fun km(a: Double, b: Double, c: Double, d: Double): Double {
        val p = Math.PI / 180
        val x = sin((c - a) * p / 2).let { it * it } + cos(a * p) * cos(c * p) * sin((d - b) * p / 2).let { it * it }
        return 12742 * asin(sqrt(x))
    }

    private fun wikidata(have: String, lat: Double?, lng: Double?, wantEnglish: Boolean): NameHit? {
        val haveLang = if (wantEnglish) "ja" else "en"
        val want = if (wantEnglish) "en" else "ja"
        val q = core(have)
        val search = JSONObject(read("https://www.wikidata.org/w/api.php?action=wbsearchentities&format=json&type=item&limit=7&language=$haveLang&uselang=$haveLang&search=${enc(q)}"))
        val ids = search.optJSONArray("search")?.let { s -> (0 until s.length()).map { s.getJSONObject(it).getString("id") } }.orEmpty()
        if (ids.isEmpty()) return null
        Thread.sleep(500)
        val ents = JSONObject(read("https://www.wikidata.org/w/api.php?action=wbgetentities&format=json&props=labels%7Cclaims&languages=ja%7Cen&ids=${ids.joinToString("%7C")}")).getJSONObject("entities")
        fun label(e: JSONObject, l: String) = e.optJSONObject("labels")?.optJSONObject(l)?.optString("value")?.ifBlank { null }
        // Near the place, when it has a saved position
        if (lat != null && lng != null) {
            return ids.mapNotNull { id ->
                val e = ents.optJSONObject(id) ?: return@mapNotNull null
                val v = e.optJSONObject("claims")?.optJSONArray("P625")?.optJSONObject(0)?.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.optJSONObject("value") ?: return@mapNotNull null
                val dist = km(lat, lng, v.getDouble("latitude"), v.getDouble("longitude"))
                label(e, want)?.takeIf { dist <= 5 }?.let { it to dist }
            }.minByOrNull { it.second }?.let { NameHit(it.first, "Wikidata", false) }
        }
        // No position: the same name exactly, and for a station with its line in brackets, a station on that line
        // The operator counts too: 三田駅 (都営三田線) is on 都営地下鉄三田線, and Sanda Station in Hyogo is on 神戸電鉄三田線
        val raw = bracket(have)?.trim()
        val operator = listOf("都営", "東京メトロ", "京成", "京急", "東武", "西武", "小田急", "京王", "東急", "相鉄").firstOrNull { raw?.startsWith(it) == true }
        val line = raw?.removePrefix(operator ?: "")?.removePrefix("JR")?.trim()?.takeIf { it.endsWith("線") }
        for (id in ids) {
            val e = ents.optJSONObject(id) ?: continue
            if (label(e, haveLang) != q) continue
            val name = label(e, want) ?: continue
            if (line != null) {
                val lineIds = e.optJSONObject("claims")?.optJSONArray("P81")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.optJSONObject("value")?.optString("id") } }.orEmpty()
                if (lineIds.isEmpty()) continue
                Thread.sleep(500)
                val lines = JSONObject(read("https://www.wikidata.org/w/api.php?action=wbgetentities&format=json&props=labels&languages=ja&ids=${lineIds.joinToString("%7C")}")).getJSONObject("entities")
                val onLine = lineIds.any { lid ->
                    val l = lines.optJSONObject(lid)?.let { label(it, "ja") } ?: return@any false
                    l.contains(line) && (operator == null || l.contains(operator))
                }
                if (!onLine) continue
            }
            return NameHit(name, "Wikidata", byNameOnly = true)
        }
        return null
    }
}
