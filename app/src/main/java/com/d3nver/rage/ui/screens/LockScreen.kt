package com.d3nver.rage.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.d3nver.rage.R
import com.d3nver.rage.ui.components.BrushStrokes
import com.d3nver.rage.ui.components.RageButton
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

@Composable
fun LockScreen(
    message: String?,
    noScreenLock: Boolean,
    onUnlock: () -> Unit,
    onContinueWithoutLock: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        BrushStrokes(seed = 3, modifier = Modifier.fillMaxWidth().height(260.dp))
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(painterResource(R.drawable.logo_emblem), contentDescription = "Rage emblem", modifier = Modifier.size(160.dp))
            Spacer(Modifier.height(20.dp))
            Text("RAGE", style = RageType.DisplayXL, color = RageColors.Bone)
            Text("SELF TRACKER", style = RageType.Subtitle, color = RageColors.Gold)
            Spacer(Modifier.height(40.dp))
            if (!noScreenLock) RageButton("UNLOCK", onUnlock, iconRes = R.drawable.ic_lock)
            if (message != null) {
                Spacer(Modifier.height(16.dp))
                Text(message, style = RageType.BodyS, color = RageColors.Ash, textAlign = TextAlign.Center)
            }
            if (noScreenLock) {
                TextButton(onClick = onContinueWithoutLock) { Text("Continue without a lock", color = RageColors.Rage) }
            }
        }
    }
}
