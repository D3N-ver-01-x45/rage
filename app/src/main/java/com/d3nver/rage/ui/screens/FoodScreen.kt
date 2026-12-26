package com.d3nver.rage.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.data.FoodEntry
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.ConfirmDeleteDialog
import com.d3nver.rage.ui.components.DayStepper
import com.d3nver.rage.ui.components.EmptyNote
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.LogRow
import com.d3nver.rage.ui.components.LogSheet
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.RageTextField
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.SwipeToDelete
import com.d3nver.rage.ui.components.countUp
import com.d3nver.rage.ui.components.grouped
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import kotlin.math.roundToInt

@Composable
fun FoodScreen(
    vm: MainViewModel,
    onOpenBody: () -> Unit,
    header: @Composable () -> Unit,
    openLog: Boolean = false,
    onLogOpened: () -> Unit = {},
) {
    val day by vm.foodDay.collectAsStateWithLifecycle()
    val entries by vm.foodEntries.collectAsStateWithLifecycle()
    val target by vm.kcalTarget.collectAsStateWithLifecycle()
    val energy by vm.energy.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val recent by vm.recentFoods.collectAsStateWithLifecycle()
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<FoodEntry?>(null) }
    val undo = LocalUndo.current
    LaunchedEffect(openLog) { if (openLog) { showAdd = true; onLogOpened() } }

    val eaten = entries.sumOf { it.kcal }
    val protein = entries.sumOf { it.proteinG ?: 0 }
    val proteinGoal = weights.lastOrNull()?.let { (it.kg * PROTEIN_PER_KG).roundToInt() }
    val gutter = Modifier.padding(horizontal = 16.dp)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            header()
        }
        energy?.let { e ->
            item {
                Row(gutter.padding(top = 14.dp)) {
                    listOf(
                        Triple(e.resting, "Resting", RageColors.Bone),
                        Triple(e.burned, "You burn (TDEE)", RageColors.Bone),
                        Triple(e.target, "Your target", RageColors.Amber),
                    ).forEach { (n, label, color) ->
                        Column(Modifier.weight(1f)) {
                            Text(countUp(n).grouped(), style = RageType.NumberM.copy(fontSize = 24.sp), color = color)
                            Text(label, style = RageType.BodyS, color = RageColors.Bone, maxLines = 1)
                        }
                    }
                }
            }
        }
        item {
            Column(
                gutter.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(RageColors.MaroonDeep).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Meter("${eaten.grouped()} kcal eaten", target?.let { left(it - eaten, "") }, target?.let { eaten.toFloat() / it })
                Meter("${protein.grouped()} g protein", proteinGoal?.let { left(it - protein, " g") }, proteinGoal?.let { protein.toFloat() / it })
            }
        }
        item { RageButton("ADD FOOD", { showAdd = true }, gutter.padding(top = 16.dp)) }
        if (target == null) {
            item {
                Column(gutter.padding(top = 12.dp)) {
                    Text(
                        "Set your profile and log your weight to get a daily target (Mifflin-St Jeor).",
                        style = RageType.BodyS, color = RageColors.Ash,
                    )
                    TextButton(onClick = onOpenBody) { Text("Set up profile", style = RageType.Label, color = RageColors.Neon) }
                }
            }
        }
        if (recent.isNotEmpty()) {
            item {
                Text("Quick add", style = RageType.Label, color = RageColors.Bone, modifier = gutter.padding(top = 20.dp, bottom = 8.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    recent.forEach { q ->
                        RageChip("${q.name}, ${q.kcal.grouped()}", false) { vm.addFood(q.name, q.kcal, q.proteinG) }
                    }
                }
            }
        }
        item {
            Row(gutter.padding(top = 16.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Eaten", Modifier.weight(1f))
                DayStepper(day, vm::setFoodDay)
            }
        }
        if (entries.isEmpty()) item { EmptyNote("Nothing logged for this day.") }
        items(entries, key = { it.id }) { f ->
            SwipeToDelete(
                onDelete = { vm.deleteFood(f); undo("${f.name} deleted") { vm.restoreFood(f) } },
                modifier = Modifier.animateItem(),
            ) { LogRow(f.name, f.proteinG?.let { "$it g protein" }, f.kcal.grouped(), "kcal") { toDelete = f } }
        }
    }

    if (showAdd) AddFoodDialog({ showAdd = false }) { n, k, p -> vm.addFood(n, k, p) }
    toDelete?.let { f -> ConfirmDeleteDialog("${f.name}, ${f.kcal} kcal", { toDelete = null }) { vm.deleteFood(f) } }
}

/** The same protein goal the coach uses, see Science. */
private const val PROTEIN_PER_KG = 1.6

private fun left(n: Int, unit: String) = if (n >= 0) "${n.grouped()}$unit left" else "${(-n).grouped()}$unit over"

/** What you ate, what is left, and a bar for it. Without a goal there is no bar. */
@Composable
private fun Meter(value: String, left: String?, fraction: Float?) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, style = RageType.CardTitle, color = RageColors.Bone, modifier = Modifier.weight(1f))
            if (left != null) Text(left, style = RageType.BodyM, color = RageColors.Bone)
        }
        if (fraction != null) {
            val shown = countUp(fraction.coerceIn(0f, 1f).toDouble()).toFloat()
            Box(Modifier.fillMaxWidth().height(14.dp).background(RageColors.Void, CircleShape)) {
                if (shown > 0.02f) Box(Modifier.fillMaxWidth(shown).height(14.dp).background(if (fraction > 1.05f) RageColors.Neon else RageColors.Amber, CircleShape))
            }
        }
    }
}

@Composable
private fun AddFoodDialog(onDismiss: () -> Unit, onSave: (String, Int, Int?) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var kcal by rememberSaveable { mutableStateOf("") }
    var protein by rememberSaveable { mutableStateOf("") }
    val k = kcal.trim().toIntOrNull()
    val p = protein.trim().toIntOrNull()
    val valid = name.isNotBlank() && k != null && k in 0..20000 && (protein.isBlank() || p != null)
    LogSheet(
        title = "Log food",
        mood = Mood.EAT,
        line = "What did you eat, soldier?",
        onDismiss = onDismiss,
        canSave = valid,
        onSave = { onSave(name, k!!, p); onDismiss() },
    ) {
        RageTextField(name, { name = it }, "Food")
        RageTextField(kcal, { kcal = it }, "Calories", numeric = true, suffix = "kcal")
        RageTextField(protein, { protein = it }, "Protein (optional)", numeric = true, suffix = "g")
    }
}
