package com.huly.core

import kotlin.math.cos
import kotlin.math.sin

private fun d(x: Int, y: Int) = Dot(x.toFloat(), y.toFloat())
private fun d(x: Double, y: Double) = Dot(x.toFloat(), y.toFloat())

private val up = d(0, -1)
private val down = d(0, 1)
private val back = d(-1, 0)
private val ahead = d(1, 0)

private fun line(x1: Int, y1: Int, x2: Int, y2: Int) = Prop(d(x1, y1), d(x2, y2))
private fun arrow(vararg points: Dot) = points.toList()
private fun arc(x: Int, y: Int, radius: Int, from: Int, to: Int): List<Dot> = (0..8).map {
    val a = Math.toRadians(from + (to - from) * it / 8.0)
    d(x + radius * cos(a), y - radius * sin(a))
}

private fun wall(x: Int) = listOf(line(x, 8, x, 93))
private val chair = listOf(line(28, 72, 47, 72), line(30, 48, 30, 92), line(45, 72, 45, 92))

/** Standing side on, arms relaxed. */
private val standing = Pose(d(50.0, 53.3), 90f, d(52, 54), d(52, 54), d(50, 91), d(50, 91))

/** Standing facing the viewer. */
private val facing = Pose(d(50.0, 53.3), 90f, d(40, 53), d(60, 53), d(45, 91), d(55, 91), toeR = 0f)

/** On the back, head to the left, knees bent. */
private val lying = Pose(
    d(52, 86), 180f, d(52, 90), d(52, 90), d(70, 91), d(70, 91),
    kneeL = up, kneeR = up, elbowL = down, elbowR = down,
)

/** Face down, head to the right. */
private val prone = Pose(
    d(45, 86), 0f, d(95, 89), d(95, 89), d(8, 89), d(8, 89),
    kneeL = up, kneeR = up, elbowL = up, elbowR = up, toeL = 180f, toeR = 180f,
)

/** On hands and knees, head to the right. */
private val allFours = Pose(
    d(44, 65), 0f, d(69, 91), d(69, 91), d(26, 89), d(26, 89),
    kneeL = down, kneeR = down, toeL = 180f, toeR = 180f,
)

/** Straight-arm plank, head to the right. */
private val plankHigh = Pose(
    d(47.5, 74.5), 20.8f, d(70, 91), d(70, 91), d(12, 88), d(12, 88),
    toeL = -75f, toeR = -75f, elbowL = d(-1.0, -0.4), elbowR = d(-1.0, -0.4),
)

private val march: Illustration = run {
    val left = standing.copy(footL = d(58, 74), handL = d(42, 52), handR = d(62, 46))
    val right = standing.copy(footR = d(58, 74), handL = d(62, 46), handR = d(42, 52))
    Illustration(listOf(left, standing, right, standing), secondsPerFrame = .5f, still = 0)
}

private val shoulderRoll: Illustration = run {
    fun at(x: Int, y: Int) = standing.copy(shrug = d(x, y), handL = d(52 + x, 54 + y), handR = d(52 + x, 54 + y))
    Illustration(
        listOf(at(0, -4), at(-4, 0), at(0, 3), at(3, 0)),
        arrows = listOf(arc(50, 29, 12, 45, 210)), secondsPerFrame = .6f, still = 0,
    )
}

private val hipCircle: Illustration = run {
    fun at(x: Int, y: Int, torso: Float) = facing.copy(
        hip = d(x, y), torso = torso, handL = d(x - 6, y - 7), handR = d(x + 6, y - 7),
        footL = d(41, 91), footR = d(59, 91),
    )
    Illustration(
        listOf(at(57, 54, 102f), at(50, 56, 90f), at(43, 54, 78f), at(50, 53, 90f)),
        front = true, arrows = listOf(arc(50, 57, 17, 200, 340)), secondsPerFrame = .7f, still = 0,
    )
}

private val sitStand: Illustration = run {
    val sit = Pose(d(42, 69), 80f, d(66, 50), d(66, 50), d(58, 91), d(58, 91))
    val mid = sit.copy(hip = d(47, 64), torso = 60f, handL = d(80, 48), handR = d(80, 48))
    val stand = sit.copy(hip = d(56, 54), torso = 90f, handL = d(76, 40), handR = d(76, 40))
    Illustration(listOf(sit, mid, stand, mid), props = chair)
}

