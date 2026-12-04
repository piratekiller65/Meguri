package io.github.thisisartman.collectibles.photo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Owner, 2026-12-04: a circle on a straightened photo stopped short of the side though the photo went on. */
class ShapeOnTurnedPhotoTest {
    private val fw = 3000f
    private val fh = 4000f

    /** How far each point of [r] (corners for a square, the rim for a circle) sits outside the turned photo; 0 when inside. */
    private fun outside(r: EditRect, degrees: Float, circle: Boolean): Float {
        val a = Math.toRadians(degrees.toDouble())
        val c = cos(a).toFloat(); val s = sin(a).toFloat()
        val pts = if (circle) (0 until 72).map { i ->
            val t = Math.toRadians(i * 5.0)
            (r.cx + r.width / 2 * cos(t).toFloat()) to (r.cy + r.width / 2 * sin(t).toFloat())
        } else listOf(r.left to r.top, r.right to r.top, r.left to r.bottom, r.right to r.bottom)
        var worst = 0f
        for ((x, y) in pts) {
            val px = c * (x - fw / 2) + s * (y - fh / 2) + fw / 2
            val py = -s * (x - fw / 2) + c * (y - fh / 2) + fh / 2
            worst = max(worst, max(max(-px, px - fw), max(-py, py - fh)))
        }
        return worst
    }

    private fun inFrame(r: EditRect) = r.left >= -0.5f && r.top >= -0.5f && r.right <= fw + 0.5f && r.bottom <= fh + 0.5f

    @Test fun aCircleOnAStraightenedPhotoGetsCloserToTheSideThanBefore() {
        val start = EditRect(1000f, 1500f, 2000f, 2500f)
        val before = EditGeometry.panZoom(start, -5000f, 0f, 1f, EditGeometry.allowed(fw, fh, 4.8f), 32f)
        val now = EditGeometry.panZoomTurned(start, -5000f, 0f, 1f, fw, fh, 4.8f, circle = true, minSide = 32f)
        assertTrue("now ${now.left} before ${before.left}", now.left < before.left - 100f)
        assertTrue(outside(now, 4.8f, true) < 1f)
        assertTrue(inFrame(now))
    }

    @Test fun shapesNeverLeaveTheTurnedPhotoOrTheFrame() {
        for (deg in listOf(-15f, -7.3f, -1f, 0f, 2.5f, 4.8f, 11f, 15f)) for (circle in listOf(true, false)) {
            for ((dx, dy) in listOf(-9e3f to 0f, 9e3f to 0f, 0f to -9e3f, 0f to 9e3f, -9e3f to -9e3f, 9e3f to 9e3f, 300f to -120f)) {
                for (zoom in listOf(0.2f, 1f, 3f)) {
                    val r = EditGeometry.panZoomTurned(EditRect(900f, 1400f, 2100f, 2600f), dx, dy, zoom, fw, fh, deg, circle, 32f)
                    assertEquals(r.width, r.height, 0.01f)
                    assertTrue("deg $deg circle $circle d $dx,$dy z $zoom out ${outside(r, deg, circle)}", outside(r, deg, circle) < 1f)
                    assertTrue("frame deg $deg $r", inFrame(r))
                }
            }
        }
    }

    @Test fun unstraightenedItMovesLikeBefore() {
        val start = EditRect(1000f, 1500f, 2000f, 2500f)
        for ((dx, dy) in listOf(-5000f to 0f, 400f to 300f, 0f to 9000f)) {
            val old = EditGeometry.panZoom(start, dx, dy, 1f, EditRect.of(fw, fh), 32f)
            val now = EditGeometry.panZoomTurned(start, dx, dy, 1f, fw, fh, 0f, circle = true, minSide = 32f)
            assertEquals(old.left, now.left, 0.5f)
            assertEquals(old.top, now.top, 0.5f)
            assertEquals(old.width, now.width, 0.5f)
        }
    }

    @Test fun aTurnedSquareIsNeverBiggerThanFitsOnThePhoto() {
        val r = EditGeometry.panZoomTurned(EditRect(0f, 0f, 3000f, 3000f), 0f, 0f, 0.1f, fw, fh, 10f, circle = false, minSide = 32f)
        val k = abs(cos(Math.toRadians(10.0))).toFloat() + abs(sin(Math.toRadians(10.0))).toFloat()
        assertEquals(fw / k, r.width, 1f)
    }
}
