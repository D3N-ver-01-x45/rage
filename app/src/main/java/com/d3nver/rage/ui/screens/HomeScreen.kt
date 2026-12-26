package com.d3nver.rage.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.R
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import com.d3nver.rage.domain.Badges
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.Coach
import com.d3nver.rage.domain.Intensity
import com.d3nver.rage.domain.Load
import com.d3nver.rage.domain.MascotBrain
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.BadgeTile
import com.d3nver.rage.ui.components.CoachStrip
import com.d3nver.rage.ui.components.HeatLegend
import com.d3nver.rage.ui.components.Heatmap
import com.d3nver.rage.ui.components.LocalTour
import com.d3nver.rage.ui.components.LongDate
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageTourSteps
import com.d3nver.rage.ui.components.Scene
import com.d3nver.rage.ui.components.SceneTitle
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.SpeechBubble
import com.d3nver.rage.ui.components.Stat
import com.d3nver.rage.ui.components.StatStrip
import com.d3nver.rage.ui.components.cheering
import com.d3nver.rage.ui.components.countUp
import com.d3nver.rage.ui.components.grouped
import com.d3nver.rage.ui.components.oneDecimal
import com.d3nver.rage.ui.components.staggerIn
import com.d3nver.rage.ui.components.tourTarget
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.Mascot
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** [logged] goes up each time a session is saved, so the mascot can cheer. */
@Composable
fun HomeScreen(
    vm: MainViewModel,
    logged: Int,
    onLogSet: () -> Unit,
    onOpenBody: () -> Unit,
    onOpenBadges: () -> Unit,
    onCoach: (Coach.Advice) -> Unit,
) {
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val kcal by vm.todayKcal.collectAsStateWithLifecycle()
    val badges by vm.badges.collectAsStateWithLifecycle()
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }

    val today = remember { LocalDate.now() }
    val todayEpoch = today.toEpochDay()

    // git-style: any set or session you log marks its day, no separate check-in
    val loads = remember(workouts, lifts) { Load.byDay(workouts, lifts) }
    val advice by vm.advice.collectAsStateWithLifecycle()
    val coach = advice?.firstOrNull()
    val prIds = remember(lifts) { Calc.prSetIds(lifts) }
    val prSets = remember(lifts, prIds) { lifts.filter { it.id in prIds } }
    val prDays = remember(prSets) { prSets.map { it.day }.toSet() }
    val heat = remember(loads, prDays) { Calc.heatmap(today, 20, loads.mapValues { it.value.level.level }, prDays) }
    val streak = Calc.currentStreak(loads.keys, todayEpoch)
    val best = Calc.bestStreak(loads.keys)

    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
    val sessionsThisWeek = loads.keys.count { it in monday..todayEpoch }
    val monthStart = today.withDayOfMonth(1).toEpochDay()
    val prsThisMonth = prSets.count { it.day >= monthStart }
    val month = today.month.getDisplayName(TextStyle.SHORT, Locale.US)

    // the tour points at things on this page, so bring them into view first
    val list = rememberLazyListState()
    val tour = LocalTour.current
    LaunchedEffect(tour.step) {
        when (RageTourSteps.getOrNull(tour.step)?.target) {
            "hero" -> list.animateScrollToItem(0)
            "heatmap" -> if (list.layoutInfo.visibleItemsInfo.none { it.index == HEATMAP && it.offset + it.size <= list.layoutInfo.viewportEndOffset }) {
                list.animateScrollToItem(HEATMAP - 1)
            }
        }
    }
    val gutter = Modifier.padding(horizontal = 16.dp)

    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
        item { StreakScene(streak, trainedToday = todayEpoch in loads, restAdvised = coach != null && coach.orders != Coach.Orders.GO, cheer = cheering(logged), today = today) }
        item { RageButton("LOG A SET", onLogSet, gutter.padding(top = 4.dp)) }
        item { if (coach != null) CoachStrip(coach, { onCoach(coach) }, Modifier.padding(top = 8.dp)) }
        item {
            Column(gutter.padding(top = 10.dp).staggerIn(0)) {
                Row(Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                    Text("This week", style = RageType.Label, color = RageColors.Bone, modifier = Modifier.weight(1f))
                    val goal = profile?.weeklySessions ?: 4
                    Text(
                        "${countUp(sessionsThisWeek)} of $goal days", style = RageType.Label,
                        color = if (sessionsThisWeek >= goal) RageColors.Gold else RageColors.Bone,
                    )
                }
                Row {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, label ->
                        val day = monday + i
                        Torch(label, lit = day in loads, isToday = day == todayEpoch, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            Column(gutter.padding(top = 20.dp).staggerIn(1).tourTarget("heatmap"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Training", trailing = "Last 20 weeks")
                Heatmap(heat, selectedDay = selectedDay, onSelect = { selectedDay = it })
                HeatLegend()
                AnimatedVisibility(
                    visible = selectedDay != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val d = selectedDay ?: return@AnimatedVisibility
                    DayDetail(
                        day = d,
                        sessions = workouts.filter { it.day == d },
                        sets = lifts.filter { it.day == d },
                        prIds = prIds,
                        load = loads[d],
                    )
                }
                if (selectedDay == null) {
                    Text("Colors compare each day with your own usual. Tap a day to see it.", style = RageType.BodyS, color = RageColors.Ash)
                }
            }
        }
        item {
            StatStrip(
                listOf(
                    Stat(countUp(kcal).grouped(), "kcal today"),
                    Stat("${countUp(prsThisMonth)}", "PRs in $month", RageColors.Gold),
                    Stat("${countUp(best)}", "best streak", RageColors.Gold),
                ),
                Modifier.padding(top = 24.dp).background(RageColors.MaroonDeep).padding(horizontal = 16.dp, vertical = 18.dp),
            )
        }
        item {
            val latest = weights.lastOrNull()
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenBody)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScaleArt()
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text("Body & profile", style = RageType.H1, color = RageColors.Bone)
                    Text(
                        if (latest == null) "Log your weight to unlock the calorie target" else "Latest weigh-in",
                        style = RageType.BodyS, color = RageColors.Ash,
                    )
                }
                if (latest != null) {
                    Text(countUp(latest.kg).oneDecimal(), style = RageType.NumberM, color = RageColors.Bone)
                    Text(" kg", style = RageType.BodyS, color = RageColors.Ash)
                }
                Icon(painterResource(R.drawable.ic_chevron_right), null, tint = RageColors.Ash)
            }
        }
        item {
            val all = badges.orEmpty()
            if (all.isNotEmpty()) MedalWall(all, onOpenBadges)
        }
    }
}

