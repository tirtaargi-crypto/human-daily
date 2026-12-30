package com.huly.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GrowthTest {
    /** A Wednesday. */
    private val today = LocalDate.of(2027, 3, 10)

    private fun daily(vararg back: Long, created: Long = 60) = Habit(
        name = "Baca", createdOn = today.minusDays(created), checks = back.map { today.minusDays(it) }.toSet(),
    )

    @Test
    fun streakSurvivesAnUntickedToday() {
        assertEquals(3, currentStreak(daily(1, 2, 3), today))
        assertEquals(4, currentStreak(daily(0, 1, 2, 3), today))
        assertEquals(1, currentStreak(daily(0, 2, 3), today))
        assertEquals(0, currentStreak(daily(2, 3), today))
        assertEquals(0, currentStreak(daily(), today))
        assertEquals(3, bestStreak(daily(0, 5, 6, 7), today))
    }

    @Test
    fun offDaysNeitherCountNorBreak() {
        val habit = Habit(
            name = "Lari", days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), createdOn = today.minusDays(14),
            // Wed this week, Mon this week, a Tuesday that is not scheduled, Wed and Mon last week.
            checks = listOf(0L, 2L, 1L, 7L, 9L).map { today.minusDays(it) }.toSet(),
        )
        assertEquals(4, currentStreak(habit, today))
        assertEquals(4, bestStreak(habit, today))
        assertEquals(4 to 5, habitRate(habit, today))
    }

    @Test
    fun rateStartsWhenTheHabitDid() {
        assertEquals(0 to 0, habitRate(daily(created = 0), today))
        assertEquals(1 to 1, habitRate(daily(0, created = 0), today))
        assertEquals(2 to 3, habitRate(daily(1, 3, created = 3), today))
        assertEquals(1 to 29, habitRate(daily(1), today))
    }

    @Test
    fun weekdaysSurviveTheMask() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY, DayOfWeek.SUNDAY)
        assertEquals(days, maskToDays(daysToMask(days)))
        assertEquals(127, daysToMask(DayOfWeek.entries.toSet()))
    }

    @Test
    fun monthSummaryCountsOnlyThatMonth() {
        val entries = listOf(
            JournalEntry(today, Mood.GOOD, "a"),
            JournalEntry(today.minusDays(1), Mood.LOW),
            JournalEntry(today.minusDays(2), wentWell = "baris\nlain"),
            JournalEntry(today.minusDays(40), Mood.GREAT),
        )
        val march = summarize(entries, YearMonth.from(today))
        assertEquals(3, march.entries)
        assertEquals(Mood.GOOD, march.common)
        assertEquals("baris", entries[2].preview)
        assertNull(summarize(emptyList<JournalEntry>(), YearMonth.from(today)).common)
    }
}
