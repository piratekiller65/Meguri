package io.github.thisisartman.collectibles.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TourFlowTest {
    @Test fun `the steps run in the order of the issue`() {
        assertEquals(
            listOf(TourStep.NEARBY, TourStep.PLACE, TourStep.HOLD, TourStep.PLUS, TourStep.PHOTO, TourStep.BOOK, TourStep.TRIP, TourStep.BACKUP),
            TourFlow.steps,
        )
    }

    @Test fun `next walks through and ends after the last step`() {
        var i = 0
        val seen = mutableListOf(TourFlow.steps[i])
        while (true) { i = TourFlow.next(i); if (i < 0) break; seen += TourFlow.steps[i] }
        assertEquals(TourFlow.steps, seen)
        assertEquals(-1, TourFlow.next(TourFlow.steps.lastIndex))
    }

    @Test fun `back stops at the first step`() {
        assertEquals(2, TourFlow.back(3))
        assertEquals(0, TourFlow.back(0))
    }

    @Test fun `offered once, never after it was taken or skipped`() {
        assertTrue(TourFlow.shouldOffer(done = false, offered = false))
        assertFalse(TourFlow.shouldOffer(done = false, offered = true))
        assertFalse(TourFlow.shouldOffer(done = true, offered = false))
    }

    @Test fun `the bubble sits under its control when it fits, else over it`() {
        val bubble = Size(600f, 300f)
        val (under, caret, x) = TourLayout.place(Rect(100f, 200f, 300f, 300f), bubble, 1080f, 2000f, 24f, 36f)
        assertEquals(Offset(24f, 336f), under)
        assertEquals(TipCaret.ABOVE, caret)
        assertEquals(176f, x, 0.01f)
        val (over, caret2, _) = TourLayout.place(Rect(400f, 1800f, 600f, 1900f), bubble, 1080f, 2000f, 24f, 36f)
        assertEquals(1800f - 36f - 300f, over.y, 0.01f)
        assertEquals(TipCaret.BELOW, caret2)
    }

    @Test fun `with no control on screen the bubble is centred, with no caret`() {
        val (at, caret, _) = TourLayout.place(null, Size(600f, 300f), 1080f, 2000f, 24f, 36f)
        assertEquals(Offset(240f, 850f), at)
        assertEquals(TipCaret.NONE, caret)
    }
}
