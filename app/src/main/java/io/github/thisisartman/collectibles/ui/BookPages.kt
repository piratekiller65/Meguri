package io.github.thisisartman.collectibles.ui

import androidx.navigation.NavHostController

/** A page inside My book: a category, one of its collections, a line's stamp book, the Timeline, or one item. */
sealed interface BookPage {
    data class Kind(val key: String) : BookPage
    data class Group(val kind: String, val group: String) : BookPage
    data class Line(val id: String) : BookPage
    data class Item(val id: String) : BookPage
    data object Timeline : BookPage
}

/** On a phone each page inside My book is a page of its own, as before. */
fun NavHostController.openBookPage(page: BookPage) = when (page) {
    is BookPage.Kind -> openKind(page.key)
    is BookPage.Group -> openGroup(page.kind, page.group)
    is BookPage.Line -> openLine(page.id)
    is BookPage.Item -> openItem(page.id)
    BookPage.Timeline -> navigate("timeline")
}

/**
 * The pages open in My book's tablet sheet (#301, owner 2026-12-01): everything inside My book opens in the sheet, the
 * right pane sideways and in place upright, and Back steps out one level at a time. The stack's first page is the one
 * chosen from My book's list (a category or the Timeline); the rest were opened from inside it.
 */
object BookPages {
    /** Keys hold ':' ("custom:…", "p:…", "l:…"), so the parts are split by a character no key has. */
    private const val SEP = '\u001F'

    fun encode(stack: List<BookPage>): String = stack.joinToString("\n") { p ->
        when (p) {
            is BookPage.Kind -> "k$SEP${p.key}"
            is BookPage.Group -> "g$SEP${p.kind}$SEP${p.group}"
            is BookPage.Line -> "l$SEP${p.id}"
            is BookPage.Item -> "i$SEP${p.id}"
            BookPage.Timeline -> "t"
        }
    }

    fun decode(text: String): List<BookPage> = if (text.isEmpty()) emptyList() else text.split('\n').mapNotNull { line ->
        val parts = line.split(SEP)
        when (parts[0]) {
            "k" -> parts.getOrNull(1)?.let { BookPage.Kind(it) }
            "g" -> if (parts.size >= 3) BookPage.Group(parts[1], parts[2]) else null
            "l" -> parts.getOrNull(1)?.let { BookPage.Line(it) }
            "i" -> parts.getOrNull(1)?.let { BookPage.Item(it) }
            "t" -> BookPage.Timeline
            else -> null
        }
    }

    /**
     * The pages to show: [stack] while its first page still exists (a category of your own can be removed while it is
     * open). Sideways with nothing chosen, the first category shows beside the list ([WideLayout.paneDetail]).
     */
    fun shown(stack: List<BookPage>, kinds: List<String>, portrait: Boolean): List<BookPage> {
        val root = stack.firstOrNull()
        if (root != null && (root !is BookPage.Kind || root.key in kinds)) return stack
        return listOfNotNull(WideLayout.paneDetail<String>(null, kinds, portrait)?.let { BookPage.Kind(it) })
    }

    /** A tap on My book's list starts over from that page. */
    fun choose(page: BookPage): List<BookPage> = listOf(page)

    /** A tap inside a page opens the next one on top of what [shown] shows. */
    fun push(shown: List<BookPage>, page: BookPage): List<BookPage> = shown + page

    /**
     * One step of Back, or null when Back leaves My book: upright out of any page to the list, sideways only out of an
     * inner page, since the list is on screen beside the first one ([WideLayout.paneBackInside]).
     */
    fun back(shown: List<BookPage>, portrait: Boolean): List<BookPage>? =
        if (WideLayout.paneBackInside(portrait, pageOpen = shown.isNotEmpty(), innerPage = shown.size > 1)) shown.dropLast(1) else null
}
