package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalcTest {

    @Test fun epley_matchesFigmaExample() {
        // Figma PR Row: 120 kg x 5 -> 140.0
        assertEquals(140.0, Calc.epley(120.0, 5), 0.001)
        assertEquals(100.0, Calc.epley(100.0, 1), 0.001)
    }

    @Test fun mifflinStJeor_male() {
        // 10*80 + 6.25*180 - 5*25 + 5 = 1805
        assertEquals(1805.0, Calc.bmr(Calc.Sex.MALE, 80.0, 180.0, 25), 0.001)
        val target = Calc.dailyTarget(
            Calc.Sex.MALE, 80.0, 180.0, 25, Calc.ActivityLevel.MODERATE, Calc.Goal.MAINTAIN,
        )
        assertEquals(2798, target) // 1805 * 1.55 = 2797.75
    }

    @Test fun mifflinStJeor_female() {
        // 10*60 + 6.25*165 - 5*30 - 161 = 1320.25
        assertEquals(1320.25, Calc.bmr(Calc.Sex.FEMALE, 60.0, 165.0, 30), 0.001)
    }

    @Test fun streak_countsFromYesterdayIfNoSessionToday() {
        val days = setOf(10L, 9L, 8L, 5L)
        assertEquals(3, Calc.currentStreak(days, 11L))
        assertEquals(3, Calc.currentStreak(days, 10L))
        assertEquals(0, Calc.currentStreak(days, 12L))
        assertEquals(3, Calc.bestStreak(days))
    }

    @Test fun prDetection_onlyBeatsCount() {
        val sets = listOf(
            LiftSet(1, 1, "Squat", 100.0, 5),
            LiftSet(2, 2, "squat", 100.0, 5),  // equal, not a PR
            LiftSet(3, 3, "Squat", 105.0, 5),  // PR
            LiftSet(4, 3, "Bench", 80.0, 3),   // first bench = PR
        )
        assertEquals(setOf(1L, 3L, 4L), Calc.prSetIds(sets))
    }

    @Test fun heatmap_shape() {
        val today = LocalDate.of(2026, 12, 13) // a Sunday
        val grid = Calc.heatmap(today, 20, mapOf(today.toEpochDay() to 3), emptySet())
        assertEquals(140, grid.size)
        assertEquals(today.toEpochDay(), grid.last().day)
        assertEquals(3, grid.last().level)
        assertTrue(grid.none { it.future })
    }
}

class BodyweightAndTrendTest {
    @Test fun bodyweight_scoresByReps() {
        val sets = listOf(
            LiftSet(1, 1, "Pull-ups", 0.0, 8, bodyweight = true),
            LiftSet(2, 2, "Pull-ups", 10.0, 6, bodyweight = true), // fewer reps: not a PR
            LiftSet(3, 3, "pull-ups", 0.0, 10, bodyweight = true), // PR
        )
        assertEquals(setOf(1L, 3L), Calc.prSetIds(sets))
    }

    @Test fun trends_compareWithLastSession() {
        val sets = listOf(
            LiftSet(1, 1, "Bench", 80.0, 5),
            LiftSet(2, 2, "Bench", 70.0, 5),  // down vs day 1
            LiftSet(3, 3, "Bench", 75.0, 5),  // up vs day 2, still below best
            LiftSet(4, 4, "Bench", 85.0, 5),  // PR
        )
        val t = Calc.trends(sets)
        assertEquals(Calc.Trend.FIRST, t[1]!!.trend)
        assertEquals(Calc.Trend.DOWN, t[2]!!.trend)
        assertEquals(Calc.Trend.UP, t[3]!!.trend)
        assertEquals(Calc.Trend.PR, t[4]!!.trend)
    }
}

class ContributionTest {
    @org.junit.Test
    fun everySetMarksItsDay() {
        val sets = (1..9).map { com.d3nver.rage.data.LiftSet(id = it.toLong(), day = 10, lift = "Pull-ups", weightKg = 0.0, reps = 8, bodyweight = true) } +
            com.d3nver.rage.data.LiftSet(id = 20, day = 11, lift = "Squat", weightKg = 100.0, reps = 5)
        val levels = Calc.activityLevels(emptyList(), sets)
        org.junit.Assert.assertEquals(setOf(10L, 11L), levels.keys)
        org.junit.Assert.assertEquals(3, levels[10])
        org.junit.Assert.assertEquals(1, levels[11])
        org.junit.Assert.assertEquals(2, Calc.currentStreak(levels.keys, 11))
    }

    @Test fun weeklyMinutes_groupsMondayToSunday() {
        val today = LocalDate.of(2026, 12, 23) // a Wednesday
        fun w(date: LocalDate, minutes: Int) = Workout(day = date.toEpochDay(), type = "Run", minutes = minutes, intensity = 2)
        val weeks = Calc.weeklyMinutes(
            listOf(
                w(today, 30),
                w(LocalDate.of(2026, 12, 21), 20), // this Monday
                w(LocalDate.of(2026, 12, 20), 45), // last Sunday
                w(LocalDate.of(2026, 10, 1), 99),  // too old
            ),
            today, 6,
        )
        assertEquals(6, weeks.size)
        assertEquals(listOf(0, 0, 0, 0, 45, 50), weeks.map { it.minutes })
        assertEquals(LocalDate.of(2026, 12, 21).toEpochDay(), weeks.last().monday)
    }
}
