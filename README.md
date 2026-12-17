# gymlog

一个记录健身训练和动作库的 Android 应用，使用 Kotlin、Jetpack Compose 与 Room 构建。

## 当前进度

- 包名：`com.example.gymlog`
- 底部导航：**日历**、**动作库**、**统计**、**设置** 四个 Tab
- **日历**（默认首页）：
  - 7 列月历网格，显示当前年月，可左右切换月份
  - 有记录的日期格底部显示当日**正式容量**（只算默认组，重量 × 次数）
  - 点击日期：顶部显示可编辑的当天标题、正式容量、动作数、总组数（完成/计划）及正式/热身/递减分类
  - 动作以卡片展示，默认收起；展开后显示每组：组标记（默认序号 / 热 / 减）、重量输入框、次数输入框、对号完成按钮、更多菜单
  - 卡片底部圆点显示每组完成状态（蓝色完成、灰色未完成）；点卡片展开/收起
  - 点「加动作」从本地动作库搜索选择，加入后默认生成 3 组空行（0kg × 0 次）
  - 展开后「添加一组」复制上一组重量和次数；支持批量填充、删除单组、清空动作组数据、编辑备注（带确认）
  - 打勾完成某组后自动进入休息倒计时；取消打勾不启动倒计时
- **组间休息倒计时**：
  - 倒计时界面：圆形进度环、大号剩余 mm:ss、当前设定秒数、-10s / +10s / 完成、震动开关、最小化
  - 默认休息时长（设置默认 180 秒）与结束震动在设置页配置；倒计时中临时 ±10s 同步更新总时长
  - 前台服务 `RestTimerService` 保持计时，通知栏持续显示「休息中 mm:ss」
  - 最小化或 App 退到后台时，如已授予 `SYSTEM_ALERT_WINDOW`，显示可拖动的黑色胶囊悬浮窗；点击胶囊/通知返回 App 倒计时；倒计时结束自动移除并震动
  - 未授权悬浮窗时仅用通知栏，不崩溃
- **统计**：
  - 时间切换：周 / 月 / 季 / 年 / 自定义起止日期，可左右切换上一周期 / 下一周期
  - 汇总：总训练容量（只算默认组）、训练天数、完成组数（done=true 的正式组），以及较上一周期变化百分比
  - Compose Canvas 每日正式容量柱状趋势图，无第三方图表库
  - 动作表现：按正式组计算 Epley 预计 1RM（weight × (1 + reps / 30)）与最大重量
  - 肌群分布：按动作的 target / body_part 汇总正式组（默认组）组数并展示条形分布
- **动作库**：Room 本地存储，首次启动从资产 JSON 预置 1,324 个动作
  - 顶部搜索：匹配动作名、肌群（含中文标签）、器械，支持多关键词
  - 添加自定义动作：名称必填，分类可选
  - 删除动作：带确认提示，删除结果跨重启保留
- **设置**：
  - 默认组间休息时长（秒）、倒计时结束震动开关
  - 「显示在其他应用上层」悬浮窗权限引导入口与当前授权状态
  - **复制 CSV**：把全部训练记录生成 CSV，写入系统剪贴板
  - **导出 CSV 文件**：写入 `cacheDir/exports/`（UTF-8），通过 FileProvider 生成 `content://` URI，再调用系统分享面板
  - CSV 表头：`date,exercise,set_type,weight_kg,reps,done,note`，每行一条组记录，`set_type` 为 `default` / `warmup` / `drop`，`done` 为 `1` 或 `0`
  - 按日期和记录 id 排序，字段按 RFC 4180 规则转义
- **Room 数据库 v5**：`workout_sets` 按组存储（id、date、exerciseId、exerciseName、setType、weightKg、reps、done、orderIndex、note），新增 `day_titles` 当天标题表；迁移链 1→2→3→4→5 保留旧记录，v4→v5 将 `completed` 改名为 `done` 并保留所有组数据
- 技术栈：Kotlin 2.0.21、Jetpack Compose（BOM 2024.12.01）、Room 2.7.2 + KSP、AGP 8.7.3、Gradle 8.11.1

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
│   ├── ExerciseRepository.kt # 资产 JSON 解析与 Room 读写
│   └── local/                # Room 数据库、DAO、实体
├── ui/
│   ├── GymLogApp.kt          # Scaffold + 底部导航
│   ├── calendar/             # 月历、训练记录、动作选择器、ViewModel
│   ├── exercises/            # 动作库页面 + ViewModel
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
`name`、`body_part`、`equipment`、`target` 四个字段，其余说明、图片/GIF 路径等在导入时忽略。

该数据集的数据部分采用 MIT 许可；图片和视频媒体不在本项目使用和分发范围内。
许可与 NOTICE 原文见 `docs/datasets/`。
