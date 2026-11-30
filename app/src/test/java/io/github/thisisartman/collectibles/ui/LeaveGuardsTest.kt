package io.github.thisisartman.collectibles.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A tablet's islands ask a page with unsaved changes before leaving it (#302). */
class LeaveGuardsTest {
    @Test fun `with no changes an island goes straight on`() {
        val guards = LeaveGuards()
        var went = 0
        assertFalse(guards.leave { went++ })
        assertEquals(1, went)
    }

    @Test fun `a page with changes is asked and the island waits`() {
        val guards = LeaveGuards()
        val owner = Any()
        var pending: (() -> Unit)? = null
        guards.register(owner) { go -> pending = go }
        var went = 0
        assertTrue(guards.leave { went++ })
        assertEquals(0, went)
        // Discard: the page runs it
        pending!!()
        assertEquals(1, went)
    }

    @Test fun `keep editing never goes`() {
        val guards = LeaveGuards()
        guards.register(Any()) { _ -> }
        var went = 0
        guards.leave { went++ }
        assertEquals(0, went)
    }

    @Test fun `a page that is saved or closed stops asking`() {
        val guards = LeaveGuards()
        val owner = Any()
        guards.register(owner) { _ -> }
        guards.unregister(owner)
        var went = 0
        assertFalse(guards.leave { went++ })
        assertEquals(1, went)
    }

    @Test fun `the newest page with changes asks, once`() {
        val guards = LeaveGuards()
        val older = Any()
        val newer = Any()
        var asked = ""
        guards.register(older) { _ -> asked += "older" }
        guards.register(newer) { _ -> asked += "newer" }
        // Registering again (changes still there after a recomposition) does not ask twice
        guards.register(newer) { _ -> asked += "newer" }
        guards.leave { }
        assertEquals("newer", asked)
    }
}
