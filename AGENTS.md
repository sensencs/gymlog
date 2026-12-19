# AGENTS.md — 给未来 AI/开发者的固定规则

本仓库是 Kotlin + Jetpack Compose + Room 的单 Activity Android 应用。先读文档，再改代码；不确定就写“待确认”，不要编造。

## 1. 开始前必须做

1. 阅读（至少）：[README.md](README.md)、[AI_HANDOFF.md](AI_HANDOFF.md)、[ARCHITECTURE.md](ARCHITECTURE.md)、[DATABASE.md](DATABASE.md)、[CHANGELOG.md](CHANGELOG.md)。
2. 查看当前状态：`git status --short --branch`、`git log -5 --oneline`、`app/build.gradle.kts` 的版本、`GymLogDatabase.version`。
3. 在动手前用中文列出：**要修改/新增的文件及各自职责**、不做什么、验证方式。不要直接开写。
4. 不确定的数据口径/实现/外部素材来源，标记“待确认”；不要猜测或补写虚假信息。

## 2. 分层红线（详见 ARCHITECTURE.md）

- **UI 只读 ViewModel UiState**：Composable 不查 DAO/SQL/数据库、不发 HTTP、不读 SharedPreferences，不写容量/阈值/等级/分类映射/日均等业务判断。
- **业务逻辑在 UseCase / ViewModel / 纯领域函数**；纯计算尽量可 JVM 单测。
- **数据只走 Repository**：`GymLogRepositories` 是组合入口；`domain/repository` 有接口时走接口；不要把 DAO 或 Room 实体查询散落到 ViewModel/UI。
- 复用现有 Flow/Repository 组合（如 `ExerciseRepository.exercises`、`WorkoutRepository.records`、`DietRepository`、`WaterRepository`、`WeightRepository`），**不要复制一套相似查询**。
- 新功能不混表：训练写 `workout_sets` 等既有表；计划同步只写计划表；动作别名走别名表；饮食/饮水/体重/有氧各用其表。
- 动作、成就、分类、统计分类等规则必须集中、数据驱动；不要在 UI 写 `if (id == ...)` / 阈值/标准分类分支。
- 复用组件：`HomeTileCard`、`SwipeBackContainer`、`SwipeToDeleteBox`、`CurveChart`、`ExerciseThumbnail`、`ExerciseGifPreviewDialog`、`AchievementMedal`、`ExerciseCategoryChips`、`ExercisePickerDialog`、`WaterGlassCup` 等，避免新造平行实现。
- 不顺手重构无关模块；不引入新依赖/第三方 SDK 除非需求明确且必要性充分。

## 3. Room / 数据规则

- 新增表/字段/索引：**必须**递增 `GymLogDatabase.version` → 新增 `Migration(old, new)` → 在 builder `.addMigrations(...)` 注册。
- 保留旧数据；禁止 `fallbackToDestructiveMigration`、禁止未经需求确认的 DROP/清表；历史迁移不可修改，只能追加新迁移。
- 迁移 SQL 与 Entity 生成 SQL 必须一致；可在构建后核对 `app/build/generated/ksp/debug/.../GymLogDatabase_Impl.kt`（构建产物，不提交）。
- 涉及删除动作/导出/计划导入覆盖时，确认不影响历史训练快照/其他模块数据；按现有确认弹窗与事务约定。
- Room 变更完成后更新 `DATABASE.md`、`CHANGELOG.md`（按第 7 节；架构/业务红线/模块边界变化时再更新 `AI_HANDOFF.md`，否则不动）。
- 当前 `exportSchema=false`，无自动 migration instrumentation test；必须做编译/单测，并按需求进行真机迁移与旧数据检查；无法确认的写“待确认”。

## 4. 不能破坏的业务规则

