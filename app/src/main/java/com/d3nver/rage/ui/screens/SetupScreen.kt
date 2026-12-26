package com.d3nver.rage.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d3nver.rage.R
import com.d3nver.rage.domain.BodyType
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.MascotStateEngine
import com.d3nver.rage.domain.Setup
import com.d3nver.rage.domain.Setup.Answers
import com.d3nver.rage.domain.Setup.Page
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.RageChip
import com.d3nver.rage.ui.components.RageTextField
import com.d3nver.rage.ui.components.TextLink
import com.d3nver.rage.ui.components.countUp
import com.d3nver.rage.ui.components.grouped
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.soldier.HelmSoldierView
import com.d3nver.rage.ui.soldier.SoldierPose
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

/** First open: one easy question per page, and at the end the app knows what you burn and what to train. */
@Composable
fun SetupScreen(state: MainViewModel.SetupState, onChange: (MainViewModel.SetupState) -> Unit, onFinish: () -> Unit, onClose: () -> Unit) {
    val page = state.page
    val a = state.answers
    val focus = LocalFocusManager.current
    fun go(to: Page) { focus.clearFocus(); onChange(state.copy(page = to)) }
    val first = if (state.again) Page.ABOUT else Page.WELCOME
    val back = { if (page == first) onClose() else go(Page.entries[page.ordinal - 1]) }
    // on the very first page of a new app, back leaves the app as usual
    BackHandler(enabled = page != first || state.again, onBack = back)

    Column(Modifier.fillMaxSize().background(if (page == Page.WELCOME) RageColors.MaroonDeep else RageColors.Void).statusBarsPadding().navigationBarsPadding().imePadding()) {
        if (page != Page.WELCOME) Steps(page, back)
        AnimatedContent(
            page, Modifier.weight(1f),
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (fadeIn(tween(200)) + slideInHorizontally(tween(260)) { it / 6 * dir }) togetherWith (fadeOut(tween(120)) + slideOutHorizontally(tween(200)) { -it / 8 * dir })
            },
            label = "setup",
        ) { p ->
            if (p == Page.WELCOME) Welcome()
            else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val set: (Answers) -> Unit = { onChange(state.copy(answers = it)) }
                when (p) {
                    Page.ABOUT -> About(a, set)
                    Page.SIZE -> Size(a, set)
                    Page.ACTIVITY -> Activity(a, set)
                    Page.GOAL -> Goals(a, set)
                    Page.TRAINING -> TrainingPlace(a, set)
                    Page.CHARACTER -> Character(a, set)
                    else -> Result(a, state, set)
                }
            }
        }
        RageButton(
            when { page == Page.WELCOME -> "START"; page != Page.RESULT -> "NEXT"; state.again -> "SAVE"; else -> "LET'S GO" },
            { if (page == Page.RESULT) onFinish() else go(Page.entries[page.ordinal + 1]) },
            Modifier.padding(horizontal = 20.dp, vertical = 10.dp), enabled = a.ready(page), iconRes = null,
        )
        if (page == Page.WELCOME) Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) { TextLink("Skip for now", onClose) }
    }
}

@Composable
private fun Steps(page: Page, onBack: () -> Unit) {
    val last = Page.entries.lastIndex
    Row(Modifier.fillMaxWidth().padding(end = 20.dp).semantics { contentDescription = "Step ${page.ordinal} of $last" }, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack) { Icon(painterResource(R.drawable.ic_chevron_left), "Back", tint = RageColors.Bone) }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (i in 1..last) Box(Modifier.weight(1f).height(6.dp).background(if (i <= page.ordinal) RageColors.Rage else RageColors.Scar, CircleShape))
        }
    }
}

