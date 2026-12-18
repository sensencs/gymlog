# gymlog 分层与数据层约定

> **历史快照（v9 时期）**：本文件仅保留当时饮食/别名/倒计时模块的设计背景，表中的字段与"当前/新表"描述可能已过时。当前架构、数据库 v26 与工程规则请以仓库根目录的 [ARCHITECTURE.md](../ARCHITECTURE.md)、[DATABASE.md](../DATABASE.md)、[AI_HANDOFF.md](../AI_HANDOFF.md)、[AGENTS.md](../AGENTS.md) 为准。

本文件是后续分模块升级（饮食、动作中文别名、倒计时等）的架构基线。

## 分层规则

1. **UI（`ui/**` 的 `@Composable`）**
   - 只渲染 ViewModel 的 `UiState`，通过 ViewModel 方法发出用户操作。
   - 不直接调用 DAO、不直接访问 `GymLogDatabase`、不自己拼 SQL 或业务流程。
2. **ViewModel / UseCase（`ui/**ViewModel.kt`、后续 `domain/usecase/**`）**
   - 负责把领域数据组合成 UiState、校验输入、编排多个 Repository。
   - 依赖 Repository 接口，不依赖 Room DAO。
3. **Repository（接口在 `domain/repository/`，Room 实现在 `data/`）**
   - 所有数据读写统一走 Repository。
   - Room 实现在 `data/Room*Repository.kt` 内完成 Entity ↔ Domain 映射。
   - `data/GymLogRepositories.kt` 是组合入口：ViewModel 只从这里拿 Repository，不直接 `GymLogDatabase.getInstance()` 或 `database.xxxDao()`。
4. **Room（`data/local/`）**
   - Entity、DAO 各自独立文件；Migration 独立放在 `data/local/GymLogMigrations.kt`（新增迁移不得改写历史迁移）。
   - `GymLogDatabase` 只负责注册实体/DAO/迁移，不放业务规则。
5. **倒计时**
   - `RestTimerService` 是计时、通知、悬浮窗的唯一写入方；`RestTimerController` 只做进程内状态桥并实现只读接口 `RestTimerStateSource`。
   - UI 通过 `ui/timer/RestTimerViewModel.kt` 的 `uiState` 观察，通过 ViewModel 方法发命令，不直接碰 `RestTimerController`。
6. **新功能不混表**
   - 饮食记录只写 `diet_record`，不写 `workout_sets`，不影响训练容量/日历训练统计。
   - 动作中文别名只写 `exercise_alias`；自定义动作仍使用 `exercises.isCustom=true`，不改已有动作表字段；旧计划手动映射 `exercise_alias_mappings` 保留兼容。
7. **设置类 SharedPreferences**
   - 现有 `GymLogSettings` 继续作为设置数据门面；后续设置模块升级时再引入 SettingsRepository，不在新业务中直接读写 SharedPreferences。

## Room v9 数据结构

### `diet_record`（新表）

| 列 | 类型 | 说明 |
| --- | --- | --- |
| `id` | INTEGER PK AUTOINCREMENT | 主键 |
| `date` | INTEGER NOT NULL | `LocalDate.toEpochDay()` |
| `mealType` | TEXT NOT NULL | `BREAKFAST` / `LUNCH` / `DINNER` / `SNACK` |
| `foodName` | TEXT NOT NULL | 食物名 |
| `amount` | TEXT NOT NULL | 用户输入的份量原文（如 `100g`、`1碗`） |
| `calories` | INTEGER NULL | 可空，未填写为 null |
| `note` | TEXT NULL | 备注 |

索引：`index_diet_record_date(date)`、`index_diet_record_date_mealType(date, mealType)`。

### `exercise_alias`（新表）

| 列 | 类型 | 说明 |
| --- | --- | --- |
| `id` | INTEGER PK AUTOINCREMENT | 主键 |
| `exerciseId` | INTEGER NULL | 关联 `exercises.id`；NULL 表示词表已导入但尚未匹配 |
| `aliasName` | TEXT NOT NULL | 中文别名原文（如「杠铃卧推」） |
| `normalizedName` | TEXT NOT NULL UNIQUE | `ExerciseNameMatcher.normalizeSimple()` 标准化 key；保留括号内区分词，避免 1213 条中带「（负重）/（版本2）」的名称互相覆盖；旧映射迁入时保留原 aliasKey |
| `source` | TEXT NOT NULL | `XUNJI_STANDARD` / `MANUAL` / `PLAN_IMPORT` |
| `isPrimary` | INTEGER NOT NULL | 是否为该动作的首选中文名 |
| `createdAt` | INTEGER NOT NULL | 毫秒时间戳 |

索引：唯一 `index_exercise_alias_normalizedName`、普通 `index_exercise_alias_exerciseId`。

### 迁移 `MIGRATION_8_9`

- 只 `CREATE TABLE/INDEX` 新增两张表 + 把旧 `exercise_alias_mappings` 行复制为 `exercise_alias`（`source=MANUAL`，`INSERT OR IGNORE`）。
- 不 ALTER/DROP `workout_sets`、`exercises`、计划、休息日、标题等既有表，不清空任何旧数据。
- 旧 `exercise_alias_mappings` 保留，现有计划匹配逻辑继续可用。

## 训记中文名来源

