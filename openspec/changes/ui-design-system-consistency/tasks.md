## 1. 控件与排版

- [x] 1.1 完成 P0 中相关行回归并取得设计/计划批准；盘点目标菜单的关闭、焦点、禁用和选中行为，以及改动区域的字号。
- [x] 1.2 在 `:core:ui` 复用或收敛 Haus 菜单/图标控件；迁移 `LibraryBrowseControls.kt`、`LibraryRows.kt`、`SearchScreen.kt` 和 `AppShellHeader.kt` 菜单及相关排版。
- [x] 1.3 迁移 Library 收藏、Search 更多、Playback Queue 播放标记与增删/排序、Playlist Detail 排序/删除的九个字符图标位置；保留语义与触发条件。

## 2. 歌曲行与验证

- [x] 2.1 经 `LibraryRoutes.kt` 给 `SearchResultRow` 接入权威收藏状态、动作及可用时长，覆盖不可操作、未知时长、选择态和长文案。
- [ ] 2.2 跑 Core UI、Library、Search、Now Playing、Playlists、Shared 的相关 JVM 测试；实测 EN/ZH 浅深色菜单键盘/焦点和收藏状态；证据记入 `progress.md`。
