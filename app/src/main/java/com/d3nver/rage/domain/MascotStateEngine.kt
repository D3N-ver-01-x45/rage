package com.d3nver.rage.domain

import com.d3nver.rage.data.DayKcal
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import kotlin.math.exp
import kotlin.math.pow

/** The body you start from. The numbers are how the soldier looks on day one, 0 to 1. */
enum class BodyType(val label: String, val note: String, val upper: Float, val lower: Float, val belly: Float) {
    Ectomorph("Thin", "Ectomorph: light frame, hard to gain", 0f, 0.05f, 0f),
    SkinnyFat("Skinny fat", "Thin arms and legs, soft middle", 0.12f, 0.15f, 0.4f),
    Endomorph("Stocky", "Endomorph: wide frame, gains easily", 0.42f, 0.5f, 0.65f),
    Toned("Toned", "Trained before, muscles show", 0.55f, 0.55f, 0f);

    companion object {
        fun of(name: String?): BodyType = entries.firstOrNull { it.name == name } ?: Ectomorph
    }
}

/** What the soldier's body looks like right now. Every score runs from 0 to 1 and moves on its own. */
data class BodyScores(
    val upperBodyMass: Float,
    val lowerBodyMass: Float,
    val bellyFullness: Float,
    val energyLevel: Float,
)

/** One-shot animations. A higher [priority] interrupts a lower one; a lower one waits its turn. */
enum class Reaction(val priority: Int, val millis: Long) {
    HYDRATING(1, 2600),
    EATING(2, 3000),
    FULL_BURP(3, 3200),
    WEAK_DIZZY(4, 3200),
    NEW_PR_ROAR(5, 3400),
    /** The back-season wings appear. */
    WING_UNLOCK(6, 3600),
}

/** The waiting line for reactions. Pure logic: whoever owns it calls [finish] when [current] has played. */
class ReactionLine {
    var current: Reaction? = null
        private set
    private val waiting = mutableListOf<Reaction>()

    /** Returns true when [reaction] starts right now. */
    fun offer(reaction: Reaction): Boolean {
        val now = current
        if (now == null || reaction.priority > now.priority) {
            current = reaction
            return true
        }
        if (reaction != now && reaction !in waiting) waiting += reaction
        return false
    }

    /** Ends the current reaction and returns the next one, or null to go back to idling. */
    fun finish(): Reaction? {
        current = waiting.maxByOrNull { it.priority }?.also { waiting -= it }
        return current
    }
}

/**
 * Turns your logs into a body. This is game feedback, not a measurement: the curves below are
 * our own picks, tuned so that steady training shows within weeks and skipped legs stay thin.
 */
object MascotStateEngine {

    data class Log(
        val today: Long,
        /** Hour of the day, 0 to 23, so water is compared with what's fair by now. */
        val hour: Int,
        val type: BodyType,
        /** The day you picked your starting body. */
        val startDay: Long,
        val heightCm: Double?,
        val weightKg: Double?,
        val lifts: List<LiftSet>,
        val workouts: List<Workout>,
        /** Calories per day, only for days with food logged. */
        val kcal: List<DayKcal>,
        val kcalTarget: Int?,
        val waterMl: Int,
        /** False until the first glass was ever logged: then water doesn't count for or against you. */
        val tracksWater: Boolean,
        val restAdvised: Boolean,
    )

    private val upperMuscles = setOf(
        Muscle.Chest, Muscle.Shoulders, Muscle.Biceps, Muscle.Triceps, Muscle.Forearms, Muscle.Traps, Muscle.Lats, Muscle.MidBack,
    )
    private val lowerMuscles = setOf(
        Muscle.Glutes, Muscle.Quads, Muscle.Hamstrings, Muscle.Calves, Muscle.Adductors, Muscle.Shins,
    )

    /** Training fades with a half-life of four weeks. */
    private const val HALF_LIFE = 28.0
    /** About 12 good sets a week, kept up, brings a region to two thirds. */
    private const val SETS_FOR_TWO_THIRDS = 65.0
    private const val RUN_MINUTES_PER_SET = 10.0

    fun scores(log: Log): BodyScores {
        val start = start(log.type, log.heightCm, log.weightKg)
        return BodyScores(
            upperBodyMass = mass(start.upperBodyMass, log) { setsFor(it, upperMuscles) },
            lowerBodyMass = mass(start.lowerBodyMass, log, cardio = true) { setsFor(it, lowerMuscles) },
            bellyFullness = belly(start.bellyFullness, log),
            energyLevel = energy(log),
        )
    }

