package com.d3nver.rage.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d3nver.rage.domain.Badges
import com.d3nver.rage.domain.MascotBrain
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.Mascot
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

fun Badges.Kind.icon(): RageIcon = when (this) {
    Badges.Kind.STREAK -> RageIcon.Flame
    Badges.Kind.PR -> RageIcon.Lifts
    Badges.Kind.REPS -> RageIcon.Train
    Badges.Kind.SESSIONS -> RageIcon.Run
    Badges.Kind.FUEL -> RageIcon.Food
    Badges.Kind.BODY -> RageIcon.Scale
}

/**
 * Round medal. Earned: maroon face, gold ring, and a slow light sweep across it.
 * Locked: dark face, and a red arc showing how close you are.
 */
@Composable
fun BadgeMedal(badge: Badges.Badge, size: Dp, modifier: Modifier = Modifier, plays: Int = 0) {
    val arc by animateFloatAsState(badge.fraction, tween(700, easing = FastOutSlowInEasing), label = "badgeArc")
    val shine by rememberInfiniteTransition(label = "shine").animateFloat(
        -1f, 2f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "shineX",
    )
    val strokeDp = size * 0.07f
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = strokeDp.toPx()
            val inner = Size(this.size.width - stroke, this.size.height - stroke)
            val tl = Offset(stroke / 2, stroke / 2)
            if (badge.earned) {
                drawCircle(Brush.linearGradient(listOf(RageColors.Maroon, RageColors.MaroonDeep)))
                drawCircle(RageColors.Gold, style = Stroke(stroke))
                // light sweep, clipped to the medal
                val full = this.size
                val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset.Zero, full)) }
                clipPath(circle) {
                    val x = this.size.width * shine
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, RageColors.Bone.copy(alpha = 0.18f), Color.Transparent),
                            start = Offset(x - this.size.width * 0.3f, 0f),
                            end = Offset(x + this.size.width * 0.3f, this.size.height),
                        )
                    )
                }
            } else {
                drawCircle(RageColors.Ember)
                drawArc(RageColors.Scar, 0f, 360f, false, tl, inner, style = Stroke(stroke))
                if (arc > 0f) drawArc(RageColors.Rage, -90f, 360f * arc, false, tl, inner, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        LottieIcon(
            badge.kind.icon(), null, if (badge.earned) RageColors.Gold else RageColors.Ash,
            size = size * 0.42f, plays = plays,
        )
    }
}

/** The medal hanging on its ribbon: red once earned, dark until then. */
@Composable
fun RibbonMedal(badge: Badges.Badge, size: Dp, modifier: Modifier = Modifier, plays: Int = 0) {
    Box(modifier.size(size, size * 1.32f)) {
        Canvas(Modifier.matchParentSize()) {
            val u = this.size.width / 76f
            val color = if (badge.earned) RageColors.Rage else RageColors.Scar
            fun tail(vararg p: Pair<Float, Float>) = drawPath(
                Path().apply {
                    p.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * u, y * u) else lineTo(x * u, y * u) }
                    close()
                },
                color,
            )
            tail(20f to 60f, 12f to 94f, 26f to 88f, 34f to 98f, 40f to 62f)
            tail(56f to 60f, 64f to 94f, 50f to 88f, 42f to 98f, 36f to 62f)
        }
        BadgeMedal(badge, size, plays = plays)
    }
}

/** Medal + name + progress, used on the medal wall. */
@Composable
fun BadgeTile(badge: Badges.Badge, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    var plays by remember { mutableIntStateOf(0) }
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { plays++; onClick() }
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RibbonMedal(badge, 68.dp, plays = plays)
        Text(
            badge.title, style = RageType.BodyS.copy(lineHeight = 15.sp),
            color = if (badge.earned) RageColors.Bone else RageColors.Ash,
            textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            if (badge.earned) "Earned" else "${badge.progress.coerceAtMost(badge.goal).grouped()} of ${badge.goal.grouped()}",
            style = RageType.BodyS,
            color = if (badge.earned) RageColors.Gold else RageColors.Ash,
        )
    }
}

/**
 * Slides down from the top when you earn a badge while using the app.
 * (In-app only. Rage never sends notifications.)
 */
@Composable
fun BadgeUnlockBanner(badge: Badges.Badge?, visible: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    AnimatedVisibility(
        visible = visible && badge != null,
        enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(200)),
        exit = slideOutVertically(tween(220)) { -it } + fadeOut(tween(160)),
        modifier = modifier,
    ) {
        val b = badge ?: return@AnimatedVisibility
        Row(
            Modifier
                .safeDrawingPadding()
                .padding(12.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(RageColors.Coal)
                .border(1.dp, RageColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Mascot(MascotBrain.Mood.MEDAL, 84.dp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Badge unlocked", style = RageType.Label, color = RageColors.Gold)
                Text(b.title, style = RageType.H1, color = RageColors.Bone)
                Text(b.description, style = RageType.BodyS, color = RageColors.Ash)
            }
            BadgeMedal(b, 44.dp, plays = if (visible) 1 else 0)
        }
    }
}
