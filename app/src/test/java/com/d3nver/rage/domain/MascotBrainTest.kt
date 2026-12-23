package com.d3nver.rage.domain

import com.d3nver.rage.domain.MascotBrain.Mood
import org.junit.Assert.assertEquals
import org.junit.Test

class MascotBrainTest {

    @Test fun home_followsTheStreak() {
        assertEquals(Mood.REST, MascotBrain.home(0, trainedToday = false).mood)
        assertEquals(Mood.LOW, MascotBrain.home(5, trainedToday = false).mood)
        assertEquals(Mood.IDLE, MascotBrain.home(1, trainedToday = true).mood)
        assertEquals(Mood.FLEX, MascotBrain.home(3, trainedToday = true).mood)
    }

    @Test fun intensity_keepsTheStoredNumbers() {
        assertEquals(listOf(1, 2, 3, 4), Intensity.entries.map { it.level })
        assertEquals(Intensity.EASY, Intensity.of(0))
        assertEquals(Intensity.BEAST, Intensity.of(9))
    }
}
