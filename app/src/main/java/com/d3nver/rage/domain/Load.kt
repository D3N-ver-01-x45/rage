package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * How much a day of training took out of you: effort (1 to 10) times minutes,
 * known as session RPE. The color of a day compares that with YOUR usual day.
 *
 * The method is from research (see [Science]). The numbers marked "our choice" are
 * reasonable picks for this app, not something a study proved.
 */
object Load {

    /** Minutes counted for a set and its rest when no session was logged. Our choice. */
    const val MINUTES_PER_SET = 3

    /** Effort of a set without RIR. Our choice: most working sets land around here. */
    private const val EFFORT_UNKNOWN = 7.5

    /** The usual day we assume until there is enough history: about 45 minutes of steady work. */
    const val STARTER_USUAL = 300
    const val DAYS_TO_LEARN = 8
    private const val WINDOW = 28

    /** The colors of a day, light yellow to deep red. */
    enum class Level(val level: Int, val label: String, val from: Double) {
        LIGHT(1, "Light", 0.0),
        STEADY(2, "Steady", 0.5),
        USUAL(3, "Your usual", 0.85),
        HARD(4, "Hard", 1.2),
        ALL_OUT(5, "All out", 1.6),
    }

    fun level(load: Int, usual: Int): Level = Level.entries.last { load.toDouble() / usual >= it.from }

    /** RIR turned into effort: 0 left = 10, 1 left = 9 ... */
    fun effortOfRir(rir: Int?): Double = if (rir == null) EFFORT_UNKNOWN else (10.0 - rir).coerceIn(1.0, 10.0)

    /** Easy, Moderate, Hard and Beast on the same 1 to 10 scale. */
    fun effortOf(intensity: Int): Double = 1.0 + 2 * intensity.coerceIn(1, 4)

    fun ofSession(w: Workout): Int = (w.minutes * effortOf(w.intensity)).roundToInt()

    data class DayLoad(
        val day: Long,
        val minutes: Int,
        val sets: Int,
        val load: Int,
        /** Your middle training day of the 4 weeks before this one. */
        val usual: Int,
        /** True while there is too little history, so [usual] is only a starter value. */
        val learning: Boolean,
    ) {
        val ratio: Double get() = load.toDouble() / usual
        val level: Level get() = level(load, usual)
        /** Average effort of the day, 1 to 10. */
        val effort: Double get() = if (minutes == 0) 0.0 else load.toDouble() / minutes
    }

    fun byDay(workouts: List<Workout>, lifts: List<LiftSet>): Map<Long, DayLoad> {
        val sessions = workouts.groupBy { it.day }
        val sets = lifts.groupBy { it.day }
        data class Raw(val minutes: Int, val sets: Int, val load: Int)

        val raw = (sessions.keys + sets.keys).sorted().associateWith { d ->
            // logged sets and a Strength session are the same work, so only the bigger one counts
            val (strength, other) = sessions[d].orEmpty().partition { it.type == "Strength" }
            val daySets = sets[d].orEmpty()
            val setLoad = daySets.sumOf { MINUTES_PER_SET * effortOfRir(it.rir) }.roundToInt()
            Raw(
                minutes = other.sumOf { it.minutes } + max(strength.sumOf { it.minutes }, daySets.size * MINUTES_PER_SET),
                sets = daySets.size,
                load = other.sumOf(::ofSession) + max(strength.sumOf(::ofSession), setLoad),
            )
        }
        return raw.mapValues { (d, r) ->
            val before = (d - WINDOW until d).mapNotNull { raw[it]?.load }
            DayLoad(d, r.minutes, r.sets, r.load, usualOf(before), learning = before.size < DAYS_TO_LEARN)
        }
    }

    /** Your usual day as of [today], for the matrix and for a day that isn't logged yet. */
    fun usual(days: Map<Long, DayLoad>, today: Long): Int =
        usualOf((today - WINDOW until today).mapNotNull { days[it]?.load })

    // the floor keeps a few push-ups from turning red after a very quiet month
    private fun usualOf(before: List<Int>): Int =
        if (before.size < DAYS_TO_LEARN) STARTER_USUAL else max(median(before), 120)

    private fun median(values: List<Int>): Int {
        val s = values.sorted()
        return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
    }

    /**
     * Sets per big muscle between two days. The target counts 1, helpers count half,
     * the way the weekly volume research counts them. Unknown exercises are skipped.
     */
    fun volume(lifts: List<LiftSet>, days: LongRange): Map<Muscle, Double> {
        val out = HashMap<Muscle, Double>()
        lifts.filter { it.day in days }.forEach { s ->
            val e = Exercises.find(s.lift) ?: return@forEach
            out.merge(e.primary.main, 1.0, Double::plus)
            e.secondary.map { it.main }.distinct().filter { it != e.primary.main }.forEach { out.merge(it, 0.5, Double::plus) }
        }
        return out
    }
}
