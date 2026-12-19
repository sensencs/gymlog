# 架构说明（ARCHITECTURE）

> 适用版本：`1.0.0`（versionCode 60，DB v26）。
> 本文描述当前代码的实际分层与工程边界；[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) 是 v9 时期的历史快照，仅保留作背景，不再作为当前约束来源。

## 1. 总体结构

```text
Compose UI (ui/**Screen.kt, components)
        │ 只读 UiState；只发送 ViewModel 事件
        ▼
ViewModel (ui/**ViewModel.kt)  ──可复用纯映射/事件总线──►  UiState / SharedFlow
        │
        ├─► UseCase (domain/usecase) ──纯计算、校验、规则评估、编排
        │
        ▼
Repository（domain/repository 接口 + data/Room*Repository 实现 / data/GymLogRepositories 入口）
        │
        ▼
Room（data/local: Entity / DAO / GymLogDatabase / GymLogMigrations）
```

- 单 Activity、单 Compose 树：`MainActivity` → `GymLogApp`。
- 主页/日历/统计是 3 个底部 Tab（`HorizontalPager`）；其余页面（设置、动作库、饮食、有氧/训练详情、成就墙、AI 等）为根 `Box` 中的二级页面，用 `SwipeBackContainer` 统一返回按钮、系统返回与横向滑动返回。
- 无 Hilt/Koin：ViewModel 通过 `GymLogRepositories` 取仓库；缺省用 `viewModel()` 创建。
- 无 Navigation Compose：路由是 `GymLogApp` 中的页面状态；根 Tab 的 `BackHandler` 负责“非首页回首页、首页不退出 Activity”。
- 主题由 `GymLogTheme` + `ThemeViewModel` 驱动（日间/夜间/跟随系统，SharedPreferences 持久化）；UI 使用 `MaterialTheme.colorScheme`，不硬编码主题色。

## 2. 分层与职责

### 2.1 UI（`ui/**`）

- `*Screen.kt` / `*Dialog.kt` / `*Card.kt` 及 `ui/components/**`：只渲染 ViewModel 的 `UiState`，用户操作调用 ViewModel 方法。
- 可以包含纯展示逻辑（格式化、布局、展开/收起、可见性动画、颜色选择），但不包含：
  - Room DAO 调用、SQL、数据库实例；
  - 训练容量、达标阈值、成就等级、肌肉分类映射等业务计算；
  - 网络请求；
  - 直接读写 SharedPreferences（设置统一经 `GymLogSettings` / 对应 Repository 门面）。
- 可复用组件（新增功能优先复用，不要复制）：`HomeTileCard`、`SwipeBackContainer`、`SwipeToDeleteBox`、`CurveChart`、`ExerciseThumbnail`、`ExerciseGifPreviewDialog`、`ExerciseAnimatedMedia`、`AchievementMedal`、`ExerciseCategoryChips`、`ExercisePickerDialog`、`WaterGlassCup` 等。

### 2.2 ViewModel（`ui/**ViewModel.kt`）

- 负责收集 Repository Flow、组合 UiState、发起异步操作（`viewModelScope`）、校验/提示交互状态、调度 UseCase。
- 长生命周期逻辑放到 UseCase；跨页面共享状态可作为共享 ViewModel（如 `AchievementViewModel`、`ExerciseViewModel`、`RestTimerViewModel`）。
- 纯展示映射可放在独立 mapper/helper（如 `AchievementUiMapper`、`WorkoutFormatting`、`DietFormatting`），避免在 Composable 中散落判断。
- 现有代码中部分 ViewModel 直接调用 `data` 层的具体 Repository（`WorkoutRepository`、`ExerciseRepository` 等）；这是当前项目的实际写法。新增代码优先使用已有 `domain/repository` 接口；不要继续把 DAO 引入 ViewModel。

### 2.3 Domain（`domain/model`、`domain/repository`、`domain/usecase`）

