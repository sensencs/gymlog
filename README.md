# gymlog

一个记录健身训练和动作库的 Android 应用，使用 Kotlin、Jetpack Compose 与 Room 构建。

## 当前进度

- 包名：`com.example.gymlog`
- 版本：`0.2.0`（versionCode 2），launcher 图标为上传的猫咪举铁图（含 mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi 各密度 PNG 与自适应图标）
- 底部导航：**主页**、**日历**、**动作库**、**统计**、**设置** 五个 Tab
- **主页**（默认首页）：
  - 顶部横版「今日训练项目」卡片：显示今天动作名称、动作数、已完成/总组数、正式容量；点击进入今天训练详情页
  - 今天没有记录时卡片显示「今日暂无训练」，并有「开始今日训练」按钮：一键进入今日详情并自动打开添加动作选择器
  - 今日详情页复用 CalendarScreen 的当天动作卡片、按组录入、齿轮/三点菜单、打勾休息倒计时逻辑，只隐藏月份日历网格并带返回按钮
  - 下半部分图片展示区默认显示上传的猫咪举铁图；「更换图片」调用系统 Photo Picker，选中的图片复制到 `filesDir/home_media/`，路径保存到 SharedPreferences，重启后保留，不申请存储权限
- **日历**：
  - 7 列月历网格，显示当前年月，可左右切换月份
  - 有记录的日期格底部显示当日**正式容量**（只算默认组，重量 × 次数）
  - 点击日期：顶部显示可编辑的当天标题、正式容量、动作数、总组数（完成/计划）及正式/热身/递减分类
  - 动作以卡片展示，默认收起；展开后显示每组：组标记（默认序号 / 热 / 减）、重量输入框、次数输入框、对号完成按钮、三点菜单
  - 卡片底部圆点显示每组完成状态（蓝色完成、灰色未完成）；点卡片展开/收起
  - 点「加动作」从本地动作库搜索选择，加入后默认生成 3 组空行（0kg × 0 次）
  - 动作卡片右侧齿轮菜单：动作详情（动作库肌群/器械/目标肌群 + 历史总组数/最大重量/预估 1RM）、设置该动作专属组间休息、设置记录类型（重量+次数 / 仅次数 / 自重次数）、上移/下移排序、替换动作（保留全部已填组数据）、批量填充、删除动作
  - 每组右侧三点菜单：手动开始休息计时（优先用该动作专属休息秒数）、复制本组、设为热身组、设为递减组、输入组备注、设置 RPE（0-10，可空）、删除本组（只删当前组，删除后重排剩余组 orderIndex 并立即刷新容量）
  - 展开后「添加一组」复制上一组重量和次数；组备注与 RPE 在组行下方展示；热身/递减组不计入正式容量
  - 打勾完成某组后自动进入休息倒计时；取消打勾不启动倒计时
  - 动作专属休息秒数、记录类型和当天卡片排序保存在 `exercise_day_settings`；旧记录升级后默认使用全局休息、重量+次数模式和原顺序
- **组间休息倒计时**：
  - 打勾后不跳全屏，而是在当前训练页上方显示居中浮层卡片（背景变暗、训练内容仍可见）
  - 卡片包含圆形进度环、大号剩余 mm:ss、当前设定秒数、-10s / +10s / 完成、左上角「手机震动」快捷开关、右上角「最小化」按钮
  - 点击倒计时时间或下方设定秒数打开时间选择器，可分别设置分钟和秒并立即重置当前倒计时
  - 卡片底部提供独立的「铃声提醒」「震动提醒」开关；设置页同样可配置（默认均开启，铃声为系统默认提示音）
  - 默认休息时长（设置默认 180 秒）在设置页配置；倒计时中临时 ±10s 同步更新总时长
  - 前台服务 `RestTimerService` 保持计时，通知栏持续显示「休息中 mm:ss」
  - 最小化或 App 退到后台时，如已授予 `SYSTEM_ALERT_WINDOW`，显示可拖动的黑色胶囊悬浮窗；点击胶囊/通知返回 App 倒计时卡片；倒计时结束自动移除并按开关响铃/震动
  - 未授权悬浮窗时仅用通知栏，不崩溃
- **统计**：
  - 时间切换：周 / 月 / 季 / 年 / 自定义起止日期，可左右切换上一周期 / 下一周期
  - 汇总：总训练容量（只算默认组）、训练天数、完成组数（done=true 的正式组），以及较上一周期变化百分比
  - Compose Canvas 每日正式容量柱状趋势图，无第三方图表库
  - 动作表现：按正式组计算 Epley 预计 1RM（weight × (1 + reps / 30)）与最大重量
  - 肌群分布：按动作的 target / body_part 汇总正式组（默认组）组数并展示条形分布
