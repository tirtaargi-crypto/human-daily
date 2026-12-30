package com.huly.core

import java.time.LocalDate

/** Days until a card returns, by how many times in a row it was remembered. */
private val INTERVALS = listOf(0L, 1L, 3L, 7L, 14L, 30L)

data class Flashcard(
    val id: Long = 0,
    val front: String,
    val back: String,
    val box: Int = 0,
    /** A new card is due at once. */
    val due: LocalDate = LocalDate.MIN,
)

data class Deck(val id: Long, val name: String, val cards: List<Flashcard> = emptyList())

enum class Grade(val label: String) { AGAIN("Lupa"), HARD("Ragu"), GOOD("Ingat") }

fun dueCards(cards: List<Flashcard>, today: LocalDate): List<Flashcard> =
    cards.filter { !it.due.isAfter(today) }.sortedWith(compareBy<Flashcard> { it.due }.thenBy { it.id })

/**
 * Leitner spacing. A forgotten card starts over and stays due today, an unsure one comes back
 * tomorrow, a remembered one waits longer each time.
 */
fun review(card: Flashcard, grade: Grade, today: LocalDate): Flashcard = when (grade) {
    Grade.AGAIN -> card.copy(box = 0, due = today)
    Grade.HARD -> card.copy(box = card.box.coerceAtLeast(1), due = today.plusDays(1))
    Grade.GOOD -> (card.box + 1).coerceAtMost(INTERVALS.lastIndex).let {
        card.copy(box = it, due = today.plusDays(INTERVALS[it]))
    }
}
