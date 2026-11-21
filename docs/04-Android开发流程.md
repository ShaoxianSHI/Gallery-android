# Android 开发流程

> 面向不熟悉 Android 工具链的人。假设你会 Python，但没做过 Android。  
> 这份文档只讲“怎么把一个 Kotlin + Compose 应用跑起来、调试、签名、发 APK”，
> 不讲 Kotlin 语法本身。

---

## 1. 需要装什么

### 构建必需

1. **JDK 21**：`~/tools/jdk21/Contents/Home`（本机已装）。
2. **Android SDK**（API 37.2 目前是预览渠道）：
   - `platforms;android-37.2`
   - `build-tools;37.0.0`
   - 安装要加 canary 渠道：`sdkmanager --channel=3 --install ...`；CI 也是这么装的
   - `platform-tools`（含 `adb`）
   - `cmdline-tools`（`sdkmanager` / `avdmanager`）
3. **Gradle**：用仓库里的 `./gradlew`，不需要单独装；当前 wrapper 是 9.9.2。

### 可选（写代码 / 跑模拟器才需要）

1. **Android Studio**（最新稳定版）
   - 编辑器、Compose 预览、断点调试、Layout Inspector、模拟器管理界面。
   - 不参与命令行构建；没有它也能 `./gradlew assembleDebug`。
2. **Emulator + 系统镜像**
   - 没有真机时用来运行/截图/测试。
   - 本机计划用 `emulator` + `system-images;android-37.0;google_apis;arm64-v8a`。

### 可选命令

```bash
# 只想要命令行 adb
brew install android-platform-tools

# 查看已装 SDK
sdkmanager --list
```

### 本机现状

- JDK 21：`~/tools/jdk21/Contents/Home`
- Android Studio：`/Applications/Android Studio.app`（2026.2.2.9，自带 JBR 25）
- SDK：`~/Library/Android/sdk`
- Emulator + `system-images;android-37.0;google_apis;arm64-v8a`
- 已在 `~/.gradle/gradle.properties` 写入：
  ```properties
  org.gradle.java.home=/Users/shishaoxian/tools/jdk21/Contents/Home
  ```
- Gradle 9.9.2、AGP 9.5.1、Kotlin 2.4.21。
- `./gradlew assembleDebug` 已成功产出 APK。

---

## 2. 新建工程

Android Studio → **New Project** → **Empty Activity**（Compose）：

| 项 | 值 |
|---|---|
| Name | Gallery |
| Package | `io.github.shaoxianshi.gallery` |
| Language | Kotlin |
| Minimum SDK | API 26（Android 8.0） |
| Build configuration language | Kotlin DSL |

生成后目录：

```
Gallery-android/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/io/github/shaoxianshi/gallery/MainActivity.kt
│       └── res/
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

第一次 **Gradle Sync** 会下载依赖，几分钟到十几分钟，正常。

---

## 3. Gradle 里要认识的几个词

```kotlin
android {
    namespace = "io.github.shaoxianshi.gallery"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "io.github.shaoxianshi.gallery"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures { compose = true }
}
```

> AGP 9 自带 Kotlin 编译，不再需要 `org.jetbrains.kotlin.android` 插件；
> Compose 仍需 `org.jetbrains.kotlin.plugin.compose`。`compileSdk` 用
> `release(37) { minorApiLevel = 2 }` 指定 37.2，因为最新 AndroidX 要求至少 37.1。

| 词 | 含义 |
|---|---|
| `namespace` | 代码里的 R 类包名 |
| `applicationId` | 装到手机上的唯一包名；上架后不能改 |
| `compileSdk` | 用哪个 SDK 编译；通常最新 |
| `minSdk` | 最低支持的 Android 版本 |
| `targetSdk` | 行为适配目标；每年要跟 |
| `versionCode` | 整数；每次发版必须加一 |
| `versionName` | 给用户看的版本号 |

依赖统一放 `gradle/libs.versions.toml`，不要在每个模块里散着写版本号。

---

## 4. 模拟器与真机

### 模拟器

1. Device Manager → Create Virtual Device。
2. 选 Pixel 9 / API 37。
3. 启动后可以把照片拖进模拟器窗口，或者：

```bash
adb push ~/Pictures/测试相册 /sdcard/Pictures/测试相册
adb shell mkdir -p /sdcard/Pictures/GalleryTest
```

4. 测试 SAF：打开系统「Files」应用，在 `Pictures` 下建文件夹；Gallery 里用
   `ACTION_OPEN_DOCUMENT_TREE` 选它。

模拟器的局限：

- 不一定能解 HEIC；
- 视频编码器与真机不同；
- SAF provider 只有系统那几个，测不到 OneSync。

### 真机

1. 设置 → 关于手机 → 连点「版本号」7 次。
2. 开发者选项 → USB 调试。
3. 插 USB，手机上确认 RSA 指纹。
4. `adb devices` 能看到设备。
5. Android 11+ 可用「无线调试」：配对码 + `adb pair`。

---

## 5. 构建、安装、看日志

```bash
# 编译 debug
./gradlew assembleDebug

