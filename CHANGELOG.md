# CHANGELOG

本文件按**日期 + 版本**归纳已完成的重要功能与修复；版本号来自 `app/build.gradle.kts` 的 git 历史。完整逐提交记录以 `git log` 为准；数据库结构变化以 [DATABASE.md](DATABASE.md) 为准。当前版本：`1.0.0`（versionCode 60）。

## 2026-12-20

### 2026-12-20 · docs · 本轮功能收尾文档同步与基线确认（无 DB 变更）
- 模块：README、AI_HANDOFF、CHANGELOG、ARCHITECTURE、WORKFLOW（核对 DATABASE / OUR_CHAT_SUMMARY / AGENTS）
- 摘要：同步本轮已完成能力与约定——主页饮食仪表盘（搜食物、蛋白/碳水/脂肪/饮水四环、六个快捷入口、可编辑每日目标，`6b2e8f8`）；主页磁贴与统计分类排序修复并统一为共享实时跟手拖拽（按钮式 `c5f8702` → 实时拖拽 `9cec2ad`，统计显隐仍走设置页开关，顺序只存 ID 且全量渲染不丢项）；全部曲线图统一双指缩放 + 放大后单指平移（`9aece8a`）并新增股票式单指左右滑/点击游标选日期与带单位 tooltip（`b48fe07`）；用户可见 App 名统一 GymCat（`applicationId`/包名保持 `com.example.gymlog`，数据库文件名保持 `gymlog.db`，`9aece8a`）；Debug APK 输出固定 `app/build/outputs/apk/debug/gymcat.apk`（`9aece8a`）。成就系统（32 个成就、5 个本月挑战模板、成就墙/主页卡片/Snackbar）与饮水曲线/水杯拖动等已记录于 0.37–0.43 条目。登记图表手势隔离、名称与包名约定、APK 命名约定；核对 `DATABASE.md` 仍为 DB v26 / 25 次迁移，无表结构变化。
- Room Migration：无（表结构、DB 版本 v26、数据库文件名均未变）
- 测试：`assembleDebug` + `testDebugUnitTest` 通过（73 个测试类 / 248 个单测 / 0 失败）；Debug APK `app/build/outputs/apk/debug/gymcat.apk`
- Commit：功能基线 `6b2e8f8` / `c5f8702` / `9cec2ad` / `9aece8a` / `b48fe07`；本次文档同步见 `docs:` 提交

### 2026-12-20 · feat · 全部曲线图增加股票图式单指游标选日期（无 DB 变更）
- 模块：新增 `ui/components/CurveChartCursor.kt`（`curveCursorIndexForX` / `curveCursorVisible` / `curveCursorTitle` / `curveCursorReadings` / `formatCurveValue` 游标吸附、可见性、日期标题与带单位读数纯逻辑）；`ui/components/CurveChart.kt`（游标状态替代旧单点 tooltip；Canvas 绘制竖向指示线与各曲线高亮圆点；tooltip 显示日期与当日单/多指标带单位数值，空值显示 `--`；点击/长按按 X 坐标吸附最近日期；单指横滑移动游标；双指缩放/平移沿用；放大后单指横滑平移时间轴；双击或重置按钮恢复全范围并清除游标）
- 摘要：所有复用 `CurveChart` 的曲线（主页体重、统计体重、饮食卡路里、蛋白/脂肪/碳水同图、饮水、有氧趋势）统一获得股票式游标；单指左右滑动/点击实时吸附切换日期与 tooltip，松手保留选中态；与图例/曲线点击高亮兼容（高亮系列加粗、其余弱化并仍展示当日各指标值）；缩放/平移后刻度、单位、图例与 tooltip 随可见视口联动；空数据、单点、极窄缩放窗口安全不崩溃；横向手势仅在图表内水平滑动超过阈值且以水平为主时消费，不阻塞纵向滚动，不触发主页切 Tab、二级页右滑返回与磁贴长按拖拽；主页体重曲线在磁贴拖拽/点击抑制期间禁用图表手势。
- Room Migration：无（表结构、包名与数据库文件名均未变，`DATABASE.md` 未改）
- 测试：`assembleDebug` + `testDebugUnitTest` 通过（73 个测试类 / 248 个单测 / 0 失败；新增 `CurveChartCursorTest` 覆盖全范围/缩放/极窄窗口吸附、越界与非法输入、空与单点安全、缩放后可见性、日期标题优先级、双轴单位与空值 `--` 格式化）；APK `app/build/outputs/apk/debug/gymcat.apk`；真机手测待做
- Commit：`b48fe07`

