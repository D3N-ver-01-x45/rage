package com.d3nver.rage.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.Exercises
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.Celebration
import com.d3nver.rage.ui.components.ConfirmDeleteDialog
import com.d3nver.rage.ui.components.EmptyScene
import com.d3nver.rage.ui.components.LogSheet
import com.d3nver.rage.ui.components.Scene
import com.d3nver.rage.ui.components.SceneTitle
import com.d3nver.rage.ui.components.SpeechBubble
import com.d3nver.rage.ui.components.Stat
import com.d3nver.rage.ui.components.StatStrip
import com.d3nver.rage.ui.components.cheering
import com.d3nver.rage.ui.lottie.Mascot
import com.d3nver.rage.ui.lottie.MuscleMap
import com.d3nver.rage.ui.components.EmptyNote
import com.d3nver.rage.ui.components.GoldBadge
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.LongDate
import com.d3nver.rage.ui.components.ProgressChart
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.RageTextField
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.SwipeToDelete
import com.d3nver.rage.ui.components.countUp
import com.d3nver.rage.ui.components.oneDecimal
import com.d3nver.rage.ui.components.staggerIn
import com.d3nver.rage.ui.components.toNumberOrNull
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate
import kotlin.math.abs

val DefaultLifts = listOf("Squat", "Bench", "Deadlift", "OHP")
val BodyweightMoves = listOf("Pull-ups", "Push-ups", "Burpees", "Dips")

private enum class Metric(val label: String) { Top("Top set"), Volume("Volume") }

