package com.huly.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.huly.designsystem.Huly
import com.huly.designsystem.R

private const val DURATION = 1100
private const val TAGLINE = "human daily"

@Composable
fun IntroScreen(onFinished: () -> Unit) {
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        time.animateTo(DURATION.toFloat(), tween(DURATION, easing = LinearEasing))
        onFinished()
    }
    fun progress(start: Int, length: Int) = ((time.value - start) / length).coerceIn(0f, 1f)

    Column(
        Modifier.fillMaxSize().background(Huly.colors.background)
            .clearAndSetSemantics { contentDescription = "huly, human daily" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painterResource(R.drawable.huly_logo), null,
            Modifier.size(144.dp).graphicsLayer {
                val p = progress(0, 500)
                alpha = p
                scaleX = .92f + .08f * p
                scaleY = scaleX
            },
        )
        Row(Modifier.padding(top = 24.dp)) {
            TAGLINE.forEachIndexed { index, letter ->
                Text(
                    letter.toString(),
                    Modifier.graphicsLayer { alpha = progress(350 + index * 40, 220) },
                    color = Huly.colors.textSecondary,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
