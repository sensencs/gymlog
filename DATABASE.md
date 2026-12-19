# 数据库说明（DATABASE）

> 当前数据库：`gymlog.db`，Room **v26**，版本号来源：[`GymLogDatabase.kt`](app/src/main/java/com/example/gymlog/data/local/GymLogDatabase.kt)（`version = 26`）。
> `exportSchema = false`；当前仓库未提交 Room schema JSON。表结构以本文件、Entity/DAO 源码及构建生成的 `GymLogDatabase_Impl.kt` 为准。

## 1. 基本约定

- 数据库实现：Room `2.7.2`（KSP）。数据库单例在 `GymLogDatabase.getInstance(context)`；Repository 组合入口为 `GymLogRepositories`。
- 时间字段：
  - 大多数 `date` / `workoutDate` 为 `LocalDate.toEpochDay()` 的 `INTEGER`；
  - `weight_record.date` 例外，是 `yyyy-MM-dd` 的 `TEXT`；
  - `timestamp` / `createdAt` / `updatedAt` / `startedAt` / `lastActivityAt` / `importedAt` 等为毫秒时间戳（`Long`）；
  - `unlocked_achievement.unlockedAt` 为首次解锁毫秒时间戳。
- 布尔值在 SQLite 为 `INTEGER NOT NULL`（0/1）；枚举通常以枚举名 `TEXT` 存储（见各表说明）。
- 当前 Entity 没有声明 SQLite `FOREIGN KEY` 约束；历史/逻辑关联由 Repository 与业务代码维护（删除动作不级联删训练组等）。
- 所有迁移通过 `GymLogDatabase` builder 的 `.addMigrations(...)` 注册；**不得**增加 `fallbackToDestructiveMigration`。
- 内部表 `room_master_table` 由 Room 管理，不属于业务表（不在此列出字段）。

## 2. 当前全部业务表（26 张）

### 2.1 动作库

#### `exercises`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | 主键 |
| `name` | TEXT NOT NULL | 预置动作英文规范名，或自定义动作名称快照；自定义编辑时写 UI 输入 |
| `bodyPart` | TEXT NULL | 预置数据集的 `body_part`；自定义动作保存为标准中文分类名（兼容旧值） |
| `equipment` | TEXT NULL | 器械原文/用户输入（可选） |
| `target` | TEXT NULL | 目标肌群原文/用户输入（可选） |
| `isCustom` | INTEGER NOT NULL | 1=自定义动作（可编辑/删除），0=预置动作 |
| `muscleGroup` | TEXT NULL | v26 新增：`ExerciseMuscleGroup.name`（`CHEST/BACK/LEGS/GLUTES/SHOULDERS/ARMS/CORE/CARDIO/FULL_BODY/OTHER`）；旧数据由迁移回填；读取时为空/非法回退 `bodyPart,target` 解析 |

- 无额外索引；查询按 `name COLLATE NOCASE`、`id` 或全表。
- 预置 1324 条由 `ExerciseRepository.seedIfNeeded()` 从 `assets/exercises.json` 首次写入；已有数据库不重复灌入。
- 训练记录 `workout_sets.exerciseName` 是名称快照；删除/编辑自定义动作不会改写历史组。
- 标准肌肉分类映射与自定义动作能力见 `ExerciseMuscleGroup.kt`、`ExerciseRepository.kt`、`AI_HANDOFF.md`。

#### `exercise_alias`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | 主键 |
| `exerciseId` | INTEGER NULL | 逻辑关联 `exercises.id`；NULL=词表已导入但未匹配 |
| `aliasName` | TEXT NOT NULL | 中文名/别名原文 |
| `normalizedName` | TEXT NOT NULL | 标准化唯一 key |
| `source` | TEXT NOT NULL | `XUNJI_STANDARD` / `MANUAL` / `PLAN_IMPORT`（等） |
| `isPrimary` | INTEGER NOT NULL | 是否首选展示中文名 |
| `createdAt` | INTEGER NOT NULL | 毫秒时间戳 |

