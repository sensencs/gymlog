# AI_HANDOFF — CatGym / gymlog 跨 AI 交接快照

> 快照日期：2026-12-19。版本 `1.0.0` / versionCode `60` / DB v26。
> 功能基线：`8000716`（已推送）。公开前的文档/版本收尾提交即 `v1.0.0` tag 指向，具体 hash 以 `git log -1` / `git describe --tags` 为准。
> 规则：文中“待确认”表示未从代码/验证中完全确认，不要当作已实现承诺。

## 1. 项目定位与技术栈

- **定位**：本地优先的 Android 健身记录应用（CatGym），覆盖训练、日历、动作库、饮食、饮水、体重、有氧、统计、计划导入/导出、手动 AI 分析、成就与本月挑战。没有账号体系/云同步/后端服务。
- **包名**：`com.example.gymlog`；`minSdk 26`、`compileSdk/targetSdk 35`。
- **技术栈**：Kotlin 2.0.21、Jetpack Compose BOM 2024.12.01 + Material 3、Room 2.7.2 + KSP、Coil 2.7.0（compose/gif）、AGP 8.7.3、Gradle 8.11.1、JUnit 4.13.2 + kxml2；Java 17 target。
- **基础形态**：单 Activity + `GymLogApp`；底部 3 Tab（主页/日历/统计）+ 二级页面（由 `SwipeBackContainer` 管返回）；无 Hilt、无 Navigation Compose、无其他架构框架。
- **仓库**：<https://github.com/sensencs/gymlog>。当前验证：`assembleDebug` + `testDebugUnitTest` 通过，227 个 JVM 单测。

## 2. 功能现状（按模块）

### 训练与日历
- `workout_sets` 一组一行；记录日期、动作 id/名称快照、`setType`（DEFAULT/WARMUP/DROP）、重量、次数、done、顺序、备注、RPE；重量输入/次数/类型/组备注/RPE/复制/删组均有 UI。组行打勾整行高亮；动作卡片可展开、长按拖拽排序、左滑删除（确认）；当天动作与计划合并展示在日历详情/今日详情。
- `workout_session` 记录当天首次/最近活动时间用于今日总时长；`training_session` 保存训练计时状态（IDLE/RUNNING/PAUSED/FINISHED）与放弃训练快照；`TrainingSessionUseCase` + 纯状态机负责开始/暂停/继续/完成保存/放弃回滚。
- 日历月视图显示每日正式容量、标题/动作摘要、计划标记、休息日、饮食卡路里（饮食视图）、有氧角标/摘要；点击日期进入当天详情。当天详情包含计划操作（复制、删除计划等）与实际训练组。
- 休息倒计时：打勾完成组启动；`RestTimerService/Controller` 单写；先显示居中浮层卡片，只有遮罩/最小化/显式操作才最小化到悬浮窗/通知。

### 动作库与自定义动作
- 预置 **1324** 个动作来自 `assets/exercises.json`（不替换、不下载 openGym）；`exercise_alias` 合并中文翻译别名与 1213 个训记标准名（部分未匹配保留 `exerciseId=NULL`）。
- `exercise_alias_mappings` 保留旧计划手动映射；计划导入自动匹配/手动更换动作会写别名映射。
- `muscleGroup`（DB v26）固定 10 类：胸/背/腿/臀/肩/手臂/核心/有氧/全身/其他。预置覆盖：1322/1324 归入明确非“其他”类（胸163、背203、腿142、臀144、肩143、手臂329、核心169、有氧29、全身0），2 条颈部为“其他”。
- 动作库/选择器共享 12 类筛选（上面 10 类 + 全部 + 自定义）；中文/英文/标准分类名都可搜索；自定义动作可在“自定义”及对应标准分类下出现。动作选择器用于当日添加、替换动作、计划替换。
- 自定义动作：`isCustom=true`；表单中文名称必填、标准肌肉分类必选、器械/目标肌群可选、相册图片/GIF 复制到 `filesDir/exercise_media`（无存储权限）；支持编辑/删除确认；删除仅删动作行，不改训练历史快照。无 GIF 的自定义动作使用占位/“暂无动图”。
- 预置动作缩略图/GIF 由 `ExerciseMediaRepository` 按需从远程镜像加载（不打包媒体）；失败回退静态图/占位；本地图片覆盖存 `GymLogSettings`/私有文件。

