package com.d3nver.rage.domain

/**
 * Picks which of the character sheet drawings fits a body best.
 * The view then bends that drawing a little further to cover what is left between the two.
 */
object SoldierLook {

    /** A drawing by its number on the sheets, with how big each region was drawn, 0 to 1. */
    enum class Body(val drawing: Int, val upper: Float, val lower: Float, val belly: Float) {
        Thin(25, 0.04f, 0.08f, 0.02f),
        Beginner(21, 0.18f, 0.22f, 0.15f),
        SkinnyFat(9, 0.14f, 0.18f, 0.5f),
        Lean(2, 0.34f, 0.34f, 0.06f),
        Toned(22, 0.5f, 0.5f, 0.06f),
        Fit(3, 0.62f, 0.58f, 0.1f),
        VTaper(31, 0.78f, 0.45f, 0.02f),
        Big(23, 0.78f, 0.72f, 0.1f),
        Titan(24, 1f, 0.95f, 0.05f),
        SkippedLegs(17, 0.85f, 0.08f, 0.1f),
        OnlyLegs(18, 0.12f, 0.9f, 0.1f),
        Stocky(26, 0.42f, 0.5f, 0.68f),
        Overfed(4, 0.4f, 0.45f, 1f),
        BellyAndArms(20, 0.8f, 0.3f, 0.75f),
        Bulk(28, 0.65f, 0.6f, 0.85f),
        Powerlifter(29, 0.95f, 0.92f, 0.6f),
    }

    const val WINGS = 44
    private const val WEAK = 1

    fun body(scores: BodyScores): Body = Body.entries.minBy { distance(it, scores) }

    /** Keeps [current] until another drawing is clearly closer, so a slider at a border doesn't flicker. */
    fun body(scores: BodyScores, current: Body?): Body {
        val best = body(scores)
        return if (current != null && distance(current, scores) < distance(best, scores) + 0.012f) current else best
    }

    /** The drawing to show right now. Out of energy looks weak, whatever the body. */
    fun drawing(body: Body, energy: Float): Int = if (energy < 0.2f) WEAK else body.drawing

    fun drawing(reaction: Reaction, wings: Boolean): Int = when (reaction) {
        Reaction.HYDRATING -> 10
        Reaction.EATING -> if (wings) 46 else 5
        Reaction.FULL_BURP -> 6
        Reaction.WEAK_DIZZY -> WEAK
        Reaction.NEW_PR_ROAR -> 8
        Reaction.WING_UNLOCK -> 43
    }

    /** The drawing for each mood, for pages that show a moment instead of your own body. */
    fun drawing(mood: MascotBrain.Mood): Int = when (mood) {
        MascotBrain.Mood.IDLE -> 3
        MascotBrain.Mood.FLEX -> 19
        MascotBrain.Mood.PR -> 8
        MascotBrain.Mood.LIFT -> 7
        MascotBrain.Mood.RUN -> 13
        MascotBrain.Mood.EAT -> 5
        MascotBrain.Mood.REST -> 11
        MascotBrain.Mood.LOW -> 12
        MascotBrain.Mood.POINT -> 2
        MascotBrain.Mood.MEDAL -> 16
        MascotBrain.Mood.GUARD -> 23
    }

    /** The drawing on Home, or null to show your own body. */
    fun drawing(state: HomeState): Int? = when (state) {
        HomeState.DONE -> 14
        HomeState.REST_PLANNED -> 11
        HomeState.REST_BAD_DAY -> 12
        HomeState.WEEK_OFF -> WEAK
        HomeState.TRAINING -> 7
        HomeState.NEW, HomeState.FREE, HomeState.READY -> null
    }

    /** What he does while you log this lift. */
    fun training(lift: String): Int {
        val e = Exercises.find(lift) ?: return 7
        return when {
            e.name == "Chin-ups" -> 41
            e.name.endsWith("Row") && !e.name.startsWith("Upright") -> 42
            e.name.endsWith("Curl") && e.primary == Muscle.Biceps -> 19
            "Pull-ups" in e.name || e.name == "Dead Hang" || e.name.startsWith("Hanging") || e.name == "Toes-to-Bar" -> 41
            e.bodyweight -> 3 // no barbell in his hands when there is none in yours
            else -> 7
        }
    }

    /** On the Train page. */
    fun training(split: Splits.Split?): Int = if (split?.noGym != true) 7 else if (split.id == "home") 3 else 41

    /** These drawings already come with wings of their own. */
    fun hasOwnWings(drawing: Int): Boolean = drawing in 43..48

    private fun distance(b: Body, s: BodyScores): Float {
        val u = b.upper - s.upperBodyMass
        val l = b.lower - s.lowerBodyMass
        val f = b.belly - s.bellyFullness
        return u * u + l * l + f * f * 1.2f
    }
}
