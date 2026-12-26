package com.d3nver.rage.domain

import com.d3nver.rage.domain.SoldierLook.Body
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoldierLookTest {

    private fun body(upper: Float, lower: Float, belly: Float) = SoldierLook.body(BodyScores(upper, lower, belly, 0.8f))

    @Test
    fun `the drawing follows what you train and eat`() {
        assertEquals(Body.Thin, body(0f, 0f, 0f))
        assertEquals(Body.SkippedLegs, body(0.9f, 0.05f, 0f))
        assertEquals(Body.OnlyLegs, body(0.1f, 0.95f, 0f))
        assertEquals(Body.Titan, body(1f, 1f, 0f))
        assertEquals(Body.Overfed, body(0.4f, 0.4f, 1f))
    }

    @Test
    fun `every drawing can be reached`() {
        Body.entries.forEach { assertEquals(it, body(it.upper, it.lower, it.belly)) }
    }

    @Test
    fun `a slider near a border keeps the drawing it had`() {
        val a = Body.Toned
        val b = Body.Fit
        fun between(t: Float) = BodyScores(a.upper + (b.upper - a.upper) * t, a.lower + (b.lower - a.lower) * t, a.belly + (b.belly - a.belly) * t, 0.8f)
        assertEquals(a, SoldierLook.body(between(0.52f), a))
        assertEquals(b, SoldierLook.body(between(0.52f), b))
        assertEquals(b, SoldierLook.body(between(1f), a))
    }

    @Test
    fun `no energy looks weak and wings change the meal`() {
        assertEquals(1, SoldierLook.drawing(Body.Titan, 0.1f))
        assertEquals(5, SoldierLook.drawing(Reaction.EATING, wings = false))
        assertTrue(SoldierLook.hasOwnWings(SoldierLook.drawing(Reaction.EATING, wings = true)))
    }
}
