package com.huly.domain

import com.huly.core.Deck
import com.huly.core.Flashcard
import com.huly.core.FocusSession
import com.huly.core.Note
import com.huly.core.Phase
import com.huly.core.Pomodoro
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface LearningRepository {
    val notes: Flow<List<Note>>
    val decks: Flow<List<Deck>>
    val sessions: Flow<List<FocusSession>>

    suspend fun note(id: Long): Note?

    /** Creates the note when its id is 0. Returns its id. */
    suspend fun saveNote(note: Note): Long
    suspend fun deleteNote(id: Long)

    /** Creates the deck when [id] is 0. */
    suspend fun saveDeck(id: Long, name: String)

    /** Removes the deck and its cards. */
    suspend fun deleteDeck(id: Long)

    /** Creates the card when its id is 0. */
    suspend fun saveCard(deckId: Long, card: Flashcard)
    suspend fun deleteCard(id: Long)

    /** Stores when a reviewed card comes back. */
    suspend fun schedule(card: Flashcard)
}

interface PomodoroRepository {
    val state: StateFlow<Pomodoro>

    fun update(transform: (Pomodoro) -> Pomodoro)

    /**
     * Ends a phase whose time is up and records finished focus. Returns the phase that ended, or null.
     * Each phase is ended once, however many callers ask.
     */
    suspend fun completeDue(now: Long): Phase?
}
