package com.d3nver.rage.domain

import com.d3nver.rage.data.BodyWeight
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Achievements, worked out from what you logged (nothing extra is stored).
 * Each badge has a goal and your current progress toward it.
 */
object Badges {

    enum class Kind { STREAK, PR, REPS, SESSIONS, FUEL, BODY }

    data class Badge(
        val id: String,
        val title: String,
        val description: String,
        val kind: Kind,
        val progress: Int,
        val goal: Int,
    ) {
        val earned get() = progress >= goal
        val fraction get() = (progress.toFloat() / goal).coerceIn(0f, 1f)
    }

    fun compute(
        workouts: List<Workout>,
        lifts: List<LiftSet>,
        weights: List<BodyWeight>,
        foodDays: Int,
        weeklyGoal: Int,
        shields: Set<Long> = emptySet(),
    ): List<Badge> {
        val levels = Calc.activityLevels(workouts, lifts)
        val trainingDays = levels.keys
        val bestStreak = Streak.best(trainingDays, shields)
        val prCount = Calc.prSetIds(lifts).size
        val sessions = trainingDays.size
        val beast = levels.count { it.value == 4 }
        val bwSets = lifts.filter { it.bodyweight }
        val bwTotal = bwSets.sumOf { it.reps }
        val bwBestDay = bwSets.groupBy { it.day }.values.maxOfOrNull { d -> d.sumOf { it.reps } } ?: 0
        val bestE1rm = lifts.filter { !it.bodyweight }.maxOfOrNull(Calc::e1rm) ?: 0.0
        val goalWeeks = trainingDays
            .groupBy { LocalDate.ofEpochDay(it).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
            .count { it.value.size >= weeklyGoal }

        return listOf(
            Badge("first_blood", "First Blood", "Log anything. Day one is on the board.", Kind.SESSIONS, sessions, 1),
            Badge("ignition", "Ignition", "Train 3 days in a row. Rest shields don't break it.", Kind.STREAK, bestStreak, 3),
            Badge("iron_chain", "Iron Chain", "Train 7 days in a row.", Kind.STREAK, bestStreak, 7),
            Badge("unbroken", "Unbroken", "Train 30 days in a row.", Kind.STREAK, bestStreak, 30),
            Badge("full_week", "Full Week", "Train on as many days as your weekly goal.", Kind.STREAK, goalWeeks, 1),
            Badge("record_breaker", "Record Breaker", "Set your first record.", Kind.PR, prCount, 1),
            Badge("pr_hunter", "PR Hunter", "Set 10 records.", Kind.PR, prCount, 10),
            Badge("pr_machine", "PR Machine", "Set 50 records.", Kind.PR, prCount, 50),
            Badge("triple_digits", "Triple Digits", "Be strong enough to lift 100 kg once on any lift.", Kind.PR, bestE1rm.toInt(), 100),
            Badge("centurion", "Centurion", "Do 100 bodyweight reps in one day.", Kind.REPS, bwBestDay, 100),
            Badge("thousand_reps", "Thousand Reps", "Do 1,000 bodyweight reps in total.", Kind.REPS, bwTotal, 1000),
            Badge("grinder", "Grinder", "Train on 10 different days.", Kind.SESSIONS, sessions, 10),
            Badge("veteran", "Veteran", "Train on 50 different days.", Kind.SESSIONS, sessions, 50),
            Badge("legion", "Legion", "Train on 100 different days.", Kind.SESSIONS, sessions, 100),
            Badge("beast_mode", "Beast Mode", "Have 5 max-heat days (13+ sets, or a Beast session).", Kind.SESSIONS, beast, 5),
            Badge("fuelled", "Fuelled", "Log food on 7 different days.", Kind.FUEL, foodDays, 7),
            Badge("scale_soldier", "Scale Soldier", "Log 4 weigh-ins.", Kind.BODY, weights.size, 4),
        )
    }
}
