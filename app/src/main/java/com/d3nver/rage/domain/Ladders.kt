package com.d3nver.rage.domain

import com.d3nver.rage.data.LiftSet

/**
 * Bodyweight training has no plates to add, so you move to a harder version instead.
 * Where you stand is worked out from the log, so there is nothing to set up or store.
 * The order follows common calisthenics practice; the exact numbers are our own picks.
 */
object Ladders {

    /** [reps] in every set clears the step. Seconds for holds. */
    data class Step(val name: String, val reps: Int)
    data class Ladder(val name: String, val steps: List<Step>)

    /** This many sets at the target on one day clear a step. */
    const val SETS_TO_CLEAR = 3
    /** Fewer than this in your best set means the step is still too hard. */
    private const val TOO_FEW = 3
    private const val TOO_SHORT = 10

    private fun ladder(name: String, vararg steps: Pair<String, Int>) = Ladder(name, steps.map { Step(it.first, it.second) })

    val all: List<Ladder> = listOf(
        ladder("Push-up", "Wall Push-ups" to 15, "Incline Push-ups" to 12, "Knee Push-ups" to 12, "Push-ups" to 15, "Diamond Push-ups" to 12, "Archer Push-ups" to 8, "One-Arm Push-ups" to 5),
        ladder("Shoulder press", "Pike Push-ups" to 10, "Feet-Elevated Pike Push-ups" to 8, "Wall Handstand Push-ups" to 6),
        ladder("Dip", "Negative Dips" to 6, "Dips" to 12),
        ladder("Pull-up", "Dead Hang" to 30, "Scapular Pull-ups" to 10, "Negative Pull-ups" to 5, "Chin-ups" to 8, "Pull-ups" to 10, "Archer Pull-ups" to 6),
        ladder("Row", "Bent-Knee Row" to 12, "Inverted Row" to 12, "Feet-Elevated Row" to 10),
        ladder("Squat", "Chair Squat" to 15, "Bodyweight Squat" to 20, "Bodyweight Split Squat" to 12, "Rear-Foot-Elevated Split Squat" to 12, "Box Pistol Squat" to 8, "Pistol Squat" to 6),
        ladder("Hamstrings", "Glute Bridge" to 15, "Single-Leg Glute Bridge" to 12, "Sliding Leg Curl" to 10, "Negative Nordic Curl" to 5, "Nordic Curl" to 5),
        ladder("Calf raise", "Bodyweight Calf Raise" to 20, "Single-Leg Calf Raise" to 15),
        ladder("Core", "Plank" to 45, "Hollow Hold" to 30, "Lying Leg Raise" to 12, "V-ups" to 12),
        ladder("Hanging core", "Hanging Knee Raise" to 12, "Hanging Leg Raise" to 10, "Toes-to-Bar" to 8),
    )

    private val byKey: Map<String, Pair<Ladder, Int>> =
        all.flatMap { l -> l.steps.mapIndexed { i, s -> Calc.liftKey(s.name) to (l to i) } }.toMap()

    fun find(name: String): Ladder? = byKey[Calc.liftKey(name)]?.first
    fun step(name: String): Step? = byKey[Calc.liftKey(name)]?.let { (l, i) -> l.steps[i] }

    /** The harder version after this one, or null at the top. */
    fun next(name: String): Step? = byKey[Calc.liftKey(name)]?.let { (l, i) -> l.steps.getOrNull(i + 1) }

    /**
     * The step you are on, starting from [start]. Clearing a step moves you to the one after it,
     * and a step you can barely do sends you one back. Only days before [today] count, so the
     * list never changes under you in the middle of training.
     */
    fun current(start: String, lifts: List<LiftSet>, today: Long): String {
        val (ladder, from) = byKey[Calc.liftKey(start)] ?: return start
        var at = from
        lifts.filter { it.day < today }
            .mapNotNull { s -> byKey[Calc.liftKey(s.lift)]?.takeIf { it.first == ladder }?.let { Triple(s.day, it.second, s.reps) } }
            .groupBy { it.first }.toSortedMap().values.forEach { day ->
                val reps = day.groupBy({ it.second }, { it.third })
                val cleared = reps.filter { (i, r) -> r.count { it >= ladder.steps[i].reps } >= SETS_TO_CLEAR }.keys.maxOrNull()
                val best = reps[at]?.max()
                if (cleared != null && cleared >= at) at = minOf(cleared + 1, ladder.steps.lastIndex)
                else if (best != null && best < if (Training.isTimed(ladder.steps[at].name)) TOO_SHORT else TOO_FEW) at = maxOf(at - 1, 0)
            }
        return ladder.steps[at].name
    }

    /** A day of a split with every ladder exercise swapped for the step you are on. Other splits stay as they are. */
    fun climb(day: Splits.Day, lifts: List<LiftSet>, today: Long): Splits.Day =
        if (!day.ladders) day else day.copy(exercises = day.exercises.map { current(it, lifts, today) }.distinct())
}