# 安装
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 启动
adb shell am start -n io.github.shaoxianshi.gallery/.MainActivity

# 只看本应用日志
adb logcat --pid=$(adb shell pidof -s io.github.shaoxianshi.gallery)

# 清应用数据（相当于重装后的首次启动）
adb shell pm clear io.github.shaoxianshi.gallery
```

Android Studio 的 **Run** 按钮会完成编译 + 安装 + 启动；日常开发用它。

> **真机提示：`INSTALL_FAILED_TEST_ONLY`**
>
> Android Studio 会带 `-Pandroid.injected.build.api` / `-Pandroid.injected.build.abi`
> 构建 debug APK，AGP 会把这种 APK 标成 `android:testOnly="true"`。正常情况下
> Studio 安装时会自动加 `-t`，但部分国产 ROM（如 ColorOS / Android 17）经 Studio
> 的 abb 安装通道仍会拒绝，弹 `INSTALL_FAILED_TEST_ONLY`。
>
> 本仓库在 `gradle.properties` 里固定了 `android.injected.testOnly=false`，所以
> Studio 的 Run 构建出的 APK 不再是 test-only，可以直接安装。若在别的项目遇到：
>
> ```bash
> adb install -r -t app/build/outputs/apk/debug/app-debug.apk
> ```
>
> 或把 `android.injected.testOnly=false` 加进那个项目的 `gradle.properties`。

### 常用 adb

```bash
adb shell ls /sdcard/Pictures
adb shell run-as io.github.shaoxianshi.gallery ls files
adb exec-out run-as io.github.shaoxianshi.gallery cat files/index/xxx.db > index.db
adb shell dumpsys meminfo io.github.shaoxianshi.gallery
adb shell am force-stop io.github.shaoxianshi.gallery
adb logcat -c          # 清日志
adb logcat -s Gallery  # 按 tag
```

---

## 6. 调试

| 工具 | 用途 |
|---|---|
| Logcat | 崩溃栈、业务日志；按包名/tag 过滤 |
| 断点 | 和 PyCharm 一样，行号点击，Run → Debug |
| Layout Inspector | Compose 树、尺寸、重组次数 |
| Compose Preview | `@Preview` 直接看组件，不用跑模拟器 |
| Profiler | CPU、内存、卡顿 |
| Database Inspector | 直接看 Room 数据库 |
| StrictMode | 主线程磁盘/网络告警（debug 开） |
| LeakCanary | 内存泄漏（可选） |

常见排查顺序：

1. `adb logcat` 看 `FATAL EXCEPTION`。
2. 看是不是 `content://` 权限问题。
3. 看是不是主线程 IO（NetworkOnMainThread / StrictMode）。
4. 看图片是不是 OOM（`OutOfMemoryError` + bitmap 尺寸）。

---

## 7. 测试

```bash
# JVM 单测
./gradlew testDebugUnitTest

# 仪器测试（需要模拟器/真机）
./gradlew connectedDebugAndroidTest

# Lint
./gradlew lintDebug
```

目录：

```
app/src/test/           # JVM，跑得快
app/src/androidTest/    # 需要 Android 环境
```

- 搜索解析、TOML、拼音、日期：`src/test`。
- Room 迁移、SAF 假 provider、Compose UI：`src/androidTest`。
- 截图：Roborazzi（Robolectric，快）或 Paparazzi。
- 性能：单独的 `benchmark` 模块 + Macrobenchmark。

写一个测试用 `DocumentsProvider` 是值得的：可以在模拟器里造一棵假的库树，
不用依赖真实 OneSync/SD 卡。

---

## 8. 签名

### debug

Android Studio 自动生成 `~/.android/debug.keystore`，不用管。

### release

```bash
keytool -genkeypair -v \
  -keystore gallery-release.jks \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -alias gallery
```

`keystore.properties`（**不要提交**）：

```properties
storeFile=/absolute/path/gallery-release.jks
storePassword=...
keyAlias=gallery
keyPassword=...
```

`app/build.gradle.kts`：

```kotlin
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
        }
    }
}
```

```bash
./gradlew assembleRelease   # APK
./gradlew bundleRelease     # AAB（不上 Play 可以不用）
```

**keystore 一定要备份。** 丢了之后，已安装用户无法覆盖升级，只能卸载重装。

---

## 9. GitHub Actions 发 APK

思路：

- push / PR：`lint` + 单测 + `assembleDebug`。
- tag `v*`：`assembleRelease`，签名，创建 GitHub Release，上传 APK + SHA256。

