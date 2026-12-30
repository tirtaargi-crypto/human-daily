package com.huly.core

import java.time.LocalDate

/** Rolling windows that end today, so each has a previous window of the same length to compare with. */
enum class Period(val label: String, val days: Int) {
    DAY("Hari ini", 1),
    WEEK("7 hari", 7),
    MONTH("30 hari", 30),
}

/** A total per day. Days without a record are absent, which is not the same as zero. */
typealias DayValues = Map<LocalDate, Long>

fun dayValues(records: Iterable<Pair<LocalDate, Long>>): DayValues =
    records.groupingBy { it.first }.fold(0L) { sum, record -> sum + record.second }

/** The window [back] periods ago; 0 is the current one. */
fun Period.window(today: LocalDate, back: Int = 0): ClosedRange<LocalDate> {
    val end = today.minusDays(back.toLong() * days)
    return end.minusDays(days - 1L)..end
}

private fun DayValues.within(range: ClosedRange<LocalDate>) = filterKeys { it in range }

fun DayValues.total(range: ClosedRange<LocalDate>): Long = within(range).values.sum()

/** Average over the days that have a record, or null when none does. */
fun DayValues.average(range: ClosedRange<LocalDate>): Long? {
    val values = within(range).values
    return if (values.isEmpty()) null else values.sum() / values.size
}

/**
 * Bars for a chart, oldest first, each keyed by its first day. A single day and a week show seven
 * daily bars; thirty days show six bars of five days each.
 */
fun DayValues.trend(period: Period, today: LocalDate): List<Pair<LocalDate, Long>> {
    val step = if (period == Period.MONTH) 5 else 1
    val bars = if (period == Period.MONTH) 6 else 7
    return (bars - 1 downTo 0).map { back ->
        val end = today.minusDays(back.toLong() * step)
        val start = end.minusDays(step - 1L)
        start to total(start..end)
    }
}

/**
 * Habit ticks against what was scheduled in [range]. A habit counts from when it began, and today
 * only counts once ticked, matching [habitRate].
 */
fun habitProgress(habits: List<Habit>, range: ClosedRange<LocalDate>, today: LocalDate): Pair<Int, Int> {
    var done = 0
    var planned = 0
    for (habit in habits) {
        val began = minOf(habit.createdOn, habit.checks.minOrNull() ?: habit.createdOn)
        var day = maxOf(range.start, began)
        while (!day.isAfter(minOf(range.endInclusive, today))) {
            if (habit.scheduledOn(day)) {
                val ticked = day in habit.checks
                if (ticked) done++
                if (ticked || day != today) planned++
            }
            day = day.plusDays(1)
        }
    }
    return done to planned
}
