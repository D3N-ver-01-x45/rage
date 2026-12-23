package com.d3nver.rage.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import kotlin.math.cos
import kotlin.math.sin
import java.time.LocalDate

/**
 * GitHub-style training grid: one column per week, Monday at the top.
 * Cells sweep in column by column, and tapping a cell selects that day.
 */
@Composable
fun Heatmap(
    days: List<Calc.HeatDay>,
    modifier: Modifier = Modifier,
    selectedDay: Long? = null,
    onSelect: (Long?) -> Unit = {},
) {
    val weeks = days.chunked(7)
    val appear = appearProgress(650)
    val haptics = LocalHapticFeedback.current
    val pulse by rememberInfiniteTransition(label = "today").animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "todayPulse",
    )
    val todayIndex = days.indexOfLast { !it.future }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val gap = 3.dp
        val cell = (maxWidth - gap * (weeks.size - 1)) / weeks.size
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(cell * 7 + gap * 6)
                .pointerInput(days) {
                    detectTapGestures { pos ->
                        val step = (cell + gap).toPx()
                        val col = (pos.x / step).toInt()
                        val row = (pos.y / step).toInt()
                        val d = weeks.getOrNull(col)?.getOrNull(row)
                        if (d != null && !d.future) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(if (d.day == selectedDay) null else d.day)
                        }
                    }
                }
        ) {
            val c = cell.toPx()
            val g = gap.toPx()
            val r = CornerRadius(3.dp.toPx())
            weeks.forEachIndexed { col, week ->
                // each column fades/grows in slightly after the one before it
                val local = ((appear * (weeks.size + 4) - col) / 4f).coerceIn(0f, 1f)
                val sz = c * (0.4f + 0.6f * local)
                val shift = (c - sz) / 2
                week.forEachIndexed { row, d ->
                    val topLeft = Offset(col * (c + g) + shift, row * (c + g) + shift)
                    val color = when {
                        d.future -> RageColors.Coal
                        else -> RageColors.Heat[d.level]
                    }
                    drawRoundRect(color.copy(alpha = local), topLeft, Size(sz, sz), r)
                    if (d.future) drawRoundRect(RageColors.Scar.copy(alpha = local), topLeft, Size(sz, sz), r, style = Stroke(1.dp.toPx()))
                    if (d.pr && local > 0.9f) prStar(topLeft + Offset(sz / 2, sz / 2), sz)
                    val index = col * 7 + row
                    if (index == todayIndex && selectedDay == null) {
                        drawRoundRect(RageColors.Bone.copy(alpha = pulse * local), topLeft, Size(sz, sz), r, style = Stroke(1.5.dp.toPx()))
                    }
                    if (d.day == selectedDay) {
                        drawRoundRect(RageColors.White, topLeft - Offset(1.5f, 1.5f), Size(sz + 3f, sz + 3f), r, style = Stroke(2.dp.toPx()))
                    }
                }
            }
        }
    }
}

@Composable
fun HeatLegend() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Light", style = RageType.Caption, color = RageColors.Ash)
        RageColors.Heat.drop(1).forEach { Swatch(it) }
        Text("All out", style = RageType.Caption, color = RageColors.Ash)
        Canvas(Modifier.padding(start = 10.dp).size(14.dp)) { prStar(center, size.width) }
        Text("PR day", style = RageType.Caption, color = RageColors.Ash)
    }
}

/** The PR mark: a gold star on a dark dot, so it shows on every day color. */
private fun DrawScope.prStar(at: Offset, cell: Float) {
    drawCircle(RageColors.Void, cell * 0.42f, at)
    val star = Path()
    repeat(10) { i ->
        val r = cell * if (i % 2 == 0) 0.36f else 0.16f
        val a = Math.PI / 5 * i - Math.PI / 2
        val x = at.x + r * cos(a).toFloat()
        val y = at.y + r * sin(a).toFloat()
        if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
    }
    star.close()
    drawPath(star, RageColors.Gold)
}

@Composable
private fun Swatch(color: Color) {
    Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(color))
}

/**
 * Trend line from the PR screen: gold line, red dots, maroon fill, last point bigger.
 * The line draws itself in from left to right. points = (epochDay, value), oldest first.
 */
