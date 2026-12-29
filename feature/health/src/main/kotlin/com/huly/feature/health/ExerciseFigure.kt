package com.huly.feature.health

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.huly.core.Dot
import com.huly.core.FLOOR
import com.huly.core.ILLUSTRATIONS
import com.huly.core.Illustration
import com.huly.core.Limb
import com.huly.core.figure
import com.huly.designsystem.Huly
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private data class Ink(
    val body: Color,
    val near: Color,
    val far: Color,
    val prop: Color,
    val hint: Color,
    /** Colour behind the drawing, used to separate a near arm from the body. */
    val paper: Color,
)

/** The movement as a looping drawing. [background] must match what is behind it. */
@Composable
internal fun ExerciseFigure(id: String, background: Color, modifier: Modifier = Modifier, animate: Boolean = true) {
    val art = ILLUSTRATIONS[id] ?: return
    val c = Huly.colors
    val ink = Ink(
        body = c.textPrimary,
        near = c.accent,
        far = c.textSecondary.copy(alpha = .55f),
        prop = c.textSecondary.copy(alpha = .45f),
        hint = c.warning,
        paper = background,
    )
    key(id, animate) {
        val time: State<Float>? = if (animate) {
            rememberInfiniteTransition(label = "exercise").animateFloat(
                initialValue = 0f,
                targetValue = art.frames.size.toFloat(),
                animationSpec = infiniteRepeatable(
                    tween((art.frames.size * art.secondsPerFrame * 1000).toInt(), easing = LinearEasing),
                ),
                label = "frame",
            )
        } else {
            null
        }
        Canvas(modifier.semantics { contentDescription = "Ilustrasi gerakan" }) {
            // The time is read here so only the drawing is redrawn on each frame.
            drawFigure(art, time?.value ?: art.still.toFloat(), ink)
        }
    }
}

private fun DrawScope.drawFigure(art: Illustration, time: Float, ink: Ink) {
    val unit = size.minDimension / 100f
    val origin = Offset((size.width - unit * 100) / 2, (size.height - unit * 100) / 2)
    fun at(d: Dot) = Offset(origin.x + d.x * unit, origin.y + d.y * unit)
    fun stroke(a: Dot, b: Dot, color: Color, width: Float) =
        drawLine(color, at(a), at(b), width * unit, StrokeCap.Round)

    fun limb(limb: Limb, color: Color, width: Float, toe: Dot? = null) {
        stroke(limb.root, limb.joint, color, width)
        stroke(limb.joint, limb.end, color, width - .6f)
        if (toe != null) stroke(limb.end, toe, color, width - 1.4f)
    }

    val f = art.figure(time)
    stroke(Dot(2f, FLOOR), Dot(98f, FLOOR), ink.prop, .8f)
    art.props.forEach { stroke(it.from, it.to, ink.prop, 2f) }

    val farInk = if (art.front) ink.body else ink.far
    limb(f.legR, farInk, 5.4f, f.toeR)
    if (!art.front) limb(f.armR, ink.far, 4.4f)

    val chest = (f.shoulderL + f.shoulderR) * .5f
    val hip = (f.hipL + f.hipR) * .5f
    if (art.front) {
        val torso = Path().apply {
            listOf(f.shoulderL, f.shoulderR, f.hipR, f.hipL).forEachIndexed { index, dot ->
                val p = at(dot)
                if (index == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }
        drawPath(torso, ink.body)
        stroke(f.shoulderL, f.shoulderR, ink.body, 5f)
        stroke(f.hipL, f.hipR, ink.body, 5f)
    }
    stroke(hip, chest, ink.body, 8f)
    if (f.belly > .2f) {
        val middle = at((hip + chest) * .5f)
        val radius = (4 + f.belly) * unit
        drawOval(
            ink.body,
            topLeft = Offset(middle.x - radius, middle.y - f.belly * unit * .5f - radius * .8f),
            size = Size(radius * 2, radius * 1.6f),
        )
    }
    drawCircle(ink.body, 6f * unit, at(f.head))
    limb(f.legL, ink.body, 5.4f, f.toeL)

    limb(f.armL, ink.paper, 6f)
    if (art.front) {
        limb(f.armR, ink.paper, 6f)
        limb(f.armR, ink.near, 4.4f)
    }
    limb(f.armL, ink.near, 4.4f)

    art.arrows.forEach { points ->
        points.zipWithNext { a, b -> stroke(a, b, ink.hint, 1.4f) }
        val (from, tip) = points.takeLast(2)
        val angle = atan2(tip.y - from.y, tip.x - from.x)
        listOf(2.5f, -2.5f).forEach { turn ->
            stroke(tip, tip + Dot(cos(angle + turn), sin(angle + turn)) * 4f, ink.hint, 1.4f)
        }
    }
}
