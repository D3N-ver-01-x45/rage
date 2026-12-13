package com.d3nver.rage.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.d3nver.rage.R
import com.d3nver.rage.ui.theme.RageColors
import kotlin.math.sin

/**
 * The Flame Helm emblem, alive: it floats up and down, sways a little,
 * glows behind, and its flame flickers on top of the helmet.
 * [mood] 0 = calm, 1 = fired up (faster flicker, brighter glow).
 */
@Composable
fun RageCoach(size: Dp, modifier: Modifier = Modifier, mood: Float = 0.5f) {
    val t = rememberInfiniteTransition(label = "coach")
    val bob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "bob")
    val flick1 by t.animateFloat(0f, 1f, infiniteRepeatable(tween(310, easing = LinearEasing), RepeatMode.Reverse), label = "f1")
    val flick2 by t.animateFloat(0f, 1f, infiniteRepeatable(tween(530, easing = LinearEasing), RepeatMode.Reverse), label = "f2")
    val glow by t.animateFloat(0.18f, 0.34f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "glow")

    val wave = sin(bob * 2 * Math.PI).toFloat()
    val flameScaleY = 0.94f + 0.07f * flick1 + 0.04f * flick2 + 0.05f * mood
    val flameScaleX = 1.04f - 0.06f * flick2

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                Brush.radialGradient(
                    listOf(RageColors.Rage.copy(alpha = glow * (0.6f + 0.6f * mood)), RageColors.Rage.copy(alpha = 0f)),
                    center = center,
                    radius = this.size.minDimension * 0.62f,
                ),
                radius = this.size.minDimension * 0.62f,
            )
        }
        Box(
            Modifier
                .size(size * 0.84f)
                .graphicsLayer {
                    translationY = wave * 2.dp.toPx()
                    rotationZ = wave * 1.2f
                }
        ) {
            Image(painterResource(R.drawable.coach_helm), null, Modifier.fillMaxSize())
            Image(
                painterResource(R.drawable.coach_flame), null,
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleY = flameScaleY
                        scaleX = flameScaleX
                        // flame grows from its base, which sits ~34% down the badge
                        transformOrigin = TransformOrigin(0.5f, 0.34f)
                    },
            )
        }
    }
}
