package com.d3nver.rage.ui.lottie

import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.provider.Settings
import androidx.annotation.RawRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import com.d3nver.rage.R
import com.d3nver.rage.domain.MascotBrain.Mood
import com.d3nver.rage.domain.Muscle
import com.d3nver.rage.domain.SoldierLook
import com.d3nver.rage.ui.soldier.SoldierPose

/*
 * The Rage Lottie library: every animation the app can play, by name.
 * The files live in res/raw and are drawn by tools/lottie/build.py.
 */

enum class RageIcon(@param:RawRes val raw: Int) {
    Home(R.raw.icon_home),
    Progress(R.raw.icon_progress),
    Tools(R.raw.icon_tools),
    Train(R.raw.icon_train),
    Lifts(R.raw.icon_lifts),
    Food(R.raw.icon_food),
    Flame(R.raw.icon_flame),
    Scale(R.raw.icon_scale),
    Trash(R.raw.icon_trash),
    Lock(R.raw.icon_lock),
    Medal(R.raw.icon_medal),
    Run(R.raw.icon_run),
    Ride(R.raw.icon_ride),
    Swim(R.raw.icon_swim),
    Hiit(R.raw.icon_hiit),
    Mobility(R.raw.icon_mobility),
    Other(R.raw.icon_other),
    Book(R.raw.icon_book),
    Moon(R.raw.icon_moon),
    Flask(R.raw.icon_flask),
    SplitHome(R.raw.icon_split_home),
    SplitCalis1(R.raw.icon_split_calis_1),
    SplitCalis2(R.raw.icon_split_calis_2),
    SplitCalis3(R.raw.icon_split_calis_3),
    SplitFullBody(R.raw.icon_split_full_body),
    SplitUpperLower(R.raw.icon_split_upper_lower),
    SplitPpl(R.raw.icon_split_ppl),
    SplitPplul(R.raw.icon_split_pplul),
    SplitArnold(R.raw.icon_split_arnold),
    SplitBatman(R.raw.icon_split_batman),
    SplitBro(R.raw.icon_split_bro),
    SplitArmy(R.raw.icon_split_army),
    SplitSpartan(R.raw.icon_split_spartan),
    SplitTorsoLimbs(R.raw.icon_split_torso_limbs),
    SplitFrontBack(R.raw.icon_split_front_back),
    SplitPushPull(R.raw.icon_split_push_pull),
    Split421(R.raw.icon_split_421),
    Split321(R.raw.icon_split_321);

    companion object {
        fun forWorkout(type: String): RageIcon = when (type) {
            "Strength" -> Train
            "Run" -> Run
            "Ride" -> Ride
            "Swim" -> Swim
            "HIIT" -> Hiit
            "Mobility" -> Mobility
            else -> Other
        }

        fun forSplit(id: String): RageIcon = when (id) {
            "home" -> SplitHome
            "calis_1" -> SplitCalis1
            "calis_2" -> SplitCalis2
            "calis_3" -> SplitCalis3
            "full_body" -> SplitFullBody
            "upper_lower" -> SplitUpperLower
            "ppl" -> SplitPpl
            "pplul" -> SplitPplul
            "arnold" -> SplitArnold
            "batman" -> SplitBatman
            "bro" -> SplitBro
            "army" -> SplitArmy
            "spartan" -> SplitSpartan
            "torso_limbs" -> SplitTorsoLimbs
            "front_back" -> SplitFrontBack
            "push_pull" -> SplitPushPull
            "421" -> Split421
            "321" -> Split321
            else -> Train
        }
    }
}

