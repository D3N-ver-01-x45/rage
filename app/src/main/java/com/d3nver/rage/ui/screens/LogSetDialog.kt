package com.d3nver.rage.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.Exercises
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.domain.ExerciseDrawings
import com.d3nver.rage.ui.components.LogSheet
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.RageTextField
import com.d3nver.rage.ui.components.oneDecimal
import com.d3nver.rage.ui.components.toNumberOrNull
import com.d3nver.rage.ui.components.MuscleBadge
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate

/** The long form for a set: any exercise, any day. Today's list has the quick one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogSetDialog(
    options: List<String>,
    initial: String,
    bodyweightKeys: Set<String>,
    onDismiss: () -> Unit,
    onSave: (LiftSet) -> Unit,
) {
    var lift by rememberSaveable { mutableStateOf(initial) }
    var custom by rememberSaveable { mutableStateOf("") }
    var customBw by rememberSaveable { mutableStateOf(false) }
    var weight by rememberSaveable { mutableStateOf("") }
    var reps by rememberSaveable { mutableStateOf("") }
    var rir by rememberSaveable { mutableStateOf<Int?>(null) }
    var day by rememberSaveable { mutableStateOf(LocalDate.now()) }
    val name = custom.trim().ifEmpty { lift }
    val bodyweight = if (custom.isNotBlank()) customBw || Calc.liftKey(name) in bodyweightKeys else Calc.liftKey(name) in bodyweightKeys
    val w = weight.toNumberOrNull()
    val r = reps.trim().toIntOrNull()
    val valid = r != null && r in 1..500 && name.isNotBlank() &&
        if (bodyweight) (weight.isBlank() || (w != null && w >= 0)) else (w != null && w > 0 && r <= 30)

    LogSheet(
        title = "Log a set",
        mood = Mood.POINT,
        drawing = ExerciseDrawings.of(name), // he does the exercise you picked
        line = when {
            valid && !bodyweight && w != null -> {
                val set = LiftSet(day = 0, lift = name, weightKg = w, reps = r, rir = rir)
                val could = Calc.potential(set)
                "So you could lift about ${Calc.e1rm(set).oneDecimal()} kg once." +
                    if (could > Calc.e1rm(set)) " With $rir left, about ${could.oneDecimal()}." else ""
            }
            bodyweight -> "Tracked by reps. Beat your best set for a record."
            else -> "Chalk up. What did you lift?"
        },
        color = RageColors.Blood,
        day = day,
        onDay = { day = it },
        onDismiss = onDismiss,
        canSave = valid,
        onSave = {
            onSave(
                LiftSet(
                    day = day.toEpochDay(),
                    lift = name,
                    weightKg = w ?: 0.0,
                    reps = r ?: 1,
                    bodyweight = bodyweight,
                    rir = rir,
                )
            )
            onDismiss()
        },
    ) {
        Text("Exercise", style = RageType.Label, color = RageColors.Bone)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { o -> RageChip(Exercises.title(o), custom.isBlank() && o == lift) { lift = o; custom = "" } }
        }
        RageTextField(custom, { custom = it }, "Search or type another exercise")
        val found = Exercises.suggest(custom).filter { Calc.liftKey(it.name) != Calc.liftKey(custom) }
        if (found.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                found.forEach { e -> RageChip(Exercises.title(e.name), false) { custom = e.name; customBw = e.bodyweight } }
            }
        }
        AnimatedVisibility(
            visible = custom.isNotBlank() && Exercises.find(custom) == null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bodyweight (count reps, no kg)", style = RageType.BodyS, color = RageColors.Bone, modifier = Modifier.weight(1f))
                Switch(
                    checked = customBw,
                    onCheckedChange = { customBw = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = RageColors.Bone,
                        checkedTrackColor = RageColors.Blood,
                        uncheckedThumbColor = RageColors.Ash,
                        uncheckedTrackColor = RageColors.Ember,
                        uncheckedBorderColor = RageColors.Scar,
                    ),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RageTextField(reps, { reps = it }, "Reps", Modifier.weight(1f), numeric = true)
            RageTextField(
                weight, { weight = it },
                if (bodyweight) "Added kg (optional)" else "Weight",
                Modifier.weight(1f), numeric = true, suffix = "kg",
            )
        }
        RirPicker(rir) { rir = it }
        Exercises.find(name)?.let { TargetRow(it) }
    }
}

/** How a set's RIR reads in a row. 5 is stored for "5 or more". */
internal fun rirText(rir: Int): String = if (rir >= 5) "5+ left" else "$rir left"

/** Reps in reserve. Optional: tap the lit one again to clear it. */
@Composable
private fun RirPicker(rir: Int?, onPick: (Int?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("How many more could you do? (optional)", style = RageType.Label, color = RageColors.Bone)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (n in 0..5) {
                // the fewer reps left, the hotter the color
                val on = n == rir
                val heat = 5 - n.coerceAtMost(4)
                val bg by animateColorAsState(if (on) RageColors.Heat[heat] else RageColors.Ember, label = "rirBg")
                Box(
                    Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .selectable(on, role = Role.RadioButton) { onPick(if (on) null else n) }
                        .semantics { contentDescription = if (n == 5) "5 or more reps left" else "$n reps left" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (n == 5) "5+" else "$n", style = RageType.NumberM, color = if (on) RageColors.onHeat(heat) else RageColors.Bone)
                }
            }
        }
        Text(
            when (rir) {
                null -> "How many more reps could you have done? 0 means failure."
                0 -> "Failure. Nothing left."
                1, 2, 3 -> "Good range for building muscle."
                4 -> "Comfortable. Fine for practice and volume."
                else -> "Warm-up territory."
            },
            style = RageType.BodyS, color = RageColors.Ash,
        )
    }
}

@Composable
private fun TargetRow(e: Exercises.Exercise) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        MuscleBadge(e.primary, 104.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(if (e.isolation) "Isolation" else "Compound", style = RageType.BodyS, color = RageColors.Ash)
            Text(e.primary.label, style = RageType.H1, color = RageColors.Bone)
            if (e.secondary.isNotEmpty()) {
                Text("Also works " + e.secondary.joinToString(", ") { it.label.lowercase() } + ".", style = RageType.BodyM, color = RageColors.Ash)
            }
        }
    }
}