private val gluteBridge: Illustration = run {
    val low = lying.copy(head = 180f)
    val high = low.copy(hip = d(50.2, 76.6), torso = 202f)
    Illustration(listOf(low, high), arrows = listOf(arrow(d(50, 68), d(50, 57))), secondsPerFrame = 1.2f)
}

private val calfRaise: Illustration = run {
    val low = standing.copy(hip = d(52.0, 53.3), handL = d(71, 40), handR = d(71, 40), footL = d(52, 91), footR = d(52, 91))
    val high = low.copy(
        hip = d(54, 48), handL = d(71, 36), handR = d(71, 36),
        footL = d(54, 85), footR = d(54, 85), toeL = -72f, toeR = -72f,
    )
    Illustration(listOf(low, high), props = wall(73), arrows = listOf(arrow(d(38, 60), d(38, 46))))
}

private val squat: Illustration = run {
    val top = standing.copy(handL = d(72, 36), handR = d(72, 36), footL = d(52, 91), footR = d(52, 91))
    val bottom = top.copy(hip = d(38, 72), torso = 58f, handL = d(76, 50), handR = d(76, 50))
    Illustration(listOf(top, bottom), secondsPerFrame = 1.2f)
}

private val reverseLunge: Illustration = run {
    val top = standing.copy(hip = d(52.0, 53.3), handL = d(54, 52), handR = d(54, 52), footL = d(55, 91), footR = d(53, 91))
    val low = top.copy(
        hip = d(43, 71), handL = d(45, 69), handR = d(45, 69), footR = d(14, 87),
        kneeR = down, toeR = -60f,
    )
    val other = low.copy(footL = d(14, 87), footR = d(55, 91), kneeL = down, kneeR = ahead, toeL = -60f, toeR = 0f)
    Illustration(listOf(top, low, top, other), secondsPerFrame = 1.1f)
}

private val singleBridge: Illustration = run {
    val low = lying.copy(head = 180f, footR = d(88, 74))
    val high = low.copy(hip = d(50.2, 76.6), torso = 202f, footR = d(86, 62))
    Illustration(listOf(low, high), secondsPerFrame = 1.2f)
}

private val jumpSquat: Illustration = run {
    val crouch = standing.copy(
        hip = d(42, 70), torso = 60f, handL = d(36, 64), handR = d(36, 64), footL = d(52, 91), footR = d(52, 91),
    )
    val air = standing.copy(
        hip = d(50, 46), handL = d(68, 8), handR = d(68, 8),
        footL = d(50, 82), footR = d(50, 82), toeL = -60f, toeR = -60f,
    )
    Illustration(listOf(crouch, air), arrows = listOf(arrow(d(24, 56), d(24, 36))), secondsPerFrame = .7f)
}

private val palmPress: Illustration = run {
    val press = facing.copy(handL = d(49, 41), handR = d(51, 41))
    val hold = press.copy(handL = d(49, 39), handR = d(51, 39))
    Illustration(
        listOf(press, hold), front = true,
        arrows = listOf(arrow(d(18, 40), d(31, 40)), arrow(d(82, 40), d(69, 40))),
    )
}

private val wallPushup: Illustration = run {
    val top = Pose(d(39.7, 54.9), 72f, d(73, 33), d(73, 33), d(28, 91), d(28, 91), elbowL = d(-0.3, 1.0), elbowR = d(-0.3, 1.0))
    val low = top.copy(hip = d(48.1, 58.8), torso = 58f)
    Illustration(listOf(top, low), props = wall(75), secondsPerFrame = 1.1f)
}

private val inclinePushup: Illustration = run {
    val top = Pose(d(49.8, 59.9), 55f, d(70, 63), d(70, 63), d(28, 91), d(28, 91), elbowL = d(-1.0, 0.3), elbowR = d(-1.0, 0.3))
    val low = top.copy(hip = d(55.3, 64.6), torso = 44f)
    Illustration(
        listOf(top, low), props = listOf(line(67, 66, 94, 66), line(72, 66, 72, 92), line(90, 66, 90, 92)),
        secondsPerFrame = 1.1f,
    )
}

