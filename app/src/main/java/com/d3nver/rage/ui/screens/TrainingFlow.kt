package com.d3nver.rage.ui.screens

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.R
import com.d3nver.rage.domain.Exercises
import com.d3nver.rage.domain.Intensity
import com.d3nver.rage.domain.Load
import com.d3nver.rage.domain.SoldierLook
import com.d3nver.rage.domain.Streak
import com.d3nver.rage.domain.Training
import com.d3nver.rage.domain.Xp
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.MainViewModel.Step
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.IntensityMatrix
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageDialog
import com.d3nver.rage.ui.components.RageTextField
import com.d3nver.rage.ui.components.Scene
import com.d3nver.rage.ui.components.Shield
import com.d3nver.rage.ui.components.SpeechBubble
import com.d3nver.rage.ui.components.TextLink
import com.d3nver.rage.ui.components.countUp
import com.d3nver.rage.ui.components.oneDecimal
import com.d3nver.rage.ui.components.pressScale
import com.d3nver.rage.ui.components.toNumberOrNull
import com.d3nver.rage.ui.soldier.SoldierPose
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/** The pages that cover the whole screen while you train: log a set, rest, finish, or take a bad day. */
@Composable
fun TrainingFlow(vm: MainViewModel, onHome: () -> Unit) {
    val step by vm.step.collectAsStateWithLifecycle()
    BackHandler(enabled = step != null) { vm.show(null) }
    AnimatedContent(
        step, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) },
        contentKey = { it?.let { s -> s::class to (s as? Step.LogSet)?.move } }, label = "training",
    ) { s ->
        when (s) {
            is Step.LogSet -> SetLogScreen(vm, s.move)
            is Step.SetSaved -> SetSavedScreen(vm, s)
            Step.DayDone -> DayDoneScreen(vm) { vm.show(null); onHome() }
            Step.BadDay -> BadDayScreen(vm) { vm.show(null); onHome() }
            null -> {}
        }
    }
}

/** Keeps taps from falling through to the page underneath. */
private fun Modifier.page(color: Color) = fillMaxSize().background(color).clickable(interactionSource = null, indication = null) {}

@Composable
private fun Back(label: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClickLabel = "Back", onClick = onBack)
            .height(44.dp).padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_chevron_left), null, tint = RageColors.Bone, modifier = Modifier.size(28.dp))
        Text(label, style = RageType.CardTitle, color = RageColors.Bone, maxLines = 1)
    }
}

// ---------- log a set ----------

