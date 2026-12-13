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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.R
import com.d3nver.rage.data.BodyWeight
import com.d3nver.rage.data.Profile
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.BrushHeader
import com.d3nver.rage.ui.components.ConfirmDeleteDialog
import com.d3nver.rage.ui.components.DataRow
import com.d3nver.rage.ui.components.DayStepper
import com.d3nver.rage.ui.components.EmptyNote
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageCard
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.RageDialog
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
    onLock: () -> Unit,
    onBack: () -> Unit,
    onReplayTour: () -> Unit = {},
    openLog: Boolean = false,
    onLogOpened: () -> Unit = {},
) {
    val weights by vm.weights.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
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

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BrushHeader("BODY", "WEIGHT  ·  PROFILE", onLock, seed = 41, leading = {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_chevron_left), "Back", tint = RageColors.Bone)
                }
            })
        }
        item {
            RageCard(Modifier.staggerIn(0)) {
                Text("BODY WEIGHT", style = RageType.LabelCaps, color = RageColors.Ash)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(latest?.let { countUp(it.kg).oneDecimal() } ?: "—", style = RageType.NumberXL, color = RageColors.Bone)
                    Text("kg", style = RageType.BodyM, color = RageColors.Ash)
                    if (latest != null && monthAgo != null) {
                        val diff = latest.kg - monthAgo
                        Text(
                            "${if (diff >= 0) "▲" else "▼"} ${kotlin.math.abs(diff).oneDecimal()} kg / 30 d",
                            style = RageType.BodyS, color = RageColors.Ash,
                        )
                    }
                }
                TrendChart(points)
            }
        }
        item { RageButton("LOG WEIGHT", { showLog = true }, Modifier.staggerIn(1)) }
        item {
            RageCard(Modifier.staggerIn(2)) {
                SectionTitle("Profile", trailing = target?.let { "${it.grouped()} KCAL / DAY" })
                Text("Used only on this phone to work out your calorie target.", style = RageType.BodyS, color = RageColors.Ash)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Calc.Sex.entries.forEach { s -> RageChip(s.label, s == sex) { sex = s; saved = false } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RageTextField(age, { age = it; saved = false }, "Age", Modifier.weight(1f), numeric = true)
                    RageTextField(height, { height = it; saved = false }, "Height", Modifier.weight(1f), numeric = true, suffix = "cm")
                }
                Text("ACTIVITY", style = RageType.LabelCaps, color = RageColors.Ash)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Calc.ActivityLevel.entries.forEach { a -> RageChip(a.label, a == activity) { activity = a; saved = false } }
                }
                Text("GOAL", style = RageType.LabelCaps, color = RageColors.Ash)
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
            TextButton(onClick = onReplayTour, modifier = Modifier.fillMaxWidth()) {
                Text("Replay the quick tour", color = RageColors.Ash)
            }
        }
        item { SectionTitle("Weigh-ins") }
        if (weights.isEmpty()) item { EmptyNote("No weigh-ins yet.") }
        items(weights.asReversed(), key = { it.id }) { w ->
            SwipeToDelete(
                onDelete = { vm.deleteWeight(w); undo("Weigh-in deleted") { vm.addWeight(w) } },
                modifier = Modifier.animateItem(),
            ) { DataRow(
                title = LocalDate.ofEpochDay(w.day).format(ShortDate),
                subtitle = "Weigh-in",
                value = w.kg.oneDecimal(),
                unit = "KG",
                onClick = { toDelete = w },
            ) }
        }
    }

    if (showLog) {
        var kg by remember { mutableStateOf(latest?.kg?.oneDecimal() ?: "") }
        var day by remember { mutableStateOf(LocalDate.now()) }
        val v = kg.toNumberOrNull()
        RageDialog(
            title = "Log weight",
            onDismiss = { showLog = false },
            confirmText = "SAVE",
            confirmEnabled = v != null && v in 25.0..350.0,
            onConfirm = { vm.addWeight(BodyWeight(day = day.toEpochDay(), kg = v!!)); showLog = false },
        ) {
            DayStepper(day, { day = it })
            RageTextField(kg, { kg = it }, "Weight", numeric = true, suffix = "kg")
        }
    }
    toDelete?.let { w -> ConfirmDeleteDialog("${w.kg.oneDecimal()} kg on ${LocalDate.ofEpochDay(w.day).format(ShortDate)}", { toDelete = null }) { vm.deleteWeight(w) } }
}
