package com.d3nver.rage.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.d3nver.rage.R
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.ui.components.Backdrop
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.components.Scene
import com.d3nver.rage.ui.lottie.Mascot
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

/** The mascot stands guard with its shield until you unlock. */
@Composable
fun LockScreen(
    message: String?,
    noScreenLock: Boolean,
    onUnlock: () -> Unit,
    onContinueWithoutLock: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sceneHeight = (maxHeight - 230.dp).coerceIn(400.dp, 700.dp)
        Column(
            Modifier.fillMaxSize().background(RageColors.Void).verticalScroll(rememberScrollState()).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Scene(Backdrop.Battle, sceneHeight) {
                Column(Modifier.align(Alignment.TopCenter).padding(top = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("RAGE", style = RageType.DisplayXL, color = RageColors.Bone)
                    Text("Self Tracker", style = RageType.SceneLine, color = RageColors.Bone)
                }
                Mascot(Mood.GUARD, (sceneHeight - 130.dp).coerceAtMost(480.dp), Modifier.align(Alignment.BottomCenter).offset(y = (-4).dp))
            }
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (!noScreenLock) RageButton("UNLOCK", onUnlock, iconRes = R.drawable.ic_lock)
                if (message != null) {
                    Spacer(Modifier.height(16.dp))
                    Text(message, style = RageType.BodyM, color = RageColors.Bone, textAlign = TextAlign.Center)
                }
                if (noScreenLock) {
                    TextButton(onClick = onContinueWithoutLock) {
                        Text("Continue without a lock", style = RageType.Label, color = RageColors.Neon)
                    }
                }
            }
        }
    }
}
