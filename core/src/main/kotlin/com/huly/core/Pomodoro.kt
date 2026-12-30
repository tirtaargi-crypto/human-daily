package com.huly.core

import java.time.LocalDate

enum class Phase(val label: String) {
    FOCUS("Fokus"),
    SHORT_BREAK("Istirahat"),
    LONG_BREAK("Istirahat panjang"),
}

data class PomodoroConfig(
    val focus: Int = 25,
    val shortBreak: Int = 5,
    val longBreak: Int = 15,
    /** Focus sessions before a long break. */
    val rounds: Int = 4,
)

/** The timer. Times are wall clock milliseconds, so it keeps going while the app is closed. */
data class Pomodoro(
    val config: PomodoroConfig = PomodoroConfig(),
    val phase: Phase = Phase.FOCUS,
    /** Set while running. */
    val endsAt: Long? = null,
    /** Milliseconds left, set while paused. */
    val left: Long? = null,
    /** Focus sessions finished since the last long break. */
    val round: Int = 0,
    val label: String = "",
) {
    val running get() = endsAt != null
    val paused get() = endsAt == null && left != null
    val idle get() = endsAt == null && left == null

    val minutes: Int
        get() = when (phase) {
            Phase.FOCUS -> config.focus
            Phase.SHORT_BREAK -> config.shortBreak
            Phase.LONG_BREAK -> config.longBreak
        }

    fun remaining(now: Long): Long = when {
        endsAt != null -> (endsAt - now).coerceAtLeast(0)
        left != null -> left
        else -> minutes * 60_000L
    }

    /** Starts the phase, or resumes it after a pause. */
    fun start(now: Long): Pomodoro = if (running) this else copy(endsAt = now + remaining(now), left = null)

    fun pause(now: Long): Pomodoro = if (running) copy(endsAt = null, left = remaining(now)) else this

    fun reset(): Pomodoro = copy(endsAt = null, left = null)

    fun isDue(now: Long): Boolean = endsAt != null && now >= endsAt

    /** The phase ran to the end. The next one waits to be started. */
    fun finish(): Pomodoro = when (phase) {
        Phase.FOCUS -> {
            val done = round + 1
            reset().copy(phase = if (done >= config.rounds) Phase.LONG_BREAK else Phase.SHORT_BREAK, round = done)
        }
        Phase.SHORT_BREAK -> reset().copy(phase = Phase.FOCUS)
        Phase.LONG_BREAK -> reset().copy(phase = Phase.FOCUS, round = 0)
    }

    /** Leaves the phase early. A skipped focus session does not count. */
    fun skip(): Pomodoro = if (phase == Phase.FOCUS) reset().copy(phase = Phase.SHORT_BREAK) else finish()
}

data class FocusSession(val id: Long, val date: LocalDate, val minutes: Int, val label: String)

/** Minutes of finished focus per day, oldest first, ending on [today]. */
fun focusByDay(sessions: List<FocusSession>, today: LocalDate, days: Int = 7): List<Pair<LocalDate, Int>> {
    val totals = sessions.groupBy { it.date }.mapValues { entry -> entry.value.sumOf { it.minutes } }
    return (days - 1 downTo 0).map { today.minusDays(it.toLong()) }.map { it to (totals[it] ?: 0) }
}

/** "24.59" for a countdown. Rounds up, so it only reads zero when the time is really over. */
fun countdownText(millis: Long): String {
    val seconds = (millis + 999) / 1000
    return "%02d.%02d".format(seconds / 60, seconds % 60)
}
