package io.github.thisisartman.collectibles.ui

import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

/**
 * A guard without a device (there are no Compose UI tests here): NavigationBar's row has only a minimum height, so a
 * bar item that fills the height makes the bar take the whole screen and the page goes blank above a bar drawn
 * mid-screen (2026-11-06 and again on the Poco, 2026-11-29). The bar's items must never use fillMaxHeight.
 */
class BottomBarLayoutTest {
    private fun source(name: String): String {
        val candidates = listOf("src/main/java/io/github/thisisartman/collectibles/ui/$name", "app/src/main/java/io/github/thisisartman/collectibles/ui/$name")
        return candidates.map { File(it) }.first { it.exists() }.readText()
    }

    @Test fun `bottom bar items never fill the height`() {
        val code = source("BottomBar.kt").lines().filterNot { it.trimStart().startsWith("//") }.joinToString("\n")
        assertFalse("BottomBar.kt uses fillMaxHeight", code.contains("fillMaxHeight"))
    }
}