private val pushup: Illustration = run {
    val low = plankHigh.copy(hip = d(49.7, 83.4), torso = 7f)
    Illustration(listOf(plankHigh, low), secondsPerFrame = 1.1f)
}

private val scapula: Illustration = run {
    val out = standing.copy(handL = d(64, 42), handR = d(64, 42))
    val pulled = standing.copy(handL = d(52, 43), handR = d(52, 43))
    Illustration(listOf(out, pulled), arrows = listOf(arrow(d(38, 46), d(26, 46))), secondsPerFrame = 1.1f)
}

private val proneY: Illustration = run {
    val low = prone.copy(head = 0f)
    val high = low.copy(handL = d(93, 75), handR = d(93, 75), head = 12f)
    Illustration(listOf(low, high), arrows = listOf(arrow(d(96, 68), d(96, 54))), secondsPerFrame = 1.2f)
}

private val superman: Illustration = run {
    val low = prone.copy(head = 0f)
    val high = low.copy(
        torso = 7f, head = 14f, handL = d(93, 73), handR = d(93, 73), footL = d(10, 75), footR = d(10, 75),
    )
    Illustration(
        listOf(low, high), arrows = listOf(arrow(d(96, 66), d(96, 54)), arrow(d(10, 66), d(10, 54))),
        secondsPerFrame = 1.2f,
    )
}

private val deadBug: Illustration = run {
    val start = lying.copy(
        hip = d(54, 86), head = 180f, handL = d(29, 61), handR = d(29, 61), footL = d(73, 67), footR = d(73, 67),
        elbowL = back, elbowR = back,
    )
    val first = start.copy(handL = d(5, 78), footR = d(91, 79))
    val second = start.copy(handR = d(5, 78), footL = d(91, 79))
    Illustration(listOf(start, first, start, second), secondsPerFrame = 1.1f)
}

private val birdDog: Illustration = run {
    val first = allFours.copy(handL = d(95, 62), elbowL = down, footR = d(8, 63))
    val second = allFours.copy(handR = d(95, 62), elbowR = down, footL = d(8, 63))
    Illustration(listOf(allFours, first, allFours, second), secondsPerFrame = 1.1f)
}

private val plank: Illustration = run {
    val hold = Pose(
        d(47.6, 81.4), 8.4f, d(85, 91), d(85, 91), d(10, 87), d(10, 87),
        elbowL = d(-0.3, 1.0), elbowR = d(-0.3, 1.0), toeL = -75f, toeR = -75f,
    )
    Illustration(listOf(hold, hold.copy(hip = d(47.6, 80.5))), secondsPerFrame = 2f)
}

private val hollow: Illustration = run {
    val hold = Pose(
        d(52, 87), 160f, d(5, 72), d(5, 72), d(89, 74), d(89, 74),
        head = 155f, elbowL = up, elbowR = up, kneeL = up, kneeR = up,
    )
    Illustration(listOf(hold, hold.copy(handL = d(5, 69), handR = d(5, 69), footL = d(89, 71), footR = d(89, 71))), secondsPerFrame = 2f)
}

private val highKnee: Illustration = run {
    val left = standing.copy(footL = d(68, 72), handL = d(40, 48), handR = d(66, 38))
    val right = standing.copy(footR = d(68, 72), handL = d(66, 38), handR = d(40, 48))
    Illustration(listOf(left, standing, right, standing), secondsPerFrame = .4f, still = 0)
}

private val sideHands = facing.copy(handL = d(18, 30), handR = d(82, 30))

private val stepJack: Illustration = run {
    val leftOut = sideHands.copy(hip = d(46, 55), handL = d(32, 8), handR = d(68, 8), footL = d(28, 91))
    val rightOut = sideHands.copy(hip = d(54, 55), handL = d(32, 8), handR = d(68, 8), footR = d(72, 91))
    Illustration(
        listOf(facing, sideHands, leftOut, sideHands, facing, sideHands, rightOut, sideHands),
        front = true, secondsPerFrame = .4f, still = 2,
    )
}

