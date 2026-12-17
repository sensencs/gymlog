# gymlog

一个记录健身训练和动作库的 Android 应用，使用 Kotlin、Jetpack Compose 与 Room 构建。

## 当前进度

第一步只搭建可编译运行的项目空壳：

- 包名：`com.example.gymlog`
- 底部导航：**日历**、**动作库** 两个 Tab（设置后续再加）
- Room / KSP 已经接入，但还没有业务数据和页面功能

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
├── ui/
│   ├── GymLogApp.kt          # Scaffold + 底部导航
│   ├── components/           # 通用占位组件
│   ├── calendar/             # 日历页
│   ├── exercises/            # 动作库页
│   └── theme/                # Compose 主题
└── data/local/               # Room 数据库骨架
```
