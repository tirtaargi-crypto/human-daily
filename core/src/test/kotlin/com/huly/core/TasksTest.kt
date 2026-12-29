package com.huly.core

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TasksTest {
    private val monday = LocalDate.of(2026, 12, 28)

    private fun at(day: LocalDate, hour: Int, minute: Int = 0): LocalDateTime = day.atTime(hour, minute)

    @Test
    fun repeatsStartOnTheirFirstDay() {
        val weekly = Task(1, "a", date = monday, repeat = Repeat.WEEKLY)
        assertFalse(weekly.occursOn(monday.minusWeeks(1)))
        assertTrue(weekly.occursOn(monday.plusWeeks(3)))
        assertFalse(weekly.occursOn(monday.plusDays(1)))
        assertTrue(Task(2, "b", date = monday, repeat = Repeat.DAILY).occursOn(monday.plusDays(40)))
        assertFalse(Task(3, "c").occursOn(monday))
    }

    @Test
    fun monthlyOnThe31stUsesTheLastDay() {
        val task = Task(1, "a", date = LocalDate.of(2027, 1, 31), repeat = Repeat.MONTHLY)
        assertTrue(task.occursOn(LocalDate.of(2027, 2, 28)))
        assertTrue(task.occursOn(LocalDate.of(2027, 3, 31)))
        assertFalse(task.occursOn(LocalDate.of(2027, 3, 28)))
    }

    @Test
    fun doneIsPerDayOnlyForRepeats() {
        val once = Task(1, "a", date = monday, doneDates = setOf(monday.plusDays(2)))
        assertTrue(once.isDone(monday))
        val daily = Task(2, "b", date = monday, repeat = Repeat.DAILY, doneDates = setOf(monday))
        assertTrue(daily.isDone(monday))
        assertFalse(daily.isDone(monday.plusDays(1)))
    }

    @Test
    fun agendaPutsOpenTimedAndImportantFirst() {
        val tasks = listOf(
            Task(1, "done", date = monday, time = 60, doneDates = setOf(monday)),
            Task(2, "no time", date = monday, priority = Priority.HIGH),
            Task(3, "late", date = monday, time = 900),
            Task(4, "early low", date = monday, time = 480, priority = Priority.LOW),
            Task(5, "early high", date = monday, time = 480, priority = Priority.HIGH),
        )
        assertEquals(listOf(5L, 4L, 3L, 2L, 1L), agenda(tasks, monday).map { it.task.id })
    }

    @Test
    fun onlyOpenOneOffTasksBecomeOverdue() {
        val tasks = listOf(
            Task(1, "open", date = monday.minusDays(2)),
            Task(2, "done", date = monday.minusDays(2), doneDates = setOf(monday)),
            Task(3, "repeat", date = monday.minusDays(2), repeat = Repeat.DAILY),
            Task(4, "today", date = monday),
        )
        assertEquals(listOf(1L), overdue(tasks, monday).map { it.task.id })
    }

    @Test
    fun nextReminderSkipsDoneDaysAndAppliesTheOffset() {
        val task = Task(1, "a", date = monday, time = 540, repeat = Repeat.DAILY, remind = 60, doneDates = setOf(monday))
        assertEquals(at(monday.plusDays(1), 8), nextReminder(listOf(task), at(monday, 6))!!.at)
    }

    @Test
    fun dayBeforeReminderRingsTheDayBefore() {
        val task = Task(1, "a", date = monday.plusDays(5), remind = 24 * 60)
        assertEquals(at(monday.plusDays(4), 8), nextReminder(listOf(task), at(monday, 6))!!.at)
    }

    @Test
    fun farOffOneTimeReminderIsStillFound() {
        val task = Task(1, "a", date = monday.plusDays(200), time = 600, remind = 0)
        assertEquals(at(monday.plusDays(200), 10), nextReminder(listOf(task), at(monday, 6))!!.at)
    }

    @Test
    fun noReminderWithoutAnOffsetOrWhenPast() {
        assertNull(nextReminder(listOf(Task(1, "a", date = monday, time = 600)), at(monday, 6)))
        assertNull(nextReminder(listOf(Task(2, "b", date = monday, time = 600, remind = 0)), at(monday, 11)))
    }

    @Test
    fun remindersAlreadyPastWhenSavedStaySilent() {
        val task = Task(1, "a", date = monday, time = 480, remind = 0, updatedAt = at(monday, 10))
        assertTrue(dueReminders(listOf(task), at(monday, 7), at(monday, 10, 5)).isEmpty())
        val older = task.copy(updatedAt = at(monday, 7, 30))
        assertEquals(1, dueReminders(listOf(older), at(monday, 7), at(monday, 10, 5)).size)
    }

    @Test
    fun anEditDoesNotHideALaterRepeat() {
        val task = Task(
            1, "a", date = monday, time = 480, repeat = Repeat.DAILY, remind = 0, updatedAt = at(monday, 12),
        )
        val due = dueReminders(listOf(task), at(monday, 7), at(monday.plusDays(1), 9))
        assertEquals(listOf(at(monday.plusDays(1), 8)), due.map { it.at })
    }
}