@Composable
private fun Welcome() {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("RAGE", style = RageType.DisplayL.copy(fontSize = 56.sp, lineHeight = 60.sp), color = RageColors.Bone, modifier = Modifier.padding(top = 24.dp))
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) { SoldierPose(2, minOf(maxHeight, 380.dp)) }
        Text("Let's set you up", style = RageType.SceneH, color = RageColors.Bone, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
        Text(
            "A few easy questions, about a minute. Then Rage knows how much you can eat and what to train.\n\nEverything stays on this phone.",
            style = RageType.BodyM, color = RageColors.Bone, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
        )
    }
}

@Composable
private fun Question(text: String, why: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text, style = RageType.SceneH, color = RageColors.Bone)
        Text(why, style = RageType.BodyM, color = RageColors.Ash)
    }
}

/** One big answer to tap. */
@Composable
private fun Choice(title: String, hint: String?, picked: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onPick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(if (picked) RageColors.Blood else RageColors.Void)
            .border(2.dp, if (picked) RageColors.Bone else RageColors.Scar, shape)
            .selectable(picked, enabled = enabled, role = Role.RadioButton, onClick = onPick)
            .heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = RageType.H1, color = if (enabled) RageColors.Bone else RageColors.Ash)
        if (hint != null) Text(hint, style = RageType.BodyM, color = if (picked) RageColors.Bone else RageColors.Ash)
    }
}

@Composable
private fun ColumnScope.About(a: Answers, set: (Answers) -> Unit) {
    Question("About you", "Men and women burn energy differently, so the math needs to know.")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Calc.Sex.entries.forEach { s -> Choice(s.label, null, a.sex == s, Modifier.weight(1f)) { set(a.copy(sex = s)) } }
    }
    RageTextField(a.age, { set(a.copy(age = it)) }, "How old are you?", numeric = true, suffix = "years")
    if (a.age.trim().length >= 2 && a.ageN == null) Problem("Rage works for ages 13 to 100.")
}

@Composable
private fun ColumnScope.Size(a: Answers, set: (Answers) -> Unit) {
    Question("Your height and weight", "A guess is fine. You can update your weight any time.")
    UnitRow("Height", "cm", "ft and in", a.metricHeight) { set(a.heightIn(it)) }
    if (a.metricHeight) RageTextField(a.cm, { set(a.copy(cm = it)) }, "Height", numeric = true, suffix = "cm")
    else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RageTextField(a.feet, { set(a.copy(feet = it)) }, "Feet", Modifier.weight(1f), numeric = true, suffix = "ft")
        RageTextField(a.inches, { set(a.copy(inches = it)) }, "Inches", Modifier.weight(1f), numeric = true, suffix = "in")
    }
    if ((if (a.metricHeight) a.cm.trim().length >= 3 else a.feet.isNotBlank()) && a.heightCm == null) Problem("That height doesn't look right. Check the number and the unit.")
    UnitRow("Weight", "kg", "lb", a.metricWeight) { set(a.weightIn(it)) }
    RageTextField(a.weight, { set(a.copy(weight = it)) }, "Weight", numeric = true, suffix = if (a.metricWeight) "kg" else "lb")
    if (a.weight.trim().length >= 2 && a.weightKg == null) Problem("That weight doesn't look right. Check the number and the unit.")
}

@Composable
private fun UnitRow(label: String, metric: String, other: String, isMetric: Boolean, onPick: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = RageType.H1, color = RageColors.Bone, modifier = Modifier.weight(1f))
        RageChip(metric, isMetric) { onPick(true) }
        RageChip(other, !isMetric) { onPick(false) }
    }
}

@Composable
private fun Problem(text: String) = Text(text, style = RageType.BodyM, color = RageColors.Neon)

@Composable
private fun ColumnScope.Activity(a: Answers, set: (Answers) -> Unit) {
    Question("How active are you?", "Think of a normal week, work and school included.")
    Calc.ActivityLevel.entries.forEach { l -> Choice(l.label, l.hint, a.activity == l) { set(a.copy(activity = l)) } }
}