@Composable
private fun SetLogScreen(vm: MainViewModel, move: Training.Move) {
    val t = vm.training.collectAsStateWithLifecycle().value ?: return
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val done = t.list.firstOrNull { it.move.name == move.name }?.done.orEmpty()
    // stays on the set you opened, so the page doesn't jump to the next one while it fades away
    val index = remember(move) { done.size }
    val last = remember(move, lifts) { Training.lastTime(lifts, move.name, index, t.day) }
    val haptics = LocalHapticFeedback.current

    var reps by rememberSaveable(move) { mutableIntStateOf(move.reps) }
    var weight by rememberSaveable(move) { mutableDoubleStateOf(done.lastOrNull()?.weightKg ?: last?.weightKg ?: 0.0) }
    var picked by rememberSaveable(move) { mutableStateOf<Int?>(null) }
    var failed by rememberSaveable(move) { mutableStateOf(false) }
    var saving by remember(move) { mutableStateOf(false) }
    var typing by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    val auto = Training.autoRir(move.reps, reps)
    val rir = when {
        move.timed -> null
        failed -> 0
        else -> picked ?: auto
    }
    val exercise = move.exercise
    val needsWeight = exercise?.bodyweight == false && weight <= 0
    val asks = !move.timed && rir == null
    val step = if (exercise?.isolation == true) 1.0 else 2.5

    fun change(by: Int) {
        val next = (reps + by).coerceIn(1, if (move.timed) 600 else 100)
        if (next == reps) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        reps = next
        picked = null // a new count starts a new guess
        failed = false
    }

    Column(Modifier.page(RageColors.MaroonDeep)) {
        Column(Modifier.weight(1f).verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth()) {
                LogBackdrop(Modifier.matchParentSize())
                Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp)) {
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { Back(Training.title(t.name), { vm.show(null) }, Modifier.offset(x = (-6).dp)) }
                        Stopwatch(t.log?.takeIf { t.running }?.startedAt)
                    }
                    SetPips(t.setsDone, maxOf(t.setsPlanned, t.setsDone + 1), Modifier.padding(top = 4.dp))
                    Box(Modifier.fillMaxWidth().height(204.dp)) {
                        // he has the right half to himself, the words have the left
                        SoldierPose(SoldierLook.training(move.name), 200.dp, Modifier.align(Alignment.BottomEnd).offset(x = 8.dp))
                        Column(Modifier.width(184.dp).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(Exercises.title(move.name), style = RageType.SceneH.copy(lineHeight = 32.sp), color = RageColors.Bone, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(if (index < move.sets) "Set ${index + 1} of ${move.sets}" else "Extra set", style = RageType.CardTitle, color = RageColors.Bone)
                            if (last != null) {
                                Column(Modifier.padding(top = 6.dp).background(RageColors.Bone, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 7.dp)) {
                                    Text("Beat last time", style = RageType.BodyS, color = RageColors.Void)
                                    Text(
                                        if (last.bodyweight && last.weightKg == 0.0) "${last.reps} ${if (move.timed) "s" else "reps"}" else "${last.weightKg.kg()} kg × ${last.reps}",
                                        style = RageType.NumberM.copy(fontSize = 17.sp), color = RageColors.Void, maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Column(Modifier.padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${if (move.timed) "Seconds" else "Reps"}, target ${move.reps}", style = RageType.CardTitle, color = RageColors.Bone, modifier = Modifier.padding(top = 10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RoundButton("−", "One less", RageColors.Void, 76.dp) { change(if (move.timed) -5 else -1) }
                    Text(
                        "$reps", color = RageColors.Bone, textAlign = TextAlign.Center, maxLines = 1,
                        style = with(LocalDensity.current) { RageType.Streak.copy(fontSize = 124.dp.toSp(), lineHeight = 156.dp.toSp()) },
                        modifier = Modifier.weight(1f).semantics { contentDescription = "$reps reps" },
                    )
                    RoundButton("+", "One more", RageColors.Rage, 76.dp) { change(if (move.timed) 5 else 1) }
                }
                Row(
                    Modifier.padding(top = 8.dp).fillMaxWidth().height(56.dp).background(RageColors.Void, CircleShape).padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RoundButton("−", "Less weight", RageColors.Ember, 48.dp) { weight = (weight - step).coerceAtLeast(0.0) }
                    Box(Modifier.weight(1f).height(48.dp).clip(CircleShape).clickable(onClickLabel = "Type the weight") { typing = true }, contentAlignment = Alignment.Center) {
                        Text(
                            when {
                                weight > 0 && exercise?.bodyweight == true -> "+${weight.kg()} kg"
                                weight > 0 -> "${weight.kg()} kg"
                                exercise?.bodyweight == false -> "Tap to set the weight"
                                else -> "Bodyweight"
                            },
                            style = if (weight > 0) RageType.NumberM.copy(fontSize = 22.sp) else RageType.CardTitle, color = RageColors.Bone,
                        )
                    }
                    RoundButton("+", "More weight", RageColors.Ember, 48.dp) { weight += step }
                }
                if (!move.timed) {
                    Text("Reps left in the tank (RIR)", style = RageType.H1, color = RageColors.Bone, modifier = Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 8.dp))
                    RirRow(rir, failed, asks) { picked = it; failed = false }
                    Text(
                        when {
                            failed -> "The weight stopped you, so RIR is 0. The coach won't add weight yet."
                            asks -> "Target reached. Tap how many more you could do."
                            picked != null -> "Your own call. That is the one that counts."
                            else -> "${move.reps} minus $reps is ${move.reps - reps}, filled in for you."
                        },
                        style = RageType.BodyM, color = RageColors.Bone, modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
                    )
                }
            }
        }
        Row(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!move.timed) OutlineButton(if (failed) "UNDO" else "HIT FAILURE", Modifier.weight(1f)) { failed = !failed; picked = null }
            RageButton(
                // says what is missing instead of sitting there grey
                if (needsWeight) "SET WEIGHT" else if (asks) "PICK RIR" else "SAVE SET",
                {
                    when {
                        needsWeight -> typing = true
                        asks -> scope.launch { scroll.animateScrollTo(scroll.maxValue) }
                        else -> { saving = true; vm.saveSet(move, index, reps, weight, rir) }
                    }
                },
                Modifier.weight(1.45f), iconRes = null, enabled = !saving,
            )
        }
    }

    if (typing) {
        var text by remember { mutableStateOf(if (weight > 0) weight.kg() else "") }
        val v = text.toNumberOrNull()
        RageDialog("Weight", { typing = false }, "SET", v != null && v in 0.0..999.0, { weight = v!!; typing = false }) {
            RageTextField(text, { text = it }, if (exercise?.bodyweight == true) "Added weight" else "Weight", numeric = true, suffix = "kg")
        }
    }
}

@Composable
private fun RirRow(rir: Int?, failed: Boolean, asks: Boolean, onPick: (Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (n in 0..5) {
            val on = n == rir
            val bg by animateColorAsState(if (!on) RageColors.Void else if (failed) RageColors.Rage else RageColors.Amber, label = "rir")
            val shape = RoundedCornerShape(14.dp)
            Box(
                Modifier.weight(1f).height(52.dp).clip(shape).background(bg)
                    .then(if (asks) Modifier.border(2.dp, RageColors.Bone, shape) else Modifier)
                    .selectable(on, role = Role.RadioButton) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onPick(n) }
                    .semantics { contentDescription = if (n == 5) "5 or more reps left" else "$n reps left" },
                contentAlignment = Alignment.Center,
            ) { Text(if (n == 5) "5+" else "$n", style = RageType.NumberM, color = if (on && !failed) RageColors.Void else RageColors.Bone) }
        }
    }
}

