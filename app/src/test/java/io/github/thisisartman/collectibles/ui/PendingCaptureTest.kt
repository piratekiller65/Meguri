package io.github.thisisartman.collectibles.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PendingCaptureTest {
    private val uri = "content://media/external/images/media/1234"

    @Test fun aNewFindIsRememberedAcrossTheCamera() {
        val p = PendingCapture("f1", uri, newFind = true)
        assertEquals(p, PendingCapture.parse(p.text()))
    }

    @Test fun aFindAlreadyThereIsRememberedAsSuch() {
        val p = PendingCapture("f1", uri, newFind = false)
        assertEquals(p, PendingCapture.parse(p.text()))
    }

    @Test fun textSavedBy081ReadsAsAFindAlreadyThere() {
        assertEquals(PendingCapture("f1", uri, false), PendingCapture.parse("f1|$uri"))
    }
}
