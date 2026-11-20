# 0001：Android 客户端用 Kotlin + Jetpack Compose

- 状态：接受
- 日期：2026-11-20

## 背景

桌面端是 Python + PySide6。Android 端不能复用 PySide6；需要重新选 UI 与语言。
候选：Kotlin + Compose、Flutter、KMP/Compose Multiplatform、Python/Kivy。

## 决策

用 **Kotlin + Jetpack Compose**，只做 Android。

## 理由

- 项目难点在 Android 平台能力，不在 UI 跨平台：SAF 树访问、HEIC/视频解码、系统分享、
  `ACTION_EDIT`、前台服务。Flutter 最终仍要为这些写平台通道。
- 只做 Android，没有 iOS 的复用收益。
- Compose 是当前 Android 的默认 UI 方案，Material 3、无障碍、手势支持成熟。
- 大图与十万张网格的内存/性能，原生更容易调。
- 纯 Kotlin 的 `:core` 模块以后可以迁 KMP，保留退路。

## 后果

- 需要学 Kotlin、协程/Flow、Compose、Gradle。
- 与桌面端没有代码复用；共享的是 `.gallery` 数据契约。
- 不接受“为了复用 Python 而上 Chaquopy/Kivy”的方案：PySide6 在 Android 不可用，
  exiftool 依赖 Perl，媒体性能也不合适。
