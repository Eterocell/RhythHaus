# RhythHaus UI 审查整改实施计划

> **交接状态：已授权开始实施。** 执行 agent 先读取[设计](../specs/2026-12-10-ui-audit-remediation-design.md)、对应 OpenSpec 任务和 `docs/superpowers/templates/implementation-brief.md`。P0 走 `systematic-debugging`；P1–P3 按 OpenSpec + Superpowers，每次只接一个变更/任务。实际结果记录于 [progress.md](../../../progress.md)。

**目标：** 修复可证实的 UI 缺陷，统一关键控件，再改善布局与 macOS 操作。**边界：** 共用呈现归 `:core:ui`，业务状态和操作继续从已有 feature/Shared 接口进入，不重写导航、播放或导入。源码锚点以文件和符号为准，历史行号不作契约。

## P0 · 先复现，逐项修复

每项先记录可重现的输入、测量/语义结果或截图；找出实际约束与调用链，建立最小失败回归；仅在证据支持后修改，复跑同一回归。下面的紧凑截图用 **360dp、长中英文、浅色/深色、默认/200% 字体**；宽窗口额外确认没有副作用。

| 任务 | 当前锚点与证据 | 回归及验收 |
|---|---|---|
| P0.1 Search 播放标记 | `:shared` `LibraryRoutes.kt` 把 `LibraryRows.kt` 的 `EqualizerStrip` 作为 Search 行 slot；Canvas 请求 `fillMaxWidth().height(44.dp)`、白色、静态。先量标题剩余宽度、确认活动行与非活动行的主题对比。 | `:feature:search:jvmTest --tests '*SearchScreenJvmTest'`、`:shared:jvmTest --tests '*SearchRouteAdapterJvmTest'`；仅活动行有边界内可辨标记，长标题仍可见，状态改变不串行；若引入动画，停播不继续动且静态标记足以表达状态。 |
| P0.2 歌曲行截断、尾部间距和窄屏 | `:core:ui` `HausSongRow.kt` 的 title/subtitle 与尾部 inset；`:feature:library:impl` `LibraryRows.kt` 的 `TrackRow` 在同一行放菜单、收藏、时长。先区分文本约束、固定操作宽度、容器内边距三个因素。 | `:core:ui:jvmTest --tests '*HausSongRowJvmTest'`、`:feature:library:impl:jvmTest --tests '*LibraryHomeContentJvmTest'`；两段长文本不重叠、按设计省略；时长不贴边；紧凑时菜单、收藏仍可达，不缩减触屏命中，也不破坏选择模式。共用行 API 若改动，同次迁移 Search/Playlists 等所有调用。 |
| P0.3 Library 分隔与间距 | `LibraryHomeContent.kt`、`LibraryDetailContent.kt` 使用 `spacedBy(18.dp)`，`HausSongRow` 另画分隔线；`SearchScreen.kt` 是较紧布局参照。先确认歌曲列表项与非歌曲卡片共用的程度。 | `:feature:library:impl:jvmTest --tests '*LibraryHomeContentJvmTest' --tests '*DrillDownViewJvmTest'`；Home/详情歌曲间距一致，保留组间、卡片层级，不误改其它 browse mode。 |
| P0.4 禁用样式 | `:feature:nowplaying` `PlaybackQueueContent.kt`、`:feature:playlists:impl` `PlaylistDetailScreen.kt` 的排序/删除标签不随 `enabled` 切换颜色。 | `:feature:nowplaying:jvmTest --tests '*PlaybackQueuePresentationJvmTest'`、`:feature:playlists:impl:jvmTest --tests '*PlaylistEditModeSemanticsJvmTest'`；首/尾/不可编辑状态不调用回调、仍暴露 disabled 语义，浅深色下可区分。 |
| P0.5 backdrop 生命周期 | `LiquidGlassChrome.kt` 提供录制/渲染；Home、Detail、`LibraryAppShell.kt` 有录制，当前未找到渲染调用。它是待决策项，不是已经证实的性能瓶颈。 | 先列全部消费者和运行证据；按设计的决策门槛执行。若批准移除，验证 Home、详情、壳层视觉不变且相关录制路径不存在；若批准启用，另立验收范围，不从本任务直接开工。 |

## P1–P3 · 按各 OpenSpec 任务执行

| 阶段 | 实施任务与文件范围 | 最小验收路径 |
|---|---|---|
| P1 [组件一致性](../../../openspec/changes/ui-design-system-consistency/tasks.md) | `HausActionControls.kt`、现有主题/排版；`LibraryBrowseControls.kt`、`LibraryRows.kt`、`SearchScreen.kt`、`AppShellHeader.kt` 菜单；`PlaybackQueueContent.kt`、`PlaylistDetailScreen.kt` 等 9 个字符图标点；Search 行经 `LibraryRoutes.kt` 接现有收藏状态/操作及可用时长。 | Core UI、Library、Search、Now Playing、Playlists、Shared 对应测试；实机检查菜单焦点/关闭、键盘操作、读屏名称、收藏/撤销、无时长和长文案。 |
| P2 [布局层级](../../../openspec/changes/ui-layout-hierarchy-polish/tasks.md) | `LibraryHomeContent.kt` / `LibraryBrowseControls.kt` 顶部控件；`NowPlayingContent.kt` 收藏组和错误恢复；`OnboardingScreen.kt` 固定导航；`SettingsScreen.kt` / `AboutScreens.kt` 宽度策略；`LibraryAppShell.kt` 桌面投放浮层。应用内音量列在设计决策门槛，不算布局修复交付。 | Library、Now Playing、Onboarding、Settings、Shared 场景测试；紧凑与宽窗、长本地化、200% 字体；桌面真实文件进入、取消、投放；确认既有导入提示与屏蔽行为。 |
| P3 [桌面易用性](../../../openspec/changes/desktop-ergonomics-polish/tasks.md) | Core 控件和歌曲行 hover，Shared 窗口按键；将 `LibraryChrome.kt` 的 `DrillDownScrollbar` 迁至 `:core:ui`，接入 Library 首页/详情、Search、Playlist Hub/Detail、Settings；`LibraryBrowseControls.kt`、`TrackRow`、Settings 复用现有密度状态。 | Core UI、Shared、Library、Search、Playlists、Settings 的相关 JVM 测试及 `:desktopApp:compileKotlin`；真实 macOS 窗口重放鼠标、滚动条、键盘及输入隔离，不以 Compose 测试替代。 |

## 验证与交接

- 上表 Gradle 任务用 `./gradlew <任务和筛选参数> --configuration-cache`，只运行本次受影响类及消费者；架构边界变化加 `architectureCheck`，格式只检查已改模块。广域 `./init.sh` 属于批准实施后的集成验收，不替代逐任务证据；记录当前无法运行的平台和确切失败，不把历史结果当作本次结果。
- GUI 验收记录页面、状态、尺寸、字体、语言、主题、操作与结果。至少覆盖 360dp 与 1280×800 桌面、EN/ZH、浅深色、默认及 200% 字体；macOS 键鼠和触屏分别验收。`studio-ui-redesign` 自有矩阵保持未验状态。
- 每个 agent 在对应 tasks 文件勾选实际完成项，并在 `progress.md` 记录对应回归与实际界面证据；未运行的设备/场景及下一动作单独记录。批准后按 P0 → P1 → P2 → P3 接手，无需重跑旧审查台账，也不提前归档。
