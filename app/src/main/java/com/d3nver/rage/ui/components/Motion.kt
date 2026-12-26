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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.RageIcon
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
    var lidOpens by remember { mutableIntStateOf(0) } // the bin opens when a swipe is far enough

    Box(modifier.fillMaxWidth()) {
        // red layer revealed under the row
        val reveal = (abs(offset.value) / (width * 0.35f)).coerceIn(0f, 1f)
        Box(
            Modifier
                .matchParentSize()
                .background(RageColors.Blood.copy(alpha = if (offset.value == 0f) 0f else 0.25f + 0.75f * reveal)),
            contentAlignment = Alignment.CenterEnd,
        ) {
            LottieIcon(
                RageIcon.Trash, null, RageColors.Bone,
                Modifier.padding(end = 20.dp).scale(0.7f + 0.5f * reveal),
                plays = lidOpens,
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
                                if (nowArmed == 1f) lidOpens++
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                }
        ) { content() }
    }
}

/** True for a moment each time [key] goes up. The mascot cheers while it is true. */
@Composable
fun cheering(key: Int): Boolean {
    var on by remember { mutableStateOf(false) }
    var last by remember { mutableIntStateOf(key) }
    LaunchedEffect(key) {
        if (key == last) return@LaunchedEffect
        last = key
        on = true
        delay(2600)
        on = false
    }
    return on
}
