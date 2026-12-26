package com.d3nver.rage.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d3nver.rage.R
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType

/** Opens the options behind the three dots. */
val LocalOptions = staticCompositionLocalOf<() -> Unit> { {} }

/** The painted backdrops the mascot stands in, one look per page. */
enum class Backdrop { Battle, Track, Spotlight, Quarters, Tools }

/**
 * The full-width picture at the top of a page. It reaches up behind the status
 * bar, and [content] is laid out in the [height] below it. [menu] adds the three dots.
 */
@Composable
fun Scene(backdrop: Backdrop, height: Dp, modifier: Modifier = Modifier, menu: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxWidth().clipToBounds()) {
        Canvas(Modifier.matchParentSize()) {
            when (backdrop) {
                Backdrop.Battle -> { strokes(RageColors.Blood, RageColors.Maroon, RageColors.Rage); ground() }
                Backdrop.Track -> track()
                Backdrop.Spotlight -> spotlight()
                Backdrop.Quarters -> { strokes(RageColors.MaroonDeep, RageColors.Maroon, RageColors.Blood); ground() }
                Backdrop.Tools -> { strokes(RageColors.Maroon, RageColors.MaroonDeep, RageColors.Blood); ground(20.dp) }
            }
        }
        // a scene has a fixed height, so very large system fonts are capped inside it
        val d = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(1.15f))) {
            Box(Modifier.fillMaxWidth().statusBarsPadding().height(height)) {
                content()
                if (menu) {
                    IconButton(LocalOptions.current, Modifier.align(Alignment.TopEnd).padding(end = 6.dp, top = 6.dp).tourTarget("menu")) {
                        Icon(painterResource(R.drawable.ic_more), "Options", tint = RageColors.Bone)
                    }
                }
            }
        }
    }
}

/** Goes behind the clock once the page has scrolled, so text never runs into it. */
@Composable
fun StatusShade(list: LazyListState) {
    val scrolled by remember(list) { derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 24 } }
    val alpha by animateFloatAsState(if (scrolled) 0.94f else 0f, label = "statusShade")
    Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).graphicsLayer { this.alpha = alpha }.background(RageColors.Void))
}

/** Page name in the stamped font with a line under it. [onBack] adds a back arrow. */
@Composable
fun SceneTitle(title: String, subtitle: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    Row(modifier.padding(start = if (onBack == null) 20.dp else 4.dp, top = 6.dp), verticalAlignment = Alignment.Top) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_chevron_left), "Back", tint = RageColors.Bone)
            }
        }
        Column {
            // long names shrink to stay on one line
            Text(title, style = RageType.DisplayL.copy(fontSize = (40f * minOf(1f, 11f / title.length)).sp), color = RageColors.Bone, maxLines = 1)
            Text(subtitle, style = RageType.SceneLine, color = RageColors.Bone, maxLines = 1)
        }
    }
}

private val BubbleShape = GenericShape { size, _ ->
    val tail = size.height * 0.16f
    val body = size.height - tail
    addRoundRect(RoundRect(0f, 0f, size.width, body, CornerRadius(body * 0.24f)))
    moveTo(size.width * 0.52f, body - 1f)
    lineTo(size.width * 0.66f, body - 1f)
    lineTo(size.width * 0.56f, size.height)
    close()
}

/** What the mascot says. The tail points down to its helmet. */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .widthIn(max = 186.dp)
            .background(RageColors.Bone, BubbleShape)
            .padding(start = 14.dp, end = 14.dp, top = 9.dp, bottom = 20.dp),
    ) { Text(text, style = RageType.Bubble, color = RageColors.Void) }
}

// ---------- drawing ----------

private fun DrawScope.poly(color: Color, vararg points: Pair<Float, Float>) {
    val path = Path()
    points.forEachIndexed { i, (x, y) ->
        val px = x * size.width
        val py = y * size.height
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color)
}

/** Two big brush strokes leaning up and right, like the logo's. */
private fun DrawScope.strokes(base: Color, wide: Color, narrow: Color) {
    drawRect(base)
    poly(wide, -0.05f to 0.82f, 0.73f to -0.05f, 1f to -0.05f, 0.15f to 1f, -0.05f to 1f)
    poly(narrow, 0.61f to 1f, 1f to 0.47f, 1f to 0.75f, 0.8f to 1f)
}

private fun DrawScope.ground(height: Dp = 48.dp) {
    val w = size.width
    val top = size.height - height.toPx()
    val path = Path().apply {
        moveTo(0f, top + 10.dp.toPx())
        quadraticTo(w * 0.29f, top - 14.dp.toPx(), w * 0.56f, top)
        quadraticTo(w * 0.8f, top + 10.dp.toPx(), w, top - 6.dp.toPx())
        lineTo(w, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, RageColors.Void)
}

private fun DrawScope.track() {
    val w = size.width
    val h = size.height
    drawRect(RageColors.MaroonDeep)
    drawRect(RageColors.Blood, Offset(0f, h * 0.36f), Size(w, h * 0.18f))
    drawRect(RageColors.Neon, Offset(0f, h * 0.53f), Size(w, h * 0.14f))
    drawCircle(RageColors.Amber, h * 0.21f, Offset(w * 0.8f, h * 0.64f))
    poly(
        RageColors.MaroonDeep, 0f to 0.67f, 0.17f to 0.565f, 0.32f to 0.635f, 0.51f to 0.53f,
        0.7f to 0.655f, 0.85f to 0.58f, 1f to 0.66f, 1f to 1f, 0f to 1f,
    )
    drawRect(RageColors.Blood, Offset(0f, h * 0.77f), Size(w, h * 0.23f))
    val line = RageColors.Bone.copy(alpha = 0.5f)
    drawLine(line, Offset(0f, h * 0.83f), Offset(w, h * 0.83f), 2.dp.toPx())
    drawLine(line, Offset(0f, h * 0.91f), Offset(w, h * 0.91f), 2.dp.toPx())
    // wind
    listOf(Triple(0.05f, 0.5f, 0.15f), Triple(0.13f, 0.61f, 0.11f), Triple(0.02f, 0.72f, 0.17f)).forEach { (x, y, l) ->
        drawLine(RageColors.Bone.copy(alpha = 0.7f), Offset(w * x, h * y), Offset(w * (x + l), h * y), 4.dp.toPx(), StrokeCap.Round)
    }
}

private fun DrawScope.spotlight() {
    drawRect(RageColors.MaroonDeep)
    poly(RageColors.Blood, 0.61f to 0f, 0.8f to 0f, 1f to 0.84f, 1f to 1f, 0.32f to 1f)
    poly(RageColors.Rage, 0.66f to 0f, 0.76f to 0f, 0.9f to 1f, 0.46f to 1f)
    drawRect(RageColors.Void, Offset(0f, size.height - 30.dp.toPx()), Size(size.width, 30.dp.toPx()))
}
