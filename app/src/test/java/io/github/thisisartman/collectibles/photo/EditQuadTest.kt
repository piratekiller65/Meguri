package io.github.thisisartman.collectibles.photo

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * #294: the editor's Free frame (Corners merged in, 2026-12-01): corners dragged on their own, sides moving their two
 * corners, a rectangle saved as a crop and any other shape warped; #295: the Filter's start.
 */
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

    @Test fun anUprightRectangleSavesAsACropAnyOtherShapeWarps() {
        // Exact: a plain crop, the box itself
        assertEquals(EditRect(10f, 20f, 300f, 250f), EditQuad.asRect(EditQuad.fromRect(EditRect(10f, 20f, 300f, 250f))))
        // Half a pixel off is still a rectangle (the box is the average)
        val near = EditQuad.asRect(floatArrayOf(10f, 20f, 300f, 20.5f, 300.5f, 250f, 10f, 250f))!!
        assertEquals(20.25f, near.top, 1e-4f); assertEquals(300.25f, near.right, 1e-4f)
        // Two pixels off is a shape to warp
        assertNull(EditQuad.asRect(floatArrayOf(10f, 20f, 300f, 22f, 300f, 250f, 10f, 250f)))
        assertNull(EditQuad.asRect(floatArrayOf(10f, 20f, 300f, 20f, 300f, 250f, 12f, 250f)))
        // A tilted card is warped
        assertNull(EditQuad.asRect(floatArrayOf(10f, 20f, 380f, 30f, 390f, 280f, 5f, 290f)))
        assertNull(EditQuad.asRect(FloatArray(0)))
    }

    @Test fun aCornerDragLeavesTheRectangleAndMovesOnlyThatCorner() {
        val r = EditQuad.fromRect(EditRect(50f, 50f, 350f, 250f))
        val q = EditQuad.drag(r, Handle.TOP_RIGHT, 10f, 15f, w, h, EditRect.of(w, h), 32f)
        assertArrayEquals(floatArrayOf(50f, 50f, 360f, 65f, 350f, 250f, 50f, 250f), q, 0f)
        assertNull(EditQuad.asRect(q))
    }

    @Test fun anEdgeDragMovesBothItsCornersAndKeepsARectangleARectangle() {
        val bounds = EditRect.of(w, h)
        val r = EditQuad.fromRect(EditRect(50f, 50f, 350f, 250f))
        // Top: up or down only, the sideways part of the drag is dropped
        assertEquals(EditRect(50f, 30f, 350f, 250f), EditQuad.asRect(EditQuad.drag(r, Handle.TOP, 7f, -20f, w, h, bounds, 32f)))
        // Right: sideways only
        assertEquals(EditRect(50f, 50f, 370f, 250f), EditQuad.asRect(EditQuad.drag(r, Handle.RIGHT, 20f, 9f, w, h, bounds, 32f)))
        // As the old box drag: kept inside the bounds and at least minSide from the other side
        assertEquals(EditRect(50f, 0f, 350f, 250f), EditQuad.asRect(EditQuad.moveEdge(r, Handle.TOP, 0f, -500f, bounds, 32f)))
        assertEquals(EditRect(50f, 218f, 350f, 250f), EditQuad.asRect(EditQuad.moveEdge(r, Handle.TOP, 0f, 500f, bounds, 32f)))
        assertEquals(EditRect(50f, 50f, 82f, 250f), EditQuad.asRect(EditQuad.moveEdge(r, Handle.RIGHT, -500f, 0f, bounds, 32f)))
        assertEquals(EditRect(0f, 50f, 350f, 250f), EditQuad.asRect(EditQuad.moveEdge(r, Handle.LEFT, -500f, 0f, bounds, 32f)))
        // The same sums as the box drag the old Free used, inside a straightened photo's smaller bounds
        val inner = EditRect(20f, 10f, 380f, 290f)
        for (hd in listOf(Handle.TOP, Handle.RIGHT, Handle.BOTTOM, Handle.LEFT)) for (d in listOf(-300f, -12f, 40f, 300f)) {
            val box = EditGeometry.drag(EditRect(50f, 50f, 350f, 250f), hd, d, d, inner, 32f)
            assertEquals(box, EditQuad.asRect(EditQuad.moveEdge(r, hd, d, d, inner, 32f)))
        }
    }

    @Test fun anEdgeDragOnAShapeKeepsTheOtherCornersAndTheSlant() {
        // A trapezoid: the bottom side moves down, its slant kept, the top corners left alone
        val t = floatArrayOf(60f, 40f, 340f, 50f, 380f, 260f, 20f, 250f)
        val q = EditQuad.moveEdge(t, Handle.BOTTOM, 0f, 20f, EditRect.of(w, h), 32f)
        assertArrayEquals(floatArrayOf(60f, 40f, 340f, 50f, 380f, 280f, 20f, 270f), q, 0f)
        // The lower corner stops at the photo's edge, so the side stops with it
        val stop = EditQuad.moveEdge(t, Handle.BOTTOM, 0f, 100f, EditRect.of(w, h), 32f)
        assertEquals(300f, stop[5], 0f); assertEquals(290f, stop[7], 0f)
        // A side pulled across the shape stops minSide short of the corners opposite
        val up = EditQuad.moveEdge(t, Handle.BOTTOM, 0f, -500f, EditRect.of(w, h), 32f)
        assertEquals(82f, up[5], 0f); assertEquals(72f, up[7], 0f)
        assertTrue(EditQuad.isConvex(up))
    }

    @Test fun theInsideMovesTheWholeShapeWithinTheBounds() {
        val t = floatArrayOf(60f, 40f, 340f, 50f, 380f, 260f, 20f, 250f)
        val q = EditQuad.drag(t, Handle.MOVE, -100f, 100f, w, h, EditRect.of(w, h), 32f)
        // Stops at the left (20 to 0) and the bottom (260 to 300)
        assertArrayEquals(floatArrayOf(40f, 80f, 320f, 90f, 360f, 300f, 0f, 290f), q, 0f)
    }

    @Test fun aTouchTakesACornerThenASideThenTheInside() {
        val r = EditQuad.fromRect(EditRect(50f, 50f, 350f, 250f))
        assertEquals(Handle.TOP_LEFT, EditQuad.handleAt(r, 55f, 58f, 24f, 24f))
        assertEquals(Handle.BOTTOM_RIGHT, EditQuad.handleAt(r, 340f, 245f, 24f, 24f))
        // Along a side, away from its middle, still takes the side
        assertEquals(Handle.TOP, EditQuad.handleAt(r, 110f, 40f, 24f, 24f))
        assertEquals(Handle.LEFT, EditQuad.handleAt(r, 60f, 200f, 24f, 24f))
        assertEquals(Handle.RIGHT, EditQuad.handleAt(r, 355f, 150f, 24f, 24f))
        assertEquals(Handle.MOVE, EditQuad.handleAt(r, 200f, 150f, 24f, 24f))
        assertNull(EditQuad.handleAt(r, 5f, 150f, 24f, 24f))
        // A tilted side is found along its slant
        val t = floatArrayOf(60f, 40f, 340f, 50f, 380f, 260f, 20f, 250f)
        assertEquals(Handle.RIGHT, EditQuad.handleAt(t, 362f, 160f, 24f, 24f))
    }

    @Test fun theFilterStartsAsSavedElseAsCut() {
        // Never saved: on only for a stamp the app cut (and so cleaned) on the way in
        assertTrue(EditFilter.startsOn(cleanable = true, stored = null, cutToStamp = true))
        assertFalse(EditFilter.startsOn(cleanable = true, stored = null, cutToStamp = false))
        // Saved: as saved
        assertFalse(EditFilter.startsOn(cleanable = true, stored = false, cutToStamp = true))
        assertTrue(EditFilter.startsOn(cleanable = true, stored = true, cutToStamp = false))
        // A card or a goshuin page is never cleaned
        // Every photo has the switch now (owner, 2026-12-01): one you saved filtered opens filtered, any other starts off
        assertTrue(EditFilter.startsOn(cleanable = false, stored = true, cutToStamp = false))
        assertFalse(EditFilter.startsOn(cleanable = false, stored = null, cutToStamp = true))
    }
}
