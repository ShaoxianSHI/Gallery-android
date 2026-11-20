# 0003：`.gallery` 配置单写者

- 状态：接受
- 日期：2026-11-20

## 背景

桌面端 `config.toml` 里有库级配置和 `[ui]` 设备状态。桌面每次改界面偏好都会整份重写
`config.toml`，未知键会被丢掉。移动端也需要保存自己的界面状态。

## 决策

- `config.toml`：**桌面独占写，Android 只读**。
- `config-mobile.toml`：**Android 独占写，桌面忽略**。
- `index.db` 各自私有；`events.db` 桌面独占写；`journal/` 桌面写，
  Android 只写 `journal/android/`。

## 理由

- TOML 没有事务，也没有可靠的跨设备锁；两个写者必然互相覆盖。
- 桌面端的 `to_toml()` 会丢掉未知键，Android 往 `config.toml` 加键一定丢。
- 单写者让冲突面最小，也让同步工具（OneSync）的冲突可控。
- 独立文件比“字段级合并”简单得多，不需要保留注释的 TOML 编辑器。

## 后果

- Android v1 不能改相册封面、影片网站等共享配置；只能读。
- 想共享新的可写数据，用新的分片文件（如 `config.d/`），不要让两个客户端抢同一份。
- `config-mobile.toml` 必须有 `schema`，未来迁移只改自己的文件。
- Android 绝不写 `config.toml` 的 `[ui]`。
