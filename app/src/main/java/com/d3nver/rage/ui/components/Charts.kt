package com.d3nver.rage.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate

/** GitHub-style training grid: one column per week, Monday at the top. */
@Composable
fun Heatmap(days: List<Calc.HeatDay>, modifier: Modifier = Modifier) {
    val weeks = days.chunked(7)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val gap = 3.dp
        val cell = (maxWidth - gap * (weeks.size - 1)) / weeks.size
        Canvas(Modifier.fillMaxWidth().height(cell * 7 + gap * 6)) {
            val c = cell.toPx()
            val g = gap.toPx()
            val r = CornerRadius(3.dp.toPx())
            weeks.forEachIndexed { col, week ->
                week.forEachIndexed { row, d ->
                    val topLeft = Offset(col * (c + g), row * (c + g))
                    when {
                        d.future -> {
                            drawRoundRect(RageColors.Coal, topLeft, Size(c, c), r)
                            drawRoundRect(RageColors.Scar, topLeft, Size(c, c), r, style = Stroke(1.dp.toPx()))
                        }
                        d.pr -> drawRoundRect(RageColors.Gold, topLeft, Size(c, c), r)
                        else -> drawRoundRect(RageColors.Heat[d.level], topLeft, Size(c, c), r)
                    }
                }
            }
        }
    }
}

@Composable
fun HeatLegend() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Rest", style = RageType.Caption, color = RageColors.Ash)
        RageColors.Heat.forEach { Swatch(it) }
        Text("Beast", style = RageType.Caption, color = RageColors.Ash)
        Swatch(RageColors.Gold)
        Text("PR day", style = RageType.Caption, color = RageColors.Ash)
    }
}

@Composable
private fun Swatch(color: Color) {
    Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(color))
}

/**
 * Trend line from the PR screen: gold line, red dots, maroon fill, last point bigger.
 * points = (epochDay, value), oldest first.
 */
@Composable
fun TrendChart(points: List<Pair<Long, Double>>, modifier: Modifier = Modifier) {
    if (points.size < 2) {
        EmptyNote("Log on two different days to see your trend.")
        return
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(80.dp)) {
            val minV = points.minOf { it.second }
            val maxV = points.maxOf { it.second }
            val pad = (maxV - minV).coerceAtLeast(1.0) * 0.2
            val lo = minV - pad
            val hi = maxV + pad
            val minX = points.first().first
            val spanX = (points.last().first - minX).coerceAtLeast(1)
            val inset = 6.dp.toPx()
            fun x(day: Long) = inset + (day - minX).toFloat() / spanX * (size.width - 2 * inset)
            fun y(v: Double) = (size.height - ((v - lo) / (hi - lo)) * size.height).toFloat()

            listOf(0.25f, 0.5f, 0.75f).forEach { f ->
                drawLine(RageColors.Scar, Offset(0f, size.height * f), Offset(size.width, size.height * f), 1.dp.toPx())
            }
            val line = Path()
            points.forEachIndexed { i, (d, v) -> if (i == 0) line.moveTo(x(d), y(v)) else line.lineTo(x(d), y(v)) }
            val fill = Path().apply {
                addPath(line)
                lineTo(x(points.last().first), size.height)
                lineTo(x(points.first().first), size.height)
                close()
            }
            drawPath(fill, Brush.verticalGradient(listOf(RageColors.Maroon.copy(alpha = 0.55f), Color.Transparent)))
            drawPath(line, RageColors.Gold, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            points.dropLast(1).forEach { (d, v) -> drawCircle(RageColors.Rage, 2.5.dp.toPx(), Offset(x(d), y(v))) }
            val (ld, lv) = points.last()
            drawCircle(RageColors.Gold, 4.dp.toPx(), Offset(x(ld), y(lv)))
        }
        val first = points.first().first
        val last = points.last().first
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(0.0, 1 / 3.0, 2 / 3.0, 1.0).forEach { f ->
                val d = LocalDate.ofEpochDay(first + ((last - first) * f).toLong())
                Text(d.format(ShortDate), style = RageType.Caption, color = RageColors.Ash)
            }
        }
    }
}

/** Calories eaten vs target. Turns amber when you go over. */
@Composable
fun TargetBar(eaten: Int, target: Int, modifier: Modifier = Modifier) {
    val frac = if (target > 0) (eaten.toFloat() / target).coerceIn(0f, 1f) else 0f
    val over = target in 1 until eaten
    Box(modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(RageColors.Ember)) {
        Box(
            Modifier
                .fillMaxWidth(frac)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (over) RageColors.Amber else RageColors.Blood)
        )
    }
}
