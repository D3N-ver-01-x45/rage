package com.d3nver.rage.domain

import kotlin.math.roundToInt

/** The questions on first open, and what the app makes of the answers. No Android code, so it is easy to test. */
object Setup {
    enum class Page { WELCOME, ABOUT, SIZE, ACTIVITY, GOAL, TRAINING, CHARACTER, RESULT }

    enum class Place(val label: String, val hint: String) {
        GYM("At a gym", "Barbells, dumbbells and machines"),
        HOME("At home", "Only your body, no equipment"),
        BAR("At home, with a bar", "You have something to hang from"),
    }

    /** Text stays as typed, so a half finished number never jumps around. */
    data class Answers(
        val sex: Calc.Sex? = null,
        val age: String = "",
        val metricHeight: Boolean = true,
        val cm: String = "",
        val feet: String = "",
        val inches: String = "",
        val metricWeight: Boolean = true,
        val weight: String = "",
        val activity: Calc.ActivityLevel? = null,
        val goal: Calc.Goal? = null,
        val place: Place? = null,
        val days: Int? = null,
        val body: BodyType = BodyType.Ectomorph,
        val usePlan: Boolean = true,
    ) {
        val ageN: Int? get() = age.trim().toIntOrNull()?.takeIf { it in 13..100 }

        val heightCm: Double? get() {
            val h = if (metricHeight) cm.number() else feet.number()?.let { f -> (f * 12 + (if (inches.isBlank()) 0.0 else inches.number() ?: return null)) * CM_PER_INCH }
            return h?.takeIf { it in 100.0..250.0 }
        }

        val weightKg: Double? get() = weight.number()?.let { if (metricWeight) it else it * KG_PER_LB }?.takeIf { it in 25.0..350.0 }

        /** Losing fat isn't offered to everyone, see [Calc.canCut]. */
        val goals: List<Calc.Goal> get() {
            val ok = Calc.canCut(ageN ?: return Calc.Goal.entries, weightKg ?: return Calc.Goal.entries, heightCm ?: return Calc.Goal.entries)
            return Calc.Goal.entries.filter { ok || it != Calc.Goal.CUT }
        }

        fun ready(page: Page): Boolean = when (page) {
            Page.WELCOME, Page.CHARACTER -> true
            Page.ABOUT -> sex != null && ageN != null
            Page.SIZE -> heightCm != null && weightKg != null
            Page.ACTIVITY -> activity != null
            Page.GOAL -> goal in goals
            Page.TRAINING -> place != null && days != null
            Page.RESULT -> Page.entries.all { it == Page.RESULT || ready(it) }
        }

        /** Calories burned in a day. */
        val burned: Int? get() = Calc.tdee(sex ?: return null, weightKg ?: return null, heightCm ?: return null, ageN ?: return null, activity ?: return null).roundToInt()

        val target: Int? get() =
            Calc.dailyTarget(sex ?: return null, weightKg ?: return null, heightCm ?: return null, ageN ?: return null, activity ?: return null, goal ?: return null)

        /** Switching units keeps what you typed, converted. */
        fun heightIn(metric: Boolean): Answers {
            if (metric == metricHeight) return this
            val h = heightCm ?: return copy(metricHeight = metric)
            val inch = Math.round(h / CM_PER_INCH).toInt()
            return if (metric) copy(metricHeight = true, cm = "${Math.round(h)}") else copy(metricHeight = false, feet = "${inch / 12}", inches = "${inch % 12}")
        }

        fun weightIn(metric: Boolean): Answers {
            if (metric == metricWeight) return this
            val kg = weightKg ?: return copy(metricWeight = metric)
            return copy(metricWeight = metric, weight = (if (metric) kg else kg / KG_PER_LB).short())
        }
    }

    /** A first plan that fits where and how often you train. Our own picks, and easy to change in the library. */
    fun plan(place: Place, days: Int): Splits.Split = checkNotNull(
        Splits.find(
            when (place) {
                Place.HOME -> "home"
                Place.BAR -> "calis_1"
                Place.GYM -> when {
                    days <= 3 -> "full_body"
                    days == 4 -> "upper_lower"
                    days == 5 -> "pplul"
                    else -> "ppl"
                }
            },
        ),
    )

    fun Double.short(): String = (Math.round(this * 10) / 10.0).toString().removeSuffix(".0")

    private fun String.number(): Double? = trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }

    private const val CM_PER_INCH = 2.54
    private const val KG_PER_LB = 0.45359237
}
