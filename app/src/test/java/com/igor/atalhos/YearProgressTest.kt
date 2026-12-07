package com.igor.atalhos

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class YearProgressTest {
    private fun p(y: Int, m: Int, d: Int) = yearProgress(LocalDate.of(y, m, d))

    @Test fun commonYearDaysAndPercent() {
        assertEquals(365, p(2026, 1, 1).daysInYear)
        assertEquals(1, p(2026, 1, 1).dayOfYear)
        assertEquals(0, p(2026, 1, 1).percent)
        // 7 de dezembro de 2026 = dia 341 → 93%
        assertEquals(341, p(2026, 12, 7).dayOfYear)
        assertEquals(93, p(2026, 12, 7).percent)
        assertEquals("2026 · 93%", p(2026, 12, 7).lockText)
        assertEquals("93%", p(2026, 12, 7).percentText)
        assertEquals(365, p(2026, 12, 31).dayOfYear)
        assertEquals(100, p(2026, 12, 31).percent)
    }

    @Test fun leapYear() {
        assertEquals(366, p(2024, 1, 1).daysInYear)
        assertEquals(60, p(2024, 2, 29).dayOfYear)
        assertEquals(366, p(2024, 12, 31).dayOfYear)
        assertEquals(100, p(2024, 12, 31).percent)
        assertEquals(367 - 1, p(2028, 12, 31).dayOfYear)
        // 2100 não é bissexto (divisível por 100 e não por 400); 2000 é
        assertEquals(365, p(2100, 6, 1).daysInYear)
        assertEquals(366, p(2000, 6, 1).daysInYear)
        // 31 dez em ano bissexto: 366/366; 30 dez: 365*100/366 = 99
        assertEquals(99, p(2024, 12, 30).percent)
    }

    @Test fun percentNeverExceeds100AndIsMonotonic() {
        for (year in listOf(2024, 2025, 2026)) {
            var prev = -1
            var d = LocalDate.of(year, 1, 1)
            while (d.year == year) {
                val pc = yearProgress(d).percent
                assert(pc in 0..100) { "$d $pc" }
                assert(pc >= prev)
                prev = pc
                d = d.plusDays(1)
            }
            assertEquals(100, prev)
        }
    }

    @Test fun nextMidnightIsJustAfterMidnight() {
        val now = LocalDateTime.of(2026, 12, 7, 16, 37)
        val next = java.time.Instant.ofEpochMilli(YearAlarms.nextMidnightMillis(now)).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
        assertEquals(LocalDateTime.of(2026, 12, 8, 0, 0, 30), next)
        val late = LocalDateTime.of(2026, 12, 31, 23, 59, 59)
        val n2 = java.time.Instant.ofEpochMilli(YearAlarms.nextMidnightMillis(late)).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
        assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0, 30), n2)
    }

    @Test fun weeksForLockStrip() {
        assertEquals(53, p(2026, 12, 7).weeksInYear)
        assertEquals(53, p(2024, 1, 1).weeksInYear)
        assertEquals(1, p(2026, 1, 1).elapsedWeeks)
        assertEquals(1, p(2026, 1, 7).elapsedWeeks)
        assertEquals(2, p(2026, 1, 8).elapsedWeeks)
        assertEquals(49, p(2026, 12, 7).elapsedWeeks)
        assertEquals(53, p(2026, 12, 31).elapsedWeeks)
        assertEquals(53, p(2024, 12, 31).elapsedWeeks)
    }
}
