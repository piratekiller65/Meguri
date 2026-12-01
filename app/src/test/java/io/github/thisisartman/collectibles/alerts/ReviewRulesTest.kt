package io.github.thisisartman.collectibles.alerts

import io.github.thisisartman.collectibles.ui.MoreStart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fixes from the ergonomics review (2026-11-29). */
class ReviewRulesTest {
    // Finding 1: the Alerts page tells the real state
    @Test fun alertsOffInNotificationsIsShown() {
        assertEquals(AlertBlock.SWITCH, AlertBlock.of(alertsOn = true, phoneOk = true, switchOn = false))
        // The phone's own switch comes first: turning the Alerts switch on would not help
        assertEquals(AlertBlock.PHONE, AlertBlock.of(alertsOn = true, phoneOk = false, switchOn = false))
        assertEquals(AlertBlock.NONE, AlertBlock.of(alertsOn = true, phoneOk = true, switchOn = true))
        // Alerts are Off: nothing to warn about
        assertEquals(AlertBlock.NONE, AlertBlock.of(alertsOn = false, phoneOk = false, switchOn = false))
    }

    // Finding 3: "Get off at …" sounds once per stop, when it comes near
    @Test fun getOffSoundsOncePerStopWhenNear() {
        assertTrue(GetOffAlert.due("urasa", 900.0, emptySet()))
        assertFalse(GetOffAlert.due("urasa", 1_500.0, emptySet()))
        assertFalse(GetOffAlert.due("urasa", 300.0, setOf("urasa")))
        assertTrue(GetOffAlert.due("nagaoka", 300.0, setOf("urasa")))
    }

    // Finding 10: empty My book opens the regions straight away, once; since #321 they are on Catalogue itself
    @Test fun settingsOpensRegionsOnce() {
        MoreStart.regions()
        assertEquals(MoreStart.CATALOGUE, MoreStart.take())
        assertNull(MoreStart.take())
    }
}
