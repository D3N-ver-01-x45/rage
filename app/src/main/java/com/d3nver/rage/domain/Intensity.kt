package com.d3nver.rage.domain

/**
 * How hard a session was. [level] is what the database stores (Workout.intensity),
 * so never renumber these.
 */
enum class Intensity(val level: Int, val label: String, val line: String) {
    EASY(1, "Easy", "Easy day. Still counts."),
    MODERATE(2, "Moderate", "Steady work, soldier."),
    HARD(3, "Hard", "That one will hurt. Good."),
    BEAST(4, "Beast", "Beast mode. No mercy.");

    companion object {
        fun of(level: Int): Intensity = entries[(level - 1).coerceIn(0, entries.lastIndex)]
    }
}
