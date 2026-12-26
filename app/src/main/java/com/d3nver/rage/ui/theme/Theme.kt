package com.d3nver.rage.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.d3nver.rage.R

/** "Rage Colors" from the Figma file. */
object RageColors {
    val Void = Color(0xFF0B0909)
    val Coal = Color(0xFF151112)
    val Ember = Color(0xFF1F1718)
    val Scar = Color(0xFF3A2A2C)
    val MaroonDeep = Color(0xFF4A0E12)
    val Maroon = Color(0xFF7A1419)
    val Blood = Color(0xFFB3141B)   // primary buttons
    val Rage = Color(0xFFE3192B)
    val Neon = Color(0xFFFF3B47)
    val Gold = Color(0xFFF5B700)    // PRs and streak only
    val Amber = Color(0xFFFF8A00)
    val Bone = Color(0xFFF2ECE4)    // main text
    val Ash = Color(0xFFA89A9B)     // secondary text
    val Steel = Color(0xFFC4B5A6)   // shaded side of bone objects
    val White = Color(0xFFFFFFFF)   // borders

    /** Color of a day in the training log: rest, then light yellow to deep red (Load.Level). */
    val Heat = listOf(Ember, Color(0xFFFFE08A), Color(0xFFFFB52E), Color(0xFFFF7A1A), Color(0xFFEB3B1E), Color(0xFFB80F1C))

    /** Text or icon color that stays readable on Heat[level]. */
    fun onHeat(level: Int): Color = if (level in 1..3) Void else Bone

    /** Backdrop of the log form: the harder the session, the brighter the red. */
    val Effort = listOf(MaroonDeep, Maroon, Blood, Rage)
}

val RubikDistressed = FontFamily(Font(R.font.rubik_distressed))
val Anton = FontFamily(Font(R.font.anton))
val Barlow = FontFamily(
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
)
val BarlowCondensed = FontFamily(
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_extrabold_italic, FontWeight.ExtraBold, FontStyle.Italic),
)
val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
)

/** Text styles named after the Figma "type/..." styles. Grunge font = titles only. */
object RageType {
    val DisplayXL = TextStyle(fontFamily = RubikDistressed, fontSize = 56.sp)
    val DisplayL = TextStyle(fontFamily = RubikDistressed, fontSize = 40.sp)
    val H1 = TextStyle(
        fontFamily = BarlowCondensed, fontWeight = FontWeight.ExtraBold,
        fontStyle = FontStyle.Italic, fontSize = 24.sp,
    )
    val Button = H1.copy(fontSize = 20.sp, letterSpacing = 1.2.sp)
    val Subtitle = TextStyle(
        fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold,
        fontSize = 13.sp, letterSpacing = 2.6.sp,
    )
    val LabelCaps = Subtitle.copy(fontSize = 12.sp, letterSpacing = 1.44.sp)
    val LabelSmall = Subtitle.copy(fontSize = 11.sp, letterSpacing = 1.1.sp)
    val Nav = Subtitle.copy(fontSize = 13.sp, letterSpacing = 0.78.sp)
    val CardTitle = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    val Chip = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    val BodyM = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.Normal, fontSize = 15.sp)
    val BodyS = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.Medium, fontSize = 13.sp)
    val Label = Chip.copy(fontSize = 15.sp)
    val Bubble = Label.copy(lineHeight = 19.sp)
    val SceneLine = TextStyle(
        fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold,
        fontSize = 15.sp, letterSpacing = 0.8.sp,
    )
    val SceneH = H1.copy(fontSize = 30.sp)
    val Caption = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.Medium, fontSize = 11.sp)
    val NumberXL = TextStyle(
        fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold,
        fontSize = 40.sp, letterSpacing = (-0.8).sp,
    )
    val NumberM = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 20.sp)
    val Streak = TextStyle(fontFamily = Anton, fontSize = 48.sp)
}

private val scheme = darkColorScheme(
    primary = RageColors.Blood,
    onPrimary = RageColors.Bone,
    secondary = RageColors.Gold,
    onSecondary = RageColors.Void,
    tertiary = RageColors.Amber,
    background = RageColors.Void,
    onBackground = RageColors.Bone,
    surface = RageColors.Coal,
    onSurface = RageColors.Bone,
    surfaceVariant = RageColors.Ember,
    onSurfaceVariant = RageColors.Ash,
    surfaceContainer = RageColors.Coal,
    surfaceContainerHigh = RageColors.Ember,
    surfaceContainerHighest = RageColors.Ember,
    outline = RageColors.Scar,
    outlineVariant = RageColors.Scar,
    error = RageColors.Neon,
)

private val typography = Typography(
    bodyLarge = RageType.BodyM,
    bodyMedium = RageType.BodyS,
    bodySmall = RageType.Caption,
    labelLarge = RageType.Chip,
    titleLarge = RageType.H1,
    titleMedium = RageType.CardTitle,
    headlineSmall = RageType.H1.copy(fontSize = 26.sp),
)

@Composable
fun RageTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
