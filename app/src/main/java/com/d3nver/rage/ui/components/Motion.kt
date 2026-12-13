package com.d3nver.rage.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d3nver.rage.R
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * "Show a message with an UNDO button." RageRoot provides the real one (a snackbar),
 * so any screen can call LocalUndo.current("Deleted", restoreFn).
 */
val LocalUndo = staticCompositionLocalOf<(String, () -> Unit) -> Unit> { { _, _ -> } }

/** Number that counts up to [target] whenever it changes (first time from 0). */
@Composable
fun countUp(target: Double, durationMs: Int = 600): Double {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) {
        anim.animateTo(target.toFloat(), tween(durationMs, easing = FastOutSlowInEasing))
    }
    return anim.value.toDouble()
}

@Composable
fun countUp(target: Int, durationMs: Int = 600): Int = countUp(target.toDouble(), durationMs).roundToInt()

/** 0 -> 1 once, when the composable first appears. Handy for draw-in effects. */
@Composable
fun appearProgress(durationMs: Int = 800, key: Any? = Unit): Float {
    val anim = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { anim.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing)) }
    return anim.value
}

/**
 * Slides up and fades in shortly after the screen opens. [index] staggers the
 * delay so cards arrive one after another.
 */
@Composable
fun Modifier.staggerIn(index: Int): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceAtMost(6) * 45L)
        a.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
    }
    return this.graphicsLayer {
        alpha = a.value.coerceIn(0f, 1f)
        translationY = (1f - a.value) * 16.dp.toPx()
    }
}

/** Shrinks a touch while pressed, springs back on release. */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource, pressed: Float = 0.96f): Modifier {
    val isPressed by interaction.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (isPressed) pressed else 1f,
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh),
        label = "press",
    )
    return this.scale(s)
}

/**
 * Swipe a row left to delete it. Past 35% of the width it flies off, gets deleted,
 * and an UNDO snackbar appears. Short swipes snap back.
 */
@Composable
fun SwipeToDelete(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val offset = remember { Animatable(0f) }
    var width by remember { mutableFloatStateOf(1f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var armed by remember { mutableFloatStateOf(0f) }

    Box(modifier.fillMaxWidth()) {
        // red layer revealed under the row
        val reveal = (abs(offset.value) / (width * 0.35f)).coerceIn(0f, 1f)
        Box(
            Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(14.dp))
                .background(RageColors.Blood.copy(alpha = 0.25f + 0.75f * reveal)),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Icon(
                painterResource(R.drawable.ic_trash), "Delete",
                tint = RageColors.Bone,
                modifier = Modifier.padding(end = 20.dp).scale(0.7f + 0.5f * reveal),
            )
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (abs(offset.value) > width * 0.35f) {
                                    offset.animateTo(-width * 1.1f, tween(160))
                                    onDelete()
                                    offset.snapTo(0f)
                                } else {
                                    offset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium))
                                }
                                armed = 0f
                            }
                        },
                        onDragCancel = { scope.launch { offset.animateTo(0f) } },
                    ) { change, dx ->
                        change.consume()
                        scope.launch {
                            val next = (offset.value + dx).coerceIn(-width, 0f)
                            offset.snapTo(next)
                            val nowArmed = if (abs(next) > width * 0.35f) 1f else 0f
                            if (nowArmed != armed) {
                                armed = nowArmed
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                }
        ) { content() }
    }
}

/**
 * Gold firework for a new PR. Plays once each time [trigger] goes up.
 * Draws sparks flying out from the middle plus a stamped "NEW PR".
 */
@Composable
fun GoldBurst(trigger: Int, modifier: Modifier = Modifier) {
    if (trigger == 0) return
    val p = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) { p.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val t = p.value
    if (t >= 1f) return
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(320.dp)) {
            val c = center
            val maxR = size.minDimension / 2
            val colors = listOf(RageColors.Gold, RageColors.Amber, RageColors.Rage, RageColors.Bone)
            repeat(28) { i ->
                val angle = (i / 28f) * 2 * Math.PI + (i % 3) * 0.12
                val speed = 0.55f + (i * 37 % 11) / 22f
                val r = maxR * speed * t
                val pos = Offset(c.x + (cos(angle) * r).toFloat(), c.y + (sin(angle) * r).toFloat())
                val tail = Offset(
                    c.x + (cos(angle) * r * 0.82f).toFloat(),
                    c.y + (sin(angle) * r * 0.82f).toFloat(),
                )
                val alpha = (1f - t).coerceIn(0f, 1f)
                drawLine(colors[i % colors.size].copy(alpha = alpha), tail, pos, strokeWidth = 3.dp.toPx() * (1f - t * 0.6f))
            }
            drawCircle(RageColors.Gold.copy(alpha = (0.35f * (1f - t * 1.6f)).coerceAtLeast(0f)), radius = maxR * 0.5f * t)
        }
        val stamp = if (t < 0.15f) 1.6f - t * 4f else 1f
        Text(
            "NEW PR",
            style = RageType.DisplayL.copy(fontSize = 44.sp),
            color = RageColors.Gold.copy(alpha = (1.4f - t * 1.4f).coerceIn(0f, 1f)),
            modifier = Modifier.scale(stamp),
        )
    }
}
