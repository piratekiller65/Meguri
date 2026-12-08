package io.github.thisisartman.collectibles.data

import io.github.thisisartman.collectibles.location.distanceM

/** Something near a stop on the route, and whether it counts towards "to collect" on this trip. */
data class TripThing(val row: ItemRow, val meters: Double, val counts: Boolean)

/** One station the train passes, with what is near it. */
data class TripStop(
    val stationId: String,
    val lineId: String,
    /** The line you change to here, when this is a change of train. */
    val changeTo: String?,
    val getOff: Boolean,
    val things: List<TripThing>,
    /** Where you get on or off: what is near it counts, and the Nearby map shows it while the trip runs. */
    val atStop: Boolean = getOff,
)

data class TripPlan(val stops: List<TripStop>) {
    val toCollect: Int get() = stops.sumOf { s -> s.things.count { it.counts } }
    val itemIds: List<String> get() = stops.flatMap { s -> s.things.map { it.row.item.id } }
    val countedIds: List<String> get() = stops.flatMap { s -> s.things.filter { it.counts }.map { it.row.item.id } }
    /** Everything within the radius of where you get on and off, collected or not: the Nearby map during the trip. */
    val atStopIds: Set<String> get() = stops.filter { it.atStop }.flatMap { s -> s.things.map { it.row.item.id } + s.stationId }.toSet()
}

/**
 * The rules for what a route trip lists and counts (#46; owner's answers 2026-11-06, 11-07 and 2026-12-09):
 * - the list shows what is near **any** station the train passes, to help decide where to get off;
 * - near means within [radiusM], picked on the Trip page (500 m to 5 km, 2 km by default);
 * - only what is near a stop counts: the station you get on at ([boarding]) and those you get off at. Something
 *   between stations cannot be collected from the train (owner, 2026-12-09);
 * - each thing is listed once, at the passed station nearest to it.
 */
object TripRules {
    const val RADIUS_M = 2_000.0
    /** The radius choices on the Trip page (owner, 2026-12-09). */
    val RADII = listOf(500.0, 1_000.0, 2_000.0, 3_000.0, 5_000.0)

    /** A saved radius as one of [RADII]: the nearest, so an odd value from an older plan still reads. */
    fun snapRadius(m: Double): Double = RADII.minBy { kotlin.math.abs(it - m) }

    fun isStationStamp(t: ItemType) = t == ItemType.EKI_STAMP || t == ItemType.EKITAG

    fun plan(legs: List<Leg>, rows: List<ItemRow>, getOff: Set<String>, radiusM: Double = RADIUS_M, boarding: String? = null): TripPlan {
        val passed = legs.passed()
        if (passed.isEmpty()) return TripPlan(emptyList())
        val byId = rows.associateBy { it.item.id }
        val changes = buildMap { legs.zipWithNext().forEach { (a, b) -> put(a.stations.last(), b.lineId) } }
        val onRoute = passed.map { it.first }.toSet()
        val near = HashMap<String, MutableList<Pair<ItemRow, Double>>>()
        for (r in rows) {
            val lat = r.item.lat ?: continue
            val lng = r.item.lng ?: continue
            // A station on the route is listed at its own stop, whatever else is nearer
            val at = if (r.item.id in onRoute) r.item.id to 0.0 else {
                passed.mapNotNull { (id, _) ->
                    val s = byId[id]?.item ?: return@mapNotNull null
                    val sl = s.lat ?: return@mapNotNull null
                    val sg = s.lng ?: return@mapNotNull null
                    id to distanceM(sl, sg, lat, lng)
                }.minByOrNull { it.second }?.takeIf { it.second <= radiusM }
            } ?: continue
            near.getOrPut(at.first) { mutableListOf() } += r to at.second
        }
        return TripPlan(passed.map { (id, line) ->
            val off = id in getOff
            val stop = off || id == boarding
            TripStop(
                stationId = id, lineId = line, changeTo = changes[id], getOff = off,
                things = near[id].orEmpty().sortedBy { it.second }.map { (r, m) -> TripThing(r, m, counts = !r.collected && stop) },
                atStop = stop,
            )
        })
    }
}
