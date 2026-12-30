package com.huly.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huly.core.DayValues
import com.huly.core.Habit
import com.huly.core.JournalEntry
import com.huly.core.TxType
import com.huly.core.dayValues
import com.huly.core.sleepMinutes
import com.huly.domain.FinanceRepository
import com.huly.domain.GrowthRepository
import com.huly.domain.HealthRepository
import com.huly.domain.LearningRepository
import com.huly.domain.SavingsGoal
import com.huly.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Every number here comes from a stored record, keyed by the day it belongs to. */
data class InsightsData(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val tasksDone: DayValues = emptyMap(),
    val habits: List<Habit> = emptyList(),
    val habitTicks: DayValues = emptyMap(),
    val journal: List<JournalEntry> = emptyList(),
    val focus: DayValues = emptyMap(),
    val focusSessions: DayValues = emptyMap(),
    val noteEdits: DayValues = emptyMap(),
    val workouts: DayValues = emptyMap(),
    val workoutMinutes: DayValues = emptyMap(),
    val water: DayValues = emptyMap(),
    val sleep: DayValues = emptyMap(),
    val expense: DayValues = emptyMap(),
    val income: DayValues = emptyMap(),
    val goals: List<SavingsGoal> = emptyList(),
) {
    /** True before anything at all has been recorded. */
    val empty: Boolean
        get() = listOf(tasksDone, habitTicks, focus, noteEdits, workouts, water, sleep, expense, income)
            .all { it.isEmpty() } && journal.isEmpty() && habits.isEmpty() && goals.isEmpty()
}

@HiltViewModel
class InsightsViewModel @Inject constructor(
    tasks: TaskRepository,
    growth: GrowthRepository,
    learning: LearningRepository,
    finance: FinanceRepository,
    health: HealthRepository,
) : ViewModel() {
    private val zone = ZoneId.systemDefault()

    private val done = combine(tasks.tasks, growth.habits, growth.journal) { list, habits, journal ->
        InsightsData(
            tasksDone = dayValues(list.flatMap { it.doneDates }.map { it to 1L }),
            habits = habits,
            habitTicks = dayValues(habits.flatMap { it.checks }.map { it to 1L }),
            journal = journal,
        )
    }
    private val study = combine(learning.sessions, learning.notes) { sessions, notes ->
        InsightsData(
            focus = dayValues(sessions.map { it.date to it.minutes.toLong() }),
            focusSessions = dayValues(sessions.map { it.date to 1L }),
            noteEdits = dayValues(notes.map { it.updatedAt.atZone(zone).toLocalDate() to 1L }),
        )
    }
    private val body = combine(health.workouts, health.water, health.sleep) { workouts, water, sleep ->
        InsightsData(
            workouts = dayValues(workouts.map { it.date to 1L }),
            workoutMinutes = dayValues(workouts.map { it.date to it.minutes.toLong() }),
            water = dayValues(water.filter { it.ml > 0 }.map { it.date to it.ml.toLong() }),
            sleep = dayValues(sleep.map { it.date to sleepMinutes(it.bed, it.wake).toLong() }),
        )
    }
    private val money = combine(finance.transactions, finance.goals) { transactions, goals ->
        InsightsData(
            expense = dayValues(transactions.filter { it.type == TxType.EXPENSE }.map { it.date to it.amount }),
            income = dayValues(transactions.filter { it.type == TxType.INCOME }.map { it.date to it.amount }),
            goals = goals,
        )
    }

    val data: StateFlow<InsightsData> = combine(done, study, body, money) { a, b, c, d ->
        a.copy(
            loading = false,
            focus = b.focus, focusSessions = b.focusSessions, noteEdits = b.noteEdits,
            workouts = c.workouts, workoutMinutes = c.workoutMinutes, water = c.water, sleep = c.sleep,
            expense = d.expense, income = d.income, goals = d.goals,
        )
    }
        .catch { emit(InsightsData(loading = false, failed = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), InsightsData())
}
