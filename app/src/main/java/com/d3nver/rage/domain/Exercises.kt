package com.d3nver.rage.domain

import com.d3nver.rage.domain.Muscle.*

/** The exercise library: which muscles each lift works. Works offline, like everything else here. */
object Exercises {

    data class Exercise(
        val name: String,
        val primary: Muscle,
        val secondary: List<Muscle>,
        val isolation: Boolean,
        val bodyweight: Boolean,
    )

    private fun ex(
        name: String, primary: Muscle, vararg secondary: Muscle,
        isolation: Boolean = false, bodyweight: Boolean = false,
    ) = Exercise(name, primary, secondary.toList(), isolation, bodyweight)

    val all: List<Exercise> = listOf(
        ex("Bench", Chest, FrontDelts, Triceps),
        ex("Incline Barbell Press", UpperChest, FrontDelts, Triceps),
        ex("Incline DB Press", UpperChest, FrontDelts, Triceps),
        ex("Decline Press", LowerChest, Triceps, FrontDelts),
        ex("DB Bench Press", Chest, FrontDelts, Triceps),
        ex("Machine Chest Press", Chest, FrontDelts, Triceps),
        ex("Push-ups", Chest, Triceps, FrontDelts, Abs, bodyweight = true),
        ex("Dips", LowerChest, Triceps, FrontDelts, bodyweight = true),
        ex("Cable Fly", Chest, FrontDelts, isolation = true),
        ex("Low-to-High Cable Fly", UpperChest, FrontDelts, isolation = true),
        ex("High-to-Low Cable Fly", LowerChest, FrontDelts, isolation = true),
        ex("Pec Deck", Chest, FrontDelts, isolation = true),
        ex("OHP", FrontDelts, SideDelts, Triceps, UpperChest),
        ex("DB Shoulder Press", FrontDelts, SideDelts, Triceps),
        ex("Arnold Press", FrontDelts, SideDelts, Triceps),
        ex("Lateral Raise", SideDelts, RearDelts, Traps, isolation = true),
        ex("Front Raise", FrontDelts, UpperChest, SideDelts, isolation = true),
        ex("Reverse Pec Deck", RearDelts, MidBack, isolation = true),
        ex("Rear Delt Fly", RearDelts, MidBack, isolation = true),
        ex("Face Pull", RearDelts, MidBack, Traps),
        ex("Upright Row", SideDelts, Traps, Biceps),
        ex("Shrug", Traps, Forearms, isolation = true),
        ex("Pull-ups", Lats, Biceps, MidBack, Forearms, bodyweight = true),
        ex("Chin-ups", Lats, Biceps, MidBack, bodyweight = true),
        ex("Lat Pulldown", Lats, Biceps, MidBack),
        ex("Straight-Arm Pulldown", Lats, TricepsLong, isolation = true),
        ex("Barbell Row", MidBack, Lats, RearDelts, Biceps, LowerBack),
        ex("One-Arm DB Row", Lats, MidBack, Biceps, RearDelts),
        ex("Seated Cable Row", MidBack, Lats, Biceps, RearDelts),
        ex("Chest-Supported Row", MidBack, Lats, RearDelts, Biceps),
        ex("T-Bar Row", MidBack, Lats, Biceps, LowerBack),
        ex("Inverted Row", MidBack, Lats, Biceps, bodyweight = true),
        ex("Barbell Curl", Biceps, Forearms, isolation = true),
        ex("Incline DB Curl", Biceps, Forearms, isolation = true),
        ex("Preacher Curl", Biceps, Forearms, isolation = true),
        ex("Hammer Curl", Biceps, Forearms, isolation = true),
        ex("Cable Curl", Biceps, Forearms, isolation = true),
        ex("Triceps Pushdown", Triceps, isolation = true),
        ex("Overhead Triceps Extension", TricepsLong, isolation = true),
        ex("Skull Crusher", Triceps, isolation = true),
        ex("Close-Grip Bench Press", Triceps, Chest, FrontDelts),
        ex("Wrist Curl", Forearms, isolation = true),
        ex("Reverse Curl", Forearms, Biceps, isolation = true),
        ex("Farmer's Carry", Forearms, Traps, Obliques, Glutes),
        ex("Squat", Quads, Glutes, Adductors, LowerBack),
        ex("Front Squat", Quads, Glutes, Abs),
        ex("Goblet Squat", Quads, Glutes, Adductors),
        ex("Leg Press", Quads, Glutes, Adductors),
        ex("Bulgarian Split Squat", Quads, Glutes, Adductors),
        ex("Lunge", Quads, Glutes, Hamstrings),
        ex("Leg Extension", Quads, isolation = true),
        ex("Deadlift", Glutes, Hamstrings, LowerBack, Traps, Quads, Forearms),
        ex("Romanian Deadlift", Hamstrings, Glutes, LowerBack),
        ex("Leg Curl", Hamstrings, Calves, isolation = true),
        ex("Hip Thrust", Glutes, Hamstrings, Quads),
        ex("Back Extension", LowerBack, Glutes, Hamstrings, bodyweight = true),
        ex("Hip Abduction Machine", SideGlutes, Glutes, isolation = true),
        ex("Hip Adduction Machine", Adductors, isolation = true),
        ex("Copenhagen Plank", Adductors, Obliques, isolation = true, bodyweight = true),
        ex("Standing Calf Raise", Calves, isolation = true),
        ex("Seated Calf Raise", Soleus, isolation = true),
        ex("Tibialis Raise", Shins, isolation = true, bodyweight = true),
        ex("Cable Crunch", Abs, Obliques, isolation = true),
        ex("Hanging Leg Raise", Abs, Obliques, isolation = true, bodyweight = true),
        ex("Plank", Abs, Obliques, isolation = true, bodyweight = true),
        ex("Side Plank", Obliques, SideGlutes, isolation = true, bodyweight = true),
        ex("Cable Woodchop", Obliques, Abs, isolation = true),
        ex("Neck Extension", Neck, Traps, isolation = true),
        ex("Kettlebell Clean and Press", FrontDelts, Glutes, Triceps, Traps),
        ex("Box Jump", Quads, Glutes, Calves, bodyweight = true),
        ex("Floor Wiper", Abs, Obliques, bodyweight = true),
        // no gym needed
        ex("Wall Push-ups", Chest, Triceps, FrontDelts, bodyweight = true),
        ex("Incline Push-ups", Chest, Triceps, FrontDelts, bodyweight = true),
        ex("Knee Push-ups", Chest, Triceps, FrontDelts, bodyweight = true),
        ex("Diamond Push-ups", Triceps, Chest, FrontDelts, bodyweight = true),
        ex("Archer Push-ups", Chest, Triceps, FrontDelts, Abs, bodyweight = true),
        ex("One-Arm Push-ups", Chest, Triceps, FrontDelts, Obliques, bodyweight = true),
        ex("Pike Push-ups", FrontDelts, Triceps, UpperChest, bodyweight = true),
        ex("Feet-Elevated Pike Push-ups", FrontDelts, Triceps, UpperChest, bodyweight = true),
        ex("Wall Handstand Push-ups", FrontDelts, Triceps, Traps, bodyweight = true),
        ex("Negative Dips", LowerChest, Triceps, FrontDelts, bodyweight = true),
        ex("Dead Hang", Forearms, Lats, isolation = true, bodyweight = true),
        ex("Scapular Pull-ups", Lats, Traps, Forearms, bodyweight = true),
        ex("Negative Pull-ups", Lats, Biceps, MidBack, Forearms, bodyweight = true),
        ex("Archer Pull-ups", Lats, Biceps, MidBack, Forearms, bodyweight = true),
        ex("Bent-Knee Row", MidBack, Lats, Biceps, bodyweight = true),
        ex("Feet-Elevated Row", MidBack, Lats, Biceps, RearDelts, bodyweight = true),
        ex("Chair Squat", Quads, Glutes, bodyweight = true),
        ex("Bodyweight Squat", Quads, Glutes, Adductors, bodyweight = true),
        ex("Bodyweight Split Squat", Quads, Glutes, Adductors, bodyweight = true),
        ex("Rear-Foot-Elevated Split Squat", Quads, Glutes, Adductors, bodyweight = true),
        ex("Box Pistol Squat", Quads, Glutes, Adductors, bodyweight = true),
        ex("Pistol Squat", Quads, Glutes, Adductors, bodyweight = true),
        ex("Walking Lunge", Quads, Glutes, Hamstrings, bodyweight = true),
        ex("Glute Bridge", Glutes, Hamstrings, bodyweight = true),
        ex("Single-Leg Glute Bridge", Glutes, Hamstrings, SideGlutes, bodyweight = true),
        ex("Sliding Leg Curl", Hamstrings, Glutes, bodyweight = true),
        ex("Negative Nordic Curl", Hamstrings, Calves, isolation = true, bodyweight = true),
        ex("Nordic Curl", Hamstrings, Calves, isolation = true, bodyweight = true),
        ex("Bodyweight Calf Raise", Calves, isolation = true, bodyweight = true),
        ex("Single-Leg Calf Raise", Calves, isolation = true, bodyweight = true),
        ex("Hollow Hold", Abs, Obliques, isolation = true, bodyweight = true),
        ex("Lying Leg Raise", Abs, Obliques, isolation = true, bodyweight = true),
        ex("V-ups", Abs, Obliques, isolation = true, bodyweight = true),
        ex("Hanging Knee Raise", Abs, Obliques, isolation = true, bodyweight = true),
        ex("Toes-to-Bar", Abs, Lats, Forearms, bodyweight = true),
        ex("Burpees", Quads, Chest, Abs, bodyweight = true),
        ex("Jump Rope", Calves, Quads, Forearms, bodyweight = true),
        ex("Superman Hold", LowerBack, Glutes, Traps, isolation = true, bodyweight = true),
        ex("Neck Flexion", Neck, isolation = true),
    )

