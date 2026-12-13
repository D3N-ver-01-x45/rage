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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.d3nver.rage.R
import com.d3nver.rage.domain.Badges
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

fun Badges.Kind.icon(): Int = when (this) {
    Badges.Kind.STREAK -> R.drawable.ic_flame
    Badges.Kind.PR -> R.drawable.ic_prs
    Badges.Kind.REPS -> R.drawable.ic_train
    Badges.Kind.SESSIONS -> R.drawable.ic_train
    Badges.Kind.FUEL -> R.drawable.ic_food
    Badges.Kind.BODY -> R.drawable.ic_scale
}

/**
 * Round medal. Earned: maroon face, gold ring, and a slow light sweep across it.
 * Locked: dark face, and a red arc showing how close you are.
 */
@Composable
fun BadgeMedal(badge: Badges.Badge, size: Dp, modifier: Modifier = Modifier) {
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
        Icon(
            painterResource(badge.kind.icon()), null,
            tint = if (badge.earned) RageColors.Gold else RageColors.Ash,
            modifier = Modifier.size(size * 0.42f),
        )
    }
}

/** Medal + name + progress, used in the badge grid. */
@Composable
fun BadgeTile(badge: Badges.Badge, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BadgeMedal(badge, 64.dp)
        Text(
            badge.title, style = RageType.LabelSmall,
            color = if (badge.earned) RageColors.Bone else RageColors.Ash,
            textAlign = TextAlign.Center, maxLines = 1,
        )
        Text(
            if (badge.earned) "EARNED" else "${badge.progress.coerceAtMost(badge.goal).grouped()} / ${badge.goal.grouped()}",
            style = RageType.Caption,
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
            BadgeMedal(b, 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("BADGE UNLOCKED", style = RageType.LabelSmall, color = RageColors.Gold)
                Text(b.title, style = RageType.H1, color = RageColors.Bone)
                Text(b.description, style = RageType.Caption, color = RageColors.Ash)
            }
        }
    }
}
