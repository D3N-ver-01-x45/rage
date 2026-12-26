package com.d3nver.rage.domain

/**
 * How the muscle pictures are cut up. `body_front_parts.png` and `body_back_parts.png` hold one number per
 * pixel: 0 for nothing, else the place in [PARTS] plus one.
 */
object BodyArt {
    enum class Side(val file: String) { FRONT("front"), BACK("back") }

    /** In the order the files were numbered in. Don't reorder. */
    val PARTS = listOf(
        Muscle.UpperChest, Muscle.LowerChest, Muscle.FrontDelts, Muscle.SideDelts, Muscle.RearDelts, Muscle.Biceps,
        Muscle.Triceps, Muscle.TricepsLong, Muscle.Forearms, Muscle.Abs, Muscle.Obliques, Muscle.Traps, Muscle.MidBack,
        Muscle.Lats, Muscle.LowerBack, Muscle.Glutes, Muscle.SideGlutes, Muscle.Quads, Muscle.Hamstrings, Muscle.Adductors,
        Muscle.Calves, Muscle.Soleus, Muscle.Shins, Muscle.Neck,
    )

    /** A big muscle lights up with its parts. Obliques have their own place next to the abs. */
    fun parts(m: Muscle): Set<Muscle> =
        PARTS.filter { it == m || (it.parent == m && it != Muscle.Obliques) }.toSet()

    fun numbers(muscles: Collection<Muscle>): Set<Int> = muscles.flatMap { parts(it) }.map { PARTS.indexOf(it) + 1 }.toSet()

    /** Where you see this muscle best. */
    fun side(m: Muscle): Side = when (m) {
        Muscle.RearDelts, Muscle.Triceps, Muscle.TricepsLong, Muscle.Traps, Muscle.MidBack, Muscle.Lats, Muscle.LowerBack,
        Muscle.Glutes, Muscle.SideGlutes, Muscle.Hamstrings, Muscle.Calves, Muscle.Soleus -> Side.BACK
        else -> Side.FRONT
    }
}
