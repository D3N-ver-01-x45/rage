package com.d3nver.rage.ui.soldier

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.d3nver.rage.domain.BodyScores
import com.d3nver.rage.domain.Reaction
import com.d3nver.rage.domain.SoldierLook
import com.d3nver.rage.ui.lottie.motionOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Which pictures the soldier is made of. */
enum class SoldierArt {
    /** Your character sheets, cut into moving parts. */
    Drawings,

    /** The [SoldierPart] slots: your own PNGs, with plain shapes for the ones that aren't there yet. */
    Parts,
}

/**
 * The Helm Soldier, alive. His body follows [scores], a [reaction] plays over the idle loop,
 * and [wings] puts the back-season wings on him. Raise [plays] to start the same reaction again.
 */
@Composable
fun HelmSoldierView(
    scores: BodyScores,
    modifier: Modifier = Modifier,
    reaction: Reaction? = null,
    plays: Int = 0,
    wings: Boolean = false,
    art: SoldierArt = SoldierArt.Drawings,
) {
    val upper by animateFloatAsState(scores.upperBodyMass, bouncy(), label = "upper")
    val lower by animateFloatAsState(scores.lowerBodyMass, bouncy(), label = "lower")
    val belly by animateFloatAsState(scores.bellyFullness, bouncy(), label = "belly")
    val now = BodyScores(upper, lower, belly, scores.energyLevel)
    // he squashes when you tap him and when he changes, then springs back
    val squash = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val moving = motionOn()
    fun bump(force: Float) {
        if (moving) scope.launch { squash.snapTo(force); squash.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)) }
    }
    LaunchedEffect(reaction, plays) { if (plays > 0 || reaction != null) bump(0.07f) }

    Box(
        modifier
            .semantics { contentDescription = describe(scores, reaction, wings) }
            .pointerInput(Unit) { detectTapGestures { bump(0.1f) } }
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0.96f)
                scaleX = 1 + squash.value
                scaleY = 1 - squash.value
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        when (art) {
            SoldierArt.Drawings -> DrawnSoldier(scores, now, reaction, plays, wings, moving)
            SoldierArt.Parts -> PartsSoldier(now, reaction, plays, wings, Modifier.aspectRatio(PARTS_W / PARTS_H))
        }
    }
}

private fun <T> bouncy() = spring<T>(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)

private class Act(val drawing: Int, val rig: SoldierRig, val since: Long)

/** Plays the cut-out drawings. A change of drawing fades quickly from one to the next. */
@Composable
private fun DrawnSoldier(target: BodyScores, now: BodyScores, reaction: Reaction?, plays: Int, wings: Boolean, moving: Boolean) {
    val assets = LocalContext.current.assets
    val inEditor = LocalInspectionMode.current
    val lastBody = remember { arrayOfNulls<SoldierLook.Body>(1) }
    val body = SoldierLook.body(target, lastBody[0]).also { lastBody[0] = it }
    val drawing = reaction?.let { SoldierLook.drawing(it, wings) } ?: SoldierLook.drawing(body, target.energyLevel)

    var clock by remember { mutableLongStateOf(0L) }
    var shown by remember { mutableStateOf(readyNow(inEditor, drawing) { SoldierRig.load(assets, drawing) }) }
    var leaving by remember { mutableStateOf<Act?>(null) }
    var wingRig by remember { mutableStateOf(readyNow(inEditor && wings, SoldierLook.WINGS) { SoldierRig.load(assets, SoldierLook.WINGS) }?.rig) }
    var broken by remember { mutableStateOf(false) }
    val mix = remember { Animatable(1f) }
    val open by animateFloatAsState(if (wings) 1f else 0f, bouncy(), label = "open")

    LaunchedEffect(moving) { if (moving) while (true) withFrameMillis { clock = it } }
    LaunchedEffect(wings) {
        if (wings && wingRig == null) wingRig = withContext(Dispatchers.IO) { runCatching { SoldierRig.load(assets, SoldierLook.WINGS) }.getOrNull() }
    }
    LaunchedEffect(drawing, if (reaction == null) 0 else plays) {
        if (shown?.drawing == drawing && reaction == null) return@LaunchedEffect
        val rig = withContext(Dispatchers.IO) { runCatching { SoldierRig.load(assets, drawing) }.getOrNull() }
        if (rig == null) { broken = shown == null; return@LaunchedEffect }
        leaving = shown
        shown = Act(drawing, rig, clock)
        if (leaving != null && moving) {
            mix.snapTo(0f)
            mix.animateTo(1f, tween(220))
        }
        mix.snapTo(1f)
        leaving = null
    }

    if (broken) {
        PartsSoldier(now, reaction, plays, wings, Modifier.aspectRatio(PARTS_W / PARTS_H))
        return
    }
    Canvas(Modifier.aspectRatio(SoldierRig.STAGE_W / SoldierRig.STAGE_H).fillMaxSize()) {
        val current = shown ?: return@Canvas
        val pace = 0.75f + 0.3f * now.energyLevel
        drawIntoCanvas { canvas ->
            val c = canvas.nativeCanvas
            c.save()
            c.scale(size.width / SoldierRig.STAGE_W, size.height / SoldierRig.STAGE_H)
            fun play(act: Act, alpha: Float) {
                val layer = if (alpha < 1f) c.saveLayerAlpha(null, (alpha * 255).toInt().coerceIn(0, 255)) else -1
                val time = (clock - act.since).coerceAtLeast(0) * (if (isReaction(act.drawing)) 1f else pace)
                act.rig.draw(c, time, shapeFor(act.drawing, now), wingRig.takeUnless { SoldierLook.hasOwnWings(act.drawing) }, open * (1 + 0.2f * now.upperBodyMass))
                if (layer >= 0) c.restoreToCount(layer)
            }
            // the old drawing stays solid until the new one has mostly covered it, so the dark never shines through
            leaving?.let { play(it, (2 - 2 * mix.value).coerceIn(0f, 1f)) }
            play(current, (2 * mix.value).coerceIn(0f, 1f))
            c.restore()
        }
    }
}

