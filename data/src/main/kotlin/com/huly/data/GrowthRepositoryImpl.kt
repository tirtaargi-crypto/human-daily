package com.huly.data

import com.huly.core.Habit
import com.huly.core.JournalEntry
import com.huly.core.Mood
import com.huly.core.daysToMask
import com.huly.core.maskToDays
import com.huly.domain.GrowthRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class GrowthRepositoryImpl @Inject constructor(private val dao: GrowthDao) : GrowthRepository {
    override val habits = combine(dao.habits(), dao.checks()) { habits, checks ->
        val byHabit = checks.groupBy { it.habitId }
        habits.map { habit ->
            Habit(
                habit.id, habit.name, maskToDays(habit.days), LocalDate.ofEpochDay(habit.createdOn),
                byHabit[habit.id].orEmpty().map { LocalDate.ofEpochDay(it.date) }.toSet(),
            )
        }
    }

    override val journal = dao.journal().map { list ->
        list.map {
            JournalEntry(
                LocalDate.ofEpochDay(it.date), Mood.entries.getOrNull(it.mood - 1),
                it.story, it.wentWell, it.improve,
            )
        }
    }

    override suspend fun saveHabit(habit: Habit) = dao.saveHabit(
        HabitEntity(habit.id, habit.name.trim(), daysToMask(habit.days), habit.createdOn.toEpochDay()),
    )

    override suspend fun deleteHabit(id: Long) = dao.deleteHabit(id)

    override suspend fun setCheck(id: Long, date: LocalDate, done: Boolean) {
        if (done) dao.addCheck(HabitCheckEntity(id, date.toEpochDay()))
        else dao.removeCheck(id, date.toEpochDay())
    }

    override suspend fun saveEntry(entry: JournalEntry) = dao.saveEntry(
        JournalEntity(
            entry.date.toEpochDay(), entry.mood?.let { it.ordinal + 1 } ?: 0,
            entry.story.trimEnd(), entry.wentWell.trimEnd(), entry.improve.trimEnd(),
        ),
    )

    override suspend fun deleteEntry(date: LocalDate) = dao.deleteEntry(date.toEpochDay())
}
