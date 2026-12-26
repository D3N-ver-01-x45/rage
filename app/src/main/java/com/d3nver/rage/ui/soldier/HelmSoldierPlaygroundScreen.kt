package com.d3nver.rage.ui.soldier

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.d3nver.rage.domain.BodyScores
import com.d3nver.rage.domain.Reaction
import com.d3nver.rage.ui.components.pressScale
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageTheme
import com.d3nver.rage.ui.theme.RageType
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * A workbench for the Helm Soldier: change his body with the sliders and fire any reaction by hand.
 * It saves nothing and isn't linked from the app. In Android Studio, open the previews below or run
 * PlaygroundActivity (debug builds only).
 */
@Composable
fun HelmSoldierPlaygroundScreen(modifier: Modifier = Modifier, art: SoldierArt = SoldierArt.Drawings) {
    var upper by rememberSaveable { mutableFloatStateOf(0.6f) }
    var legs by rememberSaveable { mutableFloatStateOf(0.55f) }
    var belly by rememberSaveable { mutableFloatStateOf(0.1f) }
    var wings by rememberSaveable { mutableStateOf(false) }
    var slots by rememberSaveable { mutableStateOf(art == SoldierArt.Parts) }

    var reaction by remember { mutableStateOf<Reaction?>(null) }
    var plays by remember { mutableIntStateOf(0) }
    var sparks by remember { mutableIntStateOf(0) }
    var puffs by remember { mutableIntStateOf(0) }
    fun play(r: Reaction) {
        // straight away, without the app's waiting line: here you want to see what you tap
        reaction = r
        plays++
        if (r == Reaction.NEW_PR_ROAR || r == Reaction.WING_UNLOCK) sparks++
    }
    LaunchedEffect(plays) {
        val now = reaction ?: return@LaunchedEffect
        if (now == Reaction.FULL_BURP) {
            delay(BURP_AT)
            puffs++
            delay(now.millis - BURP_AT)
        } else {
            delay(now.millis)
        }
        if (now == Reaction.WING_UNLOCK) wings = true
        reaction = null
    }

    Column(
        modifier.fillMaxSize().background(RageColors.Void).windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            Ring(Modifier.fillMaxSize())
            EmberField(if (reaction == null) 0.25f else 0.8f, Modifier.fillMaxSize())
            HelmSoldierView(
                BodyScores(upper, legs, belly, 0.8f),
                Modifier.fillMaxSize().padding(top = 8.dp),
                reaction, plays, wings, if (slots) SoldierArt.Parts else SoldierArt.Drawings,
            )
            SparkBurst(sparks, Modifier.fillMaxSize())
            BurpPuff(puffs, Modifier.fillMaxSize())
        }
        HudLine()
        Column(
            Modifier.weight(1.05f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                listOf("Eat" to Reaction.EATING, "Burp" to Reaction.FULL_BURP, "Drink" to Reaction.HYDRATING),
                listOf("Wing Unlock" to Reaction.WING_UNLOCK, "New PR" to Reaction.NEW_PR_ROAR, "Weak" to Reaction.WEAK_DIZZY),
            ).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (label, r) -> ReactionButton(label, reaction == r, Modifier.weight(1f)) { play(r) } }
                }
            }
            BodySlider("Upper Body", upper) { upper = it }
            BodySlider("Legs", legs) { legs = it }
            BodySlider("Belly Fullness", belly) { belly = it }
            Toggle("Back Season Wings", wings) { wings = it }
            Toggle("PNG slots (soldier_head, …)", slots) { slots = it }
        }
    }
}

/** When the burp comes out, counted from the start of the drawing's loop. */
private const val BURP_AT = 900L

@Composable
private fun Ring(modifier: Modifier) = Canvas(modifier) {
    val middle = Offset(size.width / 2, size.height * 0.52f)
    val r = size.minDimension * 0.44f
    drawCircle(Brush.radialGradient(listOf(RageColors.Maroon, Color.Transparent), middle, r * 1.35f), r * 1.35f, middle)
    drawCircle(RageColors.Rage, r, middle, alpha = 0.25f, style = Stroke(9.dp.toPx()))
    drawCircle(RageColors.Rage, r, middle, alpha = 0.9f, style = Stroke(2.dp.toPx()))
}

/** A thin line that fades out at both ends. */
@Composable
private fun HudLine() = Box(
    Modifier.fillMaxWidth().height(1.dp)
        .background(Brush.horizontalGradient(listOf(Color.Transparent, RageColors.Rage, Color.Transparent))),
)

@Composable
private fun ReactionButton(label: String, playing: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .pressScale(interaction, 0.92f)
            .clip(RoundedCornerShape(14.dp))
            .background(if (playing) RageColors.Rage else RageColors.Maroon)
            .clickable(interaction, LocalIndication.current, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = RageType.Label, color = RageColors.Bone, textAlign = TextAlign.Center) }
}

@Composable
private fun BodySlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(label, Modifier.weight(1f), style = RageType.Label, color = RageColors.Bone)
            Text("${(value * 100).roundToInt()}%", style = RageType.Label, color = RageColors.Ash)
        }
        Slider(
            value, onChange, Modifier.height(36.dp).semantics { contentDescription = label },
            colors = SliderDefaults.colors(RageColors.Bone, RageColors.Rage, inactiveTrackColor = RageColors.Scar),
        )
    }
}

@Composable
private fun Toggle(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = RageType.Label, color = RageColors.Bone, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Switch(
            on, null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = RageColors.Bone, checkedTrackColor = RageColors.Rage,
                uncheckedThumbColor = RageColors.Ash, uncheckedTrackColor = RageColors.Void, uncheckedBorderColor = RageColors.Scar,
            ),
        )
    }
}

@Preview(name = "Drawings", widthDp = 412, heightDp = 915)
@Composable
private fun DrawingsPreview() = RageTheme { HelmSoldierPlaygroundScreen() }

@Preview(name = "PNG slots", widthDp = 412, heightDp = 915)
@Composable
private fun SlotsPreview() = RageTheme { HelmSoldierPlaygroundScreen(art = SoldierArt.Parts) }
