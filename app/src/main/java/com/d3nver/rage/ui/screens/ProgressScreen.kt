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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.Exercises
import com.d3nver.rage.domain.Contributions
import com.d3nver.rage.domain.Streak
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.ConfirmDeleteDialog
import com.d3nver.rage.ui.components.EmptyNote
import com.d3nver.rage.ui.components.GoldBadge
import com.d3nver.rage.ui.components.HeatLegend
import com.d3nver.rage.ui.components.Heatmap
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.LongDate
import com.d3nver.rage.ui.components.ProgressChart
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.Scene
import com.d3nver.rage.ui.components.SceneTitle
import com.d3nver.rage.ui.components.StatusShade
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.ShortDate
import com.d3nver.rage.ui.components.Stat
import com.d3nver.rage.ui.components.StatStrip
import com.d3nver.rage.ui.components.SwipeToDelete
import com.d3nver.rage.ui.components.countUp
import com.d3nver.rage.ui.components.oneDecimal
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate
import kotlin.math.abs

val DefaultLifts = listOf("Squat", "Bench", "Deadlift", "OHP")
val BodyweightMoves = listOf("Pull-ups", "Push-ups", "Burpees", "Dips")

private enum class Metric(val label: String) { Top("Top set"), Volume("Volume") }
private enum class History(val label: String) { All("Everything"), Lift("This lift") }

/** Exercises that count reps instead of kilos: the ones you logged that way and the ones the library knows. */
fun bodyweightKeys(lifts: List<LiftSet>): Set<String> =
    (BodyweightMoves.map(Calc::liftKey) + lifts.filter { it.bodyweight }.map { Calc.liftKey(it.lift) } +
        // library moves you haven't logged with weight yet
        Exercises.all.filter { it.bodyweight }.map { Calc.liftKey(it.name) }
            .filter { k -> lifts.none { Calc.liftKey(it.lift) == k && !it.bodyweight } }).toSet()