- `domain/model`：纯数据类/枚举/规则快照（如 `AchievementCatalog`、`ExerciseMuscleGroup`、`ExerciseCategoryFilter`、`TrainingSession`、`WaterAdjustment`、`StatsCategorySetting` 等）。
- `domain/repository`：需要抽象的数据访问接口（饮食、饮水、体重、有氧、成就、挑战、首页顺序、主题、用户等）。
- `domain/usecase`：统计、规则评估、校验、格式化、编排。典型例子：
  - `StatsCalculator`（`data/` 内纯计算）、`ObserveAerobicStatsUseCase`、`GetDietMacroSummaryUseCase`、`ObserveWeightCurveUseCase`、`ObserveTodayWorkoutSummaryUseCase`、`TrainingSessionUseCase`；
  - 成就：`AchievementEvaluator`、`BuildAchievementStatsUseCase`、`SyncAchievementProgressUseCase`、`EvaluateMonthlyChallengeUseCase`、`AchievementEventBus`；
  - 动作：`ExerciseCatalogQueryUseCase`；
  - AI：`BuildAiAnalysisReportUseCase`、`BuildAiChatContextUseCase`、`SendAiChatUseCase`、`PreviewAiPlanTextUseCase`、`ApplyAiPlanUseCase`。
- UseCase 不持有 Android View/Compose 状态；纯规则不得依赖 Room/Context（Android 取数由 ViewModel 或 Repository 完成，或像现有 `ApplyAiPlanUseCase` 这样委托具体 Repository）。部分 UseCase 为历史实现直接依赖 `data` 具体 Repository；新增时优先依赖接口/纯函数。

### 2.4 Repository 与数据层（`data/**`）

- `data/GymLogRepositories.kt` 是仓库组合入口；ViewModel 不直接调用 `GymLogDatabase.getInstance()` / `xxxDao()`。
- `data/Room*Repository.kt`：Entity ↔ Domain 映射与事务性数据操作；Domain 接口在 `domain/repository`。
- `data/WorkoutRepository.kt`、`WorkoutSessionRepository.kt`、`TrainingPlanRepository.kt`、`TrainingSessionRepository.kt`、`ExerciseRepository.kt`、`ExerciseMediaRepository.kt`、`HistoryBackupRepository.kt`、`GymLogSettings.kt` 等为各模块的实际仓库/门面实现（其中部分没有单独 domain interface）。
- 现有 Repository 通过 Room `Flow` 把变更推给 ViewModel；跨表写入需在事务中完成（如 `WorkoutRepository` 的增删组同步 session、`ExerciseRepository` 图片失败回滚、计划导入/替换）。
- 文件/图片：用户选择图片复制到 App 私有目录（`filesDir/home_media`、`filesDir/exercise_media`），用 FileProvider 分享，不申请存储权限；`ExerciseMediaRepository` 仅管理预置动作的远程静态图/GIF URL 与本地覆盖。
- SharedPreferences：`GymLogSettings`（主题、主页图片、休息相关设置、饮水目标等）和 `SharedPreferencesThemeRepository`；不要在新 UI 中直接读写 Prefs。

### 2.5 Room（`data/local`）

- 每张表由独立 Entity 文件定义（计划实体集中在 `PlanEntities.kt`），DAO 独立文件；数据库注册、版本与迁移列表在 `GymLogDatabase.kt`；新增迁移写在 `GymLogMigrations.kt`（1→8 的早期迁移因历史原因在 `GymLogDatabase.kt` 内）。
- 当前 DB v26；完整表结构、索引、迁移记录见 [DATABASE.md](DATABASE.md)。
- 新表/字段/索引修改必须：递增 version → 新增 Migration → 在数据库 builder 注册 → 保持旧数据（不得 destructive fallback 或 `fallbackToDestructiveMigration`）→ 更新 `DATABASE.md` / `AI_HANDOFF.md` / `CHANGELOG.md`。生成 SQL 可从 `app/build/generated/ksp/debug/.../GymLogDatabase_Impl.kt` 核对（该文件是构建产物，不提交）。
- 当前 `exportSchema = false`，仓库没有 schema JSON；也没有自动 Room migration instrumentation 测试，迁移需按 AGENTS 要求做编译/测试与必要的真机验证。

