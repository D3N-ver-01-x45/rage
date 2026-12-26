package com.d3nver.rage.ui.screens

import com.d3nver.rage.domain.Ladders
import com.d3nver.rage.data.LiftSet
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.R
import com.d3nver.rage.domain.Exercises
import com.d3nver.rage.domain.Intensity
import com.d3nver.rage.domain.Contributions
import com.d3nver.rage.domain.Load
import com.d3nver.rage.domain.Muscle
import com.d3nver.rage.domain.Science
import com.d3nver.rage.domain.Splits
import com.d3nver.rage.domain.Training
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.IntensityScale
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.Scene
import com.d3nver.rage.ui.components.SceneTitle
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.oneDecimal
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.MuscleMap
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate

enum class LibraryTab(val label: String) {
    Splits("Splits"),
    Muscles("Muscles"),
    Science("Science"),
}

private val WeekLetters = listOf("M", "T", "W", "T", "F", "S", "S")
private val WeekNames = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
private val Gutter = Modifier.padding(horizontal = 16.dp)

/** Training splits, every muscle with its exercises, and the studies behind the coach. */
@Composable
fun LibraryScreen(
    vm: MainViewModel,
    tab: LibraryTab,
    onTab: (LibraryTab) -> Unit,
    openSplit: String?,
    onOpenSplit: (String?) -> Unit,
    onLogLift: (String) -> Unit,
    header: @Composable () -> Unit,
) {
    val followed by vm.split.collectAsStateWithLifecycle()
    val open = Splits.find(openSplit)
    if (open != null) {
        BackHandler { onOpenSplit(null) }
        val lifts by vm.lifts.collectAsStateWithLifecycle()
        SplitPage(open, followed?.id == open.id, lifts, { onOpenSplit(null) }, vm::followSplit, onLogLift, onOpenSplit)
        return
    }
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now().toEpochDay() }
    val week = remember(lifts) { Load.volume(lifts, today - 6..today) }
    val done = remember(lifts, workouts) { Contributions.byDay(workouts, lifts)[today] }
    val goal = done?.goal ?: remember(lifts, workouts) { Contributions.goalOn(today, workouts, lifts) }
    var muscle by rememberSaveable { mutableStateOf<Muscle?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            header()
        }
        item {
            Row(Gutter.padding(top = 8.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LibraryTab.entries.forEach { t -> RageChip(t.label, t == tab) { onTab(t) } }
            }
        }
        when (tab) {
            LibraryTab.Splits -> {
                item {
                    Text(
                        "No split is proven best. Your weekly hard sets and showing up matter more, so pick one you will keep.",
                        style = RageType.BodyM, color = RageColors.Bone, modifier = Gutter.padding(top = 8.dp, bottom = 12.dp),
                    )
                }
                for ((title, splits) in listOf("No gym needed" to Splits.all.filter { it.noGym }, "In the gym" to Splits.all.filterNot { it.noGym })) {
                    item(key = title) { SectionTitle(title, Gutter.padding(top = 14.dp, bottom = 4.dp)) }
                    items(splits, key = { it.id }) { s -> SplitRow(s, s.id == followed?.id) { onOpenSplit(s.id) } }
                }
            }
            LibraryTab.Muscles -> {
                muscleGrid("Muscle groups", "Sets in the last 7 days. Helpers count half.", Muscle.entries.filter { it.parent == null }, week, muscle, { muscle = it }, onLogLift)
                muscleGrid("Isolation targets", "Aim at one part. The muscles around it still help a little.", Muscle.entries.filter { it.parent != null }, week, muscle, { muscle = it }, onLogLift)
            }
            LibraryTab.Science -> {
                item { DayColors(goal, done?.count ?: 0) }
                item {
                    Column(Gutter.padding(top = 28.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionTitle("The studies")
                        Text(
                            "The coach only uses what these support. The exact cutoffs, like 1.6x your usual day, are Rage's own picks. " +
                                "It gives training advice, not medical advice.",
                            style = RageType.BodyM, color = RageColors.Ash,
                        )
                    }
                }
                items(Science.Source.entries, key = { it.name }) { StudyRow(it) }
            }
        }
    }
}