### 饮食
- `diet_record` 四个餐次（早/午/晚/加餐）；每条食物含名称、份量原文、卡路里、蛋白质/脂肪/碳水（预留纤维/钠）；可增/改/删，按日期切换。
- 本地食物库 `assets/china_food_composition/`（《中国食物成分表》分类 JSON；原始 1677 条，解析完整四类营养后约 1635 条可用；缺失不补 0）；按份量自动估算，用户可手改；不联网。
- 汇总/趋势全链路统一文案“蛋白质 xg · 脂肪 yg · 碳水 zg”；最多 1 位小数、空值 0g。统计只按有记录天数计算日均，无记录天不画贴底 0 线。
- 卡路里图（kcal，左轴）与总曲线（蛋白质/脂肪/碳水 g，统一左轴 g）分图；tooltip/轴/图例带单位；`CurveChart` 支持可选双轴、点击/长按 tooltip、限定范围双指缩放/拖动/重置。
- 主页“今日饮食”磁贴为饮食仪表盘：搜食物、蛋白质/碳水/脂肪/饮水四环（已摄入/目标/百分比，未设目标显示 `--`/`0%`）、六个快捷入口（四餐打开饮食页对应餐次表单、饮水打开饮食页、记体重打开体重表单）；数据由 `HomeViewModel` 组合 `DietRepository`/`WaterRepository` 经 `DietDashboardCalculator` 纯计算得出（无 DB 变更）。
- 每日饮食目标由 `DietGoals` + `DietGoalRepository`（SharedPreferences，`GymLogSettings.dietGoals/setDietGoals`）管理：宏量目标可选（留空=不设，1–1000g），饮水目标与饮食页共用；仅当三项宏量目标都设置时按 4/4/9 kcal/g 推导卡路里目标。目标只存当前值、不存历史快照。

### 饮水
- `water_record` 每个 date 唯一累计 `amountMl`（v22 起；迁移已合并历史多条），`amountMl` 不为负；`AddWaterUseCase`/`SetWaterTotalUseCase`/`WaterAdjustment` 管理步进 50ml、单日上限 50000ml、目标默认 1700ml/可修改（500–10000）。
- 饮食页饮水卡：Canvas 水杯水位+波纹、water fill fraction 在领域层计算；上下拖动水杯/直接编辑数值/+200/+300/+500 快捷按钮/修改目标均持久化；保留旧统计曲线（ml 左轴，无记录日断线）。
- 统计页按有记录天数显示饮水日均；`WaterRepository.observeDailyTotals` 供统计/成就共同使用。

### 体重
- `weight_record`（date 为 `yyyy-MM-dd` TEXT，可同日多条）；主页体重卡、称重历史页支持新增/编辑/删除（确认）；最新体重、区间曲线、体重统计视图通过 `ObserveLatestWeightUseCase`/`ObserveWeightCurveUseCase` 聚合。
- 体重/曲线是纯本地数据，无云同步。

### 有氧
- `aerobic_record`（date epochDay、type 名称快照、durationMinutes、可选 calories/distanceKm/note）+ `aerobic_type` 自定义类型（唯一名称；内置跑步/骑行/游泳/快走）；记录校验时长 1–1440 分钟、非负可选项。
- 记录入口：主页有氧磁贴、日历训练视图“记录有氧”、当天详情标题旁；新增/编辑/删除确认共用 `AerobicRecordViewModel`/`AerobicRecordDialog`；类型管理复用弹窗。
- 日历：`CalendarViewModel` 订阅 `AerobicRepository.observeAll()`；月历格显示“有氧”角标/摘要，只有有氧时摘要区显示如“跑步 30分”；当天详情独立 `AerobicDayRecordsSection` 展示详情并可管理，与力量记录互不覆盖。
- 统计：`ObserveAerobicStatsUseCase` 提供总量、次数、卡路里（仅当有记录）、平均时长、有记录天数、趋势和按类型汇总。

