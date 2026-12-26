package com.d3nver.rage.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.d3nver.rage.ui.lottie.LottieIcon
import com.d3nver.rage.ui.lottie.RageIcon
import com.d3nver.rage.ui.lottie.motionOn
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d3nver.rage.R
import com.d3nver.rage.ui.theme.RageColors
import com.d3nver.rage.ui.theme.RageType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.random.Random

val ShortDate: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
val LongDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

fun Double.oneDecimal(): String = String.format(Locale.US, "%.1f", this)
fun Int.grouped(): String = String.format(Locale.US, "%,d", this)
fun String.toNumberOrNull(): Double? = trim().replace(',', '.').toDoubleOrNull()

/** Primary button: blood red, bone text, red glow. */
@Composable
fun RageButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = R.drawable.ic_plus,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val glow by animateDpAsState(if (enabled) 10.dp else 0.dp, label = "glow")
    Row(
        modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .shadow(glow, shape, ambientColor = RageColors.Rage, spotColor = RageColors.Rage)
            .clip(shape)
            .background(if (enabled) RageColors.Blood else RageColors.Scar)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, enabled = enabled) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            Icon(painterResource(iconRes), null, tint = RageColors.Bone, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = RageType.Button, color = RageColors.Bone)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = RageType.H1, color = RageColors.Bone, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = RageType.BodyS, color = RageColors.Ash)
    }
}

data class Stat(val value: String, val label: String, val color: Color = RageColors.Bone)

/** Numbers side by side with thin lines between them. */
@Composable
fun StatStrip(stats: List<Stat>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        stats.forEachIndexed { i, s ->
            if (i > 0) {
                Box(Modifier.width(1.dp).fillMaxHeight().background(RageColors.Bone.copy(alpha = 0.16f)))
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                Text(s.value, style = RageType.NumberM.copy(fontSize = 24.sp), color = s.color, maxLines = 1)
                Text(s.label, style = RageType.BodyS, color = RageColors.Ash)
            }
        }
    }
}

/** Pill chip: bone when selected, otherwise just an outline. */
@Composable
fun RageChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val bg by animateColorAsState(if (selected) RageColors.Bone else RageColors.Void, label = "chipBg")
    val fg by animateColorAsState(if (selected) RageColors.Void else RageColors.Bone, label = "chipFg")
    val border by animateColorAsState(if (selected) RageColors.Bone else RageColors.Scar, label = "chipBorder")
    Box(
        Modifier
            .pressScale(interaction, 0.92f)
            .clip(shape)
            .background(bg)
            .border(BorderStroke(1.dp, border), shape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .heightIn(min = 40.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = RageType.Chip, color = fg)
    }
}

@Composable
fun GoldBadge(text: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(RageColors.Gold)
            .padding(horizontal = 6.dp, vertical = 1.dp)
    ) { Text(text, style = RageType.LabelSmall.copy(letterSpacing = 0.88.sp), color = RageColors.Void) }
}

/** Plain list row with a thin line under it: title and subtitle left, number right. */
@Composable
fun LogRow(title: String, subtitle: String?, value: String, unit: String, onClick: () -> Unit) {
    Column(Modifier.background(RageColors.Void).clickable(onClick = onClick).padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = RageType.CardTitle, color = RageColors.Bone, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, style = RageType.BodyS, color = RageColors.Ash, maxLines = 1)
            }
            Text(value, style = RageType.NumberM, color = RageColors.Bone, modifier = Modifier.padding(start = 12.dp))
            Text(unit, style = RageType.BodyS, color = RageColors.Ash, modifier = Modifier.padding(start = 5.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(RageColors.Scar.copy(alpha = 0.6f)))
    }
}

/** ‹ Sat, Dec 13 › stepper. You can't pick a day in the future. */
@Composable
fun DayStepper(day: LocalDate, onChange: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val today = remember { LocalDate.now() }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onChange(day.minusDays(1)) }) {
            Icon(painterResource(R.drawable.ic_chevron_left), "Previous day", tint = RageColors.Bone)
        }
        Text(
            when (day) {
                today -> "Today"
                today.minusDays(1) -> "Yesterday"
                else -> day.format(LongDate)
            },
            style = RageType.CardTitle,
            color = RageColors.Bone,
            maxLines = 1,
        )
        IconButton(onClick = { onChange(day.plusDays(1)) }, enabled = day < today) {
            Icon(
                painterResource(R.drawable.ic_chevron_right), "Next day",
                tint = RageColors.Bone.copy(alpha = if (day < today) 1f else 0.3f),
            )
        }
    }
}

