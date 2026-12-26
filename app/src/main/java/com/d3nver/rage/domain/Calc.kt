package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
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
     * What the set says you COULD lift: reps you did plus reps you had left.
     * Only for RIR 0-3 and up to 10 reps in total, where guesses are good enough.
     * An estimate for the coach. PRs always use the reps you really did.
     */
    fun potential(set: LiftSet): Double {
        val rir = set.rir ?: return e1rm(set)
        val total = set.reps + rir
        return if (rir in 1..3 && total <= 10) epley(set.weightKg, total) else e1rm(set)
    }

    /**
     * The number we track for a set: estimated 1RM in kg for weighted lifts,
     * reps for bodyweight moves (pull-ups, push-ups, burpees...).
     */
    fun score(set: LiftSet): Double = if (set.bodyweight) set.reps.toDouble() else e1rm(set)

    fun liftKey(name: String): String = name.trim().lowercase()

    /**
     * Ids of sets that beat every earlier set of the same exercise (by [score]).
     * [sets] must be sorted oldest first. The first set of an exercise counts as a PR.
     */
    fun prSetIds(sets: List<LiftSet>): Set<Long> {
        val best = HashMap<String, Double>()
        val ids = HashSet<Long>()
        for (s in sets) {
            val key = liftKey(s.lift)
            val e = score(s)
            val prev = best[key]
            if (prev == null || e > prev + 1e-9) {
                ids += s.id
                best[key] = e
            }
        }
        return ids
    }

    /** How a set compares with the best set of the previous session of the same exercise. */
    enum class Trend { PR, UP, SAME, DOWN, FIRST }

    data class SetTrend(val trend: Trend, val delta: Double)

    /**
     * For every set: was it a PR, more than last session's top set, the same, or less?
     * "Last session" = the most recent earlier DAY with that exercise.
     */
    fun trends(sets: List<LiftSet>): Map<Long, SetTrend> {
        val prs = prSetIds(sets)
        val out = HashMap<Long, SetTrend>()
        sets.groupBy { liftKey(it.lift) }.values.forEach { list ->
            val bestByDay = list.groupBy { it.day }.mapValues { (_, d) -> d.maxOf(::score) }
            val days = bestByDay.keys.sorted()
            for (s in list) {
                val prevDay = days.lastOrNull { it < s.day }
                val prevBest = prevDay?.let { bestByDay[it] }
                val delta = if (prevBest == null) 0.0 else score(s) - prevBest
                out[s.id] = SetTrend(
                    trend = when {
                        prevBest == null && s.id in prs -> Trend.FIRST
                        s.id in prs -> Trend.PR
                        delta > 1e-9 -> Trend.UP
                        delta < -1e-9 -> Trend.DOWN
                        else -> Trend.SAME
                    },
                    delta = delta,
                )
            }
        }
        return out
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

    /** Calories you burn in a day (TDEE), before any goal is added. */
    fun tdee(sex: Sex, weightKg: Double, heightCm: Double, age: Int, activity: ActivityLevel): Double =
        bmr(sex, weightKg, heightCm, age) * activity.factor

    fun dailyTarget(
        sex: Sex,
        weightKg: Double,
        heightCm: Double,
        age: Int,
        activity: ActivityLevel,
        goal: Goal,
    ): Int = (tdee(sex, weightKg, heightCm, age, activity) + goal.kcalDelta).roundToInt()

    // ---------- Days + heatmap ----------

    /**
     * Git-style contributions: anything you log on a day counts, no check-in needed.
     * Each set is one contribution; a logged session (run, class, sport) counts 3.
     */
    fun contributions(workouts: List<Workout>, lifts: List<LiftSet>): Map<Long, Int> {
        val out = HashMap<Long, Int>()
        lifts.forEach { out.merge(it.day, 1, Int::plus) }
        workouts.forEach { out.merge(it.day, 3, Int::plus) }
        return out
    }

    /** For the badges, whose rules must not change: level 1..4 from the day's contributions, or the session intensity if that is higher. */
    fun activityLevels(workouts: List<Workout>, lifts: List<LiftSet>): Map<Long, Int> {
        val maxIntensity = workouts.groupBy { it.day }.mapValues { (_, l) -> l.maxOf { it.intensity } }
        return contributions(workouts, lifts).mapValues { (day, n) ->
            val byCount = when {
                n >= 13 -> 4
                n >= 8 -> 3
                n >= 4 -> 2
                else -> 1
            }
            maxOf(byCount, maxIntensity[day] ?: 0).coerceIn(1, 4)
        }
    }

    /** The five groups people plan their week by. */
    enum class Region(val label: String, val muscles: Set<Muscle>) {
        CHEST("Chest", setOf(Muscle.Chest)),
        BACK("Back", setOf(Muscle.Lats, Muscle.MidBack, Muscle.Traps, Muscle.LowerBack)),
        LEGS("Legs", setOf(Muscle.Quads, Muscle.Hamstrings, Muscle.Glutes, Muscle.Calves, Muscle.Adductors)),
        SHOULDERS("Shoulders", setOf(Muscle.Shoulders)),
        ARMS("Arms", setOf(Muscle.Biceps, Muscle.Triceps, Muscle.Forearms)),
    }

    /** On how many of the last 7 days each region was the target of a set. */
    fun frequency(lifts: List<LiftSet>, today: Long): Map<Region, Int> {
        val hit = lifts.filter { it.day in today - 6..today }.mapNotNull { s -> Exercises.find(s.lift)?.let { s.day to it.primary.main } }.toSet()
        return Region.entries.associateWith { r -> hit.filter { it.second in r.muscles }.map { it.first }.distinct().size }
    }

    data class WeekMinutes(val monday: Long, val minutes: Int)

    /** Session minutes per week (Monday to Sunday), oldest first. The last one is this week. */
    fun weeklyMinutes(workouts: List<Workout>, today: LocalDate, weeks: Int): List<WeekMinutes> {
        val thisMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
        return List(weeks) { i ->
            val monday = thisMonday - 7L * (weeks - 1 - i)
            WeekMinutes(monday, workouts.filter { it.day in monday..monday + 6 }.sumOf { it.minutes })
        }
    }

    data class HeatDay(val day: Long, val level: Int, val pr: Boolean, val future: Boolean, val rest: Boolean = false)

    /**
     * GitHub-style grid: [weeks] columns of 7 days (Mon..Sun), the last column is this week.
     * level is 0 (rest) to 5 (all out), see [Load].
     */
    fun heatmap(
        today: LocalDate,
        weeks: Int,
        levelByDay: Map<Long, Int>,
        prDays: Set<Long>,
        restDays: Set<Long> = emptySet(),
    ): List<HeatDay> {
        val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .minusWeeks((weeks - 1).toLong())
        val todayEpoch = today.toEpochDay()
        return List(weeks * 7) { i ->
            val d = start.plusDays(i.toLong()).toEpochDay()
            HeatDay(
                day = d,
                level = (levelByDay[d] ?: 0).coerceIn(0, 5),
                pr = d in prDays,
                future = d > todayEpoch,
                rest = d in restDays && d !in levelByDay,
            )
        }
    }
}
