package io.github.thisisartman.collectibles.data

/**
 * One picture, one place (#296, owner 2026-11-30: the Hakkaisan Ropeway goshuin showed under Goshuin and again under
 * Place). A picture is known again by the name and size it came in with (a photo file's, or the gallery's, before any
 * cut), as the photo file and "Add from a backup" already did on one item; now any thing at the same place counts,
 * so a picture already on the place's goshuin is not added to the place again. Pure, for tests.
 */
object SamePhoto {
    /** Whether [p] is the picture named [name] of [size] bytes; unknown on either side is never the same. */
    fun same(name: String?, size: Long?, p: Photo): Boolean =
        name != null && size != null && p.displayName == name && p.sizeBytes == size

    fun isIn(name: String?, size: Long?, photos: Collection<Photo>): Boolean = photos.any { same(name, size, it) }

    /**
     * The place page's photo sections, each picture in the first section that has it only: a picture stored on two
     * things at the place (added before this check) shows once, under the thing listed first.
     */
    fun once(sections: List<List<Photo>>): List<List<Photo>> {
        val seen = HashSet<Pair<String, Long>>()
        return sections.map { list ->
            val keys = list.mapNotNull { p -> p.displayName?.let { n -> p.sizeBytes?.let { n to it } } }
            list.filter { p ->
                val k = p.displayName?.let { n -> p.sizeBytes?.let { n to it } }
                k == null || k !in seen
            }.also { seen += keys }
        }
    }
}
