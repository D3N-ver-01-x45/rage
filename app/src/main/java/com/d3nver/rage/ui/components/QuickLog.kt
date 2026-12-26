package com.d3nver.rage.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d3nver.rage.R
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.soldier.SoldierPose
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

enum class QuickAction(val icon: RageIcon) { Train(RageIcon.Train), Food(RageIcon.Food), Weight(RageIcon.Scale), Workout(RageIcon.Run) }

/** One row of the + sheet: what it does and a line about it. */
data class QuickItem(val action: QuickAction, val title: String, val hint: String)

/** The + button opens this: the soldier asks, and everything you can log is one tap away. */
@Composable
fun QuickLogMenu(open: Boolean, items: List<QuickItem>, onPick: (QuickAction) -> Unit, onDismiss: () -> Unit) {
    val p by animateFloatAsState(if (open) 1f else 0f, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow), label = "quickMenu")
    if (p <= 0.001f && !open) return
    Column(
        Modifier.fillMaxSize().graphicsLayer { alpha = (p * 1.6f).coerceIn(0f, 1f) }.background(RageColors.MaroonDeep)
            .clickable(interactionSource = null, indication = null, onClick = onDismiss),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "WHAT DID\nYOU DO?", style = RageType.DisplayL.copy(lineHeight = 42.sp), color = RageColors.Bone, textAlign = TextAlign.Center,
            modifier = Modifier.statusBarsPadding().padding(top = 20.dp),
        )
        // he stands on the edge of the sheet, in whatever room is left
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            SoldierPose(2, minOf(maxHeight, 300.dp))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationY = (1f - p) * 200.dp.toPx() }
                .background(RageColors.Void, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items.forEachIndexed { i, item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (i == 0) RageColors.Blood else RageColors.Maroon)
                        .clickable(enabled = open, role = Role.Button) { onPick(item.action) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    LottieIcon(item.action.icon, null, RageColors.Bone, size = 32.dp, plays = if (open) 1 else 0)
                    Column(Modifier.weight(1f)) {
                        Text(item.title, style = RageType.H1, color = RageColors.Bone, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.hint, style = RageType.BodyS, color = RageColors.Bone, maxLines = 1)
                    }
                    Icon(painterResource(R.drawable.ic_chevron_right), null, tint = RageColors.Bone)
                }
            }
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onDismiss).padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text("CLOSE", style = RageType.Button, color = RageColors.Bone) }
        }
    }
}