/** Am I getting stronger? Your days, how often you train each part, every lift, and the log behind it all. Extras like medals are in the menu. */
@Composable
fun ProgressScreen(vm: MainViewModel) {
    val today by vm.today.collectAsStateWithLifecycle()
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val rests by vm.rests.collectAsStateWithLifecycle()
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var metric by rememberSaveable { mutableStateOf(Metric.Top) }
    var history by rememberSaveable { mutableStateOf(History.All) }
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var setToDelete by remember { mutableStateOf<LiftSet?>(null) }
    var sessionToDelete by remember { mutableStateOf<Workout?>(null) }
    val undo = LocalUndo.current

    val loads = remember(workouts, lifts) { Contributions.byDay(workouts, lifts) }
    val shields = remember(rests) { rests.map { it.day }.toSet() }
    val prIds = remember(lifts) { Calc.prSetIds(lifts) }
    val prDays = remember(lifts, prIds) { lifts.filter { it.id in prIds }.map { it.day }.toSet() }
    val heat = remember(loads, prDays, shields, today) {
        Calc.heatmap(LocalDate.ofEpochDay(today), 20, loads.mapValues { it.value.color.level }, prDays, shields)
    }
    val frequency = remember(lifts, today) { Calc.frequency(lifts, today) }

    val selected = picked ?: lifts.lastOrNull()?.lift ?: DefaultLifts.first()
    val options = remember(lifts, selected) { (lifts.asReversed().map { it.lift.trim() } + DefaultLifts + BodyweightMoves + selected).distinctBy(Calc::liftKey) }
    val isBw = Calc.liftKey(selected) in remember(lifts) { bodyweightKeys(lifts) }
    val unit = if (isBw) "reps" else "kg"
    val trends = remember(lifts) { Calc.trends(lifts) }
    // one point per day you did this exercise, ups and downs included
    val points = remember(lifts, selected, metric) {
        lifts.filter { Calc.liftKey(it.lift) == Calc.liftKey(selected) }.groupBy { it.day }.map { (d, s) ->
            d to when (metric) {
                Metric.Top -> s.maxOf(Calc::score)
                Metric.Volume -> s.sumOf { if (it.bodyweight) it.reps.toDouble() else it.weightKg * it.reps }
            }
        }.sortedBy { it.first }
    }
    val avg30 = points.filter { it.first > today - 30 }.map { it.second }.takeIf { it.isNotEmpty() }?.average()
    val entries = remember(lifts, workouts, history, selected) { log(lifts, workouts, if (history == History.Lift) selected else null) }
    val gutter = Modifier.padding(horizontal = 16.dp)

    val list = rememberLazyListState()
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Scene(Backdrop.Tools, 124.dp, menu = true) { SceneTitle("PROGRESS", "Am I getting stronger?") } }
        item {
            Column(gutter, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Training days", trailing = "Last 20 weeks")
                Heatmap(heat, selectedDay = selectedDay, onSelect = { selectedDay = it })
                HeatLegend()
                AnimatedVisibility(selectedDay != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    val d = selectedDay ?: return@AnimatedVisibility
                    DayDetail(d, workouts.filter { it.day == d }, lifts.filter { it.day == d }, prIds, loads[d], rested = d in shields)
                }
                StatStrip(
                    listOf(
                        Stat("${countUp(Streak.current(loads.keys, shields, today))}", "in a row now", RageColors.Gold),
                        Stat("${countUp(Streak.best(loads.keys, shields))}", "best streak", RageColors.Gold),
                        Stat("${countUp(loads.size)}", "days trained"),
                    ),
                    Modifier.padding(top = 6.dp),
                )
            }
        }
        item {
            Column(gutter.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("How often you train it", trailing = "Last 7 days")
                frequency.forEach { (region, days) -> FrequencyRow(region.label, days) }
            }
        }
        item {
            Column(Modifier.padding(top = 26.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle(
                    Exercises.title(selected), gutter,
                    trailing = if (metric == Metric.Volume) "$unit moved" else if (isBw) "Reps, best set" else "Best guess for 1 rep",
                )
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { RageChip(Exercises.title(it), Calc.liftKey(it) == Calc.liftKey(selected)) { picked = it } }
                }
                ProgressChart(points, unit, gutter)
                Row(gutter, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Metric.entries.forEach { m -> RageChip(m.label, m == metric) { metric = m } }
                }
                StatStrip(
                    listOf(
                        Stat(points.maxOfOrNull { it.second }?.fmt() ?: "0", "best, $unit", RageColors.Gold),
                        Stat(avg30?.fmt() ?: "0", "30-day avg, $unit"),
                        Stat("${points.size}", "days done"),
                    ),
                    gutter.padding(top = 4.dp),
                )
            }
        }
        item {
            Column(gutter.padding(top = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("History", trailing = "Swipe left to delete")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    History.entries.forEach { h -> RageChip(h.label, h == history) { history = h } }
                }
            }
        }
        if (entries.isEmpty()) item { EmptyNote("Nothing here yet. Your first set starts it.") }
        entries.forEach { (day, sets, sessions) ->
            item(key = "day-$day") { CommitDayHeader(day, sets.size + sessions.sumOf(Contributions::ofSession), Modifier.animateItem()) }
            items(sessions, key = { "session-${it.id}" }) { w ->
                SwipeToDelete(
                    onDelete = { vm.deleteWorkout(w); undo("${w.title()} deleted") { vm.addWorkout(w) } },
                    modifier = Modifier.animateItem(),
                ) { SessionRow(w, isLastOfDay = sets.isEmpty() && w == sessions.last()) { sessionToDelete = w } }
            }
            items(sets, key = { it.id }) { s ->
                SwipeToDelete(
                    onDelete = { vm.deleteLift(s); undo("${Exercises.title(s.lift)} set deleted") { vm.restoreLift(s) } },
                    modifier = Modifier.animateItem(),
                ) { CommitRow(s, trends[s.id], isLastOfDay = s == sets.last()) { setToDelete = s } }
            }
        }
    }

    StatusShade(list)

    setToDelete?.let { s -> ConfirmDeleteDialog("${Exercises.title(s.lift)} ${s.describe()}", { setToDelete = null }) { vm.deleteLift(s) } }
    sessionToDelete?.let { w ->
        ConfirmDeleteDialog("${w.type}, ${w.minutes} min on ${LocalDate.ofEpochDay(w.day).format(ShortDate)}", { sessionToDelete = null }) { vm.deleteWorkout(w) }
    }
}

/** Seven blocks, one per day of the week, lit for the days this part was trained. */
@Composable
private fun FrequencyRow(label: String, days: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = RageType.BodyM, color = RageColors.Bone, modifier = Modifier.width(98.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(7) { i -> Box(Modifier.weight(1f).height(14.dp).background(if (i < days) RageColors.Rage else RageColors.Ember, CircleShape)) }
        }
        Text("$days", style = RageType.NumberM.copy(fontSize = 18.sp), color = RageColors.Bone, textAlign = TextAlign.End, modifier = Modifier.width(34.dp))
    }
}

/** 60, 32.5 or 41.2: no decimals when there is nothing after the point. */
internal fun Double.kg(): String = fmt()

private fun Double.fmt(): String = if (abs(this - Math.round(this)) < 0.05) Math.round(this).toString() else oneDecimal()

private fun LiftSet.describe(): String = when {
    bodyweight && weightKg > 0 -> "$reps reps (+${weightKg.fmt()} kg)"
    bodyweight -> "$reps reps"
    else -> "${weightKg.fmt()} kg × $reps"
}

