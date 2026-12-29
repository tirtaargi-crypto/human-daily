package com.huly.core

import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IllustrationTest {
    @Test
    fun everyExerciseHasADrawing() {
        assertEquals(EXERCISES.map { it.id }.toSet(), ILLUSTRATIONS.keys)
    }

    @Test
    fun figureStaysInTheFrameAndAboveTheFloor() {
        ILLUSTRATIONS.forEach { (id, art) ->
            var time = 0f
            while (time < art.frames.size) {
                val f = art.figure(time)
                val dots = listOf(f.head, f.armL.end, f.armR.end, f.legL.end, f.legR.end, f.toeL, f.toeR, f.hipL)
                dots.forEach {
                    assertTrue("$id at $time: $it", it.x in 0f..100f && it.y in 0f..FLOOR + 1f)
                }
                time += .25f
            }
        }
    }

    @Test
    fun limbsKeepTheirLength() {
        fun length(a: Dot, b: Dot) = sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y))
        ILLUSTRATIONS.forEach { (id, art) ->
            var time = 0f
            while (time < art.frames.size) {
                val f = art.figure(time)
                listOf(f.armL to 13f, f.armR to 13f, f.legL to 19f, f.legR to 19f).forEach { (limb, bone) ->
                    assertTrue(id, abs(length(limb.root, limb.joint) - bone) < .1f)
                    assertTrue(id, abs(length(limb.joint, limb.end) - bone) < .1f)
                }
                time += .25f
            }
        }
    }
}
