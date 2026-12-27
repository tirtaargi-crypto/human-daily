package com.huly.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeTest {
    @Test fun greetingBoundaries() {
        assertEquals("Selamat malam", greetingFor(3))
        assertEquals("Selamat pagi", greetingFor(4))
        assertEquals("Selamat siang", greetingFor(11))
        assertEquals("Selamat sore", greetingFor(17))
        assertEquals("Selamat malam", greetingFor(18))
    }

    @Test fun monthGridIsFullWeeks() {
        for (m in 1..12) {
            val cells = monthCells(YearMonth.of(2027, m))
            assertEquals(0, cells.size % 7)
            assertEquals(YearMonth.of(2027, m).lengthOfMonth(), cells.filterNotNull().size)
        }
    }

    @Test fun firstDayLandsOnItsWeekday() {
        // 1 Jan 2027 is a Friday.
        assertEquals(LocalDate.of(2027, 1, 1), monthCells(YearMonth.of(2027, 1))[4])
    }

    @Test fun weekStartsMonday() {
        val week = weekOf(LocalDate.of(2026, 12, 27))
        assertEquals(DayOfWeek.MONDAY, week.first().dayOfWeek)
        assertEquals(LocalDate.of(2026, 12, 27), week.last())
    }
}
