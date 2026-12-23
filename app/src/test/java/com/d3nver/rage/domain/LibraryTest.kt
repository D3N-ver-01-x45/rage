package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryTest {
    @Test fun every_split_is_a_full_week_of_known_exercises() {
        Splits.all.forEach { s ->
            assertEquals(s.name, 7, s.week.size)
            s.days.flatMap { it.exercises }.forEach { assertNotNull("$it in ${s.name}", Exercises.find(it)) }
        }
        assertEquals(Splits.all.size, Splits.all.map { it.id }.toSet().size)
    }

    @Test fun split_follows_the_weekday() {
        val ppl = Splits.find("ppl")!!
        assertEquals("Push", ppl.on(4)!!.name) // 1970-01-05 was a Monday
        assertNull(ppl.on(3))
    }

    @Test fun exercise_names_are_unique_and_every_muscle_has_work() {
        assertEquals(Exercises.all.size, Exercises.all.map { Calc.liftKey(it.name) }.toSet().size)
        Muscle.entries.forEach { m -> assertTrue(m.label, (Exercises.isolationFor(m) + Exercises.compoundFor(m)).isNotEmpty()) }
    }

    @Test fun finds_what_people_type() {
        assertEquals("Bench", Exercises.find(" bench press ")!!.name)
        assertEquals("Lateral Raise", Exercises.suggest("lat rai").first().name)
        assertNull(Exercises.find("underwater basket weaving"))
    }

    @Test fun reps_in_reserve_raise_the_estimate_but_never_the_pr() {
        fun set(rir: Int?, reps: Int = 5) = LiftSet(day = 1, lift = "Bench", weightKg = 90.0, reps = reps, rir = rir)
        assertEquals(105.0, Calc.potential(set(null)), 1e-9)
        assertEquals(111.0, Calc.potential(set(2)), 1e-9)
        assertEquals(Calc.e1rm(set(5)), Calc.potential(set(5)), 1e-9)          // too far from failure to trust
        assertEquals(Calc.e1rm(set(3, 9)), Calc.potential(set(3, 9)), 1e-9)    // more than 10 reps
        assertEquals(105.0, Calc.score(set(2)), 1e-9)
    }
}
