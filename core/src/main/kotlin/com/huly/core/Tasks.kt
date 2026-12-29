package com.huly.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class Priority(val label: String) { LOW("Rendah"), NORMAL("Sedang"), HIGH("Tinggi") }

enum class Repeat(val label: String) {
    NONE("Sekali"), DAILY("Tiap hari"), WEEKLY("Tiap minggu"), MONTHLY("Tiap bulan")
}

/** Offsets a reminder can have, in minutes before the task. */
val REMINDER_CHOICES: List<Pair<Int, String>> =
    listOf(0 to "Tepat waktu", 10 to "10 menit sebelum", 60 to "1 jam sebelum", 24 * 60 to "1 hari sebelum")

/** The hour used for reminders of tasks that have a date but no time. */
private val DEFAULT_TIME: LocalTime = LocalTime.of(8, 0)

data class Subtask(val id: Long, val title: String, val done: Boolean)

data class Task(
    /** 0 for a task that is not saved yet. */
    val id: Long,
    val title: String,
    val note: String = "",
    /** First day it is due. Null for a task without a date, which cannot repeat or remind. */
    val date: LocalDate? = null,
    /** Minutes after midnight. */
    val time: Int? = null,
    val priority: Priority = Priority.NORMAL,
    val repeat: Repeat = Repeat.NONE,
    /** Minutes before the task, or null for no reminder. */
    val remind: Int? = null,
    /** Days on which it was ticked off. A task that does not repeat is done once this is not empty. */
    val doneDates: Set<LocalDate> = emptySet(),
    val subtasks: List<Subtask> = emptyList(),
    /** Last edit. Reminders that were already past at that moment stay silent. */
    val updatedAt: LocalDateTime = LocalDateTime.MIN,
)

fun Task.occursOn(day: LocalDate): Boolean {
    val start = date ?: return false
    if (day < start) return false
    return when (repeat) {
        Repeat.NONE -> day == start
        Repeat.DAILY -> true
        Repeat.WEEKLY -> day.dayOfWeek == start.dayOfWeek
        // A task on the 31st falls on the last day of shorter months.
        Repeat.MONTHLY -> day.dayOfMonth == minOf(start.dayOfMonth, day.lengthOfMonth())
    }
}

fun Task.isDone(day: LocalDate): Boolean = if (repeat == Repeat.NONE) doneDates.isNotEmpty() else day in doneDates

/** One task on one day. */
data class Occurrence(val task: Task, val day: LocalDate) {
    val done: Boolean get() = task.isDone(day)
}

private val byTimeThenPriority =
    compareBy<Occurrence> { it.done }
        .thenBy { it.task.time ?: Int.MAX_VALUE }
        .thenByDescending { it.task.priority }
        .thenBy { it.task.id }

fun agenda(tasks: List<Task>, day: LocalDate): List<Occurrence> =
    tasks.filter { it.occursOn(day) }.map { Occurrence(it, day) }.sortedWith(byTimeThenPriority)

/** One-off tasks that are past their day and still open. Missed repeats are not carried over. */
fun overdue(tasks: List<Task>, today: LocalDate): List<Occurrence> = tasks
    .filter { it.repeat == Repeat.NONE && it.date != null && it.date < today && it.doneDates.isEmpty() }
    .map { Occurrence(it, it.date!!) }
    .sortedBy { it.day }

/** Days among [days] that still have something to do. */
fun busyDays(tasks: List<Task>, days: List<LocalDate>): Set<LocalDate> =
    days.filter { day -> tasks.any { it.occursOn(day) && !it.isDone(day) } }.toSet()

data class Reminder(val at: LocalDateTime, val occurrence: Occurrence)

private fun Task.reminderAt(day: LocalDate): LocalDateTime {
    val clock = time?.let { LocalTime.of(it / 60, it % 60) } ?: DEFAULT_TIME
    return day.atTime(clock).minusMinutes((remind ?: 0).toLong())
}

/** The first reminder of a task that is later than [after] and not earlier than [notBefore]. */
private fun Task.upcomingReminder(after: LocalDateTime, notBefore: LocalDateTime = after): Reminder? {
    val start = date ?: return null
    if (remind == null) return null
    // Two months and a day covers the longest gap between repeats, including a day of notice.
    var day = maxOf(start, after.toLocalDate())
    repeat(63) {
        val at = reminderAt(day)
        if (at > after && at >= notBefore && occursOn(day) && !isDone(day)) return Reminder(at, Occurrence(this, day))
        day = day.plusDays(1)
    }
    return null
}

/** When the next alarm has to ring. */
fun nextReminder(tasks: List<Task>, after: LocalDateTime): Reminder? =
    tasks.mapNotNull { it.upcomingReminder(after) }.minByOrNull { it.at }

/** Reminders that fell due later than [after] and no later than [until]. */
fun dueReminders(tasks: List<Task>, after: LocalDateTime, until: LocalDateTime): List<Reminder> = tasks
    .mapNotNull { it.upcomingReminder(after, notBefore = it.updatedAt.withSecond(0).withNano(0)) }
    .filter { it.at <= until }
    .sortedBy { it.at }