- 唯一索引：`index_exercise_alias_normalizedName(normalizedName)`。
- 普通索引：`index_exercise_alias_exerciseId(exerciseId)`。
- 由中文翻译资产/训记标准名/计划手动映射导入；`ExerciseRepository.exercises` 会把别名合并为 `displayName/searchAliases`（不落库字段）。

#### `exercise_alias_mappings`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `aliasKey` | TEXT PK NOT NULL | 旧计划手动别名 key |
| `aliasName` | TEXT NOT NULL | 别名原文 |
| `exerciseId` | INTEGER NOT NULL | 匹配的动作库 id |
| `updatedAt` | INTEGER NOT NULL | 毫秒时间戳 |

- 无额外索引；保留与旧计划匹配逻辑兼容。v8→v9 将既有行复制入 `exercise_alias`，本表仍保留。

### 2.2 训练与日历

#### `workout_sets`（一组一行）
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | 主键 |
| `date` | INTEGER NOT NULL | `LocalDate.toEpochDay()` |
| `exerciseId` | INTEGER NOT NULL | 动作 id（逻辑关联 `exercises.id`） |
| `exerciseName` | TEXT NOT NULL | 动作名快照（预置名/自定义名）；删除动作不影响此列 |
| `setType` | TEXT NOT NULL | `DEFAULT` / `WARMUP` / `DROP` |
| `weightKg` | REAL NOT NULL | 重量 kg |
| `reps` | INTEGER NOT NULL | 次数 |
| `done` | INTEGER NOT NULL | 界面完成勾选；**不影响正式容量**，只用于完成状态/整行高亮 |
| `orderIndex` | INTEGER NOT NULL | 当天/动作内排序 |
| `note` | TEXT NULL | 组备注 |
| `rpe` | REAL NULL | RPE（0-10，可空） |

- 无额外索引（现有查询按 date/exerciseId/id 等，数据规模由业务控制）。
- **正式容量口径**：仅 `setType = 'DEFAULT'` 的组，容量 = `weightKg * reps`；`WARMUP` 与 `DROP` 不计正式容量/正式组，也不计正式动作最佳单组/1RM。`done` 不参与容量计算。
- 预估 1RM 使用 Epley：`weightKg * (1 + reps / 30)`，只对正式组求最大（`WorkoutSetEntity.estimatedOneRepMax()`；统计/成就共用）。
- 一组记录的类型语义由 `SetType`（`data/local/SetType.kt`）定义；UI 修改组类型后容量统计实时刷新。

#### `workout_session`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `date` | INTEGER PK NOT NULL | 日期 epochDay（一天一行） |
| `startedAt` | INTEGER NOT NULL | 当天首次训练活动时间（毫秒） |
| `lastActivityAt` | INTEGER NOT NULL | 当天最近活动时间（毫秒） |

- 用于主页“今日训练”总时长 = `lastActivityAt - startedAt`；由 `WorkoutRepository.touchSession` 维护；无索引。
- 与 `training_session`（计时状态机/放弃回滚）是不同表，互不替代。

#### `exercise_day_settings`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `date` | INTEGER NOT NULL | 日期 epochDay |
| `exerciseId` | INTEGER NOT NULL | 动作 id |
| `restSeconds` | INTEGER NULL | 该天该动作专属休息秒数；NULL 用全局默认 |
| `recordType` | TEXT NOT NULL | `WEIGHT_REPS` / `REPS_ONLY` / `BODYWEIGHT` |
| `orderIndex` | INTEGER NOT NULL | 当天动作顺序 |

- 复合主键：`(date, exerciseId)`；无额外索引。
- 与 `day_action_order` 区别：本表是动作录入设置与初始顺序；`day_action_order` 是当天计划+实际合并卡片的统一拖拽顺序。

#### `day_titles`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `date` | INTEGER PK NOT NULL | 日期 epochDay |
| `title` | TEXT NOT NULL | 用户自定义当天标题 |

