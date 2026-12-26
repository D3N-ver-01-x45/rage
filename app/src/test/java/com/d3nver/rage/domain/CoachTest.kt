package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.ProteinDay
import com.d3nver.rage.data.Workout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachTest {
    private val today = 20_000L
    private var nextId = 1L
    private fun run(ago: Long, minutes: Int = 45, intensity: Int = 2) = Workout(day = today - ago, type = "Run", minutes = minutes, intensity = intensity)
    private fun set(ago: Long, kg: Double, reps: Int = 5, rir: Int? = null, lift: String = "Bench") =
        LiftSet(id = nextId++, day = today - ago, lift = lift, weightKg = kg, reps = reps, rir = rir)
    private fun ids(w: List<Workout> = emptyList(), l: List<LiftSet> = emptyList(), protein: List<ProteinDay> = emptyList()) =
        Coach.advise(Coach.Log(today, w, l, protein, bodyKg = 70.0)).map { it.id }

    /** Every third day, long enough for the coach to know what is usual. */
    private val normal = (3L..39L step 3).map { run(it) }

    @Test fun silent_without_a_log() = assertTrue(ids().isEmpty())

    @Test fun normal_training_is_clear() = assertEquals("clear", ids(normal).first())

    @Test fun rest_after_a_huge_day() {
        val a = Coach.advise(Coach.Log(today, normal + run(1, 120, 4), emptyList())).first()
        assertEquals("big_yesterday", a.id)
        assertEquals(Coach.Orders.REST, a.orders)
        assertTrue("4.8x" in a.why)
    }

    @Test fun softer_words_while_still_learning() {
        val a = Coach.advise(Coach.Log(today, listOf(run(1, 200, 4)), emptyList())).first()
        assertEquals("big_yesterday", a.id)
        assertEquals(Coach.Orders.LIGHT, a.orders)
        assertTrue("still learning" in a.why)
    }

    @Test fun huge_effort_today() = assertEquals("big_today", ids(normal + run(0, 120, 4)).first())

    @Test fun big_first_day_back_shows_the_warning() {
        val a = Coach.advise(Coach.Log(today, listOf(run(20), run(0, 120, 4)), emptyList())).first()
        assertEquals("big_after_break", a.id)
        assertTrue("doctor" in a.line)
    }

    @Test fun six_days_without_a_break() {
        assertTrue("no_rest" in ids((1L..6L).map { run(it, 50) }))
        // a light day in between counts as rest
        assertFalse("no_rest" in ids((1L..6L).map { run(it, if (it == 3L) 10 else 50, if (it == 3L) 1 else 2) }))
    }

    @Test fun comeback_after_time_off() {
        assertEquals("comeback", ids(listOf(run(9))).first())
        assertEquals("comeback_long", ids(listOf(run(30))).first())
        assertFalse(ids(listOf(run(3))).any { it.startsWith("comeback") })
    }

    @Test fun dip_needs_two_hard_sessions() {
        val good = listOf(set(25, 100.0, rir = 1), set(18, 100.0, rir = 1))
        assertTrue("dip" in ids(l = good + set(6, 90.0, rir = 1) + set(2, 90.0, rir = 0)))
        // easy sets are a choice, not a dip
        assertFalse("dip" in ids(l = good + set(6, 80.0, rir = 5) + set(2, 80.0, rir = 5)))
        assertFalse("dip" in ids(l = good + set(6, 90.0) + set(2, 90.0)))
    }

    @Test fun add_weight_when_it_feels_light() {
        val a = Coach.advise(Coach.Log(today, emptyList(), listOf(set(5, 60.0, rir = 2), set(2, 60.0, rir = 3)))).first { it.id == "ready_for_more" }
        assertTrue("62.5 kg" in a.line)
        assertFalse("ready_for_more" in ids(l = listOf(set(5, 60.0, rir = 0), set(2, 60.0, rir = 0))))
    }

    @Test fun next_weight_stays_between_2_and_10_percent() {
        assertEquals(102.5, Coach.nextWeight(100.0)!!, 0.0)
        assertEquals(62.5, Coach.nextWeight(60.0)!!, 0.0)
        assertNull(Coach.nextWeight(10.0)) // 12.5 would be 25 percent more
    }

    @Test fun plateau_needs_four_weeks() {
        assertTrue("plateau" in ids(l = listOf(35L, 24, 13, 2).map { set(it, 100.0) }))
        assertFalse("plateau" in ids(l = listOf(20L, 14, 8, 2).map { set(it, 100.0) }))
    }

    @Test fun failure_every_set() {
        assertTrue("always_failure" in ids(l = List(10) { set(4, 50.0, rir = 0) }))
        assertFalse("always_failure" in ids(l = List(10) { set(4, 50.0) }))
    }

    @Test fun same_muscle_after_failure_work() =
        assertTrue("same_muscle" in ids(l = List(4) { set(1, 50.0, rir = 0) }))

    @Test fun new_pr_today() = assertTrue("new_pr" in ids(l = listOf(set(4, 100.0), set(0, 105.0))))

    @Test fun protein_only_with_complete_days() {
        val low = (1L..6L).map { ProteinDay(today - it, 80, true) }
        assertTrue("protein" in ids(normal, protein = low))
        assertFalse("protein" in ids(normal, protein = low.map { it.copy(complete = false) }))
        assertFalse("protein" in ids(normal, protein = low.map { it.copy(grams = 120) }))
    }

    @Test fun mascot_never_pushes_against_rest() =
        assertEquals(MascotBrain.Mood.REST, MascotBrain.home(5, trainedToday = false, restAdvised = true).mood)
}
