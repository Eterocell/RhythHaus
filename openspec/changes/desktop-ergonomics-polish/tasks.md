## 1. 指针、键盘和密度

- [x] 1.1 经批准并完成前序阶段后，为 Haus 按钮和歌曲行接入桌面指针/hover 状态；保留禁用、焦点、触屏及选择语义。
- [ ] 1.2 在实际窗口/Shared 壳层接入 Space、Cmd+F、Cmd+,；覆盖编辑输入、scrubber、弹窗、已消费事件和不可用操作。
- [x] 1.3 在 `LibraryBrowseControls.kt`、`TrackRow`、Settings 复用 `LocalHausDesktopDensity`，不缩减触屏目标。

## 2. 滚动条与验证

- [x] 2.1 从 `LibraryChrome.kt` 迁移 `DrillDownScrollbar` 到 `:core:ui`，保留 `DrillDownViewJvmTest` 面向用户的拖动场景；接入 Library 首页/详情、Search、Playlist Hub/Detail、Settings。
- [x] 2.2 跑 `:core:ui`、`:shared`、`:feature:library:impl`、`:feature:search`、`:feature:playlists:impl`、`:feature:settings` 相关 JVM 测试并编译 `:desktopApp:compileKotlin`；边界变化跑 `architectureCheck`。
- [ ] 2.3 真实 macOS 窗口验收指针、hover、滚动条拖动、焦点和输入隔离；验证紧凑/触屏不回归，并记录证据和未覆盖目标。