### 2.6 计时与后台（`timer/**`）

- `RestTimerService` / `RestTimerController` 是计时、通知、悬浮窗的唯一状态写入方；`RestTimerStateSource` 是只读接口；UI/ViewModel 只观察 `RestTimerViewModel.uiState` 并发送命令。
- 训练计时会话状态在 `training_session`（Domain `TrainingSession` + 纯状态机）；`TrainingSessionUseCase` 负责开始、暂停、继续、完成、放弃回滚。
- 允许的后台行为：前台服务倒计时、训练计时状态迁移、启动时数据整理/别名匹配；**AI 请求不在后台自动发起**。

## 3. 关键数据流

### 3.1 训练组修改（打勾/改重量/加组）

```text
ExerciseCard/Screen 事件
  → CalendarViewModel (toggleSetDone/updateWeight/...)
  → WorkoutRepository (withTransaction)
  → WorkoutDao / WorkoutSessionDao
  → Room invalidation
  → WorkoutRepository.records / session Flow
  → CalendarViewModel（今日/日历/统计/成就触发）
  → UiState → Compose 重绘
```

- 组完成状态只由 `WorkoutSetEntity.done` 推导；取消打勾不启动倒计时；打勾触发 `RestTimerStarter` → `RestTimerViewModel` → `RestTimerController/Service`。
- 动作完成状态由该动作所有组的 `done` 推导（`ExerciseGroup.isCompleted`），不从计划条目的 `completed` 或 UI 临时状态推导。

### 3.2 动作库与选择器

```text
ExerciseRepository.exercises
  ├─ combine(exerciseDao.observeAll(), exerciseAliasDao.observeAll()) + enrich aliases
  ├─ ExerciseViewModel（动作库分类/搜索/计数）─► ExerciseLibraryScreen
  ├─ ExercisePickerViewModel（添加/替换/计划替换选择器）─► ExercisePickerDialog
  └─ CalendarViewModel / TrainingPlanRepository 取同一批动作供页面/计划
```

- `seedIfNeeded()` 只在首次（或 `exercises` 空）解析 `assets/exercises.json` 并写入；`SEED_VERSION=1`，已有库不重复灌入。
- `muscleGroup` 由新字段优先、`bodyPart/target` 兜底解析；分类与计数集中在 `ExerciseMuscleGroup` / `ExerciseCategoryFilter` + `ExerciseCatalogQueryUseCase`。
- 自定义动作 CRUD：`ExerciseRepository.add/update/deleteCustomExercise` → `ExerciseDao`（`isCustom=true` 校验）；图片进 `ExerciseImageOverrideStore`（相册 URI → 私有文件）；删除动作只删 `exercises` 行，`workout_sets.exerciseName` 是快照，历史不受影响。
- 媒体：`ExerciseThumbnail`、`ExerciseGifPreviewDialog`、`ExerciseAnimatedMedia` 只按需加载；失败回退静态图/占位，自定义无 GIF 显示占位和“暂无动图”。

### 3.3 成就与本月挑战

```text
Repository Flows（训练、会话、饮食、饮水、体重、动作、有氧类型、事件计数）
  → AchievementViewModel（250ms 防抖 + 手动 refresh）
  → BuildAchievementStatsUseCase → AchievementStatsCalculator
  → SyncAchievementProgressUseCase（AchievementEvaluator）
      → AchievementRepository.recordUnlock（Room 事务/IGNORE 保留首次时间）
      → AchievementEventBus SharedFlow
  → EvaluateMonthlyChallengeUseCase（Ensure + MonthlyChallengeEvaluator）
      → MonthlyChallengeRepository.completeOnce
  → UiState（卡片/成就墙/提示队列）→ Compose
```

- 成就与挑战共用 `AchievementStats` 和 `AchievementMetric`；规则只在集中目录（`AchievementCatalog` / `MonthlyChallengeCatalog`）+ Evaluator 中，不在 UI 写阈值判断。
- 事件计数（AI 同步、CSV 导出）在成功路径通过 `AchievementEventRepository` 递增；`AchievementNotificationHost` 从 `AchievementUiState.notifications` 队列逐条显示 Snackbar，重复 key 合并。

