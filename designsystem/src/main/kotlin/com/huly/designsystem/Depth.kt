package com.huly.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

enum class Depth { FLAT, RAISED, PRESSED }

private fun shadow(color: Color, alpha: Float, offset: Int, radius: Int) = Shadow(
    radius = radius.dp,
    color = color.copy(alpha = alpha.coerceIn(0f, 1f)),
    offset = DpOffset(offset.dp, offset.dp),
)

/** The only place that knows how Clay and Neumorphism draw depth. */
@Composable
fun Modifier.hulyDepth(shape: Shape, depth: Depth, color: Color): Modifier {
    val c = Huly.colors
    val clay = c.clay
    val neu = 1f - clay
    val dark = c.dark
    var m = this
    if (depth == Depth.RAISED) {
        if (clay > 0f) m = m.dropShadow(shape, shadow(c.shadow, (if (dark) .55f else .24f) * clay, 6, 16))
        if (neu > 0f) {
            m = m.dropShadow(shape, shadow(c.highlight, (if (dark) .7f else .95f) * neu, -5, 10))
            m = m.dropShadow(shape, shadow(c.shadow, (if (dark) .8f else .55f) * neu, 5, 12))
        }
    }
    m = m.background(color, shape)
    when (depth) {
        Depth.RAISED -> if (clay > 0f) {
            m = m.innerShadow(shape, shadow(c.highlight, (if (dark) .55f else .9f) * clay, 2, 5))
            m = m.innerShadow(shape, shadow(c.shadow, (if (dark) .35f else .14f) * clay, -3, 7))
        }
        Depth.PRESSED -> {
            m = m.innerShadow(shape, shadow(c.shadow, if (dark) .7f else .32f, 3, 7))
            m = m.innerShadow(shape, shadow(c.highlight, if (dark) .35f else .8f, -3, 7))
        }
        Depth.FLAT -> Unit
    }
    return m
}

@Composable
fun HulySurface(
    modifier: Modifier = Modifier,
    depth: Depth = Depth.RAISED,
    shape: Shape = RoundedCornerShape(20.dp),
    color: Color = Huly.colors.surface,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.hulyDepth(shape, depth, color), content = content)
}
