package io.github.thisisartman.collectibles.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** A place found on OpenStreetMap: name, address, position and its OSM page (ODbL: credit OpenStreetMap contributors). */
data class PlaceHit(
    val name: String,
    val address: String?,
    val lat: Double,
    val lng: Double,
    val osmUrl: String?,
    // The place's own Japanese and English names on OpenStreetMap, to fill in a new item (owner, 2026-11-07)
    val nameJa: String? = null,
    val nameEn: String? = null,
)

/**
 * Looks a place up on OpenStreetMap (owner, 2026-11-07: when adding a location, pull the place from Maps or OSM).
 * Online, one request per search, as Nominatim's usage policy asks (an app name in the User-Agent, no bulk use).
 * Results near [nearLat]/[nearLng] come first. [search] returns an empty list offline or on any error; [lookup] also
 * says when the phone couldn't reach the server.
 */
object PlaceLookup {
    private const val ENDPOINT = "https://nominatim.openstreetmap.org/search"

    /** What a search found, and whether it failed for want of a connection rather than finding nothing (#281). */
    data class Result(val hits: List<PlaceHit>, val offline: Boolean = false)

    suspend fun search(query: String, nearLat: Double?, nearLng: Double?, japanese: Boolean): List<PlaceHit> =
        lookup(query, nearLat, nearLng, japanese).hits

    suspend fun lookup(query: String, nearLat: Double?, nearLng: Double?, japanese: Boolean): Result = withContext(Dispatchers.IO) {
        try {
            Result(request(query, nearLat, nearLng, japanese))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result(emptyList(), offline = isOffline(e))
        }
    }

    /** No network, or no answer from it: offline, as against a server error or an answer that couldn't be read (#281). */
    internal fun isOffline(e: Throwable): Boolean =
        e is java.net.UnknownHostException || e is java.net.ConnectException || e is java.net.SocketTimeoutException || e is java.net.NoRouteToHostException

    private fun request(query: String, nearLat: Double?, nearLng: Double?, japanese: Boolean): List<PlaceHit> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val near = if (nearLat != null && nearLng != null) viewbox(nearLat, nearLng) else ""
        val url = URL("$ENDPOINT?q=$q&format=jsonv2&limit=8&countrycodes=jp&addressdetails=0&namedetails=1$near")
        val c = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000; readTimeout = 8_000
            setRequestProperty("User-Agent", UserAgent.value)
            setRequestProperty("Accept-Language", if (japanese) "ja,en" else "en,ja")
        }
        return c.inputStream.bufferedReader().use { r -> parse(r.readText()) }
    }

    /**
     * The area that ranks nearby places first: about 50 km around the position rounded to about 1 km (B1), so the
     * box's centre is not your exact position.
     */
    internal fun viewbox(lat: Double, lng: Double): String {
        val la = io.github.thisisartman.collectibles.location.coarse(lat)
        val ln = io.github.thisisartman.collectibles.location.coarse(lng)
        val d = 0.5
        return String.format(java.util.Locale.US, "&viewbox=%.2f,%.2f,%.2f,%.2f", ln - d, la + d, ln + d, la - d)
    }

    internal fun parse(json: String): List<PlaceHit> {
        val a = JSONArray(json)
        return (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val display = o.optString("display_name")
            val name = o.optString("name").ifBlank { display.substringBefore(",") }
            val type = o.optString("osm_type"); val id = o.optLong("osm_id")
            PlaceHit(
                name = name,
                // OSM's display name starts with the place's own name: kept, the page read "Okutadami Dam" then
                // "Okutadami Dam, Uonuma…" (trial 0.8.2, F25.6)
                address = display.removePrefix(name).trimStart(',', ' ', '、').ifBlank { null },
                lat = o.getString("lat").toDouble(),
                lng = o.getString("lon").toDouble(),
                osmUrl = if (type.isNotBlank() && id != 0L) "https://www.openstreetmap.org/$type/$id" else null,
                nameJa = o.optJSONObject("namedetails")?.let { d -> d.optString("name:ja").ifBlank { d.optString("name").takeIf { n -> n.any { it.code >= 0x3000 } } } }?.ifBlank { null },
                nameEn = o.optJSONObject("namedetails")?.optString("name:en")?.ifBlank { null },
            )
        }
    }
}
