package com.d3nver.rage.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.ui.soldier.SoldierPose
import com.d3nver.rage.ui.lottie.Mascot
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate
import kotlinx.coroutines.delay

/**
 * Full-screen form for logging anything. The mascot reacts at the top, the
 * fields scroll in the middle, and SAVE stays in reach at the bottom.
 */
@Composable
fun LogSheet(
    title: String,
    mood: Mood,
    line: String,
    onDismiss: () -> Unit,
    canSave: Boolean,
    onSave: () -> Unit,
    color: Color = RageColors.Maroon,
    day: LocalDate? = null,
    onDay: (LocalDate) -> Unit = {},
    /** Shown instead of the [mood], for a header that follows what you picked. */
    drawing: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(RageColors.Void).imePadding()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                SheetScene(title, mood, line, color, onDismiss, day, onDay, drawing)
                Column(
                    Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    content = content,
                )
            }
            RageButton(
                "SAVE", onSave, enabled = canSave, iconRes = null,
                modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun SheetScene(
    title: String,
    mood: Mood,
    line: String,
    color: Color,
    onDismiss: () -> Unit,
    day: LocalDate?,
    onDay: (LocalDate) -> Unit,
    drawing: Int?,
) {
    val bg by animateColorAsState(color, tween(300), label = "sheetBg")
    Box(Modifier.fillMaxWidth().clipToBounds().background(bg)) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawPath(
                Path().apply { moveTo(w * 0.4f, h); lineTo(w * 0.86f, 0f); lineTo(w, 0f); lineTo(w, h * 0.3f); lineTo(w * 0.66f, h); close() },
                RageColors.MaroonDeep.copy(alpha = 0.55f),
            )
        }
        val d = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(1.15f))) {
            Box(Modifier.fillMaxWidth().statusBarsPadding().height(216.dp)) {
                val spot = Modifier.align(Alignment.BottomEnd).offset(x = (-2).dp, y = 6.dp)
                if (drawing != null) SoldierPose(drawing, 218.dp, spot) else Mascot(mood, 218.dp, spot)
                Column(Modifier.padding(start = 20.dp, top = 10.dp)) {
                    Text(title, style = RageType.SceneH, color = RageColors.Bone, maxLines = 1)
                    if (day != null) DayStepper(day, onDay, Modifier.offset(x = (-14).dp))
                    Text(
                        line, style = RageType.CardTitle, color = RageColors.Bone,
                        modifier = Modifier.padding(top = 10.dp).width(176.dp),
                    )
                }
                TextButton(onDismiss, Modifier.align(Alignment.TopEnd).padding(end = 4.dp)) {
                    Text("Cancel", style = RageType.Label, color = RageColors.Bone)
                }
            }
        }
    }
}

/** What a new PR shows: the exercise and its new best. */
data class Celebration(val lift: String, val best: String)

/** New PR: the mascot roars with a gold flame over the whole screen for two seconds. Tap to skip. */
@Composable
fun PrCelebration(celebration: Celebration, onDone: () -> Unit) {
    LaunchedEffect(celebration) {
        delay(2200)
        onDone()
    }
    val pop = appearProgress(260)
    Column(
        Modifier
            .fillMaxSize()
            .background(RageColors.Void.copy(alpha = 0.94f * pop))
            .clickable(interactionSource = null, indication = null, onClick = onDone)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Mascot(Mood.PR, 360.dp)
        Row(Modifier.padding(top = 12.dp)) {
            Text("NEW RECORD", style = RageType.DisplayXL, color = RageColors.Gold, maxLines = 1)
        }
        Text(celebration.lift, style = RageType.SceneH, color = RageColors.Bone, textAlign = TextAlign.Center)
        Text(celebration.best, style = RageType.NumberM, color = RageColors.Bone, modifier = Modifier.padding(top = 4.dp))
    }
}

/** A page with nothing on it yet: the mascot points the way. */
@Composable
fun EmptyScene(text: String, mood: Mood = Mood.POINT) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Mascot(mood, 132.dp)
        Text(text, style = RageType.BodyM, color = RageColors.Bone, modifier = Modifier.weight(1f).padding(start = 8.dp))
    }
}
