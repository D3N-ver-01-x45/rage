package com.d3nver.rage.ui.soldier

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.d3nver.rage.domain.BodyScores
import com.d3nver.rage.domain.Reaction
import com.d3nver.rage.ui.lottie.motionOn
import com.d3nver.rage.ui.theme.RageColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * The slots for your own cropped PNGs.
 *
 * To drop one in: crop the part, name it like [drawable] (for example `soldier_head.png`) and put it in
 * `app/src/main/res/drawable-nodpi/`. Nothing else to change. Until a file exists, its slot shows a plain
 * shape, so the app always builds and runs.
 *
 * [frame] is where the part sits on a stage of 100 by 106, and [joint] is the point it turns around.
 * The picture is fitted inside the frame, so keep about the same proportions.
 */
enum class SoldierPart(val drawable: String, val frame: Rect, val joint: Offset) {
    // listed from back to front
    WingLeft("soldier_wing_left", Rect(0f, 16f, 42f, 72f), Offset(41f, 54f)),
    WingRight("soldier_wing_right", Rect(58f, 16f, 100f, 72f), Offset(59f, 54f)),
    Cape("soldier_cape", Rect(24f, 50f, 76f, 96f), Offset(50f, 52f)),
    LegLeft("soldier_leg_left", Rect(35f, 77f, 49f, 104f), Offset(43f, 79f)),
    LegRight("soldier_leg_right", Rect(51f, 77f, 65f, 104f), Offset(57f, 79f)),
    Body("soldier_body", Rect(34f, 48f, 66f, 85f), Offset(50f, 84f)),
    Belly("soldier_belly", Rect(36f, 61f, 64f, 81f), Offset(50f, 71f)),
    ArmLeft("soldier_arm_left", Rect(20f, 50f, 38f, 82f), Offset(35f, 54f)),
    ArmRight("soldier_arm_right", Rect(62f, 50f, 80f, 82f), Offset(65f, 54f)),
    Head("soldier_head", Rect(29f, 4f, 71f, 54f), Offset(50f, 52f));

    /** The id of your PNG, or 0 while there is none. Looked up by name, so the code compiles without the file. */
    @SuppressLint("DiscouragedApi")
    fun find(context: Context): Int = context.resources.getIdentifier(drawable, "drawable", context.packageName)
}

const val PARTS_W = 100f
const val PARTS_H = 106f

/** A soldier put together from [SoldierPart]s, each one its own layer with its own motion. */
@Composable
fun PartsSoldier(scores: BodyScores, reaction: Reaction?, plays: Int, wings: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val art = remember(context) { SoldierPart.entries.associateWith { it.find(context) } }
    val moving = motionOn()
    val loop = rememberInfiniteTransition(label = "soldier")
    val turn by loop.animateFloat(
        0f, if (moving) 1f else 0f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "turn",
    )
    val wingsOpen by animateFloatAsState(if (wings || reaction == Reaction.WING_UNLOCK) 1f else 0f, soft(), label = "wings")
    val act = remember { Animatable(0f) }
    LaunchedEffect(reaction, plays) {
        if (reaction != null) act.snapTo(0f)
        act.animateTo(if (reaction == null) 0f else 1f, soft())
    }

    BoxWithConstraints(modifier) {
        val unit = minOf(maxWidth / PARTS_W, maxHeight / PARTS_H)
        Box(Modifier.size(unit * PARTS_W, unit * PARTS_H)) {
            SoldierPart.entries.forEach { part ->
                val f = part.frame
                val placed = Modifier
                    .offset(unit * f.left, unit * f.top)
                    .size(unit * f.width, unit * f.height)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin((part.joint.x - f.left) / f.width, (part.joint.y - f.top) / f.height)
                        pose(part, turn, scores, reaction, act.value, wingsOpen, unit.toPx())
                    }
                val id = art.getValue(part)
                if (id != 0) Image(painterResource(id), null, placed, contentScale = ContentScale.Fit)
                else Canvas(placed) { silhouette(part) }
            }
        }
    }
}

private fun <T> soft() = spring<T>(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)