#### `day_action_order`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `date` | INTEGER NOT NULL | 日期 epochDay |
| `actionKey` | TEXT NOT NULL | 当天动作卡片稳定 key（计划/实际共用） |
| `sortOrder` | INTEGER NOT NULL | 拖拽顺序 |

- 复合主键：`(date, actionKey)`；无额外索引。

#### `training_session`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `date` | INTEGER PK NOT NULL | 日期 epochDay（一天一条） |
| `state` | TEXT NOT NULL | `IDLE` / `RUNNING` / `PAUSED` / `FINISHED` |
| `startTime` | INTEGER NOT NULL | 首次开始时间毫秒 |
| `elapsedSeconds` | INTEGER NOT NULL | 已落盘基础秒数 |
| `runningSince` | INTEGER NULL | RUNNING 时本轮起点毫秒；暂停/完成清空 |
| `snapshotJson` | TEXT NULL | 进入本次训练前的快照，用于“放弃训练”回滚；完成保存后清空 |

- 训练计时状态机由 `TrainingSession` / `TrainingSessionStateMachine` 纯逻辑实现；`TrainingSessionUseCase` 编排持久化。

### 2.3 有氧

#### `aerobic_record`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | 主键 |
| `date` | INTEGER NOT NULL | 日期 epochDay |
| `type` | TEXT NOT NULL | 有氧类型名称快照（内置或自定义） |
| `durationMinutes` | INTEGER NOT NULL | 时长（分钟，1..1440） |
| `calories` | INTEGER NULL | 卡路里可选 |
| `distanceKm` | REAL NULL | 距离可选 |
| `note` | TEXT NULL | 备注可选 |

- 索引：`index_aerobic_record_date(date)`。
- 类型名称快照：删除/编辑自定义有氧类型不改历史记录；日历摘要与详情通过 `AerobicRepository.observeAll()` 聚合。

#### `aerobic_type`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | 主键 |
| `name` | TEXT NOT NULL | 自定义有氧类型名称 |
| `createdAt` | INTEGER NOT NULL | 创建时间毫秒 |

- 唯一索引：`index_aerobic_type_name(name)`。内置类型（跑步/骑行/游泳/快走）是代码内默认选项，不要求落表。

### 2.4 训练计划

#### `training_plans`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | 主键 |
| `name` | TEXT NOT NULL | 计划名 |
| `sourceFileName` | TEXT NOT NULL | 导入文件名/来源标识 |
| `importedAt` | INTEGER NOT NULL | 毫秒时间戳 |
| `startDate` | INTEGER NOT NULL | 开始日期 epochDay |
| `totalWeeks` | INTEGER NULL | 总周数 |
| `notes` | TEXT NULL | 计划规则/备注 |

#### `plan_entries`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | 主键 |
| `planId` | INTEGER NOT NULL | 逻辑关联 `training_plans.id` |
| `planName` | TEXT NOT NULL | 计划名快照 |
| `workoutDate` | INTEGER NOT NULL | 训练日期 epochDay |
| `weekNumber` | INTEGER NULL | 周数 |
| `weekday` | INTEGER NULL | 星期 |
| `exerciseName` | TEXT NOT NULL | 计划动作名 |
| `targetSets` | INTEGER NULL | 目标组数 |
| `targetReps` | INTEGER NULL | 目标次数（下限） |
| `targetRepsMax` | INTEGER NULL | 目标次数上限 |
| `targetDurationSeconds` | INTEGER NULL | 目标时长（秒） |
| `targetDistanceMeters` | INTEGER NULL | 目标距离（米） |
| `targetRaw` | TEXT NULL | 原始目标文本 |
| `targetWeightText` | TEXT NULL | 原始重量文本 |
| `targetWeightKg` | REAL NULL | 解析出的目标重量 kg |
| `notes` | TEXT NULL | 备注/执行要点 |
| `completed` | INTEGER NOT NULL | 计划条目完成标记（计划导入/同步使用；动作完成态以实际组 done 为准） |
| `itemOrder` | INTEGER NOT NULL | 计划内排序 |
| `exerciseId` | INTEGER NULL | 匹配到的动作库 id；未匹配为 NULL |

