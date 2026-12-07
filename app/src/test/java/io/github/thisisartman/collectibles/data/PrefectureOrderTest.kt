package io.github.thisisartman.collectibles.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** Review R3 (#324): prefectures in Japan's standard order, no prefecture last. */
class PrefectureOrderTest {
    @Test fun standardOrderNotCodePoints() {
        val got = listOf("新潟県", "", "東京都", "埼玉県", "茨城県").sortedWith(Prefectures.ORDER)
        assertEquals(listOf("茨城県", "埼玉県", "東京都", "新潟県", ""), got)
    }

    @Test fun fortySevenUniqueAndShortNamesFindTheirPlace() {
        assertEquals(47, Prefectures.JIS.toSet().size)
        assertEquals(listOf("東京", "新潟"), listOf("新潟", "東京").sortedWith(Prefectures.ORDER))
    }
}
