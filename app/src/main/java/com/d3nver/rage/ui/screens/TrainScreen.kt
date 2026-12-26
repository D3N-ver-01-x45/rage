package com.d3nver.rage.ui.screens

import com.d3nver.rage.domain.SoldierLook
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.R
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.domain.Exercises
import com.d3nver.rage.domain.Load
import com.d3nver.rage.domain.Splits
import com.d3nver.rage.domain.Training
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.RageDialog
import com.d3nver.rage.ui.components.RageTextField
import com.d3nver.rage.ui.components.Scene
import com.d3nver.rage.ui.components.SceneTitle
import com.d3nver.rage.ui.components.TextLink
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.soldier.SoldierPose
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

/** Today's list: what to do, how much of it is done, and the way into the next set. */
@Composable
fun TrainScreen(
    vm: MainViewModel,
    onSet: (Training.Move) -> Unit,
    onFinish: () -> Unit,
    onSeeDay: () -> Unit,
    onBadDay: () -> Unit,
    onLogWorkout: () -> Unit,
    onOpenSplits: () -> Unit,
) {
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val rests by vm.rests.collectAsStateWithLifecycle()
    val split by vm.split.collectAsStateWithLifecycle()
    val t = vm.training.collectAsStateWithLifecycle().value ?: return
    var adding by remember { mutableStateOf(false) }
    var swapping by remember { mutableStateOf(false) }

    val trained = remember(workouts, lifts) { Load.byDay(workouts, lifts).keys }
    val planned = split?.days?.firstOrNull { it.name == t.name }
    val rest = split != null && planned == null && t.list.isEmpty()
    val title = if (rest) "Rest day" else Training.title(t.name)
    val gutter = Modifier.padding(horizontal = 16.dp)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Scene(Backdrop.Track, 232.dp) {
                SceneTitle("TRAIN", split?.let { it.name + (it.numberOn(t.day)?.let { n -> ", day $n of ${it.daysPerWeek}" } ?: "") } ?: "No split picked yet")
                SoldierPose(if (rest) 11 else SoldierLook.training(split), 222.dp, Modifier.align(Alignment.BottomEnd).offset(x = (-6).dp))
            }
        }
        item {
            Row(gutter.padding(top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = RageType.SceneH, color = RageColors.Bone, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (t.setsPlanned > 0) Text("${t.setsDone} of ${t.setsPlanned} sets", style = RageType.BodyM, color = RageColors.Bone)
            }
        }
        if (split == null) item { PickSplit(onOpenSplits) }
        if (t.list.isEmpty()) {
            item {
                Text(
                    when {
                        rest -> "Your streak is safe today. Eat, sleep, come back tomorrow. If you want to train anyway, swap the day or add an exercise."
                        planned != null -> "No sets today. Do it, then log how long it took."
                        else -> "Add an exercise and log your first set. That starts the day."
                    },
                    style = RageType.BodyM, color = RageColors.Bone, modifier = gutter.padding(vertical = 6.dp),
                )
            }
        }
        itemsIndexed(t.list, key = { _, p -> p.move.name }) { i, p ->
            Step(
                i + 1, p, last = remember(lifts, p.move, t.day) { Training.lastTime(lifts, p.move.name, 0, t.day) },
                isNext = p == t.next, first = i == 0, isLast = i == t.list.lastIndex,
            ) { onSet(p.move) }
        }
        item {
            val next = t.next
            val button = gutter.padding(top = 12.dp)
            when {
                planned != null && planned.exercises.isEmpty() && t.list.isEmpty() -> RageButton("LOG ${t.name.uppercase()}", onLogWorkout, button, iconRes = null)
                t.finished -> RageButton("SEE YOUR DAY", onSeeDay, button, iconRes = null)
                next != null -> RageButton(if (t.setsDone == 0) "START FIRST SET" else "NEXT SET", { onSet(next.move) }, button, iconRes = null)
                t.running -> RageButton("FINISH ${title.uppercase()}", onFinish, button, iconRes = null)
                else -> RageButton("ADD AN EXERCISE", { adding = true }, button)
            }
        }
        item {
            Row(gutter.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                if (t.list.isNotEmpty()) TextLink("Add exercise", { adding = true })
                if (split != null && t.log == null) TextLink("Swap day", { swapping = true })
                if (t.running && t.next != null) TextLink("Finish day", onFinish)
            }
        }
        if (t.day !in trained && !rest && rests.none { it.day == t.day }) {
            item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TextLink("Having a bad day?", onBadDay) } }
        }
    }

    if (adding) AddExerciseDialog(lifts, t.list.map { it.move.name }, { adding = false }) { name -> adding = false; vm.addExercise(name); onSet(Training.move(name)) }
    split?.let { s ->
        if (swapping) SwapDayDialog(s, t.name, { swapping = false }) { vm.swapDay(it); swapping = false }
    }
}

