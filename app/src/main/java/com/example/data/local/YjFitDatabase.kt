package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DailyStepEntity::class,
        HeartRateEntity::class,
        StressEntryEntity::class,
        EnergyEntryEntity::class,
        MissionClaimEntity::class,
        WorkoutSessionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class YjFitDatabase : RoomDatabase() {
    abstract fun stepDao(): StepDao
    abstract fun heartRateDao(): HeartRateDao
    abstract fun stressDao(): StressDao
    abstract fun energyDao(): EnergyDao
    abstract fun missionClaimDao(): MissionClaimDao
    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var INSTANCE: YjFitDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workouts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `activityType` TEXT NOT NULL,
                        `startTimeMillis` INTEGER NOT NULL,
                        `endTimeMillis` INTEGER NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `steps` INTEGER NOT NULL,
                        `distanceKm` REAL NOT NULL,
                        `caloriesKcal` REAL NOT NULL,
                        `avgBpm` INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): YjFitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    YjFitDatabase::class.java,
                    "yj_fit_game.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
