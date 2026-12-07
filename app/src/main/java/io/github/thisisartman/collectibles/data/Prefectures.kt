package io.github.thisisartman.collectibles.data

/** A prefecture's outline (Natural Earth, public domain; tools/map-pack/make_prefectures.py), for the onboarding (#81). */
data class Prefecture(val code: String, val ja: String, val en: String, val rings: List<List<Pair<Double, Double>>>) {
    /** Whether a point (lat, lng) is inside one of its outlines. */
    fun contains(lat: Double, lng: Double): Boolean = rings.any { inside(it, lng, lat) }

    fun name(japanese: Boolean) = if (japanese) ja else en

    /** The largest outline: the mainland, without outlying islands (for framing the map). */
    fun mainRing(): List<Pair<Double, Double>> = rings.maxByOrNull { area(it) }.orEmpty()

    private fun area(r: List<Pair<Double, Double>>): Double =
        kotlin.math.abs(r.indices.sumOf { i -> val (x1, y1) = r[i]; val (x2, y2) = r[(i + 1) % r.size]; x1 * y2 - x2 * y1 }) / 2

    private fun inside(ring: List<Pair<Double, Double>>, x: Double, y: Double): Boolean {
        var c = false
        var j = ring.size - 1
        for (i in ring.indices) {
            val (xi, yi) = ring[i]
            val (xj, yj) = ring[j]
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) c = !c
            j = i
        }
        return c
    }
}

object Prefectures {
    /** The 47 prefectures in Japan's standard order (JIS X 0401: Hokkaido 01 to Okinawa 47), by Japanese name. */
    val JIS: List<String> = listOf(
        "北海道", "青森県", "岩手県", "宮城県", "秋田県", "山形県", "福島県", "茨城県", "栃木県", "群馬県", "埼玉県", "千葉県",
        "東京都", "神奈川県", "新潟県", "富山県", "石川県", "福井県", "山梨県", "長野県", "岐阜県", "静岡県", "愛知県", "三重県",
        "滋賀県", "京都府", "大阪府", "兵庫県", "奈良県", "和歌山県", "鳥取県", "島根県", "岡山県", "広島県", "山口県", "徳島県",
        "香川県", "愛媛県", "高知県", "福岡県", "佐賀県", "長崎県", "熊本県", "大分県", "宮崎県", "鹿児島県", "沖縄県",
    )
    private val rank = JIS.withIndex().associate { (i, n) -> n to i }

    /**
     * Prefecture names in the standard order, "" (no prefecture) last and any name not in the list just before it
     * (review R3, #324: Rapid check and My book listed them by kanji code points, Saitama, Niigata, Tokyo, Ibaraki).
     */
    val ORDER: Comparator<String> = compareBy<String> { it.isEmpty() }.thenBy { rank[it] ?: rank[it.trimEnd('都', '道', '府', '県')] ?: rank.entries.firstOrNull { e -> e.key.startsWith(it) }?.value ?: JIS.size }.thenBy { it }
    /**
     * "Popular choices" in the region step, a hard-coded order for now (owner, 2026-11-07: later it can follow what
     * people pick). ISO 3166-2 codes; prefectures without a catalogue yet are left out of the list.
     */
    val POPULAR = listOf(
        "JP-13", "JP-26", "JP-27", "JP-01", "JP-47", "JP-14", "JP-29", "JP-34", "JP-40", "JP-17", "JP-20", "JP-15",
        "JP-11", "JP-12", "JP-23", "JP-28", "JP-04", "JP-22", "JP-09", "JP-10",
    )

    fun at(all: List<Prefecture>, lat: Double, lng: Double): Prefecture? = all.firstOrNull { it.contains(lat, lng) }

    /**
     * Items you added yourself that have a position but no prefecture, with the prefecture their position is in
     * (Japanese name, as the catalogue stores it). Adding an item never set one, so a Place sat under "No prefecture"
     * (owner's Hakkaisan, 0.5.0). Catalogue rows are left to the catalogue.
     */
    fun missing(items: List<Item>, all: List<Prefecture>): List<Pair<String, String>> =
        items.asSequence()
            .filter { it.origin == Origin.USER && it.prefecture.isNullOrBlank() && it.lat != null && it.lng != null }
            .mapNotNull { i -> at(all, i.lat!!, i.lng!!)?.let { i.id to it.ja } }
            .toList()

    /**
     * The region list: the prefecture you are in first (when it has a catalogue), then the rest in [POPULAR] order,
     * then any others, A to Z. Only prefectures in [available] (by Japanese name) are listed.
     */
    fun ordered(all: List<Prefecture>, available: Set<String>, here: Pair<Double, Double>?): Pair<Prefecture?, List<Prefecture>> {
        val listed = all.filter { it.ja in available }
        val mine = here?.let { (lat, lng) -> listed.firstOrNull { it.contains(lat, lng) } }
        val rest = listed.filter { it != mine }
            .sortedWith(compareBy({ POPULAR.indexOf(it.code).let { i -> if (i < 0) Int.MAX_VALUE else i } }, { it.en }))
        return mine to rest
    }
}