    /** Other names people type for the same lift. */
    private val aliases = mapOf(
        "bench press" to "Bench", "barbell bench press" to "Bench", "flat bench" to "Bench",
        "back squat" to "Squat", "barbell squat" to "Squat",
        "overhead press" to "OHP", "military press" to "OHP", "shoulder press" to "DB Shoulder Press",
        "conventional deadlift" to "Deadlift", "rdl" to "Romanian Deadlift",
        "pull up" to "Pull-ups", "pull-up" to "Pull-ups", "pullups" to "Pull-ups", "pull ups" to "Pull-ups",
        "chin up" to "Chin-ups", "chin-up" to "Chin-ups", "chin ups" to "Chin-ups",
        "push up" to "Push-ups", "push-up" to "Push-ups", "pushups" to "Push-ups", "push ups" to "Push-ups",
        "dip" to "Dips", "chest dip" to "Dips", "burpee" to "Burpees", "skipping rope" to "Jump Rope", "superman" to "Superman Hold",
        "bicep curl" to "Barbell Curl", "biceps curl" to "Barbell Curl", "curl" to "Barbell Curl",
        "tricep pushdown" to "Triceps Pushdown", "pulldown" to "Lat Pulldown",
        "calf raise" to "Standing Calf Raise", "lateral raises" to "Lateral Raise",
    )

