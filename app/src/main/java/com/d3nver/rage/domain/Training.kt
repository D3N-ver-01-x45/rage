package com.d3nver.rage.domain

import com.d3nver.rage.data.DayLog
import com.d3nver.rage.data.LiftSet
import kotlin.math.roundToInt

/** The daily log: what is on the list today, what is done, and how each set went. No Android code. */
object Training {

    /** One exercise on the list with its target. The numbers are our own simple picks, not a study's. */
    data class Move(
        val name: String, val sets: Int, val reps: Int,
        /** The harder version you earn by reaching the target in [Ladders.SETS_TO_CLEAR] sets. */
        val unlocks: String? = null,
    ) {
        val exercise: Exercises.Exercise? get() = Exercises.find(name)
        /** Held for time: "reps" are seconds, and reps left in the tank mean nothing. */
        val timed: Boolean get() = isTimed(name)
    }

    data class Progress(val move: Move, val done: List<LiftSet>) {
        val finished: Boolean get() = done.size >= move.sets
    }

    /** Everything the training screens need to know about today. */
    data class Today(val day: Long, val name: String, val list: List<Progress>, val log: DayLog?) {
        val setsDone: Int get() = list.sumOf { it.done.size }
        /** Extra sets never make a finished list look unfinished. */
        val setsPlanned: Int get() = list.sumOf { maxOf(it.move.sets, it.done.size) }
        val next: Progress? get() = list.firstOrNull { !it.finished }
        val running: Boolean get() = log != null && log.finishedAt == null
        val finished: Boolean get() = log?.finishedAt != null
    }

    private val heldForTime = setOf("plank", "side plank", "copenhagen plank", "farmer's carry", "dead hang", "hollow hold", "superman hold", "jump rope")
    fun isTimed(name: String): Boolean = Calc.liftKey(name) in heldForTime

    /** A day without a set for this long is over, so forgetting to press Finish costs nothing. */
    const val IDLE_MINUTES = 90
    /** Longest day we believe. */
    private const val MAX_MINUTES = 300

    /** "Push day" and "Leg day", but "Full body A" and "Shoulders and arms" stay as they are. */
    fun title(day: String): String = when {
        day == FREE_DAY || ' ' in day -> day
        day == "Legs" -> "Leg day"
        else -> "$day day"
    }

    const val FREE_DAY = "Training"
    /** Sets and reps for an exercise you add yourself. */
    private const val EXTRA_SETS = 3

    /** The first big lift gets four heavy sets, other big lifts three, small muscles three lighter ones. */
    fun move(name: String, first: Boolean = false): Move {
        val e = Exercises.find(name)
        return when {
            Calc.liftKey(name) in heldForTime -> Move(name, EXTRA_SETS, 30)
            e?.isolation == true -> Move(name, EXTRA_SETS, 12)
            first -> Move(name, 4, 8)
            else -> Move(name, EXTRA_SETS, 10)
        }
    }

    fun plan(day: Splits.Day?): List<Move> = day?.exercises.orEmpty().mapIndexed { i, name ->
        if (day?.ladders == true) Move(name, day.sets, Ladders.step(name)?.reps ?: 12, Ladders.next(name)?.name) else move(name, first = i == 0)
    }

    /** The harder version this set just earned, or null. [today] holds the sets of the day before this one. */
    fun unlocked(move: Move, today: List<LiftSet>, reps: Int): String? {
        if (move.unlocks == null || reps < move.reps) return null
        val before = today.count { Calc.liftKey(it.lift) == Calc.liftKey(move.name) && it.reps >= move.reps }
        return move.unlocks.takeIf { before + 1 == Ladders.SETS_TO_CLEAR }
    }

    /** Puts today's sets next to the plan. Exercises you did that were not planned go to the end. */
    fun today(day: Long, planned: Splits.Day?, extras: List<String>, lifts: List<LiftSet>, log: DayLog?): Today {
        val sets = lifts.filter { it.day == day }
        // what was trained names the day, even if you switch splits halfway
        val plan = plan(planned)
        val known = plan.map { Calc.liftKey(it.name) }.toSet()
        val more = (sets.map { it.lift } + extras).distinctBy(Calc::liftKey).filter { Calc.liftKey(it) !in known }.map { move(it) }
        val list = (plan + more).map { m -> Progress(m, sets.filter { Calc.liftKey(it.lift) == Calc.liftKey(m.name) }) }
        return Today(day, log?.name ?: planned?.name ?: FREE_DAY, list, log)
    }

    // ---------- reps left in the tank ----------

    /**
     * RIR worked out from the target: target 10, stopped at 8, 2 left.
     * null at or above the target, because then only you know how many more you had.
     */
    fun autoRir(target: Int, reps: Int): Int? = if (reps >= target) null else (target - reps).coerceIn(1, 5)

    // ---------- last time ----------

    /** The same set of the last day you did this lift, or that day's last set if it had fewer. */
    fun lastTime(lifts: List<LiftSet>, name: String, setIndex: Int, today: Long): LiftSet? {
        val mine = lifts.filter { Calc.liftKey(it.lift) == Calc.liftKey(name) && it.day < today }
        val day = mine.maxOfOrNull { it.day } ?: return null
        val sets = mine.filter { it.day == day }
        return sets.getOrNull(setIndex) ?: sets.last()
    }

    enum class Result { FIRST, RECORD, STRONGER, FAILURE, SAVED }

    /** What to celebrate about a set. [before] holds every set logged earlier, today's included. */
    fun result(set: LiftSet, lastTime: LiftSet?, before: List<LiftSet>): Result {
        val best = before.filter { Calc.liftKey(it.lift) == Calc.liftKey(set.lift) }.maxOfOrNull(Calc::score)
        return when {
            best == null -> Result.FIRST
            Calc.score(set) > best + 1e-9 -> Result.RECORD
            lastTime != null && Calc.score(set) > Calc.score(lastTime) + 1e-9 -> Result.STRONGER
            set.rir == 0 -> Result.FAILURE
            else -> Result.SAVED
        }
    }

    // ---------- finishing the day ----------

    fun isIdle(lastSetAt: Long, now: Long): Boolean = now - lastSetAt >= IDLE_MINUTES * 60_000L

    /** From the first set to [end], plus the first set itself. */
    fun minutes(startedAt: Long, end: Long): Int =
        ((end - startedAt) / 60_000.0).roundToInt().coerceAtLeast(0).plus(Load.MINUTES_PER_SET).coerceAtMost(MAX_MINUTES)

    /** Easy to Beast, from how close to failure the sets were. */
    fun intensity(sets: List<LiftSet>): Intensity {
        if (sets.isEmpty()) return Intensity.MODERATE
        val effort = sets.map { Load.effortOfRir(it.rir) }.average()
        return Intensity.entries.minBy { kotlin.math.abs(Load.effortOf(it.level) - effort) }
    }
}
