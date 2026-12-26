package com.d3nver.rage.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.d3nver.rage.ui.MainViewModel
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.Scene
import com.d3nver.rage.ui.components.SceneTitle
import com.d3nver.rage.ui.components.SegmentTabs

enum class Tool(val label: String, val line: String) {
    Food("Food", "What did I eat today?"),
    Library("Library", "Works without internet"),
    Body("Body", "My numbers"),
}

/** Everything you look up or fill in. No soldier here: these pages are for numbers. */
@Composable
fun ToolsScreen(
    vm: MainViewModel,
    tool: Tool,
    onTool: (Tool) -> Unit,
    libraryTab: LibraryTab,
    onLibraryTab: (LibraryTab) -> Unit,
    openSplit: String?,
    onOpenSplit: (String?) -> Unit,
    onLogLift: (String) -> Unit,
    onReplayTour: () -> Unit,
    openFoodLog: Boolean,
    openWeightLog: Boolean,
    onLogOpened: () -> Unit,
) {
    val header: @Composable () -> Unit = {
        Column {
            Scene(Backdrop.Tools, 124.dp) { SceneTitle("TOOLS", tool.line) }
            SegmentTabs(Tool.entries.map { it.label }, tool.ordinal, { onTool(Tool.entries[it]) }, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
    }
    when (tool) {
        Tool.Food -> FoodScreen(vm, { onTool(Tool.Body) }, header, openFoodLog, onLogOpened)
        Tool.Library -> LibraryScreen(vm, libraryTab, onLibraryTab, openSplit, onOpenSplit, onLogLift, header)
        Tool.Body -> BodyScreen(vm, header, onReplayTour, openWeightLog, onLogOpened)
    }
}
