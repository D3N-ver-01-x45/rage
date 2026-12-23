package com.d3nver.rage.domain

/** What the mascot does and says. No Android code, so it is easy to unit test. */
object MascotBrain {

    enum class Mood { IDLE, FLEX, PR, LIFT, RUN, EAT, REST, LOW, POINT, MEDAL, GUARD }

    data class Act(val mood: Mood, val line: String)

    fun greeting(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning, soldier."
        in 12..17 -> "Good afternoon, soldier."
        else -> "Good evening, soldier."
    }

    /** Home: strong when the chain is alive, flame burns low until you log today. Never pushes when the coach says rest. */
    fun home(streak: Int, trainedToday: Boolean, restAdvised: Boolean = false): Act = when {
        restAdvised && trainedToday -> Act(Mood.MEDAL, "Good work. Now recover.")
        restAdvised -> Act(Mood.REST, "Go easy today.")
        streak == 0 -> Act(Mood.REST, "One set starts the chain.")
        !trainedToday -> Act(Mood.LOW, "Feed the flame. Log today.")
        streak >= 3 -> Act(Mood.FLEX, "Don't break the chain.")
        else -> Act(Mood.IDLE, "Good work today.")
    }

    private val taps = listOf(
        "Still standing.",
        "One more rep.",
        "Discipline first.",
        "Heavy is earned.",
        "Rest is training too.",
    )

    fun tapLine(taps: Int): String = this.taps[taps.mod(this.taps.size)]

    /** The pose shown while you log this type of workout. */
    fun forWorkout(type: String): Mood = when (type) {
        "Strength" -> Mood.LIFT
        "Run", "Ride" -> Mood.RUN
        "Swim", "HIIT" -> Mood.FLEX
        "Mobility" -> Mood.POINT
        else -> Mood.IDLE
    }
}
