package com.d3nver.rage.ui.screens

import com.d3nver.rage.ui.components.staggerIn
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.SwipeToDelete
import com.d3nver.rage.ui.components.countUp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.data.Workout
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.BrushHeader
import com.d3nver.rage.ui.components.ConfirmDeleteDialog
import com.d3nver.rage.ui.components.DataRow
import com.d3nver.rage.ui.components.EmptyNote
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.ShortDate
import com.d3nver.rage.ui.components.StatTile
import com.d3nver.rage.ui.components.grouped
import com.d3nver.rage.ui.theme.RageColors
import java.time.LocalDate

@Composable
fun TrainScreen(vm: MainViewModel, onLock: () -> Unit, onLogWorkout: () -> Unit) {
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<Workout?>(null) }
    val undo = LocalUndo.current
    val today = remember { LocalDate.now().toEpochDay() }
    val last30 = workouts.filter { it.day > today - 30 }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { BrushHeader("TRAIN", "SESSIONS  ·  ${workouts.size} LOGGED", onLock, seed = 11) }
        item {
            Row(Modifier.staggerIn(0), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("${countUp(last30.size)}", "SESSIONS · 30D")
                StatTile(countUp(last30.sumOf { it.minutes }).grouped(), "MINUTES · 30D")
                StatTile("${countUp(last30.count { it.intensity == 4 })}", "BEAST DAYS", valueColor = RageColors.Rage)
            }
        }
        item { RageButton("LOG WORKOUT", onLogWorkout, Modifier.staggerIn(1)) }
        item { SectionTitle("History") }
        if (workouts.isEmpty()) item { EmptyNote("No sessions yet. Every chain starts with one.") }
        items(workouts, key = { it.id }) { w ->
            SwipeToDelete(
                onDelete = { vm.deleteWorkout(w); undo("${w.type} deleted") { vm.addWorkout(w) } },
                modifier = Modifier.animateItem(),
            ) { DataRow(
                title = w.type,
                subtitle = buildString {
                    append(Intensities[(w.intensity - 1).coerceIn(0, 3)])
                    append("  ·  ")
                    append(LocalDate.ofEpochDay(w.day).format(ShortDate))
                    if (w.notes.isNotBlank()) append("  ·  ").append(w.notes)
                },
                value = "${w.minutes}",
                unit = "MIN",
                valueColor = RageColors.Heat[w.intensity.coerceIn(1, 4)],
                onClick = { toDelete = w },
            ) }
        }
    }
    toDelete?.let { w ->
        ConfirmDeleteDialog("${w.type}, ${w.minutes} min on ${LocalDate.ofEpochDay(w.day).format(ShortDate)}", { toDelete = null }) {
            vm.deleteWorkout(w)
        }
    }
}
