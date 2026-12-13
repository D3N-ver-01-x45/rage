package com.d3nver.rage.ui.screens

import androidx.compose.runtime.LaunchedEffect
import com.d3nver.rage.ui.components.staggerIn
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.SwipeToDelete
import com.d3nver.rage.ui.components.CalorieRing
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.data.FoodEntry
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
import com.d3nver.rage.ui.components.grouped
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

@Composable
fun FoodScreen(
    vm: MainViewModel,
    onLock: () -> Unit,
    onOpenBody: () -> Unit,
    openLog: Boolean = false,
    onLogOpened: () -> Unit = {},
) {
    val day by vm.foodDay.collectAsStateWithLifecycle()
    val entries by vm.foodEntries.collectAsStateWithLifecycle()
    val target by vm.kcalTarget.collectAsStateWithLifecycle()
    val recent by vm.recentFoods.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<FoodEntry?>(null) }
    val undo = LocalUndo.current
    LaunchedEffect(openLog) { if (openLog) { showAdd = true; onLogOpened() } }

    val eaten = entries.sumOf { it.kcal }
    val protein = entries.sumOf { it.proteinG ?: 0 }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { BrushHeader("FUEL", "FOOD LOG  ·  DAILY TARGET", onLock, seed = 31) }
        item { DayStepper(day, vm::setFoodDay, Modifier.staggerIn(0)) }
        item {
            RageCard(Modifier.staggerIn(1)) {
                Text("CALORIES", style = RageType.LabelCaps, color = RageColors.Ash)
                CalorieRing(eaten, target, Modifier.align(Alignment.CenterHorizontally))
                val t = target
                if (t != null) {
                    val left = t - eaten
                    Text(
                        if (left >= 0) "${left.grouped()} kcal left" else "${(-left).grouped()} kcal over target",
                        style = RageType.BodyS,
                        color = if (left >= 0) RageColors.Ash else RageColors.Amber,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                } else {
                    Text(
                        "Set your profile and log your weight to get a daily target (Mifflin-St Jeor).",
                        style = RageType.BodyS, color = RageColors.Ash,
                    )
                    TextButton(onClick = onOpenBody) { Text("Set up profile", color = RageColors.Rage) }
                }
                if (protein > 0) Text("Protein: $protein g", style = RageType.BodyS, color = RageColors.Ash)
            }
        }
        if (recent.isNotEmpty()) {
            item {
                Text("QUICK ADD", style = RageType.LabelCaps, color = RageColors.Ash)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    recent.forEach { q -> RageChip("${q.name} · ${q.kcal}", false) { vm.addFood(q.name, q.kcal, q.proteinG) } }
                }
            }
        }
        item { RageButton("LOG FOOD", { showAdd = true }, Modifier.staggerIn(3)) }
        item { SectionTitle("Eaten", trailing = "${entries.size} ITEMS") }
        if (entries.isEmpty()) item { EmptyNote("Nothing logged for this day.") }
        items(entries, key = { it.id }) { f ->
            SwipeToDelete(
                onDelete = { vm.deleteFood(f); undo("${f.name} deleted") { vm.restoreFood(f) } },
                modifier = Modifier.animateItem(),
            ) { DataRow(
                title = f.name,
                subtitle = f.proteinG?.let { "$it g protein" } ?: "—",
                value = f.kcal.grouped(),
                unit = "KCAL",
                onClick = { toDelete = f },
            ) }
        }
    }

    if (showAdd) AddFoodDialog({ showAdd = false }) { n, k, p -> vm.addFood(n, k, p) }
    toDelete?.let { f -> ConfirmDeleteDialog("${f.name}, ${f.kcal} kcal", { toDelete = null }) { vm.deleteFood(f) } }
}

@Composable
private fun AddFoodDialog(onDismiss: () -> Unit, onSave: (String, Int, Int?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    val k = kcal.trim().toIntOrNull()
    val p = protein.trim().toIntOrNull()
    val valid = name.isNotBlank() && k != null && k in 0..20000 && (protein.isBlank() || p != null)
    RageDialog(
        title = "Log food",
        onDismiss = onDismiss,
        confirmText = "SAVE",
        confirmEnabled = valid,
        onConfirm = { onSave(name, k!!, p); onDismiss() },
    ) {
        RageTextField(name, { name = it }, "Food")
        RageTextField(kcal, { kcal = it }, "Calories", numeric = true, suffix = "kcal")
        RageTextField(protein, { protein = it }, "Protein (optional)", numeric = true, suffix = "g")
    }
}
