package com.d3nver.rage.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * All dates are stored as "epoch days" (days since 1970-01-01).
 * Use LocalDate.ofEpochDay(day) to turn one back into a date.
 */

/** One training session. intensity: 1 = Easy, 2 = Moderate, 3 = Hard, 4 = Beast. */
@Entity(tableName = "workouts", indices = [Index("day")])
data class Workout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val type: String,
    val minutes: Int,
    val intensity: Int,
    val notes: String = "",
)

/**
 * One set of an exercise.
 * Barbell/dumbbell: Squat 120 kg x 5 (weightKg = load).
 * Bodyweight (pull-ups, push-ups, burpees...): bodyweight = true, weightKg = ADDED
 * weight (0 for plain bodyweight), and progress is measured in reps.
 * rir = reps in reserve, the reps you could still have done: 0 is failure, 5 means
 * "5 or more", null means not logged.
 * target = the reps you were aiming for, null when there was no target.
 * loggedAt = the moment it was saved (milliseconds), null for sets added to an older day.
 */
@Entity(tableName = "lift_sets", indices = [Index("lift"), Index("day")])
data class LiftSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val lift: String,
    val weightKg: Double,
    val reps: Int,
    @ColumnInfo(defaultValue = "0") val bodyweight: Boolean = false,
    val rir: Int? = null,
    val target: Int? = null,
    val loggedAt: Long? = null,
)

/**
 * One training day, opened by its first set. finishedAt is null while it is still going.
 * workoutId is the session that Finish writes, so finishing twice updates it instead of adding another.
 */
@Entity(tableName = "day_log")
data class DayLog(
    @PrimaryKey val day: Long,
    val name: String,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val workoutId: Long? = null,
)

/** A rest day that keeps the streak alive. kind = Streak.Rest name. */
@Entity(tableName = "rest_days")
data class RestDay(
    @PrimaryKey val day: Long,
    val kind: String,
)

/** Single-row table (id is always 1): the training split you follow. No row means none. */
@Entity(tableName = "split_plan")
data class SplitPlan(
    @PrimaryKey val id: Int = 1,
    val splitId: String,      // Splits.Split.id
    /** First day you followed it. Its rest days before that never counted, so they stay as they were. */
    @ColumnInfo(defaultValue = "0") val since: Long = 0,
)

/** Not a table: protein logged on one day. complete = every entry that day had a protein number. */
data class ProteinDay(val day: Long, val grams: Int, val complete: Boolean)

@Entity(tableName = "food", indices = [Index("day")])
data class FoodEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val name: String,
    val kcal: Int,
    val proteinG: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "body_weight", indices = [Index("day")])
data class BodyWeight(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val kg: Double,
)

/** Single-row table (id is always 1) holding what the calorie target needs. */
@Entity(tableName = "profile")
data class Profile(
    @PrimaryKey val id: Int = 1,
    val sex: String,          // Calc.Sex name
    val age: Int,
    val heightCm: Double,
    val activity: String,     // Calc.ActivityLevel name
    val goal: String,         // Calc.Goal name
    val weeklySessions: Int,  // weekly training goal shown on Home
)

/** Single-row table (id is always 1): the body the soldier started from. No row means you haven't picked one yet. */
@Entity(tableName = "soldier")
data class Soldier(
    @PrimaryKey val id: Int = 1,
    val bodyType: String,     // BodyType name
    val startDay: Long,
    val heightCm: Double? = null,
)

/** One glass or bottle of water. */
@Entity(tableName = "water", indices = [Index("day")])
data class WaterEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val ml: Int,
)

/** Not a table: calories logged on one day. */
data class DayKcal(val day: Long, val kcal: Int)

/** A food you logged before, offered as a one-tap quick add. */
data class QuickFood(
    val name: String,
    val kcal: Int,
    val proteinG: Int?,
)
