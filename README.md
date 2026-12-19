# GymCat

本地优先的 Android 健身记录应用：按组记录训练、查看日历/统计、管理动作库与自定义动作，并覆盖饮食、饮水、体重、有氧、训练计划导入、CSV 导出和手动 AI 分析。

- 包名 / applicationId：`com.example.gymlog`
- 桌面显示名：GymCat（仅用户可见名称；包名与数据库文件名不变）
- 当前版本：`1.0.0`（versionCode `60`）
- 仓库：<https://github.com/sensencs/gymlog>
- 当前验证基线：`assembleDebug` + `testDebugUnitTest` 通过，248 个 JVM 单元测试；详细结论见 [AI_HANDOFF.md](AI_HANDOFF.md)

## 文档导航

| 文档 | 用途 |
|---|---|
| [README.md](README.md) | 项目简介、技术栈、构建命令、APK 路径 |
| [ARCHITECTURE.md](ARCHITECTURE.md) | 分层、目录职责、数据流、工程禁止事项 |
| [DATABASE.md](DATABASE.md) | 当前 DB v26 的全部表/字段/索引、迁移记录、统计口径 |
| [CHANGELOG.md](CHANGELOG.md) | 按日期/版本归纳的重要功能与修复 |
| [AGENTS.md](AGENTS.md) | 后续 AI/开发者的固定工作规则 |
| [AI_HANDOFF.md](AI_HANDOFF.md) | 跨 AI 可读的项目快照、业务红线、已知问题 |
| [OUR_CHAT_SUMMARY.md](OUR_CHAT_SUMMARY.md) | GymCat 需求演进与外部 AI 协作总结 |
| [LICENSE](LICENSE) | 项目源代码 MIT 许可证 |

## 如何用 AI / 新会话继续开发

1. **先读文档**：按 [AI_HANDOFF.md](AI_HANDOFF.md) → [ARCHITECTURE.md](ARCHITECTURE.md) → [DATABASE.md](DATABASE.md) → [AGENTS.md](AGENTS.md) 的顺序了解项目快照、分层与红线；需求背景可读 [OUR_CHAT_SUMMARY.md](OUR_CHAT_SUMMARY.md) 与 [CHANGELOG.md](CHANGELOG.md)。
2. **先看现状**：执行 `git status --short --branch` 与 `git log -10 --oneline`，确认当前版本、DB 版本和是否有未提交改动，再开始任务。
3. **遵守约束**：严格按 [AGENTS.md](AGENTS.md) 工作——先列改动文件与职责，再按数据层/迁移 → 业务层 → UI → 单测推进；不破坏已上线业务规则，不顺手改无关模块，不编造不确定信息（写“待确认”）。
4. **验证与交付**：跑 `assembleDebug` + `testDebugUnitTest`；按要求做真机检查；更新相关文档；默认只做本地 commit，**不要自动 push**，只有用户明确要求时才推送。
5. **交接给下一个 AI**：更新 [AI_HANDOFF.md](AI_HANDOFF.md) 的版本/功能现状/已知问题（必要时更新 CHANGELOG、DATABASE、ARCHITECTURE），保证新会话不依赖聊天记录也能继续。

## 功能概览

- **主页**：6 个可排序磁贴（今日训练、本月挑战、成就摘要、今日饮食仪表盘、有氧运动、体重）+ 固定底部主页图片区；长按约 420ms 实时跟手拖拽排序（放大/阴影/触感、越过邻居中心 50% 交换、其他项 240ms 平滑让位），顺序只保存 ID、始终全量渲染（缺失项追加末尾不丢项），松手保存到 Room、重启保持；拖拽期间禁用原点击。今日饮食仪表盘含搜食物、蛋白质/碳水/脂肪/饮水四环（已摄入/目标/百分比，未设目标显示 `--`/`0%`）与六个快捷入口（四餐表单、饮水、记体重）。
- **训练与日历**：月历查看每日训练/容量/计划/有氧/休息日标记；按组记录重量、次数、组类型（正式/热身/递减）、完成状态、备注与 RPE；当天动作可拖拽排序与左滑删除；计划条目与实际记录可合并显示、替换与同步。
- **计时**：训练计时会话（开始/暂停/完成/放弃回滚）与组间休息倒计时（前台服务、通知、可选悬浮窗胶囊）。
- **动作库**：内置 1324 个预置动作与中文别名/训记标准名；10 类标准肌肉分类 + “自定义”筛选；自定义动作的新增、编辑、删除与本地图片/GIF；统一用于动作库和训练/计划动作选择器。
- **饮食**：早餐/午餐/晚餐/加餐记录；本地《中国食物成分表》自动估算；宏量营养素汇总与曲线（kcal 与 g 分图）；可编辑每日饮食目标（宏量目标可选，卡路里目标在蛋白/脂肪/碳水三项都设置时按 4/4/9 kcal/g 推导，饮水目标与饮食页共用）。
- **饮水 / 体重 / 有氧**：饮水每日总量、50ml 步进水杯拖动/直接编辑/快捷按钮、目标与曲线；体重记录/曲线；有氧记录、类型管理与统计，并显示在日历与当天详情。
- **统计与图表**：周/月/季/年/最近/自定义周期；训练容量、次数、时长、完成组、肌群热图、关注动作；饮食/体重/有氧/饮水视图；统计顶部分类支持点击切换、长按横向实时拖拽排序（复用同一套拖拽组件）与设置页显隐。所有曲线图（主页体重、统计体重、饮食卡路里、蛋白/脂肪/碳水同图、饮水、有氧趋势）统一支持：双指捏合缩放 X 轴、放大后单指水平平移、默认单指左右滑动或点击的股票式游标选日期（竖向指示线、最近数据点高亮、日期+带单位数值 tooltip；多曲线显示当日各指标并突出高亮系列）、双击或“重置缩放”恢复全范围；缩放/平移后刻度、单位、图例与高亮联动正常，空数据/单点/极窄区间安全；图表仅消费水平滑动，不阻塞页面纵向滚动，不误触切 Tab、二级页右滑返回或磁贴拖拽。
- **AI**：设置页手动配置 OpenAI 兼容接口；仅用户点击发送时才读取上下文并请求；AI 返回计划需预览并明确确认后才同步到计划表。
- **成就**：32 个成就（5 个连续/累计类、1 个体积吨位、9 个表现、8 个习惯、3 个趣味、6 个个人纪录）；5 个本月挑战模板；主页卡片、独立成就墙与轻量 Snackbar 提示。
- **计划与导出**：通用 `.xlsx`/`.csv` 训练计划导入、休息日、历史训练 CSV 导出/备份与导入；训练计划的 AI 调整同步。
- **主题与导航**：日间/夜间/跟随系统主题；单 Activity + 3 个底部 Tab（主页/日历/统计）；二级页支持返回按钮、系统返回与横向滑动返回。
- **作品署名**：预置动作、别名、媒体、食物成分、水杯图标与肌群图等第三方数据/素材来源与许可见下方“第三方数据与素材署名”。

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