### 3.4 AI 手动分析/聊天（唯一网络 AI 路径）

```text
用户点击发送
  → AiChatViewModel.sendMessage()
  → BuildAiChatContextUseCase（复用现有 UseCase/Repository 读训练/饮食/体重/有氧）
  → SendAiChatUseCase → OpenAiCompatibleChatRepository（POST {baseUrl}/chat/completions）
  → 回复本地解析 ExtractAiPlanResponseUseCase
  → 用户点击“同步到日历” → 预览 → 确认
  → ApplyAiPlanUseCase → 仅写 plan_entries（不删 workout_sets）
```

- 配置在 `ai_config` 单行表（Base URL / API Key / 模型）；API Key 本地存储、输入框掩码显示。
- 没有启动时/后台/周期自动请求；`BuildAiAnalysisReportUseCase` + 剪贴板提示词是旧兜底工具（入口隐藏、代码保留），仍由用户主动触发。
- 日期范围校验在 `AiDateRangeValidator`；AI 返回的计划内容只影响计划表；计划替换/追加/覆盖范围规则在 `ApplyAiPlanUseCase` 与预览 UI 中。

### 3.5 饮食/饮水/体重/有氧/统计

- 饮食：`DietViewModel` → `ObserveDietDayUseCase` / `SearchFoodCompositionUseCase` / `CalculateFoodPortionUseCase` → `DietRepository` / `FoodNutritionRepository`。本地食物库在 `assets/china_food_composition`，不联网。
- 饮水：`DietViewModel` → `AddWaterUseCase` / `SetWaterTotalUseCase` → `WaterRepository`（`water_record` 每日唯一，`adjustDayTotal`/`setDayTotal` 原子更新并保证非负）；目标通过 `GymLogSettings`。
- 体重：`WeightViewModel` → `SaveWeightRecordUseCase`/`DeleteWeightRecordUseCase`/`ObserveWeightCurveUseCase`/`ObserveLatestWeightUseCase` → `WeightRepository`（`weight_record` 的 `date` 为 `yyyy-MM-dd` TEXT）。
- 有氧：`AerobicRecordViewModel` → `AerobicRecordValidator` → `AerobicRepository`；日历/统计通过 `CalendarViewModel` / `ObserveAerobicStatsUseCase` 聚合，不存重复表。
- 统计：`StatsViewModel` + `StatsCalculator`/`StatsInsights`/各 `Observe*UseCase`；`stats_category_setting`/`stats_focus_exercise` 保存用户偏好，不删除业务数据；`CurveChart` 为统一 Canvas 图表（双指缩放/放大后平移/股票式单指游标选日期/带单位 tooltip/断点；`CurveChartViewport`/`CurveChartCursor` 负责纯逻辑）。

### 3.6 训练计划导入/替换/导出

- 计划：`PlanImportViewModel` → `TrainingPlanRepository`（解析 xlsx/csv → 预览 → 追加或覆盖未来计划），只写 `training_plans`/`plan_entries`/`plan_days`，不删 `workout_sets`；覆盖只删开始日期起的计划范围。
- 替换：动作替换先确认预览 → 迁移实际组并同步计划条目/别名映射；保留组重量、次数、类型、完成状态与备注；不改其他实际训练记录。
- 导出/导入：`CsvExporter` / `HistoryBackupRepository` / `HistoryCsvModels` 负责全部训练历史 CSV（剪贴板、分享、SAF 保存）与历史 CSV 导入（追加多重集去重/覆盖只清 `workout_sets`，不清动作库/计划/休息日）。
- 顺序配置：当天动作/计划统一顺序在 `day_action_order`；主页磁贴顺序在 `home_tile_order`；统计分类偏好在 `stats_category_setting`。

## 4. 导航、手势与主题

