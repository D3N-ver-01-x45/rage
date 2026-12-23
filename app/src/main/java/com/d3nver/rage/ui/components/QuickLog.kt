package com.d3nver.rage.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

enum class QuickAction(val label: String, val hint: String, val icon: RageIcon) {
    Weight("Weight", "Step on the scale", RageIcon.Scale),
    Food("Food", "What did you eat?", RageIcon.Food),
    Lift("Log a set", "Weights or bodyweight", RageIcon.Lifts),
    Workout("Session", "Run, class, sport", RageIcon.Run),
}

/**
 * The menu that springs up from the + button: the screen dims and the four
 * actions pop up one after another, nearest to the button first.
 */
@Composable
fun QuickLogMenu(open: Boolean, onPick: (QuickAction) -> Unit, onDismiss: () -> Unit) {
    val p by animateFloatAsState(
        if (open) 1f else 0f,
        spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium),
        label = "quickMenu",
    )
    if (p <= 0.001f && !open) return
    Box(
        Modifier
            .fillMaxSize()
            .background(RageColors.Void.copy(alpha = 0.82f * p.coerceIn(0f, 1f)))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = BottomBarHeight + 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val items = QuickAction.entries
            items.forEachIndexed { i, action ->
                // bottom item (nearest the +) arrives first
                val order = items.size - 1 - i
                val local = ((p * 1.5f) - order * 0.15f).coerceIn(0f, 1f)
                Row(
                    Modifier
                        .graphicsLayer {
                            alpha = local
                            translationY = (1f - local) * 24.dp.toPx()
                            scaleX = 0.9f + 0.1f * local
                            scaleY = 0.9f + 0.1f * local
                        }
                        .clip(RoundedCornerShape(999.dp))
                        .background(RageColors.Coal)
                        .border(1.dp, RageColors.Scar, RoundedCornerShape(999.dp))
                        .clickable(enabled = open) { onPick(action) }
                        .padding(start = 6.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(RageColors.Blood),
                        contentAlignment = Alignment.Center,
                    ) { LottieIcon(action.icon, null, RageColors.Bone, plays = if (open) 1 else 0) }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(action.label.uppercase(), style = RageType.Button.copy(fontSize = RageType.Chip.fontSize * 1.2f), color = RageColors.Bone)
                        Text(action.hint, style = RageType.BodyS, color = RageColors.Ash)
                    }
                }
            }
        }
    }
}
