package io.github.thisisartman.collectibles.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where a tip's bubble goes (#315). Sizes in px at density 2.5 (a phone): 8 dp = 20, 28 dp = 70. */
class TipLayoutTest {
    private val phone = Rect(0f, 60f, 1080f, 2300f)
    private val bubble = Size(800f, 300f)
    private val margin = 20f
    private val gap = 10f
    private val inset = 70f

    private fun place(target: Rect, area: Rect = phone, above: Boolean = false, b: Size = bubble) =
        TipLayout.place(target, b, area, margin, gap, inset, above)

    @Test fun `under its control when there is room, the caret on top pointing up at it`() {
        val p = place(Rect(440f, 300f, 640f, 400f))
        assertEquals(410f, p.at.y, 0.01f)
        assertEquals(TipCaret.ABOVE, p.caret)
        // Centred on the control
        assertEquals(140f, p.at.x, 0.01f)
        assertEquals(400f, p.caretX, 0.01f)
        assertEquals(0f, p.pivotY, 0.01f)
        assertEquals(0.5f, p.pivotX, 0.01f)
    }

    @Test fun `over its control near the bottom, the caret underneath pointing down`() {
        val p = place(Rect(440f, 2000f, 640f, 2100f))
        assertEquals(2000f - 10f - 300f, p.at.y, 0.01f)
        assertEquals(TipCaret.BELOW, p.caret)
        assertEquals(1f, p.pivotY, 0.01f)
    }

    @Test fun `asked to go over, it does when it fits, and goes under when it does not`() {
        assertEquals(TipCaret.BELOW, place(Rect(440f, 1000f, 640f, 1100f), above = true).caret)
        assertEquals(TipCaret.ABOVE, place(Rect(440f, 100f, 640f, 200f), above = true).caret)
    }

    @Test fun `a control at the right edge keeps the bubble on screen and the caret on the control`() {
        // The photo viewer's Edit button, top right
        val edit = Rect(900f, 100f, 1020f, 220f)
        val p = place(edit)
        assertEquals(1080f - 20f - 800f, p.at.x, 0.01f)
        assertEquals(edit.center.x, p.at.x + p.caretX, 0.01f)
        assertTrue(p.at.x + bubble.width <= phone.right - margin + 0.01f)
    }

    @Test fun `the caret stays off the rounded corners`() {
        // A control almost off the left edge: the bubble stops at the margin, the caret at its inset
        val p = place(Rect(0f, 300f, 20f, 340f))
        assertEquals(20f, p.at.x, 0.01f)
        assertEquals(70f, p.caretX, 0.01f)
        val q = place(Rect(1070f, 300f, 1080f, 340f))
        assertEquals(800f - 70f, q.caretX, 0.01f)
    }

    @Test fun `never under the status bar`() {
        // Over a control just under the status bar with no room above: it stays inside the area
        val p = place(Rect(440f, 80f, 640f, 2250f))
        assertTrue(p.at.y >= phone.top)
    }

    @Test fun `tablet sideways, My book on the right island`() {
        // 2560 x 1600 at density 2 (CORNER_W 104 dp = 208 px): My book's pill at the bottom right
        val window = Rect(0f, 48f, 2560f, 1552f)
        val pill = Rect(2560f - 208f + 40f, 1552f - 150f, 2560f - 40f, 1552f - 86f)
        val p = place(pill, area = window, b = Size(680f, 260f))
        assertEquals(TipCaret.BELOW, p.caret)
        assertEquals(pill.center.x, p.at.x + p.caretX, 0.01f)
        assertTrue(p.at.x + 680f <= window.right - margin + 0.01f)
        assertTrue(p.at.y + 260f <= pill.top)
    }

    @Test fun `tablet upright, My book on the right island`() {
        val window = Rect(0f, 48f, 1600f, 2512f)
        val pill = Rect(1600f - 208f + 40f, 2512f - 150f, 1600f - 40f, 2512f - 86f)
        val p = place(pill, area = window, b = Size(680f, 260f))
        assertEquals(TipCaret.BELOW, p.caret)
        assertEquals(pill.center.x, p.at.x + p.caretX, 0.01f)
        assertEquals(1600f - 20f - 680f, p.at.x, 0.01f)
    }

    @Test fun `a control is pointed at only when it is fully on screen`() {
        assertTrue(TipLayout.onScreen(Rect(100f, 300f, 300f, 400f), phone))
        // Under the status bar, or partly below the screen (a sheet still rising)
        assertFalse(TipLayout.onScreen(Rect(100f, 20f, 300f, 120f), phone))
        assertFalse(TipLayout.onScreen(Rect(100f, 2250f, 300f, 2400f), phone))
    }

    @Test fun `with no control the bubble is centred, with no caret`() {
        val p = TipLayout.place(null, bubble, phone, margin, gap, inset)
        assertEquals(TipCaret.NONE, p.caret)
        assertEquals(140f, p.at.x, 0.01f)
    }
}