### 统计
- 统计周期：周/月/季/年/最近/自定义，可切换前后周期；训练视图包含容量/次数/时长/完成组/日均/动作表现/肌群热图/关注动作；饮食视图 kcal 总览 + 宏量总曲线；体重、有氧、饮水各自汇总/趋势。
- `StatsCalculator`/`StatsInsights`/各 `Observe*UseCase` 做聚合；`stats_category_setting` 支持分类排序/隐藏（仅影响统计入口，不删数据），`stats_focus_exercise` 持久化关注动作。
- 肌群热图使用本地 `muscle_front.svg`/`muscle_back.svg`（MuscleMap MIT）；正/背面并排、区域选择；`StatsTrainingMode` 力量/自重切换。
- 日均口径：饮食/饮水按有记录天数；训练容量日均按统计周期自然日（既有口径，不要随饮食规则改）。

### AI（手动触发，OpenAI 兼容）
- 设置页 `ai_config` 单行表保存 Base URL/API Key/模型（Key 仅本机、明文、掩码输入；未加密待改进）。
- AI 聊天页选日期范围；只有用户点击发送时 `AiChatViewModel.sendMessage()` 才内部读取上下文（复用训练报告、饮食汇总/趋势、体重、有氧等既有 UseCase/Repository）→ `SendAiChatUseCase` → `OpenAiCompatibleChatRepository` POST `/chat/completions`。可取消请求；无后台/周期自动调用。
- 回复本地解析 `ExtractAiPlanResponseUseCase`；可解析计划显示“同步到日历”→ 预览新增/修改/删除 → 用户明确选追加/覆盖并确认 → `ApplyAiPlanUseCase` 只写计划表；绝不删除 `workout_sets`。每条 AI 回复按发送时日期范围预览/应用。
- 旧复制/粘贴报告/提示词兜底工具仍保留代码但入口已隐藏；剪贴板同步 AI 文本同样纯手动。日期范围校验由 `AiDateRangeValidator`（反向/2000–2100 外拒绝）。

### 计划导入、替换与导出
- 设置页唯一计划导入入口：`.xlsx`/`.csv` 通用解析，预览表头/行/排期；开始日期、跳过日期（有实际记录日默认跳过）；追加/覆盖未来计划；计划导入/覆盖不删实际训练。
- 动作自动匹配：手动别名映射 → 原名精确 → 归一化 → 内置别名；未匹配可手动“更换动作”；匹配/替换写 `plan_entries.exerciseId`/`exercise_alias_mappings`；替换先确认预览、迁移实际组并同步当前/同计划未来条目，保留重量/次数/类型/完成状态/备注。
- 计划只写 `training_plans`/`plan_entries`/`plan_days`；休息日写 `rest_days`。
- CSV 导出：全部训练历史 CSV 到剪贴板 / FileProvider 分享 / SAF 保存（UTF-8 BOM）；CSV 表头 `date,exercise,set_type,weight_kg,reps,done,rpe,note`。
- 历史 CSV 导入：校验表头/行；追加按多重集去重；覆盖只清空 `workout_sets` 后导入，不清动作库/计划/休息日；导入后 Room Flow 自动刷新统计/日历。
- 偏好持久化：首页磁贴顺序 `home_tile_order`；当天动作顺序 `day_action_order`；统计分类 `stats_category_setting`；关注动作 `stats_focus_exercise`。