- **动作库**：Room 本地存储，首次启动从资产 JSON 预置 1,324 个动作
  - 顶部搜索：匹配动作名、肌群（含中文标签）、器械，支持多关键词
  - 动作库与日历的动作选择列表中，每个动作左侧显示来自数据集的静态缩略图，右侧有「看动图」小按钮
  - 点击缩略图或「看动图」才弹出 GIF 预览（Coil + coil-gif，循环播放、带关闭按钮）；列表不自动播放 GIF
  - GIF/静态图使用数据集媒体地址（GitHub raw 优先、jsDelivr 镜像备用），由 Coil 做内存与磁盘缓存，第二次可快速打开；加载失败或无媒体时显示静态占位图并提示「暂无动图」，不崩溃
  - 添加自定义动作：名称必填，分类可选
  - 删除动作：带确认提示，删除结果跨重启保留
- **设置**：
  - 默认组间休息时长（秒）、倒计时结束「铃声提醒」和「震动提醒」开关
  - 「显示在其他应用上层」悬浮窗权限引导入口与当前授权状态
  - **复制 CSV**：把全部训练记录生成 CSV，写入系统剪贴板
  - **导出 CSV 文件**：写入 `cacheDir/exports/`（UTF-8），通过 FileProvider 生成 `content://` URI，再调用系统分享面板
  - CSV 表头：`date,exercise,set_type,weight_kg,reps,done,rpe,note`，每行一条组记录，`set_type` 为 `default` / `warmup` / `drop`，`done` 为 `1` 或 `0`，`rpe` 为空或数字
  - 按日期和记录 id 排序，字段按 RFC 4180 规则转义
- **Room 数据库 v6**：`workout_sets` 按组存储（id、date、exerciseId、exerciseName、setType、weightKg、reps、done、orderIndex、note、rpe），新增 `day_titles` 和 `exercise_day_settings`（date、exerciseId、restSeconds、recordType、orderIndex，联合主键 date+exerciseId）；迁移链 1→2→3→4→5→6 保留旧记录，v5→v6 为旧组追加空 rpe 并为已有动作日数据补齐设置行
- 技术栈：Kotlin 2.0.21、Jetpack Compose（BOM 2024.12.01）、Room 2.7.2 + KSP、Coil 2.7.0（coil-compose + coil-gif）、AGP 8.7.3、Gradle 8.11.1

## 环境

- JDK 17+
- Android SDK：`compileSdk 35`，最低支持 Android 8.0（API 26）
- Gradle Wrapper（见 `gradle/wrapper/gradle-wrapper.properties`）

在 Android Studio 中打开项目，或配置好 `ANDROID_HOME` / `JAVA_HOME` 后执行：

```powershell
.\gradlew.bat assembleDebug
```

APK 输出位置：`app/build/outputs/apk/debug/app-debug.apk`

## 目录结构

```text
app/src/main/java/com/example/gymlog/
├── MainActivity.kt
├── data/
│   ├── ExerciseLabels.kt     # 英文分类 -> 中文展示标签
│   ├── ExerciseMediaRepository.kt # 数据集图片/GIF 地址映射
│   ├── ExerciseRepository.kt # 资产 JSON 解析与 Room 读写
│   ├── HomeImageStore.kt      # 图库选图复制到私有目录
│   └── local/                # Room 数据库、DAO、实体
├── ui/
│   ├── GymLogApp.kt          # Scaffold + 底部导航
│   ├── home/                 # 主页、今日训练卡片、今日训练详情
│   ├── calendar/             # 月历、训练记录、动作选择器、ViewModel
│   ├── exercises/            # 动作库页面 + ViewModel
│   ├── components/           # 搜索列表缩略图与 GIF 预览弹窗
│   ├── stats/                # 统计页、时间段计算、Canvas 图表
│   ├── settings/             # 设置页 + CSV 导出 ViewModel
│   ├── timer/                # 倒计时界面
│   └── theme/                # Compose 主题
├── timer/                    # RestTimerController / 前台服务 / 状态
```

## 动作库数据

预置数据来自开源项目 [hasaneyldrm/exercises-dataset](https://github.com/hasaneyldrm/exercises-dataset)
的 `data/exercises.json`（主分支 commit `7455efae41b330c265e7cd4b78dfa848e7ce5ebd`，2026-12-17 下载），
原样保存在 `app/src/main/assets/exercises.json`。应用只读取其中的
`name`、`body_part`、`equipment`、`target` 四个字段用于动作库；另从同一数据生成
`app/src/main/assets/exercise_media.json`，保存各动作静态图/GIF 的相对路径，运行时再拼成远程媒体直链。

该数据集的数据部分采用 MIT 许可；图片和视频媒体仅以远程直链形式按需加载预览，不打包进 APK。
许可与 NOTICE 原文见 `docs/datasets/`。
