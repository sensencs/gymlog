package com.example.gymlog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ExerciseEntity::class,
        WorkoutSetEntity::class,
        DayTitleEntity::class,
        ExerciseDaySettingEntity::class,
        TrainingPlanEntity::class,
        PlanEntryEntity::class,
        PlanDayEntity::class,
        RestDayEntity::class,
        ExerciseAliasMappingEntity::class,
        DietRecordEntity::class,
        ExerciseAliasEntity::class,
        WorkoutSessionEntity::class,
        UserProfileEntity::class,
        AiConfigEntity::class,
        StatsFocusExerciseEntity::class,
        WeightRecordEntity::class,
        DayActionOrderEntity::class,
        TrainingSessionEntity::class,
        AerobicRecordEntity::class,
        AerobicTypeEntity::class,
        StatsCategorySettingEntity::class,
        WaterRecordEntity::class,
        UnlockedAchievementEntity::class,
        MonthlyChallengeEntity::class,
        AchievementEventEntity::class,
        HomeTileOrderEntity::class,
    ],
    version = 26,
    exportSchema = false,
)
abstract class GymLogDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao

    abstract fun workoutDao(): WorkoutDao

    abstract fun dayTitleDao(): DayTitleDao

    abstract fun exerciseDaySettingDao(): ExerciseDaySettingDao

    abstract fun trainingPlanDao(): TrainingPlanDao

    abstract fun restDayDao(): RestDayDao

    abstract fun dietRecordDao(): DietRecordDao

    abstract fun exerciseAliasDao(): ExerciseAliasDao

    abstract fun workoutSessionDao(): WorkoutSessionDao

    abstract fun userProfileDao(): UserProfileDao

    abstract fun aiConfigDao(): AiConfigDao

    abstract fun statsFocusExerciseDao(): StatsFocusExerciseDao

    abstract fun weightRecordDao(): WeightRecordDao

    abstract fun dayActionOrderDao(): DayActionOrderDao

    abstract fun trainingSessionDao(): TrainingSessionDao

    abstract fun aerobicRecordDao(): AerobicRecordDao

    abstract fun aerobicTypeDao(): AerobicTypeDao

    abstract fun statsCategorySettingDao(): StatsCategorySettingDao

    abstract fun waterRecordDao(): WaterRecordDao

    abstract fun unlockedAchievementDao(): UnlockedAchievementDao

    abstract fun monthlyChallengeDao(): MonthlyChallengeDao

    abstract fun achievementEventDao(): AchievementEventDao

    abstract fun homeTileOrderDao(): HomeTileOrderDao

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

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 每组新增可空的 RPE，旧记录保持 null。
                db.execSQL("ALTER TABLE `workout_sets` ADD COLUMN `rpe` REAL")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exercise_day_settings` (
                        `date` INTEGER NOT NULL,
                        `exerciseId` INTEGER NOT NULL,
                        `restSeconds` INTEGER,
                        `recordType` TEXT NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        PRIMARY KEY(`date`, `exerciseId`)
                    )
                    """.trimIndent(),
                )
                // 为已有训练日的每个动作建立设置行，初始顺序沿用最早一组的 id。
                db.execSQL(
                    """
                    INSERT INTO `exercise_day_settings` (
                        `date`, `exerciseId`, `restSeconds`, `recordType`, `orderIndex`
                    )
                    SELECT
                        g.`date`,
                        g.`exerciseId`,
                        NULL,
                        'WEIGHT_REPS',
                        (
                            SELECT COUNT(*)
                            FROM (
                                SELECT MIN(`id`) AS minId
                                FROM `workout_sets`
                                WHERE `date` = g.`date`
                                GROUP BY `exerciseId`
                            ) other
                            WHERE other.minId < g.minId
                        )
                    FROM (
                        SELECT `date`, `exerciseId`, MIN(`id`) AS minId
                        FROM `workout_sets`
                        GROUP BY `date`, `exerciseId`
                    ) g
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `training_plans` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `sourceFileName` TEXT NOT NULL,
                        `importedAt` INTEGER NOT NULL,
                        `startDate` INTEGER NOT NULL,
                        `totalWeeks` INTEGER,
                        `notes` TEXT
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `plan_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `planId` INTEGER NOT NULL,
                        `planName` TEXT NOT NULL,
                        `workoutDate` INTEGER NOT NULL,
                        `weekNumber` INTEGER,
                        `weekday` INTEGER,
                        `exerciseName` TEXT NOT NULL,
                        `targetSets` INTEGER,
                        `targetReps` INTEGER,
                        `targetRepsMax` INTEGER,
                        `targetDurationSeconds` INTEGER,
                        `targetDistanceMeters` INTEGER,
                        `targetRaw` TEXT,
                        `targetWeightText` TEXT,
                        `targetWeightKg` REAL,
                        `notes` TEXT,
                        `completed` INTEGER NOT NULL,
                        `itemOrder` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_plan_entries_planId` ON `plan_entries` (`planId`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_plan_entries_workoutDate` ON `plan_entries` (`workoutDate`)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `plan_days` (
                        `planId` INTEGER NOT NULL,
                        `planName` TEXT NOT NULL,
                        `date` INTEGER NOT NULL,
                        `weekNumber` INTEGER,
                        `weekday` INTEGER,
                        `focus` TEXT,
                        `notes` TEXT,
                        PRIMARY KEY(`planId`, `date`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_plan_days_date` ON `plan_days` (`date`)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `rest_days` (
                        `date` INTEGER NOT NULL,
                        `reason` TEXT NOT NULL,
                        `colorHex` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`date`)
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `plan_entries` ADD COLUMN `exerciseId` INTEGER")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exercise_alias_mappings` (
                        `aliasKey` TEXT NOT NULL,
                        `aliasName` TEXT NOT NULL,
                        `exerciseId` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`aliasKey`)
                    )
                    """.trimIndent(),
                )
                // 已有计划条目先按完全相同的动作名做一次保守回填；更智能的匹配由应用启动后补齐。
                db.execSQL(
                    """
                    UPDATE `plan_entries`
                    SET `exerciseId` = (
                        SELECT `id` FROM `exercises`
                        WHERE lower(trim(`name`)) = lower(trim(`plan_entries`.`exerciseName`))
                        LIMIT 1
                    )
                    WHERE `exerciseId` IS NULL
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
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17,
                        MIGRATION_17_18,
                        MIGRATION_18_19,
                        MIGRATION_19_20,
                        MIGRATION_20_21,
                        MIGRATION_21_22,
                        MIGRATION_22_23,
                        MIGRATION_23_24,
                        MIGRATION_24_25,
                        MIGRATION_25_26,
                    )
                    .build()
                    .also { instance = it }
            }
    }
}
