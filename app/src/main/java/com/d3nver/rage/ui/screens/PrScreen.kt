package com.d3nver.rage.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.BrushHeader
import com.d3nver.rage.ui.components.ConfirmDeleteDialog
import com.d3nver.rage.ui.components.DayStepper
import com.d3nver.rage.ui.components.EmptyNote
import com.d3nver.rage.ui.components.GoldBadge
import com.d3nver.rage.ui.components.GoldBurst
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.LongDate
import com.d3nver.rage.ui.components.ProgressChart
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageCard
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.RageDialog
import com.d3nver.rage.ui.components.RageTextField
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.StatTile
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
fun PrScreen(vm: MainViewModel, onLock: () -> Unit, openLog: Boolean = false, onLogOpened: () -> Unit = {}) {
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(DefaultLifts.first()) }
    var metric by rememberSaveable { mutableStateOf(Metric.Top) }
    var onlySelected by rememberSaveable { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<LiftSet?>(null) }
    var burst by remember { mutableIntStateOf(0) }
    val undo = LocalUndo.current
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(openLog) { if (openLog) { showLog = true; onLogOpened() } }

    val bodyweightKeys = remember(lifts) {
        (BodyweightMoves.map(Calc::liftKey) + lifts.filter { it.bodyweight }.map { Calc.liftKey(it.lift) }).toSet()
    }
    val options = remember(lifts) {
        (DefaultLifts + BodyweightMoves + lifts.map { it.lift.trim() }).distinctBy(Calc::liftKey)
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

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { BrushHeader("LIFTS", "EVERY SET COUNTS  ·  UPS & DOWNS", onLock, seed = 23) }
            item {
                Row(
                    Modifier.staggerIn(0).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    options.forEach { RageChip(it, Calc.liftKey(it) == Calc.liftKey(selected)) { selected = it } }
                }
            }
            item {
                RageCard(Modifier.staggerIn(1)) {
                    val label = when {
                        metric == Metric.Volume && isBw -> "TOTAL REPS PER DAY"
                        metric == Metric.Volume -> "VOLUME PER DAY (KG × REPS)"
                        isBw -> "BEST SET · REPS"
                        else -> "BEST SET · EST. 1RM"
                    }
                    Text("${selected.uppercase()} · $label", style = RageType.LabelCaps, color = RageColors.Ash)
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(last?.let { countUp(it).fmt() } ?: "—", style = RageType.NumberXL, color = RageColors.Bone)
                        Text(unit, style = RageType.CardTitle.copy(fontSize = RageType.BodyM.fontSize), color = RageColors.Ash)
                        if (last != null && prev != null) DeltaText(last - prev, unit, "vs last")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Metric.entries.forEach { m -> RageChip(m.label, m == metric) { metric = m } }
                    }
                    ProgressChart(points, unit)
                }
            }
            item {
                Row(Modifier.staggerIn(2), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(best?.fmt() ?: "—", "BEST", valueColor = RageColors.Gold)
                    StatTile(avg30?.fmt() ?: "—", "30-DAY AVG")
                    StatTile("${points.size}", "DAYS DONE")
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("History", Modifier.weight(1f))
                    RageChip("All", !onlySelected) { onlySelected = false }
                    Spacer(Modifier.width(6.dp))
                    RageChip(selected, onlySelected) { onlySelected = true }
                }
            }
            if (history.isEmpty()) item { EmptyNote("Nothing yet. Log one set and today lights up on your map.") }
            history.forEach { (day, sets) ->
                item(key = "day-$day") {
                    CommitDayHeader(day, sets.size, Modifier.animateItem())
                }
                items(sets, key = { it.id }) { s ->
                    SwipeToDelete(
                        onDelete = { vm.deleteLift(s); undo("${s.lift} set deleted") { vm.addLift(s) } },
                        modifier = Modifier.animateItem(),
                    ) {
                        CommitRow(s, trends[s.id], isLastOfDay = s == sets.last()) { toDelete = s }
                    }
                }
            }
            item { RageButton("LOG A SET", { showLog = true }) }
        }
        GoldBurst(burst)
    }

    if (showLog) LogSetDialog(options, selected, bodyweightKeys, { showLog = false }) { set ->
        val previousBest = lifts.filter { Calc.liftKey(it.lift) == Calc.liftKey(set.lift) }.maxOfOrNull(Calc::score)
        vm.addLift(set)
        selected = set.lift
        if (previousBest == null || Calc.score(set) > previousBest + 1e-9) {
            burst++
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
private fun DeltaText(delta: Double, unit: String, suffix: String) {
    val (text, color) = when {
        delta > 1e-9 -> "▲ +${delta.fmt()} $unit $suffix" to RageColors.Neon
        delta < -1e-9 -> "▼ −${abs(delta).fmt()} $unit $suffix" to RageColors.Ash
        else -> "= same as last" to RageColors.Ash
    }
    Text(text, style = RageType.BodyS, color = color, modifier = Modifier.padding(bottom = 6.dp))
}

/** Day line of the log, like the date header in a commit history. */
@Composable
private fun CommitDayHeader(day: Long, count: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            LocalDate.ofEpochDay(day).format(LongDate).uppercase(),
            style = RageType.LabelCaps, color = RageColors.Bone, modifier = Modifier.weight(1f),
        )
        Text("$count ${if (count == 1) "SET" else "SETS"}", style = RageType.LabelSmall, color = RageColors.Ash)
    }
}

