package com.d3nver.rage.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d3nver.rage.data.Workout
import com.d3nver.rage.domain.Intensity
import com.d3nver.rage.domain.MascotBrain
import com.d3nver.rage.ui.components.LogSheet
import com.d3nver.rage.ui.components.RageTextField
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate

val WorkoutTypes = listOf("Strength", "Run", "Ride", "Swim", "HIIT", "Mobility", "Other")

@Composable
fun WorkoutDialog(onDismiss: () -> Unit, onSave: (Workout) -> Unit) {
    var day by remember { mutableStateOf(LocalDate.now()) }
    var type by remember { mutableStateOf(WorkoutTypes.first()) }
    var minutes by remember { mutableStateOf("60") }
    var intensity by remember { mutableStateOf(Intensity.HARD) }
    var notes by remember { mutableStateOf("") }
    val mins = minutes.trim().toIntOrNull()

    LogSheet(
        title = "Log workout",
        mood = MascotBrain.forWorkout(type),
        line = intensity.line,
        color = RageColors.Effort[intensity.level - 1],
        day = day,
        onDay = { day = it },
        onDismiss = onDismiss,
        canSave = mins != null && mins in 1..1440,
        onSave = {
            onSave(Workout(day = day.toEpochDay(), type = type, minutes = mins!!, intensity = intensity.level, notes = notes.trim()))
            onDismiss()
        },
    ) {
        Text("Type", style = RageType.Label, color = RageColors.Bone)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WorkoutTypes.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { t -> TypeTile(t, t == type, Modifier.weight(1f)) { type = t } }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        DurationPicker(minutes, { minutes = it })
        Text("Intensity", style = RageType.Label, color = RageColors.Bone)
        IntensityPicker(intensity) { intensity = it }
        RageTextField(notes, { notes = it }, "Notes (optional)")
    }
}

@Composable
private fun TypeTile(type: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    var plays by remember { mutableIntStateOf(0) }
    val bg by animateColorAsState(if (selected) RageColors.Blood else RageColors.Ember, label = "typeBg")
    Column(
        modifier
            .height(76.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .selectable(selected, role = Role.RadioButton) { plays++; onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        LottieIcon(RageIcon.forWorkout(type), null, RageColors.Bone, size = 30.dp, plays = plays)
        Text(type, style = RageType.Chip, color = RageColors.Bone, maxLines = 1)
    }
}

/** Minus and plus move by 5. Tap the number to type an exact one. */
@Composable
private fun DurationPicker(minutes: String, onChange: (String) -> Unit) {
    fun step(by: Int) = onChange(((minutes.trim().toIntOrNull() ?: 0) + by).coerceIn(1, 1440).toString())
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Duration", style = RageType.Label, color = RageColors.Bone, modifier = Modifier.weight(1f))
        RoundStep("−", "5 minutes less") { step(-5) }
        BasicTextField(
            minutes,
            { v -> onChange(v.filter(Char::isDigit).take(4)) },
            textStyle = RageType.NumberXL.copy(fontSize = 34.sp, color = RageColors.Bone, textAlign = TextAlign.Center),
            singleLine = true,
            cursorBrush = SolidColor(RageColors.Rage),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(92.dp).semantics { contentDescription = "Minutes" },
        )
        Text("min", style = RageType.BodyM, color = RageColors.Ash, modifier = Modifier.padding(end = 10.dp))
        RoundStep("+", "5 minutes more") { step(5) }
    }
}

@Composable
private fun RoundStep(sign: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(RageColors.Ember)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Text(sign, style = RageType.NumberM.copy(fontSize = 26.sp), color = RageColors.Bone) }
}

/** Four flames, each bigger than the last. */
@Composable
fun IntensityPicker(selected: Intensity, onPick: (Intensity) -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        Intensity.entries.forEach { i ->
            var plays by remember { mutableIntStateOf(0) }
            val lit = i.level <= selected.level
            val size by animateDpAsState(
                (18 + 10 * i.level).dp + if (i == selected) 4.dp else 0.dp,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "flame",
            )
            val bg by animateColorAsState(if (i == selected) RageColors.MaroonDeep else RageColors.Void, label = "intensityBg")
            Column(
                Modifier
                    .weight(1f)
                    .height(104.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg)
                    .selectable(i == selected, role = Role.RadioButton) { plays++; onPick(i) }
                    .padding(bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
            ) {
                LottieIcon(
                    RageIcon.Flame, null,
                    if (!lit) RageColors.Scar else if (i.level <= 2) RageColors.Amber else RageColors.Neon,
                    size = size, plays = plays,
                )
                Text(i.label, style = RageType.Chip, color = if (i == selected) RageColors.Bone else RageColors.Ash, maxLines = 1)
            }
        }
    }
}
