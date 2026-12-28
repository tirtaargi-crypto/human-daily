package com.huly.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthTest {
    private val today = LocalDate.of(2026, 12, 28)

    private fun log(daysAgo: Long, effort: Effort = Effort.RIGHT) =
        WorkoutLog(daysAgo, today.minusDays(daysAgo), 20, 6, 12, effort)

    private fun everyProfile(): List<HealthProfile> {
        val areas = BodyArea.entries
        val subsets = (0 until (1 shl areas.size)).map { mask ->
            areas.filterIndexed { index, _ -> mask and (1 shl index) != 0 }.toSet()
        }
        return AgeGroup.entries.flatMap { age ->
            FitnessLevel.entries.flatMap { level ->
                listOf(10, 20, 30).flatMap { minutes -> subsets.map { HealthProfile(age, level, minutes, it) } }
            }
        }
    }

    @Test
    fun libraryIdsAreUnique() {
        assertEquals(EXERCISES.size, EXERCISES.map { it.id }.toSet().size)
        assertTrue(EXERCISES.all { it.steps.size >= 3 && it.caution.isNotBlank() })
    }

    @Test
    fun everyProfileGetsASafePlanThatFitsTheTime() {
        everyProfile().forEach { profile ->
            val plan = buildWorkout(profile, emptyList(), today)
            assertTrue("$profile", plan.items.size >= 3)
            assertTrue("$profile takes ${plan.minutes}", plan.minutes <= profile.minutes)
            assertTrue("$profile", plan.items.none { item -> item.exercise.stresses.any { it in profile.limitations } })
            if (profile.age != AgeGroup.ADULT) {
                assertTrue("$profile", plan.items.none { it.exercise.level == FitnessLevel.ADVANCED })
            }
            if (profile.age == AgeGroup.SENIOR) {
                assertTrue("$profile", plan.items.none { BodyArea.JUMP in it.exercise.stresses })
            }
        }
    }

    @Test
    fun recoversAfterThreeDaysInARow() {
        val plan = buildWorkout(HealthProfile(), listOf(log(1), log(2), log(3)), today)
        assertTrue(plan.recovery)
        assertTrue(plan.items.all { it.sets == 1 })
    }

    @Test
    fun adaptsTheTargetToHowSessionsFelt() {
        val profile = HealthProfile(level = FitnessLevel.INTERMEDIATE, minutes = 30)
        fun reps(history: List<WorkoutLog>) = buildWorkout(profile, history, today).items
            .first { !it.exercise.timed && it.exercise.pattern == Pattern.LEGS }.amount
        assertEquals(12, reps(emptyList()))
        assertEquals(10, reps(listOf(log(3, Effort.HARD))))
        assertEquals(14, reps(listOf(log(3, Effort.EASY), log(5, Effort.EASY))))
        assertFalse(buildWorkout(profile, listOf(log(3)), today).recovery)
    }

    @Test
    fun alternativesKeepThePatternAndTheLimits() {
        val profile = HealthProfile(limitations = setOf(BodyArea.KNEE))
        val bridge = EXERCISES.first { it.id == "glute-bridge" }
        val others = alternatives(bridge, profile)
        assertTrue(others.isNotEmpty())
        assertTrue(others.all { it.pattern == Pattern.LEGS && BodyArea.KNEE !in it.stresses })
    }

    @Test
    fun countsSleepAcrossMidnight() {
        assertEquals(450, sleepMinutes(22 * 60 + 30, 6 * 60))
        assertEquals(60, sleepMinutes(60, 120))
    }
}
