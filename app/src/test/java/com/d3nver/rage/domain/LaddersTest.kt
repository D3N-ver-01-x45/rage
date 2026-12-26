package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LaddersTest {
    private fun sets(day: Long, lift: String, vararg reps: Int) =
        reps.map { LiftSet(day = day, lift = lift, weightKg = 0.0, reps = it, bodyweight = true) }

    @Test fun everyStepIsAKnownBodyweightExerciseOnOneLadder() {
        val names = Ladders.all.flatMap { it.steps }.map { it.name }
        assertEquals(names.size, names.toSet().size)
        names.forEach { assertTrue(it, Exercises.find(it)?.bodyweight == true) }
    }

    @Test fun clearingAStepMovesUpFromTheNextDay() {
        val log = sets(1, "Incline Push-ups", 12, 12, 13)
        assertEquals("Incline Push-ups", Ladders.current("Incline Push-ups", log, 1))
        assertEquals("Knee Push-ups", Ladders.current("Incline Push-ups", log, 2))
        assertEquals("two sets are not enough", "Incline Push-ups", Ladders.current("Incline Push-ups", sets(1, "Incline Push-ups", 12, 12, 11), 2))
        assertEquals("three sets over two days neither", "Incline Push-ups",
            Ladders.current("Incline Push-ups", sets(1, "Incline Push-ups", 12, 12) + sets(2, "Incline Push-ups", 12), 3))
    }

    @Test fun strongerPeopleSkipAheadAndTheTopHolds() {
        assertEquals("Diamond Push-ups", Ladders.current("Incline Push-ups", sets(1, "push ups", 20, 20, 20) + sets(1, "Push-ups", 20, 20, 20), 2))
        assertEquals("Dips", Ladders.current("Negative Dips", sets(1, "Dips", 15, 15, 15), 2))
    }

    @Test fun aStepThatIsTooHardGoesBackAndEasyWorkNeverPullsYouDown() {
        assertEquals("Scapular Pull-ups", Ladders.current("Negative Pull-ups", sets(1, "Negative Pull-ups", 2, 1), 2))
        assertEquals("Negative Pull-ups", Ladders.current("Negative Pull-ups", sets(1, "Negative Pull-ups", 3, 1), 2))
        assertEquals("Wall Push-ups", Ladders.current("Wall Push-ups", sets(1, "Wall Push-ups", 1), 2))
        assertEquals("Push-ups", Ladders.current("Push-ups", sets(1, "Wall Push-ups", 15, 15, 15), 2))
        assertEquals("holds count in seconds", "Plank", Ladders.current("Hollow Hold", sets(1, "Hollow Hold", 8), 2))
    }

    @Test fun onlyLadderDaysClimb() {
        val log = sets(1, "Pull-ups", 12, 12, 12)
        val pull = Splits.find("ppl")!!.days.first { it.name == "Pull" }
        assertEquals(pull, Ladders.climb(pull, log, 2))
        val upper = Splits.find("calis_2")!!.days.first()
        assertTrue("Archer Pull-ups" in Ladders.climb(upper, log, 2).exercises)
    }

    @Test fun theThirdGoodSetUnlocks() {
        val move = Training.plan(Splits.find("calis_1")!!.days.first()).first { it.name == "Incline Push-ups" }
        assertEquals("Knee Push-ups", move.unlocks)
        val two = sets(1, "Incline Push-ups", 12, 12)
        assertEquals("Knee Push-ups", Training.unlocked(move, two, 12))
        assertNull(Training.unlocked(move, two, 11))
        assertNull(Training.unlocked(move, two.take(1), 12))
        assertNull("only once", Training.unlocked(move, two + two, 12))
    }

    @Test fun levelsLeadToEachOther() {
        assertEquals("calis_2", Splits.find("calis_1")!!.next)
        Splits.all.mapNotNull { it.next }.forEach { assertNotNull(Splits.find(it)) }
        Splits.all.filter { it.noGym }.forEach { s ->
            assertFalse(s.ladders.isEmpty())
            s.days.flatMap { it.exercises }.forEach { assertTrue(it, Exercises.find(it)!!.bodyweight) }
        }
    }
}