/**
 * One drawing playing its loop: lifting, sleeping, cheering. All drawings stand on the same line, so
 * put the bottom of this box on the ground of the page and his feet are on it. [height] includes his crest.
 */
@Composable
fun SoldierPose(drawing: Int, height: Dp, modifier: Modifier = Modifier) {
    val assets = LocalContext.current.assets
    val inEditor = LocalInspectionMode.current
    var clock by remember { mutableLongStateOf(0L) }
    var shown by remember { mutableStateOf(readyNow(inEditor, drawing) { SoldierRig.load(assets, drawing) }) }
    val moving = motionOn()
    LaunchedEffect(moving) { if (moving) while (true) withFrameMillis { clock = it } }
    // the old drawing stays until the new one is read, so he never blinks out
    LaunchedEffect(drawing) {
        if (shown?.drawing == drawing) return@LaunchedEffect
        val rig = withContext(Dispatchers.IO) { runCatching { SoldierRig.load(assets, drawing) }.getOrNull() } ?: return@LaunchedEffect
        shown = Act(drawing, rig, clock)
    }
    Canvas(modifier.height(height).aspectRatio(SoldierRig.STAGE_W / SoldierRig.STAGE_H).semantics { contentDescription = "Helm Soldier" }) {
        val act = shown ?: return@Canvas
        drawIntoCanvas { canvas ->
            val c = canvas.nativeCanvas
            c.save()
            c.scale(size.width / SoldierRig.STAGE_W, size.height / SoldierRig.STAGE_H)
            act.rig.draw(c, (clock - act.since).coerceAtLeast(0).toFloat(), SoldierRig.Shape(), null, 0f)
            c.restore()
        }
    }
}

/** A drawing that is already in memory (or needed at once, for the editor preview) shows from the first frame. */
private fun readyNow(loadNow: Boolean, drawing: Int, load: () -> SoldierRig): Act? =
    (SoldierRig.cached(drawing) ?: if (loadNow) runCatching(load).getOrNull() else null)?.let { Act(drawing, it, 0) }

private fun isReaction(drawing: Int) = SoldierLook.Body.entries.none { it.drawing == drawing }

/** What the chosen drawing doesn't show yet is added by bending it, so every step of a slider is visible. */
private fun shapeFor(drawing: Int, s: BodyScores): SoldierRig.Shape {
    val body = SoldierLook.Body.entries.firstOrNull { it.drawing == drawing }
    if (body != null) return SoldierRig.Shape(
        (s.upperBodyMass - body.upper).coerceIn(-0.5f, 0.5f),
        (s.lowerBodyMass - body.lower).coerceIn(-0.5f, 0.5f),
        (s.bellyFullness - body.belly).coerceIn(-0.5f, 0.6f),
    )
    // reactions were drawn on a middle build, and hands hold things there, so bend them less
    return SoldierRig.Shape((s.upperBodyMass - 0.5f) * 0.5f, (s.lowerBodyMass - 0.5f) * 0.6f, (s.bellyFullness - 0.15f) * 0.45f)
}

private fun describe(s: BodyScores, reaction: Reaction?, wings: Boolean): String {
    val doing = when (reaction) {
        Reaction.EATING -> "eating"
        Reaction.FULL_BURP -> "full and burping"
        Reaction.WING_UNLOCK -> "unlocking wings"
        Reaction.NEW_PR_ROAR -> "roaring after a new PR"
        Reaction.WEAK_DIZZY -> "weak and dizzy"
        Reaction.HYDRATING -> "drinking water"
        null -> "ready"
    }
    return "Helm Soldier, $doing${if (wings) ", with wings" else ""}"
}
