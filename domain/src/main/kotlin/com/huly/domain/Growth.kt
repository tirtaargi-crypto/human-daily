package com.huly.domain

import com.huly.core.Habit
import com.huly.core.JournalEntry
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface GrowthRepository {
    val habits: Flow<List<Habit>>
    val journal: Flow<List<JournalEntry>>

    /** Creates the habit when its id is 0. Ticks are stored separately. */
    suspend fun saveHabit(habit: Habit)

    /** Removes the habit and its history. */
    suspend fun deleteHabit(id: Long)
    suspend fun setCheck(id: Long, date: LocalDate, done: Boolean)

    suspend fun saveEntry(entry: JournalEntry)
    suspend fun deleteEntry(date: LocalDate)
}
