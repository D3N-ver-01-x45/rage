package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * GitHub-style contributions, counted from the log so nobody has to rate a day by hand.
 * One set is one contribution. Your level sets how many make a full day, and that decides the color.
 * The coach doesn't use this: it looks at effort, see [Load].
 */
object Contributions {
    /** A run or class counts one for every 5 minutes, worth the same XP as a set. */
    private const val MINUTES_EACH = 5

    /** What a one-tap run or class counts as. */
    const val QUICK_MINUTES = 30

    /** A full day stops growing here, so more and more sets is never the way to win. */
    private const val MAX_GOAL = 20

    fun ofSession(w: Workout): Int = max(1, (w.minutes / MINUTES_EACH.toDouble()).roundToInt())

    /** How many contributions make a full day at [level]. */
    fun goal(level: Int): Int = min(10 + level, MAX_GOAL)

    /** The first contribution that earns [color] when a full day is [goal]. */
    fun from(color: Load.Level, goal: Int): Int = max(1, ceil(goal * color.from - 1e-9).toInt())

    data class Day(val count: Int, val goal: Int) {
        val ratio: Double get() = count.toDouble() / goal
        val color: Load.Level get() = Load.level(count, goal)
    }

    /** Every trained day, measured against the level you had when that day began. */
    fun byDay(workouts: List<Workout>, lifts: List<LiftSet>): Map<Long, Day> {
        val sets = lifts.groupBy { it.day }
        val sessions = workouts.groupBy { it.day }
        val xp = Xp.byDay(workouts, lifts)
        var total = 0
        return (sets.keys + sessions.keys).sorted().associateWith { d ->
            val (strength, other) = sessions[d].orEmpty().partition { it.type == "Strength" }
            val daySets = sets[d].orEmpty()
            // A finished day writes its own Strength session, which is those same sets again.
            // Before v0.8 it was typed in, next to one or two records, so there the bigger one counts.
            val typedIn = daySets.all { it.loggedAt == null }
            val lifted = if (typedIn) max(daySets.size, strength.sumOf(::ofSession)) else daySets.size
            Day(lifted + other.sumOf(::ofSession), goal(Xp.level(total).level)).also { total += xp[d] ?: 0 }
        }
    }

    /** What a full day takes today. */
    fun goalOn(today: Long, workouts: List<Workout>, lifts: List<LiftSet>): Int =
        goal(Xp.level(Xp.byDay(workouts, lifts).filterKeys { it < today }.values.sum()).level)
}
