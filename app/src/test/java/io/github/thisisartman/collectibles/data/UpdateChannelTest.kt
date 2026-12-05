package io.github.thisisartman.collectibles.data

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Check for updates (owner, 2026-12-05): the Pre-release channel's pick, release notes, and the notes as plain text. */
class UpdateChannelTest {
    private fun rel(tag: String, pre: Boolean = false, draft: Boolean = false, body: String? = null) =
        """{"tag_name":"$tag","html_url":"https://github.com/thisisartman/Meguri/releases/tag/$tag","prerelease":$pre,"draft":$draft""" +
            (if (body != null) ""","body":${org.json.JSONObject.quote(body)}""" else "") + "}"

    @Test fun preReleaseChannelTakesTheNewestVersionIncludingPreReleases() {
        val list = JSONArray("[${rel("v0.8.2-beta.1", pre = true)},${rel("v0.8.1")},${rel("v0.8.0", pre = true)}]")
        val r = UpdateCheck.newest(list)!!
        assertEquals("v0.8.2-beta.1", r.tag)
        assertTrue(r.pre)
    }

    @Test fun draftsAreNeverOffered() {
        val list = JSONArray("[${rel("v0.9.0", draft = true)},${rel("v0.8.1")}]")
        assertEquals("v0.8.1", UpdateCheck.newest(list)!!.tag)
    }

    @Test fun ofTheSameVersionTheFirstListedWins() {
        // GitHub lists the newest first: the final 0.8.2 published after its beta
        val list = JSONArray("[${rel("v0.8.2")},${rel("v0.8.2-beta.1", pre = true)}]")
        assertEquals("v0.8.2", UpdateCheck.newest(list)!!.tag)
    }

    @Test fun anEmptyListOffersNothing() {
        assertNull(UpdateCheck.newest(JSONArray("[]")))
    }

    @Test fun notesComeFromTheReleaseDescription() {
        assertEquals("Fixes", UpdateCheck.parse(org.json.JSONObject(rel("v0.8.2", body = "Fixes")))!!.notes)
        assertNull(UpdateCheck.parse(org.json.JSONObject(rel("v0.8.2")))!!.notes)
    }

    @Test fun lastCheckedFollowsTheAppInstalledNow() {
        // Found 0.8.1 while on 0.8.0, then updated: nothing new any more
        assertEquals(UpdateCheck.Result.LATEST, UpdateCheck.lastResult(UpdateCheck.Result.FOUND, "v0.8.1", "0.8.1"))
        assertEquals(UpdateCheck.Result.FOUND, UpdateCheck.lastResult(UpdateCheck.Result.LATEST, "v0.8.1", "0.8.0-dev"))
        assertEquals(UpdateCheck.Result.OFFLINE, UpdateCheck.lastResult(UpdateCheck.Result.OFFLINE, "v0.8.1", "0.8.0"))
    }

    @Test fun notesReadAsPlainText() {
        val md = "## Highlights\n\n- **Spots** can be a station\n* See [the guide](https://example.com)\n\n\n\nThanks `all`"
        assertEquals("Highlights\n\n• Spots can be a station\n• See the guide\n\nThanks all", UpdateCheck.plainNotes(md))
    }
}