@RawRes
fun Muscle.raw(): Int = when (this) {
    Muscle.Chest -> R.raw.muscle_chest
    Muscle.Shoulders -> R.raw.muscle_shoulders
    Muscle.Biceps -> R.raw.muscle_biceps
    Muscle.Triceps -> R.raw.muscle_triceps
    Muscle.Forearms -> R.raw.muscle_forearms
    Muscle.Abs -> R.raw.muscle_abs
    Muscle.Traps -> R.raw.muscle_traps
    Muscle.Lats -> R.raw.muscle_lats
    Muscle.LowerBack -> R.raw.muscle_lower_back
    Muscle.Glutes -> R.raw.muscle_glutes
    Muscle.Quads -> R.raw.muscle_quads
    Muscle.Hamstrings -> R.raw.muscle_hamstrings
    Muscle.Calves -> R.raw.muscle_calves
    Muscle.UpperChest -> R.raw.muscle_upper_chest
    Muscle.LowerChest -> R.raw.muscle_lower_chest
    Muscle.FrontDelts -> R.raw.muscle_front_delts
    Muscle.SideDelts -> R.raw.muscle_side_delts
    Muscle.RearDelts -> R.raw.muscle_rear_delts
    Muscle.TricepsLong -> R.raw.muscle_triceps_long
    Muscle.Obliques -> R.raw.muscle_obliques
    Muscle.MidBack -> R.raw.muscle_mid_back
    Muscle.Adductors -> R.raw.muscle_adductors
    Muscle.SideGlutes -> R.raw.muscle_side_glutes
    Muscle.Shins -> R.raw.muscle_shins
    Muscle.Soleus -> R.raw.muscle_soleus
    Muscle.Neck -> R.raw.muscle_neck
}

/** False when "Remove animations" is on in the phone's settings: everything then holds still. */
@Composable
fun motionOn(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
}

/** Loops a file. Keeps showing the old one until the next has loaded, so it never blinks. */
@Composable
private fun LoopingLottie(@RawRes raw: Int, modifier: Modifier) {
    val loaded by rememberLottieComposition(LottieCompositionSpec.RawRes(raw))
    var shown by remember { mutableStateOf<LottieComposition?>(null) }
    LaunchedEffect(loaded) { if (loaded != null) shown = loaded }
    val progress by animateLottieCompositionAsState(
        shown,
        isPlaying = motionOn(),
        iterations = LottieConstants.IterateForever,
    )
    LottieAnimation(shown, { progress }, modifier)
}

/** The Helm Soldier in one of his moods, played from the character sheets. Gives a small hop each time [mood] changes. */
@Composable
fun Mascot(mood: Mood, height: Dp, modifier: Modifier = Modifier) {
    val hop = remember { Animatable(1f) }
    var last by remember { mutableStateOf(mood) }
    LaunchedEffect(mood) {
        if (last == mood) return@LaunchedEffect
        last = mood
        hop.snapTo(0.9f)
        hop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }
    SoldierPose(
        SoldierLook.drawing(mood), height,
        modifier
            .graphicsLayer {
                scaleY = hop.value
                transformOrigin = TransformOrigin(0.5f, 0.95f) // squashes toward its feet
            },
    )
}

/** Front or back body with one muscle pulsing red. */
@Composable
fun MuscleMap(muscle: Muscle, height: Dp, modifier: Modifier = Modifier) {
    LoopingLottie(
        muscle.raw(),
        modifier.height(height).aspectRatio(160f / 288f).semantics { contentDescription = muscle.label },
    )
}

/**
 * One icon in one color. It rests until [plays] goes up, then moves once.
 * Pass null as [description] when a label next to it already says the same.
 */
@Composable
fun LottieIcon(
    icon: RageIcon,
    description: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    plays: Int = 0,
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(icon.raw))
    val anim = rememberLottieAnimatable()
    val motion = motionOn()
    var played by remember { mutableIntStateOf(0) }
    LaunchedEffect(composition, plays) {
        val c = composition ?: return@LaunchedEffect
        if (motion && plays != played) anim.animate(c, initialProgress = 0f)
        played = plays
        anim.snapTo(c, 0f)
    }
    val colors = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(
            LottieProperty.COLOR_FILTER,
            PorterDuffColorFilter(tint.toArgb(), PorterDuff.Mode.SRC_ATOP),
            "**",
        ),
    )
    LottieAnimation(
        composition,
        { anim.progress },
        modifier
            .size(size)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        dynamicProperties = colors,
    )
}
