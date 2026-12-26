package com.d3nver.rage.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.data.FoodEntry
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.CalorieRing
import com.d3nver.rage.ui.components.ConfirmDeleteDialog
import com.d3nver.rage.ui.components.DayStepper
import com.d3nver.rage.ui.components.EmptyNote
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.LogRow
import com.d3nver.rage.ui.components.LogSheet
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.RageTextField
import com.d3nver.rage.ui.components.Scene
import com.d3nver.rage.ui.components.SceneTitle
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.SwipeToDelete
import com.d3nver.rage.ui.components.cheering
import com.d3nver.rage.ui.components.grouped
import com.d3nver.rage.ui.lottie.Mascot
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

@Composable
fun FoodScreen(
    vm: MainViewModel,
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
    var logged by remember { mutableIntStateOf(0) }
    val undo = LocalUndo.current
    LaunchedEffect(openLog) { if (openLog) { showAdd = true; onLogOpened() } }

    val eaten = entries.sumOf { it.kcal }
    val protein = entries.sumOf { it.proteinG ?: 0 }
    val over = target?.let { eaten > it } == true
    val mood = when {
        cheering(logged) -> Mood.EAT
        entries.isEmpty() -> Mood.IDLE
        over -> Mood.REST
        else -> Mood.EAT
    }
    val gutter = Modifier.padding(horizontal = 16.dp)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Scene(Backdrop.Mess, 420.dp) {
                SceneTitle("FUEL", "Food log and daily target")
                DayStepper(day, vm::setFoodDay, Modifier.align(Alignment.TopEnd).offset(y = 4.dp))
                CalorieRing(eaten, target, 296.dp, Modifier.align(Alignment.TopCenter).offset(y = 78.dp)) {
                    Mascot(mood, 186.dp, Modifier.align(Alignment.TopCenter).offset(y = 18.dp))
                }
                Row(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val left = target?.let { it - eaten }
                    Text(
                        when {
                            left == null -> "No daily target yet"
                            left >= 0 -> "${left.grouped()} kcal left"
                            else -> "${(-left).grouped()} kcal over"
                        },
                        style = RageType.Label, color = RageColors.Bone,
                    )
                    Text("${protein.grouped()} g protein", style = RageType.Label, color = RageColors.Bone)
                }
            }
        }
        item { RageButton("LOG FOOD", { showAdd = true }, gutter.padding(top = 16.dp)) }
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
                        RageChip("${q.name}, ${q.kcal.grouped()}", false) { vm.addFood(q.name, q.kcal, q.proteinG); logged++ }
                    }
                }
            }
        }
        item {
            SectionTitle(
                "Eaten", gutter.padding(top = 24.dp, bottom = 4.dp),
                trailing = "${entries.size} ${if (entries.size == 1) "item" else "items"}",
            )
        }
        if (entries.isEmpty()) item { EmptyNote("Nothing logged for this day.") }
        items(entries, key = { it.id }) { f ->
            SwipeToDelete(
                onDelete = { vm.deleteFood(f); undo("${f.name} deleted") { vm.restoreFood(f) } },
                modifier = Modifier.animateItem(),
            ) { LogRow(f.name, f.proteinG?.let { "$it g protein" }, f.kcal.grouped(), "kcal") { toDelete = f } }
        }
    }

    if (showAdd) AddFoodDialog({ showAdd = false }) { n, k, p -> vm.addFood(n, k, p); logged++ }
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
