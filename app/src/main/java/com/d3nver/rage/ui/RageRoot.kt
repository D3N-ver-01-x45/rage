package com.d3nver.rage.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.d3nver.rage.domain.Badges
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.Coach
import com.d3nver.rage.domain.Contributions
import com.d3nver.rage.domain.Exercises
import com.d3nver.rage.domain.Training
import com.d3nver.rage.ui.components.BadgeUnlockBanner
import com.d3nver.rage.ui.components.BottomNav
import com.d3nver.rage.ui.components.Celebration
import com.d3nver.rage.ui.components.CoachPopup
import com.d3nver.rage.ui.components.LocalOptions
import com.d3nver.rage.ui.components.LocalTour
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.PrCelebration
import com.d3nver.rage.ui.components.QuickAction
import com.d3nver.rage.ui.components.QuickItem
import com.d3nver.rage.ui.components.QuickLogMenu
import com.d3nver.rage.ui.components.RageTourSteps
import com.d3nver.rage.ui.components.Tab
import com.d3nver.rage.ui.components.TourOverlay
import com.d3nver.rage.ui.components.TourState
import com.d3nver.rage.ui.components.oneDecimal
import com.d3nver.rage.ui.screens.ActivityDialog
import com.d3nver.rage.ui.screens.BadgesScreen
import com.d3nver.rage.ui.screens.BodyweightMoves
import com.d3nver.rage.ui.screens.DefaultLifts
import com.d3nver.rage.ui.screens.HomeScreen
import com.d3nver.rage.ui.screens.LibraryTab
import com.d3nver.rage.ui.screens.LogSetDialog
import com.d3nver.rage.ui.screens.Option
import com.d3nver.rage.ui.screens.OptionsMenu
import com.d3nver.rage.ui.screens.ProgressScreen
import com.d3nver.rage.ui.screens.SetupScreen
import com.d3nver.rage.ui.screens.SwapDayDialog
import com.d3nver.rage.ui.screens.Tool
import com.d3nver.rage.ui.screens.ToolsScreen
import com.d3nver.rage.ui.screens.TrainScreen
import com.d3nver.rage.ui.screens.TrainingFlow
import com.d3nver.rage.ui.screens.bodyweightKeys
import com.d3nver.rage.ui.theme.RageColors
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Which page is on screen: one of the tabs, or the badges. */
private sealed interface Page {
    data class OfTab(val tab: Tab) : Page
    data object Badges : Page
}

private const val UI_PREFS = "rage_ui"
private const val SETUP_DONE = "setup_done_v1"
private const val TOUR_DONE = "tour_done_v1"
private const val BADGES_SEEN = "badges_seen"
private const val COACH_SEEN = "coach_seen_"

