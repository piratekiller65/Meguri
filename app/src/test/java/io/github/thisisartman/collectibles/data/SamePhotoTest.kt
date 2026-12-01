package io.github.thisisartman.collectibles.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** #296: one picture, one place. */
class SamePhotoTest {
    private fun photo(id: String, name: String?, size: Long?, role: String = PhotoKind.OTHER) =
        Photo(id = id, acquisitionId = "f", contentUri = "app:photos/$id.webp", role = role, displayName = name, sizeBytes = size, createdAt = 1)

    @Test fun samePictureIsTheSameNameAndSize() {
        val p = photo("a", "IMG_G.jpg", 5000)
        assertTrue(SamePhoto.same("IMG_G.jpg", 5000, p))
        assertFalse(SamePhoto.same("IMG_G.jpg", 5001, p))
        assertFalse(SamePhoto.same("IMG_H.jpg", 5000, p))
        // Unknown on either side is never the same: a camera photo has no name to go by
        assertFalse(SamePhoto.same(null, 5000, photo("b", null, 5000)))
        assertFalse(SamePhoto.same("IMG_G.jpg", null, photo("c", "IMG_G.jpg", null)))
    }

    @Test fun thePlacePageShowsAPictureOnceUnderTheFirstThing() {
        // The Hakkaisan Ropeway page: the goshuin's own picture (Goshuin, first) and the same file on the Place as "Goshuin"
        val goshuin = listOf(photo("g", "IMG_G.jpg", 5000, PhotoKind.STAMP))
        val place = listOf(
            photo("stamp", "IMG_S.jpg", 4000, PhotoKind.STAMP),
            photo("dup", "IMG_G.jpg", 5000, PhotoKind.GOSHUIN),
            photo("loc", "IMG_L.jpg", 3000, PhotoKind.PLACE),
            photo("cam1", null, null), photo("cam2", null, null),
        )
        val shown = SamePhoto.once(listOf(goshuin, place))
        assertEquals(listOf("g"), shown[0].map { it.id })
        assertEquals(listOf("stamp", "loc", "cam1", "cam2"), shown[1].map { it.id })
    }

    @Test fun twoCopiesOnOneThingBothStay() {
        // Only another thing's copy is left out: one thing's photos are as they were
        val shown = SamePhoto.once(listOf(listOf(photo("a", "IMG_1.jpg", 1), photo("b", "IMG_1.jpg", 1))))
        assertEquals(listOf("a", "b"), shown.single().map { it.id })
    }
}
