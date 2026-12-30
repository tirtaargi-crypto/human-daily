package com.huly.app

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huly.domain.FinanceRepository
import com.huly.domain.GrowthRepository
import com.huly.domain.HealthRepository
import com.huly.domain.HealthSettingsRepository
import com.huly.domain.LearningRepository
import com.huly.domain.TaskRepository
import com.huly.feature.home.HomeUi
import com.huly.feature.productivity.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Gathers what Home summarizes from every module, and carries its few quick actions back. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val tasks: TaskRepository,
    private val growth: GrowthRepository,
    learning: LearningRepository,
    finance: FinanceRepository,
    private val health: HealthRepository,
    healthSettings: HealthSettingsRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val message = MutableStateFlow<String?>(null)

    private val daily = combine(tasks.tasks, growth.habits, growth.journal) { list, habits, journal ->
        HomeUi(tasks = list, habits = habits, journalDays = journal.map { it.date }.toSet())
    }
    private val study = combine(learning.decks, learning.sessions, ::Pair)
    private val money = combine(finance.transactions, finance.budgets, ::Pair)
    private val body = combine(health.water, health.workouts, healthSettings.settings, ::Triple)

    val ui: StateFlow<HomeUi> =
        combine(daily, study, money, body, message) { base, (decks, sessions), (transactions, budgets), vitals, note ->
            val (water, workouts, settings) = vitals
            base.copy(
                loading = false,
                decks = decks,
                sessions = sessions,
                transactions = transactions,
                budgets = budgets,
                water = water,
                waterTarget = settings.waterTargetMl,
                workouts = workouts,
                message = note,
            )
        }
            .catch { emit(HomeUi(loading = false, failed = true)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUi())

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            message.value = null
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message.value = "Gagal menyimpan. Coba lagi."
            }
        }
    }

    fun setTaskDone(id: Long, done: Boolean) = write {
        tasks.setDone(id, LocalDate.now(), done)
        ReminderScheduler.refresh(context)
    }

    fun setHabitDone(id: Long, done: Boolean) = write { growth.setCheck(id, LocalDate.now(), done) }

    fun addWater() = write { health.addWater(LocalDate.now(), 250) }
}
