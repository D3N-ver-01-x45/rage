package com.d3nver.rage.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.d3nver.rage.domain.BodyType
import com.d3nver.rage.domain.Contributions
import com.d3nver.rage.domain.Training
import com.d3nver.rage.domain.Xp
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.IntensityScale
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.RageDialog
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

enum class Option { BadDay, SwapDay, Activity, MissedSet, Medals, Soldier, Studies, Tour }

/** Behind the three dots of every tab: your level, what it asks of a day, and everything you need only now and then. */
@Composable
fun OptionsMenu(vm: MainViewModel, open: Boolean, onPick: (Option) -> Unit, onDismiss: () -> Unit) {
    val p by animateFloatAsState(if (open) 1f else 0f, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow), label = "options")
    if (p <= 0.001f && !open) return
    val today by vm.today.collectAsStateWithLifecycle()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val rests by vm.rests.collectAsStateWithLifecycle()
    val split by vm.split.collectAsStateWithLifecycle()
    val badges by vm.badges.collectAsStateWithLifecycle()
    val training by vm.training.collectAsStateWithLifecycle()
    val level = remember(workouts, lifts) { Xp.level(Xp.byDay(workouts, lifts).values.sum()) }
    val done = remember(workouts, lifts) { Contributions.byDay(workouts, lifts)[today] }
    val goal = done?.goal ?: remember(workouts, lifts, today) { Contributions.goalOn(today, workouts, lifts) }

    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = p.coerceIn(0f, 1f) }.background(RageColors.Void.copy(alpha = 0.7f))
            .clickable(interactionSource = null, indication = null, onClickLabel = "Close", onClick = onDismiss).statusBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .padding(top = 24.dp).fillMaxWidth()
                .graphicsLayer { translationY = (1f - p) * 240.dp.toPx() }
                .background(RageColors.Coal, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .clickable(interactionSource = null, indication = null) { } // a tap between the rows doesn't close it
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding().padding(top = 20.dp, bottom = 12.dp),
        ) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Level ${level.level}", style = RageType.SceneH, color = RageColors.Bone, modifier = Modifier.weight(1f))
                    Text("${level.into} of ${level.needed} XP", style = RageType.BodyM, color = RageColors.Bone)
                }
                Text("At your level, $goal contributions make a full day. One set is one.", style = RageType.BodyM, color = RageColors.Bone, modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))
                IntensityScale(goal, done?.count ?: 0)
            }
            Column(Modifier.padding(top = 12.dp)) {
                val t = training
                val resting = rests.any { it.day == today }
                val restDay = split != null && split?.on(today) == null
                if (done == null && !resting && !restDay && t?.running != true) Item(RageIcon.Moon, "Having a bad day?", "Rest today, keep your streak") { onPick(Option.BadDay) }
                if (split != null && t != null && t.log == null) Item(RageIcon.Train, "Train another day", "Swap today's list, only for today") { onPick(Option.SwapDay) }
                Item(RageIcon.Run, "I did a run or class", "One tap, no form") { onPick(Option.Activity) }
                Item(RageIcon.Other, "Add a missed set", "For today or an earlier day") { onPick(Option.MissedSet) }
                Item(RageIcon.Medal, "Medals", badges?.let { all -> "${all.count { it.earned }} of ${all.size} earned" } ?: "What you earned so far") { onPick(Option.Medals) }
                Item(RageIcon.SplitSpartan, "Your soldier", "The body he started from") { onPick(Option.Soldier) }
                Item(RageIcon.Flask, "The studies", "Where the coach gets it from") { onPick(Option.Studies) }
                Item(RageIcon.Book, "Quick tour", "See the app explained again") { onPick(Option.Tour) }
            }
        }
    }
}

@Composable
private fun Item(icon: RageIcon, title: String, hint: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LottieIcon(icon, null, RageColors.Neon, size = 28.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = RageType.CardTitle, color = RageColors.Bone)
            Text(hint, style = RageType.BodyS, color = RageColors.Ash)
        }
    }
}

/** Runs and classes have no sets to count, so they take one tap and nothing to fill in. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityDialog(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var picked by remember { mutableStateOf<String?>(null) }
    RageDialog("What did you do?", onDismiss, "IT'S DONE", picked != null, { picked?.let(onPick) }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Run", "Ride", "Swim", "HIIT", "Mobility", "Other").forEach { type -> RageChip(type, type == picked) { picked = type } }
        }
        Text("Counts as ${Contributions.QUICK_MINUTES / 5} contributions, like ${Contributions.QUICK_MINUTES} minutes of it.", style = RageType.BodyM, color = RageColors.Ash)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoldierDialog(vm: MainViewModel, onDismiss: () -> Unit) {
    val pick by vm.soldierPick.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    var picked by remember { mutableStateOf(pick.soldier?.bodyType) }
    RageDialog("Your soldier", onDismiss, "SAVE", picked != null, {
        BodyType.entries.firstOrNull { it.name == picked && picked != pick.soldier?.bodyType }?.let { vm.pickBody(it, profile?.heightCm, null) }
        onDismiss()
    }) {
        Text("Pick the body you started from. From there he changes with what you log.", style = RageType.BodyM, color = RageColors.Ash)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BodyType.entries.forEach { t -> RageChip(t.label, picked == t.name) { picked = t.name } }
        }
    }
}
