package com.d3nver.rage.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.d3nver.rage.ui.components.BottomNav
import com.d3nver.rage.ui.components.Tab
import com.d3nver.rage.ui.screens.BodyScreen
import com.d3nver.rage.ui.screens.FoodScreen
import com.d3nver.rage.ui.screens.HomeScreen
import com.d3nver.rage.ui.screens.PrScreen
import com.d3nver.rage.ui.screens.TrainScreen
import com.d3nver.rage.ui.screens.WorkoutDialog
import com.d3nver.rage.ui.theme.RageColors

/** Bottom tabs (Home, Train, PRs, Food) plus the Body screen opened from Home or Food. */
@Composable
fun RageRoot(onLock: () -> Unit, vm: MainViewModel = viewModel(factory = MainViewModel.Factory)) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var showBody by rememberSaveable { mutableStateOf(false) }
    var logWorkout by remember { mutableStateOf(false) }

    BackHandler(enabled = showBody) { showBody = false }
    BackHandler(enabled = !showBody && tab != Tab.Home) { tab = Tab.Home }

    Scaffold(
        containerColor = RageColors.Void,
        bottomBar = { BottomNav(if (showBody) null else tab) { tab = it; showBody = false } },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            if (showBody) {
                BodyScreen(vm, onLock, onBack = { showBody = false })
            } else when (tab) {
                Tab.Home -> HomeScreen(vm, onLock, onLogWorkout = { logWorkout = true }, onOpenBody = { showBody = true })
                Tab.Train -> TrainScreen(vm, onLock, onLogWorkout = { logWorkout = true })
                Tab.Prs -> PrScreen(vm, onLock)
                Tab.Food -> FoodScreen(vm, onLock, onOpenBody = { showBody = true })
            }
        }
    }

    if (logWorkout) WorkoutDialog(onDismiss = { logWorkout = false }, onSave = { vm.addWorkout(it) })
}
