package com.d3nver.rage.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import com.d3nver.rage.domain.Badges
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.Exercises
import com.d3nver.rage.domain.Intensity
import com.d3nver.rage.domain.Load
import com.d3nver.rage.domain.Streak
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.BadgeTile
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
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.ShortDate
import com.d3nver.rage.ui.components.Stat
import com.d3nver.rage.ui.components.StatStrip
import com.d3nver.rage.ui.components.SwipeToDelete
import com.d3nver.rage.ui.components.TextLink
import com.d3nver.rage.ui.components.WeekBars
import com.d3nver.rage.ui.components.countUp
import com.d3nver.rage.ui.components.grouped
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
private enum class History(val label: String) { All("All sets"), Lift("This lift"), Sessions("Sessions") }

/** Exercises that count reps instead of kilos: the ones you logged that way and the ones the library knows. */
fun bodyweightKeys(lifts: List<LiftSet>): Set<String> =
    (BodyweightMoves.map(Calc::liftKey) + lifts.filter { it.bodyweight }.map { Calc.liftKey(it.lift) } +
        // library moves you haven't logged with weight yet
        Exercises.all.filter { it.bodyweight }.map { Calc.liftKey(it.name) }
            .filter { k -> lifts.none { Calc.liftKey(it.lift) == k && !it.bodyweight } }).toSet()

/** Am I getting stronger? Your days, how often you train each part, every lift, and the log behind it all. */
@Composable
fun ProgressScreen(vm: MainViewModel, onLogSet: (String) -> Unit, onOpenBadges: () -> Unit) {
    val today by vm.today.collectAsStateWithLifecycle()
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val rests by vm.rests.collectAsStateWithLifecycle()
    val badges by vm.badges.collectAsStateWithLifecycle()
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var metric by rememberSaveable { mutableStateOf(Metric.Top) }
    var history by rememberSaveable { mutableStateOf(History.All) }
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var setToDelete by remember { mutableStateOf<LiftSet?>(null) }
    var sessionToDelete by remember { mutableStateOf<Workout?>(null) }
    val undo = LocalUndo.current

    val loads = remember(workouts, lifts) { Load.byDay(workouts, lifts) }
    val shields = remember(rests) { rests.map { it.day }.toSet() }
    val prIds = remember(lifts) { Calc.prSetIds(lifts) }
    val prDays = remember(lifts, prIds) { lifts.filter { it.id in prIds }.map { it.day }.toSet() }
    val heat = remember(loads, prDays, shields, today) {
        Calc.heatmap(LocalDate.ofEpochDay(today), 20, loads.mapValues { it.value.level.level }, prDays, shields)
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
    val setDays = remember(lifts, history, selected) {
        lifts.asReversed().filter { history != History.Lift || Calc.liftKey(it.lift) == Calc.liftKey(selected) }.take(60).groupBy { it.day }.toList()
    }
    val gutter = Modifier.padding(horizontal = 16.dp)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Scene(Backdrop.Tools, 124.dp) { SceneTitle("PROGRESS", "Am I getting stronger?") } }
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
                TextLink("Add a set by hand, or for another day", { onLogSet(selected) }, Modifier.fillMaxWidth())
            }
        }
        if (history == History.Sessions) {
            if (workouts.isEmpty()) item { EmptyNote("No sessions yet. Finish a day and it lands here.") }
            else item { WeekBars(remember(workouts, today) { Calc.weeklyMinutes(workouts, LocalDate.ofEpochDay(today), 6) }, gutter.padding(vertical = 12.dp)) }
            itemsIndexed(workouts, key = { _, w -> "session-${w.id}" }) { i, w ->
                SwipeToDelete(
                    onDelete = { vm.deleteWorkout(w); undo("${w.type} deleted") { vm.addWorkout(w) } },
                    modifier = Modifier.animateItem(),
                ) {
                    SessionRow(w, loads[w.day]?.let { Load.level(Load.ofSession(w), it.usual).level } ?: 1, today, first = i == 0, last = i == workouts.lastIndex) { sessionToDelete = w }
                }
            }
        } else {
            if (setDays.isEmpty()) item { EmptyNote("Nothing here yet. Your first set starts it.") }
            setDays.forEach { (day, sets) ->
                item(key = "day-$day") { CommitDayHeader(day, sets.size, Modifier.animateItem()) }
                items(sets, key = { it.id }) { s ->
                    SwipeToDelete(
                        onDelete = { vm.deleteLift(s); undo("${Exercises.title(s.lift)} set deleted") { vm.restoreLift(s) } },
                        modifier = Modifier.animateItem(),
                    ) { CommitRow(s, trends[s.id], isLastOfDay = s == sets.last()) { setToDelete = s } }
                }
            }
        }
        item {
            val all = badges.orEmpty()
            if (all.isNotEmpty()) Box(Modifier.padding(top = 24.dp)) { MedalWall(all, onOpenBadges) }
        }
    }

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
            Text(Exercises.title(s.lift), style = RageType.CardTitle, color = RageColors.Bone, maxLines = 1)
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


