# Gallery Android

Gallery 的 Android 客户端：**照片留在你自己的文件夹里，软件只是它的一个视图。**

桌面版是 macOS 上的 Python + PySide6 应用（`../Gallery`）。Android 版不追求功能对齐，
而是把「在手机上翻自己的照片库」这件事做好：本地优先、只读优先、没有网络权限。

- 库仍然是一个普通文件夹；照片与视频不被接管。
- 手机端只读；应用自己唯一的写操作是**用户确认过的删除**，编辑交给系统 / 厂商的照片编辑器。
- 与桌面端共享 `.gallery/config.toml`；移动端自己的状态写 `.gallery/config-mobile.toml`。
- 不做文件夹层级浏览：文件夹只是分组方式之一。
- 底部导航与各页动作按钮可配置（参考 Aves 的做法）。
- 通过 GitHub Releases 分发 APK。

## 状态

**M1 骨架 + M2 SAF 探针已跑通。** 当前仓库有一个可构建、可安装的 Compose 应用：

- 底部 4 个 tab：照片 / 文件夹 / 日历 / 搜索
- Material 3 主题、深浅色、动态取色
- `./gradlew assembleDebug` 已产出 APK
- 照片页可以选一个 SAF 文件夹，只读探测 `.gallery/` 与 `config.toml`，
  并在界面上显示 `recursive`、`thumbnail_max_edge`、`album_covers`、`movie_site`
- 可以扫描库里的图片/视频并用 Coil 显示缩略图；上次打开的库保存在 DataStore
- 扁平「文件夹」页：点文件夹只加筛选，不进入下一层
- 全屏大图：左右翻页、文件名、系统分享

已在 API 37.0 arm64 模拟器上验证安装、启动、切 tab、SAF 选库、配置读取、
2 张照片扫描与缩略图、文件夹筛选、全屏翻页、强杀后自动恢复上次的库。
还没有接 Room 索引、增量扫描、缩放、视频播放、删除与编辑；这些继续做。

## 文档

| 文档 | 内容 |
|---|---|
| [00-设计与技术方案](docs/00-设计与技术方案.md) | 总纲：目标、边界、技术栈、存储、索引、写操作 |
| [01-数据契约](docs/01-数据契约.md) | `.gallery/` 的共享规则、`config-mobile.toml` schema、单写者原则 |
| [02-交互设计](docs/02-交互设计.md) | 可配置导航、页面、手势、删除与编辑流程 |
| [03-开发路线图](docs/03-开发路线图.md) | 阶段、任务、验收标准、风险验证 |
| [04-Android 开发流程](docs/04-Android开发流程.md) | 环境、构建、调试、签名、GitHub Release |
| [05-设计参考 Aves](docs/05-设计参考-Aves.md) | 可配置导航的参考与取舍 |
| [ADR](docs/adr/README.md) | 少量关键决策记录 |

## 技术栈

- Kotlin + Jetpack Compose + Material 3
- AGP 9.5.1 / Gradle 9.9.2 / Kotlin 2.2.10
- compileSdk 37.2、targetSdk 37、minSdk 26
- SAF（`ACTION_OPEN_DOCUMENT_TREE`）作为库入口（M2）
- Room 本地索引，Coil 缩略图，Media3 视频（M2+）
- Hilt、Coroutines/Flow、WorkManager（按需接入）

## 构建

需要 JDK 21 与 Android SDK（Platform 37.2、Build-Tools 37.0.0、Platform-Tools）。
本机 JDK 在 `~/tools/jdk21/Contents/Home`；已经在 `~/.gradle/gradle.properties`
里设置 `org.gradle.java.home`，所以直接跑即可：

```bash
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

装到真机：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Android Studio 不是构建必需；需要写代码/调试时再装。模拟器也不是必需，
用真机 `adb` 更接近实际。具体流程见
[docs/04-Android开发流程.md](docs/04-Android开发流程.md)。

## 与桌面版的关系

两边的代码不共享。共享的是 `.gallery/` 的**数据契约**：

- `config.toml`：桌面独占写，Android 只读。
- `config-mobile.toml`：Android 独占写，桌面忽略。
- `index.db`：各自私有，互不读取。
- `events.db`：桌面独占写；Android 最多读只读快照（后续版本）。

详细规则见 [docs/01-数据契约.md](docs/01-数据契约.md)。

## 许可

[MIT](LICENSE)。桌面版同许可。
