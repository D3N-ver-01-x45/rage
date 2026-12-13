package com.d3nver.rage.ui.screens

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.R
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.BrushHeader
import com.d3nver.rage.ui.components.HeatLegend
import com.d3nver.rage.ui.components.Heatmap
import com.d3nver.rage.ui.components.LongDate
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageCard
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.StatTile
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
fun HomeScreen(vm: MainViewModel, onLock: () -> Unit, onLogWorkout: () -> Unit, onOpenBody: () -> Unit) {
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val kcal by vm.todayKcal.collectAsStateWithLifecycle()

    val today = remember { LocalDate.now() }
    val todayEpoch = today.toEpochDay()

    val intensityByDay = remember(workouts) {
        workouts.groupBy { it.day }.mapValues { (_, list) -> list.maxOf { it.intensity } }
    }
    val prIds = remember(lifts) { Calc.prSetIds(lifts) }
    val prSets = remember(lifts, prIds) { lifts.filter { it.id in prIds } }
    val prDays = remember(prSets) { prSets.map { it.day }.toSet() }
    val heat = remember(intensityByDay, prDays) { Calc.heatmap(today, 20, intensityByDay, prDays) }
    val streak = Calc.currentStreak(intensityByDay.keys, todayEpoch)
    val best = Calc.bestStreak(intensityByDay.keys)

    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
    val sessionsThisWeek = workouts.count { it.day in monday..todayEpoch }
    val monthStart = today.withDayOfMonth(1).toEpochDay()
    val prsThisMonth = prSets.count { it.day >= monthStart }
    val month = today.month.getDisplayName(TextStyle.SHORT, Locale.US).uppercase()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { BrushHeader("RAGE", "SELF TRACKER  ·  ${today.format(LongDate).uppercase()}", onLock) }
        item { StreakCard(streak, best) }
        item {
            RageCard {
                SectionTitle("Training", trailing = "LAST 20 WEEKS")
                Heatmap(heat)
                HeatLegend()
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("$sessionsThisWeek/${profile?.weeklySessions ?: 4}", "SESSIONS")
                StatTile(kcal.grouped(), "KCAL TODAY")
                StatTile("$prsThisMonth", "PRS · $month", valueColor = RageColors.Gold)
            }
        }
        item {
            val latest = weights.lastOrNull()
            Row(
                Modifier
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
                    Text(latest.kg.oneDecimal(), style = RageType.NumberM, color = RageColors.Bone)
                    Text(" kg", style = RageType.BodyS, color = RageColors.Ash)
                }
                Icon(painterResource(R.drawable.ic_chevron_right), null, tint = RageColors.Ash)
            }
        }
        item { RageButton("LOG WORKOUT", onLogWorkout) }
    }
}

@Composable
private fun StreakCard(streak: Int, best: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(listOf(RageColors.MaroonDeep, RageColors.Coal)))
            .border(1.dp, RageColors.Scar, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_flame), null, tint = RageColors.Gold, modifier = Modifier.size(36.dp))
        Column(Modifier.padding(start = 14.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$streak", style = RageType.Streak, color = RageColors.Gold)
                Text(
                    if (streak == 1) " DAY STREAK" else " DAY STREAK",
                    style = RageType.H1, color = RageColors.Bone,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            Text(
                if (streak == 0) "Log a session today to start the chain."
                else "Best ever: $best days. Don't break the chain.",
                style = RageType.BodyS, color = RageColors.Ash,
            )
        }
    }
}