/** Every set you log is a commit: this page is the chart and the log for all of them. */
@Composable
fun PrScreen(
    vm: MainViewModel,
    onNewPr: (Celebration) -> Unit,
    openLog: Boolean = false,
    openLift: String? = null,
    onLogOpened: () -> Unit = {},
) {
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(DefaultLifts.first()) }
    var metric by rememberSaveable { mutableStateOf(Metric.Top) }
    var onlySelected by rememberSaveable { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<LiftSet?>(null) }
    var logged by remember { mutableIntStateOf(0) }
    val undo = LocalUndo.current
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(openLog) { if (openLog) { openLift?.let { selected = it }; showLog = true; onLogOpened() } }

    val bodyweightKeys = remember(lifts) {
        (BodyweightMoves.map(Calc::liftKey) + lifts.filter { it.bodyweight }.map { Calc.liftKey(it.lift) } +
            // library moves you haven't logged with weight yet
            Exercises.all.filter { it.bodyweight }.map { Calc.liftKey(it.name) }
                .filter { k -> lifts.none { Calc.liftKey(it.lift) == k && !it.bodyweight } }).toSet()
    }
    val options = remember(lifts, selected) {
        (DefaultLifts + BodyweightMoves + lifts.map { it.lift.trim() } + selected).distinctBy(Calc::liftKey)
    }
    val isBw = Calc.liftKey(selected) in bodyweightKeys
    val unit = when {
        metric == Metric.Volume && isBw -> "reps"
        metric == Metric.Volume -> "kg"
        isBw -> "reps"
        else -> "kg"
    }
    val prIds = remember(lifts) { Calc.prSetIds(lifts) }
    val trends = remember(lifts) { Calc.trends(lifts) }
    val ofLift = remember(lifts, selected) { lifts.filter { Calc.liftKey(it.lift) == Calc.liftKey(selected) } }

    // one point per day you did this exercise, ups and downs included
    val points = remember(ofLift, metric) {
        ofLift.groupBy { it.day }.map { (d, s) ->
            d to when (metric) {
                Metric.Top -> s.maxOf(Calc::score)
                Metric.Volume -> s.sumOf { if (it.bodyweight) it.reps.toDouble() else it.weightKg * it.reps }
            }
        }.sortedBy { it.first }
    }
    val today = LocalDate.now().toEpochDay()
    val best = points.maxOfOrNull { it.second }
    val last = points.lastOrNull()?.second
    val prev = points.dropLast(1).lastOrNull()?.second
    val avg30 = points.filter { it.first > today - 30 }.map { it.second }.takeIf { it.isNotEmpty() }?.average()

    val history = remember(lifts, onlySelected, selected) {
        lifts.asReversed()
            .filter { !onlySelected || Calc.liftKey(it.lift) == Calc.liftKey(selected) }
            .take(60)
            .groupBy { it.day }
            .toList()
    }

    val cheer = cheering(logged)
    val gutter = Modifier.padding(horizontal = 16.dp)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Scene(Backdrop.Spotlight, 312.dp) {
                SceneTitle("LIFTS", "Every set counts")
                Mascot(
                    when {
                        cheer -> Mood.FLEX
                        ofLift.isEmpty() -> Mood.REST
                        else -> Mood.LIFT
                    },
                    278.dp, Modifier.align(Alignment.BottomEnd).offset(x = (-4).dp, y = (-6).dp),
                )
                Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 44.dp).width(158.dp)) {
                    Text(
                        if (last == null) "$selected, no sets yet" else "$selected, last time", style = RageType.Label, color = RageColors.Bone,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    val number = last?.let { countUp(it).fmt() } ?: "0"
                    Text(
                        number,
                        style = RageType.Streak.copy(fontSize = if (number.length <= 3) 72.sp else 48.sp, lineHeight = 80.sp),
                        color = RageColors.Bone, maxLines = 1,
                    )
                    Text(
                        when {
                            metric == Metric.Volume && isBw -> "total reps"
                            metric == Metric.Volume -> "kg moved"
                            isBw -> "reps, best set"
                            else -> "kg est. 1RM"
                        },
                        style = RageType.Label, color = RageColors.Bone,
                    )
                    if (last != null && prev != null) DeltaText(last - prev, unit)
                }
                if (cheer) SpeechBubble("Set logged. Next one.", Modifier.align(Alignment.TopStart).offset(20.dp, 68.dp))
            }
        }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEach { RageChip(it, Calc.liftKey(it) == Calc.liftKey(selected)) { selected = it } }
            }
        }
        item { RageButton("LOG A SET", { showLog = true }, gutter.padding(top = 16.dp)) }
        if (lifts.isEmpty()) {
            item { Box(Modifier.padding(top = 24.dp)) { EmptyScene("Nothing yet. Tap LOG A SET and today lights up on your map.") } }
        }
        item {
            Column(gutter.padding(top = 24.dp).staggerIn(0), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionTitle("Ups and downs", Modifier.weight(1f))
                    Metric.entries.forEach { m -> RageChip(m.label, m == metric) { metric = m } }
                }
                ProgressChart(points, unit)
                StatStrip(
                    listOf(
                        Stat(best?.fmt() ?: "0", "best, $unit", RageColors.Gold),
                        Stat(avg30?.fmt() ?: "0", "30-day avg, $unit"),
                        Stat("${points.size}", "days done"),
                    ),
                    Modifier.padding(top = 8.dp),
                )
            }
        }
        if (lifts.isNotEmpty()) {
            item {
                Row(
                    gutter.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SectionTitle("History", Modifier.weight(1f))
                    RageChip("All", !onlySelected) { onlySelected = false }
                    RageChip(selected, onlySelected) { onlySelected = true }
                }
            }
            if (history.isEmpty()) item { EmptyNote("No $selected sets yet.") }
        }
        history.forEach { (day, sets) ->
            item(key = "day-$day") { CommitDayHeader(day, sets.size, Modifier.animateItem()) }
            items(sets, key = { it.id }) { s ->
                SwipeToDelete(
                    onDelete = { vm.deleteLift(s); undo("${s.lift} set deleted") { vm.addLift(s) } },
                    modifier = Modifier.animateItem(),
                ) {
                    CommitRow(s, trends[s.id], isLastOfDay = s == sets.last()) { toDelete = s }
                }
            }
        }
    }

    if (showLog) LogSetDialog(options, selected, bodyweightKeys, { showLog = false }) { set ->
        val previousBest = lifts.filter { Calc.liftKey(it.lift) == Calc.liftKey(set.lift) }.maxOfOrNull(Calc::score)
        vm.addLift(set)
        selected = set.lift
        logged++
        if (previousBest == null || Calc.score(set) > previousBest + 1e-9) {
            onNewPr(Celebration(set.lift, if (set.bodyweight) set.describe() else "${Calc.e1rm(set).fmt()} kg est. 1RM"))
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    toDelete?.let { s ->
        ConfirmDeleteDialog("${s.lift} ${s.describe()}", { toDelete = null }) { vm.deleteLift(s) }
    }
}

private fun Double.fmt(): String = if (abs(this - Math.round(this)) < 0.05) Math.round(this).toString() else oneDecimal()

private fun LiftSet.describe(): String = when {
    bodyweight && weightKg > 0 -> "$reps reps (+${weightKg.fmt()} kg)"
    bodyweight -> "$reps reps"
    else -> "${weightKg.fmt()} kg × $reps"
}

@Composable
private fun DeltaText(delta: Double, unit: String) {
    val text = when {
        delta > 1e-9 -> "▲ ${delta.fmt()} $unit up"
        delta < -1e-9 -> "▼ ${abs(delta).fmt()} $unit down"
        else -> "same as before"
    }
    Text(text, style = RageType.Label, color = RageColors.Bone)
}

/** Day line of the log, like the date header in a commit history. */
@Composable
private fun CommitDayHeader(day: Long, count: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            LocalDate.ofEpochDay(day).format(LongDate),
            style = RageType.Label, color = RageColors.Bone, modifier = Modifier.weight(1f),
        )
        Text("$count ${if (count == 1) "set" else "sets"}", style = RageType.BodyS, color = RageColors.Ash)
    }
}

