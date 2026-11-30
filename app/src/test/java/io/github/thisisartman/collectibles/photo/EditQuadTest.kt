package io.github.thisisartman.collectibles.photo

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** #294: the editor's Corners, four handles dragged on their own and warped to a rectangle; #295: the Filter's start. */
class EditQuadTest {
    private val w = 400f
    private val h = 300f

    @Test fun theWholePhotoIsTheStart() {
        assertArrayEquals(floatArrayOf(0f, 0f, 400f, 0f, 400f, 300f, 0f, 300f), EditQuad.whole(w, h), 0f)
        assertTrue(EditQuad.isConvex(EditQuad.whole(w, h)))
    }

    @Test fun cornersPastThePhotoComeInside() {
        // CardTrim's corners may reach 6% past the page
        val q = EditQuad.clamp(floatArrayOf(-10f, -5f, 420f, 2f, 410f, 320f, 3f, 299f), w, h)
        assertArrayEquals(floatArrayOf(0f, 0f, 400f, 2f, 400f, 300f, 3f, 299f), q, 0f)
    }

    @Test fun theOutputIsTheAverageSides() {
        // A trapezoid: top 200 wide, bottom 300; sides 100 tall (and a little slanted)
        val q = floatArrayOf(50f, 0f, 250f, 0f, 300f, 100f, 0f, 100f)
        val (ow, oh) = EditQuad.outputSize(q)
        assertEquals(250, ow)
        // Each side is hypot(50, 100) = 111.8
        assertEquals(112, oh)
    }

    @Test fun aHugeQuadIsCappedKeepingItsShape() {
        val (ow, oh) = EditQuad.outputSize(EditQuad.whole(6000f, 3000f), maxSide = 3000)
        assertEquals(3000, ow); assertEquals(1500, oh)
        val (tw, th) = EditQuad.outputSize(floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f))
        assertEquals(1, tw); assertEquals(1, th)
    }

    @Test fun aTouchTakesTheNearestCornerWithinReach() {
        val q = EditQuad.whole(w, h)
        assertEquals(0, EditQuad.nearest(q, 10f, 10f, 30f))
        assertEquals(2, EditQuad.nearest(q, 390f, 280f, 30f))
        assertEquals(3, EditQuad.nearest(q, 5f, 295f, 30f))
        assertNull(EditQuad.nearest(q, 200f, 150f, 30f))
        // Two corners in reach: the nearer wins
        val tight = floatArrayOf(0f, 0f, 20f, 0f, 20f, 20f, 0f, 20f)
        assertEquals(1, EditQuad.nearest(tight, 15f, 2f, 30f))
    }

    @Test fun aDraggedCornerStaysInsideThePhoto() {
        val q = EditQuad.move(EditQuad.whole(w, h), 2, 999f, -50f + 400f, w, h)
        assertEquals(400f, q[4], 0f); assertEquals(300f, q[5], 0f)
        val q2 = EditQuad.move(EditQuad.whole(w, h), 0, 40f, 30f, w, h)
        assertEquals(40f, q2[0], 0f); assertEquals(30f, q2[1], 0f)
        // The other corners are left alone
        assertEquals(400f, q2[2], 0f); assertEquals(300f, q2[5], 0f)
    }

    @Test fun aDragThatWouldFoldTheQuadIsRefused() {
        val q = EditQuad.whole(w, h)
        // The top left pulled past the bottom right turns the quad inside out
        assertSame(q, EditQuad.move(q, 0, 400f, 300f, w, h))
        // Onto the opposite side's line folds it flat
        assertSame(q, EditQuad.move(q, 0, 400f, 0f, w, h))
        assertFalse(EditQuad.isConvex(floatArrayOf(0f, 0f, 400f, 0f, 0f, 300f, 400f, 300f)))
        // Corners in the wrong order (counter-clockwise) are refused too
        assertFalse(EditQuad.isConvex(floatArrayOf(0f, 0f, 0f, 300f, 400f, 300f, 400f, 0f)))
    }

    @Test fun aQuarterTurnMovesTheCornersAndKeepsTheTopLeftFirst() {
        // A card tilted in a 400 x 300 frame
        val q = floatArrayOf(10f, 20f, 380f, 30f, 390f, 280f, 5f, 290f)
        val t = EditQuad.turn(q, w, h)
        // The new frame is 300 x 400; the old bottom left (5, 290) lands top left at (300 - 290, 5)
        assertArrayEquals(floatArrayOf(10f, 5f, 280f, 10f, 270f, 380f, 20f, 390f), t, 1e-4f)
        assertTrue(EditQuad.isConvex(t))
        // Four turns are the start again
        var f = q; var fw = w; var fh = h
        repeat(4) { f = EditQuad.turn(f, fw, fh); val s = fw; fw = fh; fh = s }
        assertArrayEquals(q, f, 1e-4f)
    }

    @Test fun sharesGoThereAndBack() {
        val q = floatArrayOf(10f, 20f, 380f, 30f, 390f, 280f, 5f, 290f)
        val s = EditQuad.toShares(q, w, h)
        assertEquals(0.025f, s[0], 1e-6f); assertEquals(20f / 300f, s[1], 1e-6f)
        assertArrayEquals(q, EditQuad.fromShares(s, w, h), 1e-3f)
    }

    @Test fun theFilterStartsAsSavedElseAsCut() {
        // Never saved: on only for a stamp the app cut (and so cleaned) on the way in
        assertTrue(EditFilter.startsOn(cleanable = true, stored = null, cutToStamp = true))
        assertFalse(EditFilter.startsOn(cleanable = true, stored = null, cutToStamp = false))
        // Saved: as saved
        assertFalse(EditFilter.startsOn(cleanable = true, stored = false, cutToStamp = true))
        assertTrue(EditFilter.startsOn(cleanable = true, stored = true, cutToStamp = false))
        // A card or a goshuin page is never cleaned
        assertFalse(EditFilter.startsOn(cleanable = false, stored = true, cutToStamp = true))
    }
}
