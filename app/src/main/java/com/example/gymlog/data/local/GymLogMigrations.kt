package com.example.gymlog.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.gymlog.domain.model.resolveExerciseMuscleGroup

/**
 * v8 -> v9：只新增独立模块表，不触碰 workout_sets 或已有数据。
 * - diet_record：饮食记录
 * - exercise_alias：动作中文别名/训记标准动作名
 * 同时把旧的计划手动映射复制进 exercise_alias，旧表仍保留以兼容当前计划模块。
 */
val MIGRATION_8_9: Migration = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `diet_record` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `date` INTEGER NOT NULL,
                `mealType` TEXT NOT NULL,
                `foodName` TEXT NOT NULL,
                `amount` TEXT NOT NULL,
                `calories` INTEGER,
                `note` TEXT
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_diet_record_date` ON `diet_record` (`date`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_diet_record_date_mealType` " +
                "ON `diet_record` (`date`, `mealType`)",
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `exercise_alias` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `exerciseId` INTEGER,
                `aliasName` TEXT NOT NULL,
                `normalizedName` TEXT NOT NULL,
                `source` TEXT NOT NULL,
                `isPrimary` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_exercise_alias_normalizedName` " +
                "ON `exercise_alias` (`normalizedName`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_exercise_alias_exerciseId` ON `exercise_alias` (`exerciseId`)",
        )

        // 先迁移用户已经手动记住的计划动作别名，来源标记为 MANUAL。
        db.execSQL(
            """
            INSERT OR IGNORE INTO `exercise_alias`
                (`exerciseId`, `aliasName`, `normalizedName`, `source`, `isPrimary`, `createdAt`)
            SELECT
                `exerciseId`, `aliasName`, `aliasKey`, 'MANUAL', 0, `updatedAt`
            FROM `exercise_alias_mappings`
            """.trimIndent(),
        )
    }
}

/** v9 -> v10：仅新增训练会话时间表，用于今日汇总总时长；不改任何旧表。 */
val MIGRATION_9_10: Migration = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `workout_session` (
                `date` INTEGER NOT NULL,
                `startedAt` INTEGER NOT NULL,
                `lastActivityAt` INTEGER NOT NULL,
                PRIMARY KEY(`date`)
            )
            """.trimIndent(),
        )
    }
}

/** v10 -> v11：饮食记录新增可空蛋白质列；旧记录保留且 proteinGrams 为 NULL。 */
val MIGRATION_10_11: Migration = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `diet_record` ADD COLUMN `proteinGrams` REAL")
    }
}

/** v11 -> v12：新增单行用户信息表，不改任何既有表。 */
val MIGRATION_11_12: Migration = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `user_profile` (
                `id` INTEGER NOT NULL,
                `name` TEXT,
                `age` INTEGER,
                `heightCm` REAL,
                `weightKg` REAL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent(),
        )
    }
}

/** v12 -> v13：新增单行 AI 接口配置表（Base URL / API Key / 模型），不改旧表。 */
val MIGRATION_12_13: Migration = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ai_config` (
                `id` INTEGER NOT NULL,
                `baseUrl` TEXT NOT NULL,
                `apiKey` TEXT NOT NULL,
                `model` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent(),
        )
    }
}

/** v13 -> v14：新增统计页关注动作表，不改任何已有数据。 */
val MIGRATION_13_14: Migration = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `stats_focus_exercise` (
                `exerciseId` INTEGER NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                PRIMARY KEY(`exerciseId`)
            )
            """.trimIndent(),
        )
    }
}

/**
 * v14 -> v15：
 * - diet_record 追加 fatG/carbsG/fiberG/sodiumMg，全部可空，旧记录保留且新列为 NULL；
 * - 新增 weight_record 表（date 为 yyyy-MM-dd TEXT）与日期索引，不改任何已有表数据。
 */
val MIGRATION_14_15: Migration = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `diet_record` ADD COLUMN `fatG` REAL")
        db.execSQL("ALTER TABLE `diet_record` ADD COLUMN `carbsG` REAL")
        db.execSQL("ALTER TABLE `diet_record` ADD COLUMN `fiberG` REAL")
        db.execSQL("ALTER TABLE `diet_record` ADD COLUMN `sodiumMg` REAL")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `weight_record` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `date` TEXT NOT NULL,
                `weightKg` REAL NOT NULL,
                `note` TEXT
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_weight_record_date` ON `weight_record` (`date`)",
        )
    }
}

/** v15 -> v16：新增动作卡片统一拖拽顺序表，不改任何已有表或旧数据。 */
val MIGRATION_15_16: Migration = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `day_action_order` (
                `date` INTEGER NOT NULL,
                `actionKey` TEXT NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                PRIMARY KEY(`date`, `actionKey`)
            )
            """.trimIndent(),
        )
    }
}

/** v16 -> v17：新增训练计时会话表，不改旧表或既有训练数据。 */
val MIGRATION_16_17: Migration = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `training_session` (
                `date` INTEGER NOT NULL,
                `state` TEXT NOT NULL,
                `startTime` INTEGER NOT NULL,
                `elapsedSeconds` INTEGER NOT NULL,
                `runningSince` INTEGER,
                `snapshotJson` TEXT,
                PRIMARY KEY(`date`)
            )
            """.trimIndent(),
        )
    }
}

/** v17 -> v18：新增实际有氧记录表，不改旧表或既有训练/计划数据。 */
val MIGRATION_17_18: Migration = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `aerobic_record` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `date` INTEGER NOT NULL,
                `type` TEXT NOT NULL,
                `durationMinutes` INTEGER NOT NULL,
                `calories` INTEGER,
                `distanceKm` REAL,
                `note` TEXT
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_aerobic_record_date` ON `aerobic_record` (`date`)",
        )
    }
}

