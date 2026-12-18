# CatGym / gymlog

本地优先的 Android 健身记录应用：按组记录训练、查看日历/统计、管理动作库与自定义动作，并覆盖饮食、饮水、体重、有氧、训练计划导入、CSV 导出和手动 AI 分析。

- 包名 / applicationId：`com.example.gymlog`
- 当前版本：`0.46.0`（versionCode `59`）
- 仓库：<https://github.com/sensencs/gymlog>
- 当前验证基线：`assembleDebug` + `testDebugUnitTest` 通过，214 个 JVM 单元测试；详细结论见 [AI_HANDOFF.md](AI_HANDOFF.md)

## 文档导航

| 文档 | 用途 |
|---|---|
| [README.md](README.md) | 项目简介、技术栈、构建命令、APK 路径 |
| [ARCHITECTURE.md](ARCHITECTURE.md) | 分层、目录职责、数据流、工程禁止事项 |
| [DATABASE.md](DATABASE.md) | 当前 DB v26 的全部表/字段/索引、迁移记录、统计口径 |
| [CHANGELOG.md](CHANGELOG.md) | 按日期/版本归纳的重要功能与修复 |
| [AGENTS.md](AGENTS.md) | 后续 AI/开发者的固定工作规则 |
| [AI_HANDOFF.md](AI_HANDOFF.md) | 跨 AI 可读的项目快照、业务红线、已知问题 |

## 功能概览

- **训练与日历**：月历查看每日训练/容量/计划/有氧/休息日标记；按组记录重量、次数、组类型（正式/热身/递减）、完成状态、备注与 RPE；当天动作可拖拽排序与左滑删除；计划条目与实际记录可合并显示、替换与同步。
- **计时**：训练计时会话（开始/暂停/完成/放弃回滚）与组间休息倒计时（前台服务、通知、可选悬浮窗胶囊）。
- **动作库**：内置 1324 个预置动作与中文别名/训记标准名；10 类标准肌肉分类 + “自定义”筛选；自定义动作的新增、编辑、删除与本地图片/GIF；统一用于动作库和训练/计划动作选择器。
- **饮食**：早餐/午餐/晚餐/加餐记录；本地《中国食物成分表》自动估算；宏量营养素汇总与曲线（kcal 与 g 分图）。
- **饮水 / 体重 / 有氧**：饮水每日总量、目标与曲线；体重记录/曲线；有氧记录、类型管理与统计，并显示在日历与当天详情。
- **统计**：周/月/季/年/最近/自定义周期；训练容量、次数、时长、完成组、肌群热图、关注动作；饮食/体重/有氧/饮水视图；统计分类可排序与隐藏。
- **AI**：设置页手动配置 OpenAI 兼容接口；仅用户点击发送时才读取上下文并请求；AI 返回计划需预览并明确确认后才同步到计划表。
- **成就**：32 个成就（5 个连续/累计类、1 个体积吨位、9 个表现、8 个习惯、3 个趣味、6 个个人纪录）；5 个本月挑战模板；主页卡片、独立成就墙与轻量 Snackbar 提示。
- **计划与导出**：通用 `.xlsx`/`.csv` 训练计划导入、休息日、历史训练 CSV 导出/备份与导入；训练计划的 AI 调整同步。
- **主题与导航**：日间/夜间/跟随系统主题；单 Activity + 3 个底部 Tab（主页/日历/统计）；二级页支持返回按钮、系统返回与横向滑动返回。

## 技术栈

- Kotlin `2.0.21`，Java 17 target
- Jetpack Compose（BOM `2024.12.01`，Material 3）
- Room `2.7.2` + KSP（数据库 v26）
- Coil `2.7.0`（`coil-compose`、`coil-gif`）
- Android Gradle Plugin `8.7.3`，Gradle Wrapper `8.11.1`
- `compileSdk` / `targetSdk` 35，`minSdk` 26
- JUnit `4.13.2`、`kxml2`（CSV/XLSX 解析测试）
- 单 Activity；无 Hilt、无 Navigation Compose；通过 `GymLogApp` 状态路由与 `GymLogRepositories` 组合仓库

## 环境与构建

要求：JDK 17+、Android SDK（Platform 35 与匹配 Build Tools）、可用 Android SDK 环境变量。

```powershell
# Windows
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
# 也可一起执行
.\gradlew.bat assembleDebug testDebugUnitTest
```

```bash
# macOS / Linux
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

如果本机 Gradle/依赖缓存完整，可加 `--offline --console=plain`。首次构建需要能够访问 Google Maven / Maven Central。

- Debug APK：`app/build/outputs/apk/debug/app-debug.apk`
- 测试报告：`app/build/reports/tests/testDebugUnitTest/index.html`

## 目录结构

```text
app/src/main/java/com/example/gymlog/
├── MainActivity.kt / GymLogApplication.kt
├── data/                 Repository 实现、Room 入口、解析器、媒体、设置门面
│   ├── local/            Entity、DAO、GymLogDatabase、GymLogMigrations
│   └── plan/             计划/动作名解析与匹配
├── domain/
│   ├── model/            领域模型、枚举、规则数据（成就目录、肌肉分类等）
│   ├── repository/       Repository 接口
│   └── usecase/          统计、校验、成就评估、AI 编解码等 UseCase
├── timer/                倒计时控制器、前台 Service、状态源
└── ui/                   Compose 页面 + ViewModel（home/calendar/exercises/diet/
                          weight/stats/aerobic/ai/achievements/settings/...；
                          饮水 UI 位于 diet 包内）
app/src/main/assets/      预置动作 JSON、中文别名、食物成分 JSON、肌群 SVG 等
app/src/test/             纯 JVM 单元测试
docs/                     数据集许可/NOTICE 与历史设计快照
```

`docs/ARCHITECTURE.md` 是 v9 时期的历史设计记录；当前架构以根目录文档为准。

## 数据与素材来源

- 预置动作库：`hasaneyldrm/exercises-dataset`（MIT；commit `7455efae…`，1324 条），原样保存在 `app/src/main/assets/exercises.json`；应用只读取 `name`、`body_part`、`equipment`、`target` 等核心字段并导入 Room。
- 动作媒体：预置动作的缩略图/GIF 通过 `exercise_media.json` 中的相对路径按需从远程镜像加载，不打包进 APK；媒体版权与许可见 [docs/datasets/exercises-dataset.NOTICE.md](docs/datasets/exercises-dataset.NOTICE.md)。自定义动作图片由用户从系统相册选择并复制到 App 私有目录。
- 中文动作名：中文翻译版数据集别名 + `Foveluy/Xunji-movements` 训记标准名（本地 assets）。
- 本地食物库：`assets/china_food_composition/` 的《中国食物成分表》分类 JSON（来源与处理见其中的 `SOURCE.md`）；应用仅使用四类营养值完整的记录。
- 肌群热图 SVG：`@musclemap/assets`（MIT），许可见 `app/src/main/assets/MuscleMap_LICENSE.txt`。

## 开发约定

- 业务规则、Room Migration、禁止事项与提交流程见 [AGENTS.md](AGENTS.md) 和 [ARCHITECTURE.md](ARCHITECTURE.md)。
- 默认只做**本地 commit**，不要自动 `git push`；只有用户明确要求时才推送。
- 不确定的实现/数据口径在文档中写“待确认”，不要猜测。