@Composable
private fun RoundButton(sign: String, description: String, color: Color, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(color).clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size * 0.34f)) {
            val w = 3.dp.toPx()
            drawLine(RageColors.Bone, Offset(0f, center.y), Offset(this.size.width, center.y), w, StrokeCap.Round)
            if (sign == "+") drawLine(RageColors.Bone, Offset(center.x, 0f), Offset(center.x, this.size.height), w, StrokeCap.Round)
        }
    }
}

@Composable
private fun OutlineButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.height(57.dp).clip(shape).border(2.dp, RageColors.Maroon, shape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = RageType.Button.copy(letterSpacing = 0.6.sp), color = RageColors.Bone, maxLines = 1) }
}

/** Every set of the day: done, this one, still to come. */
@Composable
private fun SetPips(done: Int, all: Int, modifier: Modifier) {
    Row(modifier.fillMaxWidth().semantics { contentDescription = "$done of $all sets done" }, horizontalArrangement = Arrangement.spacedBy(if (all > 24) 2.dp else 4.dp)) {
        repeat(all) { i ->
            Box(Modifier.weight(1f).height(8.dp).background(if (i < done) RageColors.Bone else if (i == done) RageColors.Amber else RageColors.Void, CircleShape))
        }
    }
}

/** Ticks every second since the first set. */
@Composable
private fun Stopwatch(startedAt: Long?) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) { if (startedAt != null) while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val s = if (startedAt == null) 0 else ((now - startedAt) / 1000).coerceAtLeast(0)
    Text(clock(s), style = RageType.NumberM, color = RageColors.Bone)
}

private fun clock(seconds: Long): String {
    val h = seconds / 3600
    val rest = "%02d".format(seconds % 60)
    return if (h > 0) "$h:${"%02d".format(seconds / 60 % 60)}:$rest" else "${seconds / 60}:$rest"
}

/** The page's red brush strokes, cut off at a slant. */
@Composable
private fun LogBackdrop(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        fun poly(color: Color, vararg p: Pair<Float, Float>) = drawPath(
            Path().apply { p.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * w, y * h) else lineTo(x * w, y * h) }; close() }, color,
        )
        poly(RageColors.Blood, 0f to 0f, 1f to 0f, 1f to 0.9f, 0f to 1f)
        poly(RageColors.Maroon, 0f to 0.86f, 0.74f to 0f, 1f to 0f, 1f to 0.1f, 0.36f to 0.964f, 0f to 1f)
    }
}

// ---------- set saved ----------

