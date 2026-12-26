package com.d3nver.rage.domain

/**
 * The hand-made drawing of each exercise. Every one is cut into parts and moves the way that exercise does.
 * On the sheets they are numbered 1 to 112; the files in assets/soldiers are 101.rig to 212.rig,
 * because 1 to 56 were already taken by the soldier's own drawings.
 */
object ExerciseDrawings {

    private const val BEFORE_FIRST = 100

    /** In the order of the sheets. A new drawing goes at the end. */
    val names: List<String> = listOf(
        "Bench", "DB Bench Press", "Machine Chest Press", "Incline Barbell Press", "Incline DB Press", "Decline Press", "Cable Fly",
        "Low-to-High Cable Fly", "High-to-Low Cable Fly", "Pec Deck", "Dips", "Negative Dips", "Push-ups", "Wall Push-ups", "Incline Push-ups",
        "Knee Push-ups", "Archer Push-ups", "One-Arm Push-ups", "Pull-ups", "Chin-ups", "Scapular Pull-ups", "Negative Pull-ups",
        "Archer Pull-ups", "Lat Pulldown", "Straight-Arm Pulldown", "One-Arm DB Row", "Barbell Row", "Seated Cable Row", "Chest-Supported Row",
        "T-Bar Row", "Inverted Row", "Bent-Knee Row", "Feet-Elevated Row", "Shrug", "Back Extension", "OHP", "DB Shoulder Press", "Arnold Press",
        "Front Raise", "Lateral Raise", "Upright Row", "Reverse Pec Deck", "Rear Delt Fly", "Face Pull", "Kettlebell Clean and Press",
        "Pike Push-ups", "Feet-Elevated Pike Push-ups", "Wall Handstand Push-ups", "Barbell Curl", "Incline DB Curl", "Preacher Curl",
        "Hammer Curl", "Cable Curl", "Triceps Pushdown", "Overhead Triceps Extension", "Skull Crusher", "Close-Grip Bench Press",
        "Diamond Push-ups", "Wrist Curl", "Reverse Curl", "Farmer's Carry", "Dead Hang", "Squat", "Front Squat", "Goblet Squat", "Leg Press",
        "Leg Extension", "Bulgarian Split Squat", "Lunge", "Walking Lunge", "Box Jump", "Burpees", "Chair Squat", "Bodyweight Squat",
        "Bodyweight Split Squat", "Rear-Foot-Elevated Split Squat", "Box Pistol Squat", "Pistol Squat", "Romanian Deadlift", "Leg Curl",
        "Sliding Leg Curl", "Negative Nordic Curl", "Nordic Curl", "Deadlift", "Hip Thrust", "Glute Bridge", "Single-Leg Glute Bridge",
        "Hip Abduction Machine", "Hip Adduction Machine", "Copenhagen Plank", "Standing Calf Raise", "Seated Calf Raise", "Bodyweight Calf Raise",
        "Single-Leg Calf Raise", "Tibialis Raise", "Plank", "Side Plank", "Hollow Hold", "Cable Crunch", "Cable Woodchop", "Lying Leg Raise",
        "Hanging Knee Raise", "Hanging Leg Raise", "Toes-to-Bar", "V-ups", "Floor Wiper", "Neck Extension", "Neck Flexion", "Outdoor Run",
        "Sprint Intervals", "Jump Rope", "Superman Hold",
    )

    private val byKey = names.withIndex().associate { (i, name) -> Calc.liftKey(name) to BEFORE_FIRST + 1 + i }

    /** The drawing that shows [lift], or null when there is none, for example an exercise somebody made up. */
    fun of(lift: String): Int? = byKey[Calc.liftKey(Exercises.find(lift)?.name ?: lift)]

    /** The drawing for a day without sets, or null. */
    fun ofDay(day: String): Int? = when (day) {
        "Easy run" -> of("Outdoor Run")
        "Intervals" -> of("Sprint Intervals")
        else -> null
    }
}
