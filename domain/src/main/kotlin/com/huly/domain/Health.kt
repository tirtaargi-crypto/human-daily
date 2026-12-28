package com.huly.domain

import com.huly.core.HealthProfile
import com.huly.core.WorkoutLog
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class WaterDay(val date: LocalDate, val ml: Int)

/** [date] is the morning of waking. [bed] and [wake] are minutes after midnight. */
data class SleepLog(val date: LocalDate, val bed: Int, val wake: Int, val quality: Int)

/** [profile] stays null until the user has filled it in. */
data class HealthSettings(val profile: HealthProfile? = null, val waterTargetMl: Int = 2000)

interface HealthSettingsRepository {
    val settings: StateFlow<HealthSettings>
    fun update(transform: (HealthSettings) -> HealthSettings)
}

interface HealthRepository {
    val workouts: Flow<List<WorkoutLog>>
    val water: Flow<List<WaterDay>>
    val sleep: Flow<List<SleepLog>>

    suspend fun logWorkout(log: WorkoutLog)
    suspend fun deleteWorkout(id: Long)
    suspend fun addWater(date: LocalDate, deltaMl: Int)
    suspend fun saveSleep(log: SleepLog)
    suspend fun deleteSleep(date: LocalDate)
}
