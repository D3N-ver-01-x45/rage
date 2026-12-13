package com.d3nver.rage.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.d3nver.rage.data.Workout
import com.d3nver.rage.ui.components.DayStepper
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.RageDialog
import com.d3nver.rage.ui.components.RageTextField
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate

val WorkoutTypes = listOf("Strength", "Run", "Ride", "Swim", "HIIT", "Mobility", "Other")
val Intensities = listOf("Easy", "Moderate", "Hard", "Beast")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutDialog(onDismiss: () -> Unit, onSave: (Workout) -> Unit) {
    var day by remember { mutableStateOf(LocalDate.now()) }
    var type by remember { mutableStateOf(WorkoutTypes.first()) }
    var minutes by remember { mutableStateOf("60") }
    var intensity by remember { mutableIntStateOf(3) }
    var notes by remember { mutableStateOf("") }
    val mins = minutes.trim().toIntOrNull()

    RageDialog(
        title = "Log workout",
        onDismiss = onDismiss,
        confirmText = "SAVE",
        confirmEnabled = mins != null && mins in 1..1440,
        onConfirm = {
            onSave(Workout(day = day.toEpochDay(), type = type, minutes = mins!!, intensity = intensity, notes = notes.trim()))
            onDismiss()
        },
    ) {
        DayStepper(day, { day = it })
        Text("TYPE", style = RageType.LabelCaps, color = RageColors.Ash)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WorkoutTypes.forEach { t -> RageChip(t, t == type) { type = t } }
        }
        RageTextField(minutes, { minutes = it }, "Duration", numeric = true, suffix = "min")
        Text("INTENSITY", style = RageType.LabelCaps, color = RageColors.Ash)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Intensities.forEachIndexed { i, label -> RageChip(label, intensity == i + 1) { intensity = i + 1 } }
        }
        RageTextField(notes, { notes = it }, "Notes (optional)")
    }
}
