package com.d3nver.rage.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.domain.BodyScores
import com.d3nver.rage.domain.Coach
import com.d3nver.rage.domain.HomeState
import com.d3nver.rage.domain.Load
import com.d3nver.rage.domain.SoldierLook
import com.d3nver.rage.domain.Streak
import com.d3nver.rage.domain.Training
import com.d3nver.rage.domain.Xp
import com.d3nver.rage.domain.note
import com.d3nver.rage.domain.says
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.CalorieRing
import com.d3nver.rage.ui.components.CoachStrip
import com.d3nver.rage.ui.components.LoadBar
import com.d3nver.rage.ui.components.LocalTour
import com.d3nver.rage.ui.components.LongDate
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.Scene
import com.d3nver.rage.ui.components.SceneTitle
import com.d3nver.rage.ui.components.Shield
import com.d3nver.rage.ui.components.SpeechBubble
import com.d3nver.rage.ui.components.TextLink
import com.d3nver.rage.ui.components.countUp
import com.d3nver.rage.ui.components.grouped
import com.d3nver.rage.ui.components.oneDecimal
import com.d3nver.rage.ui.components.tourTarget
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.soldier.HelmSoldierView
import com.d3nver.rage.ui.soldier.SoldierPose
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate

/** Today at a glance: your streak, one panel with every number, and one button for the next step. */
@Composable
fun HomeScreen(
    vm: MainViewModel,
    /** Opens the next set, or the Train page when there is nothing planned to open. */
    onTrain: () -> Unit,
    onOpenTrain: () -> Unit,
    onFinish: () -> Unit,
    onBadDay: () -> Unit,
    onLogOther: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenBody: () -> Unit,
    onCoach: (Coach.Advice) -> Unit,
) {
    val today by vm.today.collectAsStateWithLifecycle()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val rests by vm.rests.collectAsStateWithLifecycle()
    val split by vm.split.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val kcal by vm.todayKcal.collectAsStateWithLifecycle()
    val energy by vm.energy.collectAsStateWithLifecycle()
    val body by vm.body.collectAsStateWithLifecycle()
    val advice by vm.advice.collectAsStateWithLifecycle()
    // nothing on this page is right before the database has answered
    val training = vm.training.collectAsStateWithLifecycle().value ?: return

    val loads = remember(workouts, lifts) { Load.byDay(workouts, lifts) }
    val shields = remember(rests) { rests.associate { it.day to Streak.Rest.valueOf(it.kind) } }
    val streak = Streak.current(loads.keys, shields.keys, today)
    val level = remember(workouts, lifts) { Xp.level(Xp.byDay(workouts, lifts).values.sum()) }
    val load = loads[today]
    val state = HomeState.of(today, loads.keys, shields[today], split?.on(today) != null, split != null, training.running)
    val title = Training.title(training.name)

    val list = rememberLazyListState()
    val tour = LocalTour.current
    LaunchedEffect(tour.step) { if (tour.running) list.scrollToItem(0) }
    val gutter = Modifier.padding(horizontal = 16.dp)

    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            HomeScene(
                streak, level, SoldierLook.drawing(state), body,
                line = state.says(title, streak, training.setsDone, training.setsPlanned),
                calm = state == HomeState.REST_PLANNED || state == HomeState.REST_BAD_DAY || state == HomeState.WEEK_OFF, today = today,
            )
        }
        item {
            Row(
                Modifier.fillMaxWidth().background(RageColors.MaroonDeep).padding(horizontal = 20.dp, vertical = 14.dp).tourTarget("panel"),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                CalorieRing(kcal, energy?.target, 116.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    energy?.let { PanelRow("You burn (TDEE)", countUp(it.burned).grouped()) }
                    PanelRow("Training load", "${(load?.ratio ?: 0.0).oneDecimal()}x")
                    LoadBar(load?.ratio ?: 0.0)
                    Text(state.note(load), style = RageType.BodyS, color = RageColors.Bone)
                }
            }
        }
        if (energy == null) {
            item { TextLink("Add your height and weight for a calorie target", onOpenBody, gutter.fillMaxWidth().padding(top = 4.dp)) }
        }
        item {
            val left = training.next != null
            when (state) {
                HomeState.NEW, HomeState.FREE -> RageButton("START TRAINING", onTrain, gutter.padding(top = 14.dp), iconRes = null)
                HomeState.READY -> RageButton("START ${title.uppercase()}", onTrain, gutter.padding(top = 14.dp), iconRes = null)
                HomeState.TRAINING -> RageButton(
                    if (left) "CONTINUE, SET ${training.setsDone + 1} OF ${training.setsPlanned}" else "FINISH ${title.uppercase()}",
                    if (left) onTrain else onFinish, gutter.padding(top = 14.dp), iconRes = null,
                )
                HomeState.DONE -> RageButton("SEE YOUR PROGRESS", onOpenProgress, gutter.padding(top = 14.dp), iconRes = null)
                HomeState.REST_PLANNED, HomeState.REST_BAD_DAY -> RageButton("LOG FOOD OR WEIGHT", onLogOther, gutter.padding(top = 14.dp), iconRes = null)
                HomeState.WEEK_OFF -> RageButton("DO ONE SET", onTrain, gutter.padding(top = 14.dp), iconRes = null)
            }
        }
        item {
            Column(gutter.padding(top = 14.dp)) {
                val monday = Streak.monday(today)
                val done = loads.keys.count { it in monday..monday + 6 }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("This week", style = RageType.H1, color = RageColors.Bone, modifier = Modifier.weight(1f))
                    val goal = split?.daysPerWeek ?: profile?.weeklySessions ?: 4
                    Text(if (done > goal) "$done days, goal was $goal" else "$done of $goal days", style = RageType.BodyM, color = RageColors.Bone)
                }
                Row(Modifier.padding(top = 6.dp)) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, label ->
                        val d = monday + i
                        // a rest day that is still coming shows its shield already, only darker
                        val coming = d > today && split != null && split?.on(d) == null
                        WeekDay(label, trained = d in loads, shield = if (d in shields) true else if (coming) false else null, isToday = d == today, Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            Box(gutter.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                when (state) {
                    HomeState.READY, HomeState.FREE -> TextLink("Having a bad day?", onBadDay)
                    HomeState.TRAINING, HomeState.DONE -> TextLink("Log something else", onLogOther)
                    HomeState.REST_PLANNED, HomeState.REST_BAD_DAY -> TextLink("Train anyway", onOpenTrain)
                    HomeState.NEW, HomeState.WEEK_OFF -> {}
                }
            }
        }
        // he just told you to rest, so the coach doesn't send you to train
        if (state != HomeState.REST_BAD_DAY) advice?.firstOrNull()?.let { a -> item { CoachStrip(a, { onCoach(a) }) } }
    }
}

