package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadTest {
    private fun run(day: Long, minutes: Int, intensity: Int = 2) = Workout(day = day, type = "Run", minutes = minutes, intensity = intensity)
    private fun set(day: Long, rir: Int? = null, lift: String = "Bench") = LiftSet(day = day, lift = lift, weightKg = 60.0, reps = 8, rir = rir)

    @Test fun effort_follows_rir() {
        assertEquals(10.0, Load.effortOfRir(0), 0.0)
        assertEquals(8.0, Load.effortOfRir(2), 0.0)
        assertEquals(5.0, Load.effortOfRir(5), 0.0)
    }

    @Test fun longer_and_harder_days_score_higher() {
        val d = Load.byDay(listOf(run(1, 30), run(2, 60), run(3, 60, 4)), emptyList())
        assertEquals(150, d.getValue(1).load)
        assertEquals(300, d.getValue(2).load)
        assertEquals(540, d.getValue(3).load)
    }

    @Test fun sets_and_a_strength_session_are_not_counted_twice() {
        val session = Workout(day = 1, type = "Strength", minutes = 60, intensity = 3)
        val sets = List(10) { set(1, rir = 0) }
        assertEquals(420, Load.byDay(listOf(session), sets).getValue(1).load) // 60 x 7 beats 10 x 3 x 10
        assertEquals(300, Load.byDay(emptyList(), sets).getValue(1).load)
        // a run on the same day is extra work
        assertEquals(570, Load.byDay(listOf(session, run(1, 30)), sets).getValue(1).load)
    }

    @Test fun color_compares_with_your_own_usual_day() {
        val calm = (1L..10L).map { run(it, 40) }          // 200 a day
        val busy = (1L..10L).map { run(it, 120) }         // 600 a day
        val same = run(11, 80)                            // 400
        val a = Load.byDay(calm + same, emptyList()).getValue(11)
        val b = Load.byDay(busy + same, emptyList()).getValue(11)
        assertEquals(Load.Level.ALL_OUT, a.level)
        assertEquals(Load.Level.STEADY, b.level)
        assertFalse(a.learning)
    }

    @Test fun starts_with_a_starter_value_while_learning() {
        val d = Load.byDay(listOf(run(5, 60)), emptyList()).getValue(5)
        assertTrue(d.learning)
        assertEquals(Load.STARTER_USUAL, d.usual)
    }

    @Test fun volume_counts_helpers_half_and_parts_for_the_big_muscle() {
        val v = Load.volume(listOf(set(1), set(1, lift = "Incline DB Press"), set(1, lift = "Something new")), 1L..7L)
        assertEquals(2.0, v.getValue(Muscle.Chest), 0.0)
        assertEquals(1.0, v.getValue(Muscle.Triceps), 0.0)
        assertEquals(1.0, v.getValue(Muscle.Shoulders), 0.0)
    }
}