## 2026-12-19

### 2026-12-19 · feat · 全部曲线图统一缩放、应用更名 GymCat 与 gymcat.apk 输出（无 DB 变更）
- 模块：通用曲线组件（`ui/components/CurveChart.kt`：单/多曲线入口默认开启 `zoomEnabled` / `tooltipEnabled`，单曲线入口透传；新增 `tooltipOnLongPress` 开关；复用 `CurveChartViewport` 的双指缩放、放大后单指平移、双击与“重置缩放”按钮、视口限幅）、调用点（`HomeWeightCard` / `HomeScreen` 主页体重曲线接入并补 `kg` tooltip、拖拽/点击抑制期间关闭图表手势且长按留给磁贴拖拽；`DietStatsCards` / `WaterStatsCard` 移除重复开关统一走组件默认；`AerobicStatsCards` / `StatsScreen` 统计体重曲线自动接入）、资源与文案（`strings.xml` 的 `app_name` / `tab_home` / `home_title` / `csv_share_subject` / `history_import_pick_hint` 统一为 GymCat；`BuildAiAnalysisReportUseCase` AI 分析标题、`SettingsViewModel` / `SettingsScreen` CSV 备份文件名与剪贴板标签同步 GymCat）、构建（`app/build.gradle.kts` Debug 变体输出文件名 `gymcat.apk`）
- 摘要：所有复用 `CurveChart` 的主页体重、统计体重、饮食卡路里、蛋白/脂肪/碳水、饮水、有氧趋势曲线统一支持双指捏合缩放 X 轴、放大后单指水平拖动、双击或“重置缩放”恢复全范围；缩放仅作用于图表区域且只消费双指/水平平移，不阻塞外层纵向滚动；缩放后坐标轴刻度、单位、图例、分类/曲线高亮与 tooltip 按可见视口联动；空数据/单点安全不崩溃。应用显示名改为 GymCat，不改 `applicationId`/包名（`com.example.gymlog`）、Room 数据库文件名（`gymlog.db`）和 DB v26。
- Room Migration：无（表结构与数据库文件名均未变，`DATABASE.md` 未改）
- 测试：`assembleDebug` + `testDebugUnitTest` 通过（72 个测试类 / 243 个单测 / 0 失败；新增缩放视口下的数据点/曲线命中与旧坐标不命中测试、空/单点视口安全断言）；APK `app/build/outputs/apk/debug/gymcat.apk`（`aapt2` 校验 package `com.example.gymlog`、application-label `GymCat`）；真机手测待做
- Commit：`9aece8a`

### 2026-12-19 · feat · 主页磁贴与统计分类实时跟手拖拽排序（无 DB 变更）
- 模块：通用拖拽组件（新增 `ui/components/DragReorder.kt`：`DragReorderCore`/`DragReorderState`/`normalizeOrder`/`rememberDragDisplayOrder`/`dragReorderItem`；移除按钮式 `SortMode.kt`）、主页（`HomeScreen` 改 `Column + verticalScroll` 全量渲染与限速边缘滚动）、统计（`StatsCategoryTabs` 改横向实时拖拽、`StatsScreen`/`StatsViewModel` 移除旧隐藏入口；显隐仍走设置页 `setVisible`）
- 摘要：长按约 420ms 进入拖拽（轻微放大、阴影、高亮、触感）；被拖项用 `graphicsLayer` 位移 + `zIndex` 抬高实时跟手，其他项按索引变化以 240ms `FastOutSlowIn` tween 平滑让位；拖过邻居中心 50% 才交换，交换时从累计偏移中扣减/补上被交换项的实际测量尺寸（磁贴高度按实际测量）保持手指下位置连续；松手停留在目标槽位并经乐观顺序持久化；拖动期间消费指针事件并写入点击抑制 key，避免误触卡片/分类；主页改非虚拟化全量渲染避免 `LazyColumn` 回收被拖项导致手势取消，边缘自动滚动限速约 12dp/帧；顺序仍只保存 ID、按全量清单标准化（缺失追加末尾、未知/重复忽略），不丢项。
- Room Migration：无（表结构未变，`DATABASE.md` 仅同步描述）
- 测试：`assembleDebug` + `testDebugUnitTest` 通过（72 个测试类 / 242 个单测 / 0 失败；新增 `DragReorderCoreTest` 覆盖交换阈值、变高度补偿、快速跨多项合并、越界、缺失尺寸安全停止、滚动补偿、标准化追加缺失与持久化位置映射）；真机手测待做
- Commit：`9cec2ad`

