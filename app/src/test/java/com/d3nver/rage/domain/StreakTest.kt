package com.d3nver.rage.domain

import com.d3nver.rage.data.RestDay
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakTest {
    private val monday = LocalDate.of(2026, 12, 21).toEpochDay()

    @Test fun todayIsNotOverYet() {
        val days = setOf(10L, 9L, 8L, 5L)
        assertEquals(3, Streak.current(days, emptySet(), 11L))
        assertEquals(3, Streak.current(days, emptySet(), 10L))
        assertEquals(0, Streak.current(days, emptySet(), 12L))
        assertEquals(3, Streak.best(days, emptySet()))
    }

    @Test fun shieldsKeepItAliveButAddNothing() {
        val days = setOf(1L, 2L, 4L, 5L)
        assertEquals(4, Streak.current(days, setOf(3L), 5L))
        assertEquals(4, Streak.best(days, setOf(3L)))
        assertEquals(2, Streak.best(days, emptySet()))
        // a rest today is safe too, and only shields is not a streak
        assertEquals(4, Streak.current(days, setOf(3L, 6L), 6L))
        assertEquals(0, Streak.current(emptySet(), setOf(5L, 6L), 6L))
    }

    @Test fun oneBadDayAWeek() {
        val taken = listOf(RestDay(monday + 1, "BAD_DAY"))
        assertTrue(Streak.canTakeBadDay(emptyList(), emptySet(), monday + 3))
        assertFalse(Streak.canTakeBadDay(taken, emptySet(), monday + 3))
        assertTrue("a new week gives a new one", Streak.canTakeBadDay(taken, emptySet(), monday + 7))
        assertFalse("not after training", Streak.canTakeBadDay(emptyList(), setOf(monday), monday))
        assertTrue("planned rest doesn't use it up", Streak.canTakeBadDay(listOf(RestDay(monday, "PLANNED")), emptySet(), monday + 1))
    }

    @Test fun plannedRestGetsAShieldOnlyWhileFollowing() {
        val split = Splits.all.first { s -> (0L..6L).any { s.on(monday + it) == null } }
        val rest = (0L..6L).map { monday + it }.filter { split.on(it) == null }
        assertEquals(rest, Streak.missingShields(split, monday, emptyList(), monday + 6).map { it.day })
        assertEquals(emptyList<RestDay>(), Streak.missingShields(split, monday, rest.map { RestDay(it, "PLANNED") }, monday + 6))
        assertEquals(emptyList<RestDay>(), Streak.missingShields(null, monday, emptyList(), monday + 6))
        assertTrue(Streak.missingShields(split, rest.last() + 1, emptyList(), monday + 6).none { it.day <= rest.last() })
    }
}
