package com.d3nver.rage.domain

import com.d3nver.rage.data.RestDay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * The streak counts trained days. A shield (a rest day of your split, or one bad day a week)
 * adds nothing but keeps it alive. Any other empty day starts it over.
 */
object Streak {

    enum class Rest { PLANNED, BAD_DAY }

    fun current(trained: Set<Long>, shields: Set<Long>, today: Long): Int {
        // today isn't over yet, so an empty today never breaks anything
        var day = if (today in trained || today in shields) today else today - 1
        var count = 0
        while (true) {
            if (day in trained) count++ else if (day !in shields) return count
            day--
        }
    }

    fun best(trained: Set<Long>, shields: Set<Long>): Int {
        var best = 0
        var run = 0
        var prev = Long.MIN_VALUE
        for (d in (trained + shields).sorted()) {
            if (d != prev + 1) run = 0
            if (d in trained) run++
            best = maxOf(best, run)
            prev = d
        }
        return best
    }

    fun monday(day: Long): Long =
        LocalDate.ofEpochDay(day).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()

    /** One bad day per week, Monday to Sunday, and only while today has no training in it. */
    fun canTakeBadDay(rests: List<RestDay>, trained: Set<Long>, today: Long): Boolean =
        today !in trained && rests.none { it.kind == Rest.BAD_DAY.name && it.day in monday(today)..today }

    /** The planned rest days since you followed [split] that have no shield yet, today included. */
    fun missingShields(split: Splits.Split?, since: Long, rests: List<RestDay>, today: Long): List<RestDay> {
        if (split == null || since > today) return emptyList()
        val known = rests.map { it.day }.toSet()
        return (since..today).filter { it !in known && split.on(it) == null }.map { RestDay(it, Rest.PLANNED.name) }
    }
}
