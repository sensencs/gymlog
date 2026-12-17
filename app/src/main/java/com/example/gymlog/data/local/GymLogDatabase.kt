package com.example.gymlog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WorkoutEntity::class, ExerciseEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class GymLogDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao

    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var instance: GymLogDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exercises` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `bodyPart` TEXT,
                        `equipment` TEXT,
                        `target` TEXT,
                        `isCustom` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // v2 的 workouts 只是占位表。重建为完整训练记录表，并保留可能已有的行。
                db.execSQL("ALTER TABLE `workouts` RENAME TO `workouts_old`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workouts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `exerciseId` INTEGER NOT NULL,
                        `exerciseName` TEXT NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `sets` INTEGER NOT NULL,
                        `weightKg` REAL NOT NULL,
                        `reps` INTEGER NOT NULL,
                        `note` TEXT
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO `workouts` (`id`, `exerciseId`, `exerciseName`, `dateEpochDay`, `sets`, `weightKg`, `reps`, `note`)
                    SELECT `id`, 0, `exerciseName`, `dateEpochDay`, `sets`, COALESCE(`weightKg`, 0.0), `reps`, NULL
                    FROM `workouts_old`
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `workouts_old`")
            }
        }

        fun getInstance(context: Context): GymLogDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GymLogDatabase::class.java,
                    "gymlog.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