@Composable
private fun SetSavedScreen(vm: MainViewModel, step: Step.SetSaved) {
    val t = vm.training.collectAsStateWithLifecycle().value ?: return
    val s = step.saved
    val name = Exercises.title(s.set.lift).lowercase()
    val next = t.next
    val (title, line) = if (s.unlocked != null) "STEP UP" to "${Exercises.title(s.unlocked)} unlocked for next time." else when (s.result) {
        Training.Result.FIRST -> "FIRST MARK" to "Your first $name. Next time you beat it."
        Training.Result.RECORD -> "NEW RECORD" to "Your best $name so far."
        Training.Result.STRONGER -> "STRONGER" to "You beat your last $name."
        Training.Result.FAILURE -> "ALL OUT" to "You found your limit. That is worth knowing."
        Training.Result.SAVED -> "SET SAVED" to "Work done. It shows on your day."
    }
    val record = s.result == Training.Result.RECORD && s.unlocked == null
    val proud = record || s.unlocked != null || s.result == Training.Result.STRONGER || s.result == Training.Result.FIRST

    Box(Modifier.page(RageColors.Blood)) {
        Rays(Modifier.matchParentSize())
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = RageType.DisplayL, color = if (record) RageColors.Gold else RageColors.Bone, modifier = Modifier.padding(top = 24.dp))
            Text(
                if (s.levelUp) "Level ${s.level.level}! $line" else line,
                style = RageType.CardTitle, color = RageColors.Bone, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
            )
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                SoldierPose(if (s.levelUp) 16 else if (proud) 8 else 19, minOf(maxHeight, 370.dp))
            }
            Text(
                if (s.xp > 0) "+${s.xp} XP" else "Daily XP is full",
                style = RageType.NumberM, color = RageColors.Void,
                modifier = Modifier.background(RageColors.Bone, CircleShape).padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp).fillMaxWidth().background(RageColors.Void, RoundedCornerShape(28.dp)).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (next != null) {
                    RestTimer(step.restUntil)
                    RageButton("NEXT SET", { vm.show(Step.LogSet((t.list.firstOrNull { it.move.name == s.set.lift && !it.finished } ?: next).move)) }, iconRes = null)
                    TextLink("Finish day", { vm.finishDay() }, Modifier.padding(top = 4.dp))
                } else {
                    Text("Every set is done.", style = RageType.H1, color = RageColors.Bone, modifier = Modifier.padding(bottom = 16.dp))
                    RageButton("FINISH ${Training.title(t.name).uppercase()}", { vm.finishDay() }, iconRes = null)
                }
            }
        }
    }
}

@Composable
private fun RestTimer(until: Long) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(until) {
        while (now < until) { delay(200); now = System.currentTimeMillis() }
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val left = (until - now).coerceAtLeast(0)
    Text(if (left > 0) "Rest" else "Rested. Go.", style = RageType.CardTitle, color = RageColors.Bone)
    Text(
        clock((left + 999) / 1000), color = RageColors.Bone, maxLines = 1,
        style = with(LocalDensity.current) { RageType.Streak.copy(fontSize = 68.dp.toSp(), lineHeight = 92.dp.toSp()) },
    )
    val lit = (left * 10f / MainViewModel.REST_MILLIS)
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(10) { i -> Box(Modifier.weight(1f).height(8.dp).background(if (i < lit) RageColors.Amber else RageColors.Scar, CircleShape)) }
    }
}

@Composable
private fun Rays(modifier: Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height * 0.38f)
        val far = size.height
        repeat(12) { i ->
            val a = Math.PI / 6 * i
            val b = a + Math.PI / 12
            drawPath(
                Path().apply {
                    moveTo(c.x, c.y)
                    lineTo(c.x + far * cos(a).toFloat(), c.y + far * sin(a).toFloat())
                    lineTo(c.x + far * cos(b).toFloat(), c.y + far * sin(b).toFloat())
                    close()
                },
                RageColors.Maroon,
            )
        }
    }
}

// ---------- day finished ----------

@Composable
private fun DayDoneScreen(vm: MainViewModel, onHome: () -> Unit) {
    val t = vm.training.collectAsStateWithLifecycle().value ?: return
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val rests by vm.rests.collectAsStateWithLifecycle()
    val loads = remember(workouts, lifts) { Load.byDay(workouts, lifts) }
    val xp = remember(workouts, lifts) { Xp.byDay(workouts, lifts) }
    val load = loads[t.day]
    val session = workouts.firstOrNull { it.id == t.log?.workoutId }
    val level = Xp.level(xp.values.sum())
    val today = xp[t.day] ?: 0
    val streak = Streak.current(loads.keys, rests.map { it.day }.toSet(), t.day)

    Column(Modifier.page(RageColors.Void)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Scene(Backdrop.Battle, 296.dp) {
                SoldierPose(16, 268.dp, Modifier.align(Alignment.BottomEnd).offset(x = 16.dp, y = (-4).dp))
                Column(Modifier.padding(start = 20.dp, top = 14.dp).width(212.dp)) {
                    Text("${Training.title(t.name).uppercase()} DONE", style = RageType.DisplayL.copy(fontSize = if (t.name.length > 9) 28.sp else 38.sp, lineHeight = 42.sp), color = RageColors.Bone)
                    Text("Level ${level.level}", style = RageType.SceneH, color = RageColors.Bone, modifier = Modifier.padding(top = 10.dp))
                    Text(
                        (if (today >= Xp.DAILY_CAP) "+$today XP, the daily cap." else "+$today XP today.") + " Rest never takes it away.",
                        style = RageType.BodyM, color = RageColors.Bone, modifier = Modifier.padding(top = 6.dp).width(158.dp),
                    )
                }
            }
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(Modifier.padding(top = 10.dp)) {
                    listOf(
                        Triple("${countUp(t.setsDone)}", "sets", RageColors.Bone),
                        Triple("${countUp(session?.minutes ?: load?.minutes ?: 0)}", "minutes", RageColors.Bone),
                        Triple("${countUp(load?.ratio ?: 0.0).oneDecimal()}x", "usual day", RageColors.Bone),
                        Triple("${countUp(streak)}", "in a row", RageColors.Gold),
                    ).forEach { (n, label, color) ->
                        Column(Modifier.weight(1f)) {
                            Text(n, style = RageType.NumberM.copy(fontSize = 24.sp), color = color, maxLines = 1)
                            Text(label, style = RageType.BodyS, color = RageColors.Bone, maxLines = 1)
                        }
                    }
                }
                if (load != null) {
                    Text("Your day on the matrix", style = RageType.H1, color = RageColors.Bone)
                    val hard = session?.let { Intensity.of(it.intensity) } ?: Intensity.HARD
                    val minutes = session?.minutes ?: load.minutes
                    IntensityMatrix(load.usual, mine = hard to minutes)
                    Text(
                        "${hard.label} work for $minutes minutes. That colors today ${load.level.colorName()} on your calendar.",
                        style = RageType.BodyM, color = RageColors.Bone, modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }
        }
        RageButton("BACK TO HOME", onHome, Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), iconRes = null)
    }
}