/** One stop on the timeline. The disc goes from yellow to red with the load of the session. */
@Composable
private fun SessionRow(w: Workout, level: Int, today: Long, first: Boolean, last: Boolean, onClick: () -> Unit) {
    val date = if (w.day == today) "today" else LocalDate.ofEpochDay(w.day).format(ShortDate)
    Box(Modifier.background(RageColors.Void).clickable(onClick = onClick)) {
        Canvas(Modifier.matchParentSize()) {
            val x = 38.dp.toPx()
            val top = if (first) size.height / 2 else 0f
            val bottom = if (last) size.height / 2 else size.height
            drawLine(RageColors.Scar, Offset(x, top), Offset(x, bottom), 2.dp.toPx())
        }
        Row(
            Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(44.dp).background(RageColors.Heat[level], CircleShape),
                contentAlignment = Alignment.Center,
            ) { LottieIcon(RageIcon.forWorkout(w.type), null, RageColors.onHeat(level)) }
            Column(Modifier.weight(1f)) {
                Text(w.type, style = RageType.CardTitle, color = RageColors.Bone, maxLines = 1)
                Text(
                    listOf(Intensity.of(w.intensity).label, date, w.notes).filter { it.isNotBlank() }.joinToString(", "),
                    style = RageType.BodyS, color = RageColors.Ash, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("${w.minutes}", style = RageType.NumberM, color = RageColors.Bone)
                Text("min", style = RageType.BodyS, color = RageColors.Ash)
            }
        }
    }
}

@Composable
private fun MedalWall(badges: List<Badges.Badge>, onOpen: () -> Unit) {
    // latest earned first, then the ones you're closest to
    val shown = remember(badges) {
        badges.sortedWith(compareByDescending<Badges.Badge> { it.earned }.thenByDescending { it.fraction }).take(4)
    }
    val next = remember(badges) { badges.filter { !it.earned }.maxByOrNull { it.fraction } }
    Column(Modifier.fillMaxWidth().background(RageColors.Coal).padding(horizontal = 12.dp, vertical = 14.dp)) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Medal wall", style = RageType.H1, color = RageColors.Bone, modifier = Modifier.weight(1f))
            Text(
                "See all ${badges.size}", style = RageType.Label, color = RageColors.Bone,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onOpen).padding(12.dp),
            )
        }
        Row(Modifier.fillMaxWidth()) {
            shown.forEach { b -> BadgeTile(b, Modifier.weight(1f), onClick = onOpen) }
        }
        if (next != null) {
            Text(
                "Next medal: ${next.title}, ${next.progress.coerceAtMost(next.goal).grouped()} of ${next.goal.grouped()}.",
                style = RageType.Label, color = RageColors.Bone, modifier = Modifier.padding(start = 4.dp, top = 12.dp),
            )
        }
    }
}

/** The day you tapped on the map: a swatch of its color and everything you logged. */
@Composable
private fun DayDetail(day: Long, sessions: List<Workout>, sets: List<LiftSet>, prIds: Set<Long>, load: Load.DayLoad?, rested: Boolean) {
    val count = sets.size + sessions.size
    val hasPr = sets.any { it.id in prIds }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.padding(top = 3.dp).size(28.dp).clip(RoundedCornerShape(8.dp))
                .background(RageColors.Heat[load?.level?.level ?: 0])
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                LocalDate.ofEpochDay(day).format(LongDate) + ": " + when {
                    count == 0 -> "rest"
                    count == 1 -> "1 entry"
                    else -> "$count entries"
                } + if (hasPr) ", new PR" else "",
                style = RageType.Label, color = RageColors.Bone,
            )
            if (load != null) {
                Text(
                    "${load.level.label}: about ${load.minutes} min at effort ${load.effort.oneDecimal()} of 10, " +
                        if (load.learning) "still learning your usual day" else "${load.ratio.oneDecimal()}x your usual day",
                    style = RageType.BodyS, color = RageColors.Bone,
                )
            }
            if (count == 0) Text(if (rested) "Rest shield. The streak went on." else "Nothing logged.", style = RageType.BodyS, color = RageColors.Ash)
            sessions.forEach { w ->
                Text("${w.type}, ${w.minutes} min, ${Intensity.of(w.intensity).label}", style = RageType.BodyS, color = RageColors.Ash)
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
                    "${Exercises.title(first.lift)}, ${group.size} ${if (group.size == 1) "set" else "sets"}, $detail" + if (pr) ", PR" else "",
                    style = RageType.BodyS,
                    color = if (pr) RageColors.Gold else RageColors.Ash,
                )
            }
        }
    }
}
