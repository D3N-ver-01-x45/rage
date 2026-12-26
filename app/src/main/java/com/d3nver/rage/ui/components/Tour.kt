package com.d3nver.rage.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.ui.lottie.Mascot
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

/** One stop of the quick tour. target = id given to Modifier.tourTarget, or null for a centered intro. */
data class TourStep(val target: String?, val title: String, val body: String)

val RageTourSteps = listOf(
    TourStep(null, "Rise up, soldier.", "I'm your Helm Soldier. Quick tour: 5 stops, about 20 seconds. Skip whenever you want."),
    TourStep("hero", "Trained days in a row", "Every day you train adds one. Rest days of your plan get a shield and never break it. One bad day a week is covered too."),
    TourStep("panel", "Today in numbers", "What you ate, what you burn, and your contributions. Every set counts as one, by itself. Yellow is light, red is all out."),
    TourStep("fab", "Log anything", "Your first set starts the day. No work, no mark. Food and weight are in here too."),
    TourStep("menu", "Everything else", "Your level and how much it asks of a day. A bad day, a run, your medals and other extras live here too."),
    TourStep("nav", "Your pages", "Train holds today's list. Progress shows if you are getting stronger. Tools has food, training plans and your body."),
    TourStep(null, "Yours alone", "No account and no internet. Everything you log stays on this phone."),
)

private val tourMoods = listOf(Mood.FLEX, Mood.PR, Mood.EAT, Mood.LIFT, Mood.POINT, Mood.IDLE, Mood.GUARD)

/** Where each tour target sits on screen, filled in by Modifier.tourTarget. */
class TourState {
    val targets = mutableStateMapOf<String, Rect>()
    var step by mutableStateOf(-1)          // -1 = tour not running
    val running get() = step >= 0

    companion object {
        val Saver = Saver<TourState, Int>({ it.step }, { TourState().apply { step = it } })
    }
}

val LocalTour = staticCompositionLocalOf { TourState() }

/** Marks this element so the tour spotlight can find it. */
@Composable
fun Modifier.tourTarget(id: String): Modifier {
    val tour = LocalTour.current
    return this.onGloballyPositioned { tour.targets[id] = it.boundsInRoot() }
}

/**
 * Dims the screen, cuts a glowing hole around the current target (the hole glides
 * from stop to stop), and shows a coach bubble with Back / Next / Skip.
 */
@Composable
fun TourOverlay(tour: TourState, steps: List<TourStep>, onFinish: () -> Unit) {
    if (!tour.running) return
    val step = steps[tour.step.coerceIn(0, steps.lastIndex)]
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { } } // block taps on the app underneath
    ) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val pad = 10f
        val target = step.target?.let { tour.targets[it] }
            ?: Rect(Offset(w / 2, h * 0.42f), Size(0f, 0f))
        val spring = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)
        val left by animateFloatAsState(target.left - pad, spring, label = "l")
        val top by animateFloatAsState(target.top - pad, spring, label = "t")
        val right by animateFloatAsState(target.right + pad, spring, label = "r")
        val bottom by animateFloatAsState(target.bottom + pad, spring, label = "b")
        val pulse by rememberInfiniteTransition(label = "spot").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1200), RepeatMode.Restart), label = "pulse",
        )
        val dim by animateFloatAsState(0.78f, tween(400), label = "dim")

        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawRect(RageColors.Void.copy(alpha = dim))
            if (step.target != null) {
                val r = CornerRadius(18.dp.toPx())
                drawRoundRect(Color.Black, Offset(left, top), Size(right - left, bottom - top), r, blendMode = BlendMode.Clear)
                drawRoundRect(RageColors.Gold, Offset(left, top), Size(right - left, bottom - top), r, style = Stroke(2.dp.toPx()))
                val grow = 14.dp.toPx() * pulse
                drawRoundRect(
                    RageColors.Gold.copy(alpha = 0.6f * (1f - pulse)),
                    Offset(left - grow, top - grow), Size(right - left + 2 * grow, bottom - top + 2 * grow),
                    CornerRadius(18.dp.toPx() + grow), style = Stroke(2.dp.toPx()),
                )
            }
        }

        // put the bubble on the half of the screen the spotlight isn't using
        val bubbleAtTop = step.target != null && (top + bottom) / 2 > h * 0.5f
        Column(
            Modifier
                .align(if (bubbleAtTop) Alignment.TopCenter else Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(16.dp)
                .fillMaxWidth(),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("QUICK TOUR · ${tour.step + 1} OF ${steps.size}", style = RageType.LabelCaps, color = RageColors.Ash)
                TextButton(onClick = onFinish) { Text("Skip tour ✕", color = RageColors.Bone) }
            }
            AnimatedContent(
                targetState = tour.step,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(220)) + slideInHorizontally { it / 6 * dir }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally { -it / 6 * dir })
                },
                label = "tourStep",
            ) { i ->
                val s = steps[i.coerceIn(0, steps.lastIndex)]
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(RageColors.Coal)
                        .border(1.dp, RageColors.Scar, RoundedCornerShape(20.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Mascot(tourMoods[i % tourMoods.size], 92.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(s.title, style = RageType.H1.copy(fontSize = RageType.H1.fontSize * 1.1f), color = RageColors.Bone)
                    }
                    Text(s.body, style = RageType.BodyM, color = RageColors.Ash)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // progress dots: the current one stretches into a bar
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            steps.indices.forEach { d ->
                                val wDot by animateFloatAsState(if (d == i) 22f else 6f, label = "dot")
                                Box(
                                    Modifier
                                        .size(width = wDot.dp, height = 6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (d <= i) RageColors.Rage else RageColors.Scar)
                                )
                            }
                        }
                        if (i > 0) TextButton(onClick = { tour.step = i - 1 }) { Text("←", color = RageColors.Ash) }
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.width(140.dp)) {
                            RageButton(
                                if (i == steps.lastIndex) "LET'S GO" else "NEXT",
                                onClick = { if (i == steps.lastIndex) onFinish() else tour.step = i + 1 },
                                iconRes = null,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