### 2026-12-19 · fix · 主页磁贴与统计分类统一为稳定排序模式（无 DB 变更）
- 模块：通用排序组件（新增 `ui/components/SortMode.kt`：`normalizeOrder`/`moveOrderItem`/`SortModeState`/`SortMoveButtons`/`SortModeBar`/`sortModeLongPress`）、主页（`HomeScreen`/`HomeViewModel`，移除 `HomeTileReorderState`）、统计（`StatsCategoryTabs`/`StatsViewModel`/`StatsScreen`）、领域与数据（`StatsCategorySetting.resolveVisibleCategoryOrder`、`HomeTileOrderRepository.reorder`/`RoomHomeTileOrderRepository.reorder`）
- 摘要：两处排序改为复用同一套“排序模式”——主页点头部“排序磁贴”或长按磁贴、统计顶部长按分类进入，用上移/下移（统计为左移/右移）按钮调整草稿顺序，点“保存”生效并持久化、点“取消”丢弃；排序期间禁用卡片/分类原点击，统计分类仍可用右上角 × 仅隐藏入口（走原 `setVisible` 逻辑）。顺序只保存 ID、不充当数据源：渲染始终基于全量清单（`HomeTile.DEFAULT_ORDER` 与标准化后的全量分类设置），顺序中缺失的 ID 自动追加到末尾、未知/重复 ID 忽略，不因顺序列表丢项；保存后先展示乐观顺序等待 Room 回写，写入失败回退；统计隐藏项与新增项由 `resolveVisibleCategoryOrder` 从全量设置推导。
- Room Migration：无（`home_tile_order`/`stats_category_setting` 表结构未变，`DATABASE.md` 仅同步描述）
- 测试：`assembleDebug` + `testDebugUnitTest` 通过（72 个测试类 / 234 个单测 / 0 失败；新增 `SortModeTest`，`StatsCategorySettingsTest` 增补 `resolveVisibleCategoryOrder` 覆盖）；真机手测待做
- Commit：`c5f8702`

### 2026-12-19 · feat · 主页饮食仪表盘（无 DB 变更）
- 模块：主页（`HomeScreen`/`HomeViewModel`/`HomeDietDashboardCard`/`DietGoalsDialog`）、饮食（`DietScreen`/`DietViewModel`）、领域与数据（`DietDashboard`/`DietGoals`/`DietGoalRepository`/`SharedPreferencesDietGoalRepository`/`DietDashboardCalculator`/`DietGoalValidator`）
- 摘要：主页“今日饮食分析”入口磁贴升级为仪表盘——搜食物、蛋白质/碳水/脂肪/饮水四环（已摄入 / 目标 / 百分比，未设目标显示 `--` 与 `0%`）、早餐/午餐/晚餐/加餐/饮水/记体重快捷入口（直达饮食页对应餐次表单、食物搜索表单或体重录入弹窗）。新增可编辑每日饮食目标：宏量目标可选、未设为空；饮水目标与饮食页共用；统一存 SharedPreferences（不落库）；卡路里目标仅在蛋白/碳水/脂肪目标都设置时按 4/4/9 kcal/g 推导，否则显示 `--`。`DietViewModel` 监听目标变化，主页改饮水目标后饮食页同步。
- Room Migration：无（无表/字段/索引变化，`DATABASE.md` 未改）
- 测试：`assembleDebug` + `testDebugUnitTest` 通过（71 个测试类 / 227 个单测 / 0 失败；新增 `DietDashboardCalculatorTest`、`DietGoalValidatorTest`、`MealTypeDefaultTest`）；真机手测待做（主页四环与目标弹窗、六个快捷入口跳转）
- Commit：`6b2e8f8`