    /** The onboarding preview: a preset, nudged by height and weight. */
    fun start(type: BodyType, heightCm: Double?, weightKg: Double?): BodyScores {
        val nudge = if (heightCm == null || weightKg == null || heightCm < 100) 0f else {
            // relative weight, used only to shape the drawing: 0 at a middle build
            ((weightKg / (heightCm / 100).pow(2) - 22.5) / 14).toFloat().coerceIn(-0.25f, 0.45f)
        }
        val frame = nudge * 0.35f
        return BodyScores(
            (type.upper + frame).coerceIn(0f, 1f),
            (type.lower + frame).coerceIn(0f, 1f),
            (type.belly + if (type == BodyType.Toned) 0f else nudge).coerceIn(0f, 1f),
            0.8f,
        )
    }

    /** How much one set of this lift trains a region: 1 when it is the target, half when it helps. */
    private fun setsFor(set: LiftSet, region: Set<Muscle>): Double {
        val exercise = Exercises.find(set.lift) ?: return 0.0
        return when {
            exercise.primary.main in region -> 1.0
            exercise.secondary.any { it.main in region } -> 0.5
            else -> 0.0
        }
    }

    private fun mass(start: Float, log: Log, cardio: Boolean = false, sets: (LiftSet) -> Double): Float {
        var trained = 0.0
        var last = log.startDay
        fun count(day: Long, amount: Double) {
            if (amount <= 0 || day > log.today) return
            trained += amount * 0.5.pow((log.today - day) / HALF_LIFE)
            if (day > last) last = day
        }
        log.lifts.forEach { count(it.day, sets(it)) }
        if (cardio) log.workouts.forEach { w ->
            val share = when (w.type) { "Run" -> 1.0; "Ride" -> 0.7; "HIIT" -> 0.5; else -> 0.0 }
            count(w.day, w.minutes * share / RUN_MINUTES_PER_SET)
        }
        val gain = 1 - exp(-trained / SETS_FOR_TWO_THIRDS)
        // what you started with holds for two weeks without training, then slowly fades to half
        val idle = (log.today - last - 14).coerceIn(0, 70) / 70.0
        val kept = start * (1 - 0.5 * idle)
        return (kept + (1 - kept) * gain).toFloat().coerceIn(0f, 1f)
    }

    private fun belly(start: Float, log: Log): Float {
        val target = log.kcalTarget?.takeIf { it > 0 } ?: return start
        fun ratio(d: DayKcal) = d.kcal.toDouble() / target
        // a day under 40% of the target is most likely only half logged, so it doesn't count
        val week = log.kcal.filter { it.day in log.today - 7..<log.today }.map(::ratio).filter { it >= 0.4 }
        val weekly = if (week.size < 2) 0.0 else (week.average() - 1).coerceIn(-0.4, 0.5)
        val today = log.kcal.firstOrNull { it.day == log.today }?.let(::ratio) ?: 0.0
        val fullToday = ((today - 0.7) * 0.5).coerceIn(0.0, 0.35)
        return (start + 1.1 * weekly + fullToday).toFloat().coerceIn(0f, 1f)
    }

    /** Your water goal for the day in ml: about 30 ml per kg, rounded to a glass. A rule of thumb, not a medical target. */
    fun waterGoal(weightKg: Double?): Int = (((weightKg ?: 67.0) * 30 / 250).toInt().coerceIn(6, 14)) * 250

    private fun energy(log: Log): Float {
        val water = if (!log.tracksWater) 0.75 else {
            val fair = waterGoal(log.weightKg) * ((log.hour - 6) / 15.0).coerceIn(0.1, 1.0)
            (log.waterMl / fair).coerceIn(0.0, 1.0)
        }
        val rest = if (log.restAdvised) 0.25 else 1.0
        val target = log.kcalTarget?.takeIf { it > 0 }
        val recent = log.kcal.filter { it.day in log.today - 3..<log.today }
        val food = if (target == null || recent.size < 2) 0.8 else {
            val r = recent.sumOf { it.kcal }.toDouble() / recent.size / target
            ((r - 0.4) / 0.4).coerceIn(0.0, 1.0) // 80% of the target or more is fine
        }
        return (0.35 * water + 0.35 * rest + 0.3 * food).toFloat().coerceIn(0f, 1f)
    }

    /** One honest line about the body on screen: names the part that lags, and what grows it. */
    fun line(s: BodyScores): String = when {
        s.energyLevel < 0.35f -> "Low on energy. Water, food and rest bring it back."
        s.upperBodyMass - s.lowerBodyMass > 0.22f -> "Legs are falling behind. Squats, deadlifts and runs grow them."
        s.lowerBodyMass - s.upperBodyMass > 0.22f -> "Upper body is falling behind. Press and pull to fill it out."
        s.upperBodyMass + s.lowerBodyMass > 1.5f -> "Built by your own log. Keep it up."
        else -> "Every set you log shows on your soldier."
    }
}
