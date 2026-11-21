# Gallery Android

Gallery 的 Android 客户端：**照片留在你自己的文件夹里，软件只是它的一个视图。**

桌面版是 macOS 上的 Python + PySide6 应用（`../Gallery`）。Android 版不追求功能对齐，
而是把「在手机上翻自己的照片库」这件事做好：本地优先、只读优先、没有网络权限。

- 库仍然是一个普通文件夹；照片与视频不被接管。
- 手机端只读优先；写操作只有**用户确认后的删除、重命名、复制/移动到相册**；编辑交给系统 / 厂商的照片编辑器。收藏是本地标记，不改文件。
- 与桌面端共享 `.gallery/config.toml`；移动端自己的状态写 `.gallery/config-mobile.toml`。
- 不做文件夹层级浏览：文件夹只是分组方式之一。
- 底部导航与各页动作按钮可配置（参考 Aves 的做法）。
- 通过 GitHub Releases 分发 APK。

## 状态

**M1–M3 主体 + M5 单张/批量删除已跑通。** 当前仓库有一个可构建、可安装的 Compose 应用：

- 底部导航：可放桌面端任意分组（所有/日期/文件夹/相机/镜头/格式/地点/地区/事件）+ 日历，最多 5 个
- 照片页顶栏：☰ 抽屉、库名；默认固定按钮＝搜索、全选、外部应用打开（预留）、⋮
- 选中照片：固定按钮＝分享、移动到相册、删除、⋮
- 选中分组：固定按钮＝编辑事件、设置事件封面（纯图标）、⋮
- ⋮ 第一项固定为「分组 / 分区」切换；其余是桌面右键菜单里的排序、网格列数、重新扫描、记录为事件等
- 抽屉（仅 ☰ 打开，跟手拖动）：浏览（所有媒体/最近添加/图像/视频/收藏/搜索；相册/地点/地区/事件走底部导航）、整理（新增/编辑事件）、显示（分组/分区、排序、网格列数、清除筛选、重扫）、库（换文件夹、清索引）；Material3 标准抽屉手势：拖过 50% 或快速左划（400 dp/s）收起，否则回弹
- 事件：本地事件表，分旅行/演出/影片/游戏四类；公共字段（名称、起止日期、备注、封面）+ 各类独有字段；照片可记录到事件；按事件分组；文件夹分组也能一键建成同名事件；从选中照片新建时预填起止日期和共同地点
- 大图向上滑（或点 ⓘ）打开信息页：标题、日期、分辨率、大小、URI、路径、所有者、格式/日期 chip
- 信息页地点卡：离线城市库显示城市/省/国家 + 十进制度分秒坐标；「在地图中打开」只打开已安装的已知地图 App（高德/百度/腾讯/Google），不使用裸 `geo:`，避免被 Aves 等注册了 `geo:` 的相册接管
- 照片页：SAF 选库、Room 持久索引、缩略图、按名称/日期/大小/相机/镜头/格式/地点排序、按日期/文件夹/相机/镜头/格式/地点/事件分组
- 导航层级栈：照片页保存完整层级快照；分组卡片/日历某天/文件夹下钻时压栈，返回或清除筛选时恢复父层（分区照片 → 分组卡片 → 照片页）
- 未知分组（未知相机/镜头/地点/地区/格式/未分组事件）固定排在最后
- 日历只有周 / 月两种显示模式（没有年视图）；点某天会压入日历层级，清除日期标签或返回都回到日历，并保持日历 tab 高亮
- 名称排序：中文按拼音（TinyPinyin 写入 `namePinyin`），非中文原样保留
- 快速滚动：右侧拖动条，拖动时显示当前月份气泡
- EXIF：读取拍摄时间、相机、镜头、GPS/离线城市、宽高；日历/排序/搜索用拍摄时间，缺失时退回文件修改时间
  - Android 10+ 读取 GPS 需要 `ACCESS_MEDIA_LOCATION`，否则系统会把 EXIF 位置脱敏成 0；首次扫描会请求
  - 自有 JPEG GPS 解析器（`GpsExif`），不依赖 `ExifInterface.latLong`；离线城市库在 `assets/places.tsv`
