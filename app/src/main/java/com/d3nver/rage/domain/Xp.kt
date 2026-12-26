package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout

/**
 * Experience, worked out from the log, so there is nothing to store and nothing to cheat.
 * Resting never takes any away.
 */
object Xp {
    const val PER_SET = 10
    /** For runs, classes and sport. */
    private const val PER_MINUTE = 2
    /** More than this in one day doesn't count, so training longer and longer is never the way to win. */
    const val DAILY_CAP = 150

    fun byDay(workouts: List<Workout>, lifts: List<LiftSet>): Map<Long, Int> {
        val out = HashMap<Long, Int>()
        lifts.forEach { out.merge(it.day, PER_SET, Int::plus) }
        val withSets = out.keys.toSet()
        // a Strength session on a day with sets is those same sets
        workouts.filter { it.type != "Strength" || it.day !in withSets }.forEach { out.merge(it.day, it.minutes * PER_MINUTE, Int::plus) }
        return out.mapValues { minOf(it.value, DAILY_CAP) }
    }

    data class Level(val level: Int, val into: Int, val needed: Int) {
        val fraction: Float get() = into.toFloat() / needed
    }

    /** What it takes to leave a level: 100 at first, then 100 more each level from the fourth on. */
    fun needed(level: Int): Int = 100 * maxOf(1, level - 2)

    fun level(total: Int): Level {
        var level = 1
        var left = total
        while (left >= needed(level)) { left -= needed(level); level++ }
        return Level(level, left, needed(level))
    }
}
