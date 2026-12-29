package com.huly.core

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Animated figure drawings for the exercises. Everything lives in a 100 x 100 space with y pointing
 * down and the floor at [FLOOR]. A pose says where the hips, hands and feet are; elbows and knees
 * are solved from fixed bone lengths, so limbs never stretch while moving.
 */

const val FLOOR = 93f

private const val TORSO = 25f
private const val ARM = 13f
private const val LEG = 19f
private const val NECK = 10f
private const val TOE = 6f

data class Dot(val x: Float, val y: Float) {
    operator fun plus(other: Dot) = Dot(x + other.x, y + other.y)
    operator fun minus(other: Dot) = Dot(x - other.x, y - other.y)
    operator fun times(factor: Float) = Dot(x * factor, y * factor)
}

/** Unit vector for an angle in degrees, 0 to the right and 90 up. */
private fun heading(degrees: Float): Dot {
    val radians = Math.toRadians(degrees.toDouble())
    return Dot(cos(radians).toFloat(), -sin(radians).toFloat())
}

/**
 * [handL] and [footL] are the near limbs in a side view and the left ones on screen in a front view.
 * The bend values point to the side an elbow or knee should fold towards.
 */
data class Pose(
    val hip: Dot,
    val torso: Float,
    val handL: Dot,
    val handR: Dot,
    val footL: Dot,
    val footR: Dot,
    val head: Float? = null,
    val shrug: Dot = Dot(0f, 0f),
    val elbowL: Dot? = null,
    val elbowR: Dot? = null,
    val kneeL: Dot? = null,
    val kneeR: Dot? = null,
    val toeL: Float? = null,
    val toeR: Float? = null,
    val belly: Float = 0f,
)

/** A straight piece of furniture or wall. */
data class Prop(val from: Dot, val to: Dot)

data class Illustration(
    val frames: List<Pose>,
    val front: Boolean = false,
    val props: List<Prop> = emptyList(),
    /** Direction hints, each a line of points with the head at the last one. */
    val arrows: List<List<Dot>> = emptyList(),
    val secondsPerFrame: Float = 0.9f,
    /** The frame that shows the movement best when it is not animated. */
    val still: Int = 1,
)

data class Limb(val root: Dot, val joint: Dot, val end: Dot)

data class Figure(
    val head: Dot,
    val shoulderL: Dot,
    val shoulderR: Dot,
    val hipL: Dot,
    val hipR: Dot,
    val armL: Limb,
    val armR: Limb,
    val legL: Limb,
    val legR: Limb,
    val toeL: Dot,
    val toeR: Dot,
    val belly: Float,
)

private fun limb(root: Dot, target: Dot, bone: Float, bend: Dot): Limb {
    val delta = target - root
    val length = sqrt(delta.x * delta.x + delta.y * delta.y)
    if (length < .001f) return Limb(root, root + bend * bone, root)
    val along = delta * (1f / length)
    if (length >= bone * 2) return Limb(root, root + along * bone, root + along * (bone * 2))
    val middle = root + delta * .5f
    val out = sqrt(bone * bone - length * length / 4)
    var side = Dot(-along.y, along.x)
    if (side.x * bend.x + side.y * bend.y < 0) side = side * -1f
    return Limb(root, middle + side * out, target)
}

private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun mix(a: Dot, b: Dot, t: Float) = a + (b - a) * t

/** The figure at [time], counted in frames and wrapping around after the last one. */
fun Illustration.figure(time: Float): Figure {
    val base = floor(time).toInt()
    val raw = time - base
    val t = raw * raw * (3 - 2 * raw)
    val a = frames[base.mod(frames.size)]
    val b = frames[(base + 1).mod(frames.size)]

    val hip = mix(a.hip, b.hip, t)
    val torso = mix(a.torso, b.torso, t)
    val spine = heading(torso)
    val across = Dot(-spine.y, spine.x)
    val chest = hip + spine * TORSO + mix(a.shrug, b.shrug, t)
    val wide = if (front) 7f else 0f
    val narrow = if (front) 4f else 0f
    val shoulderL = chest - across * wide
    val shoulderR = chest + across * wide
    val hipL = hip - across * narrow
    val hipR = hip + across * narrow

    val back = Dot(-1f, 0f)
    val ahead = Dot(1f, 0f)
    fun bend(x: Dot?, y: Dot?, fallback: Dot) = mix(x ?: fallback, y ?: fallback, t)

    val armL = limb(shoulderL, mix(a.handL, b.handL, t), ARM, bend(a.elbowL, b.elbowL, back))
    val armR = limb(shoulderR, mix(a.handR, b.handR, t), ARM, bend(a.elbowR, b.elbowR, if (front) ahead else back))
    val legL = limb(hipL, mix(a.footL, b.footL, t), LEG, bend(a.kneeL, b.kneeL, if (front) back else ahead))
    val legR = limb(hipR, mix(a.footR, b.footR, t), LEG, bend(a.kneeR, b.kneeR, ahead))
    val toeL = legL.end + heading(mix(a.toeL ?: if (front) 180f else 0f, b.toeL ?: if (front) 180f else 0f, t)) * TOE
    val toeR = legR.end + heading(mix(a.toeR ?: 0f, b.toeR ?: 0f, t)) * TOE
    val head = chest + heading(mix(a.head ?: a.torso, b.head ?: b.torso, t)) * NECK

    return Figure(
        head, shoulderL, shoulderR, hipL, hipR, armL, armR, legL, legR, toeL, toeR, mix(a.belly, b.belly, t),
    )
}
