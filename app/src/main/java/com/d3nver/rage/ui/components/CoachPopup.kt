package com.d3nver.rage.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.d3nver.rage.R
import com.d3nver.rage.domain.Coach
import com.d3nver.rage.ui.lottie.Mascot
import com.d3nver.rage.ui.lottie.motionOn
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import kotlinx.coroutines.launch

private val Coach.Orders.color: Color
    get() = when (this) {
        Coach.Orders.GO -> RageColors.Bone
        Coach.Orders.LIGHT -> RageColors.Heat[2]
        Coach.Orders.REST -> RageColors.Heat[3]
    }

/** Today's orders on the Home page. Tap to hear the whole thing. */
@Composable
fun CoachStrip(advice: Coach.Advice, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clickable(onClickLabel = "Hear the coach", onClick = onOpen).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(10.dp).background(advice.orders.color, CircleShape))
                Text(advice.orders.label, style = RageType.Label, color = advice.orders.color)
            }
            Text(advice.title, style = RageType.SceneH, color = RageColors.Bone)
            Text(advice.why, style = RageType.BodyS, color = RageColors.Ash, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), null, tint = RageColors.Ash)
    }
}

/**
 * The coach talks like a character in a game: the mascot stands behind a dialogue box
 * and the words type themselves out. Tap to skip ahead. "Why?" shows the numbers and the study.
 */
@Composable
fun CoachPopup(advice: Coach.Advice, onDone: () -> Unit, onScience: () -> Unit) {
    BackHandler(onBack = onDone)
    val motion = motionOn()
    val scope = rememberCoroutineScope()
    val typed = remember(advice) { Animatable(if (motion) 0f else 1f) }
    var why by remember(advice) { mutableStateOf(false) }
    LaunchedEffect(advice) {
        if (motion) typed.animateTo(1f, tween(advice.line.length * 22, delayMillis = 250, easing = LinearEasing))
    }
    val pop = appearProgress(280)
    Box(
        Modifier
            .fillMaxSize()
            .background(RageColors.Void.copy(alpha = 0.86f * pop))
            .clickable(interactionSource = null, indication = null) { scope.launch { typed.snapTo(1f) } },
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp)
                .graphicsLayer { translationY = (1f - pop) * 60.dp.toPx(); alpha = pop },
        ) {
            Box(Modifier.weight(1f, fill = false).fillMaxWidth()) {
                Mascot(advice.mood, 280.dp, Modifier.align(Alignment.BottomStart).offset(y = 22.dp))
                Column(Modifier.align(Alignment.BottomEnd).padding(bottom = 18.dp), horizontalAlignment = Alignment.End) {
                    Text("Today's orders", style = RageType.Label, color = RageColors.Bone)
                    Text(advice.orders.label, style = RageType.SceneH, color = advice.orders.color)
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(RageColors.Bone)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(advice.title, style = RageType.SceneH, color = RageColors.Blood)
                // the rest of the line is there but see-through, so the box never grows while typing
                val shown = (typed.value * advice.line.length).toInt()
                Text(
                    buildAnnotatedString {
                        append(advice.line.take(shown))
                        withStyle(SpanStyle(color = Color.Transparent)) { append(advice.line.drop(shown)) }
                    },
                    style = RageType.CardTitle, color = RageColors.Void,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = advice.line },
                )
                AnimatedVisibility(why, enter = fadeIn() + expandVertically()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("From your log: ${advice.why}", style = RageType.Label, color = RageColors.Void)
                        Text(advice.source.found, style = RageType.BodyM, color = RageColors.Void)
                        Text("${advice.source.cite}. Limits: ${advice.source.limits}", style = RageType.BodyS, color = RageColors.Scar)
                        Text("General training advice, not medical advice. You know your body best.", style = RageType.BodyS, color = RageColors.Scar)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { if (why) onScience() else why = true }) {
                        Text(if (why) "All studies" else "Why?", style = RageType.Button, color = RageColors.Maroon)
                    }
                    TextButton(onClick = onDone) { Text("Got it", style = RageType.Button, color = RageColors.Blood) }
                }
            }
        }
    }
}