- 索引：`index_plan_entries_planId(planId)`、`index_plan_entries_workoutDate(workoutDate)`。
- 计划导入、AI 计划同步、动作替换只写本表；`ApplyAiPlanUseCase` / 计划覆盖不会删除 `workout_sets`。

#### `plan_days`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `planId` | INTEGER NOT NULL | 计划 id |
| `planName` | TEXT NOT NULL | 计划名快照 |
| `date` | INTEGER NOT NULL | 日期 epochDay |
| `weekNumber` | INTEGER NULL | 周数 |
| `weekday` | INTEGER NULL | 星期 |
| `focus` | TEXT NULL | 训练重点 |
| `notes` | TEXT NULL | 备注 |

- 复合主键：`(planId, date)`；索引：`index_plan_days_date(date)`。

#### `rest_days`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `date` | INTEGER PK NOT NULL | 日期 epochDay |
| `reason` | TEXT NOT NULL | 休息理由 |
| `colorHex` | TEXT NOT NULL | 用户选择颜色（十六进制） |
| `createdAt` | INTEGER NOT NULL | 创建时间毫秒 |

### 2.5 饮食

#### `diet_record`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | 主键 |
| `date` | INTEGER NOT NULL | 日期 epochDay |
| `mealType` | TEXT NOT NULL | `BREAKFAST` / `LUNCH` / `DINNER` / `SNACK`（`MealType`） |
| `foodName` | TEXT NOT NULL | 食物名 |
| `amount` | TEXT NOT NULL | 份量原文（如 `100g`、`1碗`） |
| `calories` | INTEGER NULL | 卡路里（kcal，可空） |
| `note` | TEXT NULL | 备注 |
| `proteinGrams` | REAL NULL | 蛋白质 g（可空） |
| `fatG` | REAL NULL | 脂肪 g（可空） |
| `carbsG` | REAL NULL | 碳水 g（可空） |
| `fiberG` | REAL NULL | 膳食纤维 g（预留，可空） |
| `sodiumMg` | REAL NULL | 钠 mg（预留，可空） |

- 索引：`index_diet_record_date(date)`、`index_diet_record_date_mealType(date, mealType)`。
- 本地《中国食物成分表》用于估算，不写入新表；估算仅在 UI 表单预填，用户可手改，最终只落 `diet_record`。

### 2.6 饮水

#### `water_record`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | 主键 |
| `date` | INTEGER NOT NULL | 日期 epochDay |
| `amountMl` | INTEGER NOT NULL | 当日累计饮水量 ml（>=0） |
| `timestamp` | INTEGER NULL | 最近修改时间毫秒（可空） |

- 唯一索引：`index_water_record_date(date)`（v22 起一天一条；v21→v22 已按 date 合并历史多条）。
- `WaterRepository.adjustDayTotal`/`setDayTotal` 原子更新并保证不低于 0；50ml 步长/单日上限由 `WaterAdjustment` 统一。
- 饮水目标（默认 1700ml，可在设置/饮水页修改）保存在 SharedPreferences，不在该表；历史某天目标变更不留快照（见 AI_HANDOFF 已知问题）。

### 2.7 体重

#### `weight_record`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | 主键 |
| `date` | TEXT NOT NULL | `yyyy-MM-dd` |
| `weightKg` | REAL NOT NULL | 体重 kg |
| `note` | TEXT NULL | 备注 |

- 索引：`index_weight_record_date(date)`（普通索引，同日可有多条；曲线按天 AVG）。

### 2.8 统计偏好

#### `stats_focus_exercise`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `exerciseId` | INTEGER PK NOT NULL | 动作 id |
| `sortOrder` | INTEGER NOT NULL | 关注动作排序 |

#### `stats_category_setting`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `mode` | TEXT PK NOT NULL | 统计分类 key（默认：`STRENGTH`、`BODYWEIGHT`、`DIET`、`WEIGHT`、`AEROBIC`） |
| `sortOrder` | INTEGER NOT NULL | 显示顺序 |
| `isVisible` | INTEGER NOT NULL | 是否显示（只影响入口，不删业务数据） |