### 成就与本月挑战
- 预置 **32** 个成就：STREAK 5、VOLUME 1、STRENGTH 9、HABIT 8、FUN 3、PERSONAL_RECORD 6；带 id/title/category/description/ruleType/levels/unit/emoji/analogy/metric；固定阈值多等级 + 动态个人纪录；累计吨位 1/5/10/20/30/50/100/500/1000 吨及对应类比。
- 5 个月度挑战模板：12 次训练、50 吨正式容量、15 天饮水达标、20 天饮食记录、3 次含热身+递减训练。模板按 `floorMod(year*12 + month-1, 5)` 稳定选；`EvaluateMonthlyChallengeUseCase` 同月只生成一次/完成只写一次。
- `AchievementStats` 统一训练/习惯/趣味/当月指标；正式容量仅 DEFAULT；连续日期去重；最长连续周（自然周≥3 训练日）等口径见 `AchievementStats.kt`。
- `AchievementEvaluator` 固定阈值取最高级、显示下一级 target/progress、已持久化等级不回退；`PERSONAL_RECORD` 首次正值解锁、只升不降；`SyncAchievementProgressUseCase` 只写新解锁/升级/刷新；`AchievementEventBus` SharedFlow 发事件。
- 主页有“本月挑战”“成就摘要”磁贴；成就墙为独立二级页（不占底部 Tab）：全部/坚持/吨位/表现/习惯/趣味/个人纪录/本月挑战分类、统一 `AchievementMedal` 六边形勋章/等级角标/未解锁灰暗进度、个人最佳、解锁日期；主页与墙共用 `AchievementViewModel`/UiState。`AchievementNotificationHost` 消费事件队列显示轻量 Snackbar（去重/排队）。
- 事件计数：`achievement_event_counter` 只由 AI 同步成功、CSV 复制/分享/保存成功路径递增。

### 主题、首页、设置、导航
- 主题三模式：日间/夜间/跟随系统，SharedPreferences 持久化（`ThemeViewModel`/`GymLogTheme`）；主题背景、状态栏、根容器、设置页统一主题色，`values-night` 防闪白。
- 主页 6 个可排序磁贴（今日训练、本月挑战、成就摘要、今日饮食、有氧运动、体重）+ 固定底部主页图片区；主页磁贴与统计顶部分类共用 `ui/components/DragReorder.kt` 的实时跟手拖拽排序（长按约 420ms 进入，放大/阴影/高亮/触感，越过邻居中心 50% 交换，其他项 240ms tween 让位，松手吸附并保存）；顺序只保存 ID，渲染始终基于全量清单（缺失项追加末尾、不丢项），保存到 Room 重启保持；拖拽期间禁用原点击避免误触；统计分类显隐仍走设置页开关（`setVisible`）。
- 设置页模块默认全部收起（用户信息、AI 对话/分析、AI 接口配置、主题模式、主页图片、动作库、倒计时与提醒、训练计划、数据导入导出等），一次只展开一个。
- 底部 Tab 只有主页/日历/统计；根 `BackHandler` 非首页回首页、首页忽略；不 `finish()`；二级页/操作返回用 `SwipeBackContainer`；横向滑动阈值 `72.dp`；根 Page 右滑只切 Tab/忽略。
- 启动：`GymLogApplication` 提供 Coil ImageLoader（GIF decoder、磁盘缓存 `cacheDir/image_cache`）；`AppStartupViewModel` 做启动数据整理/别名匹配（不涉及 AI 网络请求）。

## 3. 不可破坏的业务规则（改动前核对）