// ---------- splits ----------

@Composable
private fun SplitRow(s: Splits.Split, followed: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(64.dp).background(if (followed) RageColors.Rage else RageColors.Maroon, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) { LottieIcon(RageIcon.forSplit(s.id), null, RageColors.Bone, size = 42.dp, plays = 1) }
        Column(Modifier.weight(1f)) {
            Text(s.name, style = RageType.H1, color = RageColors.Bone)
            Text(if (followed) "You follow this one" else s.tagline, style = RageType.BodyS, color = if (followed) RageColors.Neon else RageColors.Ash)
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                s.week.forEach { d -> Box(Modifier.size(16.dp, 5.dp).background(if (d != null) RageColors.Rage else RageColors.Scar, CircleShape)) }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${s.daysPerWeek}", style = RageType.NumberM, color = RageColors.Bone)
            Text("days", style = RageType.BodyS, color = RageColors.Ash)
        }
    }
}

@Composable
private fun SplitPage(
    s: Splits.Split, followed: Boolean, lifts: List<LiftSet>,
    onBack: () -> Unit, onFollow: (String?) -> Unit, onLogLift: (String) -> Unit, onOpen: (String) -> Unit,
) {
    val tomorrow = remember { LocalDate.now().toEpochDay() + 1 } // what you cleared today shows right away
    val todayIndex = remember { LocalDate.now().dayOfWeek.ordinal }
    var picked by rememberSaveable(s.id) { mutableStateOf(if (s.week[todayIndex] != null) todayIndex else s.week.indexOfFirst { it != null }) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Scene(Backdrop.Spotlight, 232.dp) {
                SceneTitle(s.name.uppercase(), s.tagline, onBack = onBack)
                LottieIcon(
                    RageIcon.forSplit(s.id), null, RageColors.Bone, size = 128.dp, plays = picked + 1,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 30.dp, bottom = 32.dp).size(118.dp),
                )
                Row(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 42.dp), verticalAlignment = Alignment.Bottom) {
                    Text("${s.daysPerWeek}", style = RageType.Streak, color = RageColors.Bone)
                    Text(" days a week", style = RageType.CardTitle, color = RageColors.Bone, modifier = Modifier.padding(bottom = 10.dp))
                }
            }
        }
        item {
            RageButton(
                if (followed) "STOP FOLLOWING" else "FOLLOW THIS SPLIT", { onFollow(if (followed) null else s.id) },
                Gutter.padding(top = 12.dp), iconRes = null,
            )
        }
        item {
            Row(Gutter.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                s.week.forEachIndexed { i, d ->
                    val on = i == picked
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (on) RageColors.Blood else if (i == todayIndex) RageColors.Ember else RageColors.Void)
                            .clickable(onClickLabel = WeekNames[i]) { picked = i }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        LottieIcon(if (d == null) RageIcon.Moon else RageIcon.Flame, if (d == null) "Rest" else d.name, if (d == null) RageColors.Ash else if (on) RageColors.Bone else RageColors.Rage, size = 26.dp)
                        Text(WeekLetters[i], style = RageType.Nav, color = RageColors.Bone)
                    }
                }
            }
        }
        item { DayPlan(WeekNames[picked], s.week[picked]?.let { Ladders.climb(it, lifts, tomorrow) }, onLogLift) }
        if (s.ladders.isNotEmpty()) {
            item {
                Column(Gutter.padding(top = 26.dp, bottom = 4.dp)) {
                    SectionTitle("Your ladders")
                    Text(
                        "Reach the target in ${Ladders.SETS_TO_CLEAR} sets on one day and the next step moves into your list. Too hard? It steps back by itself.",
                        style = RageType.BodyM, color = RageColors.Bone, modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            items(s.ladders, key = { it.first.name }) { (ladder, start) -> LadderRow(ladder, Ladders.current(start, lifts, tomorrow)) }
        }
        Splits.find(s.next)?.let { next ->
            item {
                Row(
                    Gutter.padding(top = 18.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(RageColors.Maroon).clickable { onOpen(next.id) }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    LottieIcon(RageIcon.forSplit(next.id), null, RageColors.Bone, size = 40.dp, plays = 1)
                    Column(Modifier.weight(1f)) {
                        Text("Next: ${next.name}", style = RageType.H1, color = RageColors.Bone)
                        Text(next.tagline, style = RageType.BodyS, color = RageColors.Bone)
                    }
                    Icon(painterResource(R.drawable.ic_chevron_right), null, tint = RageColors.Bone)
                }
            }
        }
        item {
            Column(
                Modifier.padding(top = 24.dp).fillMaxWidth().background(RageColors.MaroonDeep).padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Best for", style = RageType.H1, color = RageColors.Bone)
                Text(s.bestFor, style = RageType.BodyM, color = RageColors.Bone)
                Text("Good to know", style = RageType.H1, color = RageColors.Bone, modifier = Modifier.padding(top = 10.dp))
                Text(s.note, style = RageType.BodyM, color = RageColors.Bone)
                Text(
                    "This is an example week. Swap exercises freely.",
                    style = RageType.BodyS, color = RageColors.Bone.copy(alpha = 0.75f), modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

/** Every step of one ladder: passed, where you are, still to come. */
@Composable
private fun LadderRow(ladder: Ladders.Ladder, current: String) {
    val at = ladder.steps.indexOfFirst { it.name == current }
    val step = ladder.steps[at]
    Column(Gutter.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(ladder.name, style = RageType.BodyS, color = RageColors.Ash, modifier = Modifier.weight(1f))
            Text("Step ${at + 1} of ${ladder.steps.size}", style = RageType.BodyS, color = RageColors.Ash)
        }
        Text("${step.name}, ${step.reps}${if (Training.isTimed(step.name)) " s" else " reps"}", style = RageType.CardTitle, color = RageColors.Bone)
        Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ladder.steps.indices.forEach { i ->
                Box(Modifier.weight(1f).height(8.dp).background(if (i < at) RageColors.Bone else if (i == at) RageColors.Rage else RageColors.Scar, CircleShape))
            }
        }
        Text(
            ladder.steps.getOrNull(at + 1)?.let { "Then ${it.name}" } ?: "Top of the ladder. Add reps or a loaded backpack.",
            style = RageType.BodyS, color = RageColors.Ash,
        )
    }
}

@Composable
private fun DayPlan(weekday: String, day: Splits.Day?, onLogLift: (String) -> Unit) {
    Column(Modifier.padding(top = 18.dp)) {
        SectionTitle(if (day == null) "$weekday: rest" else "$weekday: ${day.name}", Gutter)
        if (day == null) {
            Text("Muscle is built while you recover. A walk is fine.", style = RageType.BodyM, color = RageColors.Ash, modifier = Gutter.padding(top = 4.dp))
            return@Column
        }
        if (day.muscles.isNotEmpty()) MuscleStrip(day.muscles, 156)
        if (day.exercises.isEmpty()) {
            Text("No sets to count. On the day, one button on Train marks it done.", style = RageType.BodyM, color = RageColors.Ash, modifier = Gutter.padding(top = 8.dp))
        } else {
            Text(
                Training.plan(day).let { p -> "${p.size} exercises, ${p.sumOf { it.sets }} sets. Tap one to log a set." },
                style = RageType.BodyS, color = RageColors.Ash, modifier = Gutter.padding(top = 10.dp, bottom = 2.dp),
            )
            day.exercises.forEach { name -> ExerciseRow(name, onLogLift) }
        }
    }
}

/** The muscles of a day side by side, each pulsing on its own body. */
@Composable
fun MuscleStrip(muscles: List<Muscle>, height: Int) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
        muscles.forEach { m ->
            Column(Modifier.width((height * 0.68f).dp).padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                MuscleMap(m, height.dp)
                Text(m.label, style = RageType.BodyS, color = RageColors.Bone, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun ExerciseRow(name: String, onLogLift: (String) -> Unit) {
    val e = Exercises.find(name)
    Row(
        Modifier.fillMaxWidth().clickable(onClickLabel = "Log a set") { onLogLift(name) }.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = RageType.CardTitle, color = RageColors.Bone, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (e != null) Text(e.primary.label + if (e.isolation) ", isolation" else "", style = RageType.BodyS, color = RageColors.Ash)
        }
        Icon(painterResource(R.drawable.ic_plus), null, tint = RageColors.Neon, modifier = Modifier.size(20.dp))
    }
}

// ---------- muscles ----------

private fun LazyListScope.muscleGrid(
    title: String, hint: String, muscles: List<Muscle>, week: Map<Muscle, Double>,
    selected: Muscle?, onSelect: (Muscle?) -> Unit, onLogLift: (String) -> Unit,
) {
    item(key = title) {
        Column(Gutter.padding(top = 16.dp)) {
            SectionTitle(title)
            Text(hint, style = RageType.BodyS, color = RageColors.Ash)
        }
    }
    items(muscles.chunked(3), key = { it.first().name }) { row ->
        Column {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { m ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (m == selected) RageColors.MaroonDeep else RageColors.Void)
                            .clickable(onClickLabel = "Show exercises") { onSelect(if (m == selected) null else m) }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MuscleMap(m, 166.dp)
                        Text(m.label, style = RageType.Label, color = RageColors.Bone, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                        if (m.parent == null) {
                            val sets = week[m] ?: 0.0
                            Text(
                                if (sets == 0.0) "no sets" else "${sets.short()} sets",
                                style = RageType.BodyS, color = if (sets == 0.0) RageColors.Ash else RageColors.Heat[2],
                            )
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            AnimatedVisibility(selected in row, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                // keep showing the last one while it folds away
                val last = remember { mutableStateOf(selected) }
                if (selected in row) last.value = selected
                last.value?.let { MuscleDetail(it, onLogLift) }
            }
        }
    }
}

private fun Double.short() = if (this == Math.rint(this)) toInt().toString() else oneDecimal()

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleDetail(m: Muscle, onLogLift: (String) -> Unit) {
    val isolation = remember(m) { Exercises.isolationFor(m) }
    val compound = remember(m) { Exercises.compoundFor(m) }
    Column(
        Modifier.fillMaxWidth().background(RageColors.MaroonDeep).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(m.label, style = RageType.H1, color = RageColors.Bone)
        for ((title, list) in listOf("Isolation" to isolation, "Compound" to compound)) {
            if (list.isEmpty()) continue
            Text(title, style = RageType.Label, color = RageColors.Bone)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { e -> RageChip(e.name, false) { onLogLift(e.name) } }
            }
        }
        Text("Tap one to log a set.", style = RageType.BodyS, color = RageColors.Bone.copy(alpha = 0.75f))
    }
}

// ---------- science ----------

/** Where a day's color comes from. */
@Composable
private fun DayColors(goal: Int, count: Int) {
    Column(Gutter.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionTitle("Intensity")
        Text(
            "Rage counts for you: one set is one contribution, and a run or class is one for every 5 minutes. Your level decides how many make a full day.",
            style = RageType.BodyM, color = RageColors.Bone, modifier = Modifier.padding(bottom = 6.dp),
        )
        IntensityScale(goal, count)
        Text(
            "A full day is 10 plus your level, and it stops growing at 20. These numbers are Rage's own picks. " +
                "The coach looks at effort too: 0 reps left is 10, 1 left is 9, and so on.",
            style = RageType.BodyS, color = RageColors.Ash, modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun StudyRow(s: Science.Source) {
    Row(Gutter.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LottieIcon(RageIcon.Flask, null, RageColors.Neon, size = 26.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(s.topic, style = RageType.CardTitle, color = RageColors.Bone)
            Text(s.found, style = RageType.BodyM, color = RageColors.Bone)
            Text("Limits: ${s.limits}", style = RageType.BodyS, color = RageColors.Ash)
            Text("${s.cite}. ${s.url.removePrefix("https://")}", style = RageType.BodyS, color = RageColors.Ash)
        }
    }
}