@Composable
fun TrendChart(points: List<Pair<Long, Double>>, modifier: Modifier = Modifier) {
    if (points.size < 2) {
        EmptyNote("Log on two different days to see your trend.")
        return
    }
    val draw = appearProgress(750, key = points)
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
            val revealX = inset + draw * (size.width - 2 * inset)

            clipRect(right = revealX + 1f) {
                val fill = Path().apply {
                    addPath(line)
                    lineTo(x(points.last().first), size.height)
                    lineTo(x(points.first().first), size.height)
                    close()
                }
                drawPath(fill, Brush.verticalGradient(listOf(RageColors.Maroon.copy(alpha = 0.55f), Color.Transparent)))
            }
            val measure = PathMeasure().apply { setPath(line, false) }
            val partial = Path()
            measure.getSegment(0f, measure.length * draw, partial, true)
            drawPath(partial, RageColors.Gold, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            points.dropLast(1).forEach { (d, v) ->
                if (x(d) <= revealX) drawCircle(RageColors.Rage, 2.5.dp.toPx(), Offset(x(d), y(v)))
            }
            if (draw >= 0.98f) {
                val (ld, lv) = points.last()
                drawCircle(RageColors.Gold.copy(alpha = 0.25f), 8.dp.toPx(), Offset(x(ld), y(lv)))
                drawCircle(RageColors.Gold, 4.dp.toPx(), Offset(x(ld), y(lv)))
            }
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

/**
 * Big calorie ring around the mascot: fills clockwise to your target,
 * turns neon red if you go over. The number counts up.
 */
@Composable
fun CalorieRing(eaten: Int, target: Int?, diameter: Dp, modifier: Modifier = Modifier, mascot: @Composable BoxScope.() -> Unit) {
    val frac = if (target != null && target > 0) eaten.toFloat() / target else 0f
    val sweep by animateFloatAsState(
        frac.coerceIn(0f, 1f),
        tween(900, easing = FastOutSlowInEasing),
        label = "ring",
    )
    val over = target != null && eaten > target
    val ringColor by animateColorAsState(if (over) RageColors.Neon else RageColors.Amber, label = "ringColor")
    val shown = countUp(eaten)
    Box(modifier.size(diameter)) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = 24.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val tl = Offset(stroke / 2, stroke / 2)
            drawCircle(RageColors.Void, size.minDimension / 2 - stroke / 2)
            drawArc(RageColors.Ember, -90f, 360f, false, tl, arcSize, style = Stroke(stroke))
            if (sweep > 0f) drawArc(ringColor, -90f, 360f * sweep, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        mascot()
        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = diameter * 0.12f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(shown.grouped(), style = RageType.NumberXL.copy(fontSize = 32.sp), color = RageColors.Bone)
            Text(
                if (target != null) "of ${target.grouped()} kcal" else "kcal",
                style = RageType.BodyS, color = RageColors.Bone,
            )
        }
    }
}

/** Minutes per week as solid bars that grow in. This week is bright. */
@Composable
fun WeekBars(weeks: List<Calc.WeekMinutes>, modifier: Modifier = Modifier) {
    val grow = appearProgress(700, key = weeks)
    val top = weeks.maxOf { it.minutes }.coerceAtLeast(1)
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        weeks.forEachIndexed { i, w ->
            val now = i == weeks.lastIndex
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    w.minutes.grouped(), style = RageType.NumberM.copy(fontSize = 13.sp), maxLines = 1,
                    color = if (now) RageColors.Bone else RageColors.Ash,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp + 62.dp * (w.minutes.toFloat() / top) * grow)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(if (w.minutes == 0) RageColors.Ember else if (now) RageColors.Rage else RageColors.Maroon)
                )
                Text(
                    if (now) "This wk" else LocalDate.ofEpochDay(w.monday).format(ShortDate),
                    style = RageType.Caption.copy(fontSize = 12.sp), maxLines = 1,
                    color = if (now) RageColors.Bone else RageColors.Ash,
                )
            }
        }
    }
}

/**
 * The honest chart for one exercise.
 * Red line = your real best set each session, ups AND downs.
 * Dashed gold step = your PR ceiling (best ever so far).
 * Dots: gold = new PR, bone = up vs last session, ash = down.
 */