/** v18 -> v19：新增用户自定义有氧类型表，不修改历史有氧记录或旧表。 */
val MIGRATION_18_19: Migration = object : Migration(18, 19) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `aerobic_type` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_aerobic_type_name` ON `aerobic_type` (`name`)",
        )
    }
}

/** v19 -> v20：新增统计分类显示偏好表并写入默认顺序；不改旧业务数据。 */
val MIGRATION_19_20: Migration = object : Migration(19, 20) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `stats_category_setting` (
                `mode` TEXT NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                `isVisible` INTEGER NOT NULL,
                PRIMARY KEY(`mode`)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT OR IGNORE INTO `stats_category_setting` (`mode`, `sortOrder`, `isVisible`) VALUES
                ('STRENGTH', 0, 1),
                ('BODYWEIGHT', 1, 1),
                ('DIET', 2, 1),
                ('WEIGHT', 3, 1),
                ('AEROBIC', 4, 1)
            """.trimIndent(),
        )
    }
}

/** v20 -> v21：新增饮水记录表；只建新表与日期索引，不改动饮食、训练等既有数据。 */
val MIGRATION_20_21: Migration = object : Migration(20, 21) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `water_record` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `date` INTEGER NOT NULL,
                `amountMl` INTEGER NOT NULL,
                `timestamp` INTEGER
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_water_record_date` ON `water_record` (`date`)",
        )
    }
}

/**
 * v21 -> v22：饮水记录由“同一天可多条”合并为“每天一条累计记录”，以支持当日总量减少/直接编辑。
 * 旧数据按 date 求和保留总饮水量，timestamp 取该日最新一条，不丢失已有饮水累计。
 */
val MIGRATION_21_22: Migration = object : Migration(21, 22) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `water_record_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `date` INTEGER NOT NULL,
                `amountMl` INTEGER NOT NULL,
                `timestamp` INTEGER
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `water_record_new` (`date`, `amountMl`, `timestamp`)
            SELECT `date`, SUM(`amountMl`), MAX(`timestamp`)
            FROM `water_record`
            GROUP BY `date`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `water_record`")
        db.execSQL("ALTER TABLE `water_record_new` RENAME TO `water_record`")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_water_record_date` ON `water_record` (`date`)",
        )
    }
}

/** v22 -> v23：新增成就解锁与月度挑战快照两张表；只建新表/唯一索引，旧表数据保持不变。 */
val MIGRATION_22_23: Migration = object : Migration(22, 23) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `unlocked_achievement` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `achievementId` TEXT NOT NULL,
                `level` INTEGER NOT NULL,
                `unlockedAt` INTEGER NOT NULL,
                `snapshotValue` REAL NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_unlocked_achievement_achievementId` ON `unlocked_achievement` (`achievementId`)",
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `monthly_challenge` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `monthKey` TEXT NOT NULL,
                `templateId` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `targetValue` REAL NOT NULL,
                `unit` TEXT NOT NULL,
                `emoji` TEXT NOT NULL,
                `completed` INTEGER NOT NULL,
                `completedAt` INTEGER
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_monthly_challenge_monthKey` ON `monthly_challenge` (`monthKey`)",
        )
    }
}

/** v23 -> v24：新增成就统计所需的非派生事件计数器表（AI 同步、CSV 导出）；不动旧数据。 */
val MIGRATION_23_24: Migration = object : Migration(23, 24) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `achievement_event_counter` (
                `eventKey` TEXT NOT NULL,
                `count` INTEGER NOT NULL,
                `lastAt` INTEGER NOT NULL,
                PRIMARY KEY(`eventKey`)
            )
            """.trimIndent(),
        )
    }
}

/** v24 -> v25：新增主页磁贴排序配置表；仅建新表，不动任何旧数据。 */
val MIGRATION_24_25: Migration = object : Migration(24, 25) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `home_tile_order` (
                `tileId` TEXT NOT NULL,
                `position` INTEGER NOT NULL,
                PRIMARY KEY(`tileId`)
            )
            """.trimIndent(),
        )
    }
}

/**
 * v25 -> v26：动作表新增标准肌肉分类列，并用与仓库/种子导入相同的纯映射回填旧动作。
 * 只 ADD COLUMN + UPDATE 新列，不重建动作表、不清空任何动作或训练记录。
 */
val MIGRATION_25_26: Migration = object : Migration(25, 26) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `muscleGroup` TEXT")
        val pending = ArrayList<Pair<Long, String>>()
        db.query("SELECT `id`, `bodyPart`, `target` FROM `exercises`").use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow("id")
            val bodyPartIndex = cursor.getColumnIndexOrThrow("bodyPart")
            val targetIndex = cursor.getColumnIndexOrThrow("target")
            while (cursor.moveToNext()) {
                val bodyPart = if (cursor.isNull(bodyPartIndex)) null else cursor.getString(bodyPartIndex)
                val target = if (cursor.isNull(targetIndex)) null else cursor.getString(targetIndex)
                pending += cursor.getLong(idIndex) to resolveExerciseMuscleGroup(bodyPart, target).name
            }
        }
        pending.forEach { (id, group) ->
            db.execSQL(
                "UPDATE `exercises` SET `muscleGroup` = ? WHERE `id` = ?",
                arrayOf(group, id),
            )
        }
    }
}
