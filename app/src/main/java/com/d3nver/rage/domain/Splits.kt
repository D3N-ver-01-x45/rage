package com.d3nver.rage.domain

import com.d3nver.rage.domain.Muscle.*
import java.time.LocalDate

/**
 * The split library. The weeks are examples: the structure follows how each split is
 * commonly described, the exercises are our own picks from [Exercises].
 */
object Splits {

    data class Day(
        val name: String, val muscles: List<Muscle>, val exercises: List<String>,
        /** Bodyweight days: each exercise is where you start on its ladder, see [Ladders]. */
        val ladders: Boolean = false,
        /** Sets per exercise on a ladder day. */
        val sets: Int = 3,
    )

    data class Split(
        val id: String,
        val name: String,
        val tagline: String,
        /** Monday to Sunday. null = rest. */
        val week: List<Day?>,
        val bestFor: String,
        val note: String,
        val noGym: Boolean = false,
        /** The split that comes after this one. */
        val next: String? = null,
    ) {
        val daysPerWeek: Int get() = week.count { it != null }
        /** The different days, in the order they come. */
        val days: List<Day> get() = week.filterNotNull().distinct()
        /** The ladders you climb here, with the step each one starts on. */
        val ladders: List<Pair<Ladders.Ladder, String>> get() =
            days.filter { it.ladders }.flatMap { it.exercises }.mapNotNull { e -> Ladders.find(e)?.let { it to e } }.distinctBy { it.first }
        fun on(epochDay: Long): Day? = week[LocalDate.ofEpochDay(epochDay).dayOfWeek.ordinal]
        /** Which training day of the week it is, from 1, or null on a rest day. */
        fun numberOn(epochDay: Long): Int? =
            on(epochDay)?.let { week.take(LocalDate.ofEpochDay(epochDay).dayOfWeek.ordinal + 1).count { d -> d != null } }
    }

    // ---------- days used by more than one split ----------

    private val push = Day("Push", listOf(Chest, FrontDelts, SideDelts, Triceps), listOf("Bench", "Incline DB Press", "OHP", "Lateral Raise", "Triceps Pushdown"))
    private val pull = Day("Pull", listOf(Lats, MidBack, RearDelts, Biceps), listOf("Pull-ups", "Barbell Row", "Seated Cable Row", "Face Pull", "Barbell Curl", "Hammer Curl"))
    private val legs = Day("Legs", listOf(Quads, Hamstrings, Glutes, Calves), listOf("Squat", "Romanian Deadlift", "Leg Press", "Leg Curl", "Standing Calf Raise"))
    private val upper = Day("Upper", listOf(Chest, Lats, Shoulders, Biceps, Triceps), listOf("Bench", "Barbell Row", "OHP", "Lat Pulldown", "Barbell Curl", "Triceps Pushdown"))
    private val lower = Day("Lower", listOf(Quads, Hamstrings, Glutes, Calves, Abs), listOf("Squat", "Romanian Deadlift", "Leg Press", "Leg Curl", "Standing Calf Raise", "Hanging Leg Raise"))
    private val fullA = Day("Full body A", listOf(Quads, Chest, MidBack, SideDelts, Abs), listOf("Squat", "Bench", "Barbell Row", "Lateral Raise", "Plank"))
    private val fullB = Day("Full body B", listOf(Hamstrings, FrontDelts, Lats, Biceps), listOf("Romanian Deadlift", "OHP", "Lat Pulldown", "Leg Press", "Barbell Curl"))
    private val fullC = Day("Full body C", listOf(Quads, UpperChest, MidBack, Triceps), listOf("Leg Press", "Incline DB Press", "Seated Cable Row", "Leg Curl", "Triceps Pushdown"))
    private val mobility = Day("Mobility", emptyList(), emptyList())
    private val cardio = Day("Cardio", listOf(Quads, Calves), emptyList())
    private val easyRun = Day("Easy run", listOf(Quads, Hamstrings, Calves), emptyList())