@Composable
private fun PanelRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = RageType.BodyM, color = RageColors.Bone, modifier = Modifier.weight(1f))
        Text(value, style = RageType.NumberM.copy(fontSize = 18.sp), color = RageColors.Bone)
    }
}

/**
 * The streak on the left, the soldier on the right with his feet on the ground.
 * What he says goes above his crest, never over him. [drawing] null shows your own body.
 */
@Composable
private fun HomeScene(streak: Int, level: Xp.Level, drawing: Int?, body: BodyScores?, line: String, calm: Boolean, today: Long) {
    Scene(if (calm) Backdrop.Quarters else Backdrop.Battle, 372.dp) {
        SceneTitle("RAGE", LocalDate.ofEpochDay(today).format(LongDate))
        StreakNumber(streak)
        LevelBar(level, Modifier.align(Alignment.TopEnd).padding(end = 20.dp, top = 12.dp))
        val spot = Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = (-6).dp)
        if (drawing != null) SoldierPose(drawing, SOLDIER, spot) else if (body != null) HelmSoldierView(body, spot.height(SOLDIER))
        SpeechBubble(line, Modifier.align(Alignment.TopEnd).padding(end = 20.dp, top = 58.dp))
    }
}

private val SOLDIER = 262.dp

@Composable
private fun BoxScope.StreakNumber(streak: Int) {
    val shown = countUp(streak, 700)
    // two and three digits shrink so they never run into the soldier
    val size = when ("$streak".length) { 1 -> 148.dp; 2 -> 124.dp; else -> 84.dp }
    Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 60.dp).tourTarget("hero")) {
        Text(
            "$shown",
            style = with(LocalDensity.current) { RageType.Streak.copy(fontSize = size.toSp(), lineHeight = (size * 1.05f).toSp()) },
            color = if (streak == 0) RageColors.Bone else RageColors.Gold,
            maxLines = 1,
            modifier = Modifier.offset(y = size * 0.2f), // this font leaves room under its digits
        )
        Text("trained days\nin a row", style = RageType.H1.copy(lineHeight = 26.sp), color = RageColors.Bone)
    }
}

@Composable
private fun LevelBar(level: Xp.Level, modifier: Modifier) {
    Column(modifier.width(156.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Level ${level.level}", style = RageType.CardTitle, color = RageColors.Bone, modifier = Modifier.weight(1f), maxLines = 1)
            Text("${level.into} / ${level.needed} XP", style = RageType.BodyS, color = RageColors.Bone, maxLines = 1)
        }
        val fraction = countUp(level.fraction.toDouble(), 700).toFloat()
        Box(Modifier.fillMaxWidth().height(10.dp).background(RageColors.Void, CircleShape)) {
            if (fraction > 0.04f) Box(Modifier.fillMaxWidth(fraction).height(10.dp).background(RageColors.Bone, CircleShape))
        }
    }
}

/** A flame for a trained day, a shield for rest that counts, an empty flame for the rest. */
@Composable
private fun WeekDay(label: String, trained: Boolean, shield: Boolean?, isToday: Boolean, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isToday) RageColors.Ember else RageColors.Void)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            when {
                trained -> LottieIcon(RageIcon.Flame, "Trained", RageColors.Rage, size = 32.dp, plays = 1)
                shield != null -> Shield(
                    26.dp, if (shield) RageColors.Bone else RageColors.Ash, if (shield) RageColors.Maroon else null,
                    description = if (shield) "Rest, streak safe" else "Rest day coming",
                )
                else -> LottieIcon(RageIcon.Flame, null, RageColors.Scar, size = 32.dp)
            }
        }
        Text(label, style = RageType.Nav, color = if (isToday || trained || shield == true) RageColors.Bone else RageColors.Ash)
    }
}