- Debug APK：`app/build/outputs/apk/debug/gymcat.apk`（`app/build.gradle.kts` 为 debug 变体设置输出文件名；包名/签名配置不变）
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

## 第三方数据与素材署名

> 项目**源代码**按根目录 [LICENSE](LICENSE) 的 MIT License 发布；第三方数据/媒体不自动适用该 MIT 许可，保留各自条款/待确认项。

| 素材/数据 | 来源与版本 | 许可/说明 |
|---|---|---|
| 预置动作数据（1324 条） | [hasaneyldrm/exercises-dataset](https://github.com/hasaneyldrm/exercises-dataset)（`data/exercises.json`，commit `7455efae41b330c265e7cd4b78dfa848e7ce5ebd`） | 数据部分 MIT；保存在 `assets/exercises.json`；完整许可见 [docs/datasets](docs/datasets/README.md) |
| 动作中文翻译名 | [中文翻译版 exercises-dataset](https://gitee.com/will-eventually-become-a-cat/exercises-dataset)（历史 README 记录 commit `9345ecb…`，完整 hash 待确认） | 本地 `assets/exercise_zh.json`；上游许可/翻译授权**待确认**，公开再分发前请复核 |
| 训记标准中文名 | [Foveluy/Xunji-movements](https://github.com/Foveluy/Xunji-movements)（commit `61064231da4bf9fcb37d2e23b29737271c0ab921`） | 本地 `assets/xunji_movements_zh.txt`、`xunji_alias_map.json`；上游许可**待确认** |
| 预置动作媒体（缩略图/GIF） | Gym visual — <https://gymvisual.com/>（经 hasaneyldrm/exercises-dataset 的 `exercise_media.json` 路径引用） | 版权归 Gym visual；不打包在 APK 内，运行时按需远程加载；具体条款见 [NOTICE](docs/datasets/exercises-dataset.NOTICE.md)；公开再分发前请复核授权 |
| 饮水水杯轮廓 | Atlas Icons — <https://proicons.com/icons/88765/water-glass/> | MIT；源 SVG 转为 `res/drawable/ic_water_glass.xml`；动态水位/波纹由 Compose Canvas 绘制（`WaterGlassCup.kt`） |
| 肌群热图 SVG | [MuscleMap / @musclemap/assets](https://www.npmjs.com/package/@musclemap/assets) `1.1.0`（MuscleMap contributors） | MIT，Copyright (c) 2026 Jsplice / MuscleMap contributors；许可见 `assets/MuscleMap_LICENSE.txt` |
| 本地食物成分数据 | [Sanotsu/china-food-composition-data](https://github.com/Sanotsu/china-food-composition-data)（commit `d15675c27582748307023b7ee7aca2a63fc52756`） | `assets/china_food_composition/`，处理规则见其 `SOURCE.md`；上游许可/再分发授权**待确认** |
| 应用图标 / 主页默认猫咪图 | 项目内资源（历史开发上传素材） | 具体原作者/授权信息**待确认**；对外商用或二次分发前请核实 |

第三方开源库（Jetpack Compose、Room、Coil 等）按各自许可证使用，版本见 `gradle/libs.versions.toml` 与 `app/build.gradle.kts`。

## 开发约定

- 业务规则、Room Migration、禁止事项与提交流程见 [AGENTS.md](AGENTS.md) 和 [ARCHITECTURE.md](ARCHITECTURE.md)。
- 默认只做**本地 commit**，不要自动 `git push`；只有用户明确要求时才推送。
- 不确定的实现/数据口径在文档中写“待确认”，不要猜测。
- 源码许可见 [LICENSE](LICENSE)；提交第三方素材前请确认来源与授权并在 README/`docs/` 更新署名。
