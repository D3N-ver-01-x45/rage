package com.d3nver.rage.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.d3nver.rage.ui.components.BottomNav
import com.d3nver.rage.ui.components.LocalUndo
import com.d3nver.rage.ui.components.Tab
import com.d3nver.rage.ui.screens.BodyScreen
import com.d3nver.rage.ui.screens.FoodScreen
import com.d3nver.rage.ui.screens.HomeScreen
import com.d3nver.rage.ui.screens.PrScreen
import com.d3nver.rage.ui.screens.TrainScreen
import com.d3nver.rage.ui.screens.WorkoutDialog
import com.d3nver.rage.ui.theme.RageColors
import kotlinx.coroutines.launch

/** Which page is on screen: one of the tabs, or the Body page. */
private sealed interface Page {
    data class OfTab(val tab: Tab) : Page
    data object Body : Page
}

/** Bottom tabs (Home, Train, PRs, Food) plus the Body screen opened from Home or Food. */
@Composable
fun RageRoot(onLock: () -> Unit, vm: MainViewModel = viewModel(factory = MainViewModel.Factory)) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var showBody by rememberSaveable { mutableStateOf(false) }
    var logWorkout by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val undo: (String, () -> Unit) -> Unit = { message, restore ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(message, actionLabel = "UNDO", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) restore()
        }
    }

    BackHandler(enabled = showBody) { showBody = false }
    BackHandler(enabled = !showBody && tab != Tab.Home) { tab = Tab.Home }

    val page: Page = if (showBody) Page.Body else Page.OfTab(tab)

    CompositionLocalProvider(LocalUndo provides undo) {
        Scaffold(
            containerColor = RageColors.Void,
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
            bottomBar = { BottomNav(if (showBody) null else tab) { tab = it; showBody = false } },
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
                        Page.Body -> BodyScreen(vm, onLock, onBack = { showBody = false })
                        is Page.OfTab -> when (p.tab) {
                            Tab.Home -> HomeScreen(vm, onLock, onLogWorkout = { logWorkout = true }, onOpenBody = { showBody = true })
                            Tab.Train -> TrainScreen(vm, onLock, onLogWorkout = { logWorkout = true })
                            Tab.Prs -> PrScreen(vm, onLock)
                            Tab.Food -> FoodScreen(vm, onLock, onOpenBody = { showBody = true })
                        }
                    }
                }
            }
        }
    }

    if (logWorkout) WorkoutDialog(onDismiss = { logWorkout = false }, onSave = { vm.addWorkout(it) })
}

private fun order(p: Page): Int = when (p) {
    is Page.OfTab -> p.tab.ordinal
    Page.Body -> 10
}
