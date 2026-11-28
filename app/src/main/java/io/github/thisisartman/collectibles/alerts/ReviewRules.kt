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
