package com.d3nver.rage.domain

/** What Home shows and what the soldier says. He shows how you are doing, he never begs. */
enum class HomeState {
    /** Nothing was ever logged. */
    NEW,
    /** No split followed and nothing trained yet today. */
    FREE,
    READY, TRAINING, DONE, REST_PLANNED, REST_BAD_DAY, WEEK_OFF;

    companion object {
        const val WEEK = 7

        fun of(
            today: Long, trained: Set<Long>, rest: Streak.Rest?, dayPlanned: Boolean, followsSplit: Boolean, running: Boolean,
        ): HomeState {
            val last = trained.filter { it <= today }.maxOrNull()
            return when {
                running -> TRAINING
                last == null -> NEW
                last == today -> DONE
                rest == Streak.Rest.BAD_DAY -> REST_BAD_DAY
                today - last >= WEEK -> WEEK_OFF
                followsSplit && !dayPlanned -> REST_PLANNED
                followsSplit -> READY
                else -> FREE
            }
        }
    }
}

fun HomeState.says(dayTitle: String, streak: Int, setsDone: Int, setsPlanned: Int): String = when (this) {
    HomeState.NEW -> "One set starts everything."
    HomeState.FREE -> "Your call today, soldier."
    HomeState.READY -> "$dayTitle. Beat your last one."
    HomeState.TRAINING -> if (setsDone * 2 >= setsPlanned) "More than half done. Finish it." else "Warm now. Next set."
    HomeState.DONE -> if (streak > 1) "That's $streak. Every set shows." else "Day one. Every set shows."
    HomeState.REST_PLANNED -> "Rest is part of the plan."
    HomeState.REST_BAD_DAY -> "Rest today. Go back stronger tomorrow."
    HomeState.WEEK_OFF -> "I don't feel like moving at all."
}

/** The line under the load bar. */
fun HomeState.note(load: Load.DayLoad?): String = when (this) {
    HomeState.REST_PLANNED -> "Rest day. Your streak is safe."
    HomeState.REST_BAD_DAY -> "Rest saved. Your streak is safe."
    HomeState.WEEK_OFF -> "One set wakes him up."
    HomeState.TRAINING, HomeState.DONE -> when (load?.level) {
        Load.Level.LIGHT -> "A light day. Those count too."
        Load.Level.STEADY -> "A steady day. Your usual is 1.0x."
        Load.Level.USUAL -> "Right at your usual day."
        Load.Level.HARD -> "A hard day. Your usual is 1.0x."
        Load.Level.ALL_OUT -> "All out. Keep tomorrow light."
        null -> "No training yet. No work, no mark."
    }
    else -> "No training yet. No work, no mark."
}