/** Bottom tabs (Home, Train, Progress, Tools), the badges page, and the full-screen training pages on top. */
@Composable
fun RageRoot(vm: MainViewModel = viewModel(factory = MainViewModel.Factory)) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var tool by rememberSaveable { mutableStateOf(Tool.Food) }
    var showBadges by rememberSaveable { mutableStateOf(false) }
    var libraryTab by rememberSaveable { mutableStateOf(LibraryTab.Splits) }
    var openSplit by rememberSaveable { mutableStateOf<String?>(null) }
    var coach by remember { mutableStateOf<Coach.Advice?>(null) } // what the coach is saying right now
    var optionsOpen by rememberSaveable { mutableStateOf(false) }
    var asking by rememberSaveable { mutableStateOf<Option?>(null) } // an option that asks something first
    var celebration by remember { mutableStateOf<Celebration?>(null) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    // a log dialog the + menu asked for, picked up by the page that owns it
    var pending by remember { mutableStateOf<QuickAction?>(null) }
    var logSet by rememberSaveable { mutableStateOf<String?>(null) } // the long set form, opened on this lift
    val step by vm.step.collectAsStateWithLifecycle()
    // coming back to the app: a new day, a day you forgot to finish, rest shields
    LifecycleResumeEffect(vm) { vm.refresh(); onPauseOrDispose { } }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tour = rememberSaveable(saver = TourState.Saver) { TourState() }
    val prefs = LocalContext.current.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)

    // a new app asks its questions before anything else
    val setup by vm.setup.collectAsStateWithLifecycle()
    var checked by remember { mutableStateOf(prefs.getBoolean(SETUP_DONE, false)) }
    LaunchedEffect(Unit) {
        if (checked) return@LaunchedEffect
        if (vm.setup.value == null) if (vm.isNew()) vm.startSetup() else prefs.edit().putBoolean(SETUP_DONE, true).apply()
        checked = true
    }
    val closeSetup = { prefs.edit().putBoolean(SETUP_DONE, true).apply(); vm.setSetup(null) }
    val settled = checked && setup == null

    // first launch: run the quick tour once the Home screen has laid out
    LaunchedEffect(settled) {
        if (settled && !prefs.getBoolean(TOUR_DONE, false)) {
            delay(900)
            tour.step = 0
        }
    }
    val finishTour = {
        tour.step = -1
        prefs.edit().putBoolean(TOUR_DONE, true).apply()
    }
    val replayTour = {
        showBadges = false
        tab = Tab.Home
        tour.step = 0
    }

    // The coach speaks up on its own at most once a day for each reason: how rested you are,
    // a new PR, or a huge effort. In-app only, never a notification.
    val advice by vm.advice.collectAsStateWithLifecycle()
    LaunchedEffect(advice, tour.running, settled) {
        if (!settled || tour.running || !prefs.getBoolean(TOUR_DONE, false)) return@LaunchedEffect
        val today = LocalDate.now().toEpochDay()
        val next = advice.orEmpty().firstOrNull { it.urgent && prefs.getLong(COACH_SEEN + it.reason, 0) != today } ?: return@LaunchedEffect
        delay(900)
        snapshotFlow { celebration == null && coach == null && !optionsOpen && asking == null && logSet == null && !menuOpen && pending == null && step == null }.first { it }
        prefs.edit().putLong(COACH_SEEN + next.reason, today).apply()
        coach = next
    }

    // badge unlocks: in-app banner only, never a notification
    val badges by vm.badges.collectAsStateWithLifecycle()
    var banner by remember { mutableStateOf<Badges.Badge?>(null) }
    var bannerVisible by remember { mutableStateOf(false) }
    LaunchedEffect(badges) {
        val list = badges ?: return@LaunchedEffect
        val earned = list.filter { it.earned }.map { it.id }.toSet()
        val seen = prefs.getStringSet(BADGES_SEEN, null)
        if (seen == null) {
            // first run of v0.4: count what you already have as seen, no banner flood
            prefs.edit().putStringSet(BADGES_SEEN, earned).apply()
            return@LaunchedEffect
        }
        val fresh = list.filter { it.earned && it.id !in seen }
        if (fresh.isEmpty()) return@LaunchedEffect
        prefs.edit().putStringSet(BADGES_SEEN, seen + earned).apply()
        snapshotFlow { celebration == null && coach == null && step == null }.first { it } // let a new PR and the coach have the screen first
        try {
            for (b in fresh.take(3)) {
                banner = b
                bannerVisible = true
                delay(2800)
                bannerVisible = false
                delay(320)
            }
        } finally {
            bannerVisible = false
        }
    }

    val undo: (String, () -> Unit) -> Unit = { message, restore ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(message, actionLabel = "UNDO", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) restore()
        }
    }

    BackHandler(enabled = tour.running) { finishTour() }
    BackHandler(enabled = showBadges) { showBadges = false }
    BackHandler(enabled = !showBadges && tab != Tab.Home) { tab = Tab.Home }
    // registered last, so back closes these before it leaves a page
    BackHandler(enabled = menuOpen) { menuOpen = false }
    BackHandler(enabled = optionsOpen) { optionsOpen = false }

    val page: Page = if (showBadges) Page.Badges else Page.OfTab(tab)
    val training by vm.training.collectAsStateWithLifecycle()
    val split by vm.split.collectAsStateWithLifecycle()
    val lifts by vm.lifts.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()

    fun open(to: Tab) { showBadges = false; tab = to }

    fun library(to: LibraryTab, split: String? = null) {
        libraryTab = to
        openSplit = split
        tool = Tool.Library
        open(Tab.Tools)
    }

    /** Straight into the next set, or to the Train page when there is something to choose first. */
    fun train() {
        val next = training?.next
        if (next != null) vm.show(MainViewModel.Step.LogSet(next.move)) else open(Tab.Train)
    }

    fun pick(action: QuickAction) {
        menuOpen = false
        when (action) {
            QuickAction.Train -> train()
            QuickAction.Food -> { tool = Tool.Food; open(Tab.Tools); pending = action }
            QuickAction.Weight -> { tool = Tool.Body; open(Tab.Tools); pending = action }
        }
    }

    fun pick(option: Option) {
        optionsOpen = false
        when (option) {
            Option.BadDay -> vm.show(MainViewModel.Step.BadDay)
            Option.SwapDay, Option.Activity -> asking = option
            Option.Details -> vm.editDetails()
            Option.MissedSet -> logSet = lifts.lastOrNull()?.lift ?: DefaultLifts.first()
            Option.Medals -> showBadges = true
            Option.Studies -> library(LibraryTab.Science)
            Option.Tour -> replayTour()
        }
    }

    /** One tap for work without sets. [name] is what the split calls it. */
    fun didActivity(type: String, name: String = "") = vm.logActivity(type, name) { restore ->
        undo("${name.ifBlank { type }} counted: ${Contributions.QUICK_MINUTES / 5} contributions", restore)
    }

    /** From the library: log it right away as part of today. */
    fun logLift(name: String) { vm.addExercise(name); vm.show(MainViewModel.Step.LogSet(training?.list?.firstOrNull { it.move.name == name }?.move ?: Training.move(name))) }

    CompositionLocalProvider(LocalUndo provides undo, LocalTour provides tour, LocalOptions provides { optionsOpen = true }) {
        Box(Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = RageColors.Void,
                contentWindowInsets = WindowInsets(0), // scenes draw behind the status bar themselves
                snackbarHost = {
                    SnackbarHost(snackbar) { data ->
                        Snackbar(
                            data,
                            containerColor = RageColors.Ember,
                            contentColor = RageColors.Bone,
                            actionColor = RageColors.Gold,
                        )
                    }
                },
                bottomBar = {
                    BottomNav(
                        selected = if (showBadges) null else tab,
                        fabOpen = menuOpen,
                        onFab = { menuOpen = !menuOpen },
                    ) { open(it); menuOpen = false }
                },
            ) { padding ->
                Box(Modifier.padding(padding)) {
                    AnimatedContent(
                        targetState = page,
                        transitionSpec = {
                            // slide toward the tab you picked: right tabs come in from the right
                            val dir = order(targetState).compareTo(order(initialState)).let { if (it == 0) 1 else it }
                            (fadeIn(tween(220, delayMillis = 60)) + slideInHorizontally(tween(260)) { it / 10 * dir }) togetherWith
                                (fadeOut(tween(120)) + slideOutHorizontally(tween(200)) { -it / 14 * dir })
                        },
                        label = "page",
                    ) { p ->
                        when (p) {
                            Page.Badges -> BadgesScreen(vm, onBack = { showBadges = false })
                            is Page.OfTab -> when (p.tab) {
                                Tab.Home -> HomeScreen(
                                    vm,
                                    onTrain = ::train,
                                    onFinish = { vm.finishDay() },
                                    onLogOther = { menuOpen = true },
                                    onOpenProgress = { open(Tab.Progress) },
                                    onOpenBody = { vm.editDetails() },
                                    onCoach = { coach = it },
                                )
                                Tab.Train -> TrainScreen(
                                    vm,
                                    onSet = { vm.show(MainViewModel.Step.LogSet(it)) },
                                    onFinish = { vm.finishDay() },
                                    onSeeDay = { vm.show(MainViewModel.Step.DayDone) },
                                    onMarkDone = { didActivity(typeOf(it), it) },
                                    onOpenSplits = { library(LibraryTab.Splits) },
                                )
                                Tab.Progress -> ProgressScreen(vm)
                                Tab.Tools -> ToolsScreen(
                                    vm, tool, { tool = it }, libraryTab, { libraryTab = it }, openSplit, { openSplit = it },
                                    onLogLift = ::logLift, onDetails = { vm.editDetails() },
                                    openFoodLog = pending == QuickAction.Food, openWeightLog = pending == QuickAction.Weight,
                                    onLogOpened = { pending = null },
                                )
                            }
                        }
                    }
                }
            }
            // keeps the clock readable when the page scrolls under it
            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(Brush.verticalGradient(listOf(RageColors.Void.copy(alpha = 0.6f), Color.Transparent)))
            )
            QuickLogMenu(menuOpen, quickItems(training, weights.lastOrNull()?.kg), onPick = ::pick, onDismiss = { menuOpen = false })
            OptionsMenu(vm, optionsOpen, onPick = ::pick, onDismiss = { optionsOpen = false })
            TrainingFlow(vm, onHome = { open(Tab.Home) })
            BadgeUnlockBanner(
                banner, bannerVisible,
                Modifier.align(Alignment.TopCenter),
            ) { bannerVisible = false; showBadges = true }
            coach?.let { a ->
                CoachPopup(a, onDone = { coach = null }, onScience = { coach = null; library(LibraryTab.Science) })
            }
            celebration?.let { c -> PrCelebration(c) { celebration = null } }
            TourOverlay(tour, RageTourSteps, onFinish = finishTour)
            if (!checked) Box(Modifier.fillMaxSize().background(RageColors.Void))
            setup?.let { s ->
                SetupScreen(s, vm::setSetup, onFinish = { prefs.edit().putBoolean(SETUP_DONE, true).apply(); vm.finishSetup(); open(Tab.Home) }, onClose = closeSetup)
            }
        }
    }

    when (asking) {
        Option.SwapDay -> split?.let { s ->
            SwapDayDialog(s, training?.name.orEmpty(), { asking = null }) { vm.swapDay(it); asking = null; open(Tab.Train) }
        }
        Option.Activity -> ActivityDialog({ asking = null }) { didActivity(it); asking = null }
        else -> {}
    }
    logSet?.let { lift ->
        val options = (listOf(lift) + DefaultLifts + BodyweightMoves).distinctBy(Calc::liftKey)
        LogSetDialog(options, lift, bodyweightKeys(lifts), { logSet = null }) { set ->
            val best = lifts.filter { Calc.liftKey(it.lift) == Calc.liftKey(set.lift) }.maxOfOrNull(Calc::score)
            vm.addLift(set)
            if (best == null || Calc.score(set) > best + 1e-9) {
                celebration = Celebration(Exercises.title(set.lift), if (set.bodyweight) "${set.reps} reps" else "${Calc.e1rm(set).oneDecimal()} kg, about your 1 rep max")
            }
        }
    }
}

