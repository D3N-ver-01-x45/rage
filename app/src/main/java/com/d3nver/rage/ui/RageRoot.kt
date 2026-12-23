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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.d3nver.rage.domain.Badges
import com.d3nver.rage.ui.components.BadgeUnlockBanner
import com.d3nver.rage.ui.components.BottomNav
import com.d3nver.rage.ui.components.Celebration
import com.d3nver.rage.ui.components.LocalTour
import com.d3nver.rage.ui.components.PrCelebration
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.QuickAction
import com.d3nver.rage.ui.components.QuickLogMenu
import com.d3nver.rage.ui.components.RageTourSteps
import com.d3nver.rage.ui.components.Tab
import com.d3nver.rage.ui.components.TourOverlay
import com.d3nver.rage.ui.components.TourState
import com.d3nver.rage.ui.screens.BadgesScreen
import com.d3nver.rage.ui.screens.BodyScreen
import com.d3nver.rage.ui.screens.FoodScreen
import com.d3nver.rage.ui.screens.HomeScreen
import com.d3nver.rage.ui.screens.PrScreen
import com.d3nver.rage.ui.screens.TrainScreen
import com.d3nver.rage.ui.screens.WorkoutDialog
import com.d3nver.rage.ui.theme.RageColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Which page is on screen: one of the tabs, or the Body page. */
private sealed interface Page {
    data class OfTab(val tab: Tab) : Page
    data object Body : Page
    data object Badges : Page
}

private const val UI_PREFS = "rage_ui"
private const val TOUR_DONE = "tour_done_v1"
private const val BADGES_SEEN = "badges_seen"

/** Bottom tabs (Home, Train, PRs, Food) plus the Body screen opened from Home or Food. */
@Composable
fun RageRoot(vm: MainViewModel = viewModel(factory = MainViewModel.Factory)) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var showBody by rememberSaveable { mutableStateOf(false) }
    var showBadges by rememberSaveable { mutableStateOf(false) }
    var logWorkout by remember { mutableStateOf(false) }
    var logged by remember { mutableIntStateOf(0) } // sessions saved since the app opened
    var celebration by remember { mutableStateOf<Celebration?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    // a log dialog the + menu asked for, picked up by the page that owns it
    var pending by remember { mutableStateOf<QuickAction?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tour = remember { TourState() }
    val prefs = LocalContext.current.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)

    // first launch: run the quick tour once the Home screen has laid out
    LaunchedEffect(Unit) {
        if (!prefs.getBoolean(TOUR_DONE, false)) {
            delay(900)
            tour.step = 0
        }
    }
    val finishTour = {
        tour.step = -1
        prefs.edit().putBoolean(TOUR_DONE, true).apply()
    }
    val replayTour = {
        showBody = false
        tab = Tab.Home
        tour.step = 0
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
        snapshotFlow { celebration }.first { it == null } // let a new PR have the screen first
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

    BackHandler(enabled = menuOpen) { menuOpen = false }
    BackHandler(enabled = tour.running) { finishTour() }
    BackHandler(enabled = showBody || showBadges) { showBody = false; showBadges = false }
    BackHandler(enabled = !showBody && !showBadges && tab != Tab.Home) { tab = Tab.Home }

    val page: Page = when {
        showBadges -> Page.Badges
        showBody -> Page.Body
        else -> Page.OfTab(tab)
    }

    fun pick(action: QuickAction) {
        menuOpen = false
        showBadges = false
        when (action) {
            QuickAction.Workout -> logWorkout = true
            QuickAction.Lift -> { showBody = false; tab = Tab.Prs; pending = action }
            QuickAction.Food -> { showBody = false; tab = Tab.Food; pending = action }
            QuickAction.Weight -> { showBody = true; pending = action }
        }
    }

    CompositionLocalProvider(LocalUndo provides undo, LocalTour provides tour) {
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
                        selected = if (showBody || showBadges) null else tab,
                        fabOpen = menuOpen,
                        onFab = { menuOpen = !menuOpen },
                    ) { tab = it; showBody = false; showBadges = false; menuOpen = false }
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
                            Page.Body -> BodyScreen(
                                vm, onBack = { showBody = false }, onReplayTour = replayTour,
                                openLog = pending == QuickAction.Weight, onLogOpened = { pending = null },
                            )
                            is Page.OfTab -> when (p.tab) {
                                Tab.Home -> HomeScreen(
                                    vm, logged,
                                    onLogSet = { pick(QuickAction.Lift) },
                                    onOpenBody = { showBody = true },
                                    onOpenBadges = { showBadges = true },
                                )
                                Tab.Train -> TrainScreen(vm, logged, onLogWorkout = { logWorkout = true })
                                Tab.Prs -> PrScreen(vm, onNewPr = { celebration = it }, openLog = pending == QuickAction.Lift, onLogOpened = { pending = null })
                                Tab.Food -> FoodScreen(
                                    vm, onOpenBody = { showBody = true },
                                    openLog = pending == QuickAction.Food, onLogOpened = { pending = null },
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
            BadgeUnlockBanner(
                banner, bannerVisible,
                Modifier.align(Alignment.TopCenter),
            ) { bannerVisible = false; showBody = false; showBadges = true }
            QuickLogMenu(open = menuOpen, onPick = ::pick, onDismiss = { menuOpen = false })
            celebration?.let { c -> PrCelebration(c) { celebration = null } }
            TourOverlay(tour, RageTourSteps, onFinish = finishTour)
        }
    }

    if (logWorkout) WorkoutDialog(onDismiss = { logWorkout = false }, onSave = { vm.addWorkout(it); logged++ })
}

private fun order(p: Page): Int = when (p) {
    is Page.OfTab -> p.tab.ordinal
    Page.Body -> 10
    Page.Badges -> 11
}
