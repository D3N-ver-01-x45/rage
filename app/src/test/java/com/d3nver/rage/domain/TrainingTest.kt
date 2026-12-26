package com.d3nver.rage.domain

import com.d3nver.rage.data.DayLog
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingTest {
    private var id = 0L
    private fun set(day: Long, lift: String = "Bench", kg: Double = 60.0, reps: Int = 8, rir: Int? = 2) =
        LiftSet(id = ++id, day = day, lift = lift, weightKg = kg, reps = reps, rir = rir)

    @Test fun rirComesFromTheTarget() {
        assertEquals(2, Training.autoRir(10, 8))
        assertEquals(1, Training.autoRir(10, 9))
        assertNull("target reached: only you know", Training.autoRir(10, 10))
        assertNull(Training.autoRir(10, 12))
        assertEquals("never more than 5", 5, Training.autoRir(12, 2))
    }

    @Test fun everySplitDayGetsTargets() {
        Splits.all.flatMap { it.days }.forEach { day ->
            val plan = Training.plan(day)
            assertEquals(day.exercises, plan.map { it.name })
            plan.forEach { assertTrue(it.name, it.sets in 3..4 && it.reps in (if (day.ladders) 5..45 else 8..30)) }
        }
    }

    @Test fun setsLandNextToThePlanAndExtrasAtTheEnd() {
        val day = Splits.all.first().days.first()
        val first = day.exercises.first()
        val sets = listOf(set(5, first), set(5, first.uppercase()), set(5, "My own move"), set(4, first))
        val today = Training.today(5, day, listOf("Burpees"), sets, DayLog(5, day.name, startedAt = 0))
        assertEquals(2, today.list.first().done.size)
        assertEquals(listOf("My own move", "Burpees"), today.list.takeLast(2).map { it.move.name })
        assertEquals(3, today.setsDone)
        assertEquals(first, today.next!!.move.name)
        assertTrue(today.running)
        assertFalse(today.finished)
    }

    @Test fun lastTimeIsTheSameSetOfTheLastDay() {
        val sets = listOf(set(1, reps = 5), set(3, reps = 8), set(3, reps = 7), set(5, reps = 1))
        assertEquals(8, Training.lastTime(sets, "bench", 0, 5)!!.reps)
        assertEquals(7, Training.lastTime(sets, "Bench", 1, 5)!!.reps)
        assertEquals("fewer sets back then", 7, Training.lastTime(sets, "Bench", 3, 5)!!.reps)
        assertNull(Training.lastTime(sets, "Squat", 0, 5))
    }

    @Test fun resultsSayTheBiggestThing() {
        val old = listOf(set(1, kg = 80.0), set(3, kg = 60.0))
        fun of(s: LiftSet, before: List<LiftSet> = old) = Training.result(s, old.last(), before)
        assertEquals(Training.Result.FIRST, of(set(5), emptyList()))
        assertEquals(Training.Result.RECORD, of(set(5, kg = 85.0, rir = 0)))
        assertEquals(Training.Result.STRONGER, of(set(5, kg = 62.5)))
        assertEquals(Training.Result.FAILURE, of(set(5, rir = 0)))
        assertEquals(Training.Result.SAVED, of(set(5)))
    }

    @Test fun forgottenDaysCloseThemselves() {
        val hour = 3_600_000L
        assertFalse(Training.isIdle(0, hour))
        assertTrue(Training.isIdle(0, 2 * hour))
        assertEquals(60 + Load.MINUTES_PER_SET, Training.minutes(0, hour))
        assertEquals(300, Training.minutes(0, 20 * hour))
    }

    @Test fun xpIsCappedPerDayAndCountsAStrengthDayOnce() {
        val sets = List(5) { set(1) } + List(40) { set(2) }
        val sessions = listOf(
            Workout(day = 1, type = "Strength", minutes = 60, intensity = 3),
            Workout(day = 3, type = "Run", minutes = 30, intensity = 3),
        )
        assertEquals(mapOf(1L to 50, 2L to Xp.DAILY_CAP, 3L to 60), Xp.byDay(sessions, sets))
        assertEquals(Xp.Level(1, 0, 100), Xp.level(0))
        assertEquals(Xp.Level(2, 0, 100), Xp.level(100))
        assertEquals(4, Xp.level(300).level)
        assertEquals(200, Xp.level(300).needed)
    }

    @Test fun homeKnowsWhatKindOfDayItIs() {
        fun of(trained: Set<Long>, rest: Streak.Rest? = null, planned: Boolean = true, follows: Boolean = true, running: Boolean = false) =
            HomeState.of(100, trained, rest, planned, follows, running)
        assertEquals(HomeState.NEW, of(emptySet()))
        assertEquals(HomeState.READY, of(setOf(99)))
        assertEquals(HomeState.TRAINING, of(setOf(100), running = true))
        assertEquals(HomeState.DONE, of(setOf(100)))
        assertEquals(HomeState.REST_PLANNED, of(setOf(99), planned = false))
        assertEquals(HomeState.REST_BAD_DAY, of(setOf(99), rest = Streak.Rest.BAD_DAY))
        assertEquals(HomeState.WEEK_OFF, of(setOf(93)))
        assertEquals(HomeState.FREE, of(setOf(99), planned = false, follows = false))
    }

    @Test fun frequencyCountsDaysNotSets() {
        val sets = listOf(set(100), set(100), set(98), set(90), set(97, "Squat"), set(97, "Made up"))
        val f = Calc.frequency(sets, 100)
        assertEquals(2, f[Calc.Region.CHEST])
        assertEquals(1, f[Calc.Region.LEGS])
        assertEquals(0, f[Calc.Region.BACK])
    }

    @Test fun coachDoesNotAddWeightAfterAFailedTarget() {
        fun log(reps: Int, target: Int?) = Coach.Log(
            100, emptyList(),
            listOf(90L, 94L, 98L).flatMap { d -> List(3) { set(d, reps = reps, rir = 3).copy(target = target) } },
        )
        fun ready(l: Coach.Log) = Coach.advise(l).any { it.id == "ready_for_more" || it.id == "ready" }
        assertFalse(ready(log(7, 10)))
    }
}