### 1.0.0 — 公开发布收尾
- 根目录补齐/校对 README、ARCHITECTURE、DATABASE、CHANGELOG、AGENTS、AI_HANDOFF、OUR_CHAT_SUMMARY、LICENSE（MIT）。
- README 增加“如何用 AI / 新会话继续开发”与第三方数据/素材署名清单（动作数据、中文名/训记名、Gym visual 媒体、Atlas Icons 水杯、MuscleMap 肌群图、食物成分数据）；应用版本统一为 `1.0.0` / versionCode `60`。
- 发布前扫描已跟踪文件：未发现真实 API Key/Token、keystore、数据库备份或本地绝对路径；`local.properties` 保持在 `.gitignore` 且未跟踪。功能代码无改动。

### 0.46.0 — 动作库与选择器分类筛选
- 动作库、训练添加/替换动作、计划替换选择器统一增加 12 类筛选：全部、10 个标准肌肉分类、自定义，显示计数并支持与中文/英文搜索组合。
- 新增 `ExerciseCategoryFilter`、共享 `ExerciseCategoryChips`、`ExercisePickerViewModel`；UI 不写分类分支。
- 动作库改为显眼的 Extended FAB “+ 自定义动作”；保留分类、自定义动作增删改确认、图片/GIF 私有复制、无动图占位。

### 0.45.0 — 标准肌肉分类与自定义动作补齐（DB v26）
- 固定中文标准分类：胸/背/腿/臀/肩/手臂/核心/有氧/全身/其他；基于现有 `body_part`/`target` 纯映射，1324 预置动作中 1322 条归入明确分类，2 条颈部归“其他”（全身 0 条）。
- `exercises.muscleGroup` 新字段；`MIGRATION_25_26` 只加列并回填，保留全部旧动作/训练记录。
- 自定义动作编辑器改为必选标准分类；名称中文必填、器械/目标肌群可选、相册图片/GIF 复制到私有目录；删除自定义动作不动历史训练快照。
- 动作库/选择器元信息显示标准分类，Repository/UseCase 提供分类、计数与分类+关键词查询。

### 0.44.0 — 主页磁贴拖拽排序 + 有氧日历修复（DB v25）
- 主页 6 个磁贴（今日训练、本月挑战、成就摘要、今日饮食、有氧、体重）支持长按拖动、目标高亮、触感反馈、边缘自动滚动；松手经 `HomeViewModel`/Repository 保存到 Room `home_tile_order`，重启保持；长按不触发卡片跳转。
- 首页图片区固定底部，不参与排序；点击排序统一由 `HomeTileReorderState` 管理。
- **修复**日历未订阅有氧数据源：`CalendarViewModel` 加入 `AerobicRepository.observeAll()`；月历格显示有氧角标/摘要（有氧日“跑步 30分”），当天详情新增独立有氧记录卡；有氧与力量同日并存不覆盖。

### 0.43.0 — 成就墙与主页成就/挑战 UI
- 主页新增“本月挑战”“成就摘要”磁贴；独立成就墙（不新增底部 Tab），12 分类（含本月挑战）横滑、LazyColumn 稳定 key、统一六边形 `AchievementMedal`、等级角标、未解锁灰暗进度、个人最佳/解锁日期。
- 主页与成就墙共享 `AchievementViewModel`/UiState；进入成就墙自动选中对应分类；全局 Snackbar 提示新解锁/升级/个人纪录刷新/挑战完成，重复合并、连续排队。

### 0.42.0 — 成就统一统计、评估与事件（DB v24）
- `AchievementStats` 聚合训练/个人纪录/习惯/趣味/当月指标；`BuildAchievementStatsUseCase` 复用现有 Repository；`AchievementStatsCalculator` 纯计算。
- `AchievementEvaluator` 固定阈值多等级取最高并显示下一级进度；个人纪录只升不降、更高才刷新；`SyncAchievementProgressUseCase` 写 Room 并发事件。
- `MonthlyChallengeEvaluator`/`EvaluateMonthlyChallengeUseCase` 完成一次写 `completed/completedAt` 并发一次事件。
- 新增 `achievement_event_counter` 表记录 AI 同步/CSV 导出成功次数；`AchievementEventBus` SharedFlow 提示。

