## 1. 调整页面

- [x] 1.1 经批准并完成前序阶段后，在 `LibraryHomeContent.kt` 和 `LibraryBrowseControls.kt` 缩减顶部堆叠，保留全部模式与操作。
- [x] 1.2 在 `NowPlayingContent.kt` 合并收藏操作组并重排错误恢复按钮；不引入音量行为。
- [x] 1.3 将 `OnboardingScreen.kt` 导航与主要操作移出滚动内容，核对长页、返回/继续/完成和 insets。
- [x] 1.4 让 `SettingsScreen.kt`、`AboutScreens.kt` 共用宽度策略；为 `LibraryAppShell.kt` 桌面投放提示采用 Haus 形状、颜色和排版。

## 2. 验证

- [ ] 2.1 跑 Library、Now Playing、Onboarding、Settings、Shared 针对改动行为的 JVM 用例；实测 360dp 和 1280×800、长 EN/ZH、默认/200% 字体及明暗主题。
- [ ] 2.2 在真实 macOS 窗口验证拖入、移出取消、投放和确认路径；状态与证据记入 `progress.md`。