    private val byKey = all.associateBy { Calc.liftKey(it.name) }

    /** The library entry for what was typed, or null for an exercise the app doesn't know. */
    fun find(name: String): Exercise? {
        val key = Calc.liftKey(name)
        return byKey[key] ?: aliases[key]?.let { byKey[Calc.liftKey(it)] }
    }

    /** The name to read on a page. Stored names stay as they are, so old sets keep matching. */
    fun title(name: String): String = when (name) {
        "OHP" -> "Overhead press"
        "Bench" -> "Bench press"
        else -> name
    }

    /** Library names that match while you type, best matches first. */
    fun suggest(typed: String, limit: Int = 6): List<Exercise> {
        val words = Calc.liftKey(typed).split(' ', '-').filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        return all
            .filter { e -> words.all { it in Calc.liftKey(e.name) || it in e.primary.label.lowercase() } }
            .sortedByDescending { Calc.liftKey(it.name).startsWith(words.first()) }
            .take(limit)
    }

    /** Isolation work for one muscle. The lift hits it hardest, but helpers never switch off fully. */
    fun isolationFor(muscle: Muscle): List<Exercise> =
        all.filter { it.isolation && (it.primary == muscle || it.primary.parent == muscle) }

    fun compoundFor(muscle: Muscle): List<Exercise> =
        all.filter { !it.isolation && (it.primary == muscle || it.primary.parent == muscle) }
}
