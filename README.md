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

**设计阶段。** 当前仓库只有文档，还没有可构建的 Android 工程。
第一版方案见 [docs/00-设计与技术方案.md](docs/00-设计与技术方案.md)。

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

## 计划中的技术栈

- Kotlin + Jetpack Compose + Material 3
- SAF（`ACTION_OPEN_DOCUMENT_TREE`）作为库入口
- Room 本地索引，Coil 缩略图，Media3 视频
- Hilt、Coroutines/Flow、WorkManager
- minSdk 26，targetSdk 跟当年的 Android 稳定版走

## 构建

工程骨架尚未生成。等 Android Studio / Android SDK 就绪后，第一步是生成可构建的
Compose 工程，并把 `./gradlew assembleDebug` 跑通；具体流程见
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
