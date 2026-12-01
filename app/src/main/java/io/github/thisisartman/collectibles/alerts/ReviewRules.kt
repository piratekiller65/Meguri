package io.github.thisisartman.collectibles.alerts

/**
 * What stops alerts from arriving, for the Alerts page (ergonomics review 2026-11-29, finding 1): the phone's own
 * notification switch for Meguri, or Settings › Notifications › Alerts. Pure, for tests.
 */
enum class AlertBlock {
    NONE, PHONE, SWITCH;

    companion object {
        /** [alertsOn]: Travelling or Always is chosen; [phoneOk]: Android lets Meguri post; [switchOn]: the Alerts switch. */
        fun of(alertsOn: Boolean, phoneOk: Boolean, switchOn: Boolean): AlertBlock = when {
            !alertsOn -> NONE
            !phoneOk -> PHONE
            !switchOn -> SWITCH
            else -> NONE
        }
    }
}

/**
 * "Get off at …" (finding 3): one sounding alert per station on a planned route, when the next stop to get off at
 * comes within [NEAR_M]. The trip notification itself stays silent. Pure, for tests.
 */
object GetOffAlert {
    /** About a minute before the stop at 60 km/h, and well inside a station's platform at walking pace. */
    const val NEAR_M = 1_000.0

    /** Whether to sound for [stationId] now, [meters] away, given the stations already sounded for on this route. */
    fun due(stationId: String, meters: Double, done: Set<String>): Boolean = meters <= NEAR_M && stationId !in done
}

/**
 * The stops already sounded for on one route (#265, review C10). Fixes come every 2 s and two can be worked on at
 * once, so the check and the mark are one step: only one of them sounds "Get off".
 */
class GetOffClaims {
    private val done = mutableSetOf<String>()

    /** True, once per stop, when [stationId] is [meters] away and near enough to sound. */
    @Synchronized fun claim(stationId: String, meters: Double): Boolean =
        GetOffAlert.due(stationId, meters, done).also { if (it) done += stationId }

    /** A new route: every stop can sound again. */
    @Synchronized fun reset() = done.clear()
}

/** #265 (review C9): what to do when Android won't let the trip service go to the front. Pure, for tests. */
object TripRestart {
    /** Android 12+ refusing a location service started from the background, as after it stopped the app mid-ride. */
    private const val NOT_ALLOWED = "android.app.ForegroundServiceStartNotAllowedException"

    /**
     * Whether Trip stays on after the error named [errorClass]: refused only because Meguri was in the background,
     * it stays on, so opening Meguri starts it again; any other failure turns it off as before.
     */
    fun keepsTripOn(errorClass: String): Boolean = errorClass == NOT_ALLOWED
}
