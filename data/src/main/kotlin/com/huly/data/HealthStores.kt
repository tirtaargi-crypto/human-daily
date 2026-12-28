package com.huly.data

import android.content.Context
import com.huly.core.AgeGroup
import com.huly.core.BodyArea
import com.huly.core.Effort
import com.huly.core.FitnessLevel
import com.huly.core.HealthProfile
import com.huly.core.WorkoutLog
import com.huly.domain.HealthRepository
import com.huly.domain.HealthSettings
import com.huly.domain.HealthSettingsRepository
import com.huly.domain.SleepLog
import com.huly.domain.WaterDay
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

@Singleton
class HealthRepositoryImpl @Inject constructor(private val dao: HealthDao) : HealthRepository {
    override val workouts = dao.workouts().map { list ->
        list.map {
            val effort = Effort.entries.firstOrNull { e -> e.name == it.effort } ?: Effort.RIGHT
            WorkoutLog(it.id, LocalDate.ofEpochDay(it.date), it.minutes, it.exercises, it.sets, effort)
        }
    }
    override val water = dao.water().map { list -> list.map { WaterDay(LocalDate.ofEpochDay(it.date), it.ml) } }
    override val sleep = dao.sleep().map { list ->
        list.map { SleepLog(LocalDate.ofEpochDay(it.date), it.bed, it.wake, it.quality) }
    }

    override suspend fun logWorkout(log: WorkoutLog) = dao.insertWorkout(
        WorkoutEntity(0, log.date.toEpochDay(), log.minutes, log.exercises, log.sets, log.effort.name),
    )

    override suspend fun deleteWorkout(id: Long) = dao.deleteWorkout(id)

    override suspend fun addWater(date: LocalDate, deltaMl: Int) = dao.addWater(date.toEpochDay(), deltaMl)

    override suspend fun saveSleep(log: SleepLog) =
        dao.saveSleep(SleepEntity(log.date.toEpochDay(), log.bed, log.wake, log.quality))

    override suspend fun deleteSleep(date: LocalDate) = dao.deleteSleep(date.toEpochDay())
}

@Singleton
class HealthSettingsStore @Inject constructor(
    @ApplicationContext context: Context,
) : HealthSettingsRepository {
    private val prefs = context.getSharedPreferences("health", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())
    override val settings: StateFlow<HealthSettings> = state.asStateFlow()

    @Synchronized
    override fun update(transform: (HealthSettings) -> HealthSettings) {
        val next = transform(state.value)
        write(next)
        state.value = next
    }

    private fun read(): HealthSettings {
        val age = AgeGroup.entries.firstOrNull { it.name == prefs.getString("age", null) }
        val profile = age?.let {
            HealthProfile(
                age = it,
                level = FitnessLevel.entries.firstOrNull { l -> l.name == prefs.getString("level", null) }
                    ?: FitnessLevel.BEGINNER,
                minutes = prefs.getInt("minutes", 20),
                limitations = prefs.getStringSet("limitations", emptySet()).orEmpty()
                    .mapNotNull { name -> BodyArea.entries.firstOrNull { a -> a.name == name } }.toSet(),
            )
        }
        return HealthSettings(profile, prefs.getInt("waterTarget", 2000))
    }

    private fun write(s: HealthSettings) {
        val editor = prefs.edit().putInt("waterTarget", s.waterTargetMl)
        val profile = s.profile
        if (profile == null) {
            editor.remove("age")
        } else {
            editor.putString("age", profile.age.name)
                .putString("level", profile.level.name)
                .putInt("minutes", profile.minutes)
                .putStringSet("limitations", profile.limitations.map { it.name }.toSet())
        }
        editor.apply()
    }
}