private val jumpingJack: Illustration = run {
    val open = facing.copy(hip = d(50, 55), handL = d(45, 5), handR = d(55, 5), footL = d(30, 89), footR = d(70, 89))
    Illustration(listOf(facing, sideHands, open, sideHands), front = true, secondsPerFrame = .35f, still = 2)
}

private val climber: Illustration = run {
    val left = plankHigh.copy(footL = d(56, 86), toeL = -40f)
    val right = plankHigh.copy(footR = d(56, 86), toeR = -40f)
    Illustration(listOf(left, right), secondsPerFrame = .5f)
}

private val oneLeg: Illustration = run {
    val hold = standing.copy(handL = d(71, 42), handR = d(52, 54), footL = d(52, 91), footR = d(37, 76), toeR = -40f)
    Illustration(listOf(hold, hold.copy(hip = d(51.0, 54.0))), props = wall(73), secondsPerFrame = 1.5f)
}

private val heelToe: Illustration = run {
    val walk = standing.copy(handL = d(64, 48), handR = d(40, 48))
    Illustration(
        listOf(
            walk.copy(footL = d(58, 91), footR = d(46, 91)),
            walk.copy(footL = d(52, 91), footR = d(56, 86)),
            walk.copy(footL = d(46, 91), footR = d(58, 91)),
            walk.copy(footL = d(56, 86), footR = d(52, 91)),
        ),
        arrows = listOf(arrow(d(72, 82), d(88, 82))), secondsPerFrame = .7f, still = 0,
    )
}

private val hamstring: Illustration = run {
    val tall = Pose(d(40, 69), 90f, d(52, 67), d(52, 67), d(72.5, 88.5), d(55, 91), toeL = 65f)
    val lean = tall.copy(torso = 52f, handL = d(64, 77), handR = d(64, 77))
    Illustration(listOf(tall, lean), props = chair, secondsPerFrame = 2f)
}

private val chestStretch: Illustration = run {
    val rest = standing.copy(handL = d(45, 53), handR = d(45, 53), elbowL = d(-1.0, -0.2), elbowR = d(-1.0, -0.2))
    val open = rest.copy(torso = 97f, handL = d(34, 50), handR = d(34, 50))
    Illustration(listOf(rest, open), arrows = listOf(arrow(d(60, 36), d(74, 36))), secondsPerFrame = 2f)
}

private val breathing: Illustration = run {
    val empty = lying.copy(hip = d(54, 86), head = 180f, handL = d(48, 81), handR = d(48, 81), footL = d(72, 91), footR = d(72, 91))
    val full = empty.copy(handL = d(48, 76), handR = d(48, 76), belly = 4f)
    Illustration(listOf(empty, full), arrows = listOf(arrow(d(42, 66), d(42, 54))), secondsPerFrame = 3f)
}

/** One drawing per exercise id. */
val ILLUSTRATIONS: Map<String, Illustration> = mapOf(
    "march" to march,
    "arm-circle" to shoulderRoll,
    "hip-circle" to hipCircle,
    "sit-stand" to sitStand,
    "glute-bridge" to gluteBridge,
    "calf-raise" to calfRaise,
    "squat" to squat,
    "reverse-lunge" to reverseLunge,
    "single-bridge" to singleBridge,
    "jump-squat" to jumpSquat,
    "palm-press" to palmPress,
    "wall-pushup" to wallPushup,
    "incline-pushup" to inclinePushup,
    "pushup" to pushup,
    "scapula" to scapula,
    "prone-y" to proneY,
    "superman" to superman,
    "dead-bug" to deadBug,
    "bird-dog" to birdDog,
    "plank" to plank,
    "hollow" to hollow,
    "high-knee" to highKnee,
    "step-jack" to stepJack,
    "jumping-jack" to jumpingJack,
    "climber" to climber,
    "one-leg" to oneLeg,
    "heel-toe" to heelToe,
    "hamstring" to hamstring,
    "chest-stretch" to chestStretch,
    "breathing" to breathing,
)
