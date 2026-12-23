package com.d3nver.rage.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.d3nver.rage.security.DbKey
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** v0.4: sets can be bodyweight exercises (reps only). Keeps all your old data. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE lift_sets ADD COLUMN bodyweight INTEGER NOT NULL DEFAULT 0")
    }
}

/** v0.6: sets can have RIR, and the app remembers the split you follow. Keeps all your old data. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE lift_sets ADD COLUMN rir INTEGER")
        db.execSQL("CREATE TABLE IF NOT EXISTS split_plan (id INTEGER NOT NULL, splitId TEXT NOT NULL, PRIMARY KEY(id))")
    }
}

@Database(
    entities = [Workout::class, LiftSet::class, FoodEntry::class, BodyWeight::class, Profile::class, SplitPlan::class],
    version = 3,
    exportSchema = false,
)
abstract class RageDatabase : RoomDatabase() {
    abstract fun workouts(): WorkoutDao
    abstract fun lifts(): LiftDao
    abstract fun food(): FoodDao
    abstract fun bodyWeight(): BodyWeightDao
    abstract fun profile(): ProfileDao
    abstract fun splitPlan(): SplitPlanDao

    companion object {
        /**
         * Opens rage.db encrypted with SQLCipher (AES-256).
         * The key is random, created on first launch, and kept wrapped by the
         * Android Keystore, so the file on disk is unreadable without this phone.
         */
        fun open(context: Context): RageDatabase {
            System.loadLibrary("sqlcipher")
            val key = DbKey.getOrCreate(context)
            return Room.databaseBuilder(context, RageDatabase::class.java, "rage.db")
                .openHelperFactory(SupportOpenHelperFactory(key))
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
        }
    }
}
