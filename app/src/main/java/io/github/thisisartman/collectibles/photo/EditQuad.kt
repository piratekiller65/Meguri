package io.github.thisisartman.collectibles.photo

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The sums behind the edit screen's Corners (#294; owner, 2026-11-30: "adjust the four corners yourself when
 * auto-crop gets a card or stamp wrong"), pure for tests. A quad is eight floats, the corners in order top left,
 * top right, bottom right, bottom left, as x, y pairs in the turned picture's frame (as [EditRect] is). Saving warps
 * the quad to a rectangle ([PhotoStore.render]).
 */
object EditQuad {
    const val SIZE = 8

    /** The whole [w] by [h] frame as a quad. */
    fun whole(w: Float, h: Float) = floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h)

    /** Every corner moved inside the [w] by [h] frame (CardTrim's corners may reach a little past the photo). */
    fun clamp(q: FloatArray, w: Float, h: Float) = FloatArray(SIZE) { i -> q[i].coerceIn(0f, if (i % 2 == 0) w else h) }

    /**
     * The rectangle a quad becomes: as wide as its top and bottom sides on average, as tall as its left and right
     * ones, scaled down so neither side is over [maxSide]. At least 1 by 1.
     */
    fun outputSize(q: FloatArray, maxSide: Int = PhotoStore.LONG_SIDE): Pair<Int, Int> {
        val w = (side(q, 0, 1) + side(q, 3, 2)) / 2
        val h = (side(q, 0, 3) + side(q, 1, 2)) / 2
        val k = if (max(w, h) > maxSide) maxSide / max(w, h) else 1f
        return max(1, (w * k).roundToInt()) to max(1, (h * k).roundToInt())
    }

    private fun side(q: FloatArray, a: Int, b: Int) = hypot(q[2 * b] - q[2 * a], q[2 * b + 1] - q[2 * a + 1])

    /** The corner nearest [x], [y] within [slop], or null when none is that close. */
    fun nearest(q: FloatArray, x: Float, y: Float, slop: Float): Int? {
        var best: Int? = null; var bestD = slop
        for (i in 0 until 4) {
            val d = hypot(q[2 * i] - x, q[2 * i + 1] - y)
            if (d <= bestD) { best = i; bestD = d }
        }
        return best
    }

    /**
     * Whether the quad is convex and turns the right way (clockwise on screen, with y down): only such a quad warps
     * to a rectangle without folding over itself.
     */
    fun isConvex(q: FloatArray): Boolean {
        for (i in 0 until 4) {
            val a = i; val b = (i + 1) % 4; val c = (i + 2) % 4
            val cross = (q[2 * b] - q[2 * a]) * (q[2 * c + 1] - q[2 * b + 1]) - (q[2 * b + 1] - q[2 * a + 1]) * (q[2 * c] - q[2 * b])
            if (cross <= 1e-3f) return false
        }
        return true
    }

    /**
     * The quad with corner [i] moved to [x], [y], kept inside the [w] by [h] frame. A move that would fold the quad
     * (cross a side, or turn it inside out) is refused: the quad stays as it was.
     */
    fun move(q: FloatArray, i: Int, x: Float, y: Float, w: Float, h: Float): FloatArray {
        val next = q.copyOf()
        next[2 * i] = x.coerceIn(0f, w); next[2 * i + 1] = y.coerceIn(0f, h)
        return if (isConvex(next)) next else q
    }

    /**
     * The quad after a clockwise quarter turn of a [w] by [h] frame (the new frame is [h] by [w]): each point moves
     * as the picture does, and the corners are renamed so the first is the top left on screen again.
     */
    fun turn(q: FloatArray, @Suppress("UNUSED_PARAMETER") w: Float, h: Float): FloatArray {
        val out = FloatArray(SIZE)
        for (k in 0 until 4) {
            // The new corner k is the old corner before it (the old bottom left becomes the top left)
            val from = (k + 3) % 4
            out[2 * k] = h - q[2 * from + 1]
            out[2 * k + 1] = q[2 * from]
        }
        return out
    }

    /** A quad in the frame as shares of it (0..1), for [PhotoEdit.quad], and back. */
    fun toShares(q: FloatArray, w: Float, h: Float): List<Float> = List(SIZE) { i -> q[i] / if (i % 2 == 0) w else h }
    fun fromShares(q: List<Float>, w: Float, h: Float) = FloatArray(SIZE) { i -> q[i] * if (i % 2 == 0) w else h }
}
