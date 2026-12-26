package com.d3nver.rage

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.d3nver.rage.ui.soldier.HelmSoldierPlaygroundScreen
import com.d3nver.rage.ui.theme.RageTheme

/** Opens the Helm Soldier workbench. Only in debug builds, and it can't see any of your logs. */
class PlaygroundActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { RageTheme { HelmSoldierPlaygroundScreen() } }
    }
}