- v19→v20 建表并 `INSERT OR IGNORE` 默认 5 类（STRENGTH/BODYWEIGHT/DIET/WEIGHT/AEROBIC，顺序 0..4，全部可见）。

### 2.9 用户与 AI 配置

#### `user_profile`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK NOT NULL | 单行 id（固定单行） |
| `name` | TEXT NULL | 姓名 |
| `age` | INTEGER NULL | 年龄 |
| `heightCm` | REAL NULL | 身高 cm |
| `weightKg` | REAL NULL | 体重 kg |

#### `ai_config`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK NOT NULL | 单行 id |
| `baseUrl` | TEXT NOT NULL | OpenAI 兼容 Base URL |
| `apiKey` | TEXT NOT NULL | 本机保存的 API Key（当前未加密） |
| `model` | TEXT NOT NULL | 模型名 |

- 单行配置表；当前没有额外加密层，安全/加密方案待确认。

### 2.10 成就与本月挑战

#### `unlocked_achievement`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | 内部主键 |
| `achievementId` | TEXT NOT NULL | 成就定义 id（`AchievementCatalog.byId`） |
| `level` | INTEGER NOT NULL | 当前解锁等级（不回退） |
| `unlockedAt` | INTEGER NOT NULL | 首次解锁毫秒时间戳（升级不改） |
| `snapshotValue` | REAL NOT NULL | 解锁/升级时/个人纪录快照值（PR 用） |

- 唯一索引：`index_unlocked_achievement_achievementId(achievementId)`。
- 写入走 `UnlockedAchievementDao.recordUnlock` 事务：无记录时 `INSERT OR IGNORE`；已有记录仅在 level 更高或同 level 且 snapshotValue 更高时更新 level/snapshotValue，保留首次 `unlockedAt`。

#### `monthly_challenge`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT NOT NULL | 主键 |
| `monthKey` | TEXT NOT NULL | `yyyy-MM` 月份 key |
| `templateId` | TEXT NOT NULL | 模板 id（`MonthlyChallengeCatalog.byTemplateId`；不存 metric/ruleType，评估时按模板解析） |
| `title` | TEXT NOT NULL | 生成时模板标题快照 |
| `description` | TEXT NOT NULL | 生成时模板描述快照 |
| `targetValue` | REAL NOT NULL | 目标值快照 |
| `unit` | TEXT NOT NULL | 单位快照 |
| `emoji` | TEXT NOT NULL | Emoji 快照 |
| `completed` | INTEGER NOT NULL | 0/1 |
| `completedAt` | INTEGER NULL | 首次完成毫秒时间戳 |

- 唯一索引：`index_monthly_challenge_monthKey(monthKey)`。
- `MonthlyChallengeDao.insertIgnore` 保证同月不重复生成；`markCompletedIfNot` 条件更新（`WHERE completed=0`）保证完成只记录一次、后续不覆盖首次 `completedAt`。

#### `achievement_event_counter`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `eventKey` | TEXT PK NOT NULL | 事件 key：`ai_plan_sync` / `csv_export` |
| `count` | INTEGER NOT NULL | 累计成功次数 |
| `lastAt` | INTEGER NOT NULL | 最近递增时间毫秒 |

- 无额外索引；只在 AI 计划同步成功、CSV 复制/分享/保存成功路径递增（`AchievementEventDao.increment` 事务内读改写）。

### 2.11 主页配置

#### `home_tile_order`
| 列 | 类型 / 约束 | 说明 |
|---|---|---|
| `tileId` | TEXT PK NOT NULL | `HomeTile.name`：`TODAY_WORKOUT`、`MONTHLY_CHALLENGE`、`ACHIEVEMENT_SUMMARY`、`DIET`、`AEROBIC`、`WEIGHT` |
| `position` | INTEGER NOT NULL | 0 开始的位置；读取时标准化/补齐缺失磁贴 |

