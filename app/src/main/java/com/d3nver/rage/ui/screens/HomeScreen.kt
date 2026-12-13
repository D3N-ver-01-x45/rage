package com.d3nver.rage.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import com.d3nver.rage.ui.components.RageCoach
import com.d3nver.rage.ui.components.staggerIn
import com.d3nver.rage.ui.components.tourTarget
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.R
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import com.d3nver.rage.domain.Badges
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.ui.components.BadgeTile
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.BrushHeader
import com.d3nver.rage.ui.components.HeatLegend
import com.d3nver.rage.ui.components.Heatmap
import com.d3nver.rage.ui.components.LongDate
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageCard
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.StatTile
import com.d3nver.rage.ui.components.countUp
import com.d3nver.rage.ui.components.grouped
import com.d3nver.rage.ui.components.oneDecimal
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
fun HomeScreen(
    vm: MainViewModel,
    onLock: () -> Unit,
    onLogSet: () -> Unit,
    onOpenBody: () -> Unit,
    onOpenBadges: () -> Unit,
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
    val intensityByDay = remember(workouts, lifts) { Calc.activityLevels(workouts, lifts) }
    val prIds = remember(lifts) { Calc.prSetIds(lifts) }
    val prSets = remember(lifts, prIds) { lifts.filter { it.id in prIds } }
    val prDays = remember(prSets) { prSets.map { it.day }.toSet() }
    val heat = remember(intensityByDay, prDays) { Calc.heatmap(today, 20, intensityByDay, prDays) }
    val streak = Calc.currentStreak(intensityByDay.keys, todayEpoch)
    val best = Calc.bestStreak(intensityByDay.keys)

    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
    val sessionsThisWeek = intensityByDay.keys.count { it in monday..todayEpoch }
    val monthStart = today.withDayOfMonth(1).toEpochDay()
    val prsThisMonth = prSets.count { it.day >= monthStart }
    val month = today.month.getDisplayName(TextStyle.SHORT, Locale.US).uppercase()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { BrushHeader("RAGE", "SELF TRACKER  ·  ${today.format(LongDate).uppercase()}", onLock) }
        item {
            HeroCard(
                streak = streak,
                trainedDays = intensityByDay.keys,
                monday = monday,
                today = todayEpoch,
                sessionsThisWeek = sessionsThisWeek,
                weeklyGoal = profile?.weeklySessions ?: 4,
                modifier = Modifier.staggerIn(0).tourTarget("hero"),
            )
        }
        item {
            RageCard(Modifier.staggerIn(1).tourTarget("heatmap")) {
                SectionTitle("Training", trailing = "LAST 20 WEEKS")
                Heatmap(heat, selectedDay = selectedDay, onSelect = { selectedDay = it })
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
                    )
                }
                HeatLegend()
                if (selectedDay == null) {
                    Text("Tap a day to see what you did.", style = RageType.Caption, color = RageColors.Ash)
                }
            }
        }
        item {
            Row(Modifier.staggerIn(2), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(countUp(kcal).grouped(), "KCAL TODAY")
                StatTile("${countUp(prsThisMonth)}", "PRS · $month", valueColor = RageColors.Gold)
                StatTile("${countUp(best)}", "BEST STREAK")
            }
        }
        item {
            val latest = weights.lastOrNull()
            Row(
                Modifier
                    .staggerIn(3)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(RageColors.Ember)
                    .clickable(onClick = onOpenBody)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_scale), null, tint = RageColors.Ash, modifier = Modifier.size(22.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("Body & profile", style = RageType.CardTitle, color = RageColors.Bone)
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
            val list = badges.orEmpty()
            if (list.isNotEmpty()) {
                RageCard(Modifier.staggerIn(4)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Badges", style = RageType.H1, color = RageColors.Bone, modifier = Modifier.weight(1f))
                        Text(
                            "SEE ALL ›", style = RageType.LabelCaps, color = RageColors.Gold,
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onOpenBadges).padding(6.dp),
                        )
                    }
                    // latest earned first, then the ones you're closest to
                    val shown = remember(list) {
                        list.sortedWith(compareByDescending<Badges.Badge> { it.earned }.thenByDescending { it.fraction }).take(4)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        shown.forEach { b -> BadgeTile(b, Modifier.weight(1f), onClick = onOpenBadges) }
                    }
                }
            }
        }
        item { RageButton("LOG A SET", onLogSet, Modifier.staggerIn(5)) }
    }
}

