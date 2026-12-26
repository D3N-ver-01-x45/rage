package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import org.junit.Assert.assertEquals
import org.junit.Test

class ContributionsTest {
    private fun sets(day: Long, n: Int, at: Long? = 1L) = List(n) { LiftSet(day = day, lift = "Bench", weightKg = 60.0, reps = 8, loggedAt = at) }
    private fun work(day: Long, type: String, minutes: Int) = Workout(day = day, type = type, minutes = minutes, intensity = 2)

    @Test fun everySetIsOne_andRunsCountEveryFiveMinutes() {
        val d = Contributions.byDay(listOf(work(1, "Run", 30), work(2, "Mobility", 1)), sets(1, 4))
        assertEquals(10, d.getValue(1).count)
        assertEquals(1, d.getValue(2).count) // work is never worth nothing
    }

    @Test fun theSessionOfAFinishedDayIsNotCountedTwice() {
        assertEquals(6, Contributions.byDay(listOf(work(1, "Strength", 90)), sets(1, 6)).getValue(1).count)
    }

    @Test fun strengthTypedInBeforeV08StillCounts() {
        val typed = Contributions.byDay(listOf(work(1, "Strength", 60), work(2, "Strength", 45)), sets(1, 1, at = null))
        assertEquals(12, typed.getValue(1).count)
        assertEquals(9, typed.getValue(2).count)
    }

    @Test fun aHigherLevelAsksMoreOfADay_upToACap() {
        assertEquals(11, Contributions.goal(1))
        assertEquals(15, Contributions.goal(5))
        assertEquals(20, Contributions.goal(10))
        assertEquals(20, Contributions.goal(60))
    }

    @Test fun aDayIsMeasuredAgainstTheLevelItStartedWith() {
        // 12 sets are 120 XP, enough to leave level 1
        val lifts = sets(1, 12) + sets(2, 12)
        val d = Contributions.byDay(emptyList(), lifts)
        assertEquals(11, d.getValue(1).goal)
        assertEquals(12, d.getValue(2).goal)
        assertEquals(12, Contributions.goalOn(2, emptyList(), lifts)) // today's own sets don't move the goal
        assertEquals(13, Contributions.goalOn(3, emptyList(), lifts))
    }

    @Test fun colorsStartWhereTheScaleSaysTheyDo() {
        for (goal in 11..20) for (color in Load.Level.entries) {
            val first = Contributions.from(color, goal)
            assertEquals(color, Contributions.Day(first, goal).color)
            if (first > 1) assertEquals(color.level - 1, Contributions.Day(first - 1, goal).color.level)
        }
    }
}