    private val chestBack = Day("Chest and back", listOf(Chest, Lats, MidBack), listOf("Bench", "Incline DB Press", "Cable Fly", "Pull-ups", "Barbell Row", "Lat Pulldown"))
    private val shouldersArms = Day("Shoulders and arms", listOf(Shoulders, Biceps, Triceps, Forearms), listOf("OHP", "Lateral Raise", "Rear Delt Fly", "Barbell Curl", "Skull Crusher", "Wrist Curl"))
    private val arnoldLegs = Day("Legs", listOf(Quads, Hamstrings, Calves, Abs), listOf("Squat", "Romanian Deadlift", "Lunge", "Leg Curl", "Standing Calf Raise", "Cable Crunch"))

    private val batTorso = Day("Wings", listOf(UpperChest, Lats, MidBack), listOf("Incline Barbell Press", "Incline DB Press", "Lat Pulldown", "Chest-Supported Row", "Cable Fly"))
    private val batArms = Day("Cape and arms", listOf(SideDelts, RearDelts, Biceps, TricepsLong), listOf("OHP", "Lateral Raise", "Reverse Pec Deck", "Incline DB Curl", "Overhead Triceps Extension"))

    private val torso = Day("Torso", listOf(Chest, Lats, MidBack, Shoulders, Abs), listOf("Bench", "Barbell Row", "Lat Pulldown", "OHP", "Lateral Raise", "Cable Crunch"))
    private val limbs = Day("Limbs", listOf(Quads, Hamstrings, Biceps, Triceps, Calves), listOf("Squat", "Romanian Deadlift", "Leg Curl", "Barbell Curl", "Overhead Triceps Extension", "Standing Calf Raise"))
    private val front = Day("Front", listOf(Quads, Chest, FrontDelts, Biceps, Abs), listOf("Front Squat", "Bench", "OHP", "Leg Extension", "Barbell Curl"))
    private val back = Day("Back side", listOf(Hamstrings, Glutes, Lats, RearDelts, Triceps), listOf("Romanian Deadlift", "Barbell Row", "Lat Pulldown", "Leg Curl", "Reverse Pec Deck", "Triceps Pushdown"))
    private val pushAll = Day("Push, legs too", listOf(Quads, Chest, Shoulders, Triceps), listOf("Squat", "Bench", "OHP", "Leg Extension", "Triceps Pushdown"))
    private val pullAll = Day("Pull, legs too", listOf(Hamstrings, Lats, MidBack, RearDelts, Biceps), listOf("Romanian Deadlift", "Pull-ups", "Barbell Row", "Leg Curl", "Face Pull", "Barbell Curl"))

    private fun climb(name: String, muscles: List<Muscle>, vararg from: String, sets: Int = 3) = Day(name, muscles, from.toList(), ladders = true, sets = sets)
    private val homeA = climb("Home A", listOf(Quads, Chest, MidBack, Abs), "Chair Squat", "Incline Push-ups", "Bent-Knee Row", "Plank")
    private val homeB = climb("Home B", listOf(Glutes, Chest, MidBack, Calves), "Glute Bridge", "Incline Push-ups", "Bent-Knee Row", "Bodyweight Calf Raise")
    private val homeC = climb("Home C", listOf(Quads, FrontDelts, Glutes, Abs), "Chair Squat", "Pike Push-ups", "Glute Bridge", "Plank")
    private val calisA = climb("Full body A", listOf(Quads, Chest, Lats, MidBack, Abs), "Chair Squat", "Incline Push-ups", "Dead Hang", "Bent-Knee Row", "Plank")
    private val calisB = climb("Full body B", listOf(Glutes, Chest, MidBack, Lats, Calves), "Glute Bridge", "Incline Push-ups", "Bent-Knee Row", "Dead Hang", "Bodyweight Calf Raise")
    private val calisC = climb("Full body C", listOf(Quads, Glutes, Chest, Lats, Abs), "Chair Squat", "Glute Bridge", "Incline Push-ups", "Dead Hang", "Plank")
    private val calisUpper = climb("Upper", listOf(Chest, Lats, FrontDelts, MidBack, Triceps), "Push-ups", "Negative Pull-ups", "Pike Push-ups", "Inverted Row", "Negative Dips")
    private val calisLower = climb("Lower", listOf(Quads, Glutes, Hamstrings, Calves, Abs), "Bodyweight Split Squat", "Single-Leg Glute Bridge", "Bodyweight Calf Raise", "Hollow Hold")
    private val growUpper = climb("Upper", listOf(Chest, Lats, Shoulders, MidBack, Triceps), "Pull-ups", "Dips", "Feet-Elevated Row", "Diamond Push-ups", "Feet-Elevated Pike Push-ups", sets = 4)
    private val growLower = climb("Lower", listOf(Quads, Hamstrings, Glutes, Calves, Abs), "Rear-Foot-Elevated Split Squat", "Sliding Leg Curl", "Walking Lunge", "Single-Leg Calf Raise", "Hanging Knee Raise", sets = 4)

