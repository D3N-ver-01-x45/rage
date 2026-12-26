package com.d3nver.rage.ui.soldier

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import com.d3nver.rage.ui.lottie.motionOn
import com.d3nver.rage.ui.theme.RageColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Glowing embers that drift up. [strength] from 0 to 1 sets how many; on Home it follows the streak. */
@Composable
fun EmberField(strength: Float, modifier: Modifier = Modifier) {
    if (strength <= 0f || !motionOn()) return
    val embers = remember { Random(7).let { r -> List(36) { floatArrayOf(r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat()) } } }
    val t by rememberInfiniteTransition(label = "embers")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "rise")
    Canvas(modifier) {
        embers.take((strength.coerceIn(0f, 1f) * embers.size).toInt()).forEach { (x, start, big, sway) ->
            // whole rounds per loop, so nothing jumps when it starts over
            val u = (t * (1 + (big * 2).toInt()) + start) % 1f
            val at = Offset(size.width * (x + 0.03f * sin(2 * PI.toFloat() * (u * 2 + sway))), size.height * (1 - u))
            val fade = (u * 6).coerceAtMost(1f) * (1 - u)
            val r = (1f + 2f * big) * density
            drawCircle(RageColors.Rage, r * 2.6f, at, alpha = 0.22f * fade)
            drawCircle(RageColors.Amber, r, at, alpha = fade)
        }
    }
}

/** A burst of gold sparks for a new PR. Fires each time [trigger] changes, but not at 0. */
@Composable
fun SparkBurst(trigger: Int, modifier: Modifier = Modifier) {
    val u = burst(trigger, 900) ?: return
    val sparks = remember { Random(3).let { r -> List(28) { floatArrayOf(it / 28f + r.nextFloat() * 0.03f, 0.55f + r.nextFloat() * 0.45f, r.nextFloat()) } } }
    Canvas(modifier) {
        val middle = Offset(size.width / 2, size.height * 0.42f)
        sparks.forEach { (turn, reach, tone) ->
            val a = 2 * PI.toFloat() * turn
            val way = Offset(cos(a), sin(a))
            val far = size.minDimension * 0.62f * reach
            val fall = Offset(0f, size.height * 0.1f * u * u)
            drawLine(
                if (tone < 0.7f) RageColors.Gold else RageColors.Bone,
                middle + way * (far * (0.3f + 0.7f * (u - 0.14f).coerceAtLeast(0f))) + fall,
                middle + way * (far * (0.3f + 0.7f * u)) + fall,
                strokeWidth = 3.5f * density * (1 - u), cap = StrokeCap.Round, alpha = 1 - u * u,
            )
        }
    }
}

/** A small puff of steam that leaves the helmet after a burp. Fires each time [trigger] changes, but not at 0. */
@Composable
fun BurpPuff(trigger: Int, modifier: Modifier = Modifier) {
    val u = burst(trigger, 1500) ?: return
    Canvas(modifier) {
        repeat(5) { i ->
            val late = ((u - i * 0.07f) / (1 - i * 0.07f)).coerceIn(0f, 1f)
            if (late <= 0f) return@repeat
            val at = Offset(size.width * (0.6f + 0.05f * i * late + 0.16f * late), size.height * (0.44f - 0.12f * late - 0.02f * i * late))
            drawCircle(RageColors.Bone, size.minDimension * (0.02f + 0.045f * late), at, alpha = 0.32f * (1 - late))
        }
    }
}

/** 0 to 1 while a burst plays, null when there is nothing to draw. */
@Composable
private fun burst(trigger: Int, millis: Int): Float? {
    val u = remember { Animatable(1f) }
    val moving = motionOn()
    LaunchedEffect(trigger) {
        if (trigger == 0 || !moving) return@LaunchedEffect
        u.snapTo(0f)
        u.animateTo(1f, tween(millis, easing = LinearOutSlowInEasing))
    }
    return u.value.takeIf { it < 1f }
}