@Composable
fun RageTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    suffix: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        suffix = suffix?.let { { Text(it, color = RageColors.Ash) } },
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RageColors.Rage,
            unfocusedBorderColor = RageColors.Scar,
            focusedLabelColor = RageColors.Bone,
            unfocusedLabelColor = RageColors.Ash,
            cursorColor = RageColors.Rage,
            focusedTextColor = RageColors.Bone,
            unfocusedTextColor = RageColors.Bone,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Dialog shell in Rage colors with a Save + Cancel button. */
@Composable
fun RageDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RageColors.Coal,
        titleContentColor = RageColors.Bone,
        textContentColor = RageColors.Bone,
        title = { Text(title, style = RageType.H1) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content) },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = confirmEnabled) {
                Text(confirmText, style = RageType.Button.copy(fontSize = RageType.Chip.fontSize), color = if (confirmEnabled) RageColors.Rage else RageColors.Scar)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = RageColors.Ash) }
        },
    )
}

@Composable
fun ConfirmDeleteDialog(what: String, onDismiss: () -> Unit, onDelete: () -> Unit) {
    RageDialog(
        title = "Delete entry?",
        onDismiss = onDismiss,
        confirmText = "DELETE",
        confirmEnabled = true,
        onConfirm = { onDelete(); onDismiss() },
    ) {
        Text(what, style = RageType.BodyM, color = RageColors.Ash)
    }
}

@Composable
fun EmptyNote(text: String) {
    Text(
        text,
        style = RageType.BodyS,
        color = RageColors.Ash,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

enum class Tab(val label: String, val icon: RageIcon) {
    Home("Home", RageIcon.Home),
    Train("Train", RageIcon.Train),
    Prs("Lifts", RageIcon.Lifts),
    Food("Food", RageIcon.Food),
}

/** Height of the bottom bar, without the phone's own navigation area under it. */
val BottomBarHeight = 84.dp

/**
 * Bottom bar: two tabs, the + button, two tabs. The + sits fully inside the bar,
 * so it can never cover what is on the page.
 */
@Composable
fun BottomNav(selected: Tab?, fabOpen: Boolean, onFab: () -> Unit, onSelect: (Tab) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth().background(RageColors.Coal).tourTarget("nav")) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(RageColors.Scar))
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().height(BottomBarHeight).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEachIndexed { index, tab ->
                if (index == 2) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Fab(open = fabOpen) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onFab()
                        }
                    }
                }
                NavItem(tab, tab == selected, Modifier.weight(1f)) {
                    if (tab != selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(tab)
                }
            }
        }
    }
}

@Composable
private fun NavItem(tab: Tab, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pill by animateFloatAsState(if (active) 1f else 0f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium), label = "pill")
    val tint by animateColorAsState(if (active) RageColors.Bone else RageColors.Ash, label = "navTint")
    var plays by remember { mutableIntStateOf(0) }
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxHeight()
            .pressScale(interaction, 0.92f)
            .clip(RoundedCornerShape(16.dp))
            .selectable(active, interaction, LocalIndication.current, role = Role.Tab) { plays++; onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.size(52.dp, 32.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { scaleX = pill; alpha = pill.coerceIn(0f, 1f) }
                    .background(RageColors.Blood, CircleShape)
            )
            LottieIcon(tab.icon, null, tint, plays = plays)
        }
        Text(tab.label, style = RageType.Nav, color = tint)
    }
}

@Composable
private fun Fab(open: Boolean, onClick: () -> Unit) {
    val rotation by animateFloatAsState(if (open) 135f else 0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium), label = "fabRot")
    val bg by animateColorAsState(if (open) RageColors.Scar else RageColors.Blood, label = "fabBg")
    val interaction = remember { MutableInteractionSource() }
    val motion = motionOn()
    // eight sparks fly out each time the menu opens, but stay inside the bar
    val spark = remember { Animatable(1f) }
    LaunchedEffect(open) { if (open && motion) { spark.snapTo(0f); spark.animateTo(1f, tween(380)) } }
    Box(
        Modifier
            .size(60.dp)
            .tourTarget("fab")
            .drawBehind {
                val t = spark.value
                if (t < 1f) repeat(8) { i ->
                    val a = Math.PI / 4 * i + 0.4
                    val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                    val r = size.minDimension / 2 + 10.dp.toPx() * t
                    drawLine(RageColors.Amber.copy(alpha = 1f - t), center + dir * (r - 5.dp.toPx()), center + dir * r, 2.5.dp.toPx(), StrokeCap.Round)
                }
            }
            .pressScale(interaction, 0.88f)
            .clip(CircleShape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_plus), if (open) "Close" else "Log something",
            tint = RageColors.Bone,
            modifier = Modifier.size(28.dp).graphicsLayer { rotationZ = rotation },
        )
    }
}
