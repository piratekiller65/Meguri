package io.github.thisisartman.collectibles.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/** The Timeline's days (#301): finds grouped by the local day, newest day first, newest find first within a day. */
class TimelineDaysTest {
    private val tokyo = TimeZone.getTimeZone("Asia/Tokyo")

    private fun at(day: Int, hour: Int, minute: Int = 0): Long = Calendar.getInstance(tokyo).apply {
        clear(); set(2026, Calendar.NOVEMBER, day, hour, minute)
    }.timeInMillis

    @Test fun `finds group by day, newest day and newest find first`() {
        val finds = listOf("a" to at(28, 9), "b" to at(30, 8), "c" to at(28, 17), "d" to at(30, 21))
        val days = TimelineDays.byDay(finds, { it.second }, tokyo)
        assertEquals(listOf(at(30, 0), at(28, 0)), days.map { it.start })
        assertEquals(listOf("d", "b"), days[0].entries.map { it.first })
        assertEquals(listOf("c", "a"), days[1].entries.map { it.first })
    }

    @Test fun `just before and just after midnight are two days`() {
        val finds = listOf("late" to at(29, 23, 59), "early" to at(30, 0, 0))
        val days = TimelineDays.byDay(finds, { it.second }, tokyo)
        assertEquals(2, days.size)
        assertEquals(listOf("early"), days[0].entries.map { it.first })
        assertEquals(listOf("late"), days[1].entries.map { it.first })
    }

    @Test fun `no finds, no days`() {
        assertEquals(0, TimelineDays.byDay(emptyList<Pair<String, Long>>(), { it.second }, tokyo).size)
    }
}
