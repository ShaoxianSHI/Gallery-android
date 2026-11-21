# 0002：用 SAF 树 URI + 应用私有 Room 索引

- 状态：接受
- 日期：2026-11-20

## 背景

Android 10+ 是 scoped storage。产品要求“库是一个普通文件夹”，还要读 `.gallery/`。
可选：SAF、MediaStore、`MANAGE_EXTERNAL_STORAGE`。

## 决策

用 `ACTION_OPEN_DOCUMENT_TREE` 选库根，持久化读写权限；用 `DocumentsContract` 批量遍历；
索引存应用私有 Room，不读桌面 `index.db`。

## 理由

- SAF 是唯一同时满足“任意文件夹 + `.gallery` 可读”的合规方案。
- MediaStore 只有系统媒体库，读不到 `.gallery`，也丢失“文件夹即库”的语义。
- `MANAGE_EXTERNAL_STORAGE` 权限过大，商店限制，系统升级后也容易出问题。
- 桌面 `index.db` 是缓存且 schema 会变；跨端读取只会增加耦合。

## 后续调整（2026-11-22）

`index.db` 仍然不当作 Android 的索引；只在用户显式同步桌面库时**只读补缺**相机/镜头/地点/拍摄时间，不覆盖 Android 自己读到的 EXIF，也不写回。

## 后果

- SAF 遍历/读文件比直接文件路径慢；必须两阶段扫描、批量 cursor、可取消。
- document ID 是 provider 私有的，必须存 `rel_path ↔ document_id` 映射，不能拼路径。
- 缩略图放应用 `cacheDir`，索引放 `filesDir`。
- 需要真机验证 `.gallery` 点目录是否可见；不可见就要改配置共享方案。
