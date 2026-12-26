package com.d3nver.rage.ui.components

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d3nver.rage.domain.Intensity
import com.d3nver.rage.domain.Load
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import kotlin.math.abs

// ---------- the rest shield ----------

/** A shield in a square of [size]. It marks rest that keeps the streak alive. */
fun shieldPath(size: Float): Path = Path().apply {
    moveTo(size * 0.5f, size * 0.04f)
    lineTo(size * 0.9f, size * 0.18f)
    lineTo(size * 0.9f, size * 0.5f)
    cubicTo(size * 0.9f, size * 0.74f, size * 0.72f, size * 0.9f, size * 0.5f, size * 0.98f)
    cubicTo(size * 0.28f, size * 0.9f, size * 0.1f, size * 0.74f, size * 0.1f, size * 0.5f)
    lineTo(size * 0.1f, size * 0.18f)
    close()
}

@Composable
fun Shield(size: Dp, line: Color, fill: Color?, modifier: Modifier = Modifier, description: String? = null) {
    Canvas(modifier.size(size).then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)) {
        val path = shieldPath(this.size.width)
        if (fill != null) drawPath(path, fill)
        drawPath(path, line, style = Stroke(this.size.width * 0.09f, join = StrokeJoin.Round))
    }
}

// ---------- today in numbers ----------

/** Calories eaten today as a ring that fills up to the target. */
@Composable
fun CalorieRing(eaten: Int, target: Int?, diameter: Dp, modifier: Modifier = Modifier) {
    val full = target != null && target > 0
    val fraction = countUp(if (full) (eaten.toDouble() / target!!).coerceIn(0.0, 1.0) else 0.0, 800).toFloat()
    val over = full && eaten > target!!
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = 11.dp.toPx()
            val at = Offset(w / 2, w / 2)
            val arc = Size(size.width - w, size.height - w)
            drawArc(RageColors.Void, 0f, 360f, false, at, arc, style = Stroke(w))
            if (fraction > 0f) {
                drawArc(if (over) RageColors.Neon else RageColors.Amber, -90f, 360f * fraction, false, at, arc, style = Stroke(w, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(countUp(eaten).grouped(), style = RageType.NumberM.copy(fontSize = 22.sp), color = RageColors.Bone, maxLines = 1)
            Text(
                if (full) "of ${target!!.grouped()}\neaten" else "kcal\neaten",
                style = RageType.BodyS.copy(lineHeight = 16.sp), color = RageColors.Bone, textAlign = TextAlign.Center,
            )
        }
    }
}

/** Where today sits between a light day and all out. Each color is one level, as wide as the others. */
@Composable
fun LoadBar(ratio: Double, modifier: Modifier = Modifier) {
    val levels = Load.Level.entries
    val i = levels.indexOfLast { ratio >= it.from }.coerceAtLeast(0)
    val from = levels[i].from
    val to = levels.getOrNull(i + 1)?.from ?: (from + 0.8)
    val at = countUp((i + ((ratio - from) / (to - from)).coerceIn(0.0, 1.0)) / levels.size, 700).toFloat()
    Canvas(modifier.fillMaxWidth().height(20.dp).semantics { contentDescription = "${ratio.oneDecimal()} times your usual day" }) {
        val gap = 4.dp.toPx()
        val h = 10.dp.toPx()
        val w = (size.width - gap * (levels.size - 1)) / levels.size
        levels.forEachIndexed { n, l ->
            // the levels you haven't reached stay dim
            val lit = ratio > 0 && n <= i
            drawRoundRect(RageColors.Heat[l.level].copy(alpha = if (lit) 1f else 0.4f), Offset(n * (w + gap), (size.height - h) / 2), Size(w, h), CornerRadius(h / 2))
        }
        val r = size.height / 2
        drawCircle(RageColors.Void, r, Offset(r + at * (size.width - 2 * r), r))
        drawCircle(RageColors.Bone, r - 2.dp.toPx(), Offset(r + at * (size.width - 2 * r), r))
    }
}

// ---------- intensity matrix ----------

private val MatrixMinutes = listOf(15, 30, 45, 60, 90)

/** How hard times how long, colored for you. Pass [mine] to outline the square your day landed on. */
@Composable
fun IntensityMatrix(usual: Int, modifier: Modifier = Modifier, mine: Pair<Intensity, Int>? = null) {
    val column = mine?.let { (_, minutes) -> MatrixMinutes.minBy { abs(it - minutes) } }
    val label = 74.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.3f)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Intensity.entries.reversed().forEach { i ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(i.label, style = RageType.Chip, color = RageColors.Bone, maxLines = 1, modifier = Modifier.width(label))
                MatrixMinutes.forEach { m ->
                    val load = (m * Load.effortOf(i.level)).toInt()
                    val level = Load.level(load, usual).level
                    val here = mine?.first == i && m == column
                    val shape = RoundedCornerShape(12.dp)
                    Box(
                        Modifier
                            .weight(1f).height(48.dp)
                            .then(if (here) Modifier.border(2.dp, RageColors.Bone, shape).padding(4.dp) else Modifier)
                            .background(RageColors.Heat[level], if (here) RoundedCornerShape(8.dp) else shape)
                            .semantics { if (here) contentDescription = "Your day: ${i.label}, about $m minutes" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${(load.toDouble() / usual).oneDecimal()}x", style = RageType.Chip, color = RageColors.onHeat(level), maxLines = 1, softWrap = false, overflow = TextOverflow.Visible)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Spacer(Modifier.width(label))
            MatrixMinutes.forEach {
                Text("$it min", style = RageType.BodyS, color = RageColors.Ash, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
            }
        }
    }
}

// ---------- controls ----------

/** One pill with a few choices in it, the picked one in bone. */
@Composable
fun SegmentTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(52.dp).clip(CircleShape).background(RageColors.Ember).padding(4.dp).selectableGroup()) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            val bg by animateColorAsState(if (on) RageColors.Bone else RageColors.Ember, label = "segment")
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(bg).selectable(on, role = Role.Tab) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { Text(label, style = RageType.CardTitle, color = if (on) RageColors.Void else RageColors.Bone) }
        }
    }
}

/** A quiet choice under the main button. */
@Composable
fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = RageType.CardTitle, color = RageColors.Bone, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}