- 无额外索引；首次无行时默认顺序由 `HomeTile.DEFAULT_ORDER` 提供；排序模式点保存后 Repository 事务全量替换（仅写 ID 顺序，读取时标准化并补齐缺失磁贴，不充当数据源）。

## 3. 迁移记录（1 → 26，共 25 次）

> `MIGRATION_1_2`～`MIGRATION_7_8` 在 `GymLogDatabase.kt`；`MIGRATION_8_9`～`MIGRATION_25_26` 在 `GymLogMigrations.kt`。所有迁移均在 builder `.addMigrations(...)` 注册；历史迁移不可改写。

| 版本 | 主要变更（保留旧数据） |
|---|---|
| 1→2 | 新建 `exercises`（id/name/bodyPart/equipment/target/isCustom）。 |
| 2→3 | 将占位 `workouts` 重建为完整训练记录表并迁移已有行（id/exerciseId/exerciseName/dateEpochDay/sets/weightKg/reps/note）。 |
| 3→4 | 新建按组 `workout_sets`；将 `workouts` 每条汇总按 `sets` 展开为 N 条 `DEFAULT` 组；删除旧 `workouts`。 |
| 4→5 | 重建 `workout_sets`：`completed` 改名 `done`，保留全部组记录；新建 `day_titles`。 |
| 5→6 | `workout_sets` 新增可空 `rpe`；新建 `exercise_day_settings`（date/exerciseId/restSeconds/recordType/orderIndex），按已有训练日为每个动作回填设置与顺序。 |
| 6→7 | 新建 `training_plans`、`plan_entries`（planId/workoutDate 索引）、`plan_days`（date 索引）、`rest_days`。 |
| 7→8 | `plan_entries` 新增 `exerciseId` 并按完全同名回填；新建 `exercise_alias_mappings`。 |
| 8→9 | 新建 `diet_record`（date、date+mealType 索引）、`exercise_alias`（normalizedName 唯一、exerciseId 索引）；把旧 alias mappings 复制到 `exercise_alias`（`INSERT OR IGNORE`）；旧表保留。 |
| 9→10 | 新建 `workout_session`（date/startedAt/lastActivityAt）。 |
| 10→11 | `diet_record` 新增可空 `proteinGrams`（旧行 NULL）。 |
| 11→12 | 新建单行 `user_profile`。 |
| 12→13 | 新建单行 `ai_config`（baseUrl/apiKey/model）。 |
| 13→14 | 新建 `stats_focus_exercise`（exerciseId/sortOrder）。 |
| 14→15 | `diet_record` 新增可空 `fatG`/`carbsG`/`fiberG`/`sodiumMg`；新建 `weight_record`（date TEXT yyyy-MM-dd、weightKg、note、date 索引）。 |
| 15→16 | 新建 `day_action_order`（date/actionKey/sortOrder，复合主键）。 |
| 16→17 | 新建 `training_session`（date PK/state/startTime/elapsedSeconds/runningSince/snapshotJson）。 |
| 17→18 | 新建 `aerobic_record`（id/date/type/durationMinutes/calories/distanceKm/note）与 date 索引。 |
| 18→19 | 新建 `aerobic_type`（id/name/createdAt）与 name 唯一索引。 |
| 19→20 | 新建 `stats_category_setting`（mode PK/sortOrder/isVisible），写入默认 STRENGTH/BODYWEIGHT/DIET/WEIGHT/AEROBIC（sortOrder 0..4，全部可见）。 |
| 20→21 | 新建 `water_record`（id/date/amountMl/timestamp）与 date 普通索引；同一天可多条。 |
| 21→22 | 饮水改为每日一条累计：按 date 求和 amountMl、取当日最新 timestamp，重建 `water_record_new` 替换旧表，新建 date 唯一索引。 |
| 22→23 | 新建 `unlocked_achievement`（achievementId 唯一索引）与 `monthly_challenge`（monthKey 唯一索引）。 |
| 23→24 | 新建 `achievement_event_counter`（eventKey PK/count/lastAt）。 |
| 24→25 | 新建 `home_tile_order`（tileId PK/position）。 |
| 25→26 | `exercises` 新增可空 `muscleGroup TEXT`；遍历 `exercises` 用 `resolveExerciseMuscleGroup(bodyPart,target)` 为全部旧行/旧自定义动作 UPDATE 回填（含同前缀命名 `OTHER`）；不重建动作表、不改训练记录。 |

