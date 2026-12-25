package com.d3nver.rage.domain

import com.d3nver.rage.data.DayKcal
import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.data.Workout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MascotStateEngineTest {
    private val today = 20_000L

    private fun log(
        type: BodyType = BodyType.Ectomorph, lifts: List<LiftSet> = emptyList(), workouts: List<Workout> = emptyList(),
        kcal: List<DayKcal> = emptyList(), target: Int? = 2000, water: Int = 0, tracksWater: Boolean = false,
        rest: Boolean = false, startDay: Long = today,
    ) = MascotStateEngine.Log(today, 20, type, startDay, null, 70.0, lifts, workouts, kcal, target, water, tracksWater, rest)

    /** [perWeek] sets of a lift, every week for [weeks] weeks. */
    private fun sets(lift: String, perWeek: Int, weeks: Int) =
        (0 until weeks).flatMap { w -> List(perWeek) { LiftSet(day = today - w * 7, lift = lift, weightKg = 60.0, reps = 8) } }

    private fun score(l: MascotStateEngine.Log) = MascotStateEngine.scores(l)

    @Test
    fun `skipping leg day grows only the upper body`() {
        val s = score(log(lifts = sets("Bench", 8, 10) + sets("Pull-ups", 6, 10)))
        assertTrue("upper ${s.upperBodyMass}", s.upperBodyMass > 0.5f)
        assertTrue("lower ${s.lowerBodyMass}", s.lowerBodyMass < 0.1f)
        assertTrue(MascotStateEngine.line(s).startsWith("Legs"))
    }

    @Test
    fun `squats and running grow the legs`() {
        val squat = score(log(lifts = sets("Squat", 10, 10)))
        assertTrue(squat.lowerBodyMass > 0.45f)
        assertEquals(0f, squat.upperBodyMass, 0.001f)
        val run = score(log(workouts = List(10) { Workout(day = today - it * 3, type = "Run", minutes = 40, intensity = 2) }))
        assertTrue(run.lowerBodyMass > 0.3f)
    }

    @Test
    fun `a starting body fades slowly without training, and never below half`() {
        val fresh = score(log(BodyType.Toned))
        val later = score(log(BodyType.Toned, startDay = today - 400))
        assertEquals(BodyType.Toned.upper, fresh.upperBodyMass, 0.001f)
        assertEquals(BodyType.Toned.upper / 2, later.upperBodyMass, 0.001f)
    }

    @Test
    fun `belly follows a week of surplus or deficit`() {
        fun week(kcal: Int) = (1L..7).map { DayKcal(today - it, kcal) }
        val base = score(log(BodyType.SkinnyFat)).bellyFullness
        assertTrue(score(log(BodyType.SkinnyFat, kcal = week(2600))).bellyFullness > base + 0.2f)
        assertTrue(score(log(BodyType.SkinnyFat, kcal = week(1600))).bellyFullness < base - 0.1f)
        // half-logged days don't starve the soldier
        assertEquals(base, score(log(BodyType.SkinnyFat, kcal = week(300))).bellyFullness, 0.001f)
        assertEquals(base, score(log(BodyType.SkinnyFat, kcal = week(5000), target = null)).bellyFullness, 0.001f)
    }

    @Test
    fun `energy drops with no water, no rest and an extreme deficit`() {
        val good = score(log(water = 2250, tracksWater = true, kcal = (1L..3).map { DayKcal(today - it, 1900) }))
        val bad = score(log(water = 0, tracksWater = true, rest = true, kcal = (1L..3).map { DayKcal(today - it, 700) }))
        assertTrue(good.energyLevel > 0.95f)
        assertTrue(bad.energyLevel < 0.2f)
        assertTrue("no water log is neutral", score(log()).energyLevel > 0.7f)
    }

    @Test
    fun `scores stay between 0 and 1 for extreme logs`() {
        val s = score(log(BodyType.Endomorph, lifts = sets("Deadlift", 80, 30), kcal = (0L..7).map { DayKcal(today - it, 19000) }))
        listOf(s.upperBodyMass, s.lowerBodyMass, s.bellyFullness, s.energyLevel).forEach { assertTrue(it in 0f..1f) }
        val p = MascotStateEngine.start(BodyType.Ectomorph, 210.0, 40.0)
        assertTrue(p.upperBodyMass in 0f..1f && p.bellyFullness in 0f..1f)
    }

    @Test
    fun `a PR interrupts eating, and smaller reactions wait`() {
        val line = ReactionLine()
        assertTrue(line.offer(Reaction.EATING))
        assertTrue(line.offer(Reaction.NEW_PR_ROAR))
        assertFalse(line.offer(Reaction.HYDRATING))
        assertFalse(line.offer(Reaction.FULL_BURP))
        assertEquals(Reaction.FULL_BURP, line.finish())
        assertEquals(Reaction.HYDRATING, line.finish())
        assertNull(line.finish())
    }
}
