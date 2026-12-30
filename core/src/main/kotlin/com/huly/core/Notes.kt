package com.huly.core

import java.time.Instant

data class Note(
    val id: Long = 0,
    val title: String = "",
    val body: String = "",
    val label: String = "",
    val pinned: Boolean = false,
    val updatedAt: Instant = Instant.EPOCH,
) {
    val blank get() = title.isBlank() && body.isBlank()

    /** What a list shows: the title, or the first written line when there is none. */
    val heading: String get() = title.trim().ifEmpty { body.trim().lineSequence().firstOrNull().orEmpty() }
}

fun noteLabels(notes: List<Note>): List<String> =
    notes.map { it.label.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }

/** Pinned first, then newest. [label] narrows to one label, [query] searches title, text and label. */
fun visibleNotes(notes: List<Note>, query: String, label: String?): List<Note> {
    val needle = query.trim().lowercase()
    return notes
        .filter { label == null || it.label.trim().equals(label, ignoreCase = true) }
        .filter { note -> needle.isEmpty() || listOf(note.title, note.body, note.label).any { needle in it.lowercase() } }
        .sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.updatedAt })
}