- 持久化：重启后直接显示上次扫描；超过 5 分钟自动重扫，扫描时增量同步（更新/插入/删除）
- 两阶段扫描：先用结构扫描出网格，再分批补 EXIF / GPS 地点 / 视频时长，界面立即可用；刷新前先用本地库补回拍摄时间，补全结果一次性发布，排序加相对路径兜底，照片顺序不会跳变
- 扫描加速：库在 primary 存储且已授予媒体权限时，结构扫描走 MediaStore（1 万文件约 1 秒）；否则退回 SAF
- 扫描期间启动前台服务 + 通知；首次扫描会请求通知权限
- 缩略图加载失败显示占位图；超大图（>20MP 或 >15MB）用 SubsamplingScaleImageView 打开
- 长按多选：批量分享、批量删除；能映射到 MediaStore 时优先移到系统回收站
- 扁平「文件夹」页：点文件夹只加筛选，不进入下一层
- 日历：周视图（7 天 × 24 小时格子）+ 月视图，两种显示模式；左右滑切换上下周/月；点日期回到照片页筛选
- 搜索：设置里选全库 / 当前层；搜索页按库中实际取值生成收藏/图像/视频/日期/格式/相机/镜头/相册/地区/地点/事件/元数据 chips，点选即筛；输入框不显示提示词，默认按文件名，`#字段 值` 仍可用；250ms 防抖 + FTS 前置匹配 + 最近搜索
- 大图：顶部信息条（`序号/总数 文件名` + 时间/尺寸）；底部按钮：编辑、重命名、收藏、分享、删除、更多（复制/移动到相册）；左右翻页、双击/双指缩放、下拉关闭、上滑信息页
- 信息页：同一窗口内的底部面板，跟手拖动；拖动超过 56dp 或速度超过 125dp/s 收起，否则回弹；无遮罩、不变暗
- 网格页支持双指捏合调整缩略图大小（2–6 列，实时生效并持久化），与设置里的网格列数共用同一配置
- 视频：Media3 自动播放，画面按比例贴底；底部只有连续更新的进度条（左当前/右总时长、圆形滑块）和最右侧播放/暂停；播放结束后再点播放从头开始；网格角标显示时长；解码失败时显示原因和「用其他应用打开」
- 兼容性：`targetSdk = 36`（`compileSdk` 仍是 37.2）。API 37 预览版的 MediaCodec 在当前模拟器上会让 ExoPlayer 报 `queueCSDInputBuffer error 14`，降到 36 后 H.264/HEVC 均正常
- 多选：长按进入、全选、返回键退出；批量分享/删除
- 刷新：照片页下拉刷新（增量重扫）；设置里也可手动重扫
- 操作：分享、`ACTION_EDIT` 调起系统编辑器、单张/批量删除；确认文案区分系统回收站与永久删除，并写 `.gallery/journal/android/`
- 权限：扫描/首次删除会请求媒体读取权限（含 `ACCESS_MEDIA_LOCATION`），用于 MediaStore 快速扫描、系统回收站与 GPS；拒绝时退回 SAF、永久删除、无位置
- 地图：应用本身仍不申请 `INTERNET`。Aves 的 Play 版内嵌 Google Maps（API key + 联网），F-Droid 版用 OSM 瓦片（也联网）；这里改为离线城市 + 外部地图 App，不改变“不联网”的边界；Android 11+ 需在 `AndroidManifest.xml` 的 `<queries>` 里声明地图包名
- 设置：库管理、网格列数、底部导航（最多 5 项，长按右侧六点手柄拖动排序）、照片页排序/分组按钮、大图按钮开关
- 配置：只读 `.gallery/config.toml`；读写 `.gallery/config-mobile.toml`；上次库/导航存 DataStore；不申请 `INTERNET`
- 上次打开的库保存在 DataStore；`config.toml` 只读，应用不申请 `INTERNET`

已在 API 37.0 arm64 模拟器上验证：安装、启动、切 tab、SAF 选库、配置读取、
扫描与缩略图、Room 重启恢复、EXIF 拍摄时间、文件夹筛选、日历、搜索、全屏翻页、
缩放、放映、视频播放、单张删除、批量选择与批量删除。

预览 v1 的预设功能已经全部落地。后续可做的优化：搜索多字段权重、周视图时间轴、
大库扫描吞吐等。

已知性能/验证项：

- 10,000 个文件的结构扫描：MediaStore 快速路径 **0.9 秒**；没有媒体权限时的 SAF 回退约 **92 秒**。
- OneSync 目录与隐藏 `.gallery` 的可见性需要在装了 OneSync 的真机上验证；模拟器没有 OneSync。

## 文档

| 文档 | 内容 |
|---|---|
| [00-设计与技术方案](docs/00-设计与技术方案.md) | 总纲：目标、边界、技术栈、存储、索引、写操作 |
| [01-数据契约](docs/01-数据契约.md) | `.gallery/` 的共享规则、`config-mobile.toml` schema、单写者原则 |
| [02-交互设计](docs/02-交互设计.md) | 可配置导航、页面、手势、删除与编辑流程 |
| [03-开发路线图](docs/03-开发路线图.md) | 阶段、任务、验收标准、风险验证 |
| [04-Android 开发流程](docs/04-Android开发流程.md) | 环境、构建、调试、签名、GitHub Release |
| [05-设计参考 Aves](docs/05-设计参考-Aves.md) | 可配置导航的参考与取舍 |
| [07-发布与签名](docs/07-发布与签名.md) | keystore、签名、GitHub Actions、Release APK |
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

Release 签名包：

```bash
./gradlew assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk
```

签名材料与 GitHub Actions 的配置见
[docs/07-发布与签名.md](docs/07-发布与签名.md)。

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
