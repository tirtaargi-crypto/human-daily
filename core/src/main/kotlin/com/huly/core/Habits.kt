package com.huly.core

import java.time.DayOfWeek
import java.time.LocalDate

data class Habit(
    val id: Long = 0,
    val name: String,
    /** The weekdays it is meant to happen on. */
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val createdOn: LocalDate,
    val checks: Set<LocalDate> = emptySet(),
) {
    fun scheduledOn(date: LocalDate): Boolean = date.dayOfWeek in days
}

/** Days bit mask, Monday is the lowest bit. */
fun daysToMask(days: Set<DayOfWeek>): Int = days.fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }

fun maskToDays(mask: Int): Set<DayOfWeek> = DayOfWeek.entries.filter { mask and (1 shl (it.value - 1)) != 0 }.toSet()

/**
 * Scheduled days done in a row up to [today]. An unticked today does not break the run yet,
 * and days the habit is not scheduled on neither add to it nor break it.
 */
fun currentStreak(habit: Habit, today: LocalDate): Int {
    val first = habit.checks.minOrNull() ?: return 0
    var day = today
    var count = 0
    while (!day.isBefore(first)) {
        if (habit.scheduledOn(day)) {
            if (day in habit.checks) count++ else if (day != today) break
        }
        day = day.minusDays(1)
    }
    return count
}

fun bestStreak(habit: Habit, today: LocalDate): Int {
    var day = habit.checks.minOrNull() ?: return 0
    var run = 0
    var best = 0
    while (!day.isAfter(today)) {
        if (habit.scheduledOn(day)) {
            if (day in habit.checks) run++ else if (day != today) run = 0
            best = maxOf(best, run)
        }
        day = day.plusDays(1)
    }
    return best
}

/**
 * Done and scheduled days over the last [days], counting from when the habit began.
 * Today only counts once it is ticked.
 */
fun habitRate(habit: Habit, today: LocalDate, days: Int = 30): Pair<Int, Int> {
    val began = minOf(habit.createdOn, habit.checks.minOrNull() ?: habit.createdOn)
    val from = maxOf(today.minusDays(days - 1L), began)
    var done = 0
    var planned = 0
    var day = from
    while (!day.isAfter(today)) {
        if (habit.scheduledOn(day)) {
            val ticked = day in habit.checks
            if (ticked) done++
            if (ticked || day != today) planned++
        }
        day = day.plusDays(1)
    }
    return done to planned
}
