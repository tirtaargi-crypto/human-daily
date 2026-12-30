package com.huly.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IntegrationTest {
    private val today = LocalDate.of(2027, 3, 10)
    private fun ago(days: Long) = today.minusDays(days)

    @Test
    fun hiddenBlocksAndModulesLeaveHome() {
        val layout = HomeLayout().setShown(HomeSection.WEEK, false)
        val shown = layout.visible(setOf(AppModule.ISLAMIC))
        assertEquals(HomeSection.entries.size - 3, shown.size)
        assertEquals(HomeSection.AGENDA, shown.first())
        assertEquals(listOf(Shortcut.TRANSACTION, Shortcut.NOTE, Shortcut.JOURNAL),
            layout.shownShortcuts(setOf(AppModule.PRODUCTIVITY)))
    }

    @Test
    fun blocksMoveAndStopAtTheEnds() {
        val layout = HomeLayout()
        assertEquals(HomeSection.PRAYER, layout.move(HomeSection.PRAYER, -1).order.first())
        assertEquals(layout, layout.move(HomeSection.WEEK, -1))
        assertEquals(layout, layout.move(HomeSection.READING, 1))
        assertEquals(HomeSection.entries.size, layout.move(HomeSection.WEEK, 3).order.distinct().size)
    }

    @Test
    fun noMoreThanFourShortcuts() {
        val full = HomeLayout()
        assertEquals(full, full.toggle(Shortcut.QURAN))
        val swapped = full.toggle(Shortcut.TASK).toggle(Shortcut.QURAN)
        assertEquals(listOf(Shortcut.TRANSACTION, Shortcut.NOTE, Shortcut.JOURNAL, Shortcut.QURAN), swapped.shortcuts)
    }

    @Test
    fun storedLayoutSurvivesUnknownAndMissingNames() {
        val layout = HomeLayout().move(HomeSection.READING, -8).setShown(HomeSection.FINANCE, false)
            .toggle(Shortcut.NOTE)
        assertEquals(
            layout,
            decodeLayout(encodeNames(layout.order), encodeNames(layout.hidden), encodeNames(layout.shortcuts)),
        )
        assertEquals(HomeLayout(), decodeLayout(null, null, null))
        val old = decodeLayout("HABITS,GONE,WEEK", "GONE", "")
        assertEquals(listOf(HomeSection.HABITS, HomeSection.WEEK, HomeSection.PRAYER), old.order.take(3))
        assertEquals(HomeSection.entries.size, old.order.size)
        assertEquals(emptyList<Shortcut>(), old.shortcuts)
        assertEquals(setOf(AppModule.HEALTH), decodeModules("HEALTH,NOPE"))
    }

    @Test
    fun windowsDoNotOverlap() {
        assertEquals(today..today, Period.DAY.window(today))
        assertEquals(ago(6)..today, Period.WEEK.window(today))
        assertEquals(ago(13)..ago(7), Period.WEEK.window(today, 1))
        assertEquals(ago(59)..ago(30), Period.MONTH.window(today, 1))
    }

    @Test
    fun totalsAveragesAndBarsUseOnlyRecords() {
        val values = dayValues(listOf(today to 10L, today to 5L, ago(2) to 9L, ago(8) to 100L, ago(29) to 1L))
        assertEquals(24L, values.total(Period.WEEK.window(today)))
        assertEquals(12L, values.average(Period.WEEK.window(today)))
        assertNull(values.average(Period.DAY.window(ago(1))))
        val week = values.trend(Period.WEEK, today)
        assertEquals(7, week.size)
        assertEquals(today to 15L, week.last())
        assertEquals(24L, week.sumOf { it.second })
        val month = values.trend(Period.MONTH, today)
        assertEquals(6, month.size)
        assertEquals(ago(29), month.first().first)
        assertEquals(125L, month.sumOf { it.second })
    }

    @Test
    fun habitProgressSkipsOffDaysAndAnOpenToday() {
        val daily = Habit(name = "a", createdOn = ago(2), checks = setOf(ago(1)))
        val fresh = Habit(name = "b", createdOn = today, checks = setOf(today))
        assertEquals(2 to 3, habitProgress(listOf(daily, fresh), Period.WEEK.window(today), today))
        assertEquals(1 to 1, habitProgress(listOf(daily, fresh), Period.DAY.window(today), today))
        assertEquals(0 to 0, habitProgress(listOf(daily), Period.WEEK.window(today, 1), today))
    }
}