关键点：

- JDK 21；
- 缓存 Gradle；
- 签名材料放 GitHub Secrets（base64 的 keystore + 密码）；
- `versionCode` 与 tag 对应；
- Release 说明写清楚“需要 Android 8.0+”。

用户安装：

- 下载 APK → 允许“安装未知来源” → 安装。
- 或者用 [Obtainium](https://github.com/ImranR98/Obtainium) 订阅 GitHub Releases，自动提示更新。

不上 Play 意味着：

- 不需要 AAB；
- 不需要 Play 的存储政策审核；
- 但仍然建议用 SAF，不要用 `MANAGE_EXTERNAL_STORAGE`——权限太大，也容易在系统升级后出问题。

---

## 10. 常见坑

### 存储与 URI

- **不要用 `file://` 传给别的应用**，会 `FileUriExposedException`；用 `content://` + 授权。
- SAF 的 document ID 是不透明字符串，不要自己拼路径。
- `DocumentFile.listFiles()` 很慢；用 `DocumentsContract` 批量查。
- Android 11+ 不能选存储根、`Download` 根、`Android/data`、`Android/obb`。
- `.gallery` 是点目录，部分 provider 可能不显示；真机先验证。

### 权限

- 用 SAF 不需要 `READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE`。
- 长扫描用前台服务；Android 13+ 要 `POST_NOTIFICATIONS`。
- Android 14+ 前台服务要声明类型（`dataSync`）。
- 查询外部编辑器要在 `<queries>` 里声明，否则 Android 11+ 查不到。

### 后台

- Doze / 省电会杀后台；扫描要能断点续扫。
- 国产 ROM 可能额外限制；设置页给“后台扫描失败”的说明。
- 不要依赖 `ContentObserver` 做 SAF 实时监听；用前台/手动刷新。

### UI

- Android 15 起 targetSdk 35 强制 edge-to-edge；要处理 insets。
- Android 16 的 predictive back；`enableOnBackInvokedCallback`。
- 深色模式不要硬编码颜色；用 Material 主题。
- 大图不要整张解码；用 Subsampling 或按目标尺寸解码。

### 构建

- `sdkmanager --licenses` 接受协议，否则 CI 卡住。
- CI 的 SDK 安装要用 `--channel=3` 才能看到 `android-37.2`。
- Gradle 内存不够：`org.gradle.jvmargs=-Xmx4g`。
- JDK 版本不对：CI 固定 JDK 21；仓库不再提交 `gradle-daemon-jvm.properties`（之前它把 daemon 固定到 25，和 CI 的 21 冲突）。
- R8 混淆后 Room/序列化报错：加 keep 规则。
- 16 KB page size：如果引入 native 库，要按 Android 15+ 的要求对齐。

### 数据

- 不要 `allowBackup=true` 把索引/缩略图备份到云端；它们能重建。
- 删除前一定确认；删除后不要假装能撤销（除非系统回收站）。
- 外部编辑器可能降低分辨率、丢 GPS、另存副本；这不是我们能控制的，文案要说清楚。

---

## 11. 命令速查

```bash
# 环境
adb devices
adb shell getprop ro.build.version.sdk

# 构建
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew lintDebug
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest

# 安装/启动
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n io.github.shaoxianshi.gallery/.MainActivity
adb shell pm clear io.github.shaoxianshi.gallery

# 日志
adb logcat --pid=$(adb shell pidof -s io.github.shaoxianshi.gallery)
adb logcat -c

# 文件
adb push ~/Pictures/测试相册 /sdcard/Pictures/测试相册
adb shell ls /sdcard/Pictures
adb shell run-as io.github.shaoxianshi.gallery ls files

# 签名
keytool -genkeypair -v -keystore gallery-release.jks \
  -keyalg RSA -keysize 4096 -validity 10000 -alias gallery
```

---

## 12. 从 Python 桌面转过来的心理准备

| Python 桌面 | Android |
|---|---|
| `uv run gallery` | `./gradlew installDebug` + 启动 |
| PySide6 控件 | Compose 函数 |
| pytest | JUnit + Compose UI Test |
| Nuitka 打 `.app` | Gradle 打 APK |
| 改完直接跑 | 编译 → 安装 → 启动；首次慢 |
| 日志写文件 | Logcat（也可自己写文件） |
| 不需要设备 | 必须有模拟器/真机 |
| 动态类型 | Kotlin 强类型 + 协程/Flow |
| 没有生命周期 | Activity/Compose 生命周期、配置变更、进程死亡 |

最需要先学的三件事：

1. **Kotlin 协程与 Flow**：所有异步都靠它。
2. **Compose 状态**：`remember` / `StateFlow` / 重组。
3. **Android 生命周期**：`ViewModel`、`SavedStateHandle`、`onResume`、进程死亡。