> v20→v21 的初始 `water_record` 结构与 v21→v22 的合并逻辑在同一个文件历史中；当前表结构以第 2.6 节和生成 SQL 为准。

## 4. 重要数据口径（跨表/跨模块）

1. **正式容量**：只统计 `workout_sets.setType = 'DEFAULT'` 的 `weightKg * reps`；`WARMUP`/`DROP` 不计正式容量，不计正式组，不参与最大正式单组/1RM（但成就中有独立热身/递减计数）。
2. **完成状态**：组完成看 `done`；动作完成看该动作所有组 `done`（`ExerciseGroup.isCompleted`）；计划条目的 `completed` 不是动作完成的依据。`done` 不影响容量数值。
3. **训练日/连续天数**：按日期去重；当前连续训练在当天未练但昨天有练时仍从昨天续算；最长连续、周达标（周一至周日，每周≥3 个训练日）由 `AchievementStatsCalculator` 纯计算。
4. **容量/1RM**：1RM=Epley 公式，只对正式组；深蹲/卧推/硬拉按动作名归类（包含中英文关键词）取正式组最大重量；三大项和 = 三者最大正式单组之和。
5. **饮水**：一天一条累计；达标=当日 `amountMl >= 目标 ml`；目标当前为全局 SharedPreferences 值（历史目标不存快照，见 AI_HANDOFF 已知问题）；`waterGoalStreakDays` 为最长连续达标天数（成就口径），当月达标天数为自然月内达标日期数。
6. **饮食**：`diet_record` 按餐次记录；宏量缺省为 NULL 不强行补 0；本地食物估算缺营养值不入估算库；UI 汇总文案统一完整（蛋白质/脂肪/碳水，最多 1 位小数，空值 0g）；饮食日均只按有记录天数计算，无记录天不画贴底 0 线。
7. **体重**：日期为 TEXT `yyyy-MM-dd`；同日可多条；趋势按天 AVG；最新值/曲线由 UseCase 读取。
8. **成就/挑战**：`FIXED_THRESHOLD` 取满足的最高等级，下一级显示目标进度；已达等级不回退；`PERSONAL_RECORD` 只升不降、只更高才刷新；首次解锁时间保留；挑战完成后不再改写 `completedAt`；规则全部在集中定义/Evaluator，不在 UI 写阈值。
9. **有氧**：记录按 date 汇总到日历与当天详情（`dayAerobicSummaries/selectedAerobicRecords`）；与力量训练记录独立共存，不覆盖彼此容量。类型名为快照，删类型不改历史。
10. **计划/导出**：计划导入/覆盖、AI 应用只写计划表，不删实际训练；CSV 覆盖导入只清 `workout_sets` 后导入，不删除动作库/计划/休息日。自定义动作删除只删 `exercises` 行，训练组保留 `exerciseName` 快照。
11. **顺序与配置**：`home_tile_order`/`day_action_order`/`stats_category_setting`/`stats_focus_exercise` 都是偏好配置，不影响业务数据本身。

## 5. 变更检查清单（Room 改动）

- [ ] 更新 Entity/DAO/Repository，确认所有读写经过 Repository。
- [ ] `GymLogDatabase.version` 递增；新增 `Migration(old, new)` 并注册。
- [ ] 保留旧数据；不回退到 destructive fallback；不改历史迁移。
- [ ] 核对生成 `GymLogDatabase_Impl.kt` 的 CREATE/INDEX SQL 与迁移 SQL 一致。
- [ ] 真机/模拟器验证旧数据与必要迁移（当前无自动 migration instrumentation test）。
- [ ] 更新本文件、`CHANGELOG.md`、`AI_HANDOFF.md`（及 `README.md`/`ARCHITECTURE.md` 若影响）。
