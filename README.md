# gymlog

一个记录健身训练和动作库的 Android 应用，使用 Kotlin、Jetpack Compose 与 Room 构建。

## 当前进度

- 包名：`com.example.gymlog`
- 底部导航：**日历**、**动作库**、**设置** 三个 Tab
- **日历**（默认首页）：
  - 7 列月历网格，显示当前年月，可左右切换月份
  - 有记录的日期格底部显示当日总容量（组数 × 重量 × 次数）
  - 点击日期高亮选中，下方列出当天每条训练记录：动作名、组数、重量、次数、单条容量、备注
  - 点右下角 +，从本地动作库搜索选择动作，填写组数/重量(kg)/次数/备注后保存
  - 删除记录带确认；日历容量与列表随 Room 数据流实时刷新
- **动作库**：Room 本地存储，首次启动从资产 JSON 预置 1,324 个动作
  - 顶部搜索：匹配动作名、肌群（含中文标签）、器械，支持多关键词
  - 添加自定义动作：名称必填，分类可选
  - 删除动作：带确认提示，删除结果跨重启保留
- **设置**：
  - **复制 CSV**：把全部训练记录生成 CSV，写入系统剪贴板
  - **导出 CSV 文件**：写入 `cacheDir/exports/`（UTF-8），通过 FileProvider 生成 `content://` URI，再调用系统分享面板
  - CSV 表头：`date,exercise,sets,weight_kg,reps,note`，按日期和记录 id 排序，字段按 RFC 4180 规则转义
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
│   ├── settings/             # 设置页 + CSV 导出 ViewModel
│   └── theme/                # Compose 主题
```

## 动作库数据

预置数据来自开源项目 [hasaneyldrm/exercises-dataset](https://github.com/hasaneyldrm/exercises-dataset)
的 `data/exercises.json`（主分支 commit `7455efae41b330c265e7cd4b78dfa848e7ce5ebd`，2026-12-17 下载），
原样保存在 `app/src/main/assets/exercises.json`。应用只读取其中的
`name`、`body_part`、`equipment`、`target` 四个字段，其余说明、图片/GIF 路径等在导入时忽略。

该数据集的数据部分采用 MIT 许可；图片和视频媒体不在本项目使用和分发范围内。
许可与 NOTICE 原文见 `docs/datasets/`。