@Composable
fun ProgressChart(points: List<Pair<Long, Double>>, unit: String, modifier: Modifier = Modifier) {
    if (points.size < 2) {
        EmptyNote("Log this on two different days to see your ups and downs.")
        return
    }
    val draw = appearProgress(750, key = points)
    val ceiling = remember(points) {
        var best = Double.NEGATIVE_INFINITY
        points.map { (_, v) -> best = maxOf(best, v); best }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Canvas(Modifier.weight(1f).height(120.dp)) {
                val minV = points.minOf { it.second }
                val maxV = points.maxOf { it.second }
                val pad = (maxV - minV).coerceAtLeast(1.0) * 0.18
                val lo = minV - pad
                val hi = maxV + pad
                val minX = points.first().first
                val spanX = (points.last().first - minX).coerceAtLeast(1)
                val inset = 6.dp.toPx()
                fun x(day: Long) = inset + (day - minX).toFloat() / spanX * (size.width - 2 * inset)
                fun y(v: Double) = (size.height - ((v - lo) / (hi - lo)) * size.height).toFloat()
                val revealX = inset + draw * (size.width - 2 * inset)

                listOf(0.25f, 0.5f, 0.75f).forEach { f ->
                    drawLine(RageColors.Scar, Offset(0f, size.height * f), Offset(size.width, size.height * f), 1.dp.toPx())
                }
                clipRect(right = revealX + 1f) {
                    // PR ceiling as a dashed step line
                    val step = Path()
                    points.forEachIndexed { i, (d, _) ->
                        val yy = y(ceiling[i])
                        if (i == 0) step.moveTo(x(d), yy) else {
                            step.lineTo(x(d), y(ceiling[i - 1]))
                            step.lineTo(x(d), yy)
                        }
                    }
                    drawPath(
                        step, RageColors.Gold.copy(alpha = 0.7f),
                        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))),
                    )
                    // real sessions
                    val line = Path()
                    points.forEachIndexed { i, (d, v) -> if (i == 0) line.moveTo(x(d), y(v)) else line.lineTo(x(d), y(v)) }
                    val fill = Path().apply {
                        addPath(line)
                        lineTo(x(points.last().first), size.height)
                        lineTo(x(points.first().first), size.height)
                        close()
                    }
                    drawPath(fill, Brush.verticalGradient(listOf(RageColors.Maroon.copy(alpha = 0.45f), Color.Transparent)))
                    drawPath(line, RageColors.Rage, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                points.forEachIndexed { i, (d, v) ->
                    if (x(d) > revealX) return@forEachIndexed
                    val isPr = i == 0 || v > ceiling[i - 1] + 1e-9
                    val color = when {
                        isPr -> RageColors.Gold
                        v >= points[i - 1].second -> RageColors.Bone
                        else -> RageColors.Ash
                    }
                    if (isPr) drawCircle(RageColors.Gold.copy(alpha = 0.25f), 7.dp.toPx(), Offset(x(d), y(v)))
                    drawCircle(RageColors.Void, 4.dp.toPx(), Offset(x(d), y(v)))
                    drawCircle(color, 3.dp.toPx(), Offset(x(d), y(v)))
                }
            }
            Column(Modifier.height(120.dp).padding(start = 6.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Text(points.maxOf { it.second }.short(), style = RageType.Caption, color = RageColors.Ash)
                Text(unit, style = RageType.Caption, color = RageColors.Ash)
                Text(points.minOf { it.second }.short(), style = RageType.Caption, color = RageColors.Ash)
            }
        }
        val first = points.first().first
        val last = points.last().first
        Row(Modifier.fillMaxWidth().padding(end = 28.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(0.0, 0.5, 1.0).forEach { f ->
                val d = LocalDate.ofEpochDay(first + ((last - first) * f).toLong())
                Text(d.format(ShortDate), style = RageType.Caption, color = RageColors.Ash)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(RageColors.Gold, "PR")
            LegendDot(RageColors.Bone, "Up")
            LegendDot(RageColors.Ash, "Down")
            Text("- - best so far", style = RageType.Caption, color = RageColors.Gold.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
        Text(label, style = RageType.Caption, color = RageColors.Ash)
    }
}

private fun Double.short(): String = if (this % 1.0 == 0.0) toInt().toString() else oneDecimal()
