package com.huly.core

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningTest {
    private val today = LocalDate.of(2027, 3, 10)

    @Test
    fun notesAreFilteredAndPinnedFirst() {
        val notes = listOf(
            Note(1, "Belanja", "susu", "Rumah", updatedAt = Instant.ofEpochSecond(30)),
            Note(2, "", "Rumus fisika\nbaris dua", "Kuliah", updatedAt = Instant.ofEpochSecond(20)),
            Note(3, "Ide", "aplikasi", "kuliah", pinned = true, updatedAt = Instant.ofEpochSecond(10)),
        )
        assertEquals(listOf(3L, 1L, 2L), visibleNotes(notes, "", null).map { it.id })
        assertEquals(listOf(3L, 2L), visibleNotes(notes, "", "Kuliah").map { it.id })
        assertEquals(listOf(2L), visibleNotes(notes, "FISIKA", null).map { it.id })
        assertEquals(2, noteLabels(notes).size)
        assertEquals("Rumus fisika", notes[1].heading)
    }

    @Test
    fun rememberedCardsWaitLonger() {
        var card = Flashcard(1, "a", "b")
        assertEquals(listOf(card), dueCards(listOf(card), today))
        val waits = (1..7).map {
            card = review(card, Grade.GOOD, today)
            card.due.toEpochDay() - today.toEpochDay()
        }
        assertEquals(listOf(1L, 3L, 7L, 14L, 30L, 30L, 30L), waits)
        assertTrue(dueCards(listOf(card), today).isEmpty())

        val forgotten = review(card, Grade.AGAIN, today)
        assertEquals(0, forgotten.box)
        assertEquals(today, forgotten.due)
        assertEquals(today.plusDays(1), review(card, Grade.HARD, today).due)
    }

    @Test
    fun timerRunsPausesAndResumes() {
        val start = Pomodoro().start(1_000)
        assertTrue(start.running)
        assertEquals(25 * 60_000L, start.remaining(1_000))
        val paused = start.pause(61_000)
        assertTrue(paused.paused)
        assertEquals(24 * 60_000L, paused.remaining(999_999))
        val resumed = paused.start(100_000)
        assertEquals(100_000 + 24 * 60_000L, resumed.endsAt)
        assertEquals(resumed, resumed.start(200_000))
        assertTrue(resumed.isDue(resumed.endsAt!!))
        assertTrue(!resumed.isDue(resumed.endsAt!! - 1))
        assertTrue(resumed.reset().idle)
    }

    @Test
    fun longBreakAfterFourFocusSessions() {
        var timer = Pomodoro()
        val breaks = (1..4).map {
            timer = timer.finish()
            val rest = timer.phase
            timer = timer.finish()
            assertEquals(Phase.FOCUS, timer.phase)
            rest
        }
        assertEquals(List(3) { Phase.SHORT_BREAK } + Phase.LONG_BREAK, breaks)
        assertEquals(0, timer.round)
    }

    @Test
    fun skippedFocusDoesNotCount() {
        val skipped = Pomodoro(round = 3).skip()
        assertEquals(Phase.SHORT_BREAK, skipped.phase)
        assertEquals(3, skipped.round)
        assertEquals(Phase.FOCUS, skipped.skip().phase)
        assertEquals("25.00", countdownText(25 * 60_000L))
        assertEquals("00.01", countdownText(1))
        assertEquals("00.00", countdownText(0))
    }

    @Test
    fun focusIsSummedPerDay() {
        val sessions = listOf(
            FocusSession(1, today, 25, ""),
            FocusSession(2, today, 25, ""),
            FocusSession(3, today.minusDays(2), 50, ""),
            FocusSession(4, today.minusDays(20), 25, ""),
        )
        val week = focusByDay(sessions, today)
        assertEquals(7, week.size)
        assertEquals(today to 50, week.last())
        assertEquals(100, week.sumOf { it.second })
        assertNull(week.firstOrNull { it.first == today.minusDays(20) })
    }
}