private fun quickItems(training: Training.Today?, weight: Double?): List<QuickItem> {
    val title = training?.let { Training.title(it.name) } ?: Training.FREE_DAY
    val planned = training?.setsPlanned ?: 0
    val start = when {
        training == null || planned == 0 -> QuickItem(QuickAction.Train, "Start training", "Pick your exercises")
        training.next == null -> QuickItem(QuickAction.Train, "One more set", "$title, all ${training.setsDone} sets done")
        training.setsDone == 0 -> QuickItem(QuickAction.Train, "Start $title", "${training.list.size} exercises, $planned sets")
        else -> QuickItem(QuickAction.Train, "Continue $title", "${training.setsDone} of $planned sets done")
    }
    return listOf(
        start,
        QuickItem(QuickAction.Food, "Add food", "Calories and protein"),
        QuickItem(QuickAction.Weight, "Log weight", weight?.let { "Last time ${it.oneDecimal()} kg" } ?: "Step on the scale"),
    )
}

/** The icon and type for a day of a split that has no sets. */
private fun typeOf(day: String): String = when (day) {
    "Easy run", "Intervals" -> "Run"
    "Mobility" -> "Mobility"
    else -> "Other"
}

private fun order(p: Page): Int = when (p) {
    is Page.OfTab -> p.tab.ordinal
    Page.Badges -> 10
}
