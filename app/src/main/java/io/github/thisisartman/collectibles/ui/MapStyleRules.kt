package io.github.thisisartman.collectibles.ui

import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

/** Which style a map draws, and loading it (#266). Pure, for tests. */
internal object MapStyleRules {
    /**
     * Where the map is, to a tenth of a degree (about 10 km): the key the offline-or-online choice is remembered
     * under, so it is made again once a position comes, but not on every fix. Null with no position or pin yet.
     */
    fun rough(at: Pair<Double, Double>?): Pair<Int, Int>? = at?.let { (it.first * 10).roundToInt() to (it.second * 10).roundToInt() }

    /**
     * The offline style only without a connection ([online] false), and then inside a downloaded map (with nothing to go
     * on yet, if there is one). With a connection the online map, which covers the world: the offline style draws only
     * the downloaded prefectures, so a map zoomed out from one was blank around them (owner, S23, 2026-12-01).
     */
    fun offline(available: Boolean, at: Pair<Double, Double>?, online: Boolean = false, covers: (Double, Double) -> Boolean): Boolean =
        available && !online && (at == null || covers(at.first, at.second))

    /** Runs [load]; null when it fails, but a cancelled load stays cancelled, so the map is never set after it (C13). */
    suspend fun <T> loadOrNull(load: suspend () -> T): T? = try {
        load()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