private fun Load.Level.colorName(): String = when (this) {
    Load.Level.LIGHT -> "light yellow"
    Load.Level.STEADY -> "yellow"
    Load.Level.USUAL -> "orange"
    Load.Level.HARD -> "orange-red"
    Load.Level.ALL_OUT -> "deep red"
}

// ---------- a bad day ----------

@Composable
private fun BadDayScreen(vm: MainViewModel, onHome: () -> Unit) {
    val t = vm.training.collectAsStateWithLifecycle().value ?: return
    val today by vm.today.collectAsStateWithLifecycle()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val rests by vm.rests.collectAsStateWithLifecycle()
    val trained = remember(workouts, lifts) { Load.byDay(workouts, lifts).keys }
    val streak = Streak.current(trained, rests.map { it.day }.toSet(), today)
    // looked up once, so the words don't change while the page fades away
    val covered = remember { Streak.canTakeBadDay(rests, trained, today) }

    Box(Modifier.page(RageColors.MaroonDeep)) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawPath(Path().apply { moveTo(0f, h * 0.55f); lineTo(w * 0.72f, 0f); lineTo(w, 0f); lineTo(w * 0.26f, h * 0.67f); lineTo(0f, h * 0.68f); close() }, RageColors.Ember)
            drawPath(Path().apply { moveTo(w * 0.63f, h * 0.67f); lineTo(w, h * 0.31f); lineTo(w, h * 0.5f); lineTo(w * 0.83f, h * 0.67f); close() }, RageColors.Maroon)
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
            Back("Back", { vm.show(null) }, Modifier.padding(top = 4.dp).offset(x = (-6).dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
                SpeechBubble(if (covered) "Rest today. Go back stronger tomorrow." else "Rest if you need it. I'll be here.")
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                SoldierPose(12, minOf(maxHeight, 420.dp))
            }
            Row(Modifier.padding(top = 14.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Shield(52.dp, if (covered) RageColors.Bone else RageColors.Ash, if (covered) RageColors.Maroon else null)
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            !covered -> "This week's shield is used"
                            streak > 0 -> "Your $streak stays $streak"
                            else -> "Rest counts too"
                        },
                        style = RageType.SceneH.copy(fontSize = 28.sp), color = RageColors.Bone,
                    )
                    Text(
                        if (covered) "One bad day a week is covered. Today gets a shield, not a color."
                        else "Resting is still fine, but the streak starts over tomorrow. One easy set keeps it.",
                        style = RageType.BodyM, color = RageColors.Bone,
                    )
                }
            }
            LightButton("REST TODAY") { if (covered) vm.takeBadDay(); onHome() }
            RageButton(
                "I'LL DO ONE SET", { val next = t.next; if (next != null) vm.show(Step.LogSet(next.move)) else vm.show(null) },
                Modifier.padding(top = 12.dp, bottom = 12.dp), iconRes = null,
            )
        }
    }
}

@Composable
private fun LightButton(text: String, onClick: () -> Unit) {
    val touch = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxWidth().pressScale(touch).height(56.dp).clip(RoundedCornerShape(16.dp)).background(RageColors.Bone)
            .clickable(touch, null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = RageType.Button, color = RageColors.Void) }
}
