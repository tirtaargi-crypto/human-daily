package com.huly.core

import java.time.LocalDate
import java.time.YearMonth

fun greetingFor(hour: Int): String = when (hour) {
    in 4..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..17 -> "Selamat sore"
    else -> "Selamat malam"
}

/** Month grid, Monday first. Null marks an empty leading or trailing cell. */
fun monthCells(month: YearMonth): List<LocalDate?> {
    val lead = month.atDay(1).dayOfWeek.value - 1
    val cells = List<LocalDate?>(lead) { null } + (1..month.lengthOfMonth()).map(month::atDay)
    val trail = (7 - cells.size % 7) % 7
    return cells + List<LocalDate?>(trail) { null }
}

fun weekOf(day: LocalDate): List<LocalDate> {
    val monday = day.minusDays(day.dayOfWeek.value - 1L)
    return (0L..6L).map(monday::plusDays)
}
