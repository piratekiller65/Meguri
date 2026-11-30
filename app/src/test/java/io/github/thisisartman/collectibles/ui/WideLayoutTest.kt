package io.github.thisisartman.collectibles.ui

import org.junit.Assert.assertEquals
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The tablet layout's pure rules (#151): when it applies, and which side the sheet and My location take. */
class WideLayoutTest {
    @Test fun `phones keep the phone layout in any orientation`() {
        // Galaxy S23 and a large phone, upright and sideways: sideways is over 840 dp wide, still a phone
        assertFalse(WideLayout.isWide(widthDp = 360, smallestWidthDp = 360))
        assertFalse(WideLayout.isWide(widthDp = 780, smallestWidthDp = 360))
        assertFalse(WideLayout.isWide(widthDp = 412, smallestWidthDp = 412))
        assertFalse(WideLayout.isWide(widthDp = 892, smallestWidthDp = 412))
        assertFalse(WideLayout.isWide(widthDp = 915, smallestWidthDp = 599))
    }

    @Test fun `tablets take the wide layout sideways and upright`() {
        // Galaxy Tab S9: 1280 by 800 dp
        assertTrue(WideLayout.isWide(widthDp = 1280, smallestWidthDp = 800))
        assertTrue(WideLayout.isWide(widthDp = 800, smallestWidthDp = 800))
        // A small tablet upright, exactly 600 dp
        assertTrue(WideLayout.isWide(widthDp = 600, smallestWidthDp = 600))
    }

    @Test fun `a tablet window narrower than 600 dp keeps the phone layout`() {
        assertFalse(WideLayout.isWide(widthDp = 599, smallestWidthDp = 600))
    }

    @Test fun `the sheet follows the hand`() {
        assertFalse(WideLayout.sheetOnLeft(Hand.RIGHT))
        assertTrue(WideLayout.sheetOnLeft(Hand.LEFT))
    }

    @Test fun `my location sits opposite the sheet sideways and on the hand's side upright`() {
        // Landscape: right-handed, the sheet is on the right, so My location is by Nearby on the left
        assertTrue(WideLayout.locationOnLeft(Hand.RIGHT, portrait = false))
        assertFalse(WideLayout.locationOnLeft(Hand.LEFT, portrait = false))
        // Upright: above the island on the hand's side
        assertFalse(WideLayout.locationOnLeft(Hand.RIGHT, portrait = true))
        assertTrue(WideLayout.locationOnLeft(Hand.LEFT, portrait = true))
    }

    @Test fun `the sheet width is the panel sideways and the room between the islands upright`() {
        assertEquals(420, WideLayout.sheetWidthDp(1280, portrait = false))
        assertEquals(800 - 2 * 104, WideLayout.sheetWidthDp(800, portrait = true))
    }

    @Test fun `a let-go sheet settles at the nearest stop`() {
        assertEquals(SheetStop.STOWED, WideLayout.nearestStop(50f, peekPx = 36f, halfPx = 400f, fullPx = 800f))
        assertEquals(SheetStop.HALF, WideLayout.nearestStop(500f, peekPx = 36f, halfPx = 400f, fullPx = 800f))
        assertEquals(SheetStop.FULL, WideLayout.nearestStop(700f, peekPx = 36f, halfPx = 400f, fullPx = 800f))
        // During the onboarding it cannot be put away
        assertEquals(SheetStop.HALF, WideLayout.nearestStop(50f, peekPx = 36f, halfPx = 400f, fullPx = 800f, canStow = false))
    }

    @Test fun `back steps out one level at a time`() {
        fun step(pin: Boolean = false, place: Boolean = false, search: Boolean = false, full: Boolean = false, onb: Boolean = false) =
            WideLayout.backStep(pin, place, search, full, onb)
        assertEquals(WideBack.PIN, step(pin = true, place = true, search = true, full = true))
        assertEquals(WideBack.PLACE, step(place = true, search = true, full = true))
        assertEquals(WideBack.SEARCH, step(search = true, full = true))
        assertEquals(WideBack.LOWER, step(full = true))
        // Nothing left to undo: Back leaves it to the app
        assertNull(step())
        // The onboarding has its own Back
        assertNull(step(pin = true, place = true, onb = true))
    }

    @Test fun `a place takes the sheet to half at least`() {
        assertEquals(SheetStop.FULL, WideLayout.placeStop(SheetStop.STOWED))
        assertEquals(SheetStop.FULL, WideLayout.placeStop(SheetStop.HALF))
        assertEquals(SheetStop.FULL, WideLayout.placeStop(SheetStop.FULL))
    }

    @Test fun `the sheet's side of the map is covered sideways only`() {
        assertEquals(PANEL_W + CORNER_W, wideMapSideInset(Wide(portrait = false), SheetStop.HALF))
        assertEquals(0.dp, wideMapSideInset(Wide(portrait = true), SheetStop.FULL))
        assertEquals(0.dp, wideMapSideInset(Wide(portrait = false), SheetStop.STOWED))
    }

    @Test fun `a shifted centre puts the place where asked`() {
        // No shift: the place itself
        val (lat0, lng0) = WideLayout.shiftedCentre(37.0, 139.0, 15.0, 0.0, 0.0)
        assertEquals(37.0, lat0, 1e-9)
        assertEquals(139.0, lng0, 1e-9)
        // To show the place 256 dp left of the middle at zoom 0 (a 512 dp world), the centre is half the world east
        val (lat1, lng1) = WideLayout.shiftedCentre(0.0, 0.0, 0.0, -256.0, 0.0)
        assertEquals(0.0, lat1, 1e-9)
        assertEquals(180.0, lng1, 1e-9)
        // Shown higher than the middle (up is negative), the centre lies south of the place; and it comes back
        val (lat2, lng2) = WideLayout.shiftedCentre(37.0, 139.0, 15.0, 0.0, -100.0)
        assertTrue(lat2 < 37.0)
        assertEquals(139.0, lng2, 1e-9)
        val (lat3, _) = WideLayout.shiftedCentre(lat2, 139.0, 15.0, 0.0, 100.0)
        assertEquals(37.0, lat3, 1e-9)
    }
}