1. **按组记录**：一组一行 `workout_sets`；`date` 为 epochDay；`exerciseName` 是快照；`done` 只是界面完成状态。删除/编辑自定义动作不能影响历史组。
2. **容量**：正式容量/正式组/正式最大单组/1RM 只统计 `DEFAULT`；`WARMUP`/`DROP` 不计容量/不计正式组/不参与最佳单组与 1RM；`done` 不影响容量；1RM Epley 公式；三大项最大和=三者最大正式单组之和。
3. **完成态/高亮**：打勾让该组整行浅绿高亮（输入框浅绿、文字图标高对比），不影响同卡其他组；取消勾选恢复；动作完成只由该动作所有组 done 推导，不依赖计划 `completed`；取消打勾不启动休息倒计时。
4. **倒计时**：打勾后先显示卡片浮层（不跳全屏）；只有遮罩/空白/最小化/显式操作才最小化；Service/Controller 是唯一状态写入方，UI 只经 `RestTimerViewModel` 发命令；最小化后悬浮窗权限/通知行为按既有服务实现保留。
5. **AI 纯手动**：仅发送按钮触发上下文读取/请求；不在启动/后台/定时自动调用；配置本地；应用计划必须预览+用户确认；只能写计划表，不删实际训练；日期范围不可绕过。
6. **饮食文案**：所有餐次/全天/单条汇总统一完整“蛋白质 xg · 脂肪 yg · 碳水 zg”；最多 1 位小数、空值 0g，不能改成单字/破折号/长小数。
7. **统计口径与图表**：饮食/饮水日均与趋势按有记录天数（无记录日不计、不画贴底 0）；训练容量日均按周期自然日；kcal（卡路里）与 g（蛋白/脂肪/碳水）必须拆图，单位/tooltip 不能混。
8. **饮水**：`water_record` 每日唯一累计；不低于 0；`WaterAdjustment` 的 50ml 步进/上限与目标默认 1700ml/范围 500–10000 保持；水杯拖动、数值直接编辑、+200/+300/+500、修改目标、统计曲线保留。
9. **动作/图标资源**：不替换 1324 动作库、不下载 openGym 等大资源、不联网搜索/下载新图标/动画；新图标只用 Emoji 或现有本地矢量/项目已有资源；不引入第三方成就 SDK；预置动作的按需远程媒体沿用既有实现，不新增外部来源。
10. **成就规则**：共用 `AchievementStats`/`AchievementMetric`；固定阈值取最高达标级、下一等级 target/progress、等级不回退；PR 只升不降且更高才刷新；首次 `unlockedAt` 保留；月挑战同月稳定、完成只记录一次不覆盖 `completedAt`；UI 不写阈值 if/else；事件只在实际写入成功后发一次。
11. **计划/导出安全**：计划导入/覆盖、AI 应用只改计划/映射允许范围，不删 `workout_sets`；CSV 覆盖导入仅清 `workout_sets` 后导入，不删动作库/计划/休息日；动作替换保留组重量/次数/类型/完成状态/备注，不改其他实际记录。
12. **动作库规则**：`isCustom=true` 才可编辑/删除；预置动作不可编辑/删除；标准 10 类中文分类与“全部/自定义”筛选统一走 ViewModel/Repository/UseCase；自定义图片/GIF 用相册并私有复制、不申请存储权限；无 GIF 占位不崩溃；导入不重新灌库。
13. **顺序/配置持久化**：主页磁贴 `home_tile_order`、当天动作 `day_action_order`、统计分类 `stats_category_setting`、关注动作 `stats_focus_exercise`；重启保持；隐藏分类只隐藏入口不删数据。
14. **主题/导航**：使用 `MaterialTheme.colorScheme` 不硬编码主题色；日/夜/跟随系统；根 Tab 返回不退出 Activity；二级页返回键/右滑走同一 `onBack`；列表 LazyColumn 使用稳定 key。

## 4. 架构与工程约束（详见 ARCHITECTURE.md / AGENTS.md）

- UI 只读 UiState、只发 ViewModel 事件；不查 DAO/SQL/数据库、不直接 HTTP、不读 SharedPreferences、不写业务阈值/容量/分类/等级判断。
- 业务规则集中在 UseCase/ViewModel/纯领域函数；数据走 Repository（`GymLogRepositories` 组合）；复用现有 Flow/Repository/UseCase，不复制查询。
- Room 新表/字段/索引必须新增 version + Migration + builder 注册，保留旧数据；不改历史迁移、不 destructive fallback；核对生成 schema SQL；更新 `DATABASE.md`/`AI_HANDOFF.md`/`CHANGELOG.md`。
- 跨表操作放 Repository 事务；UI/ViewModel 不持有可写 DAO；图片/媒体错误要安全回退；排序/删除等有确认与误触保护。
- 复用组件与数据模型；不重复造 UI/规则；不新增第三方库/在线资源除非需求明确批准并记录来源许可。
- 开发流程：先读根目录六份文档 → 查 git/版本/DB → 列文件清单与职责 → 改限定范围 → `assembleDebug` + `testDebugUnitTest` → 需求要求时真机逐项验收 → 本地 commit；默认不自动 push。
- 单测：`app/src/test`（71 个 `*Test.kt` 文件、227 个 JVM 测试）；当前无 Compose UI 自动化测试、无自动 Room migration instrumentation 测试、无 CI 配置（`.github` 不存在）。不要伪造验证结论。