### 0.41.0 — 成就目录与持久化（DB v23）
- 定义 32 个成就（STREAK 5、VOLUME 1、STRENGTH 9、HABIT 8、FUN 3、PERSONAL_RECORD 6）与 5 个月度挑战模板；共用 `AchievementMetric`。
- 累计吨位 1/5/10/20/30/50/100/500/1000 吨及类比文案；固定阈值/个人纪录数据驱动。
- Room `unlocked_achievement`（首次 `unlockedAt` 保留、升级更新等级/快照）与 `monthly_challenge`（同月唯一、模板快照）；stable 月份序号取模选择模板。

### 0.40.0 — 饮水水杯控件
- 饮水卡片以 Canvas 波纹水杯替换原滑条/手动增减输入；水杯拖动按 50ml 步进（最低 0）经 UseCase 持久化。
- 保留点击数值直接编辑、+200/+300/+500 快捷按钮、目标修改（默认 1700ml）与饮水统计曲线；日/夜主题使用主题色。

### 0.39.0 — 饮水减少/编辑与饮水曲线（DB v22）
- `water_record` 改为每日唯一累计；`MIGRATION_21_22` 合并历史多条为按日求和并保留最新时间戳。
- 支持减少/直接编辑（不低于 0）；新增饮水趋势曲线（ml 左轴、无记录日断线）。
- 饮食/饮水汇总文案统一完整；修复空值/单位显示。

### 0.38.0 — 每日饮水记录（DB v21）
- 新增 `water_record`、`WaterRepository`、`AddWaterUseCase`；饮食页按日记录饮水、目标（默认 1700ml）+200/+300/+500 快捷入口；统计页饮水汇总（总量、有记录天数、记录日日均）。

### 0.37.0 — 本地《中国食物成分表》食物库
- 新增本地食物成分数据（`assets/china_food_composition/`，不联网）；支持按份量 g/ml/碗/杯/个/片等自动估算卡路里/蛋白/脂肪/碳水。
- 仅保留四类营养值完整记录（原始 1677 条中约 1635 条可用）；缺失不强行补 0；用户仍可手改。

## 2026-12-18

### 0.36.0 — 饮食统计布局简化
- 统计页饮食视图简化为“每日总卡路里(kcal)曲线 + 2×2 汇总/日均”与“总曲线图（仅蛋白质 g/脂肪 g/碳水 g，左 g 轴）”；移除旧分类营养趋势多余代码。
- 日均只按有记录天数；无记录日不画贴底 0 线。

### 0.35.0 — 主题背景修复
- `GymLogTheme` 根 Surface/窗口背景/状态栏导航栏图标统一主题色；根页面、Scaffold、NavigationBar、SwipeBackContainer、设置页/分割线均使用主题色；新增 `values-night` 防冷启动闪白。

### 0.34.1 / 0.34.0 — 设置入口统一与曲线缩放
- 设置统计入口改为与其它设置分区一致的卡片。
- `CurveChart` 支持限定范围的双指缩放、放大后单指拖动、双击/按钮重置与 viewport 重映射；单指纵向滚动仍交外层。

### 0.33.0 — 饮食双轴曲线与记录日日均
- 饮食曲线支持双轴、tooltip 带单位、曲线/图例/轴高亮联动；日均按有记录天数，空数据安全。

### 0.32.0 / 0.31.0 — 有氧类型/统计分类管理与 AI 上下文复用
- 新增自定义有氧类型（`aerobic_type`，唯一名称）与自定义类型管理；统计分类可排序/隐藏（`stats_category_setting`，默认 5 类）；多曲线饮食图。
- AI 聊天在发送时从既有 Repository/UseCase 读取上下文，不保留旧的手动载入状态。

### 0.30.0 / 0.29.0 — 饮食统计拆分与有氧记录
- 饮食统计拆成卡路里总览 + 蛋白/脂肪/碳水趋势。
- 新增有氧记录（`aerobic_record`）及录入/编辑/删除弹窗、统计页有氧汇总/趋势/类型；记录表与力量训练独立。