    val all: List<Split> = listOf(
        // ---------- no gym ----------
        Split(
            "home", "Home Workout", "No gym, three times a week",
            listOf(homeA, null, homeB, null, homeC, null, null),
            "Training at home, from your first push-up on.",
            "Rows need a sturdy table or a low bar. Test that it holds you first. No table? Add a backpack row to the day instead.",
            noGym = true,
        ),
        Split(
            "calis_1", "Calisthenics 1", "Beginner, learn every move",
            listOf(calisA, null, calisB, null, calisC, null, null),
            "Anyone who can't do 5 pull-ups yet.",
            "You need a pull-up bar. Move to level 2 when your list shows Push-ups and Negative Pull-ups.",
            noGym = true, next = "calis_2",
        ),
        Split(
            "calis_2", "Calisthenics 2", "Strength, own the basics",
            listOf(calisUpper, calisLower, null, calisUpper, calisLower, null, null),
            "People who can do 5 full push-ups.",
            "You need a pull-up bar and something to dip on. Move to level 3 when your list shows Pull-ups and Dips.",
            noGym = true, next = "calis_3",
        ),
        Split(
            "calis_3", "Calisthenics 3", "Hypertrophy, more hard sets",
            listOf(growUpper, growLower, null, growUpper, growLower, null, null),
            "Building muscle once the basics are easy.",
            "Four sets of everything, for more weekly sets. Stop 1 to 2 reps before failure. At the top of a ladder, add reps or a loaded backpack.",
            noGym = true,
        ),
        // ---------- gym ----------
        Split(
            "full_body", "Full Body", "Everything, three times a week",
            listOf(fullA, null, fullB, null, fullC, null, null),
            "Beginners and busy weeks.",
            "Every muscle gets work often, and a missed day hurts least here. Sessions grow long as you add sets.",
        ),
        Split(
            "upper_lower", "Upper Lower", "Top half, bottom half, twice each",
            listOf(upper, lower, null, upper, lower, null, null),
            "Most people with 4 days.",
            "Arms and side delts can get squeezed out on upper days, so do them before you get tired now and then.",
        ),
        Split(
            "ppl", "Push Pull Legs", "The gym classic",
            listOf(push, pull, legs, push, pull, legs, null),
            "Lifters who like 6 shorter days.",
            "Six days is a lot. With only 3 days, each muscle is trained just once a week.",
        ),
        Split(
            "pplul", "PPL + Upper Lower", "Five days, everything twice",
            listOf(push, pull, legs, null, upper, lower, null),
            "Lifters with 5 days.",
            "Some versions train Monday to Friday and take the weekend off. Both are fine.",
        ),
        Split(
            "arnold", "Arnold Split", "Chest with back, shoulders with arms",
            listOf(chestBack, shouldersArms, arnoldLegs, chestBack, shouldersArms, arnoldLegs, null),
            "Experienced lifters who recover well.",
            "Named after Arnold Schwarzenegger. Guides differ on the details. Hard for a beginner to recover from.",
        ),
        Split(
            "batman", "Batman Split", "Built for the V shape",
            listOf(batTorso, batArms, legs, batTorso, batArms, legs, null),
            "Experienced lifters who want wide shoulders and lats.",
            "A social media name with no official version. The common one is the Arnold split with more upper chest, " +
                "side delts and lats. It is not how the film actors trained.",
        ),
        Split(
            "bro", "Bro Split", "One muscle a day",
            listOf(
                Day("Chest", listOf(Chest, UpperChest, LowerChest), listOf("Bench", "Incline DB Press", "Cable Fly", "Dips")),
                Day("Back", listOf(Lats, MidBack, Traps), listOf("Pull-ups", "Barbell Row", "Lat Pulldown", "Seated Cable Row", "Shrug")),
                Day("Legs", listOf(Quads, Hamstrings, Glutes, Calves), listOf("Squat", "Leg Press", "Romanian Deadlift", "Leg Extension", "Leg Curl", "Standing Calf Raise")),
                Day("Shoulders", listOf(FrontDelts, SideDelts, RearDelts), listOf("OHP", "Lateral Raise", "Reverse Pec Deck", "Face Pull")),
                Day("Arms", listOf(Biceps, Triceps, Forearms), listOf("Barbell Curl", "Incline DB Curl", "Hammer Curl", "Overhead Triceps Extension", "Triceps Pushdown")),
                null, null,
            ),
            "People who love one focus per day.",
            "It can work if your weekly sets are enough. Miss a day and that muscle waits a whole week.",
        ),
        Split(
            "army", "Army Style", "Strong, fast and hard to tire",
            listOf(
                Day("Strength", listOf(Glutes, FrontDelts, MidBack, Quads, Abs), listOf("Deadlift", "OHP", "Barbell Row", "Goblet Squat", "Plank")),
                Day("Intervals", listOf(Quads, Hamstrings, Calves), emptyList()),
                Day("Calisthenics", listOf(Chest, Lats, Forearms, Abs), listOf("Push-ups", "Pull-ups", "Farmer's Carry", "Plank")),
                easyRun,
                Day("Strength 2", listOf(Quads, Chest, Lats, LowerBack), listOf("Squat", "Bench", "Pull-ups", "Lunge", "Back Extension")),
                mobility, null,
            ),
            "All-round fitness and test preparation.",
            "Inspired by the mix of strength, running and recovery in US Army fitness training. Not an official Army plan. " +
                "Build up running slowly.",
        ),
        Split(
            "spartan", "Spartan Circuit", "Strength plus one brutal circuit",
            listOf(
                Day("Strength", listOf(Glutes, Chest, Lats, Quads), listOf("Deadlift", "Push-ups", "Pull-ups", "Goblet Squat")),
                null,
                Day("Circuit", listOf(Quads, FrontDelts, Chest, Abs), listOf("Kettlebell Clean and Press", "Box Jump", "Push-ups", "Inverted Row", "Floor Wiper")),
                null,
                Day("Strength 2", listOf(Quads, FrontDelts, MidBack, Abs), listOf("Squat", "OHP", "Barbell Row", "Hanging Leg Raise")),
                Day("Easy cardio", listOf(Quads, Calves), emptyList()), null,
            ),
            "People who enjoy conditioning.",
            "Inspired by the 300-rep test made for the 2007 film cast. That was a one-time test, not a weekly plan, " +
                "so this circuit is smaller. Step down from box jumps.",
        ),
        Split(
            "torso_limbs", "Torso Limbs", "Fresh arms every time",
            listOf(torso, limbs, null, torso, limbs, null, null),
            "Lifters who want more arm work.",
            "Limb days run long, and Monday's pressing can still be in your triceps on Tuesday.",
        ),
        Split(
            "front_back", "Front Back", "Mirror muscles, then the rest",
            listOf(front, back, null, front, back, null, null),
            "Lifters who like balanced days.",
            "Also called anterior posterior. Versions disagree on where arms go. Your lower back works on both days.",
        ),
        Split(
            "push_pull", "Push Pull", "Two days, legs included",
            listOf(pushAll, pullAll, null, pushAll, pullAll, null, null),
            "4-day lifters who hate leg day.",
            "Add calves, abs and side delts on purpose, because this split skips them easily.",
        ),
        Split(
            "421", "4-2-1", "4 lift, 2 cardio, 1 mobility",
            listOf(upper, lower, cardio, upper, lower, cardio, mobility),
            "People who want muscle and fitness.",
            "A popular TikTok week. The order is up to you. There is no full rest day, so keep mobility really easy.",
        ),
        Split(
            "321", "3-2-1", "3 lift, 2 Pilates, 1 cardio",
            listOf(
                lower, Day("Pilates", listOf(Abs, Obliques, Glutes), emptyList()), upper, cardio, fullA,
                Day("Pilates", listOf(Abs, Obliques, Glutes), emptyList()), null,
            ),
            "People who like variety.",
            "A popular TikTok week. Some versions swap the Pilates and cardio days.",
        ),
    )

    fun find(id: String?): Split? = all.firstOrNull { it.id == id }
}
