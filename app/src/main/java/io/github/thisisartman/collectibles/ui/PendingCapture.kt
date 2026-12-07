package io.github.thisisartman.collectibles.ui

/**
 * A camera capture waiting for its photo, saved as text while the camera is open (FR-9b): "findId|uri|1" when the find
 * was made only for this photo (S24 run, finding 7), "findId|uri|0" otherwise. Text saved by 0.8.1 ("findId|uri") reads
 * as a find that was already there.
 */
data class PendingCapture(val findId: String, val uri: String, val newFind: Boolean) {
    fun text() = "$findId|$uri|${if (newFind) 1 else 0}"

    companion object {
        fun parse(text: String): PendingCapture {
            val findId = text.substringBefore('|')
            val rest = text.substringAfter('|')
            val flag = rest.substringAfterLast('|', "")
            return if (flag == "0" || flag == "1") PendingCapture(findId, rest.substringBeforeLast('|'), flag == "1")
            else PendingCapture(findId, rest, false)
        }
    }
}