- 来源：<https://github.com/Foveluy/Xunji-movements>
- 固定提交：`61064231da4bf9fcb37d2e23b29737271c0ab921`（README 标题「同步最新动作中文名表至1213个动作」）
- 本地资产：`app/src/main/assets/xunji_movements_zh.txt`，一行一个标准中文名，带来源注释；实际解析 1213 条、1213 个唯一名称。
- `XunjiMovementNameSource` 只读取/清洗 asset；`RoomExerciseAliasRepository.seedXunjiAliasesIfNeeded()` 幂等导入并通过 `ExerciseNameMatcher` 尝试匹配预置 1324 动作库。
- 暂未匹配的名称以 `exerciseId=NULL` 保留，`rematchUnresolvedAliases()` 供后续增加匹配规则后重跑，不丢词表。

## 倒计时接口

- `timer/RestTimerStateSource.kt`：`val state: StateFlow<RestTimerState>` 只读源。
- `timer/RestTimerController.kt`：现有进程内状态桥；实现 `RestTimerStateSource`，仅 Service/调用方写状态。
- `ui/timer/RestTimerViewModel.kt`：`uiState` 直通只读状态；方法 `start(secondsOverride?)`、`adjust`、`finish`、`minimize`、`restore`、`setDuration`、`setVibrationEnabled`、`setSoundEnabled`、`setAppInForeground`。
- `MainActivity`、`GymLogApp`、`CalendarScreen`、`SettingsScreen` 只调用 ViewModel，不直接引用 Controller；Service 仍直接使用 Controller。

## 本轮新增/修改文件职责

### 新增

- `domain/model/MealType.kt`：餐次枚举。
- `domain/model/DietRecord.kt`：饮食领域模型。
- `domain/model/ExerciseAliasSource.kt`：别名来源枚举。
- `domain/model/ExerciseAlias.kt`：动作别名领域模型。
- `domain/repository/DietRepository.kt`：饮食仓库接口。
- `domain/repository/ExerciseAliasRepository.kt`：动作别名仓库接口与导入摘要模型。
- `domain/repository/ExerciseDaySettingRepository.kt`：某天动作专属设置仓库接口。
- `domain/repository/DayTitleRepository.kt`：当天标题仓库接口。
- `data/local/DietRecordEntity.kt`：`diet_record` 表实体。
- `data/local/DietRecordDao.kt`：饮食 DAO（按日期/餐次排序）。
- `data/local/ExerciseAliasEntity.kt`：`exercise_alias` 表实体。
- `data/local/ExerciseAliasDao.kt`：动作中文别名 DAO。
- `data/local/GymLogMigrations.kt`：独立 `MIGRATION_8_9`。
- `data/RoomDietRepository.kt`：饮食仓库 Room 实现与映射。
- `data/RoomExerciseAliasRepository.kt`：动作别名仓库 Room 实现、训记词表幂等导入/重匹配。
- `data/RoomDayTitleRepository.kt`：当天标题仓库 Room 实现。
- `data/RoomExerciseDaySettingRepository.kt`：动作专属设置仓库 Room 实现。
- `data/XunjiMovementNameSource.kt`：读取并清洗训记中文名词表 asset。
- `data/GymLogRepositories.kt`：Repository 组合入口。
- `app/src/main/assets/xunji_movements_zh.txt`：1213 个训记标准中文动作名。
- `timer/RestTimerStateSource.kt`：倒计时状态只读接口。
- `ui/timer/RestTimerViewModel.kt`：倒计时 ViewModel。
- `ui/AppStartupViewModel.kt`：启动后台数据整理（旧计划补匹配、训记别名词表幂等导入）。
- `docs/ARCHITECTURE.md`：本文件。
- `app/src/test/.../XunjiMovementNamesTest.kt`：训记词表资产测试。

### 修改

- `data/local/GymLogDatabase.kt`：v9，注册 `DietRecordEntity`、`ExerciseAliasEntity`、`dietRecordDao`、`exerciseAliasDao`、`MIGRATION_8_9`。
- `timer/RestTimerController.kt`：实现 `RestTimerStateSource`。
- `ui/GymLogApp.kt`：倒计时改用 `RestTimerViewModel`，启动任务改用 `AppStartupViewModel`。
- `MainActivity.kt`、`ui/calendar/CalendarScreen.kt`、`ui/settings/SettingsScreen.kt`：倒计时调用改走 `RestTimerViewModel`（无布局/文案改动）。
- `ui/calendar/CalendarViewModel.kt`、`ui/home/HomeViewModel.kt`、`ui/stats/StatsViewModel.kt`、`ui/exercises/ExerciseViewModel.kt`、`ui/settings/SettingsViewModel.kt`、`ui/settings/HistoryImportViewModel.kt`、`ui/plan/PlanImportViewModel.kt`：依赖 `GymLogRepositories` 获取 Repository，不再直接访问 DAO/DB。
- `README.md`：版本与阶段说明。

## 后续模块接入约定

- 饮食 UI 模块：新增 `DietViewModel`，只依赖 `DietRepository`，UiState 暴露 `List<DietRecord>`；不直接调 `DietRecordDao`。
- 动作中文名模块：新增 `ExerciseAliasViewModel`/UseCase，只依赖 `ExerciseAliasRepository`；中文名写入 `exercise_alias`，不往 `workout_sets` 写任何别名数据。
- 倒计时 UI 改造：只消费 `RestTimerViewModel.uiState`，不再引用 `RestTimerController`。
- 新功能验证：先写领域/映射纯测试，再考虑 Compose UI。