- 根 Tab：主页（默认）、日历、统计；`HorizontalPager` 滑动切 Tab；主页右滑只切 Tab 或忽略，不退出。
- 非首页/二级页由 `SwipeBackContainer` 包裹：`BackHandler` + 横向滑动调用同一 `onBack`；`SwipeBackContainer.shouldTriggerSwipeBack` 被单测锁定。
- 主页磁贴：`HomeScreen` 以 `Column` + `verticalScroll` 全量渲染（稳定 key，不回收磁贴）以便拖拽期间测量真实高度；主页磁贴与统计顶部分类共用 `ui/components/DragReorder.kt`（`DragReorderCore` 累计偏移 + 实际尺寸补偿、`DragReorderState`、`dragReorderItem` 长按实时拖拽与 240ms 让位）；顺序只保存 ID，按全量清单标准化（缺失项追加末尾），松手由 `HomeViewModel.reorderHomeTiles` → `HomeTileOrderRepository.reorder`、`StatsViewModel.reorderVisibleStatsCategories` → `StatsCategoryRepository.reorderVisible` 持久化。
- 主题：所有页面/卡片/文字/图表/标记优先使用 `MaterialTheme.colorScheme`；`values-night` 处理窗口冷启动；设置页主题选择持久化。

## 5. 禁止事项与工程红线

1. **UI 不查 DAO/数据库**：Composable 不出现 DAO、SQL、`GymLogDatabase` 或 Room Entity 查询；数据只经 Repository。
2. **UI 不写业务判断**：容量/正式组、阈值、成就等级、分类映射、日均口径、完成状态推导等放 UseCase/ViewModel/领域纯函数；UI 只渲染 UiState。
3. **Repository 不做事后补丁式复制查询**：复用现有 Flow/方法（如 `ExerciseRepository.exercises`、`DietRepository`、`WaterRepository`、`WorkoutRepository.records`）；新增聚合先在已有 Repository/UseCase 上组合。
4. **Room 必须 Migration**：新增表/列/索引必须新增版本 + `Migration` 并在 builder 注册，保留旧数据；不得修改已发布的历史迁移；不得 destructive fallback；完成后核对生成 schema SQL（`GymLogDatabase_Impl`）与迁移 SQL。
5. **AI 仅手动触发**：除用户点击发送外不发起网络 AI 请求；无后台/启动自动调用；AI 返回内容应用计划前必须预览且用户明确确认；AI 不改实际训练记录。
6. **倒计时单一写入方**：只有 `RestTimerService`/`RestTimerController` 写倒计时状态，UI 通过 `RestTimerViewModel` 发命令；打勾先弹卡片，只有遮罩/最小化/显式操作才最小化。
7. **不硬编码 UI 主题色**；使用 `MaterialTheme.colorScheme`（用户自选色块等必要对比场景例外）。
8. **不引入在线图片搜索/下载或第三方成就 SDK 作为新图标来源**：图标用 Emoji/现有本地矢量或已有项目资源；预置动作媒体只沿用既有按需远程链接，不新增/替换为 openGym 等大资源；不替换 1324 动作库、不下载新数据资源（除非需求明确批准并记录来源/许可）。
9. **不自动 push**：默认只本地 commit；只有用户明确要求才 `git push`。
10. **不改无关模块、不顺手重构**；改动前列文件清单与职责，完成后跑 `assembleDebug` + `testDebugUnitTest`。

## 6. 验证与测试

- JVM 单测在 `app/src/test`（当前 73 个测试类、248 个测试，覆盖容量/统计/里程碑、饮水、饮食估算与仪表盘进度/目标校验、计划解析、映射/成就规则、富文本/CSV、手势策略、拖拽排序、曲线视口/游标/命中、主题/分类映射等）。
- 必跑：`assembleDebug`、`testDebugUnitTest`；涉及 UI 的需求在真机/模拟器按验收逐项手测（当前没有 Compose UI 自动化测试与 Room migration instrumentation 测试）。
- 迁移/数据库修改：至少核对生成 SQL，并在真机/模拟器验证旧数据保留；结论写入 `DATABASE.md`、`CHANGELOG.md`、`AI_HANDOFF.md`。
