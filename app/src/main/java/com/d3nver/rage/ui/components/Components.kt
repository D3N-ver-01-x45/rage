package com.d3nver.rage.ui.components

import androidx.compose.foundation.BorderStroke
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

/**
 * Screen header from the Figma "header" frame: diagonal dry-brush strokes and
 * splatter behind a Rubik Distressed title, gold subtitle, lock button on the right.
 */
@Composable
fun BrushHeader(
    title: String,
    subtitle: String,
    onLock: () -> Unit,
    modifier: Modifier = Modifier,
    seed: Int = 7,
    leading: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(96.dp)
            .clipToBounds()
    ) {
        BrushStrokes(seed, Modifier.matchParentSize())
        Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            if (leading != null) leading()
            Text(title, style = RageType.DisplayL, color = RageColors.Bone, maxLines = 1)
        }
        Text(
            subtitle,
            style = RageType.Subtitle,
            color = RageColors.Gold,
            modifier = Modifier.padding(start = 2.dp, top = 70.dp),
            maxLines = 1,
        )
        IconButton(onClick = onLock, modifier = Modifier.align(Alignment.TopEnd).padding(top = 18.dp).tourTarget("lock")) {
            Icon(painterResource(R.drawable.ic_lock), contentDescription = "Lock now", tint = RageColors.Bone)
        }
    }
}

/** Procedural version of the Figma brush: same palette, same up-right lean. */
@Composable
fun BrushStrokes(seed: Int, modifier: Modifier = Modifier) {
    val palette = listOf(RageColors.MaroonDeep, RageColors.Maroon, RageColors.Blood)
    Canvas(modifier) {
        val rnd = Random(seed)
        val w = size.width
        val h = size.height
        repeat(9) {
            val color = palette[rnd.nextInt(palette.size)]
            val alpha = 0.45f + rnd.nextFloat() * 0.4f
            val startX = -0.5f * w + rnd.nextFloat() * 1.1f * w
            val startY = h * (1.05f + rnd.nextFloat() * 0.6f)
            val length = w * (0.5f + rnd.nextFloat() * 0.5f)
            val endX = startX + length
            val endY = startY - length * (0.45f + rnd.nextFloat() * 0.15f)
            val thick = (5f + rnd.nextFloat() * 12f) * density
            // tapered parallelogram = one dry brush stroke
            val dx = endX - startX
            val dy = endY - startY
            val len = kotlin.math.sqrt(dx * dx + dy * dy)
            val nx = -dy / len
            val ny = dx / len
            val path = Path().apply {
                moveTo(startX, startY)
                lineTo(startX + dx * 0.15f + nx * thick, startY + dy * 0.15f + ny * thick)
                lineTo(startX + dx * 0.85f + nx * thick * 0.7f, startY + dy * 0.85f + ny * thick * 0.7f)
                lineTo(endX, endY)
                lineTo(startX + dx * 0.6f - nx * thick * 0.4f, startY + dy * 0.6f - ny * thick * 0.4f)
                close()
            }
            drawPath(path, color.copy(alpha = alpha * 0.75f))
        }
        repeat(36) {
            val c = if (rnd.nextBoolean()) RageColors.Rage else RageColors.Gold
            drawCircle(
                color = c.copy(alpha = 0.55f),
                radius = (0.6f + rnd.nextFloat() * 1.6f) * density,
                center = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h),
            )
        }
    }
}

/** Primary button: blood red, bone text, red glow. */
@Composable
fun RageButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = R.drawable.ic_plus,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(12.dp)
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
fun RageCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(RageColors.Coal)
            .border(1.dp, RageColors.Scar, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = RageType.H1, color = RageColors.Bone, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = RageType.LabelCaps, color = RageColors.Ash)
    }
}

@Composable
fun RowScope.StatTile(value: String, label: String, valueColor: Color = RageColors.Bone, onClick: (() -> Unit)? = null) {
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(RageColors.Ember)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(value, style = RageType.NumberM, color = valueColor, maxLines = 1)
        Text(label, style = RageType.LabelSmall, color = RageColors.Ash, maxLines = 1)
    }
}