/** One set = one commit: a dot on the timeline, what you did, and how it compares with last time. */
@Composable
private fun CommitRow(s: LiftSet, trend: Calc.SetTrend?, isLastOfDay: Boolean, onClick: () -> Unit) {
    val isPr = trend?.trend == Calc.Trend.PR || trend?.trend == Calc.Trend.FIRST
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(RageColors.Coal)
            .clickable(onClick = onClick)
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // timeline rail
        Box(Modifier.width(28.dp).height(52.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .width(2.dp)
                    .height(if (isLastOfDay) 26.dp else 52.dp)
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
                s.describe() + if (!s.bodyweight) "  ·  e1RM ${Calc.e1rm(s).fmt()}" else "",
                style = RageType.BodyS, color = RageColors.Ash, maxLines = 1,
            )
        }
        val unit = if (s.bodyweight) "reps" else "kg"
        when (trend?.trend) {
            Calc.Trend.PR, Calc.Trend.FIRST -> GoldBadge("NEW PR")
            Calc.Trend.UP -> Text("▲ +${trend.delta.fmt()} $unit", style = RageType.BodyS, color = RageColors.Neon)
            Calc.Trend.DOWN -> Text("▼ −${abs(trend.delta).fmt()} $unit", style = RageType.BodyS, color = RageColors.Ash)
            Calc.Trend.SAME -> Text("= last", style = RageType.BodyS, color = RageColors.Ash)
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
    var day by remember { mutableStateOf(LocalDate.now()) }
    val name = custom.trim().ifEmpty { lift }
    val bodyweight = if (custom.isNotBlank()) customBw || Calc.liftKey(name) in bodyweightKeys else Calc.liftKey(name) in bodyweightKeys
    val w = weight.toNumberOrNull()
    val r = reps.trim().toIntOrNull()
    val valid = r != null && r in 1..500 && name.isNotBlank() &&
        if (bodyweight) (weight.isBlank() || (w != null && w >= 0)) else (w != null && w > 0 && r <= 30)

    RageDialog(
        title = "Log a set",
        onDismiss = onDismiss,
        confirmText = "SAVE",
        confirmEnabled = valid,
        onConfirm = {
            onSave(
                LiftSet(
                    day = day.toEpochDay(),
                    lift = name,
                    weightKg = w ?: 0.0,
                    reps = r ?: 1,
                    bodyweight = bodyweight,
                )
            )
            onDismiss()
        },
    ) {
        DayStepper(day, { day = it })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { o -> RageChip(o, custom.isBlank() && o == lift) { lift = o; custom = "" } }
        }
        RageTextField(custom, { custom = it }, "Other exercise (optional)")
        AnimatedVisibility(
            visible = custom.isNotBlank(),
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
        when {
            bodyweight && r != null -> Text("Tracked by reps. Beat your best set to set a PR.", style = RageType.BodyS, color = RageColors.Gold)
            valid && w != null && r != null -> Text(
                "Estimated 1RM: ${Calc.epley(w, r).oneDecimal()} kg",
                style = RageType.BodyS, color = RageColors.Gold,
            )
        }
    }
}