- 一组一行 `workout_sets`；`exerciseName` 是快照，删除/编辑自定义动作不改历史训练组。
- 正式容量/正式组/最大正式单组/1RM **只算 `DEFAULT` 组**（`weightKg*reps`）；`WARMUP`/`DROP` 不计容量与正式组；Epley 1RM 也只看正式组；`done` 不影响容量数值。
- 打勾只让**该组整行**浅绿高亮，不把整张动作卡变绿；动作完成仅由该动作所有组 `done` 推导（不用计划 `completed`）；取消打勾不启动倒计时。
- 打勾完成组后先显示倒计时浮层卡片；只有遮罩/空白/最小化/显式操作才最小化到悬浮窗/通知；`RestTimerService/Controller` 是唯一写入方，UI 不直接操作 Controller。
- AI **纯手动**：只有用户点击发送才读取上下文并请求；无启动/后台/周期自动 HTTP；AI 返回先本地解析/预览/确认后才写计划表；AI/计划覆盖不删除 `workout_sets`；日期范围校验不可绕过。
- 饮食文案完整：餐次/全天/单条汇总统一为“蛋白质 xg · 脂肪 yg · 碳水 zg”，最多 1 位小数，空值 0g，不用单字/破折号/长小数。
- 饮食/饮水日均与趋势按**有记录天数**（无记录天不计均值、不画贴底 0 线）；训练容量日均按统计周期自然日（既有 StatsCalculator 规则）。热量用 kcal、总曲线用 g，**kcal 与 g 拆图**，tooltip 必须带单位。
- 饮水按 date 一条累计记录（v22 起），不能低于 0；50ml 步进、单日上限按 `WaterAdjustment`；保留快捷按钮/直接编辑/目标修改；修改验证用例。
- 计划导入/覆盖、AI 计划同步、动作替换只改计划/映射允许范围，不误删实际训练；计划条目完成标记不是动作完成依据。
- 自定义动作：仅 `isCustom=true` 可编辑/删除；删除只删动作行，历史 `workout_sets` 保留；相册选图复制到私有目录、不申请存储权限；无 GIF 时占位/“暂无动图”不崩溃；无网络不强依赖远程图。
- 不更换现有 1324 动作库，不下载 openGym 或其它大资源；图标用 Emoji 或现有本地矢量/项目已有资源，**不要上网搜索/下载新图标、动画或引入第三方成就 SDK**；预置动作媒体只沿用既有按需远程链接，不新增来源。
- 主题适配日/夜/跟随系统；新 UI 使用 `MaterialTheme.colorScheme`，不硬编码主题色；日历/列表使用稳定 key，不破坏现有滑动返回/根 Tab 返回策略（根 Tab 不退出 App）。
- 当前项目已有多项功能，但需求未要求时不要改变它们的行为/文案/数据口径；发现真实技术债写进 `AI_HANDOFF.md`，不要借机大改。

## 5. 实现与验证

- 先复用、后新增；新增文件职责单一；规则集中；避免大函数/重复常量/魔法数；状态只能由单一入口更新。
- 至少运行：

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

（缓存完整可加 `--offline --console=plain`；Linux/macOS 用 `./gradlew`。）
- 修复编译/测试失败后才提交；不得伪造测试结果。涉及 UI/迁移/真机验收时，按用户要求逐项真机检查并如实汇报已验证/未验证部分。
- 单测放 `app/src/test/...`；当前以 JVM 单测为主，没有 Compose UI/自动 Room migration 测试（待补技术债）。
- 完成后报告：改动文件/职责、关键规则、测试结果、APK 路径 `app/build/outputs/apk/debug/app-debug.apk`、commit hash；有失败或未确认事项必须写出。

## 6. Git 与交付

- 默认：**只做本地 commit，不自动 `git push`**；只有用户明确说“push/推送到 GitHub”时才执行 push，并在完成后报告分支/推送范围。
- 不提交构建产物、临时日志/截图/本地签名文件；不覆盖用户已有改动；提交前 `git status` 确认仅包含本任务文件。
- Commit message 写清范围与验证；文档变更也要提交。保持 `README.md`、`ARCHITECTURE.md`、`DATABASE.md`、`CHANGELOG.md`、`AI_HANDOFF.md`、`AGENTS.md` 与代码一致。
- 当前版本/数据库版本作为文档基线：`1.0.0` / versionCode `60` / DB v26；每次功能变更同步更新本句所在文档或相应版本记录。

## 7. 文档与提交维护

每完成一个功能步骤并本地 commit 后，**自动追加 `CHANGELOG.md`**（无需等提醒）：

1. **条目格式**：短条目，包含日期、类型（`feat`/`fix`/`refactor`/`docs`）、标题、涉及模块、改动摘要、是否涉及 Room Migration、测试结果、commit hash。
2. **只写结果与影响**：不写过程流水账；小修复可合并成一条。
3. **表结构同步**：涉及表结构/字段/迁移时，必须同步更新 `DATABASE.md`。
4. **按需更新交接文档**：涉及架构、业务红线、模块边界变化时，再更新 `AI_HANDOFF.md`；否则不动。
5. **默认不 push**：只做本地 commit，不自动 push（与第 6 节一致）。