@Composable
private fun DayDetail(day: Long, sessions: List<Workout>, sets: List<LiftSet>, prIds: Set<Long>) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(RageColors.Ember)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val commits = sets.size + sessions.size
        Text(
            "${LocalDate.ofEpochDay(day).format(LongDate).uppercase()}  ·  " +
                if (commits == 0) "REST" else "$commits ${if (commits == 1) "ENTRY" else "ENTRIES"}",
            style = RageType.LabelCaps, color = RageColors.Gold,
        )
        if (commits == 0) {
            Text("Nothing logged. Rest counts too.", style = RageType.BodyS, color = RageColors.Ash)
        }
        sessions.forEach { w ->
            Text(
                "● ${w.type} · ${w.minutes} min · ${Intensities[(w.intensity - 1).coerceIn(0, 3)]}",
                style = RageType.BodyS, color = RageColors.Bone,
            )
        }
        // one line per exercise, like a commit summary
        sets.groupBy { Calc.liftKey(it.lift) }.values.forEach { group ->
            val first = group.first()
            val hasPr = group.any { it.id in prIds }
            val detail = if (first.bodyweight) {
                "${group.sumOf { it.reps }} reps"
            } else {
                "top ${group.maxOf { it.weightKg }.oneDecimal()} kg"
            }
            Text(
                "● ${first.lift} · ${group.size} ${if (group.size == 1) "set" else "sets"} · $detail" + if (hasPr) "  · PR" else "",
                style = RageType.BodyS,
                color = if (hasPr) RageColors.Gold else RageColors.Bone,
            )
        }
    }
}

/**
 * The top card: greeting, the streak number, the living Flame Helm, and this
 * week as seven day pips plus a progress bar toward your weekly goal.
 */
@Composable
private fun HeroCard(
    streak: Int,
    trainedDays: Set<Long>,
    monday: Long,
    today: Long,
    sessionsThisWeek: Int,
    weeklyGoal: Int,
    modifier: Modifier = Modifier,
) {
    val shown = countUp(streak, 700)
    val hour = remember { java.time.LocalTime.now().hour }
    val greeting = when (hour) {
        in 5..11 -> "GOOD MORNING, SOLDIER"
        in 12..17 -> "GOOD AFTERNOON, SOLDIER"
        else -> "GOOD EVENING, SOLDIER"
    }
    val weekFrac by animateFloatAsState(
        (sessionsThisWeek.toFloat() / weeklyGoal.coerceAtLeast(1)).coerceIn(0f, 1f),
        tween(700, delayMillis = 200, easing = FastOutSlowInEasing),
        label = "week",
    )
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(RageColors.MaroonDeep, RageColors.Coal)))
            .border(1.dp, RageColors.Scar, RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting, style = RageType.LabelCaps, color = RageColors.Ash)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$shown", style = RageType.Streak.copy(fontSize = RageType.Streak.fontSize * 1.25f), color = RageColors.Gold)
                    Text(" DAY STREAK", style = RageType.H1, color = RageColors.Bone, modifier = Modifier.padding(bottom = 14.dp))
                }
                Text(
                    if (streak == 0) "Log one set today to start the chain." else "Don't break the chain.",
                    style = RageType.BodyS, color = RageColors.Ash,
                )
            }
            RageCoach(88.dp, mood = (streak / 14f).coerceIn(0f, 1f))
        }
        // this week, Monday to Sunday
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, label ->
                val day = monday + i
                WeekPip(label, trained = day in trainedDays, isToday = day == today, future = day > today, index = i)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Text("THIS WEEK", style = RageType.LabelSmall, color = RageColors.Ash, modifier = Modifier.weight(1f))
                Text("${countUp(sessionsThisWeek)} / $weeklyGoal DAYS", style = RageType.LabelSmall, color = RageColors.Bone)
            }
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(RageColors.Ember)) {
                Box(
                    Modifier
                        .fillMaxWidth(weekFrac)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (weekFrac >= 1f) RageColors.Gold else RageColors.Rage)
                )
            }
        }
    }
}

@Composable
private fun WeekPip(label: String, trained: Boolean, isToday: Boolean, future: Boolean, index: Int) {
    // pips fill left to right, one after another
    val fill by animateFloatAsState(
        if (trained) 1f else 0f,
        tween(260, delayMillis = 120 + index * 50, easing = FastOutSlowInEasing),
        label = "pip",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(RageColors.Ember)
                .border(
                    if (isToday) 1.5.dp else 1.dp,
                    if (isToday) RageColors.Bone else if (future) RageColors.Coal else RageColors.Scar,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(28.dp * fill)
                    .clip(CircleShape)
                    .background(RageColors.Rage)
            )
            if (trained) {
                Icon(
                    painterResource(R.drawable.ic_flame), null,
                    tint = RageColors.Bone,
                    modifier = Modifier.size(14.dp).graphicsLayer { alpha = fill; scaleX = fill; scaleY = fill },
                )
            }
        }
        Text(label, style = RageType.LabelSmall, color = if (isToday) RageColors.Bone else RageColors.Ash)
    }
}
