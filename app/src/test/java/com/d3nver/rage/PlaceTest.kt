package com.d3nver.rage

import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.Setup
import com.d3nver.rage.domain.Training
import com.d3nver.rage.domain.Xp
import com.d3nver.rage.ui.MainViewModel.Saved
import com.d3nver.rage.ui.MainViewModel.SetupState
import com.d3nver.rage.ui.MainViewModel.Step
import com.d3nver.rage.ui.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Android closed the app in the background: you come back to the page you left. */
class PlaceTest {
    @Test fun `every training page comes back`() {
        val set = LiftSet(day = 20_000, lift = "Cable Fly", weightKg = 12.5, reps = 9)
        listOf(
            null, Step.DayDone, Step.BadDay,
            Step.LogSet(Training.Move("Cable Fly", 3, 12)),
            Step.LogSet(Training.Move("Wall Push-ups", 3, 12, "Knee Push-ups")),
            Step.SetSaved(Saved(set, Training.Result.RECORD, 10, Xp.Level(4, 30, 200), true, null), 1_790_000_000_000),
        ).forEach { assertEquals(it, Place.step(Place.of(it))) }
    }

    @Test fun `half finished setup answers come back`() {
        val empty = SetupState(Setup.Page.WELCOME, Setup.Answers(), again = false, following = null)
        val half = SetupState(
            Setup.Page.TRAINING,
            Setup.Answers(sex = Calc.Sex.entries[1], age = "2", metricHeight = false, feet = "5", inches = "", weight = "6,", goal = Calc.Goal.CUT, place = Setup.Place.BAR, days = 3, usePlan = false),
            again = true, following = "ppl",
        )
        listOf(null, empty, half).forEach { assertEquals(it, Place.setup(Place.of(it))) }
    }

    @Test fun `text from another version is ignored`() {
        assertNull(Place.step(listOf("log", "Bench")))
        assertNull(Place.step(emptyList()))
        assertNull(Place.setup(listOf("OLD_PAGE")))
    }
}
