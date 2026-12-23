package com.d3nver.rage.ui.screens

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
import androidx.compose.foundation.layout.offset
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
import com.d3nver.rage.domain.Load
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.domain.Muscle
import com.d3nver.rage.domain.Science
import com.d3nver.rage.domain.Splits
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.Scene
import com.d3nver.rage.ui.components.SceneTitle
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.oneDecimal
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.Mascot
import com.d3nver.rage.ui.lottie.MuscleMap
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate

enum class LibraryTab(val label: String, val mood: Mood) {
    Splits("Splits", Mood.POINT),
    Muscles("Muscles", Mood.FLEX),
    Science("Science", Mood.GUARD),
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
    onBack: () -> Unit,
    onLogLift: (String) -> Unit,
) {
    val followed by vm.split.collectAsStateWithLifecycle()
    val open = Splits.find(openSplit)
    if (open != null) {
        BackHandler { onOpenSplit(null) }
        SplitPage(open, followed?.id == open.id, onBack = { onOpenSplit(null) }, onFollow = vm::followSplit, onLogLift = onLogLift)
        return
    }
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now().toEpochDay() }
    val week = remember(lifts) { Load.volume(lifts, today - 6..today) }
    val usual = remember(lifts, workouts) { Load.usual(Load.byDay(workouts, lifts), today) }
    var muscle by rememberSaveable { mutableStateOf<Muscle?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Scene(Backdrop.Quarters, 212.dp) {
                SceneTitle("LIBRARY", "Works without internet", onBack = onBack)
                Mascot(tab.mood, 196.dp, Modifier.align(Alignment.BottomEnd).offset(x = (-6).dp, y = 2.dp))
            }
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
                items(Splits.all, key = { it.id }) { s -> SplitRow(s, s.id == followed?.id) { onOpenSplit(s.id) } }
            }
            LibraryTab.Muscles -> {
                muscleGrid("Muscle groups", "Sets in the last 7 days. Helpers count half.", Muscle.entries.filter { it.parent == null }, week, muscle, { muscle = it }, onLogLift)
                muscleGrid("Isolation targets", "Aim at one part. The muscles around it still help a little.", Muscle.entries.filter { it.parent != null }, week, muscle, { muscle = it }, onLogLift)
            }
            LibraryTab.Science -> {
                item { DayColors(usual) }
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
private fun SplitPage(s: Splits.Split, followed: Boolean, onBack: () -> Unit, onFollow: (String?) -> Unit, onLogLift: (String) -> Unit) {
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
        item { DayPlan(WeekNames[picked], s.week[picked], onLogLift) }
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
            Text("Log this one as a session with the + button.", style = RageType.BodyM, color = RageColors.Ash, modifier = Gutter.padding(top = 8.dp))
        } else {
            Text(
                "Tap an exercise to log a set. 2 to 4 hard sets each is a good start.",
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

/** The intensity matrix: how hard times how long, colored against your own usual day. */
@Composable
private fun DayColors(usual: Int) {
    val minutes = listOf(15, 30, 45, 60, 90)
    Column(Gutter.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionTitle("Intensity matrix")
        Text(
            "How hard times how long gives a day its color. This grid is tuned to you, and it shifts as your usual day changes.",
            style = RageType.BodyM, color = RageColors.Bone, modifier = Modifier.padding(bottom = 6.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Spacer(Modifier.width(84.dp))
            minutes.forEach { Text("$it min", style = RageType.BodyS, color = RageColors.Ash, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f)) }
        }
        Intensity.entries.reversed().forEach { i ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(i.label, style = RageType.Chip, color = RageColors.Bone, maxLines = 1, modifier = Modifier.width(84.dp))
                minutes.forEach { m ->
                    val load = (m * Load.effortOf(i.level)).toInt()
                    val level = Load.level(load, usual).level
                    Box(
                        Modifier.weight(1f).height(44.dp).background(RageColors.Heat[level], RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Text("${(load.toDouble() / usual).oneDecimal()}x", style = RageType.Chip, color = RageColors.onHeat(level)) }
                }
            }
        }
        Text(
            "1.0x is your usual day from the last 4 weeks. Until you have ${Load.DAYS_TO_LEARN} training days in 4 weeks, Rage uses a starter value. " +
                "Sets without a session count as ${Load.MINUTES_PER_SET} minutes each, and their effort comes from RIR: 0 left is 10, 1 left is 9, and so on.",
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
