package com.d3nver.rage.ui.screens

import com.d3nver.rage.ui.components.staggerIn
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.SwipeToDelete
import com.d3nver.rage.ui.components.countUp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.ui.components.ConfirmDeleteDialog
import com.d3nver.rage.ui.components.LogRow
import com.d3nver.rage.ui.components.LogSheet
import com.d3nver.rage.ui.components.EmptyNote
import com.d3nver.rage.ui.components.RageButton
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

@Composable
fun BodyScreen(
    vm: MainViewModel,
    header: @Composable () -> Unit,
    onDetails: () -> Unit,
    openLog: Boolean = false,
    onLogOpened: () -> Unit = {},
) {
    val weights by vm.weights.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val energy by vm.energy.collectAsStateWithLifecycle()
    var showLog by rememberSaveable { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<BodyWeight?>(null) }
    val undo = LocalUndo.current
    LaunchedEffect(openLog) { if (openLog) { showLog = true; onLogOpened() } }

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
                SectionTitle("My details")
                val p = profile
                if (p == null) Text("Answer a few questions and Rage works out how much you can eat.", style = RageType.BodyM, color = RageColors.Bone)
                else {
                    Detail("You", "${Calc.Sex.valueOf(p.sex).label}, ${p.age} years, ${p.heightCm.oneDecimal().removeSuffix(".0")} cm")
                    Detail("Activity", Calc.ActivityLevel.valueOf(p.activity).label)
                    Detail("Goal", Calc.Goal.valueOf(p.goal).label)
                    energy?.let {
                        Detail("You burn", "${it.burned.grouped()} kcal a day")
                        Detail("Eat about", "${it.target.grouped()} kcal a day")
                    }
                }
                RageButton(if (p == null) "ANSWER THE QUESTIONS" else "CHANGE MY DETAILS", onDetails, iconRes = null)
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
        var kg by rememberSaveable { mutableStateOf(latest?.kg?.oneDecimal() ?: "") }
        var day by rememberSaveable { mutableStateOf(LocalDate.now()) }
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

@Composable
private fun Detail(label: String, value: String) {
    Row {
        Text(label, style = RageType.BodyM, color = RageColors.Ash, modifier = Modifier.width(96.dp))
        Text(value, style = RageType.BodyM, color = RageColors.Bone, modifier = Modifier.weight(1f))
    }
}