### 0.28.0 / 0.27.0 / 0.26.0 — 计划操作栏与训练计时
- 日历当天计划操作栏支持复制到今天、复制到、删除计划（不影响实际训练）。
- 计划导入入口仅保留设置页；统一左滑删除交互。
- 训练计时会话状态机（Idle/Running/Paused/Finished；完成保存/放弃回滚；`training_session` 表）接入。

### 0.25.0 / 0.24.0 — 拖拽排序与动作替换
- 当天动作长按浮动拖拽排序（`day_action_order`）；动作卡片/组左滑删除并确认。
- 替换动作先确认预览、迁移实际组并同步当日及同计划未来条目/别名映射；不直接删除其他实际记录。

### 0.23.1 / 0.23.0 / 0.22.0 — CatGym 与肌群热图
- 主页/标题改名 CatGym。
- 使用开源 MuscleMap SVG 资源渲染肌群热图，正/背面并排、可区域选择；资源许可保存在 assets。

### 0.21.0 / 0.20.0 / 0.19.0 / 0.18.0 — 体重、饮食接入统计与关注动作
- 体重记录卡片/历史页/体重曲线（`weight_record`，DB v15）；主页体重入口。
- 饮食接入日历（饮食视图/每日卡路里）与统计；体重数据层/可复用曲线组件。
- 统计页新增肌群热图与可持久化关注动作（`stats_focus_exercise`，DB v14）。

### 0.17.1 / 0.17.0 — 统计页重构
- 统计页改版：周/月/季/年/最近/自定义周期、对比洞察、容量/次数/时长/完成组、趋势图与主要/辅助肌群；后按参考图统一视觉。

### 0.16.2 / 0.16.1 / 0.16.0 — 滑动导航与返回保护
- 主 Tab 用 HorizontalPager 可滑动切换；二级页支持横向滑动/按钮/系统返回。
- 修复根页面返回手势误 finish Activity：非首页回首页、首页忽略；单测锁定根返回策略。

### 0.15.0 — 完成状态修正
- 动作完成状态只由该动作所有组的 `done` 推导；修复旧计划 `completed`/动作级标记造成的误判。

## 2026-12-17

### 0.14.0 / 0.13.0 / 0.12.2 — 主题、日历与设置形态
- 日间/夜间/跟随系统三模式主题，持久化并即时切换。
- 日历简化为月历网格 + 点击进入详情页；设置页改为可折叠模块（默认全部收起）。

### 0.12.1 / 0.12.0 / 0.11.0 / 0.10.x — AI 手动分析
- 0.10.0 增加 AI 训练分析/粘贴计划同步；0.10.1 修复打勾后先显示倒计时卡片。
- 0.11.0 发送提示词附带计划调整数据约定，返回计划解析/预览；0.12.0 应用内手动 OpenAI 兼容聊天与计划同步；0.12.1 聊天日期范围显式应用。
- 仅用户手动点击发送；应用计划前需预览确认；只写计划表，不删实际训练。

### 0.9.0 — 用户信息
- 设置中编辑姓名/年龄/身高/体重，校验后保存到 `user_profile` 单行表并重启保留。

### 0.8.0 / 0.7.1 / 0.7.0 — 主页、饮食与动作中文
- 主页磁贴统一；今日训练进度（完成组/总组、总时长、进度条）；饮食卡路里/蛋白估算与今日饮食分析。
- 打完勾组整行高亮（仅该组，不整卡）；动作库补全中文翻译名与自定义动作基础能力。

### 0.6.1 / 0.6.0 — 数据层与交互基础
- 分层数据基础：饮食、动作别名、计时；按组完成/倒计时最小化/日历日详情优化。

### 0.5.2 / 0.5.1 — 动作媒体与别名匹配
- 计划动作自动匹配动作库与手动映射；动作媒体本地覆盖/恢复；修复 GIF 加载；国内 jsDelivr 镜像优先。

### 0.4.1 / 0.4.0 / 0.3.0 / 0.2.0 / 0.1.0 — 起始能力
- 0.1.0 Compose + Room 应用骨架；0.2.0 主页看板、猫咪 launcher、休息倒计时浮层卡；0.3.0 通用训练计划导入（xlsx/csv）与休息日；0.4.0 plan import 确认栏适配/CSV 备份恢复；0.4.1 计划导入改全屏页顶部确认兜底。
