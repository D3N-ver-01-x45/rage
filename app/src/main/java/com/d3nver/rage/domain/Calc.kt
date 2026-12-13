package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/** All the fitness math in one place, with no Android code so it is easy to unit test. */
object Calc {

    // ---------- Strength ----------

    /** Estimated one-rep max, Epley formula: weight x (1 + reps / 30). */
    fun epley(weightKg: Double, reps: Int): Double =
        if (reps <= 1) weightKg else weightKg * (1 + reps / 30.0)

    fun e1rm(set: LiftSet): Double = epley(set.weightKg, set.reps)

    /**
     * Ids of sets that beat every earlier set of the same lift (by estimated 1RM).
     * [sets] must be sorted oldest first. The first set of a lift counts as a PR.
     */
    fun prSetIds(sets: List<LiftSet>): Set<Long> {
        val best = HashMap<String, Double>()
        val ids = HashSet<Long>()
        for (s in sets) {
            val key = s.lift.trim().lowercase()
            val e = e1rm(s)
            val prev = best[key]
            if (prev == null || e > prev + 1e-9) {
                ids += s.id
                best[key] = e
            }
        }
        return ids
    }

    // ---------- Calories (Mifflin-St Jeor) ----------

    enum class Sex(val label: String) { MALE("Male"), FEMALE("Female") }

    enum class ActivityLevel(val label: String, val factor: Double) {
        SEDENTARY("Desk job, little exercise", 1.2),
        LIGHT("Light: 1-3 sessions / week", 1.375),
        MODERATE("Moderate: 3-5 sessions / week", 1.55),
        VERY("Very active: 6-7 sessions / week", 1.725),
        EXTRA("Athlete: 2x a day or physical job", 1.9),
    }

    enum class Goal(val label: String, val kcalDelta: Int) {
        CUT("Cut (-500)", -500),
        MAINTAIN("Maintain", 0),
        BULK("Lean bulk (+300)", 300),
    }

    /** Basal metabolic rate in kcal/day. */
    fun bmr(sex: Sex, weightKg: Double, heightCm: Double, age: Int): Double {
        val base = 10 * weightKg + 6.25 * heightCm - 5 * age
        return if (sex == Sex.MALE) base + 5 else base - 161
    }

    fun dailyTarget(
        sex: Sex,
        weightKg: Double,
        heightCm: Double,
        age: Int,
        activity: ActivityLevel,
        goal: Goal,
    ): Int = (bmr(sex, weightKg, heightCm, age) * activity.factor + goal.kcalDelta).roundToInt()

    // ---------- Streak + heatmap ----------

    /**
     * Days in a row with at least one session, counting back from today.
     * If you haven't trained yet today, the streak still counts from yesterday.
     */
    fun currentStreak(trainingDays: Set<Long>, today: Long): Int {
        var day = when {
            today in trainingDays -> today
            (today - 1) in trainingDays -> today - 1
            else -> return 0
        }
        var count = 0
        while (day in trainingDays) {
            count++
            day--
        }
        return count
    }

    fun bestStreak(trainingDays: Set<Long>): Int {
        var best = 0
        var run = 0
        var prev = Long.MIN_VALUE
        for (d in trainingDays.sorted()) {
            run = if (d == prev + 1) run + 1 else 1
            best = maxOf(best, run)
            prev = d
        }
        return best
    }

    data class HeatDay(val day: Long, val level: Int, val pr: Boolean, val future: Boolean)

    /**
     * GitHub-style grid: [weeks] columns of 7 days (Mon..Sun), the last column is this week.
     * level is 0 (rest) to 4 (beast), taken from the hardest session that day.
     */
    fun heatmap(
        today: LocalDate,
        weeks: Int,
        intensityByDay: Map<Long, Int>,
        prDays: Set<Long>,
    ): List<HeatDay> {
        val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .minusWeeks((weeks - 1).toLong())
        val todayEpoch = today.toEpochDay()
        return List(weeks * 7) { i ->
            val d = start.plusDays(i.toLong()).toEpochDay()
            HeatDay(
                day = d,
                level = (intensityByDay[d] ?: 0).coerceIn(0, 4),
                pr = d in prDays,
                future = d > todayEpoch,
            )
        }
    }
}