/** Where a part is at this moment. [turn] is the idle loop, [act] springs from 0 to 1 when a reaction starts. */
private fun GraphicsLayerScope.pose(
    part: SoldierPart, turn: Float, scores: BodyScores, reaction: Reaction?, act: Float, wingsOpen: Float, unit: Float,
) {
    fun wave(speed: Int = 1, late: Float = 0f) = sin(2 * PI.toFloat() * (turn * speed - late))
    val left = part == SoldierPart.ArmLeft || part == SoldierPart.LegLeft || part == SoldierPart.WingLeft
    val side = if (left) 1f else -1f
    val feet = part == SoldierPart.LegLeft || part == SoldierPart.LegRight
    // breathing lifts everything above the hips; a roar jumps, a weak soldier sways
    if (!feet) translationY = -0.7f * unit * wave()
    if (reaction == Reaction.NEW_PR_ROAR) translationY -= 4f * unit * act * abs(wave(2))
    if (reaction == Reaction.WEAK_DIZZY && !feet) translationX = 1.6f * unit * act * wave()

    when (part) {
        SoldierPart.Head -> rotationZ = when (reaction) {
            Reaction.FULL_BURP -> -12f * act
            Reaction.EATING -> 5f * act * wave(4)
            Reaction.WEAK_DIZZY -> act * (8f + 9f * wave())
            Reaction.NEW_PR_ROAR, Reaction.HYDRATING -> -7f * act
            else -> 1.6f * wave(late = 0.15f)
        }
        SoldierPart.ArmLeft, SoldierPart.ArmRight -> {
            scaleX = 0.8f + 0.75f * scores.upperBodyMass
            rotationZ = side * when (reaction) {
                Reaction.EATING -> act * (-115f + 9f * wave(4))
                Reaction.HYDRATING -> if (left) 4f else act * -120f
                Reaction.NEW_PR_ROAR, Reaction.WING_UNLOCK -> act * (135f + 6f * wave(2))
                Reaction.WEAK_DIZZY -> -6f * act
                else -> 7f + 3f * wave(late = 0.1f)
            }
        }
        SoldierPart.LegLeft, SoldierPart.LegRight -> scaleX = 0.75f + 0.65f * scores.lowerBodyMass
        SoldierPart.Body -> { scaleX = 0.88f + 0.3f * scores.upperBodyMass; scaleY = 1f + 0.012f * wave() }
        SoldierPart.Belly -> {
            val gulp = if (reaction == Reaction.EATING || reaction == Reaction.FULL_BURP) 0.06f * act * wave(4) else 0f
            scaleX = 0.7f + 0.75f * scores.bellyFullness + gulp
            scaleY = 0.8f + 0.3f * scores.bellyFullness + gulp
        }
        SoldierPart.Cape -> { rotationZ = 2.2f * wave(late = 0.3f); scaleX = 0.95f + 0.25f * scores.upperBodyMass }
        SoldierPart.WingLeft, SoldierPart.WingRight -> {
            val flap = if (reaction == Reaction.WING_UNLOCK) 14f * wave(3) else 5f * wave(late = 0.1f)
            rotationZ = side * (flap - 55f * (1 - wingsOpen))
            scaleX = wingsOpen
            scaleY = wingsOpen
            alpha = wingsOpen.coerceIn(0f, 1f)
        }
    }
}

/** The stand-in shapes: flat and simple on purpose, so it's clear which slots still wait for your art. */
private fun DrawScope.silhouette(part: SoldierPart) {
    fun shape(color: Color, build: Path.() -> Unit) = drawPath(Path().apply(build), color)
    fun Path.line(vararg p: Float) {
        moveTo(p[0] * size.width, p[1] * size.height)
        for (i in 2 until p.size step 2) lineTo(p[i] * size.width, p[i + 1] * size.height)
        close()
    }
    fun box(color: Color, x: Float, y: Float, w: Float, h: Float, round: Float) = drawRoundRect(
        color, Offset(x * size.width, y * size.height), Size(w * size.width, h * size.height),
        androidx.compose.ui.geometry.CornerRadius(round * size.width),
    )
    when (part) {
        SoldierPart.Head -> {
            shape(RageColors.Rage) {
                moveTo(size.width * .36f, size.height * .3f)
                quadraticTo(size.width * .3f, size.height * .05f, size.width * .4f, 0f)
                quadraticTo(size.width * .95f, 0f, size.width * .97f, size.height * .55f)
                lineTo(size.width * .75f, size.height * .4f)
                close()
            }
            shape(RageColors.Bone) {
                moveTo(size.width * .08f, size.height * .58f)
                quadraticTo(size.width * .08f, size.height * .22f, size.width * .48f, size.height * .22f)
                quadraticTo(size.width * .9f, size.height * .22f, size.width * .9f, size.height * .58f)
                lineTo(size.width * .82f, size.height * .97f)
                lineTo(size.width * .58f, size.height * .97f)
                lineTo(size.width * .58f, size.height * .72f)
                lineTo(size.width * .4f, size.height * .72f)
                lineTo(size.width * .4f, size.height * .97f)
                lineTo(size.width * .18f, size.height * .97f)
                close()
            }
            shape(RageColors.Void) { line(.17f, .5f, .42f, .58f, .42f, .68f, .2f, .64f) }
            shape(RageColors.Void) { line(.81f, .5f, .56f, .58f, .56f, .68f, .78f, .64f) }
        }
        SoldierPart.Body -> {
            shape(RageColors.Maroon) { line(.04f, .1f, .3f, 0f, .7f, 0f, .96f, .1f, .82f, .68f, .92f, 1f, .08f, 1f, .18f, .68f) }
            box(RageColors.Scar, .14f, .66f, .72f, .1f, .03f)
        }
        SoldierPart.Belly -> drawOval(RageColors.Blood)
        SoldierPart.ArmLeft, SoldierPart.ArmRight -> {
            box(RageColors.Steel, .22f, 0f, .56f, .72f, .28f)
            box(RageColors.Scar, .16f, .58f, .68f, .4f, .26f)
        }
        SoldierPart.LegLeft, SoldierPart.LegRight -> {
            box(RageColors.Steel, .2f, 0f, .6f, .8f, .2f)
            box(RageColors.Scar, .08f, .74f, .84f, .24f, .2f)
        }
        SoldierPart.Cape -> shape(RageColors.MaroonDeep) { line(.28f, 0f, .72f, 0f, 1f, 1f, .78f, .9f, .5f, .97f, .22f, .9f, 0f, 1f) }
        SoldierPart.WingLeft, SoldierPart.WingRight -> {
            fun x(v: Float) = if (part == SoldierPart.WingLeft) v else 1 - v
            listOf(floatArrayOf(.02f, .04f), floatArrayOf(.0f, .3f), floatArrayOf(.08f, .54f), floatArrayOf(.24f, .74f)).forEachIndexed { i, tip ->
                shape(if (i % 2 == 0) RageColors.Amber else RageColors.Rage) {
                    line(x(1f), .6f, x(.72f), .28f + i * .11f, x(tip[0]), tip[1], x(.5f), .5f + i * .1f, x(.96f), .8f)
                }
            }
        }
    }
}