## 5. 压缩版迭代历史（结论/关键修复）

- **2026-12-17，v0.1–0.14**：搭建 Compose+Room 单 Activity；预置 1324 动作库与中文别名/部分标准别名；按组训练、日历、统计仪表盘、组间倒计时与浮层卡；CSV 分享/备份恢复；计划导入 xlsx/csv、休息日、动作匹配/媒体覆盖；饮食/体重/用户信息/主题/设置折叠等数据层与 UI。关键修复：计划导入全屏/确认按钮适配；动作中文回退；GIF 镜像加载失败回退；打勾后先弹倒计时卡。
- **2026-12-18，v0.15–0.36**：完成状态改由各组 done 推导；主 Tab 滑动/二级页滑动返回；根返回不退出 Activity；统计页重构与肌群热图/关注动作；饮食+体重接入日历/统计、可复用曲线；周/体重/有氧统计；计划替换确认与同步、当天动作拖拽/左滑删除；训练计时会话状态机；有氧记录/自定义类型；统计分类管理与饮食双轴曲线/缩放；主题背景修复；饮食统计改为 kcal 总览 + 宏量 g 总曲线（日均按记录日）。
- **2026-12-19，v0.37–0.46**：加入本地《中国食物成分表》食物库；饮水从每日记录→每日唯一累计→水杯控件；成就目录/统计聚合/评估与事件/成就墙/主页卡片/Snackbar；主页磁贴拖拽持久化；**修复日历有氧缺失数据源**并增加有氧标记/详情；动作标准肌肉分类+旧动作回填、自定义动作完善；动作库与全部选择器共享 12 类筛选。关键数据修复：`MIGRATION_21_22` 合并饮水多条保留总量；`MIGRATION_25_26` 回填 `muscleGroup` 不重建表。
- 历史结论：保持“按组、正式组容量、手动 AI、数据本地、Room 可迁移、复用组件”的方向；新功能优先小步数据/规则/UI 分离并补纯单测。

## 6. 已知问题 / 待办 / 技术债

