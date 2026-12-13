package com.d3nver.rage.ui.screens

import androidx.compose.runtime.LaunchedEffect
import com.d3nver.rage.ui.components.staggerIn
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.SwipeToDelete
import com.d3nver.rage.ui.components.GoldBurst
import com.d3nver.rage.ui.components.countUp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.data.LiftSet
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
import com.d3nver.rage.ui.components.oneDecimal
import com.d3nver.rage.ui.components.toNumberOrNull
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate

val DefaultLifts = listOf("Squat", "Bench", "Deadlift", "OHP")

@Composable
fun PrScreen(vm: MainViewModel, onLock: () -> Unit, openLog: Boolean = false, onLogOpened: () -> Unit = {}) {
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(DefaultLifts.first()) }
    var showLog by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<LiftSet?>(null) }
    var burst by remember { mutableIntStateOf(0) }
    val undo = LocalUndo.current
    LaunchedEffect(openLog) { if (openLog) { showLog = true; onLogOpened() } }
    val haptics = LocalHapticFeedback.current

    val options = remember(lifts) {
        (DefaultLifts + lifts.map { it.lift }).distinctBy { it.lowercase() }
    }
    val prIds = remember(lifts) { Calc.prSetIds(lifts) }
    val ofLift = remember(lifts, selected) { lifts.filter { it.lift.equals(selected, ignoreCase = true) } }
    // best estimated 1RM per day for the chart
    val points = remember(ofLift) {
        ofLift.groupBy { it.day }.map { (d, s) -> d to s.maxOf(Calc::e1rm) }.sortedBy { it.first }
    }
    val best = points.maxOfOrNull { it.second }
    val today = LocalDate.now().toEpochDay()
    val bestEightWeeksAgo = points.filter { it.first <= today - 56 }.maxOfOrNull { it.second }
    val gain = if (best != null && bestEightWeeksAgo != null) best - bestEightWeeksAgo else null
    val recent = remember(lifts) { lifts.asReversed().take(12) }

    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { BrushHeader("RECORDS", "PERSONAL BESTS  ·  EST. 1RM", onLock, seed = 23) }
        item {
            Row(Modifier.staggerIn(0).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { RageChip(it, it.equals(selected, ignoreCase = true)) { selected = it } }
            }
        }
        item {
            RageCard(Modifier.staggerIn(1)) {
                Text("${selected.uppercase()} · EST. 1RM", style = RageType.LabelCaps, color = RageColors.Ash)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(best?.let { countUp(it).oneDecimal() } ?: "—", style = RageType.NumberXL, color = RageColors.Gold)
                    Text("kg", style = RageType.CardTitle.copy(fontSize = RageType.BodyM.fontSize), color = RageColors.Ash)
                    if (gain != null && gain > 0) {
                        Text("▲ ${gain.oneDecimal()} kg / 8 wk", style = RageType.BodyS, color = RageColors.Rage)
                    }
                }
                TrendChart(points)
            }
        }
        item { SectionTitle("Recent") }
        if (recent.isEmpty()) item { EmptyNote("No lifts yet. Log a heavy set to start your records.") }
        items(recent, key = { it.id }) { s ->
            SwipeToDelete(
                onDelete = { vm.deleteLift(s); undo("${s.lift} set deleted") { vm.addLift(s) } },
                modifier = Modifier.animateItem(),
            ) { DataRow(
                title = s.lift,
                subtitle = "${s.weightKg.oneDecimal()} kg × ${s.reps}  ·  ${LocalDate.ofEpochDay(s.day).format(ShortDate)}",
                value = Calc.e1rm(s).oneDecimal(),
                unit = "e1RM kg",
                valueColor = RageColors.Gold,
                badge = if (s.id in prIds) "NEW PR" else null,
                onClick = { toDelete = s },
            ) }
        }
        item { RageButton("LOG A PR", { showLog = true }, Modifier.staggerIn(3)) }
    }
    GoldBurst(burst)
    }

    if (showLog) LogLiftDialog(options, selected, { showLog = false }) { set ->
        // is this better than every earlier set of the same lift?
        val previousBest = lifts.filter { it.lift.equals(set.lift, ignoreCase = true) }.maxOfOrNull(Calc::e1rm)
        vm.addLift(set)
        selected = set.lift
        if (previousBest == null || Calc.e1rm(set) > previousBest) {
            burst++
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    toDelete?.let { s ->
        ConfirmDeleteDialog("${s.lift} ${s.weightKg.oneDecimal()} kg × ${s.reps}", { toDelete = null }) { vm.deleteLift(s) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogLiftDialog(options: List<String>, initial: String, onDismiss: () -> Unit, onSave: (LiftSet) -> Unit) {
    var lift by remember { mutableStateOf(initial) }
    var custom by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var reps by remember { mutableStateOf("5") }
    var day by remember { mutableStateOf(LocalDate.now()) }
    val w = weight.toNumberOrNull()
    val r = reps.trim().toIntOrNull()
    val name = custom.trim().ifEmpty { lift }
    val valid = w != null && w > 0 && r != null && r in 1..30

    RageDialog(
        title = "Log a set",
        onDismiss = onDismiss,
        confirmText = "SAVE",
        confirmEnabled = valid,
        onConfirm = {
            onSave(LiftSet(day = day.toEpochDay(), lift = name, weightKg = w!!, reps = r!!))
            onDismiss()
        },
    ) {
        DayStepper(day, { day = it })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { o -> RageChip(o, custom.isBlank() && o == lift) { lift = o; custom = "" } }
        }
        RageTextField(custom, { custom = it }, "Other lift (optional)")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RageTextField(weight, { weight = it }, "Weight", Modifier.weight(1f), numeric = true, suffix = "kg")
            RageTextField(reps, { reps = it }, "Reps", Modifier.weight(1f), numeric = true)
        }
        if (valid) {
            Text(
                "Estimated 1RM: ${Calc.epley(w, r).oneDecimal()} kg",
                style = RageType.BodyS, color = RageColors.Gold,
            )
        }
    }
}
