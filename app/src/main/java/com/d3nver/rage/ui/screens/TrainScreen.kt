package com.d3nver.rage.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.R
import com.d3nver.rage.data.Workout
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.Intensity
import com.d3nver.rage.domain.Load
import com.d3nver.rage.domain.Splits
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.ConfirmDeleteDialog
import com.d3nver.rage.ui.components.EmptyScene
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.Scene
import com.d3nver.rage.ui.components.SceneTitle
import com.d3nver.rage.ui.components.SectionTitle
import com.d3nver.rage.ui.components.ShortDate
import com.d3nver.rage.ui.components.SpeechBubble
import com.d3nver.rage.ui.components.Stat
import com.d3nver.rage.ui.components.StatStrip
import com.d3nver.rage.ui.components.SwipeToDelete
import com.d3nver.rage.ui.components.WeekBars
import com.d3nver.rage.ui.components.cheering
import com.d3nver.rage.ui.components.countUp
import com.d3nver.rage.ui.components.grouped
import com.d3nver.rage.ui.components.staggerIn
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.Mascot
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate

/** [logged] goes up each time a session is saved, so the mascot can cheer. */
@Composable
fun TrainScreen(
    vm: MainViewModel,
    logged: Int,
    onLogWorkout: () -> Unit,
    onOpenSplit: (String?) -> Unit,
) {
    val split by vm.split.collectAsStateWithLifecycle()
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<Workout?>(null) }
    val undo = LocalUndo.current
    val date = remember { LocalDate.now() }
    val today = date.toEpochDay()
    val last30 = remember(workouts) { workouts.filter { it.day > today - 30 } }
    val weeks = remember(workouts) { Calc.weeklyMinutes(workouts, date, 6) }
    val loads = remember(workouts, lifts) { Load.byDay(workouts, lifts) }
    val cheer = cheering(logged)
    val gutter = Modifier.padding(horizontal = 16.dp)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Scene(Backdrop.Track, 288.dp) {
                SceneTitle("TRAIN", "${last30.size} ${if (last30.size == 1) "session" else "sessions"} logged in 30 days")
                Mascot(if (cheer) Mood.FLEX else Mood.RUN, 256.dp, Modifier.align(Alignment.BottomEnd).offset(x = (-8).dp, y = 6.dp))
                if (cheer) SpeechBubble("Session logged.", Modifier.align(Alignment.TopStart).offset(24.dp, 84.dp))
            }
        }
        item { RageButton("LOG WORKOUT", onLogWorkout, gutter.padding(top = 16.dp)) }
        item { SplitToday(split, today, onOpenSplit) }
        item {
            StatStrip(
                listOf(
                    Stat("${countUp(last30.size)}", "sessions, 30 days"),
                    Stat(countUp(last30.sumOf { it.minutes }).grouped(), "minutes, 30 days"),
                    Stat("${countUp(last30.count { it.intensity == Intensity.BEAST.level })}", "Beast days", RageColors.Neon),
                ),
                gutter.padding(top = 20.dp).staggerIn(0),
            )
        }
        if (workouts.isEmpty()) {
            item { Box(Modifier.padding(top = 24.dp)) { EmptyScene("No sessions yet. Tap LOG WORKOUT and your first one lands here.") } }
        } else {
            item { WeekBars(weeks, gutter.padding(top = 24.dp)) }
            item { SectionTitle("History", gutter.padding(top = 24.dp, bottom = 6.dp), trailing = "Swipe left to delete") }
        }
        itemsIndexed(workouts, key = { _, w -> w.id }) { i, w ->
            SwipeToDelete(
                onDelete = { vm.deleteWorkout(w); undo("${w.type} deleted") { vm.addWorkout(w) } },
                modifier = Modifier.animateItem(),
            ) { SessionRow(w, loads[w.day]?.let { Load.level(Load.ofSession(w), it.usual).level } ?: 1, today, first = i == 0, last = i == workouts.lastIndex) { toDelete = w } }
        }
    }
    toDelete?.let { w ->
        ConfirmDeleteDialog("${w.type}, ${w.minutes} min on ${LocalDate.ofEpochDay(w.day).format(ShortDate)}", { toDelete = null }) {
            vm.deleteWorkout(w)
        }
    }
}

/** What your split says for today, or a way to pick one. */
@Composable
private fun SplitToday(split: Splits.Split?, today: Long, onOpen: (String?) -> Unit) {
    val day = split?.on(today)
    Column(Modifier.padding(top = 16.dp).fillMaxWidth().background(RageColors.MaroonDeep).clickable { onOpen(split?.id) }.padding(vertical = 14.dp)) {
        Row(
            Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LottieIcon(if (split == null) RageIcon.Book else RageIcon.forSplit(split.id), null, RageColors.Bone, size = 44.dp, plays = 1)
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        split == null -> "Splits and muscles"
                        day == null -> "Today: rest"
                        else -> "Today: ${day.name}"
                    },
                    style = RageType.H1, color = RageColors.Bone,
                )
                Text(split?.name ?: "Pick a split: Push Pull Legs, Arnold, Batman, Army and more", style = RageType.BodyS, color = RageColors.Bone)
            }
            Icon(painterResource(R.drawable.ic_chevron_right), null, tint = RageColors.Bone)
        }
        if (day != null && day.muscles.isNotEmpty()) MuscleStrip(day.muscles, 128)
    }
}

/** One stop on the timeline. The disc goes from yellow to red with the load of the session. */
@Composable
private fun SessionRow(w: Workout, level: Int, today: Long, first: Boolean, last: Boolean, onClick: () -> Unit) {
    val date = if (w.day == today) "today" else LocalDate.ofEpochDay(w.day).format(ShortDate)
    Box(Modifier.background(RageColors.Void).clickable(onClick = onClick)) {
        Canvas(Modifier.matchParentSize()) {
            val x = 38.dp.toPx()
            val top = if (first) size.height / 2 else 0f
            val bottom = if (last) size.height / 2 else size.height
            drawLine(RageColors.Scar, Offset(x, top), Offset(x, bottom), 2.dp.toPx())
        }
        Row(
            Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(44.dp).background(RageColors.Heat[level], CircleShape),
                contentAlignment = Alignment.Center,
            ) { LottieIcon(RageIcon.forWorkout(w.type), null, RageColors.onHeat(level)) }
            Column(Modifier.weight(1f)) {
                Text(w.type, style = RageType.CardTitle, color = RageColors.Bone, maxLines = 1)
                Text(
                    listOf(Intensity.of(w.intensity).label, date, w.notes).filter { it.isNotBlank() }.joinToString(", "),
                    style = RageType.BodyS, color = RageColors.Ash, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("${w.minutes}", style = RageType.NumberM, color = RageColors.Bone)
                Text("min", style = RageType.BodyS, color = RageColors.Ash)
            }
        }
    }
}
