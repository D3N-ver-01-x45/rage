package com.d3nver.rage.domain

import com.d3nver.rage.domain.Setup.Answers
import com.d3nver.rage.domain.Setup.Page
import com.d3nver.rage.domain.Setup.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupTest {
    private val full = Answers(
        sex = Calc.Sex.MALE, age = "22", cm = "172", weight = "70", activity = Calc.ActivityLevel.MODERATE,
        goal = Calc.Goal.CUT, place = Place.GYM, days = 4,
    )

    @Test fun nothingIsReadyUntilItIsAnswered() {
        val empty = Answers()
        for (p in listOf(Page.ABOUT, Page.SIZE, Page.ACTIVITY, Page.GOAL, Page.TRAINING, Page.RESULT)) assertFalse("$p", empty.ready(p))
        assertTrue(full.ready(Page.RESULT))
        assertFalse(full.copy(age = "7").ready(Page.ABOUT))
        assertFalse(full.copy(cm = "17").ready(Page.SIZE))
    }

    @Test fun burnedAndTargetComeFromTheAnswers() {
        // 10 x 70 + 6.25 x 172 - 5 x 22 + 5 = 1670, times 1.55
        assertEquals(2589, full.burned)
        assertEquals(2089, full.target)
        assertNull(full.copy(weight = "").target)
    }

    @Test fun feetAndPoundsGiveTheSameAnswer() {
        val us = full.heightIn(false).weightIn(false)
        assertEquals("5", us.feet)
        assertEquals("8", us.inches)
        assertEquals("154.3", us.weight)
        assertEquals(172.7, us.heightCm!!, 0.1)
        assertEquals(70.0, us.weightKg!!, 0.05)
        assertEquals("70", us.weightIn(true).weight)
        assertEquals(182.88, Answers(metricHeight = false, feet = "6").heightCm!!, 0.01)
        assertNull(Answers(metricHeight = false, feet = "6", inches = "x").heightCm)
    }

    @Test fun losingFatIsNotOfferedToTeensOrLightPeople() {
        assertTrue(Calc.Goal.CUT in full.goals)
        assertFalse(Calc.Goal.CUT in full.copy(age = "16").goals)
        assertFalse(Calc.Goal.CUT in full.copy(weight = "50").goals)
        assertFalse(full.copy(age = "16").ready(Page.GOAL)) // going back and changing your age asks again
    }

    @Test fun theTargetNeverGoesTooLow() {
        val small = Answers(sex = Calc.Sex.FEMALE, age = "45", cm = "150", weight = "50", activity = Calc.ActivityLevel.SEDENTARY, goal = Calc.Goal.CUT)
        assertEquals(1262, small.burned)
        assertEquals(1200, small.target)
        // when even the burn is under the floor, eat what you burn
        assertEquals(1142, small.copy(age = "65").target)
    }

    @Test fun everyAnswerLeadsToAPlanYouCanDoThere() {
        for (days in 2..6) {
            assertTrue(Setup.plan(Place.HOME, days).noGym)
            assertTrue(Setup.plan(Place.BAR, days).noGym)
            assertFalse(Setup.plan(Place.GYM, days).noGym)
        }
        for (days in 3..6) assertEquals(days, Setup.plan(Place.GYM, days).daysPerWeek)
    }
}
