package com.d3nver.rage.ui.screens

import com.d3nver.rage.ui.components.staggerIn
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.fillMaxWidth
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.SwipeToDelete
import com.d3nver.rage.ui.components.countUp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.data.BodyWeight
import com.d3nver.rage.data.Profile
import com.d3nver.rage.domain.BodyType
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.ui.components.ConfirmDeleteDialog
import com.d3nver.rage.ui.components.LogRow
import com.d3nver.rage.ui.components.LogSheet
import com.d3nver.rage.ui.components.EmptyNote
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.RageTextField
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.ShortDate
import com.d3nver.rage.ui.components.TrendChart
import com.d3nver.rage.ui.components.grouped
import com.d3nver.rage.ui.components.oneDecimal
import com.d3nver.rage.ui.components.toNumberOrNull
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyScreen(
    vm: MainViewModel,
    header: @Composable () -> Unit,
    onReplayTour: () -> Unit = {},
    openLog: Boolean = false,
    onLogOpened: () -> Unit = {},
) {
    val weights by vm.weights.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val pick by vm.soldierPick.collectAsStateWithLifecycle()
    val target by vm.kcalTarget.collectAsStateWithLifecycle()
    var showLog by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<BodyWeight?>(null) }
    val undo = LocalUndo.current
    LaunchedEffect(openLog) { if (openLog) { showLog = true; onLogOpened() } }

    // profile form state, filled from the saved profile once it loads
    var sex by rememberSaveable { mutableStateOf(Calc.Sex.MALE) }
    var age by rememberSaveable { mutableStateOf("") }
    var height by rememberSaveable { mutableStateOf("") }
    var activity by rememberSaveable { mutableStateOf(Calc.ActivityLevel.MODERATE) }
    var goal by rememberSaveable { mutableStateOf(Calc.Goal.MAINTAIN) }
    var weekly by rememberSaveable { mutableStateOf("4") }
    var saved by remember { mutableStateOf(false) }
    LaunchedEffect(profile) {
        profile?.let { p ->
            sex = Calc.Sex.valueOf(p.sex)
            age = p.age.toString()
            height = p.heightCm.oneDecimal().removeSuffix(".0")
            activity = Calc.ActivityLevel.valueOf(p.activity)
            goal = Calc.Goal.valueOf(p.goal)
            weekly = p.weeklySessions.toString()
        }
    }
    val ageN = age.trim().toIntOrNull()
    val heightN = height.toNumberOrNull()
    val weeklyN = weekly.trim().toIntOrNull()
    val formValid = ageN != null && ageN in 13..100 && heightN != null && heightN in 100.0..250.0 &&
        weeklyN != null && weeklyN in 1..14

    val points = remember(weights) {
        weights.groupBy { it.day }.map { (d, list) -> d to list.last().kg }.sortedBy { it.first }
    }
    val latest = weights.lastOrNull()
    val monthAgo = points.lastOrNull { it.first <= LocalDate.now().toEpochDay() - 30 }?.second

    val gutter = Modifier.padding(horizontal = 16.dp)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            header()
        }
        item {
                Column(gutter.padding(top = 12.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            latest?.let { countUp(it.kg).oneDecimal() } ?: "0",
                            style = RageType.Streak.copy(fontSize = 64.sp, lineHeight = 72.sp), color = RageColors.Bone,
                        )
                        Text(" kg", style = RageType.SceneH, color = RageColors.Bone, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    Text(
                        when {
                            latest == null -> "No weigh-in yet"
                            monthAgo == null -> "Latest weigh-in"
                            else -> {
                                val diff = latest.kg - monthAgo
                                "${if (diff >= 0) "▲" else "▼"} ${kotlin.math.abs(diff).oneDecimal()} kg in 30 days"
                            }
                        },
                        style = RageType.Label, color = RageColors.Bone,
                    )
                }
        }
        item { RageButton("LOG WEIGHT", { showLog = true }, gutter.padding(top = 4.dp)) }
        item {
            Column(gutter.padding(top = 24.dp).staggerIn(0), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("Body weight")
                TrendChart(points)
            }
        }
        item {
            Column(gutter.padding(top = 28.dp).staggerIn(1), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("Profile", trailing = target?.let { "${it.grouped()} kcal a day" })
                Text("Used only on this phone to work out your calorie target.", style = RageType.BodyS, color = RageColors.Ash)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Calc.Sex.entries.forEach { s -> RageChip(s.label, s == sex) { sex = s; saved = false } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RageTextField(age, { age = it; saved = false }, "Age", Modifier.weight(1f), numeric = true)
                    RageTextField(height, { height = it; saved = false }, "Height", Modifier.weight(1f), numeric = true, suffix = "cm")
                }
                Text("Activity", style = RageType.Label, color = RageColors.Bone)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Calc.ActivityLevel.entries.forEach { a -> RageChip(a.label, a == activity) { activity = a; saved = false } }
                }
                Text("Goal", style = RageType.Label, color = RageColors.Bone)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Calc.Goal.entries.forEach { g -> RageChip(g.label, g == goal) { goal = g; saved = false } }
                }
                RageTextField(weekly, { weekly = it; saved = false }, "Weekly sessions goal", numeric = true)
                RageButton(if (saved) "SAVED" else "SAVE PROFILE", enabled = formValid, iconRes = null, onClick = {
                    vm.saveProfile(
                        Profile(
                            sex = sex.name, age = ageN!!, heightCm = heightN!!,
                            activity = activity.name, goal = goal.name, weeklySessions = weeklyN!!,
                        )
                    )
                    saved = true
                })
            }
        }
        item {
            Column(gutter.padding(top = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("Your soldier")
                Text("Pick the body you started from. From there he changes with what you log.", style = RageType.BodyS, color = RageColors.Ash)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BodyType.entries.forEach { t ->
                        RageChip(t.label, pick.soldier?.bodyType == t.name) { vm.pickBody(t, heightN ?: profile?.heightCm, null) }
                    }
                }
            }
        }
        item {
            TextButton(onClick = onReplayTour, modifier = Modifier.fillMaxWidth()) {
                Text("Replay the quick tour", color = RageColors.Ash)
            }
        }
        item { SectionTitle("Weigh-ins", gutter.padding(top = 8.dp, bottom = 4.dp)) }
        if (weights.isEmpty()) item { EmptyNote("No weigh-ins yet.") }
        items(weights.asReversed(), key = { it.id }) { w ->
            SwipeToDelete(
                onDelete = { vm.deleteWeight(w); undo("Weigh-in deleted") { vm.addWeight(w) } },
                modifier = Modifier.animateItem(),
            ) { LogRow(LocalDate.ofEpochDay(w.day).format(ShortDate), null, w.kg.oneDecimal(), "kg") { toDelete = w } }
        }
    }

    if (showLog) {
        var kg by remember { mutableStateOf(latest?.kg?.oneDecimal() ?: "") }
        var day by remember { mutableStateOf(LocalDate.now()) }
        val v = kg.toNumberOrNull()
        LogSheet(
            title = "Log weight",
            mood = Mood.IDLE,
            line = "Just a number. Log it and move on.",
            day = day,
            onDay = { day = it },
            onDismiss = { showLog = false },
            canSave = v != null && v in 25.0..350.0,
            onSave = { vm.addWeight(BodyWeight(day = day.toEpochDay(), kg = v!!)); showLog = false },
        ) {
            RageTextField(kg, { kg = it }, "Weight", numeric = true, suffix = "kg")
        }
    }
    toDelete?.let { w -> ConfirmDeleteDialog("${w.kg.oneDecimal()} kg on ${LocalDate.ofEpochDay(w.day).format(ShortDate)}", { toDelete = null }) { vm.deleteWeight(w) } }
}