/** Day line of the log, like the date header in a commit history. */
@Composable
private fun CommitDayHeader(day: Long, count: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            LocalDate.ofEpochDay(day).format(LongDate),
            style = RageType.Label, color = RageColors.Bone, modifier = Modifier.weight(1f),
        )
        Text("$count ${if (count == 1) "contribution" else "contributions"}", style = RageType.BodyS, color = RageColors.Ash)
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
        Rail(if (isPr) RageColors.Gold else RageColors.Rage, isLastOfDay)
        Column(Modifier.weight(1f)) {
            Text(Exercises.title(s.lift), style = RageType.CardTitle, color = RageColors.Bone, maxLines = 1)
            Text(
                s.describe() + (s.rir?.let { ", ${rirText(it)}" } ?: "") + if (!s.bodyweight) ", max about ${Calc.e1rm(s).fmt()} kg" else "",
                style = RageType.BodyS, color = RageColors.Ash, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        val unit = if (s.bodyweight) "reps" else "kg"
        when (trend?.trend) {
            Calc.Trend.PR, Calc.Trend.FIRST -> GoldBadge("RECORD")
            Calc.Trend.UP -> Text("▲ ${trend.delta.fmt()} $unit", style = RageType.BodyS, color = RageColors.Neon)
            Calc.Trend.DOWN -> Text("▼ ${abs(trend.delta).fmt()} $unit", style = RageType.BodyS, color = RageColors.Ash)
            Calc.Trend.SAME -> Text("same", style = RageType.BodyS, color = RageColors.Ash)
            null -> {}
        }
    }
}

/** A run or class on the same timeline. */
@Composable
private fun SessionRow(w: Workout, isLastOfDay: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(RageColors.Void).clickable(onClick = onClick).padding(start = 10.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Rail(RageColors.Rage, isLastOfDay)
        Column(Modifier.weight(1f)) {
            Text(w.title(), style = RageType.CardTitle, color = RageColors.Bone, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${w.minutes} min, counts as ${Contributions.ofSession(w)}", style = RageType.BodyS, color = RageColors.Ash, maxLines = 1)
        }
        LottieIcon(RageIcon.forWorkout(w.type), null, RageColors.Bone, size = 24.dp)
    }
}

/** "Pilates" when the split called it that, else the type. */
private fun Workout.title(): String = if (type == "Other" && notes.isNotBlank()) notes else type

/** The line down the history with a dot for this entry. */
@Composable
private fun Rail(dot: Color, isLastOfDay: Boolean) {
    Box(Modifier.width(28.dp).height(54.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.width(2.dp).height(if (isLastOfDay) 27.dp else 54.dp).align(Alignment.TopCenter).background(RageColors.Scar))
        Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
    }
}

private data class LogDay(val day: Long, val sets: List<LiftSet>, val sessions: List<Workout>)

/** The last 60 sets, newest day first, with the runs and classes in between. [lift] keeps only that exercise. */
private fun log(lifts: List<LiftSet>, workouts: List<Workout>, lift: String?): List<LogDay> {
    val sets = lifts.asReversed().filter { lift == null || Calc.liftKey(it.lift) == Calc.liftKey(lift) }.take(60).groupBy { it.day }
    val oldest = if (sets.values.sumOf { it.size } < 60) Long.MIN_VALUE else sets.keys.min()
    // the session of a finished day is its sets again, so those stay out
    val trained = lifts.map { it.day }.toSet()
    val sessions = if (lift != null) emptyMap()
        else workouts.filter { it.day >= oldest && (it.type != "Strength" || it.day !in trained) }.take(60).groupBy { it.day }
    return (sets.keys + sessions.keys).sortedDescending().map { LogDay(it, sets[it].orEmpty(), sessions[it].orEmpty()) }
}

/** The day you tapped on the map: a swatch of its color and everything you logged. */
@Composable
private fun DayDetail(day: Long, sessions: List<Workout>, sets: List<LiftSet>, prIds: Set<Long>, done: Contributions.Day?, rested: Boolean) {
    val count = done?.count ?: 0
    val hasPr = sets.any { it.id in prIds }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.padding(top = 3.dp).size(28.dp).clip(RoundedCornerShape(8.dp))
                .background(RageColors.Heat[done?.color?.level ?: 0])
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                LocalDate.ofEpochDay(day).format(LongDate) + ": " + when {
                    count == 0 -> "rest"
                    count == 1 -> "1 contribution"
                    else -> "$count contributions"
                } + if (hasPr) ", new record" else "",
                style = RageType.Label, color = RageColors.Bone,
            )
            if (done != null) Text("${done.color.label}. A full day was ${done.goal} at your level then.", style = RageType.BodyS, color = RageColors.Bone)
            if (count == 0) Text(if (rested) "Rest shield. The streak went on." else "Nothing logged.", style = RageType.BodyS, color = RageColors.Ash)
            sessions.filter { it.type != "Strength" || sets.isEmpty() }.forEach { w ->
                Text("${w.title()}, ${w.minutes} min", style = RageType.BodyS, color = RageColors.Ash)
            }
            // one line per exercise, like a commit summary
            sets.groupBy { Calc.liftKey(it.lift) }.values.forEach { group ->
                val first = group.first()
                val pr = group.any { it.id in prIds }
                val detail = if (first.bodyweight) {
                    "${group.sumOf { it.reps }} reps"
                } else {
                    "top ${group.maxOf { it.weightKg }.oneDecimal()} kg"
                }
                Text(
                    "${Exercises.title(first.lift)}, ${group.size} ${if (group.size == 1) "set" else "sets"}, $detail" + if (pr) ", record" else "",
                    style = RageType.BodyS,
                    color = if (pr) RageColors.Gold else RageColors.Ash,
                )
            }
        }
    }
}
