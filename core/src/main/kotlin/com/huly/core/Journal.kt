package com.huly.core

import java.time.LocalDate
import java.time.YearMonth

enum class Mood(val label: String) {
    BAD("Buruk"),
    LOW("Kurang"),
    OKAY("Biasa"),
    GOOD("Baik"),
    GREAT("Hebat"),
}

data class JournalEntry(
    val date: LocalDate,
    val mood: Mood? = null,
    val story: String = "",
    val wentWell: String = "",
    val improve: String = "",
) {
    val blank get() = mood == null && story.isBlank() && wentWell.isBlank() && improve.isBlank()

    val preview: String
        get() = listOf(story, wentWell, improve).firstOrNull { it.isNotBlank() }?.trim()?.lineSequence()?.first().orEmpty()
}

data class MonthSummary(val entries: Int, val moods: Map<Mood, Int>) {
    /** The mood written down most often; the better one when two tie. */
    val common: Mood? get() = moods.entries.maxWithOrNull(compareBy({ it.value }, { it.key }))?.key
}

fun summarize(entries: List<JournalEntry>, month: YearMonth): MonthSummary {
    val inMonth = entries.filter { YearMonth.from(it.date) == month }
    return MonthSummary(inMonth.size, inMonth.mapNotNull { it.mood }.groupingBy { it }.eachCount())
}
