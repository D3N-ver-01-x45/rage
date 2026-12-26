package com.d3nver.rage.ui

import com.d3nver.rage.data.LiftSet
import com.d3nver.rage.domain.BodyType
import com.d3nver.rage.domain.Calc
import com.d3nver.rage.domain.Setup
import com.d3nver.rage.domain.Training
import com.d3nver.rage.domain.Xp
import com.d3nver.rage.ui.MainViewModel.Saved
import com.d3nver.rage.ui.MainViewModel.SetupState
import com.d3nver.rage.ui.MainViewModel.Step

/**
 * Where you are, written as plain text. Android may close the app while you are in another one,
 * and hands this back when you return. Text it can't read (say, after an update) just means
 * starting at the normal page.
 */
object Place {

    fun of(step: Step?): ArrayList<String>? = when (step) {
        null -> null
        is Step.LogSet -> with(step.move) { listOf("log", name, "$sets", "$reps", unlocks.orEmpty()) }
        is Step.SetSaved -> with(step.saved) {
            listOf(
                "saved", "${step.restUntil}", result.name, "$xp", "${level.level}", "${level.into}", "${level.needed}", "$levelUp", unlocked.orEmpty(),
                "${set.day}", set.lift, "${set.weightKg}", "${set.reps}", "${set.bodyweight}",
            )
        }
        Step.DayDone -> listOf("done")
        Step.BadDay -> listOf("bad")
    }?.let(::ArrayList)

    fun step(s: List<String>?): Step? = read(s) {
        when (it[0]) {
            "log" -> Step.LogSet(Training.Move(it[1], it[2].toInt(), it[3].toInt(), it[4].ifEmpty { null }))
            "saved" -> Step.SetSaved(
                Saved(
                    // only what the page shows: the set itself is in the database
                    LiftSet(day = it[9].toLong(), lift = it[10], weightKg = it[11].toDouble(), reps = it[12].toInt(), bodyweight = it[13].toBoolean()),
                    Training.Result.valueOf(it[2]), it[3].toInt(), Xp.Level(it[4].toInt(), it[5].toInt(), it[6].toInt()), it[7].toBoolean(), it[8].ifEmpty { null },
                ),
                it[1].toLong(),
            )
            "done" -> Step.DayDone
            "bad" -> Step.BadDay
            else -> null
        }
    }

    fun of(setup: SetupState?): ArrayList<String>? = setup?.run {
        with(answers) {
            arrayListOf(
                page.name, "$again", following.orEmpty(), sex?.name.orEmpty(), age, "$metricHeight", cm, feet, inches, "$metricWeight", weight,
                activity?.name.orEmpty(), goal?.name.orEmpty(), place?.name.orEmpty(), days?.toString().orEmpty(), body.name, "$usePlan",
            )
        }
    }

    fun setup(s: List<String>?): SetupState? = read(s) {
        SetupState(
            Setup.Page.valueOf(it[0]),
            Setup.Answers(
                sex = it[3].ifEmpty { null }?.let(Calc.Sex::valueOf), age = it[4],
                metricHeight = it[5].toBoolean(), cm = it[6], feet = it[7], inches = it[8],
                metricWeight = it[9].toBoolean(), weight = it[10],
                activity = it[11].ifEmpty { null }?.let(Calc.ActivityLevel::valueOf), goal = it[12].ifEmpty { null }?.let(Calc.Goal::valueOf),
                place = it[13].ifEmpty { null }?.let(Setup.Place::valueOf), days = it[14].toIntOrNull(),
                body = BodyType.valueOf(it[15]), usePlan = it[16].toBoolean(),
            ),
            again = it[1].toBoolean(), following = it[2].ifEmpty { null },
        )
    }

    private fun <T> read(s: List<String>?, make: (List<String>) -> T?): T? = s?.let { runCatching { make(it) }.getOrNull() }
}
