package com.huly.data

import com.huly.core.Deck
import com.huly.core.Flashcard
import com.huly.core.FocusSession
import com.huly.core.Note
import com.huly.domain.LearningRepository
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private fun NoteEntity.toNote() = Note(id, title, body, label, pinned, Instant.ofEpochMilli(updatedAt))

@Singleton
class LearningRepositoryImpl @Inject constructor(private val dao: LearningDao) : LearningRepository {
    override val notes = dao.notes().map { list -> list.map { it.toNote() } }

    override val decks = combine(dao.decks(), dao.cards()) { decks, cards ->
        val byDeck = cards.groupBy { it.deckId }
        decks.map { deck ->
            Deck(
                deck.id, deck.name,
                byDeck[deck.id].orEmpty().map {
                    val due = if (it.due == 0L) LocalDate.MIN else LocalDate.ofEpochDay(it.due)
                    Flashcard(it.id, it.front, it.back, it.box, due)
                },
            )
        }
    }

    override val sessions = dao.sessions().map { list ->
        list.map { FocusSession(it.id, LocalDate.ofEpochDay(it.date), it.minutes, it.label) }
    }

    override suspend fun note(id: Long): Note? = dao.note(id)?.toNote()

    override suspend fun saveNote(note: Note): Long {
        val entity = NoteEntity(
            note.id, note.title.trim(), note.body.trimEnd(), note.label.trim(), note.pinned,
            System.currentTimeMillis(),
        )
        // The row may be gone, for example after restoring a backup while the editor was open.
        if (note.id != 0L && dao.updateNote(entity) > 0) return note.id
        return dao.insertNote(entity.copy(id = 0))
    }

    override suspend fun deleteNote(id: Long) = dao.deleteNote(id)

    override suspend fun saveDeck(id: Long, name: String) = dao.saveDeck(DeckEntity(id, name.trim()))

    override suspend fun deleteDeck(id: Long) = dao.deleteDeck(id)

    override suspend fun saveCard(deckId: Long, card: Flashcard) = dao.saveCard(
        CardEntity(card.id, deckId, card.front.trim(), card.back.trim(), card.box, card.dueDay()),
    )

    override suspend fun deleteCard(id: Long) = dao.deleteCard(id)

    override suspend fun schedule(card: Flashcard) = dao.schedule(card.id, card.box, card.dueDay())

    private fun Flashcard.dueDay() = if (due == LocalDate.MIN) 0L else due.toEpochDay()
}
