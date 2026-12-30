package com.huly.data

import android.content.Context
import com.huly.core.Phase
import com.huly.core.Pomodoro
import com.huly.core.PomodoroConfig
import com.huly.domain.PomodoroRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The running timer lives in preferences so it survives the app being closed. */
@Singleton
class PomodoroStore @Inject constructor(
    @ApplicationContext context: Context,
    private val dao: LearningDao,
) : PomodoroRepository {
    private val prefs = context.getSharedPreferences("pomodoro", Context.MODE_PRIVATE)
    private val current = MutableStateFlow(read())
    override val state: StateFlow<Pomodoro> = current.asStateFlow()

    @Synchronized
    override fun update(transform: (Pomodoro) -> Pomodoro) {
        val next = transform(current.value)
        write(next)
        current.value = next
    }

    override suspend fun completeDue(now: Long): Phase? {
        val ended = synchronized(this) {
            val timer = current.value
            if (!timer.isDue(now)) return null
            update { it.finish() }
            timer
        }
        if (ended.phase == Phase.FOCUS) {
            val day = Instant.ofEpochMilli(ended.endsAt ?: now).atZone(ZoneId.systemDefault()).toLocalDate()
            dao.addSession(FocusSessionEntity(0, day.toEpochDay(), ended.config.focus, ended.label.trim()))
        }
        return ended.phase
    }

    private fun read(): Pomodoro {
        val defaults = PomodoroConfig()
        return Pomodoro(
            config = PomodoroConfig(
                prefs.getInt("focus", defaults.focus),
                prefs.getInt("shortBreak", defaults.shortBreak),
                prefs.getInt("longBreak", defaults.longBreak),
                prefs.getInt("rounds", defaults.rounds),
            ),
            phase = Phase.entries.firstOrNull { it.name == prefs.getString("phase", null) } ?: Phase.FOCUS,
            endsAt = prefs.getLong("endsAt", 0L).takeIf { it > 0 },
            left = prefs.getLong("left", 0L).takeIf { it > 0 },
            round = prefs.getInt("round", 0),
            label = prefs.getString("label", "").orEmpty(),
        )
    }

    private fun write(t: Pomodoro) {
        prefs.edit()
            .putInt("focus", t.config.focus)
            .putInt("shortBreak", t.config.shortBreak)
            .putInt("longBreak", t.config.longBreak)
            .putInt("rounds", t.config.rounds)
            .putString("phase", t.phase.name)
            .putLong("endsAt", t.endsAt ?: 0L)
            .putLong("left", t.left ?: 0L)
            .putInt("round", t.round)
            .putString("label", t.label)
            .apply()
    }
}
