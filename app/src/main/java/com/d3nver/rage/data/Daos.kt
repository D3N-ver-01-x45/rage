package com.d3nver.rage.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workouts ORDER BY day DESC, id DESC")
    fun all(): Flow<List<Workout>>

    @Insert
    suspend fun insert(workout: Workout): Long

    @Delete
    suspend fun delete(workout: Workout)
}

@Dao
interface LiftDao {
    /** Oldest first, which is the order PR detection needs. */
    @Query("SELECT * FROM lift_sets ORDER BY day ASC, id ASC")
    fun all(): Flow<List<LiftSet>>

    @Insert
    suspend fun insert(set: LiftSet): Long

    @Delete
    suspend fun delete(set: LiftSet)
}

@Dao
interface FoodDao {
    @Query("SELECT * FROM food WHERE day = :day ORDER BY createdAt ASC")
    fun forDay(day: Long): Flow<List<FoodEntry>>

    /** How many different days have at least one food entry (for badges). */
    @Query("SELECT COUNT(DISTINCT day) FROM food")
    fun loggedDays(): Flow<Int>

    @Query("SELECT COALESCE(SUM(kcal), 0) FROM food WHERE day = :day")
    fun kcalForDay(day: Long): Flow<Int>

    // SQLite returns the other columns from the row that has MAX(createdAt).
    @Query(
        "SELECT name, kcal, proteinG FROM food GROUP BY name COLLATE NOCASE " +
            "ORDER BY MAX(createdAt) DESC LIMIT 8"
    )
    fun recent(): Flow<List<QuickFood>>

    @Insert
    suspend fun insert(entry: FoodEntry): Long

    @Delete
    suspend fun delete(entry: FoodEntry)
}

@Dao
interface BodyWeightDao {
    @Query("SELECT * FROM body_weight ORDER BY day ASC, id ASC")
    fun all(): Flow<List<BodyWeight>>

    @Insert
    suspend fun insert(entry: BodyWeight): Long

    @Delete
    suspend fun delete(entry: BodyWeight)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile WHERE id = 1")
    fun get(): Flow<Profile?>

    @Upsert
    suspend fun save(profile: Profile)
}
