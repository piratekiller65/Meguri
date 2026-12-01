package io.github.thisisartman.collectibles.ui

/** What Back does on a phone's Nearby, one step at a time. */
enum class PhoneBack { PIN, SEARCH, LOWER, SHOW }

/**
 * Nearby's bottom sheet on a phone (#287): pulled below its resting height it stows to just its handle, so the map
 * has the screen; the handle, a tap on Nearby or Back bring it back to the resting height.
 */
object PhoneSheet {
    /** The stowed sheet's height over the handle's own, so the handle stays whole and easy to grab. */
    const val STOWED_EXTRA_DP = 8
    /** Before the handle is measured (Material's handle is 48 dp tall). */
    const val STOWED_FALLBACK_DP = 56
    /** How far a stowed handle is dragged up before the sheet comes back. */
    const val SHOW_DRAG_DP = 16

    /**
     * A let-go below the resting height, or TalkBack's dismiss, asks for the sheet to hide. It never hides: it stows
     * to its handle instead, unless it is stowed already or cannot stow now (the onboarding, search).
     */
    fun stowsOnHide(stowed: Boolean, canStow: Boolean): Boolean = !stowed && canStow

    /** Whether the sheet may stow: never during the onboarding, nor while search's results own the screen. */
    fun canStow(inOnboarding: Boolean, dropdownShown: Boolean): Boolean = !inOnboarding && !dropdownShown

    /** A stowed handle dragged up by [dragUpDp] (positive is up) far enough brings the sheet back. */
    fun showsOnDrag(dragUpDp: Float): Boolean = dragUpDp >= SHOW_DRAG_DP

    /**
     * Back, in this order: a pin's card, the search, a full sheet down to its resting height, a stowed sheet back up
     * to it; null leaves the app. The onboarding has its own Back, ahead of all of these.
     */
    fun backStep(pinOpen: Boolean, searching: Boolean, full: Boolean, stowed: Boolean, inOnboarding: Boolean): PhoneBack? = when {
        pinOpen -> PhoneBack.PIN
        searching -> PhoneBack.SEARCH
        inOnboarding -> null
        full -> PhoneBack.LOWER
        stowed -> PhoneBack.SHOW
        else -> null
    }
}