/** One set = one commit: a dot on the timeline, what you did, and how it compares with last time. */
@Composable
private fun CommitRow(s: LiftSet, trend: Calc.SetTrend?, isLastOfDay: Boolean, onClick: () -> Unit) {
    val isPr = trend?.trend == Calc.Trend.PR || trend?.trend == Calc.Trend.FIRST
    Row(
        Modifier
            .fillMaxWidth()
            .background(RageColors.Void)
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // timeline rail
        Box(Modifier.width(28.dp).height(54.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .width(2.dp)
                    .height(if (isLastOfDay) 27.dp else 54.dp)
                    .align(Alignment.TopCenter)
                    .background(RageColors.Scar)
            )
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isPr) RageColors.Gold else RageColors.Rage)
            )
        }
        Column(Modifier.weight(1f)) {
            Text(s.lift, style = RageType.CardTitle, color = RageColors.Bone, maxLines = 1)
            Text(
                s.describe() + (s.rir?.let { ", ${rirText(it)}" } ?: "") + if (!s.bodyweight) ", est. 1RM ${Calc.e1rm(s).fmt()}" else "",
                style = RageType.BodyS, color = RageColors.Ash, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        val unit = if (s.bodyweight) "reps" else "kg"
        when (trend?.trend) {
            Calc.Trend.PR, Calc.Trend.FIRST -> GoldBadge("NEW PR")
            Calc.Trend.UP -> Text("▲ ${trend.delta.fmt()} $unit", style = RageType.BodyS, color = RageColors.Neon)
            Calc.Trend.DOWN -> Text("▼ ${abs(trend.delta).fmt()} $unit", style = RageType.BodyS, color = RageColors.Ash)
            Calc.Trend.SAME -> Text("same", style = RageType.BodyS, color = RageColors.Ash)
            null -> {}
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogSetDialog(
    options: List<String>,
    initial: String,
    bodyweightKeys: Set<String>,
    onDismiss: () -> Unit,
    onSave: (LiftSet) -> Unit,
) {
    var lift by remember { mutableStateOf(initial) }
    var custom by remember { mutableStateOf("") }
    var customBw by remember { mutableStateOf(false) }
    var weight by remember { mutableStateOf("") }
    var reps by remember { mutableStateOf("") }
    var rir by remember { mutableStateOf<Int?>(null) }
    var day by remember { mutableStateOf(LocalDate.now()) }
    val name = custom.trim().ifEmpty { lift }
    val bodyweight = if (custom.isNotBlank()) customBw || Calc.liftKey(name) in bodyweightKeys else Calc.liftKey(name) in bodyweightKeys
    val w = weight.toNumberOrNull()
    val r = reps.trim().toIntOrNull()
    val valid = r != null && r in 1..500 && name.isNotBlank() &&
        if (bodyweight) (weight.isBlank() || (w != null && w >= 0)) else (w != null && w > 0 && r <= 30)

    LogSheet(
        title = "Log a set",
        mood = Mood.LIFT,
        line = when {
            valid && !bodyweight && w != null -> {
                val set = LiftSet(day = 0, lift = name, weightKg = w, reps = r, rir = rir)
                val could = Calc.potential(set)
                "That is ${Calc.e1rm(set).oneDecimal()} kg est. 1RM." +
                    if (could > Calc.e1rm(set)) " With $rir left, about ${could.oneDecimal()}." else ""
            }
            bodyweight -> "Tracked by reps. Beat your best set for a PR."
            else -> "Chalk up. What did you lift?"
        },
        color = RageColors.Blood,
        day = day,
        onDay = { day = it },
        onDismiss = onDismiss,
        canSave = valid,
        onSave = {
            onSave(
                LiftSet(
                    day = day.toEpochDay(),
                    lift = name,
                    weightKg = w ?: 0.0,
                    reps = r ?: 1,
                    bodyweight = bodyweight,
                    rir = rir,
                )
            )
            onDismiss()
        },
    ) {
        Text("Exercise", style = RageType.Label, color = RageColors.Bone)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { o -> RageChip(o, custom.isBlank() && o == lift) { lift = o; custom = "" } }
        }
        RageTextField(custom, { custom = it }, "Search or type another exercise")
        val found = Exercises.suggest(custom).filter { Calc.liftKey(it.name) != Calc.liftKey(custom) }
        if (found.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                found.forEach { e -> RageChip(e.name, false) { custom = e.name; customBw = e.bodyweight } }
            }
        }
        AnimatedVisibility(
            visible = custom.isNotBlank() && Exercises.find(custom) == null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bodyweight (count reps, no kg)", style = RageType.BodyS, color = RageColors.Bone, modifier = Modifier.weight(1f))
                Switch(
                    checked = customBw,
                    onCheckedChange = { customBw = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = RageColors.Bone,
                        checkedTrackColor = RageColors.Blood,
                        uncheckedThumbColor = RageColors.Ash,
                        uncheckedTrackColor = RageColors.Ember,
                        uncheckedBorderColor = RageColors.Scar,
                    ),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RageTextField(reps, { reps = it }, "Reps", Modifier.weight(1f), numeric = true)
            RageTextField(
                weight, { weight = it },
                if (bodyweight) "Added kg (optional)" else "Weight",
                Modifier.weight(1f), numeric = true, suffix = "kg",
            )
        }
        RirPicker(rir) { rir = it }
        Exercises.find(name)?.let { TargetRow(it) }
    }
}

/** How a set's RIR reads in a row. 5 is stored for "5 or more". */
private fun rirText(rir: Int): String = if (rir >= 5) "5+ RIR" else "$rir RIR"

/** Reps in reserve. Optional: tap the lit one again to clear it. */
@Composable
private fun RirPicker(rir: Int?, onPick: (Int?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("RIR, reps left in the tank (optional)", style = RageType.Label, color = RageColors.Bone)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (n in 0..5) {
                // the fewer reps left, the hotter the color
                val on = n == rir
                val heat = 5 - n.coerceAtMost(4)
                val bg by animateColorAsState(if (on) RageColors.Heat[heat] else RageColors.Ember, label = "rirBg")
                Box(
                    Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .selectable(on, role = Role.RadioButton) { onPick(if (on) null else n) }
                        .semantics { contentDescription = if (n == 5) "5 or more reps left" else "$n reps left" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (n == 5) "5+" else "$n", style = RageType.NumberM, color = if (on) RageColors.onHeat(heat) else RageColors.Bone)
                }
            }
        }
        Text(
            when (rir) {
                null -> "How many more reps could you have done? 0 means failure."
                0 -> "Failure. Nothing left."
                1, 2, 3 -> "Good range for building muscle."
                4 -> "Comfortable. Fine for practice and volume."
                else -> "Warm-up territory."
            },
            style = RageType.BodyS, color = RageColors.Ash,
        )
    }
}

@Composable
private fun TargetRow(e: Exercises.Exercise) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        MuscleMap(e.primary, 132.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(if (e.isolation) "Isolation" else "Compound", style = RageType.BodyS, color = RageColors.Ash)
            Text(e.primary.label, style = RageType.H1, color = RageColors.Bone)
            if (e.secondary.isNotEmpty()) {
                Text("Also works " + e.secondary.joinToString(", ") { it.label.lowercase() } + ".", style = RageType.BodyM, color = RageColors.Ash)
            }
        }
    }
}
