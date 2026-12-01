package io.github.thisisartman.collectibles.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nearby's sheet on a phone (#287): when it stows to its handle, and what Back does. */
class PhoneSheetTest {
    @Test fun `a let-go below the resting height stows the sheet`() {
        assertTrue(PhoneSheet.stowsOnHide(stowed = false, canStow = true))
    }

    @Test fun `a stowed sheet pulled further down stays stowed`() {
        assertFalse(PhoneSheet.stowsOnHide(stowed = true, canStow = true))
    }

    @Test fun `never stowed during the onboarding or while search results show`() {
        assertFalse(PhoneSheet.canStow(inOnboarding = true, dropdownShown = false))
        assertFalse(PhoneSheet.canStow(inOnboarding = false, dropdownShown = true))
        assertTrue(PhoneSheet.canStow(inOnboarding = false, dropdownShown = false))
        assertFalse(PhoneSheet.stowsOnHide(stowed = false, canStow = PhoneSheet.canStow(inOnboarding = true, dropdownShown = false)))
    }

    @Test fun `a short drag up on the stowed handle brings the sheet back, a drag down does not`() {
        assertFalse(PhoneSheet.showsOnDrag(4f))
        assertTrue(PhoneSheet.showsOnDrag(PhoneSheet.SHOW_DRAG_DP.toFloat()))
        assertTrue(PhoneSheet.showsOnDrag(120f))
        assertFalse(PhoneSheet.showsOnDrag(-40f))
    }

    @Test fun `the stowed height is a little over the handle`() {
        // Material's drag handle is 48 dp tall
        assertEquals(PhoneSheet.STOWED_FALLBACK_DP, 48 + PhoneSheet.STOWED_EXTRA_DP)
    }

    @Test fun `back takes the pin card, then the search, then a full sheet, then a stowed one`() {
        assertEquals(PhoneBack.PIN, PhoneSheet.backStep(pinOpen = true, searching = true, full = true, stowed = false, inOnboarding = false))
        assertEquals(PhoneBack.SEARCH, PhoneSheet.backStep(pinOpen = false, searching = true, full = true, stowed = false, inOnboarding = false))
        assertEquals(PhoneBack.LOWER, PhoneSheet.backStep(pinOpen = false, searching = false, full = true, stowed = false, inOnboarding = false))
        assertEquals(PhoneBack.SHOW, PhoneSheet.backStep(pinOpen = false, searching = false, full = false, stowed = true, inOnboarding = false))
        // A pin's card on a stowed sheet closes first
        assertEquals(PhoneBack.PIN, PhoneSheet.backStep(pinOpen = true, searching = false, full = false, stowed = true, inOnboarding = false))
    }

    @Test fun `back leaves the app from the resting sheet`() {
        assertNull(PhoneSheet.backStep(pinOpen = false, searching = false, full = false, stowed = false, inOnboarding = false))
    }

    @Test fun `during the onboarding back leaves the sheet alone`() {
        assertNull(PhoneSheet.backStep(pinOpen = false, searching = false, full = true, stowed = true, inOnboarding = true))
    }
}