1. **测试覆盖缺口**：仅 JVM 单测（227）；无 Compose UI 测试、无 Room migration instrumentation 测试、无 CI（`.github` 不存在）；`exportSchema=false`，无 Room schema JSON。迁移通过真机手测/生成 SQL 核对；新迁移仍必须手测旧数据。
2. **分层遗留**：部分 ViewModel/UseCase 直接依赖 `data` 具体 Repository（如训练/计划/动作/AI 相关），并非全部走 `domain/repository` 接口；`StatsViewModel`、`CalendarViewModel` 等类较大，后续可继续拆纯 mapper/UseCase。新代码不要把遗留写法当模板。
3. **动作库资产体积/首次启动**：`assets/exercises.json` 约 17.4MB，首次按 `SEED_VERSION=1` 解析导入 1324 行；APK 约 18MB（debug 未混淆）。不要清空用户 `exercises` 表/重灌种子。
4. **动作媒体与许可仍需复核（待确认）**：当前 `ExerciseMediaRepository` 通过远程镜像按需加载预置缩略图/GIF（不打包媒体文件，离线只回退占位）；媒体版权 Gym visual、可能有独立许可，`NOTICE` 与上游条款需在公开分发前复核。远程可达性依赖网络/镜像。
5. **AI 安全/兼容性**：`ai_config.apiKey` 以明文存 Room；未接系统安全存储/加密；仅支持 OpenAI 兼容 `/chat/completions` 非流式，供应商差异适配/超时策略待确认；GitHub Release 提供 debug APK，release 签名/混淆/上架配置未完成。
6. **饮水历史目标缺失**：只存当前饮水目标（SharedPreferences），历史日期不存目标快照；饮水达标/成就与当月达标按当前目标回算历史。若产品要求“按当天目标”，需新增目标历史表/字段 + Migration + 老数据兼容方案（待确认）。`AchievementViewModel` 触发源未包含 SharedPreferences 目标变化（进入成就墙有显式 refresh）；单独改目标可能需再触发数据变化/刷新。
7. **月挑战模板演进兼容**：`monthly_challenge` 只存 `templateId` 与快照展示字段，不存 metric/ruleType；Evaluator 依赖当前 `MonthlyChallengeCatalog.byTemplateId`。修改/删除模板 id 会导致历史月挑战无法按旧口径评估（待确认兼容策略）。
8. **自定义动作命名/旧数据**：编辑器标签“中文必填”和 UI/Repository 实际只校验非空（未强制 Han 字符）；旧自定义动作若只有名称、`bodyPart/target` 无法映射会归“其他”，需要用户编辑；自定义本地 GIF 在 `ExerciseMediaRepository` 被映射为 `imageUrls`、`gifUrls` 为空，实际动图播放效果待真机确认（无本地媒体时占位/“暂无动图”已实现）。图片复制仅检查非空，未限制大小/格式/清理策略，待确认。
9. **文档历史残留**：`docs/ARCHITECTURE.md` 是 v9 时期记录（已标历史）；根目录文档才是当前基线。`docs/datasets/README.md` 已补充当前远程媒体行为的说明，授权本身仍需复核（见第 4 条）。README 旧长进度清单已收敛为当前概览 + CHANGELOG。
10. **发布/部署待确认**：GitHub Release 附件为 debug APK（`app/build/outputs/apk/debug/app-debug.apk`）；release 签名/混淆/上架流程未配置。没有云备份，卸载会丢本地数据（CSV 导出是唯一备份方式）。

## 7. 给外部 AI 的 10 行内交接说明

1. 先读 README、ARCHITECTURE、DATABASE、AI_HANDOFF、AGENTS 与最近 CHANGELOG，再查看 `git status`/版本/DB v26。
2. 当前为 `1.0.0`（60），功能基线 commit `8000716` 已推送；发布 tag `v1.0.0`；默认只本地 commit，不自动 push。
3. 架构：Compose UI 只读 ViewModel UiState，规则在 UseCase/ViewModel/纯领域函数，数据经 Repository；不要直接查 DAO/SQL。
4. 不要破坏：DEFAULT-only 正式容量（热身/递减不计）、组打勾整行高亮、完成态由组推导、倒计时先弹卡片再最小化、AI 仅手动发送且只改计划表。
5. 保持饮食完整文案、kcal/g 拆图、日均按有记录天数；饮水每日唯一累计且不为负；不动无关模块。
6. 不替换 1324 动作库、不下载 openGym/新图标/动画；图标用 Emoji/现有本地资源；不要引入第三方成就 SDK。
7. 成就/挑战共用 `AchievementStats`/`AchievementMetric`，规则在目录+Evaluator，不在 UI 写阈值或分类分支；复用现有组件/Flow。
8. 改 Room 必须新版本+Migration+注册、保留旧数据、不改历史迁移；改后同步 DATABASE/CHANGELOG/AI_HANDOFF。
9. 改动前列文件清单与职责；改后跑 `assembleDebug` + `testDebugUnitTest`；无 Compose UI/自动迁移测试，需真机验证的部分如实报告。
10. 已知待确认：`exportSchema=false`/无 CI、动作媒体授权、AI Key 明文、饮水历史目标缺失、自定义名未强制中文、release 配置；不确定写“待确认”。
