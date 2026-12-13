package com.d3nver.rage.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.d3nver.rage.security.DbKey
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [Workout::class, LiftSet::class, FoodEntry::class, BodyWeight::class, Profile::class],
    version = 1,
    exportSchema = false,
)
abstract class RageDatabase : RoomDatabase() {
    abstract fun workouts(): WorkoutDao
    abstract fun lifts(): LiftDao
    abstract fun food(): FoodDao
    abstract fun bodyWeight(): BodyWeightDao
    abstract fun profile(): ProfileDao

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
                .build()
        }
    }
}
