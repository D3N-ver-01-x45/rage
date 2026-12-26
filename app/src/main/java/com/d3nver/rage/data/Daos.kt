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

    @Upsert
    suspend fun save(workout: Workout): Long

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

    @Query(
        "SELECT day, COALESCE(SUM(proteinG), 0) AS grams, COUNT(proteinG) = COUNT(*) AS complete " +
            "FROM food GROUP BY day ORDER BY day DESC LIMIT 14"
    )
    fun proteinDays(): Flow<List<ProteinDay>>

    @Query("SELECT day, SUM(kcal) AS kcal FROM food WHERE day >= :from GROUP BY day")
    fun kcalSince(from: Long): Flow<List<DayKcal>>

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

@Dao
interface SplitPlanDao {
    @Query("SELECT * FROM split_plan WHERE id = 1")
    fun followed(): Flow<SplitPlan?>

    @Upsert
    suspend fun save(plan: SplitPlan)

    @Query("DELETE FROM split_plan")
    suspend fun clear()
}

@Dao
interface SoldierDao {
    @Query("SELECT * FROM soldier WHERE id = 1")
    fun get(): Flow<Soldier?>

    @Upsert
    suspend fun save(soldier: Soldier)
}

@Dao
interface WaterDao {
    @Query("SELECT COALESCE(SUM(ml), 0) FROM water WHERE day = :day")
    fun mlForDay(day: Long): Flow<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM water)")
    fun everLogged(): Flow<Boolean>

    @Insert
    suspend fun insert(entry: WaterEntry): Long

    @Query("DELETE FROM water WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface DayLogDao {
    @Query("SELECT * FROM day_log WHERE finishedAt IS NULL ORDER BY day DESC LIMIT 1")
    fun open(): Flow<DayLog?>

    @Query("SELECT * FROM day_log WHERE day = :day")
    fun on(day: Long): Flow<DayLog?>

    @Upsert
    suspend fun save(log: DayLog)

    @Query("DELETE FROM day_log WHERE day = :day")
    suspend fun delete(day: Long)
}

@Dao
interface RestDayDao {
    @Query("SELECT * FROM rest_days ORDER BY day ASC")
    fun all(): Flow<List<RestDay>>

    @Upsert
    suspend fun save(days: List<RestDay>)

    /** Training on your bad day after all gives the shield back. */
    @Query("DELETE FROM rest_days WHERE day = :day AND kind = :kind")
    suspend fun delete(day: Long, kind: String)
}