/** One exercise on the route. Its number lights up when it is next and turns into a check when it is done. */
@Composable
private fun Step(number: Int, p: Training.Progress, last: LiftSet?, isNext: Boolean, first: Boolean, isLast: Boolean, onClick: () -> Unit) {
    val m = p.move
    val name = Exercises.title(m.name)
    Box(Modifier.fillMaxWidth().clickable(onClick = onClick).semantics { contentDescription = "$name, ${p.done.size} of ${m.sets} sets done" }) {
        Canvas(Modifier.matchParentSize()) {
            val x = 38.dp.toPx()
            drawLine(RageColors.Scar, Offset(x, if (first) size.height / 2 else 0f), Offset(x, if (isLast) size.height / 2 else size.height), 4.dp.toPx())
        }
        Row(
            Modifier.fillMaxWidth().height(70.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(44.dp).background(if (p.finished) RageColors.Bone else if (isNext) RageColors.Rage else RageColors.Maroon, CircleShape)
                    .then(if (isNext) Modifier.border(3.dp, RageColors.Bone, CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (p.finished) {
                    Canvas(Modifier.size(22.dp)) {
                        val w = 3.dp.toPx()
                        drawLine(RageColors.Blood, Offset(size.width * 0.1f, size.height * 0.55f), Offset(size.width * 0.4f, size.height * 0.85f), w)
                        drawLine(RageColors.Blood, Offset(size.width * 0.38f, size.height * 0.85f), Offset(size.width * 0.92f, size.height * 0.2f), w)
                    }
                } else Text("$number", style = RageType.H1.copy(fontSize = 22.sp), color = RageColors.Bone)
            }
            Column(Modifier.weight(1f)) {
                Text(name, style = RageType.CardTitle, color = RageColors.Bone, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${m.sets} sets of ${m.reps}${if (m.timed) " s" else ""}" + (last?.let { ". Last time ${it.short(m.timed)}" } ?: m.unlocks?.let { ". Unlocks ${Exercises.title(it)}" } ?: ""),
                    style = RageType.BodyS, color = RageColors.Ash, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(maxOf(m.sets, p.done.size)) { i ->
                    Box(Modifier.size(11.dp, 20.dp).background(if (i < p.done.size) RageColors.Rage else RageColors.Scar, RoundedCornerShape(4.dp)))
                }
            }
        }
    }
}

/** "60 kg", "8 reps" or "45 s". */
private fun LiftSet.short(timed: Boolean): String = when {
    timed -> "$reps s"
    bodyweight -> "$reps reps"
    else -> "${weightKg.kg()} kg"
}

@Composable
private fun PickSplit(onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).background(RageColors.MaroonDeep).clickable(onClick = onOpen).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LottieIcon(RageIcon.Book, null, RageColors.Bone, size = 40.dp, plays = 1)
        Column(Modifier.weight(1f)) {
            Text("Pick a split", style = RageType.H1, color = RageColors.Bone)
            Text("It fills this list every day, and its rest days protect your streak.", style = RageType.BodyS, color = RageColors.Bone)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), null, tint = RageColors.Bone)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddExerciseDialog(lifts: List<LiftSet>, onList: List<String>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var typed by remember { mutableStateOf("") }
    val found = remember(typed) {
        if (typed.isBlank()) (lifts.asReversed().map { it.lift } + DefaultLifts + BodyweightMoves).distinct().filter { it !in onList }.take(8)
        else Exercises.suggest(typed, 8).map { it.name }
    }
    val name = Exercises.find(typed)?.name ?: typed.trim()
    RageDialog("Add an exercise", onDismiss, "ADD", name.isNotBlank(), { onPick(name) }) {
        RageTextField(typed, { typed = it }, "Search or type a name")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            found.forEach { n -> RageChip(Exercises.title(n), false) { onPick(n) } }
        }
    }
}

@Composable
private fun SwapDayDialog(split: Splits.Split, now: String, onDismiss: () -> Unit, onPick: (Splits.Day) -> Unit) {
    var picked by remember { mutableStateOf(split.days.firstOrNull { it.name == now }) }
    RageDialog("Train another day", onDismiss, "TRAIN THIS", picked != null, { picked?.let(onPick) }) {
        Text("Only for today. Tomorrow goes on as planned.", style = RageType.BodyM, color = RageColors.Ash)
        split.days.forEach { d ->
            val on = d == picked
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (on) RageColors.Blood else RageColors.Ember)
                    .clickable { picked = d }.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(Training.title(d.name), style = RageType.CardTitle, color = RageColors.Bone, modifier = Modifier.weight(1f))
                if (d.exercises.isNotEmpty()) Text("${Training.plan(d).sumOf { it.sets }} sets", style = RageType.BodyS, color = RageColors.Bone)
            }
        }
    }
}