/** Pill chip from the PR screen: selected = blood, otherwise ember with a scar border. */
@Composable
fun RageChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val bg by animateColorAsState(if (selected) RageColors.Blood else RageColors.Ember, label = "chipBg")
    val fg by animateColorAsState(if (selected) RageColors.Bone else RageColors.Ash, label = "chipFg")
    val border by animateColorAsState(if (selected) RageColors.Blood else RageColors.Scar, label = "chipBorder")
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
            .padding(horizontal = 14.dp, vertical = 7.dp)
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

/** List row used for PRs, food, workouts and weights: title + subtitle left, number right. */
@Composable
fun DataRow(
    title: String,
    subtitle: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    valueColor: Color = RageColors.Bone,
    badge: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(RageColors.Ember)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = RageType.CardTitle, color = RageColors.Bone, maxLines = 1)
                if (badge != null) GoldBadge(badge)
            }
            Text(subtitle, style = RageType.BodyS, color = RageColors.Ash, maxLines = 1)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(value, style = RageType.NumberM, color = valueColor)
            Text(unit, style = RageType.LabelSmall, color = RageColors.Ash)
        }
    }
}

/** ‹ Sat, Dec 13 › stepper. You can't pick a day in the future. */
@Composable
fun DayStepper(day: LocalDate, onChange: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val today = remember { LocalDate.now() }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onChange(day.plusDays(1)) }, enabled = day < today) {
            Icon(
                painterResource(R.drawable.ic_chevron_right), "Next day",
                tint = if (day < today) RageColors.Bone else RageColors.Scar,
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
    )
}

enum class Tab(val label: String, val icon: Int) {
    Home("Home", R.drawable.ic_home),
    Train("Train", R.drawable.ic_train),
    Prs("PRs", R.drawable.ic_prs),
    Food("Food", R.drawable.ic_food),
}

/**
 * Bottom bar: two tabs, a raised + button in the middle, two tabs.
 * The + turns into an x while the quick-log menu is open.
 */
@Composable
fun BottomNav(selected: Tab?, fabOpen: Boolean, onFab: () -> Unit, onSelect: (Tab) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().background(RageColors.Coal).tourTarget("nav")) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(RageColors.Scar))
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Tab.entries.forEachIndexed { index, tab ->
                    if (index == 2) Spacer(Modifier.width(72.dp))
                    NavItem(tab, tab == selected) {
                        if (tab != selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(tab)
                    }
                }
            }
        }
        Fab(open = fabOpen, modifier = Modifier.align(Alignment.TopCenter).offset(y = (-18).dp)) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onFab()
        }
    }
}

@Composable
private fun NavItem(tab: Tab, active: Boolean, onClick: () -> Unit) {
    val indicatorW by animateDpAsState(if (active) 24.dp else 0.dp, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium), label = "ind")
    val iconTint by animateColorAsState(if (active) RageColors.Rage else RageColors.Ash, label = "navIcon")
    val labelColor by animateColorAsState(if (active) RageColors.Bone else RageColors.Ash, label = "navLabel")
    val lift by animateDpAsState(if (active) (-2).dp else 0.dp, label = "navLift")
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .width(68.dp)
            .pressScale(interaction, 0.9f)
            .clip(RoundedCornerShape(8.dp))
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier
                .width(indicatorW)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(RageColors.Rage)
        )
        Spacer(Modifier.height(6.dp))
        Icon(painterResource(tab.icon), tab.label, tint = iconTint, modifier = Modifier.size(24.dp).offset(y = lift))
        Text(tab.label, style = RageType.Nav, color = labelColor)
    }
}

@Composable
private fun Fab(open: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val rotation by animateFloatAsState(if (open) 135f else 0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium), label = "fabRot")
    val bg by animateColorAsState(if (open) RageColors.Ember else RageColors.Blood, label = "fabBg")
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .tourTarget("fab")
            .size(60.dp)
            .pressScale(interaction, 0.88f)
            .shadow(14.dp, CircleShape, ambientColor = RageColors.Rage, spotColor = RageColors.Rage)
            .clip(CircleShape)
            .background(bg)
            .border(2.dp, RageColors.Void, CircleShape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_plus), if (open) "Close" else "Log something",
            tint = RageColors.Bone,
            modifier = Modifier.size(28.dp).graphicsLayer { rotationZ = rotation },
        )
    }
}