@Composable
private fun ColumnScope.Goals(a: Answers, set: (Answers) -> Unit) {
    Question("What do you want?", "This sets how much to eat. You can change it later.")
    a.goals.forEach { g -> Choice(g.label, g.hint, a.goal == g) { set(a.copy(goal = g)) } }
    if (Calc.Goal.CUT !in a.goals) Text(
        if ((a.ageN ?: 0) < 18) "Under 18 your body is still growing, so Rage doesn't set a fat loss goal. Talk to a doctor first if you want one."
        else "Your weight is already low for your height, so Rage doesn't set a fat loss goal.",
        style = RageType.BodyM, color = RageColors.Ash,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.TrainingPlace(a: Answers, set: (Answers) -> Unit) {
    Question("Where will you train?", "Rage picks a first plan that fits.")
    Setup.Place.entries.forEach { p -> Choice(p.label, p.hint, a.place == p) { set(a.copy(place = p)) } }
    Text("Days a week", style = RageType.H1, color = RageColors.Bone, modifier = Modifier.padding(top = 6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (2..6).forEach { d -> RageChip("$d", a.days == d) { set(a.copy(days = d)) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.Character(a: Answers, set: (Answers) -> Unit) {
    Question("Pick your character", "Your character changes with you as you train and eat.")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Choice("Spartan", "Ready to fight", true, Modifier.weight(1f)) {}
        // the Valkyrie drawings don't exist yet
        Choice("Valkyrie", "Coming soon", false, Modifier.weight(1f), enabled = false) {}
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        HelmSoldierView(MascotStateEngine.start(a.body, a.heightCm, a.weightKg), Modifier.height(230.dp))
    }
    Text("Which body is closest to yours?", style = RageType.H1, color = RageColors.Bone)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BodyType.entries.forEach { t -> RageChip(t.label, a.body == t) { set(a.copy(body = t)) } }
    }
    Text(a.body.note, style = RageType.BodyM, color = RageColors.Ash)
}

@Composable
private fun ColumnScope.Result(a: Answers, state: MainViewModel.SetupState, set: (Answers) -> Unit) {
    val burned = a.burned ?: return
    val target = a.target ?: return
    Text("You burn about", style = RageType.H1, color = RageColors.Bone)
    BigNumber(burned)
    Text("This is your TDEE: everything your body uses in a day, training included.", style = RageType.BodyM, color = RageColors.Ash)
    Text(
        when (a.goal) { Calc.Goal.CUT -> "To lose fat, eat about"; Calc.Goal.BULK -> "To build muscle, eat about"; else -> "To stay the same, eat about" },
        style = RageType.H1, color = RageColors.Bone, modifier = Modifier.padding(top = 8.dp),
    )
    BigNumber(target)
    Text("It's an estimate. Log your weight now and then, and Rage updates it for you.", style = RageType.BodyM, color = RageColors.Ash)
    val plan = Setup.plan(a.place ?: return, a.days ?: return)
    if (state.following == plan.id) return
    Text("Your first plan".takeIf { state.following == null } ?: "A plan that fits", style = RageType.H1, color = RageColors.Bone, modifier = Modifier.padding(top = 8.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        LottieIcon(RageIcon.forSplit(plan.id), null, RageColors.Neon, size = 44.dp, plays = 1)
        Column(Modifier.weight(1f)) {
            Text(plan.name, style = RageType.CardTitle, color = RageColors.Bone)
            Text("${plan.daysPerWeek} days a week. ${plan.tagline}.", style = RageType.BodyM, color = RageColors.Ash)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RageChip("Use this plan", a.usePlan) { set(a.copy(usePlan = true)) }
        RageChip(if (state.following == null) "I'll pick later" else "Keep mine", !a.usePlan) { set(a.copy(usePlan = false)) }
    }
}

@Composable
private fun BigNumber(kcal: Int) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(countUp(kcal, 900).grouped(), style = RageType.Streak.copy(fontSize = 56.sp, lineHeight = 60.sp), color = RageColors.Bone)
        Text(" kcal a day", style = RageType.CardTitle, color = RageColors.Bone, modifier = Modifier.padding(bottom = 8.dp))
    }
}
