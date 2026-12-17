package com.example.gymlog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ExerciseEntity::class, WorkoutSetEntity::class, DayTitleEntity::class],
    version = 5,
    exportSchema = false,
)
abstract class GymLogDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao

    abstract fun workoutDao(): WorkoutDao

    abstract fun dayTitleDao(): DayTitleDao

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

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // v3 的一条汇总记录（sets=N）展开成 N 条默认组记录，不清空历史数据。
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workout_sets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `date` INTEGER NOT NULL,
                        `exerciseId` INTEGER NOT NULL,
                        `exerciseName` TEXT NOT NULL,
                        `setType` TEXT NOT NULL,
                        `weightKg` REAL NOT NULL,
                        `reps` INTEGER NOT NULL,
                        `note` TEXT,
                        `orderIndex` INTEGER NOT NULL,
                        `completed` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    WITH RECURSIVE seq(n) AS (
                        SELECT 0
                        UNION ALL
                        SELECT n + 1 FROM seq
                        WHERE n + 1 < (
                            SELECT COALESCE(MAX(CASE WHEN sets < 1 THEN 1 ELSE sets END), 0)
                            FROM workouts
                        )
                    )
                    INSERT INTO `workout_sets` (
                        `date`, `exerciseId`, `exerciseName`, `setType`,
                        `weightKg`, `reps`, `note`, `orderIndex`, `completed`
                    )
                    SELECT
                        w.`dateEpochDay`,
                        w.`exerciseId`,
                        w.`exerciseName`,
                        'DEFAULT',
                        w.`weightKg`,
                        w.`reps`,
                        w.`note`,
                        seq.n + (
                            SELECT COALESCE(
                                SUM(CASE WHEN w2.`sets` < 1 THEN 1 ELSE w2.`sets` END),
                                0
                            )
                            FROM `workouts` w2
                            WHERE w2.`dateEpochDay` = w.`dateEpochDay`
                              AND w2.`exerciseId` = w.`exerciseId`
                              AND w2.`id` < w.`id`
                        ),
                        1
                    FROM `workouts` w
                    JOIN seq ON seq.n < CASE WHEN w.`sets` < 1 THEN 1 ELSE w.`sets` END
                    ORDER BY w.`dateEpochDay`, w.`id`, seq.n
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `workouts`")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // v4 的 completed 列改名为 done，同时按新实体顺序重建表以保留所有组记录。
                db.execSQL("ALTER TABLE `workout_sets` RENAME TO `workout_sets_v4`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workout_sets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `date` INTEGER NOT NULL,
                        `exerciseId` INTEGER NOT NULL,
                        `exerciseName` TEXT NOT NULL,
                        `setType` TEXT NOT NULL,
                        `weightKg` REAL NOT NULL,
                        `reps` INTEGER NOT NULL,
                        `done` INTEGER NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        `note` TEXT
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO `workout_sets` (
                        `id`, `date`, `exerciseId`, `exerciseName`, `setType`,
                        `weightKg`, `reps`, `done`, `orderIndex`, `note`
                    )
                    SELECT
                        `id`, `date`, `exerciseId`, `exerciseName`, `setType`,
                        `weightKg`, `reps`, `completed`, `orderIndex`, `note`
                    FROM `workout_sets_v4`
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `workout_sets_v4`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `day_titles` (
                        `date` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        PRIMARY KEY(`date`)
                    )
                    """.trimIndent(),
                )
            }
        }

        fun getInstance(context: Context): GymLogDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GymLogDatabase::class.java,
                    "gymlog.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
    }
}