/** Position of the heatmap in the list on this page. */
private const val HEATMAP = 4

/** The streak as a giant number with the mascot next to it. Tap the mascot for a word. */
@Composable
private fun StreakScene(streak: Int, trainedToday: Boolean, restAdvised: Boolean, cheer: Boolean, today: LocalDate) {
    val hour = remember { LocalTime.now().hour }
    var taps by remember { mutableIntStateOf(0) }
    val tapped = cheering(taps)
    val act = MascotBrain.home(streak, trainedToday, restAdvised)
    val line = when {
        cheer -> "Session logged. Good work."
        tapped -> MascotBrain.tapLine(taps)
        else -> "${MascotBrain.greeting(hour)} ${act.line}"
    }
    val shown = countUp(streak, 700)
    Scene(Backdrop.Battle, 396.dp) {
        // two and three digit streaks shrink so they never run into the mascot
        val size = when ("$streak".length) { 1 -> 190.dp; 2 -> 140.dp; else -> 92.dp }
        Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 52.dp).tourTarget("hero")) {
            Text(
                "$shown",
                style = with(LocalDensity.current) { RageType.Streak.copy(fontSize = size.toSp(), lineHeight = (size * 1.02f).toSp()) },
                color = if (streak == 0) RageColors.Bone else RageColors.Gold,
                maxLines = 1,
                modifier = Modifier.offset(y = size * 0.11f), // this font leaves room under its digits
            )
            Text("day streak", style = RageType.SceneH, color = RageColors.Bone)
        }
        // the date only fits next to the speech bubble when the screen is wide enough
        val roomy = LocalConfiguration.current.screenWidthDp / LocalDensity.current.fontScale >= 380
        SceneTitle("RAGE", if (roomy) "Self Tracker, ${today.format(LongDate)}" else "Self Tracker")
        Mascot(
            if (cheer || tapped) Mood.FLEX else act.mood, 300.dp,
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 14.dp, y = 2.dp)
                .clickable(interactionSource = null, indication = null, onClickLabel = "Say something") { taps++ },
        )
        SpeechBubble(line, Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 40.dp))
    }
}

/** One day of the week: a flame that lights up when you train. */
@Composable
private fun Torch(label: String, lit: Boolean, isToday: Boolean, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isToday) RageColors.Ember else RageColors.Void)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LottieIcon(
            RageIcon.Flame, if (lit) "Trained" else null, if (lit) RageColors.Rage else RageColors.Scar,
            size = 34.dp, plays = if (lit) 1 else 0,
        )
        Text(label, style = RageType.Nav, color = if (isToday || lit) RageColors.Bone else RageColors.Ash)
    }
}

/** A small bathroom scale, drawn in the mascot's bone and steel colors. */
@Composable
private fun ScaleArt() {
    Canvas(Modifier.size(84.dp, 52.dp)) {
        val r = CornerRadius(13.dp.toPx())
        drawRoundRect(RageColors.Steel, cornerRadius = r)
        clipRect(right = size.width * 0.52f) { drawRoundRect(RageColors.Bone, cornerRadius = r) }
        val hub = Offset(size.width / 2, size.height * 0.64f)
        val dial = size.width * 0.24f
        drawArc(RageColors.Void, 180f, 180f, true, hub - Offset(dial, dial), Size(dial * 2, dial * 2))
        drawLine(RageColors.Neon, hub - Offset(0f, 2.dp.toPx()), hub + Offset(dial * 0.5f, -dial * 0.72f), 4.dp.toPx(), StrokeCap.Round)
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
private fun DayDetail(day: Long, sessions: List<Workout>, sets: List<LiftSet>, prIds: Set<Long>, load: Load.DayLoad?) {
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
            if (count == 0) Text("Nothing logged. Rest counts too.", style = RageType.BodyS, color = RageColors.Ash)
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
                    "${first.lift}, ${group.size} ${if (group.size == 1) "set" else "sets"}, $detail" + if (pr) ", PR" else "",
                    style = RageType.BodyS,
                    color = if (pr) RageColors.Gold else RageColors.Ash,
                )
            }
        }
    }
}
