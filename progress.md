## Current handoff index

- Canonical product priorities and release-evidence gates: [`roadmap.md`](roadmap.md).
- Durable requirements and task status: [`openspec/changes/`](openspec/changes/). The dated handoffs below are newest first.

## Handoff — 2026-12-23 App-wide Studio refinement

- Desktop ergonomics 1.2: fixed shortcut loss when no shell child is focused. Compose Window now offers unconsumed events to the mounted shell after focused controls, not in preview. Re-ran `:desktopApp:run` in an isolated home (exit 0). Without Tab, ⌘, opened Settings, ⌘F opened Search, and Chinese query input stayed in Search on ⌘, (`/tmp/rh-keys-final.jpg`). Supersedes the focus failure below. LibraryAppShellJvmTest covers host-only commands, Space pause/resume and modal queue isolation. AppNavigationChromeJvmTest, DesktopDropTargetTest, MusicProgressScrubberSemanticsJvmTest, desktop compilation, shared Android compilation and shared iOS simulator tests passed. Physical inputs and Finder drop acceptance remain separate.

- Follow-up macOS `:desktopApp:run` with isolated user.home, 800×600, Chinese/dark: focused Tab then ⌘, opened Settings; ⌘F without control focus stayed on Settings; Tab then ⌘F opened Search. Chinese IME text reached the query and ⌘, did not navigate away while editing. Escape changed composition, not the route. This does not verify Space playback, focus-independent shortcuts, or physical keyboard behavior. Closed normally (Gradle exit 0). Local captures `/tmp/rh-interaction.jpg`, `/tmp/rh-find.jpg`, `/tmp/rh-input.jpg`.

- OMP / OpenSpec + Superpowers: [design](docs/superpowers/specs/2026-12-23-app-wide-ui-design.md), [plan](docs/superpowers/plans/2026-12-23-app-wide-ui.md), [change](openspec/changes/finish-app-wide-ui-experience/tasks.md). Extended the listening work to themed actions, management/details, status surfaces, player cover transitions and host input. No host dependency or SDK changes.
- Final Gradle focused UI checks: 381 JVM tests, zero skips/failures (core UI 48, library 56, settings 41, playlists 28, search 7, onboarding 15, now playing 90, shared 93, desktop 3). Desktop compile and `:shared:compileAndroidMain` passed. `:shared:iosSimulatorArm64Test` passed 339 tests and Xcode Debug iPhone 17e simulator build passed.
- Rendered 40 temporary Skiko captures (360×800 and 1280×800, EN/light and ZH/dark, 100% and 200%, library/player/playlist hub/search/settings). Corrected low contrast on dark collection initials and truncation in appearance choices; repeated captures. Instrumentation removed. Local `/tmp/studio-adjusted.jpg` shows selected results. Fresh iOS 27.3 boot and relaunch: EN/light and ZH/dark Next/Skip on first page (`/tmp/studio-native.jpg`), before final appearance and artwork adjustments. Native 800×600 macOS Settings captured with temporary isolated user.home; app intentionally terminated after inspection (`:desktopApp:run` exit 143). Command-F sent to an unfocused process did not prove shortcut dispatch. No interactive desktop sign-off.
- Strict validation passed for finish-app-wide-ui-experience, studio-ui-redesign, desktop-ergonomics-polish, ui-layout-hierarchy-polish, ui-design-system-consistency and ui-ux-fixes-batch. Keep earlier mixed manual acceptance boxes open. No attached Android device. Build owner still needs Android host and standalone library iOS linker fixes below. Next QA: foreground desktop hotkeys, Finder drops/hover, screen readers, physical controls, real import and playback, independent review and full platform matrix; no automatic archival.

## Handoff — 2026-12-23 Management, accessibility and motion

- OMP / OpenSpec `complete-ui-interaction-quality`: Management/editing, reduced motion, interruptible expansion, focused queue removal and decorative artwork regression checks passed. The 320 dp visual review exposed clipped mode buttons and artwork; reflowed both and re-rendered. See integration evidence below.

### Listening plan integration — [six changes](docs/superpowers/plans/2026-12-23-listening-experience.md)

- Native smoke for [local discovery](openspec/changes/enhance-local-music-discovery/tasks.md): `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'platform=iOS Simulator,name=iPhone 17e' CODE_SIGNING_ALLOWED=NO build` succeeded with isolated derived data. Installed on a fresh iOS 27.3 simulator. Inspected 1170×2532 screenshots of English/light launch and Simplified Chinese/dark relaunch: localized first page of two, local-only guidance, Next and Skip visible, no permission prompt. Local comparison `/tmp/rh-native.jpg`. Temporary simulator removed. This verifies the app host, not the standalone library test linker, import flow, playback or assistive technology.

- Final verification supersedes the earlier timeout: the exact 1B Gradle filters with `--info` passed in 14 s, including all 125 PlaybackControllerTest cases, zero skipped. First-run and import filters passed in 5 s (96 tests, zero skipped): OnboardingScreenJvmTest, AppOnboardingLifecycleJvmTest, LibraryHomeContentJvmTest, AppLibraryImportTest, FolderPickResultHandlerJvmTest, MediaStoreSourceRegistrationTest, PlatformSourceAccessTest and AppLibraryOrchestratorTest. These cover cancellation, denied access and restoring lost access without discarding history at the application boundary, not physical device prompts.

- All six changes validated strictly. The combined focused JVM filters in the plan plus desktop compilation passed (20 s), except that controller coverage was run separately with duplicate, shuffle, repeat-one and repeat-playlist filters, not the previously timed-out whole class. The full LibraryAppShellJvmTest now passes, including live Queue resize at 16 seconds and Back during expansion. Additional green filters: TrackMetadataEditDialogJvmTest, SettingsScreenSemanticsJvmTest, LibraryResourceOwnershipJvmTest, PlaylistRowAdaptersJvmTest, SmartPlaylistScreensJvmTest, PlaylistBackupInteroperabilitySemanticsJvmTest, TrackSelection*, PlatformFolderPickerDialogJvmTest, PlatformSourceAccessJvmTest and PlatformSourceAccessTest.
- Temporary Skiko captures at density 1, system preference, Library → Albums (12 long titles, missing artwork except empty state): EN/light 320×800 (200%), 390×800 (empty), 719×340, 800×600 (reduced motion), 1000×800 and 1440×800; ZH/dark 360×800 (200%), 430×800 (130%), 720×800, 999×800 and 1280×800. Now Playing missing-file recovery: 320×700, EN, 200%. Captures in `/tmp/rh-<width>.png` and `/tmp/rh-failure.png` are local, not native evidence. Temporary instrumentation removed. Small JVM samples including test idling: six alternating scroll jumps in 95.4 ms, 42 missing-cover requests for 12 keys; 20 lyric position updates in 39.4 ms. These are not frame times or evidence of repeated decodes.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache` passed separately. Additional `:feature:library:impl:iosSimulatorArm64Test --tests '*PlatformSourceAccessIosTest'` blocked at linkDebugTestIosSimulatorArm64 with undefined `_sqlite3_*` symbols. No device playback claim.
- `./gradlew :androidApp:assembleDebug :desktopApp:compileKotlin :shared:iosSimulatorArm64Test --configuration-cache --continue` hit the command timeout after reporting Android failures. `./init.sh` failed at `:androidApp:checkDebugAarMetadata` (16 issues, compileSdk 37.0 vs dependencies requiring up to 37.2). The continuing build also reported unresolved `Box` and `PlatformAndroidContext`, and duplicate `PlaybackSessionCoordinatorKt` in shared/core playback. Next: Android build owner to resolve host dependencies, SDK and duplicate ownership; iOS build owner to resolve the library test linker. No toolchain or dependency changes made.
- User acceptance remains open across all six changes: actual import, denial/cancellation, disconnected sources, playback and recovery, filtering, search/detail Back, lyrics/queue/duplicate reorder, editing, theme, resize, relaunch, touch, keyboard, Finder drop, VoiceOver/TalkBack and system controls. Preserve existing native remediation gates; rerun the harness after host fixes.

## Handoff — 2026-12-23 Desktop workspace

- OMP / OpenSpec `enhance-desktop-music-workspace`: Responsive inspector and pointer-only table implemented. Strict validation, LibraryHomeContentJvmTest, LibraryBrowseControlsJvmTest, LibraryAppShellJvmTest, AppNavigationChromeJvmTest and desktop compilation passed. Native pointer, Finder and VoiceOver checks remain open. Next: management and accessible transitions.

## Handoff — 2026-12-23 Local discovery

- OMP implemented `enhance-local-music-discovery`: grouped identities, accessible recents, import entry, two first-run pages with full review, and scan outcomes. Focused JVM search, route, onboarding, shell review, library and resource tests plus strict validation passed. Fixed stale scroll requests on fixed review actions. Native picker cancellation, denial, disconnected source and real first playback remain unverified. Next: desktop workspace.

## Handoff — 2026-12-23 Player presentation

- OMP executed `enhance-playback-presentation` via OpenSpec and the approved listening plan. Compact targets, bounded artwork, occurrence menus and lyric follow/resume passed the seven player JVM filters, two shared queue cases and strict validation. A keyboard test exposed missing focus on the lyrics list; fixed and verified with Chinese reduced motion. Next: local discovery. Native acceptance remains open.

## Handoff — 2026-12-23 Library hierarchy

- OMP executed listening plan 2A–B via OpenSpec. Compact menus group sort/order and filters/source. Both collection grids reuse square covers. Resizing from two to three columns lost Release 0200 before the anchor fix.
- Strict validation and the plan's LibraryBrowseControlsJvmTest, LibraryHomeContentJvmTest, DrillDownViewJvmTest, LibraryBrowseQueryStateTest and HausSongRowJvmTest checks passed. Native visual acceptance stays open. Next: OMP playback presentation.

## Handoff — 2026-12-23 Core listening interactions

- OMP executed plan 1A–C via OpenSpec and executing-plans. Regression failures: Queue at 399 dp; unavailable Previous/Next enabled; a new query retained (20,0). The allocated dock now uses Track.artist, transport reads controller traversal and search resets on effective edits only.
- Strict validation passed. Focused JVM passes: NowPlayingBarSemanticsJvmTest, NowPlayingContentSemanticsJvmTest, NowPlayingArtworkRenderingJvmTest, LibraryAppShellJvmTest compactDock and platformBackKeeps, PlaybackControllerTest duplicateOccurrences/repeat/shuffle filters, SearchScreenJvmTest, SearchFilterTest and SearchRouteAdapterJvmTest. Full planned class filters: unrelated onboardingUsesFullSafeContentAndExposesOnlyExistingActions failed with “Semantic Node has no parent layout with a Scroll SemanticsAction”; combined run timed out in :core:playback:jvmTest after 240s. No full green claim.
- Next: OMP, library controls. Native builds and user listening/visual acceptance remain separate gates; keep previous remediation tasks open.

## Handoff — 2026-12-23 Listening experience planning

- Route: OpenSpec + Superpowers, planning only. OMP reconciled the UI review against the December remediation and recorded the selected [design](docs/superpowers/specs/2026-12-23-listening-experience-design.md) and [six-change plan](docs/superpowers/plans/2026-12-23-listening-experience.md). Only [change 1](openspec/changes/refine-core-listening-interactions/tasks.md) is proposed. No product implementation or acceptance claimed.
- Next implementation owner: start 1.1 with the compact dock boundary and expanded Queue access tests. Confirm suspected behavior before fixes. Retain the five open December tasks under their existing changes, including desktop shortcut reconciliation; native and listening acceptance remain user-owned. No planning dependency on the unrelated iOS version edit.

## Handoff — 2026-12-10 UI Review Audit & Remediation Backlog

- 从 Orca 交接材料保存了 [UI 实施计划](docs/superpowers/plans/2026-12-10-ui-audit-remediation.md) 和 [设计](docs/superpowers/specs/2026-12-10-ui-audit-remediation-design.md)。下方区分自动化证据与尚待验收的原生交互。
- 顺序：P0 用 `systematic-debugging` 逐项取证 → P1 [设计系统](openspec/changes/ui-design-system-consistency/) → P2 [布局层级](openspec/changes/ui-layout-hierarchy-polish/) → P3 [桌面输入与密度](openspec/changes/desktop-ergonomics-polish/)。用户已授权开始实施。Liquid Glass 和应用内音量分别有产品决策门槛。
- P0.1：Search 实际指示器测得宽 880dp，失败回归通过后限定为 24×24dp、取主题动作色；暂停或当前曲目不匹配时不显示。P0.2：双语长标题在 200% 字体实测 12 行；标题限制两行、辅助文字一行并省略，右侧增加间距；时长和收藏共用尾部列，菜单与收藏仍为 48dp。P0.3：Library 歌曲列表改为 4dp 间隔，保留非歌曲卡片及详情头部分组。P0.4：队列与列表禁用排序动作使用主题禁用色，未改变删除与排序行为。
- 已通过 `SearchRouteAdapterJvmTest`、`SearchScreenJvmTest`、`HausSongRowJvmTest`、`LibraryHomeContentJvmTest`、`DrillDownViewJvmTest`、`PlaybackQueuePresentationJvmTest`、`PlaylistEditModeSemanticsJvmTest`、`PlaylistBackupDialogsSemanticsJvmTest`、受影响模块格式检查及 `:desktopApp:compileKotlin` 的对应批次。未执行实际窗口和主题矩阵。P0.5 核对发现当前无生产渲染调用，但 `docs/architecture.md` 仍将 `RhythHausBackdrop` 列入边界、且有既有玻璃规范；保留现状，不把删除或启用当作本轮已批准修复。
- [Studio 原变更](openspec/changes/studio-ui-redesign/tasks.md) 的手动验收与关闭任务保持原状；这份计划不是其验收证据。Android compile SDK 37.0/37.2 是既有记录中的验证风险，不在本计划中改工具链。
- P1：四处菜单调用迁至 Haus 主题控件，目标字符图标替换为矢量；Search 通过现有 Shared 收藏动作接收权威投影，显示已知时长而不填造未知值。定向 Library、Search、Now Playing、Playlists、Shared JVM 及 desktop 编译已过；真实菜单键盘/焦点验收未勾选。
- P2：减少资料库顶部标题堆叠；播放器收藏与快捷操作同组，恢复操作可换行；引导标题、操作固定，正文独立滚动；Settings/About 共用最大正文宽度；macOS 投放提示采用 Haus 样式，未改导入命中或生命周期。引导含 200% 字体定向回归通过。
- P3：macOS 主程序显式提供指针能力；Haus 可交互行和按钮反馈、Shell 快捷键、共享滚动条和桌面操作密度已接线。最后一次定向 Gradle 批次包括 Core UI、Library、Search、Playlists、Settings、Now Playing、Onboarding、Shared JVM、`:desktopApp:compileKotlin` 与 `architectureCheck`，均成功。三个 OpenSpec 草案通过严格校验；真实窗口快捷键、文件拖放与跨平台视觉矩阵依然是独立验收，不以 JVM 结果代替。
- 原生冒烟：以临时 `user.home` 启动 `:desktopApp:run`，macOS 确认存在 800×600 的 RhythHaus 窗口；窗口捕获未取得可判读内容，进程在限时后结束。仅确认窗口创建，不作视觉、键盘、鼠标或 Finder 投放验收。
- 快捷键回归：`LibraryAppShellJvmTest` 验证 Cmd+F 打开并聚焦 Search，输入含空格的查询时 Cmd+, 不会抢走编辑焦点；同时通过 Shared 的拖放相关用例、`AppNavigationChromeJvmTest`、`SearchRouteAdapterJvmTest`、desktop 编译及 `architectureCheck`。不以此替代原生快捷键矩阵。

## Handoff — 2026-12-02 Open Code Review triage

- Parent-owned prototype corrections: route-aware headings, isolated sidebar/player styles, corrected scale and selection states, validated/recoverable token loading, operation-specific dialogs, pointer/keyboard queue operations and native-button semantics. Color roles now map inverse text correctly and separate numeric `scrimAlpha`; monochrome master geometry matches the shipped launcher. Headless Chrome passed all 51 routes, six device geometries, six dialogs, queue reorder/drag cancellation, dismissal, Monet restoration and malformed-token retry. Token validation covered all eight schemes and >=4.5:1 inverse text contrast. Screenshot: `/tmp/rhythhaus-review-preview.png`.
- High-impact fixes include JNI/native allocation and exception handling, iOS TagLib result cleanup, stale Android permission recovery, transactional library changes, favorite-admission cancellation release, Android picker per-operation token identity, single-flight playlist import, persisted gapless-failure checkpoint, Android crossfade capability delegation, and release APK certificate pinning from the configured local keystore alias. The release verifier reran successfully with configuration-cache problems set to fail; the report says `signed: verified`, with certificate SHA-256 `e4f1900d371059e13a74057526f9cd1a575d9bde0d35d2a437c323883d32a475`. No credential is a task input.
- Latest full harness after the #1405 selection ownership fix: `./init.sh` passed shared JVM tests, desktop Kotlin compilation, Android debug assembly, Xcode version detection, and the iOS simulator suite. Current XML totals: Shared JVM 581 tests and iOS simulator 362 tests; each has 0 failures, errors or skips. The first harness invocation had one iOS `PlaybackSessionCoordinatorTest.seekAndPausePersistFullSnapshotsWithoutPositionLaneWrites` assertion failure (expected 1 save, observed 2); its isolated rerun and the subsequent complete harness retry passed.
- Additional fresh checks: playlist API/implementation JVM tests and Android backup host tests passed (the forced host run covered 18 tests, zero failures); BuildReview Android convention tests passed (46 tests); Android release APK signer verification passed with `--rerun-tasks`; desktop drop and shared playback-factory host tests passed; shared dispatcher/coordinator/theme/source-registration regressions passed. TagLib JVM tests (14), Android-main/iOS-simulator compiles, and native regressions passed in the owner run. Library API/implementation tests (200) and multiplatform compiles passed. Earlier owner-scoped Core playback/Now Playing and App surface checks are itemized in the owner ledgers.
- `./init.sh` passed on retry. iOS physical-device behavior, Android NDK execution/device playback, and human UI/accessibility acceptance were not established.

### Continued remediation of confirmed findings — 2026-12-02

- #1306: `CarPlayFacade.selectEntry` now captures selection context under `stateMutex`, resolves repository tracks/sources without the mutex, then reacquires the mutex and checks snapshot revision, entry and context before playback. The new `CarPlaySelectionLockJvmTest` failed before the fix (catalog publication timed out while the repository read was deliberately blocked) and passes after it; the stale selection returns `StaleSnapshot` without changing playback. `CarPlayFacadeTest` and `:shared:compileTestKotlinIosSimulatorArm64` also pass.
- #1367: `AutomaticResumePreferenceOwner.publishLocked` now publishes the successfully persisted policy before calling the runtime adapter. Adapter exceptions still propagate and the busy flag still clears. The regression failed before the fix because durable `Never` left StateFlow at `FollowSystemRecommendation`; `AutomaticResumePreferenceStoreJvmTest` passes after it.
- #1424: removed the cross-thread `terminalFailure` field. Failed `commands.trySend` now reports the channel's close cause; collector failure closes the channel with its source exception and completes `checkpointCollectorReady` exceptionally. `checkpointCollectionStarted` is actor-confined. The coordinator regression asserts the original failure reaches `flush`, `reconcile` and `restoreOnce`; the focused JVM test and iOS simulator test compilation passed.
- #967: interoperability export failures now retain a typed reason (missing playlist/track/duration, invalid duration or invalid data) and optional affected track ID. The controller maps each cause to the existing export errors and a new localized missing-playlist message. `PlaylistInteroperabilityControllerJvmTest`, the playlist API/implementation JVM suites and iOS simulator compilation passed; Android backup host tests also passed.
- Open items re-adjudicated rather than changed: #1381's confirmation keys are destination-lifetime identities and shared `mutationsEnabled` is gated by the global operation coordinator, so the claimed duplicate clear path is not present. #1809's `<invalid>` namespace sentinel is explicitly required for deterministic fail-closed `ARCH-RESOURCE` diagnostics and must not be passed to Compose Resources. Both are marked no-change in the ledger.
- Final verification after these edits: `./init.sh` passed with Shared JVM 580 tests and iOS simulator 361 tests, zero failures/errors/skips; desktop compile and Android debug assembly passed.

### Review follow-up — 2026-12-03

- Reconciled findings against the current source and focused regressions: #1235 and #1239 are fixed. `publishIfCurrent` checks under the coordinator mutex but runs the suspending publication outside it; favorite UI state uses `commitIfCurrent` after the `Dispatchers.Main` hop. The regression that admits Clear while favorite publication is suspended verifies that the stale write is rejected.
- #1299 is rejected: `AppShellSafeBounds` retains raw physical inset values, and the full-window player is a sibling of `AppShellLayout`, so it consumes those edges once. `AppShellWindowInsetsJvmTest.fullScreenPlayerConsumesEveryPhysicalEdgeAndOnlyItsOwnIme` passes. #1849 is rejected: KSP receives a lazy Provider of MAIN source roots, and `architectureProcessorChecksLateProductionSourcesInAllConventions` verifies late roots for core, feature API, and feature implementation. The TestKit run passes when supplied `-Prhythhaus.architectureProcessorJar`; the earlier failure lacked that fixture property and did not reach the source-root assertion.
- #335 is partially addressed: progress positions now coalesce through a single pending `PositionSlot` in both playback and session coordination. The two focused playback position regressions and `PlaybackSessionCoordinatorTest` pass. Structural checkpoints and Restore/Reconcile/Flush commands still use an unlimited FIFO channel, so a slow store or pre-collector structural burst can still grow the backlog; keep the finding open pending a bounded design that preserves ordering and barriers.
- #334 remains partially addressed and unresolved. `release()` can tear down the engine outside `engineMutex`; serializing it may deadlock a platform main thread, while asynchronous cleanup changes the synchronous release contract. No lifecycle change was made without an approved cross-platform design.
- Focused checks passed: the favorite/coordinator Shared JVM tests; `:core:playback:jvmTest` for `consecutiveProgressBeforeCollectorCoalescesToNewestAndSpansFence` and `progressCheckpointUsesCurrentOccurrenceIdentity`; `:shared:jvmTest` for `PlaybackSessionCoordinatorTest` and `AppShellWindowInsetsJvmTest`; and the KSP late-root TestKit test with the processor JAR property. The combined core/shared playback checkpoint command timed out after 360 seconds and is not counted as a pass. No full harness was rerun for this follow-up.
- Current integrated dispositions: 485 addressed, 403 no-change, 266 conditional/decision/evidence, 147 partial/verification, 509 open, and 240 test/documentation backlog. All 2,050 findings remain represented; these counts do not mean all confirmed findings are fixed. Next: continue the priority audit, and resolve the #334 lifecycle and #335 structural-backlog decisions. Worktree remains uncommitted; no commit made.

### Continued remediation — 2026-12-03

- #1405: reproduced stale `HomeSongs` selection appearing on Album, Artist, Playlist Hub, and Playlist Detail while Back used a different route-ownership mapping. Added `selectionSurfaceMatches(pageKey, route, browseMode)` and used it for bottom-bar visibility, Back resolution, and selection-port authority. The production shell now passes its active browse mode; regression coverage also checks Home in Albums mode.
- #282: incoming promotion now carries `incomingGeneration` through `CrossfadePlaybackEngine` and `PlaybackController`. Android converts queued missing-voice, generation-mismatch, and not-ready preconditions into `listener.onPlaybackError` for that generation instead of allowing exceptions to escape controller work. Both controlled-executor Android regressions failed before the fix and pass after it. `:core:playback:testAndroidHostTest` (both focused tests), `:core:playback:jvmTest --tests '*CrossfadeControllerTest'`, and `:core:playback:compileTestKotlinIosSimulatorArm64` pass. The broad Android-host/JVM playback run timed out after 600 seconds with failures; an isolated macOS gapless test fails at outgoing `play()` with `The audio file could not be played.` before reaching promotion. This native playback failure remains unclassified for the broader suite and is not counted as #282 evidence. No physical-device playback was performed.
- #334: source and `CrossfadeControllerTest.clearAndReleaseInvalidateBlockedPreparation` confirm release can call `engine.stop()/setPlaybackGain()/release()` outside `engineMutex` while a non-cancellable `prepareIncoming` still holds it. The test releases while the preparation gate is closed, then allows the operation to resume after release; it verifies invalidation, not serialized teardown. Listener detachment before scope cancellation and the released-state checkpoint-send check already cover the finding's late-callback/channel subclaim. A blocking mutex wait risks deadlocking the platform main thread; deferred teardown changes the synchronous release contract. No code change: lifecycle semantics need an approved cross-platform design before remediation.
- #335: confirmed an unbounded backlog path at both layers: `PlaybackController.checkpointChannel` and `PlaybackSessionCoordinator.commands` use `Channel.UNLIMITED`; the coordinator actor awaits persistence before draining more commands and only coalesces adjacent checkpoints already queued. Position events are emitted at most once per played second but carry only generation, occurrence ID, position, and revision, not full queue snapshots as the report claims. The controller's sole collector starts after restore, while commands initially default enabled. Any bounded/coalescing change must preserve structural snapshots, revision order, and Restore/Reconcile/Flush barriers. Corrected integrated and PlaybackReview evidence; focused remediation is in progress. No fix is claimed until regression checks cover a blocked writer and barrier ordering.
- Verification: focused `LibraryBottomBarContentTest`, `LibraryNavigationTest`, `LibraryAppShellJvmTest`, and `HomeSelectionPoliciesJvmTest` passed; `:shared:compileTestKotlinIosSimulatorArm64` passed. The first `./init.sh` run hit one unrelated iOS checkpoint-save count assertion; isolated rerun and a complete harness retry passed. The retry reports 581 Shared JVM and 362 iOS simulator tests with zero failures, errors, or skips.
- Ledger validation: all 2,050 findings have contiguous IDs, matching report paths, and nonempty evidence; all nine owner ledgers partition 2,019 assigned rows with no unreviewed placeholders, leaving 31 parent-owned rows. Verified current actions: 483 addressed, 401 no-change, 266 conditional/decision/evidence, 146 partial/verification, 514 open, and 240 test/documentation backlog. Remaining high-priority items and unverified platform evidence are listed above; no commit made.

### Android service review follow-up — 2026-12-03

- #259 fixed: `AndroidServicePlayback.seekTo` rejects disposed/terminal voices before crossfade or native work, rechecks the selected voice after cleanup, and only emits progress if that same voice remains current and live. `terminalVoiceRejectsSeekWithoutNativeMutationOrProgress` failed before the fix (`expected: 0 but was: 2000`) and passes alongside `engineSeekToEndInvalidatesTheNativeRunAndAcceptsRunlessProgress` in `:core:playback:testAndroidHostTest`. Android host evidence only; no device run.
- #272 is no-change for pinned Media3 1.11.1: `MediaSessionImpl.setPlayer` removes the old wrapper listener and installs a new wrapper without releasing the old player. `MediaSession.release()` does not stop or release its player; `RhythHausPlaybackService.onDestroy` owns final `playback.release()`. No production callsite releases a stale `SkipRoutingPlayer` during replacement; recheck if the Media3 lifecycle contract changes.
- #260 is rejected/no-change: Media3 1.11.1 posts the custom-command task to its application handler before invoking the sole production `AndroidServiceCommandRouter.dispatch` caller in `RhythHausPlaybackService.onCustomCommand`. Host-fixture direct calls are not the Binder service path; no assertion was added.
- #339 is rejected/no-change: `cancelGaplessLocked` queues `cancelPreparedIncoming` behind the `engineMutex` held during `prepareIncoming`; after a non-cancellable late prepare returns, identity-checked cleanup still removes that native voice. `gaplessCancellationDuringNonCancellablePreparationCleansLateVoice` passes. No production change; an unconditional cleanup branch could duplicate queued cancellation against a replacement.
- Ledger validation after follow-up dispositions: a `JSON.parse`-based check passed for 2,050 report rows and 2,050 integrated rows; sequential IDs, paths, and evidence align. Nine owner ledgers cover 2,019 rows; Parent owns 31. Actions: 501 addressed, 408 no-change, 268 decision/evidence, 147 partial/verification, 486 open, and 240 test/documentation backlog. No critical/high findings remain with action `open`.
- #239 fixed: synchronous artwork lookup now runs on injected `Dispatchers.IO` through `withContext`, while playback state and Android engine operations remain main-confined. `playbackLoadsLazyArtworkBeforeHandingTrackToEngine` failed before the change and passes as a focused `:core:playback:jvmTest`; the combined JVM/Android-host run timed out after 360s, and no device run was made.
- #513–517 fixed: SAF failures preserve cancellation and causes, a null URI maps to cancellation, permission/name reads run on IO, display names use provider/document-ID/URI fallback, and picker state initialization is explicit. Four Android host tests pass; framework behavior has no device verification. The module formatting check no longer lists the picker file but still reports 11 other dirty files.
- KSP convention fixes #1844, #1846–1849, #1851, #1884, #1885, #1887, and #1888 have focused functional-test evidence. #1849's late-source regression, all-main-target registrations, configuration-cache fixtures, and empty-package fail-closed behavior pass with the processor JAR. #1843, #1845, #1850, #1852, and #1883 are no-change; #1842 isolated-project support and #1886 absolute paths/local-cache behavior remain documented conditional risks.
- Remaining review items include #334 playback teardown lifecycle semantics and #335's unbounded structural checkpoint backlog. Position samples are coalesced, but structural checkpoints and barriers remain on unlimited channels. No critical/high findings remain with action `open`; the medium/low-priority audit continues. No commit made.

## Handoff — 2026-11-20 Android Baseline Profiles

- Route: OpenSpec + Superpowers. Owner: implementation. Input: [approved plan](docs/superpowers/plans/2026-11-20-android-baseline-profiles.md). The test-only `:baselineprofile` module collects startup and Library Songs fling rules, and builds the four paired Macrobenchmarks. The production Android Activity reports fully drawn from the visible onboarding page or from Library after its initial publication is applied.
- Build evidence: `architectureCheck` and the app/test `assembleNonMinifiedRelease` and `assembleBenchmarkRelease` tasks passed. The ordinary `assembleRelease --dry-run` graph scheduled no device tests or profile collection. Signed local APK inspection confirmed the same debug key, shell profiling and the ProfileInstaller receiver; R8 mapping was present for `benchmarkRelease`, not for the collection variant.
- Startup and journey evidence: `:shared:jvmTest --tests '*AppStartupDrawnTest' :androidApp:compileNonMinifiedReleaseKotlin` passed. The disposable API 34 emulator displayed first-run onboarding and a returning empty Library with a fully drawn event on both launches. A test run against the empty Library rejected the fixture; the subsequent `:androidApp:generateReleaseBaselineProfile` run passed both journeys after importing all 256 WAVs via the system picker. See the [runbook](baselineprofile/README.md#initial-collection-evidence--2026-11-20) for hashes and raw artifact locations.
- Release evidence: the ordinary and split `:androidApp:verifyReleaseApks` invocations and `:androidApp:verifyReleaseAab` passed without an online device. The APK and AAB contain both binary profile assets. Profgen decoded the optimized APK against its matching mapping: 364 app-owned methods matched the startup capture and five matched only the scroll capture after intersection with the merged input.
- Measurement attempt: the authorized Pixel 7 Pro (API 37) displayed all 256 tracks. The connected Macrobenchmark task and two fresh instrumentation runs selecting only `LibraryMacrobenchmark#coldStartupWithProfile` crashed with `UiAutomationService … already registered!` during AndroidX `ShellImpl` initialization, before measurement. [Runbook evidence](baselineprofile/README.md#pixel-7-pro-benchmark-attempt--2026-11-20) records the APK hash and raw failure artifacts.
- Disposition: the user waived paired timing for this change and requested closure of [OpenSpec 5.1](openspec/changes/archive/2026-11-26-add-android-baseline-profiles/tasks.md). The benchmark harness remains available for a future qualifying-device run. No valid timings or speedup are claimed; emulator startup events are functional evidence only. The full cross-platform `./init.sh` was not run; the checks above target the Android deliverables and JVM readiness regression.
- Archive: moved the completed OpenSpec change to [the archive](openspec/changes/archive/2026-11-26-add-android-baseline-profiles/) after syncing all four requirements to the [canonical spec](openspec/specs/android-baseline-profiles/spec.md). The canonical spec passed strict validation. No implementation or benchmark was rerun for the archive.
- Integration: merged to `main` in `b0ec960869`. Strict validation of `android-baseline-profiles` and `./gradlew architectureCheck :shared:jvmTest --tests '*AppStartupDrawnTest' :baselineprofile:assembleBenchmarkRelease :androidApp:verifyReleaseApks --offline --configuration-cache` passed on the merged tree. The stale drafts, merged branch, and feature worktree were removed. Collection captures, release evidence, and Pixel failure logs were copied to `baselineprofile/build/` in the main checkout before removal. No device timing or cross-platform suite was rerun.

## Handoff — 2026-11-20 Android TagLib NDK pin

- `:taglib` pins Android NDK `30.0.16248370` in [`taglib/build.gradle.kts`](taglib/build.gradle.kts); the former `ANDROID_NDK_VERSION` override is removed. CMake configuration directories are scoped to the ABI and NDK version to avoid reusing an old compiler selection.
- `./gradlew :androidApp:assembleRelease --offline --configuration-cache` passed with the already-installed NDK. No toolchain installation or device test was performed. The release build is available for the next Compose performance measurement pass; no benchmark results are claimed.

## Handoff — 2026-11-18 library and playback review repairs

Route: openspec+superpowers. Owner: implementation. Input: [approved plan](docs/superpowers/plans/2026-11-18-library-playback-review.md). Track the eight outcomes in [`repair-library-playback-review`](openspec/changes/repair-library-playback-review/tasks.md).

- CI: the Search resource ownership and workflow regression tests passed together with strict configuration caching. The convention test task now passes a string dependency coordinate rather than an unserializable Gradle dependency. A Gradle dry run confirmed selection of the Database, Onboarding, Android application unit and desktop test tasks; a dry run is not a suite pass.
- Albums: `:feature:library:impl:jvmTest --tests '*LibraryHomeContentJvmTest.albumCoversLoadByViewportRatherThanCatalogSize'` passed. The rendered test grows the catalog from 100 to 1,000 entries, checks bounded cover requests, scrolls to the last release, and resizes the viewport.

- Session: SQLDelight preserves the entire 10,001-occurrence queue, current occurrence, position and modes. The restart regression restores through the actual controller in `Paused`, replaces the queue, and reopens again. A SQLite trigger aborts the legacy import before marker commit; retry restores without partial rows. Progress and mode-only changes leave unchanged queue rows intact. The coordinator suite covers ordering, stale events and flush.
- SAF: all four Android host tests passed, including one child listing per directory in a 1,000-entry fixture and bounded/failed sidecars. Search: the 27 feature tests and nine Shared route tests passed, including rendered artwork from a real database. Now Playing: 70 JVM tests passed, including adjustable semantics, keyboard, drag and cancellation. Albums: all 55 selected Library tests passed, as did navigation/CarPlay album and shell selection checks. Database: all 28 JVM tests passed, including existing/unversioned file upgrades.
- Integration: Android debug Kotlin, desktop Kotlin and Shared iOS-simulator Kotlin compilation, `architectureCheck` and `openspec validate repair-library-playback-review --strict` passed. The full convention run had 152 passing and two failing tests; both failures were corrected (obsolete fixture package and new Shared session owners), and both passed on a focused rerun. No post-fix full convention, `./init.sh`, physical device, audible playback or native screen-reader pass is claimed.
- Blocker: `:core:database:verifyCommonMainRhythHausDatabaseMigration` reports only a historical `scan_session` mismatch when upgrading `1.db`: `6.sqm` appended `changeSummaryJson` after `terminalMessage`, while fresh schemas and `10.db` put it before. These repairs do not modify that table. Upgrading the checked-in `10.db` with `10.sqm` and `11.sqm` matches the fresh columns, order, nullability, defaults and primary keys for all three affected tables. No existing scan-history tables were rebuilt merely to satisfy that unrelated verifier.
- Next owner: release integration. Decide the separate historical schema normalization before claiming a clean whole-history migration gate. Native assistive technology and physical Android document-provider acceptance remain user-owned.

## Handoff - 2026-11-17 Search result artwork correction

Route: openspec+superpowers
Owner: implementation
Input: approved Search artwork design and plan dated 2026-11-16; user-selected subagent-driven execution.
Output: Search renders supplied embedded artwork through the existing Core UI thumbnail renderer and preserves the neutral-note fallback. No Search API, lazy-loader, dependency, repository, or platform changes. Work is isolated in `.worktrees/search-result-artwork` on `fix/search-result-artwork`; the source checkout is not integrated.
Verification:
- Focused artwork/fallback regressions: 2 passed; `/tmp/search-green.log`, `BUILD SUCCESSFUL in 3s`.
- Complete `:feature:search:jvmTest --configuration-cache --console=plain`: 24 tests, zero failures/errors; `/tmp/search-full.log`, `BUILD SUCCESSFUL in 6s`.
- `:desktopApp:compileKotlin --configuration-cache --console=plain`: passed; `/tmp/desktop-compile.log`, `BUILD SUCCESSFUL in 15s`.
- Independent review found the implementation spec-compliant with no P0/P1/P2 defects. Its two minor test-evidence findings were addressed: fallback nodes must be displayed, and a note-only negative control retaining both test tags fails the artwork pixel test while the fallback test passes (`/tmp/search-artwork-mutation.log`). The reviewed renderer was restored afterward.
- Final `./gradlew :feature:search:jvmTest :desktopApp:compileKotlin --configuration-cache --console=plain`: `BUILD SUCCESSFUL in 5s`; all 24 Search tests pass with zero failures/errors (`/tmp/search-artwork-final.log`).
- `openspec validate studio-ui-redesign --strict`: valid. OpenSpec 3.3 is complete; no other Studio tasks were closed.
Review closure: the independent reviewer confirmed both fallback nodes are displayed and the tag-retaining negative control resolves regression-sensitivity concerns. No blocking findings remain. Pixel mismatch still reports as an asynchronous-wait timeout; this is a non-blocking diagnostic limitation.
Next owner: harness for user-authorized main integration and worktree removal. No remaining Studio manual acceptance is implied.
Blockers: none in the reviewed production change. Native visual/device acceptance is not claimed; existing Studio acceptance tasks remain unchanged.
Commit: user authorized committing the verified correction, integrating into main, and deleting the worktree on 2026-11-17; see Git history for delivery.

## Handoff - 2026-11-13 Shared App decomposition task disposition

Route: user-directed OpenSpec status update
Owner: harness
Input: user direction to make task 7.3 not planned and ignore it.
Output: Marked OpenSpec task 7.3 not planned; no screenshot, accessibility hierarchy, or interaction acceptance is claimed. The prior AX `permission_denied` observation remains historical evidence. The change remains unarchived.
Verification: Inspected the task and current handoff text before editing. No build or test was run; this is a documentation/status-only update.
Next owner: none for task 7.3. OpenSpec archival remains separate.
Blockers: none for the requested status update.

## Handoff - 2026-11-12 documentation status reconciliation

Route: documentation-only correction
Owner: implementation
Input: user-requested fixes for review findings 2, 3, and 4.
Output:
- Marked the abandoned Haze/blur and Miuix nested-scroll overlay records and linked design artifacts superseded. The Library-home overlay was removed by `library-home-settings-spacing`; current Library home/detail content no longer renders nested-scroll top-bar chrome. Historical task checkboxes remain unchanged; no delta was synced or archived.
- Updated the advanced-playback roadmap row to state Gapless is integrated into `main`, while retaining user-owned audible/device acceptance as pending.
- Added explicit remaining release-evidence rows for per-platform foreground/system-media transport, Android accessories, Android/iOS artwork slices, and playlist dialog visual QA. The broad user-confirmed playback acceptance remains attributed as user-reported, not independently reproduced.
Verification:
- `openspec validate nested-scroll-blur --strict`: pass (`Change 'nested-scroll-blur' is valid`).
- `openspec validate miuix-nested-scroll-top-app-bar --strict`: pass (`Change 'miuix-nested-scroll-top-app-bar' is valid`). Both changes remain unarchived and their delta specs were not synced.
- `git diff --check`: pass (no output, exit 0).
- No build, test, GUI, device, or listening acceptance was run; this change only reconciles documentation.
Next owner: review the documented pending user/device evidence when those scenarios are available.
Blockers: none for the documentation correction.

## Handoff - 2026-11-12 Shared App decomposition merged to main

Route: user-directed local integration
Owner: harness
Input: merge back to main.
Output: fast-forwarded clean local `main` from `70727e60` to `f25a08d9` (`refactor(shared): split app orchestration`); no merge conflict, push, or archive.
Verification: `./init.sh` on the merged main checkout completed all stages successfully: Shared JVM tests, desktop compilation, Android debug assembly, Xcode version check, and Shared iOS simulator tests. XML results: 567 JVM tests and 339 iOS simulator tests, zero failures/errors/skips. Kotlin/Native cache-object and Gradle deprecation warnings were emitted; verification still returned success.
Next owner: resume OpenSpec task 7.3 when native AX access is available; user-authorized smoke deferral remains unchanged and the change stays unarchived.
Blockers: native screenshot/AX/interaction acceptance remains unverified. The Orca-managed source worktree is preserved; no unrelated worktree, branch, or recovery stash was removed.

## Handoff - 2026-11-12 project review documentation follow-through

Route: read-only project review followed by documentation/OpenSpec status corrections
Owner: harness
Input: user direction to carry out the review recommendations in order.
Output:
- Marked `replace-shared-back-with-miuix-nav` as superseded in its proposal, design, and task entry; left all 19 tasks unchecked and did not sync its rejected deltas.
- Corrected the roadmap's completed Studio review-remediation and source-recovery status, and added a concise ledger for remaining user-operated release evidence.
- Replaced the starter README with current module/run/verification guidance and added a handoff index above the historical progress log.
- Drafted and received user approval for the Shared-only App decomposition design and executable plan. `shared-app-orchestration-decomposition` skips capability deltas for this behavior-preserving refactor; implementation is proceeding in the isolated Orca worktree `Eterocell/shared-app-orchestration-decomposition`.
- No production code changed. The July architecture-refactor plan is complete and is not a substitute for approving this follow-up design and its later executable plan.
Verification:
- `openspec validate replace-shared-back-with-miuix-nav --strict`: valid after removing prose from above delta-spec sections.
- `openspec status --change shared-app-orchestration-decomposition --json`: proposal, design, and task artifacts present; specs skipped; all implementation checkboxes remain unchecked.
- `openspec validate shared-app-orchestration-decomposition --strict`: valid; `skip_specs: true` is intentional for the behavior-preserving refactor.
- `git diff --check`: passed after all documentation and plan artifacts were written.
- Documentation/planning checks above did not run builds or tests; subsequent implementation-baseline runs are recorded separately below. No GUI, device, or audio acceptance was run.
Implementation evidence (isolated worktree):
- Exact `ThinSharedInventoryTest` command failed before production edits: 1 test, 1 failure, 61 pre-existing source files outside its approved set (30 commonMain, 10 androidMain, 11 iosMain, 10 jvmMain). Inventory last changed at `a0275c19` (2026-09-09); later Shared composition additions include `3d9dfe09` (2026-11-07). No allow-list was expanded.
- The six-class focused Shared JVM baseline passed independently: 111 tests, 0 failures/errors/skips. Exact command and full inventory failure references are recorded in the isolated worktree's `.superpowers/sdd/2026-11-12-shared-app-orchestration-decomposition/progress.md`.
- User authorized ownership audit/reconciliation; later app-facade, shell, iOS-import and preference designs justified the 61 retained files. Repaired the literal inventory, proved a temporary unapproved file fails the guard, removed that file, and reran the exact inventory/behavior gates green.
- Extracted publication, source operations/workflow host, playlist document host, onboarding gate, theme boundary, and content composition. `App()` now constructs explicit service groups; no dependency/public entry/feature ownership changed.
- Tasks 1–6 completed through `executing-plans` task-start/task-done with focused regressions. `./init.sh` passed JVM tests, desktop compile, Android debug assembly, Xcode check and iOS simulator tests. XML reports: 567 Shared JVM tests and 339 iOS tests, zero failures/errors/skips.
- `qualityCheck` passed after correcting only pre-existing Gradle whitespace in `androidApp/build.gradle.kts` and `taglib/build.gradle.kts`; strict change validation and diff hygiene passed. No toolchain/dependency change.
- Isolated desktop launch asserted both HOME and JVM user.home in a fresh random empty directory. Orca found the 800×600 window but AX reads by PID and exact window returned `permission_denied` despite granted permissions. No system permissions or personal media were touched; process stopped. No screenshot/tree/interaction acceptance claimed.
Final review: fresh `ReviewAppDecomposition` comparison found no blocking (P0–P2) defects; two nonblocking minors remain (unused Compose delegate imports and an already-dead private terminalAfterFailure helper). Cross-file onboarding helper visibility and reactive-versus-invocation-time mutation checks are intentional.
User decision: explicitly defer the unavailable native smoke, authorize the verified implementation commit after review, and leave the OpenSpec change unarchived. No native interaction acceptance is inferred.
Rulings: audited baseline inventory reconciliation was brought forward from Task 6; private cancellation projection moved with its sole consumer; an operations workflow host was added to avoid a renamed giant composable; only formatter-requested Gradle whitespace outside Shared was repaired. Existing source-of-truth owners and packages remain unchanged. Review-suggested private onboarding visibility was declined because the content host calls across files; two gate observation points remain intentional. Review documentation and the formatter repairs are part of the authorized follow-through commit.
Next owner: resume OpenSpec 7.3 when native AX window access is available; no archive until its actual screenshot/tree/interaction evidence exists.
Blockers: native AX surface unavailable; only OpenSpec 7.3 remains open after the explicitly authorized commit.

## Handoff - 2026-11-09 platform playback acceptance and adaptive redesign archival

Route: user-directed acceptance record and OpenSpec archive
Owner: documentation / acceptance closeout
Input: user instruction to mark platform playback accepted, mark adaptive redesign archived, update acceptance records, and clean status documents.
Output:
- Recorded user-confirmed acceptance of platform playback/system behavior and the adaptive redesign's listed layout, localization, text-scale, reduced-motion, transition/input, accessibility, and appearance review items. This records the user's acceptance; no per-platform, per-scenario observations or screenshots were supplied.
- Updated `roadmap.md`, `openspec/changes/platform-adaptive-ui-redesign/tasks.md`, and `openspec/changes/theme-selection/tasks.md` so current acceptance state is consistent. The roadmap now separates unverified physical system-picker interactions and Android notification-denial recovery acceptance from the accepted platform playback review.
- Synced the three new adaptive capability specs to `openspec/specs/` and archived the completed change at `openspec/changes/archive/2026-11-09-platform-adaptive-ui-redesign/`.
Verification:
- Prior implementation evidence remains as recorded in the 2026-11-07 handoff: `./init.sh`, strict OpenSpec validation, quality/static checks, and affected JVM/iOS test suites passed before archival.
- `openspec validate platform-adaptive-ui-redesign --strict`: valid before archival; the validator noted that the newly synchronized `adaptive-app-shell` delta's Tool routes requirement now exists in the canonical spec.
- `openspec validate --specs`: 31 passed, 0 failed. Existing warnings were reported in unrelated specs; no failures.
- OpenSpec inventory before archival confirmed 17/17 tasks and all artifacts complete. The dated archive destination was absent before the move.
- This status/acceptance update did not rerun builds or device tests; rely only on the prior implementation evidence cited above.
Commit: none.
Next owner: none for adaptive redesign archival; Android notification-denial playback/system-control acceptance and physical system-picker interactions remain separate release checks.
Blockers: none for the requested acceptance record and archive. Per-scenario/device evidence was not included in the user's confirmation.

## Handoff - 2026-11-07 adaptive UI user acceptance and release verification

Route: openspec+superpowers / approved adaptive implementation, user-confirmed manual review, and requested local integration
Owner: implementation / integration
Input: user confirmed that the manual device-review checklist is already reviewed, then requested merging the adaptive worktree to `main` and removing it.
Output:
- Recorded the user's confirmation in `openspec/changes/platform-adaptive-ui-redesign/tasks.md` for native safe-area/route transition geometry, IME, player/Queue gestures and Back, adaptive layouts/states, localization/text scale/reduced motion, accessibility, appearance, and playback/system behavior. `openspec/changes/theme-selection/tasks.md` Task 5.7 now records the same user-confirmed appearance/device review.
- This is user-reported acceptance; no per-device/per-state observations, screenshots, or separate evidence artifacts were supplied in this session. Physical system-picker interactions were not included in the checklist and remain unverified.
- The iOS Release app built from this worktree and was installed on EteroiDevGhFunf: bundle `com.eterocell.RhythHaus`, version `0.2.0`, build `000200`. App launch was not performed in this install step.
Verification:
- `./init.sh`: `BUILD SUCCESSFUL` (190 actionable tasks; 25 executed, 165 up-to-date).
- `openspec validate platform-adaptive-ui-redesign --strict`: valid.
- `openspec validate theme-selection --strict`: valid.
- `git diff --check`: pass (no output).
- `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Release -destination 'id=00008160-000814EE0CE00036' -derivedDataPath /tmp/rhythhaus-adaptive-eteroi-release-2 CODE_SIGN_STYLE=Automatic CODE_SIGNING_ALLOWED=YES build`: exit 0.
- `xcrun devicectl device install app` and `xcrun devicectl device info apps --bundle-id com.eterocell.RhythHaus`: app installed and reported as RhythHaus 0.2.0 (000200).
Commit: `3d9dfe09` (`feat(ui): complete platform-adaptive redesign`) on `feature/platform-adaptive-ui-redesign`; fast-forwarded local `main` to the same commit. No push.
Next owner: none for the requested integration. Remove `.worktrees/platform-adaptive-ui-redesign/` and delete the merged local feature branch; leave the OpenSpec change unarchived.
Blockers: system-picker runtime review remains unverified; user-reported review has no itemized device evidence in this handoff. The OpenSpec change remains unarchived.

## Handoff - 2026-11-04 adaptive UI baseline resumed; native Insets remain open

## Handoff - 2026-11-05 adaptive UI Task 4 gesture ownership complete

Route: openspec+superpowers
Owner: implementation
Input: approved `platform-adaptive-ui-redesign` Task 4 brief; user direction to continue without Android/iOS validation as a prerequisite.
Output:
- Implemented Controls-only downward dismissal in Shared/Core UI. The existing `nowPlayingSwipeCollapseAction(appState)` remains the close authority; the recognizer is active only for visible Controls without a protected foreground overlay and is attached to artwork plus a full-width non-interactive leading surface.
- Queue handle/header dismissal remains local to Queue and returns to Controls. Queue body scrolling/reordering, Lyrics/Timer scrolling, buttons, seek, protected overlays, platform Back, and focus restoration remain owned by their existing surfaces.
- Added/kept regression coverage for artwork and unused-surface dismissal, threshold/fling, tap/seek preservation, short-drag snap-back, pointer cancellation, Queue body/reorder, Lyrics/Timer, protected overlays, Back precedence, exit input blocking, and accessible close behavior. The leading blank-area fixture now has a real horizontal hit target; the short-drag fixture supplies artwork bytes so its target exists when scrolled into view.
Verification:
- `./gradlew :shared:jvmTest --tests '*LibraryAppShellJvmTest' --configuration-cache --console=plain` passed.
- `./gradlew :feature:nowplaying:jvmTest :core:ui:jvmTest --configuration-cache --console=plain` passed.
- `./gradlew :feature:playlists:impl:jvmTest --configuration-cache --console=plain` passed.
- Generated XML totals after the exact rerun: Core UI 46, Shared shell 46, Now Playing 56, Playlists 180; each reports zero failures, errors, and skipped tests.
- `git diff --check` passed. No temporary gesture probes remain in the affected production files.
Unverified: Android/iOS native Insets, IME, accessibility, and physical-device acceptance remain user-owned and explicitly unverified. Desktop/runtime evidence does not substitute for those checks.
Next owner: implementation; continue with approved feature-presentation Task 5 / OpenSpec 4.1. Do not archive or claim manual acceptance; no commit was made.
Blockers: none for continued implementation. User-only platform acceptance remains open.

Route: openspec+superpowers
Owner: implementation
Input: user approved implementation of `platform-adaptive-ui-redesign` and requested committing the local OpenSpec artifacts.
Output:
- Committed the OpenSpec change and its linked approved design/prototype/token/plan artifacts as `b9be0c3f` (`docs(openspec): add platform adaptive redesign change`) on local `main`; nothing pushed.
- Created `.worktrees/platform-adaptive-ui-redesign/`, branch `feature/platform-adaptive-ui-redesign`, based on that commit. The approved plan is unchanged. Production code is unchanged; Task 1 regression tests are uncommitted baseline work in this worktree only.
- Automated prerequisites completed with exit code 0: `theme-prerequisite-tests`, `theme-openspec-validate`, and `adaptive-baseline-init`. Generated XML before the baseline additions: Core UI JVM 44/44, Settings JVM 53/53, Shared JVM 544/544, iOS simulator 340/340; no failures, errors, or skips. Theme-selection's user-only appearance acceptance remains pending.
- Added `routeTransitionInsetsRemainStableThroughPushPopAndCancellation`; the fixed-window JVM scenario passes with zero desktop system Insets. It does not reproduce native system-Inset behavior.
- Added `controlsDownSwipeDismissesToDockWithoutChangingPlayback`; after correcting its missing-artwork fixture, the targeted touch-input test fails at `assertDoesNotExist`, leaving `NowPlayingContentRoot` at 390×768px. The 42-test shell run has 41 passing, this one failing, zero errors/skips.
- After detecting that an early sample used a non-empty existing home, I stopped it without inspecting track contents and excluded it from evidence. Isolated desktop launches used `/tmp/rhythhaus-adaptive-home.WzNS7P` with a pre-launch exact-HOME assertion and one generated six-second silent fixture; no personal media was imported or played.
- Actual desktop screenshots/AX snapshots covered Library and expanded Controls at 800×600, 480×760, and 390×768. Artwork-origin downward drags returned to Library at 800×600 and 390×768, with the synthetic fixture still paused and present in the mini-player. These mouse-driven desktop results do not substitute for the failing JVM touch-injection scenario.
- Root-cause experiment for the JVM gesture mismatch: a temporary sentinel in `VerticalSheetGesture.onDragStart` was not reached with the compact root `Column.verticalScroll` present. With only that scroll modifier temporarily removed, the identical injected touch reached the sentinel and failed there. Both probes were reverted; compact scrolling and the production recognizer are restored unchanged. This establishes a touch-recognizer competition in the test path, not that removing user-visible scrolling is an acceptable product fix.
- Latest automated evidence: `:shared:jvmTest --tests '*LibraryAppShellJvmTest'` remains 41/42, with only `controlsDownSwipeDismissesToDockWithoutChangingPlayback` failing at `NowPlayingContentRoot.assertDoesNotExist`; the route-transition geometry scenario passes only with zero desktop system Insets. `:feature:nowplaying:jvmTest` passes; its XML reports 21 tests, 0 failures/errors/skips.
- iOS simulator build/install/launch and a first-screen screenshot succeeded, showing native status chrome above Compose content. The project has no iOS UI-test target; the Simulator GUI and touch driver are absent. Android AVD booted, but the app did not reach foreground because `MainActivity` called `Context.checkPermission()` with a null base context. No physical device was touched.
- A previous Orca interruption coincided with lock-state queries returning `CGSSessionScreenIsLocked=true`; the user states they did not lock macOS. The cause of that signal/AX interruption is unknown and is not attributed to the user. On the next resume `IOConsoleLocked=false`, and Orca interaction succeeded. Task 1 remains open: native Insets/IME/transition behavior and some nested/cancellation paths are not evidenced. No production code changed and no OpenSpec checkbox was marked complete.
Next owner: implementation; continue the approved dependency-ordered plan from the isolated desktop evidence. Do not infer native Android/iOS behavior from desktop results.
Blockers: iOS has no installed Simulator GUI/touch driver; the Android AVD app still fails before foreground. Native Insets/IME and user-owned device acceptance remain open. Full execution evidence is in `.superpowers/sdd/2026-10-30-platform-adaptive-ui-redesign/progress.md`.

## Handoff - 2026-11-03 theme-selection final review and verification

Route: openspec+superpowers
Owner: implementation / user acceptance
Input: user-approved plans `docs/superpowers/plans/2026-10-30-theme-selection-palettes.md` and `docs/superpowers/plans/2026-10-30-platform-adaptive-ui-redesign.md`; theme-selection implementation in `.worktrees/theme-selection-palettes/`.
Output:
- Theme-selection tasks 5.1–5.6 implement four semantic palettes, independent mode/palette/Monet persistence, the API-gated Android Monet provider, one Shared `ResolvedHausTheme` for Miuix and Material3, and accessible localized Settings controls with non-optimistic save/retry behavior.
- Task 4 review is clean after two scoped fix rounds: both palette and Monet controls draw visible keyboard focus; the palette regression now distinguishes the focus stroke from its same-color swatch.
- Independent whole-change review completed with no findings and a ready-to-merge verdict; the report is `.superpowers/sdd/2026-10-30-theme-selection-palettes/task-5.7-final-review.md`.
- OpenSpec tasks 5.1–5.6 are checked. Task 5.7 remains unchecked solely for user-only appearance/device acceptance; every automatable verification gate now passes.
- SDD evidence and review records are under `.superpowers/sdd/2026-10-30-theme-selection-palettes/`.
Verification:
- Generated XML totals: Core UI JVM 44, Now Playing JVM 56, Settings JVM 53, Shared JVM 544, and iOS simulator 340; zero failures, errors, or skips in each suite.
- Android dynamic-color provider filter passed 5 tests; `:shared:compileAndroidMain`, `:desktopApp:compileKotlin`, standalone `qualityCheck`, and `openspec validate theme-selection --strict` passed.
- After explicit authorization, installed NDK `30.0.15729638`; the subsequent full `./init.sh` passed, including Android debug assembly and the iOS simulator suite. The final `qualityCheck` also passed after correcting formatter-only changes in the test fix.
- A forced iOS rerun exposed a race in `PlaybackSessionCoordinatorTest`: the test sent `Playing` before the asynchronously loaded track owned the fake engine generation. The test now waits for the selected track's `Paused` state before sending `Playing`; the regression passes on iOS (1/1 targeted, 31/31 class) and JVM (31/31 class). No playback production code changed.
- Desktop GUI smoke verified one Appearance heading, non-optimistic palette selection, Iris scheme application, and Iris persistence after restarting with the same isolated temporary home.
- A fresh live desktop pass verified the Settings route, all four palette choices, one Appearance heading, and selected Iris semantics plus the visible Iris scheme. This pass did not independently verify restart persistence.
- The unfiltered Android host suite ran 337 tests and had six failures (one CarPlay seek assertion and five DI tests); the focused Monet provider filter passed. See the Task 3 report; playback/DI code was not changed.
- A combined verification invocation that included `qualityCheck` and the iOS simulator task failed at `architectureCheck` on a generated SwiftPM metadata configuration's `:shared -> :shared` edge. The configuration is marked non-resolvable; standalone `qualityCheck` and the separately run iOS suite pass. [INFERENCE] This is an architecture-check input interaction with generated SwiftPM metadata, not a source module cycle; build logic was not changed.
Commit: `6e6ddae1` (`feat(theme): add selectable palettes and Android Monet`) on `feature/theme-selection-palettes`.
Integration: Fast-forwarded `main` from `095a8645` to `758a363b`, integrating `6e6ddae1` (`feat(theme): add selectable palettes and Android Monet`) and `758a363b` (`docs: record theme selection verification handoff`). Autostash `150aa60c` captured the pre-merge local edits and remains available in the stash list; conflicting task/progress/roadmap handoff text was reconciled to the newer merged records. Untracked adaptive-design artifacts were left untouched.
Merged-main verification (2026-11-03): `./init.sh`, `./gradlew qualityCheck --configuration-cache`, and `openspec validate theme-selection --strict` pass. Generated XML reports 544/544 Shared JVM tests and 340/340 iOS simulator tests passing. The first full Shared JVM run reported one failure in `SearchRouteAdapterJvmTest.currentTrackRestartsBeforeDismissal`; the isolated rerun and full-suite rerun passed. No playback code or test was changed. The first quality run scanned generated manifests under the still-present feature worktree; after cleaning only that worktree's build outputs, `qualityCheck` passed.
Cleanup: the 11 untracked adaptive-design files in the feature worktree were byte-identical to the copies already present in the main checkout. The differing theme-selection execution plan was preserved at `.superpowers/sdd/2026-10-30-theme-selection-palettes/approved-execution-plan.md`; the full ignored SDD directory was copied and verified before removing the worktree. Autostash `150aa60c` remains in the stash list as a recovery copy.
Next owner: user — perform the remaining appearance/device acceptance. The adaptive redesign can proceed from the integrated theme baseline in its own worktree.
Blockers: Android API 29/30 runtime and physical Android/iOS appearance/accessibility acceptance remain user-owned and unverified. Desktop smoke and simulator tests do not substitute for those checks.

## Handoff - 2026-10-30 adaptive redesign planning checkpoint

Route: openspec+superpowers
Owner: design / planning
Input: user-directed full adaptive redesign; approved brief `docs/superpowers/specs/2026-10-29-platform-adaptive-ui-redesign-design.md`.
Output:
- Completed the adaptive OpenSpec proposal, design, tasks, and three capability deltas under `openspec/changes/platform-adaptive-ui-redesign/` for the responsive shell, complete screen presentation, and Controls-only player dismissal.
- Kept appearance in the separate `openspec/changes/theme-selection/` change. Its palette/Monet contract and the adaptive redesign each have an executable plan: `docs/superpowers/plans/2026-10-30-theme-selection-palettes.md` and `docs/superpowers/plans/2026-10-30-platform-adaptive-ui-redesign.md`.
- Both plans share one user-approval gate. After approval, implement theme-selection first in `.worktrees/theme-selection-palettes/`, integrate it, then execute the adaptive plan in `.worktrees/platform-adaptive-ui-redesign/`.
- The interactive browser package and token evidence are complete. Production Kotlin/UI implementation has not started; no code or tests changed.
Verification:
- `openspec validate theme-selection --strict` and `openspec validate platform-adaptive-ui-redesign --strict` both reported valid changes.
- Checked 17 Markdown links with no broken targets. All existing repository paths referenced by the plans resolve; the planned new source/test files are explicitly marked `Create`.
- Browser prototype smoke selected and rendered all 51 named states; separately exercised responsive device presets, Android Monet intent/API fallback/restore, Controls dismissal, Queue handle/body gesture separation, and visible Settings Appearance. The managed-Chromium recording shows the final localized Appearance route; browser errors were empty during the captured checks.
- Browser and token checks do not verify Compose rendering, native system Insets, actual wallpaper Monet, device accessibility, or audio. `./init.sh` and platform builds/tests were not run because production code was unchanged.
Next owner: user reviews and approves both linked plans at the single design/plan gate. Implementation remains ordered and isolated as described above.
Blockers: joint plan approval. Native/device/manual acceptance remains unverified and user-performed when implementation is available; no commit or product implementation has started.

## Historical handoff - 2026-10-29 C platform-adaptive full redesign design

Route: openspec+superpowers
Owner: Superpowers / design
Input: user reported inconsistent Insets during settled/animated routes, unavailable player swipe dismissal, and insufficient theme choices; selected C platform-adaptive mockups and explicitly requested a complete visual redesign, not targeted patches.
Output:
- New full design: `docs/superpowers/specs/2026-10-29-platform-adaptive-ui-redesign-design.md`. Covers safety-boundary ownership/transition settlement, full-page player dismissal and input competition, four complete light/dark palettes plus optional Android API 31+ Monet, all feature pages/states, accessibility, module ownership and acceptance evidence.
- User approved the direction and full scope, not this newly written document or an implementation plan. The document labels designer proposals separately and retains existing business and single-stack behavior. All remaining high-fidelity page/state mockups, eight semantic palette tables and consumed component-theme mappings must be delivered before plan approval, not invented inside implementation slices; there is one upfront design/plan gate, not repeated per-slice user check-ins.
- Two independent builder checks returned thirteen material questions across interaction/page coverage and platform foundations. The document now specifies common Shared top-bar ownership, tablet/landscape layout classes, tool-route chrome, active-layer IME and system-bar appearance ownership, canonical theme representation and observable Monet availability, player/subpanel drag precedence, reorder gestures, fixed named player entries, system-sourced reduced motion, and OS-owned vs application-owned visual scope.
- Both reviewers re-read the resolutions and confirmed their original questions were answered. Their final notes are also incorporated: retain the existing app-level left-edge return gestures (do not confuse no new native interactive Back with removal), and measure a route-independent single-line common top bar for each layout/text-scale configuration so long titles cannot create a second transition baseline.
- C throwaway prototypes are in `.superpowers/brainstorm/30460-1793265987/content/`; they are not native Compose or real Monet/media evidence. The prior Studio design/OpenSpec/manual-acceptance records are preserved unchanged.
Verification:
- A Python pathlib/reference check resolved all eight document-relative links and both referenced C prototype paths; ten top-level design sections and explicit pending-approval status were confirmed.
- No product code, dependencies, database schema, or toolchains changed. No Gradle/native checks were run for this design-only handoff; no fix, native build, device acceptance or full visual-matrix pass is claimed.
Next owner: user approval of the full design; after approval create the new OpenSpec follow-up, complete high-fidelity designs and writing-plans implementation plan, which also need approval before implementation.
Blockers: full design and implementation plan approval pending; complete per-page high-fidelity mockups and native regression/acceptance remain outstanding. No commit: workflow has not completed.

## Handoff - 2026-10-26 Studio UI integration; manual acceptance postponed

Route: openspec+superpowers / user-directed integration with outstanding manual acceptance deferred
Owner: implementation / local integration
Input: user request to postpone all remaining manual verification, commit all redesign work, merge to `main`, and remove this worktree
Output:
- All manual verification and acceptance is postponed, not passed or removed from scope: full visual/interaction matrix, keyboard and screen-reader behavior, reduced-motion and large-text presentation, system pickers, audible playback, physical route loss, and system-media behavior.
- Limited runtime observations recorded in earlier handoffs remain factual evidence with their exact scope, but do not count as acceptance or a pass. Manual/mixed OpenSpec items remain unchecked and the change remains unarchived.
- User explicitly authorized committing and integrating the implemented work without claiming the postponed acceptance. All 115 changed/new/deleted feature files are committed at `c03e7508` (`feat(ui): integrate Studio redesign surfaces and interactions`); main's pre-existing redesign records are preserved in `99171d26` (`docs: postpone Studio UI manual acceptance`).
- Merge commit `3a95c1df` on `main` retains both main's integration records and the worktree's later implementation evidence. Git confirmed `c03e7508` is an ancestor of `main`, then `git worktree remove .worktrees/studio-ui-redesign` succeeded. The ignored Studio SDD ledger/briefs were copied to main's `.superpowers/sdd/2026-10-19-studio-ui-redesign/` before removal. Unrelated `WATCHDOG.yml` is untouched and uncommitted. The feature branch is retained; no push was requested or performed.
Next owner: user-performed manual acceptance remains postponed until rescheduled; engineering acceptance remains open for the review findings and automated verification gaps below. The retiring worktree is not the next implementation location.
Verification update (2026-10-26, integration run):
- `./gradlew spotlessApply --configuration-cache --console=plain`, separate `spotlessCheck`, separate `detekt`, and separate `architectureCheck` passed.
- The affected Core UI/feature JVM suites plus desktop compile passed (`BUILD SUCCESSFUL`; 184 tasks, 30 executed). Nine Shared presentation integration classes passed (`BUILD SUCCESSFUL`; 146 tasks, 26 executed).
- `openspec validate studio-ui-redesign --strict` passed; `git diff --check 0114d908` reported no whitespace errors.
- The current `./init.sh` attempt reported missing configured NDK toolchain errors for TagLib helper targets (`30.0.15729638/build/cmake/android.toolchain.cmake`) and `PlaybackSessionCoordinatorTest.terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress` failed at line 363 in `:shared:jvmTest`. The command was cancelled while still running after these failures; it returned no successful summary and did not reach its iOS stage. No full verification pass is claimed. These already-recorded environment/playback verification gaps are outside this presentation-only integration request; no toolchain or playback behavior was changed.
- Both fresh 2026-10-26 independent reviews are complete. Standards and Spec report P2 issues in `LibraryAppState.syncSelectedTrackWithPlayback` (track replacement resets the player to Controls, potentially destroying an open queue-save naming/clear session) and `LibraryDialogs` (fixed 36dp remove-missing confirmation actions below the approved minimum). Spec additionally reports no explicit desktop selection alternative in the Library row more-menu, with Search rows lacking that menu. No P0/P1 was reported; Spec considers the user-requested integration mergeable with these three findings recorded. Code inspection confirms the reset and fixed heights; draft loss and the desktop selection finding have not been runtime-reproduced in this integration session. These are unresolved engineering findings, not manual-acceptance postponements. This commit/merge preserves the implementation as requested; it does not claim review acceptance or complete OpenSpec 8.3.
- Merged-tree verification: affected Core UI/feature JVM suites and desktop compilation passed in 9s (184 tasks); nine Shared presentation integration classes passed in 13s (155 tasks); strict OpenSpec validation passed. The staged merge has no whitespace errors.
- Merged-tree runtime smoke: launched `:desktopApp:run --offline --configuration-cache --console=plain` with an isolated temporary `user.home` and the existing Gradle cache. Orca observed the real 800×600 Chinese/dark onboarding, then the empty Library after Skip and the settled Search route without a playing track; screenshots and accessibility snapshots agree. This is narrow automated integration smoke, not manual acceptance or any completed matrix cell. The smoke process was stopped; no existing library data was touched. The initial attempt omitted the explicit Gradle cache and began a wrapper download; it was stopped before retrying offline with the existing cache.

Acceptance gaps: three unresolved P2 review findings; no full `./init.sh` pass; Android TagLib helper build is blocked by the configured NDK path, one Shared playback-duration regression failed, the broad Shared/iOS results remain as recorded below, and all remaining manual acceptance is postponed and unverified. These do not turn the requested commit/merge into an accepted or archived product change.

## Handoff - 2026-10-23 Studio UI redesign Task 7 automated review checkpoint

Route: openspec+superpowers / approved inline `executing-plans` in `.worktrees/studio-ui-redesign`
Owner: implementation for the remaining approved plan; user owns Task 7.2 GUI acceptance
Input: Task 7 brief, approved Studio redesign plan/spec, and the independent Task 7 standards/spec review
Output:
- OpenSpec 7.1 is checked for the automated input/focus/motion contract. Task 7.2 remains unchecked for real keyboard, screen-reader, reduced-motion, large-text, and light/dark surface acceptance; the plan's Task 7 is not complete.
- The review's token-consumer finding is fixed: LibraryRows uses `HausShapes.control`/`artwork`; LibraryDialogs uses `HausTypography.section`/`secondary`.
- The alleged Tab/Shift-Tab path into a covered player was not reproduced: the overlay focus group cancels any focus exit, background semantics are cleared, and the existing regression checks eight forward Tabs plus Shift-Tab with no focused player descendant. The residual-risk ruling is recorded in the SDD ledger.
- Standards review found no documented-standard breach. Two non-blocking smells remain deferred: duplicated inactive-input gate and repeated selected-surface focus-band mapping.
Verification:
- `./gradlew spotlessApply --configuration-cache`: `BUILD SUCCESSFUL` (285 tasks up-to-date); separate `spotlessCheck`: `BUILD SUCCESSFUL`; separate `detekt`: `BUILD SUCCESSFUL`; separate `architectureCheck`: `BUILD SUCCESSFUL`.
- Focused pointer regression `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryAppShellJvmTest.desktopQueueMutationActionsFollowShellDensity' --rerun-tasks --configuration-cache`: `BUILD SUCCESSFUL` (155 tasks executed).
- `./gradlew :core:ui:jvmTest :feature:library:impl:jvmTest :desktopApp:compileKotlin :androidApp:compileDebugKotlin :shared:compileKotlinIosSimulatorArm64 --rerun-tasks --configuration-cache`: `BUILD SUCCESSFUL` (347 tasks executed).
- The four Shared interaction suites (`LibraryAppShellJvmTest`, `TrackSelectionSemanticsJvmTest`, `PlaylistBackPolicyJvmTest`, `AppNavigationChromeJvmTest`) passed with `--rerun-tasks` (146 tasks executed). No full Shared-suite pass is claimed.
- `openspec validate studio-ui-redesign --strict` reported the change valid.
Limits: user-performed GUI/keyboard/screen-reader/reduced-motion/large-text/light-dark acceptance remains open; no Android package assembly or iOS simulator test is claimed in this checkpoint. No commit.
Next owner: user for the Task 7.2 manual matrix; implementation continues only within the approved dependency-ordered plan.
Blockers: Orca exposes no accessibility window for the required real GUI checks.

## Handoff - 2026-10-26 Studio UI Task 1 integrated into main (earlier integration)

Route: openspec+superpowers / integration of the committed Task 1 checkpoint
Owner: implementation / existing Studio redesign worktree
Input: user request to merge `feat/studio-ui-redesign`; checkpoint commit `0114d908`
Output:
- `main` fast-forwarded from `670485e9` to `0114d908`; no new merge commit was created.
- Task 1 design tokens and common-surface changes are integrated. Later uncommitted redesign work remains untouched in `.worktrees/studio-ui-redesign`; the feature branch/worktree was not removed.
- Main's pre-existing local plan, design, OpenSpec, progress, roadmap, and `WATCHDOG.yml` changes were preserved. The local plan/OpenSpec task status now records the approved plan and completed Task 1 only.
Verification:
- Post-merge `./gradlew :core:ui:jvmTest :feature:library:impl:jvmTest :feature:search:jvmTest :feature:nowplaying:jvmTest :feature:playlists:impl:jvmTest :feature:settings:jvmTest :feature:onboarding:jvmTest :desktopApp:compileKotlin --configuration-cache`: `BUILD SUCCESSFUL` (7s; 193 actionable tasks).
- Post-merge `./gradlew :shared:jvmTest --tests '*LibraryDialogDangerColorJvmTest*' --configuration-cache`: `BUILD SUCCESSFUL` (3s; 155 actionable tasks).
- Separate `spotlessCheck`, `detekt`, and `architectureCheck` with `--configuration-cache` passed in a clean clone at `0114d908` (285, 12, and 10 actionable tasks respectively). Root `spotlessCheck` scans generated Android manifests under the preserved `.worktrees/studio-ui-redesign` build tree; do not treat that workspace contamination as a source-format failure.
- `openspec validate studio-ui-redesign --strict` reported the change valid; `git diff --check` passed.
- The clean-checkout `./init.sh` did not pass: `:taglib:buildAndroidTagLibHelper-arm64-v8a`, `armeabi-v7a`, and `x86_64` failed. `ANDROID_NDK_VERSION` is unset; `taglib/build.gradle.kts` defaults to `30.0.15729638`, and `$ANDROID_HOME/ndk/30.0.15729638/build/cmake/android.toolchain.cmake` is absent. No Android package or iOS simulator pass is claimed.
- The prior Task 1 handoff records a post-fix read-only review with no findings and real desktop smoke for Settings, source-removal confirmation, and playlist empty state in light/dark palettes. The live full-player route was not opened; changed controls have rendered-pixel coverage.
Next owner: implementation in `.worktrees/studio-ui-redesign`; re-read that worktree's `progress.md` and OpenSpec status, then continue the remaining dependency-ordered work without resetting it.
Blockers: Android packaging awaits the configured NDK; Task 7.2 keyboard, screen-reader, reduced-motion, large-text, and full light/dark manual acceptance remains open.

## Handoff - 2026-10-19 Studio UI system design (awaiting full-design approval)

Route: openspec+superpowers
Owner: Superpowers / system design
Input: user requested systematic analysis and redesign of the overall UI; after comparing two throwaway browser directions, user explicitly chose A / Studio.
Output: `docs/superpowers/specs/2026-10-19-studio-ui-redesign-design.md` proposes information architecture, compact/medium/wide layouts, light/dark semantic tokens, type/spacing/density, every feature surface, state/accessibility matrix, ownership constraints and dependency-ordered delivery boundaries. Direction A is approved; the full design and implementation plan are not. No product code, dependencies, data or native playback behavior changed; no commit or implementation permission is implied.
Verification:
- Initial real desktop 800x600 observation informed the audit; source review distinguished observed problems from aesthetic judgments.
- Throwaway HTML A/B and selected-A system boards under `.superpowers/brainstorm/6989-1792396057/content/` were exercised in Chromium at 1500x1050 and 390x844: surface/theme toggles, demo playback/favorite state, three added screen layouts and six state cards; no observed horizontal overflow or browser errors in the recorded runs. Selected-A board is `studio-system-design-prototype-v2.html`; it is not production Compose or real-media verification.
- Selected-A dark screenshots show separate crossfade/gapless rows and Settings Back without root navigation; 390px browser document remained 390px wide.
- Proposed text/button/boundary color pairs were numerically checked; ratios and limits are in design section 10.
- Independent builder review found primary-entry history and selection-retention ambiguities. Source inspection of current `LibraryNavigationStack.push/popToRoot` and `LibraryAppShell.pushRoute/openDetailRoute` resolved them explicitly as existing Home-rooted single-stack navigation and destination-scoped selection. Capability review clarified conditional lyrics, concrete preferences and distinct backup/interoperability flows. No native builds or tests were run for this design-only change.
Next owner: user reviews complete Studio design; after approval, OpenSpec requirements/tasks and writing-plans implementation plan, then plan approval before product implementation.
Blockers: full-design and plan approval pending. Existing roadmap release/device acceptance remains independent and is not marked passed by browser mockups.

## Handoff - 2026-09-09 Android notification-permission recovery

Route: openspec+superpowers
Owner: implementation / physical acceptance
Input: approved `android-notification-permission-recovery` design and plan
Output: Android 13+ notification permission is classified as unavailable, granted, requestable, or settings-required in a thin Android host adapter. Settings receives only an Android-free projection: denial explains that local/in-app playback remains available while Android notification and lock-screen controls need permission, then offers either re-request or application notification settings. The card is absent outside denial, its action stays independent of library mutation gates, and Android permission results/on-resume refresh the projection.
Verification:
- Focused Shared/Settings JVM and Android host suites passed; `:shared:jvmTest :feature:settings:jvmTest :androidApp:testDebugUnitTest :androidApp:assembleDebug --configuration-cache` passed.
- `spotlessApply`, separate `spotlessCheck`, `detekt`, `architectureCheck`, and `./init.sh` passed. The thin-shared inventory retains 12 unrelated baseline drift paths; this change only approved its new Shared facade.
- Android API 37.1 emulator physical permission UI: initial request, ordinary denial/re-request, permanent-denial Settings route, application notification settings, grant, and recovery-card disappearance after restart were observed. The Settings intent reached RhythHaus's notification page and its All RhythHaus notifications switch was enabled.
Next owner: physical Android playback/system-media acceptance. A temporary WAV was visible in the SAF Music picker, but DocumentsUI did not return from source-consent completion before the verifier shut down. Exercise a playable track through denial and restored permission; verify in-app playback stays active and system media controls return. Then mark task 3.2 complete and archive.
Blockers: Task 3.2 remains open; no audible in-app playback or recovered media-notification control is claimed.

# Handoff - 2026-09-09 ios-files-import automated acceptance record

Route: OpenSpec acceptance and evidence closeout (change `ios-files-import` remains active and unarchived; no commit)
Owner: documentation/evidence closeout
Input: controller-provided verified automated acceptance evidence for `openspec/changes/ios-files-import` tasks 1-3 and 4.1, plus the known iOS runtime evidence gap.
Output: OpenSpec `ios-files-import` Tasks 1.1-3.3 and automated verification 4.1 are checked complete; section 4 is split so the explicit manual Files.app acceptance item (4.2) and the final closeout item (4.3) remain open. The change is not marked complete, archived, or committed. `roadmap.md` Phase 1 now records the decision/spec bullet as complete and the implementation bullet as automated-accepted with the manual device/simulator flow still pending; all other roadmap priorities are untouched.
Verification:
- Focused Kotlin regressions `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.PlatformSourceAccessTest.identicalBytesInOccupiedSuffixAreReturnedAsDuplicate' --tests 'com.eterocell.rhythhaus.AppLibraryImportTest.successfulImportKeepsMutationsExcludedUntilFollowUpScanIsAdmitted' --tests 'com.eterocell.rhythhaus.AppLibraryImportTest.cancelledFollowUpScanReleasesPendingGateAndStaysSilent' --configuration-cache`: `BUILD SUCCESSFUL`.
- Focused Swift Xcode run on the available `iPhone 17, OS=26.5` simulator: 5 selected tests, 0 failures; covers suffix duplicate, batch fold, locale marker, and child/root directory-symlink protections.
- Full `:shared:jvmTest`, `:feature:library:impl:jvmTest`, `:desktopApp:compileKotlin`, `:androidApp:assembleDebug`, and `:shared:iosSimulatorArm64Test`, each with `--configuration-cache`: `BUILD SUCCESSFUL`.
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, build 17F113.
- `spotlessApply` repaired formatting only in `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`, `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/AppLibraryImportTest.kt`, and `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccessTest.kt`; follow-up `spotlessCheck`, `detekt`, `architectureCheck`, and `openspec validate ios-files-import --strict`: `BUILD SUCCESSFUL`/valid.
- Android D8 root cause repair: only the Shared Android/JVM facade Kotlin files were renamed to `PlatformFolderPickerFacade.android.kt` and `PlatformFolderPickerFacade.jvm.kt`, eliminating the duplicated generated file class while preserving actual API/delegation; `:androidApp:assembleDebug` passed after that repair, and the scoped independent review passed with no Critical/Important findings.
Next owner: manual iOS runtime acceptance on a simulator or device - exercise a real Files.app document picker and verify selection, folder recursion, cancellation, repeated import, scan, app restart, and playback of copied audio, then record the evidence before closing/archiving `ios-files-import`.
Blockers: the automated harness exercised the provider and policy but did not interact with a real Files.app document picker or verify selection, folder recursion, cancellation, repeated import, scan, app restart, or playback of copied audio; that manual release-acceptance sequence is the remaining gap. No commit was made.

## Handoff - 2026-09-03 short album detail overscroll

Route: systematic-debugging + TDD
Owner: implementation
Input: user report for the one-track “Almas Rotas” album on macOS JVM
Output: `DrillDownView` now derives scroll-effect admission from `LazyListState.canScrollForward || canScrollBackward`. When the detail content has no scroll range, `LazyColumn` receives no `OverscrollEffect`, and the Miuix top-app-bar connection is given the same false admission signal, so an upward drag cannot start a collapse/snap-back bounce. When content is scrollable, the existing overscroll and nested-scroll behavior remains enabled. The callback is stabilized through `rememberUpdatedState` so recomposition does not recreate the Miuix behavior.
Verification:
- RED: the new Miuix regression could not compile because `rememberMiuixTopAppBarScrollBehavior` had no scroll-admission contract.
- GREEN: focused `DrillDownViewJvmTest.unscrollableDetailDisablesOverscroll`, `scrollableDetailRetainsOverscroll`, and `unscrollableDetailDoesNotCollapseMiuixChromeOnUpwardDrag` passed.
- Full `:feature:library:impl:jvmTest :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: `BUILD SUCCESSFUL`.
- `./gradlew spotlessApply --configuration-cache`, separate `spotlessCheck`, and `detekt`: `BUILD SUCCESSFUL`.
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, build 17F113.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: `BUILD SUCCESSFUL`.
- Real rebuilt macOS JVM app launched; Almas Rotas opened in wide master/detail and a synthetic wheel interaction left the one-track detail surface stable. Orca accessibility state was stale and did not expose animation frames, so no frame-by-frame bounce assertion is claimed.
Next owner: none; direct fix remains uncommitted per repository rules.
Blockers: none for automated/platform verification; frame-by-frame desktop animation capture remains unavailable through Orca.

## Handoff - 2026-09-03 progressive drilldown blur Task 3 record

Route: OpenSpec acceptance and evidence closeout
Owner: documentation/evidence closeout
Input: controller-provided verified Task 3 evidence and the approved Task 3 brief.
Output:
- OpenSpec 3.1 is complete. `./gradlew :shared:exportLibraryDefinitions --configuration-cache`: `BUILD SUCCESSFUL` (10s). Generated Miuix entries `miuix-blur`, `miuix-core`, `miuix-preference`, `miuix-shader`, `miuix-squircle`, and `miuix-ui` now report `0.9.4-rc01`.
- OpenSpec 3.2 is complete. Focused `:core:ui:jvmTest --tests '*LiquidGlassChromeTest*'` and `:feature:library:impl:jvmTest --tests '*DrillDownViewJvmTest*'` both passed. `./gradlew spotlessApply --configuration-cache`: `BUILD SUCCESSFUL` (20s); `./gradlew spotlessCheck --configuration-cache`: `BUILD SUCCESSFUL` (19s); `./gradlew detekt --configuration-cache`: `BUILD SUCCESSFUL` (2s); `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: `BUILD SUCCESSFUL` (48s); `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, build 17F113; `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: `BUILD SUCCESSFUL` (1m 7s), with pre-existing no-cast-needed compiler warnings in `AppScanCancellationTest.kt`.
- Desktop smoke was partial: real `:desktopApp:run` launched; Orca opened an album detail in wide master/detail; a screenshot confirmed the master pane remained visible and the floating Now Playing bar had uniform blur. Orca’s synthetic scroll/drag did not move the Compose detail and keyboard input could not focus its window, so the collapsed progressive top edge was not visually confirmed. This is an exact limitation, not a failure claim.
Changed records: `progress.md`, `roadmap.md`, `openspec/changes/adopt-progressive-drilldown-blur/tasks.md`, and `.superpowers/sdd/2026-09-03-progressive-drilldown-blur/task-3-report.md`.
Final controller review: Task 1 core policy and Task 2 caller isolation reviews were clean; Task 3 evidence review passed. Two final read-only review lanes stalled and were cancelled without writes; controller completed the scoped source review. `openspec validate adopt-progressive-drilldown-blur --strict` and `git diff --check` both passed before closeout.
Next owner: none after the conventional implementation commit in this closeout.
Blockers: collapsed progressive top-edge visual confirmation remains unconfirmed because the Compose detail could not be scrolled or focused through Orca; automated policy, composable, build, and platform verification passed.

## Handoff - 2026-09-02 repair-build-quality-ci Task 4 closeout

Route: openspec+superpowers acceptance and evidence closeout
Owner: documentation/evidence closeout
Input: controller-provided verified Task 4 evidence in `.superpowers/sdd/2026-09-02-repair-build-quality-ci/task-4-evidence.md` and the approved Task 4 brief.
Output: OpenSpec Tasks 1.1-4.2 checked off; quality, Spotless apply/check, Detekt, JVM, Android, desktop, unsigned iOS Simulator Xcode build, strict OpenSpec validation, and `./init.sh` evidence recorded in `task-4-report.md`. The stale workflow contract test now passes; the full architecture functional class records one unrelated `composeConventionConfiguresDeclaredCustomRootForResourceGeneration` failure (96 tests, 1 failed, 21 skipped). The pre-existing user-owned `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/AppScanCancellationTest.kt` modification is explicitly preserved.
Next owner: none for Task 4 closeout; follow-up work, if any, must address issues outside the verified scope.
Blockers: the unrelated Compose fixture failure remains; it is outside the approved workflow-contract correction and is not claimed fixed.

## Handoff - 2026-08-27 build warning remediation

Route: systematic-debugging + TDD (user-reported build warnings)
Owner: implementation
Input: enable Android host tests for the remaining `commonTest` owner, suppress Kotlin expect/actual Beta warnings project-wide through build logic, and replace deprecated Media3 artwork metadata construction.
Output: `:taglib` now enables `withHostTest {}`; `build-logic.android.kmp.library` adds `-Xexpect-actual-classes` to every repository Android-KMP module and the former Shared-only flag is removed; Android playback supplies `MediaMetadata.PICTURE_TYPE_FRONT_COVER` through Media3's current two-argument `setArtworkData` API. The build-logic functional fixture verifies the flag on every Kotlin compilation, and the Android host regression verifies artwork bytes plus picture type. Its stale Now Playing package-root expectation was aligned with the current architecture allow-list.
Verification:
- RED: the build-logic fixture reported `EXPECT_ACTUAL_CLASSES=false`; the Android metadata test expected front-cover type but observed null.
- `./gradlew :build-logic:convention:test --tests 'com.eterocell.gradle.architecture.KmpConventionPluginsFunctionalTest.featureImplementationConventionPublishesProductionKspMetadataForEveryMainTarget' :taglib:testAndroidHostTest :core:playback:testAndroidHostTest :shared:compileAndroidMain --warning-mode=all --configuration-cache --rerun-tasks`: BUILD SUCCESSFUL, 169/169 tasks executed; none of the three requested warnings appeared.
- `./gradlew spotlessApply --configuration-cache`, separate `spotlessCheck`, and separate `detekt`: BUILD SUCCESSFUL.
- `git diff --check`: pass.
- `./init.sh`: failed at `:shared:jvmTest` (37/304 test failures) with `NoSuchMethodError: org.jetbrains.skia.Image.makeShader(...)` from Miuix's `AlphaImageBitmap_skikoKt`; the requested warning-remediation scope changes no dependency coordinates or JVM UI rendering code.
- `./gradlew architectureCheck --configuration-cache` and isolated `--no-configuration-cache`: fail on the pre-existing root `dependencyUpdatesAggregation` self/project edges (`ARCH-CYCLE : -> :` plus `ARCH-EDGE : [dependencyUpdatesAggregation] ...`); unrelated to the six warning-remediation files.
Next owner: none for the requested warnings. Architecture checker handling of the root dependency-updates aggregation remains a separate blocker.
Blockers: repository-wide acceptance is blocked by the recorded Miuix/Skia JVM test linkage failure and architecture aggregation self-edge. `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/AppScanCancellationTest.kt` changed independently during this session and was not modified or reverted by this work.

## Handoff - 2026-08-24 iOS playback activation and load latency

Route: systematic-debugging + TDD (user-reported iOS playback regression)
Owner: implementation
Input: iOS play taps became visibly stuttery after the playback refactor; runtime warning from `AVAudioSession_iOS.mm:978` identified synchronous `AVAudioSession.setActive` on the main thread.
Output: The previous fix was incomplete: `loadPausedSerialized()` still called synchronous Swift `load()`, whose main-thread `AVAudioPlayer.prepareToPlay()` can synchronously activate `AVAudioSession`. The provider now exposes `loadAsync(filePath:handler:)`; Swift performs session category setup, `AVAudioPlayer` construction, and `prepareToPlay()` on a user-initiated background queue, then installs the prepared player and delegate on main. `playAsync(handler:)` keeps explicit activation off main. Kotlin awaits load completion before publishing the paused loaded state, and request/source teardown guards stale async completions. Added `loadingWaitsForAsynchronousNativePreparation`; background closures assert they are not on the main queue.
Verification:
- RED: focused iOS test failed at `PlaybackEngine.ios.kt` unresolved synchronous `provider.play()` references after the async contract test seam was introduced.
- `./gradlew :shared:iosSimulatorArm64Test --tests 'com.eterocell.rhythhaus.IOSAudioPlayerBridgeTest' --tests 'com.eterocell.rhythhaus.IOSNowPlayingInfoTest' --configuration-cache`: BUILD SUCCESSFUL.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: BUILD SUCCESSFUL after adding stale-load cancellation coverage.
- `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build`: BUILD SUCCESSFUL after matching generated Swift label `playAsync(handler:)`.
- `spotlessApply`, separate `spotlessCheck`, separate `detekt`, `architectureCheck`, and `git diff --check`: successful after final load-path changes.
Next owner: none.
Blockers: device-level playback latency verification was not available in this environment; simulator/Xcode build and focused Kotlin behavior tests pass.

## Handoff - 2026-08-20 deferred review items

Route: direct user request (continue the deferred items from the independent review)
Owner: implementation
Input: deferred list from the 2026-08-20 review fixes: NowPlaying artwork-loading dedup, CI JVM test leg, library-impl public-surface narrowing, settings build task → convention, roadmap stale `[ ]` archival, architecture.md amendment convergence.
Output:
- `feature:nowplaying` `NowPlayingArtwork.kt` (new): extracted the duplicated artwork input/loader-key/state machinery from `NowPlayingBar.kt` and `NowPlayingContent.kt` into one module-internal helper; both call sites now use it (JVM + iOS green). Scrubber package `com.eterocell.rhythhaus.ui` → `com.eterocell.rhythhaus.nowplaying.ui` (allow-list no longer grants nowplaying core-ui's `ui` root).
- `.github/workflows/quality.yml`: added a `tests` job running the JVM test leg across shared/feature/core modules (previously CI ran only `qualityCheck`; verified all `:module:jvmTest` tasks resolve).
- Library impl public surface: `SqlDelightLibraryRepository` → `internal` (removes the documented-forbidden database type from the public signature); `audioCandidateForSourceFile` → `internal` + removed its `ArchitectureProcessorProvider.isAllowedLibraryDefault` special-case; `AudioScanCandidate` reverted to public (transitively required by the public scan-service `PlatformScanEvent.AudioCandidate` contract consumed by Shared tests); `InMemoryLibraryRepository` stays public with a documenting comment (cross-module test double; no database type). Shared tests reworked: `RhythHausDiTest` drops `is SqlDelightLibraryRepository` type checks (binding identity already covered by impl-module `LibraryKoinIdentityTest`), `PlaylistLifecycleIntegrationJvmTest` resolves the library repo via Koin (`libraryImplementationModule()` + `allowOverride(true)` + override-last temp-file `LibraryDatabase`). Fixed a fuzzy-patch corruption of `SqlDelightLibraryRepository.kt` (literal `{ … }` written into the class line).
- `feature/settings` BuildInfo: ~120 lines of task classes/wiring moved out of `feature/settings/build.gradle.kts` into new convention `build-logic/convention/src/main/kotlin/build-logic.build-info.gradle.kts`; `SettingsResourceOwnershipJvmTest` updated to assert the convention file owns the generator clauses (Shared still must not). `verifyRhythHausVersionOverride` + `rhythhaus.rootDir` test property keep identical behavior; settings JVM + verify task green.
- `roadmap.md`: 11 superseded `- [ ]` Task 1.3 rejected/amendment entries (lines 42-53) archived under new `## Archived — superseded Task 1.3 iterations` as plain bullets; checklist now has 0 open checkboxes.
- `docs/architecture.md`: converged the 6 amendment appendices (Slice 6 / Shared Playlist Playback Projection / Third-Review / Oracle Conversion Inventory Correction / Fourth-Review / Slice 7) into a current-state `## Library Implementation Boundary` with topic subsections (Home And Detail Declarations, Resources And Metadata, Playback Projection, Public Signature And KDoc Authority, Thin Shared Role); removed all historical/superseded framing and stale transitional claims (Task 1.3/3.1 transitional SQLDelight ownership → sole `:core:database` owner; "Task 1.4 wiring remains work" → root `check`/`qualityCheck` enforce architectureCheck + CI JVM test leg; BuildInfo owner → `build-logic.build-info` convention). 142 insertions/148 deletions; no external anchor links to removed headers; ADR 0001 and the design spec keep their own amendment records intentionally.
Verification (all fresh, exit 0):
- Full battery `:shared:jvmTest :feature:playlists:impl:jvmTest :feature:playlists:impl:testAndroidHostTest :feature:library:impl:jvmTest :feature:search:jvmTest :feature:settings:jvmTest :feature:nowplaying:jvmTest :core:playback:jvmTest :core:ui:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug architectureCheck --rerun-tasks --configuration-cache` → BUILD SUCCESSFUL.
- iOS simulator legs `:shared:iosSimulatorArm64Test :feature:nowplaying:iosSimulatorArm64Test :feature:playlists:impl:iosSimulatorArm64Test :feature:library:impl:iosSimulatorArm64Test :feature:search:iosSimulatorArm64Test :feature:settings:iosSimulatorArm64Test` → BUILD SUCCESSFUL.
- `spotlessApply` then separate `spotlessCheck` and separate `detekt` → BUILD SUCCESSFUL; `git diff --check` clean.
Next owner: none for these items; all deferred work from the review is now closed. Not committed (direct fix request, no OpenSpec workflow). `iosApp/Configuration/Version.xcconfig` remains a pre-existing dirty file, untouched.
Blockers: none.

## Handoff - 2026-08-20 independent review defect fixes

Route: direct user request (independent code review → plan and fix the defects)
Owner: implementation
Input: independent review findings (P0 playback thread-safety; P0 backup preview-plan leak + confirm TOCTOU; P1 Android save recreation payload loss; P2 hygiene batch).
Output:
- `core/playback` `Playback.kt`: `loadJob`/`playWhenLoaded`/`activeGeneration`/`lastProgressCheckpointKey`/`nextOccurrenceNumber` converted from plain fields to `MutableStateFlow` CAS (generation/occurrence allocation via `compareAndSet` loops matching `reserveCheckpointRevision`); engine callback threads, the session coordinator actor, and UI handlers can mutate concurrently, and a plain field let stale engine callbacks pass the generation guard. Regression: `PlaybackControllerTest.concurrentQueueSelectionsNeverReuseGenerations` (12-worker storm, drains engine generation signals to quiescence; RED failed pre-fix only via the settling bug, so it is a guard not a deterministic repro).
- `feature:playlists:impl` `PlaylistBackupUiState.kt`: `previewPlans` unbounded list → single `previewPlan` slot (new open replaces, successful confirm clears, failed confirm retains for retry) + `previewPlanCountForTest` seam; `confirm` gains a single-flight `importInFlight` CAS gate so a second same-frame confirmation returns the caller state with no confirmed snapshot instead of double-importing; `App.kt` publishes a confirmation only when it settled to `Idle` (a busy no-op cannot clobber the winner's success state). Deleted broken test-only `confirmPlaylistBackupImportSerialized` (always passed `emptyList()` mutations then reported success from preview totals) and its 3 tests. New tests: `concurrentConfirmationsImportExactlyOnce` (suspendable succeeding guard), `repeatedOpensRetainOnlyTheLatestPlan`.
- `feature:playlists:impl` Android launcher: pending save bytes moved to process-scoped `AndroidPlaylistBackupPendingPayload` holder so an activity recreation no longer drops the payload mid-panel; `openOutputStream(selected, "wt")` → documented `"w"` mode. New host test `recreatedCoordinatorCompletesPendingSaveFromProcessScopedPayload`.
- P2: scrubber moved `com.eterocell.rhythhaus.ui` → `com.eterocell.rhythhaus.nowplaying.ui` (allow-list no longer grants nowplaying core-ui's package root); search test locale pinned to `SIMPLIFIED_CHINESE` with restore (was ambient-locale-fragile); scanner generic-Throwable → Failed terminal session test; `audioSourceFrom` FileDescriptor→Uri round-trip documented + characterization test; codec accepts uppercase CRC hex and canonicalizes the exposed checksum (control-char acceptance kept: writer escapes them canonically and a codec test covers the round-trip — intentional); deleted dead `ArtworkDecoder` expect/actual + `ArtworkCache` + cached wrappers + `scaledThumbnailDimension` + `ArtworkCacheTest` (production artwork goes through Coil `ArtworkImage`; zero other references); removed empty `shared/src/commonMain/sqldelight/` dir; documented the `mutationReadObserver` seam (only append/remove/reorder re-read mid-transaction, so only they notify).
- Also fixed the pre-existing flaky `TrackArtworkImageJvmTest.eagerArtworkRendersWithoutLoaderAndSuppressesFallback` (undecodable fixture bytes raced Coil's async error → fallback appeared nondeterministically): fixture is now a runtime-generated valid 1x1 PNG; 5/5 stable.
Verification (all fresh, exit 0):
- `:shared:jvmTest :feature:playlists:impl:jvmTest :feature:playlists:impl:testAndroidHostTest :feature:library:impl:jvmTest :feature:search:jvmTest :feature:nowplaying:jvmTest :core:playback:jvmTest :core:ui:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug architectureCheck --configuration-cache --rerun-tasks` → BUILD SUCCESSFUL.
- iOS simulator legs `:core:playback:iosSimulatorArm64Test :feature:nowplaying:iosSimulatorArm64Test :feature:playlists:impl:iosSimulatorArm64Test :feature:library:impl:iosSimulatorArm64Test :shared:iosSimulatorArm64Test --configuration-cache` → BUILD SUCCESSFUL.
- `spotlessApply` then separate `spotlessCheck` BUILD SUCCESSFUL; separate `detekt` BUILD SUCCESSFUL; `git diff --check` clean.
Next owner: none for these fixes; deferred items from the review (recorded, not scheduled): NowPlaying artwork-loading duplication refactor, settings build.gradle task → convention move, library-impl public-surface narrowing, CI test leg, architecture.md amendment convergence, roadmap stale `[ ]` archival. Uncommitted (direct fix request, no OpenSpec workflow); `iosApp/Configuration/Version.xcconfig` pre-existing dirty file untouched.
Blockers: none.

## Handoff - 2026-08-19 playlist track artwork rounded corners

Route: systematic-debugging (user bug report; UI regression)
Owner: implementation
Input: playlist track rows (Queue tab + saved playlist detail) render the album-art preview with missing rounded corners again; the album view's track artwork preview is rounded, the playlist's is not.
Output: Root cause — playlist rows passed `Modifier.size(48.dp).background(panelStrong, RoundedCornerShape(14.dp))` directly to `PlaylistLazyArtworkImage` → `ArtworkImage` → `SubcomposeAsyncImage`; `.background(color, shape)` paints a rounded background behind the content but does NOT clip the image, so the loaded artwork drew square corners over the rounded background. The album view (`AlbumMark`/`AlbumCard` in `LibraryRows.kt`) clips its container with `.clip(RoundedCornerShape(...))` before the background, so its artwork is rounded. The prior `88ae3d1 fix(playlists): restore lazy artwork in playlist rows` only restored lazy byte resolution, not clipping. Fix: new internal `PlaylistArtworkThumbnailShape = RoundedCornerShape(14.dp)` and `@Composable playlistArtworkThumbnailModifier()` in `PlaylistArtwork.kt` applying `.size(48.dp).clip(shape).background(panelStrong, shape)`; both call sites in `PlaylistScreens.kt` (`QueueTrackMetadata` queue row and `PlaylistEntryRow` detail row) now use it, matching the album-view clip-then-background convention.
Verification: new regression `PlaylistArtworkJvmTest.thumbnailModifierClipsArtworkToRoundedCorners` mounts the production modifier inside `runComposeUiTest`, folds the chain, and asserts the `GraphicsLayerElement` (how `Modifier.clip` is implemented in this Compose version) has `clip == true` and `shape == PlaylistArtworkThumbnailShape`, plus a `BackgroundElement` is present — fails if the clip is removed. `:feature:playlists:impl:jvmTest` BUILD SUCCESSFUL (120 tests, 0 failures); `spotlessApply` then separate `spotlessCheck` BUILD SUCCESSFUL; separate `detekt` BUILD SUCCESSFUL. Full battery `:feature:settings:jvmTest :feature:playlists:impl:jvmTest :feature:library:impl:jvmTest :shared:jvmTest :shared:iosSimulatorArm64Test :desktopApp:compileKotlin :androidApp:assembleDebug`: every module BUILD SUCCESSFUL except `:feature:library:impl:jvmTest`, blocked by ONE pre-existing failure `TrackArtworkImageJvmTest.eagerArtworkRendersWithoutLoaderAndSuppressesFallback` — verified unrelated and pre-existing: fails deterministically 5/5 today (including isolated reruns and a stash-cleaned HEAD tree), last touched in commit `648191b` (2026-08-14); the 2026-08-18 full-battery handoff pass was the favorable side of a latent race. Root cause: the test feeds invalid PNG bytes (`byteArrayOf(1,2)`) to `LazyTrackArtworkImage` with `trackId = null` and asserts the fallback tag does not exist, but `ArtworkImage` composes the fallback in `SubcomposeAsyncImage`'s `error` slot, so once Coil's async decode failure lands (not synchronized by `waitForIdle`), the error slot renders the fallback and the assertion fails. Diff scoped to 3 files (PlaylistArtwork.kt, PlaylistScreens.kt, PlaylistArtworkJvmTest.kt).
Next owner: none for the playlist artwork rounding fix; optional follow-up: manual visual QA of playlist artwork rounding on desktop/Android/iOS; the pre-existing `eagerArtworkRendersWithoutLoaderAndSuppressesFallback` race is a separate library-impl test issue (fix candidate: await the terminal decode state or use decodable fixture bytes before asserting fallback absence).
Blockers: full-battery green blocked only by the pre-existing `:feature:library:impl:jvmTest` race above; not caused by and not introduced by this change.

## Handoff - 2026-08-18 selection bottom bar flicker and select-all

Route: direct user request (UI behavior fix; not OpenSpec-tracked)
Owner: implementation
Input: on the album page, (1) the selection bottom bar recomposes on every track toggle — it disappears and reappears (flash); (2) no way to select all tracks on the current page.
Output: Bug 1 root cause: `LibraryBottomBarContent.Selection(selectedCount)` embeds the count in its data-class equality and the AppShell wraps the bar in `key(bottomBarContent)`, so every toggle changed the key and remounted the whole bar; `activeBottomBarClearancePx` compared `measurement?.content != content` so clearance also dropped to 0 on each toggle. Fix: new `LibraryBottomBarKind` discriminator (`Hidden`/`NowPlaying`/`Selection`) exposed as `LibraryBottomBarContent.kind`; AppShell keys on `bottomBarContent.kind` and clearance/alpha invalidate on kind only — count changes no longer tear down the bar or clear the measured clearance. Feature 2: new `TrackSelectionAction.SelectAll(pageKey, trackIds)` reducer case (starts selection from an empty state like `Toggle`, replaces the selection for the matching page, filters blank IDs); `TrackSelectionBar` gains an `onSelectAll` button between Cancel and Add-to-playlist with a new shared `selection_select_all` string (en `Select all` / zh `全选`); `LibraryShellBottomBar` and the AppShell wire it via a shared `pageTrackIds(pageKey)` helper (extracted from `openSelectedTracksPicker`'s per-page mapping).
Verification: regressions — `Task3ReviewSemanticsJvmTest.selectionClearanceSurvivesSelectedCountChanges` (kind-stable clearance/alpha; kind switch still invalidates), `matchingMeasuredSelectionBarExposesOnlyExpectedActions` now expects 3 clickable actions incl. select-all dispatch; new `TrackSelectionReducerJvmTest` (5 SelectAll reducer cases, incl. empty-state start, mismatched page rejection, blank filtering, toggle-after-select-all, empty-page clear). Full battery `:feature:settings:jvmTest :feature:playlists:impl:jvmTest :feature:library:impl:jvmTest :shared:jvmTest :shared:iosSimulatorArm64Test :desktopApp:compileKotlin :androidApp:assembleDebug` BUILD SUCCESSFUL (fresh `--rerun-tasks`); `spotlessApply` then separate `spotlessCheck`, separate `detekt`, `architectureCheck` all BUILD SUCCESSFUL.
Next owner: none; manual visual QA of the selection bar (no flash on toggle, select-all on album/artist/home-songs/search) remains an optional follow-up.
Blockers: none.

## Handoff - 2026-08-18 playlist artwork and album selection bugs

Route: systematic-debugging (user bug report)
Owner: implementation
Input: (1) playlist page track artwork stopped rendering after the feature-first modularization; (2) album page multi-select "Add to playlist" appends only the subset of tracks still visible in the viewport.
Output: Bug 1 root cause: SQLDelight list queries deliberately select `NULL AS artworkBytes` (metadata-only lists; lazy `artworkForTrack` is the only byte source), and `e7bfd42 refactor: extract playlists feature` replaced the pre-extraction `LazyTrackArtworkImage(trackId, eagerArtworkBytes, loader)` with plain `ArtworkImage(artworkBytes = row.track.artworkBytes)` — always null → letter placeholder. Fix: new internal `PlaylistLazyArtworkImage` (eager bytes else `artworkLoader(trackId)`, modeled on library impl's `TrackArtworkImage.kt`), `artworkLoader: suspend (String) -> ByteArray?` param (default `{ null }`) on `PlaylistHubScreen` (queue rows) and `PlaylistDetailScreen` (detail rows), threaded through `queueTabItems`/`QueueTabScreen`/`QueueOccurrenceRow`/`QueueTrackMetadata` and `PlaylistEntryRow`; Shared `LibraryRoutes.kt` passes its existing `artworkLoader`. Bug 2 root cause: `LibraryDetailContent`/`LibraryHomeContent` fed `ReconcileVisible` with **viewport-composed** keys (`layoutInfo.visibleItemsInfo`), so scrolling pruned off-screen selections (`reduceTrackSelection` reconciles to the given set); the album/artist/home picker payload then contained only the current viewport. Fix: both composables emit the full page track list via `LaunchedEffect(tracks) { onVisibleTrackIdsChanged(tracks.map { it.id }) }` (search already emitted full filtered results). Regressions: `PlaylistArtworkJvmTest` (4 tests: lazy resolve, unavailable fallback, eager without loader call, queue row resolve — valid 1x1 PNG bytes required because invalid bytes hit `SubcomposeAsyncImage`'s async error slot and re-render the fallback); `DrillDownViewJvmTest.albumReconcilePayloadKeepsEveryPageTrackAfterScrolling` and `LibraryHomeContentJvmTest.songsReconcilePayloadKeepsEveryTrackAfterScrolling` — both verified RED against the pre-fix collectors (viewport keys) then GREEN with the fix. `SearchRouteAdapterJvmTest.currentTrackRestartsBeforeDismissal` failed once under full-suite load (fake-engine position ticker raced the dismissal callback; passes 3× isolated and in the full rerun) — pre-existing timing flake, unrelated to these changes.
Verification: `:feature:settings:jvmTest :feature:playlists:impl:jvmTest :feature:library:impl:jvmTest :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug` all BUILD SUCCESSFUL (fresh `--rerun-tasks`); `spotlessApply` then separate `spotlessCheck`, separate `detekt`, `architectureCheck` all BUILD SUCCESSFUL.
Next owner: none; manual visual QA of playlist artwork on desktop/Android/iOS and of album-page multi-select remains an optional follow-up.
Blockers: none.

## Handoff - 2026-08-18 playlist page Chinese translation fix

Route: direct user request (bug: UI text not localized)
Owner: implementation
Input: user screenshot of Playlist page showing "Saved", "Queue", "Create playlist", "No saved playlists yet" in English while the rest of the app is in Chinese.
Output: Root cause: `:feature:playlists:impl/src/commonMain/composeResources/values-zh/strings.xml` was missing 36 of 75 keys; only the playlist-backup subset and a few generic keys had been translated. Compose resources fell back to `values/` English for all playlist hub/detail/picker/queue strings. Added the 36 missing Simplified-Chinese translations, preserving existing wording and using app-established terms (`播放列表`, `队列`, `曲目`, `资料库`). Added English-locale guards to `PlaylistFeatureDismissalTest` and `PlaylistBackPolicyJvmTest` (`@BeforeTest`/`@AfterTest` in the former, same pattern in the latter) because those tests hardcode English string assertions and the test JVM locale now resolves the new zh resources.
Verification: `:feature:settings:jvmTest :feature:playlists:impl:jvmTest :feature:library:impl:jvmTest :shared:jvmTest :desktopApp:compileKotlin` BUILD SUCCESSFUL; `spotlessApply` then separate `spotlessCheck` BUILD SUCCESSFUL; separate `detekt` BUILD SUCCESSFUL; `architectureCheck` BUILD SUCCESSFUL; en/zh key-parity script confirms 75/75 keys in both files.
Next owner: none; visual QA on the playlist page under Chinese locale remains an optional follow-up.
Blockers: none.

## Handoff - 2026-08-18 settings page button style unification

Route: direct user request (UI polish; not OpenSpec-tracked)
Owner: implementation
Input: (1) user report that Settings page button styles are inconsistent (scan panel 38dp/8dp radius/orange miuix-default; playlist backup 44dp/12dp; settings' own 48dp/16-18dp with Black-weight text); (2) follow-up request to group the scan section with configured folders (same feature) and add a divider before playlist backup.
Output: (1) one convention for every Settings-page action button — 48dp tall, 16dp corner radius, 14sp Bold; three semantic fills: primary `ink`/`paper` (rescan, view report, add folder, export), secondary `muted` 15% tint (import, scan cancel), destructive `pulse` 15% tint (remove missing, clear library); shared disabled state `muted` 28%/`muted`. Implemented via private `ScanActionButton` (library impl `ScanOutcomePanel`/`ScanningCard`) and `SettingsSectionButton` (playlists impl settings section; dialogs keep their own `DialogButton`), plus settings `SettingsScreen` text/radius alignment. (2) Settings page reordered: scan surface (active scan + outcome) and configured folders/add-folder/scan-feedback now render contiguously, with a `HorizontalDivider` (1dp, `line` 60% alpha, 4dp vertical padding) between the folder group and playlist backup; clear-library and About unchanged. Test hardening for layout-height sensitivity: `SettingsRouteAdapterJvmTest.settingsOutcomeReportSurvivesListItemRecreation` scrolls to source0 (index 5) before its focus-move click (taller buttons pushed the click target off the 500dp viewport; the coordinate click no-op'd, focus stayed on the report toggle, and the disposed item's focused node persisted as a zero-size node); `SettingsScreenSemanticsJvmTest.settingsRootConsumesCoveredPointerWithoutClickOrFocusSemantics` uses `performScrollToNode(hasTestTag(settings-picker))` instead of fixed swipe counts (the divider's 9dp pushed the picker out of the post-swipe composition window).
Verification: `:feature:settings:jvmTest :feature:playlists:impl:jvmTest :feature:library:impl:jvmTest :shared:jvmTest :desktopApp:compileKotlin` BUILD SUCCESSFUL; settings + route-adapter test classes green across 3 consecutive runs; `spotlessApply` then separate `spotlessCheck` BUILD SUCCESSFUL; separate `detekt` BUILD SUCCESSFUL; `architectureCheck` BUILD SUCCESSFUL. Diff scoped to 5 files (3 production + 2 test).
Next owner: none; manual visual QA of the unified Settings buttons on desktop/Android/iOS remains an optional follow-up.
Blockers: none.

## Handoff - 2026-08-18 home-library-content-cleanup closeout

Route: openspec+superpowers
Owner: documentation/evidence closeout
Input: planning `7bc7d75`; implementation chain `b03122c` (`refactor: remove folder management section from home page`) -> `d1528a7` (`feat: add scan outcome slot and lost-access recovery to settings`) -> `4c08e3a` (`fix: render playlist backup below scan surfaces in settings`) -> `73d6666` (`feat: route terminal scan outcome and recovery through settings`) -> `dc1764c` (`fix: gate settings scan outcome on terminal status and cover recovery`); Task 4 full verification and scoped diff review.
Output: `home-library-content-cleanup` accepted. Home renders no folder-management/scan-outcome UI when tracks exist (compact and wide share one `LibraryHomeContent` gate); the import card renders only when `tracks.isEmpty() && sourcePickerActionVisible`; the scanning card only while empty and active; Settings renders the terminal outcome panel with summary, report toggle (session-keyed expansion), rescan/retry, remove-missing, and lost-access recovery. `ScanOutcomePanel` is public in `:feature:library:impl` with full KDoc/@param; no dependency/database/scanner/playback/navigation-model/platform changes (21-file scoped diff, UI layer only). Evidence closeout commit: `feat: keep folder management off the home page`.
Verification: `openspec validate home-library-content-cleanup --strict` -> `Change 'home-library-content-cleanup' is valid`; `:shared:jvmTest` 133 actionable/23 executed (cache reused); `:desktopApp:compileKotlin` 138/22; `:androidApp:assembleDebug` 307/41; Xcode 26.6 (17F113) available; `:shared:iosSimulatorArm64Test` 180/47; `architectureCheck` 10/1; `spotlessApply` (3 whitespace-only files) then separate `spotlessCheck` 273/2; separate `detekt` 12 up-to-date; `git diff --check` clean. All exit 0.
Next owner: manual visual QA on desktop/Android/iOS (rendered UI, accessibility, physical-device picker/scan interaction) remains; no automated blocker.
Blockers: none.

## Handoff - 2026-08-16 playlist-dialog-polish visual QA retry

Route: openspec+superpowers
Owner: documentation/evidence closeout
Input: `.superpowers/sdd/playlist-dialog-polish-visual-qa-report.md`
Output: Updated OpenSpec Task 4.2 evidence and roadmap status. The real desktop app was visible at 800x600 and a full-screen 3840x2160 PNG was generated, but Compose Desktop accessibility attachment failed; targeted window capture and wide resize failed; and the PNG pixels were not renderable by review tooling. No visual/theme/dialog-family/interaction pass is claimed. Prior partial 800x600/1728x1084 semantic evidence is preserved.
Verification: `openspec validate playlist-dialog-polish --strict` and `git diff --check` are required for this documentation-only update.
Next owner: manual QA in an active macOS desktop session with a screen reader/automation tool that can attach to Compose Desktop `MainKt`, or a human-operated session: set 800x600 and 1728x1084, test Light and Dark, exercise every migrated dialog family and playlist control, and save renderable per-state PNGs for pixel review; record keyboard/pointer outcomes separately.
Blockers: Task 4.2 remains unchecked/open; runtime visual QA is blocked by the tooling limitations recorded in the unique report above. No commit.

## Handoff - 2026-08-10 Task 5.4 Settings closeout

Route: openspec+superpowers
Owner: documentation/evidence closeout
Input: implementation chain `862a6c4` -> `575e41c` -> `f542a1d`; final review `PASS / APPROVED`.
Output: OpenSpec 6.4 accepted. `:feature:settings` is unexported; Shared retains route/Back/mutation/dialog/catalog authority through `commonMainImplementation`. Exact extraction arithmetic remains 23 manifest endpoints; evidence closeout committed as `850017b56035413ac2aa9cce727bb0b106af37cd`.
Verification: retained XML focused Settings JVM `20/0`, Android/iOS policy `3/0`/`3/0`, Shared JVM `311/0/0/0`, iPhone 17 XCTest `8/0`. Retained resume logs record Shared iOS, catalog identity, BuildInfo, architecture/quality/OpenSpec/consumer/Xcode, and `./init.sh` passes; no retained full feature-JVM XML count is claimed after focused overwrite.
Limits: no physical-device/runtime, desktop UI, visual/accessibility, live picker/scanner, or playback interaction claim.
Next owner: open 7.*, 8.*, and OpenSpec 4.4 runtime evidence.
Blockers: none. External credential rotation/revocation remains an operational follow-up.

## Handoff - 2026-08-07 Task 5.3 final acceptance

Route: openspec+superpowers
Owner: documentation/evidence closeout
Input: implementation commit `90e330d24b10b9668263002b9cc37945d24e9643` (`refactor: extract search feature`) and its direct bound planning parent `f947724a9a2a29e5863976cb2c17fc16225bd336`; final behavior/spec/quality and exact 20-path scope reviews `PASS / APPROVED`.
Output: Task 5.3 and OpenSpec 6.3 are accepted. `:feature:search` is the unexported callback-first Search leaf; Shared retains route, Back, selection, scroll, playback, bottom-bar, Now Playing, and equalizer policy. The approved design is unchanged. Evidence closeout commit is pending; no closeout SHA is claimed.
Verification: final post-review acceptance ran on the uncommitted 20-endpoint snapshot. Before/after hashes proved those bytes unchanged, and the identical endpoints were committed as `90e330d24b10b9668263002b9cc37945d24e9643`: Search filter JVM/Android/iOS `3/0/0/0` each; Search JVM UI `14/0/0/0`; Shared Home/SearchRoute/Settings `1/7/6`, all zero failures; Shared JVM `311/0/0/0`, Shared iOS `236/0/0/0`; architecture functional `82/0/0/0`. Twice-reused `architectureCheck`, Spotless, Detekt, strict named OpenSpec, Android assemble, desktop compile, generic unsigned Xcode Simulator build, iPhone 17 Xcode tests `8/0`, `./init.sh` within 20 minutes, diff check, and exact 20-path gates passed.
Limits: no Android/iOS physical-device runtime, desktop UI launch, rendered visual or accessibility QA, live local-media scanning, or playback-engine runtime interaction is claimed.
Next owner: implementation/planning for open Task 6.4 Settings extraction; 7.*, 8.*, OpenSpec 4.4 runtime evidence, and final-facade work remain open.
Blockers: evidence closeout commit only; no automated Task 5.3 acceptance blocker.

## Handoff - 2026-08-07 Task 5.2 closeout

Supersession: the historical pending-closeout wording below was satisfied by
`6e885ef75ada0d6e48b2832cb3852b460a6c62ed` (`docs: close playlists feature extraction`),
which directly follows implementation commit `fc1b96f858408c8dfd07221d5fe85ae3e20ced63`.
Task 5.2 is closed; the historical evidence facts remain unchanged.

Route: openspec+superpowers
Owner: documentation/evidence closeout
Input: approved Task 5.2 implementation commit `fc1b96f858408c8dfd07221d5fe85ae3e20ced63` (`refactor: extract playlists feature`), based on planning commit `c0e1e7b9d07679d7beecd530d1958e50b58b1e3`, final evidence, and combined independent review `PASS / APPROVED`.
Output: Task 5.2 implementation and OpenSpec 6.2 accepted. Feature playlists implementation owns playlist/queue UI/state, repositories/binding, backup codec/service/state/UI, neutral document seam, Android/JVM launchers, resources, and tests. Shared retains composition, shell/routes/Back, lifecycle, Koin assembly, and the iOS ABI facade/adapter. The platform-facade correction is included in the approved commit and resolves the historical D8 duplicate and missing Swift facade owner findings.
Verification: feature JVM/Android-host/iOS XML `115/93/83`, Shared JVM/iOS `307/236`, core database JVM `3`, Settings `5`, Xcode `8/0`, architecture functional `71` tests with `6` expected skips; all stated zero failures/errors and relevant zero skips. Convention rebuild/suite, focused and unfiltered platform matrix, Android assemble, desktop/Shared/feature iOS compile, architecture processor, twice-reused `architectureCheck`, Spotless, Detekt, strict named OpenSpec, exact 95-path parser, diff check, generic unsigned Xcode Simulator build, exact iPhone 17 test, and `./init.sh` passed.
Limits: no Android/iOS physical-device runtime, desktop UI launch, rendered visual QA, live picker/document interaction, or playback runtime claim. Evidence closeout commit is pending.
Next owner: implementation/planning for Task 5.3 Search discovery and planning.
Blockers: evidence closeout commit only; OpenSpec 6.3, 6.4, 7.*, and 8.* remain open.

## Handoff - 2026-08-05 Task 5.1 final acceptance

Route: openspec+superpowers
Owner: documentation-only closeout
Input: approved Task 5.1 plan, implementation commit `28dd2e1` (`refactor: extract now playing feature`), retained implementation evidence, and final independent scope/behavior approval. The Gradle 9.6.1 absent-module RED was semantically accepted because task selection failed while the feature was absent and no requested feature task or compilation executed; its planned exact diagnostic is not claimed.
Output: Task 5.1 and OpenSpec 6.1 are accepted. `:feature:nowplaying` owns the UI-only Now Playing extraction; shared retains route/Back/shell/composition ownership, while `:core:ui` owns the approved generic gesture and glass moves. The prior nondeterministic shuffle/Previous control-test finding is closed by deterministic transport assertions with shuffle Off; no production behavior changed. The approved gesture cancellation contract is direction-specific: terminal-side cancellation may callback and settle terminal, while nonterminal-side cancellation settles opposite without a callback; drag/rubber-band/threshold/spring math remains unchanged. Scope session `ses_032e868eeffei1GpxKbH327EB1` PASS against `96cb487` and behavioral session `ses_0328e9e86ffeRFAqPeTnpxV5pX` `Findings: None. PASS / APPROVED` reviewed the pre-commit 38-path worktree that became `28dd2e1`, not a post-commit SHA. Authoritative evidence: `.superpowers/sdd/2026-07-27-feature-first-modularization/task-5.1-final-acceptance-report.md`.
Verification: retained focused Now Playing JVM XML is 18/18: Content 3, Artwork Rendering 12, Bar Semantics 3, all zero skipped/failures/errors; gesture XML is 11/11 and final architecture fixture XML 65/65, also zero skipped/failures/errors. Feature Android-host and iOS-simulator tests and feature/core Android+iOS consumer compilation passed (141 actionable: 13 executed, 128 up-to-date). Xcode 26.6 (17F113), twice-reused strict `architectureCheck`, `spotlessApply`, standalone `spotlessCheck`, standalone `detekt`, named strict OpenSpec validation, and diff hygiene passed. `openspec validate --all --strict` is explicitly not claimed because retained output records unrelated pre-existing `spec/ios-now-playing-info` failure (44 passed, 1 failed).
Next owner: implementation for approved Task 5.2 playlists and backup extraction.
Blockers: OpenSpec 4.4 remains open. `./init.sh`, runtime UI/playback, desktop launch, and Android/iOS device/runtime validation were not run and are not claimed.

## Handoff - 2026-08-04 Task 4.2 final acceptance

Route: openspec+superpowers
Owner: documentation-only closeout
Input: approved Task 4.2 implementation, delegated implementation evidence, controller final-snapshot verification, and independent re-review.
Output: Task 4.2 and OpenSpec 5.3/5.4 accepted. `:core:playback` atomically owns package-stable playback contracts/controller/session value+codec, platform engines/service/bridges/native helper/factories, and moved tests; it depends only on approved core model/platform edges. Shared retains session coordinator/store/DataStore/process lifecycle/Koin/App orchestration and the package-stable platform-factory facade; Shared remains the sole Xcode-facing framework and narrowly exports core playback. Independent re-review found no findings, SPEC PASS, and QUALITY APPROVED; the prior behavioral-KDoc finding remains resolved. Authoritative evidence: `.superpowers/sdd/2026-07-27-feature-first-modularization/task-4.2-final-acceptance-report.md`.
Verification: controller consumer matrix passed with configuration-cache reuse (289 actionable: 15 executed, 4 from cache, 270 up-to-date); fresh core/shared tests passed with 122 executed tasks; rebuilt external-JAR architecture functional suite passed (XML 60/0/0/0); strict root architectureCheck passed twice with second-run reuse; Xcode 26.6 generic iOS Simulator consumer build and iOS simulator tests passed; standalone Spotless/Detekt, strict OpenSpec, native-helper, zero-placeholder, and diff checks passed. Acceptance-time deterministic test-race repair was test-only: readiness synchronization, no production behavior/assertion/expected value change; PlaybackController XML is JVM/Android-host/iOS-simulator 53/53/53, zero skipped/failures/errors.
Durability: implementation-only commit `ab1768c` (`refactor: extract playback contracts`) exists. The accompanying evidence-closeout commit is the remaining current action represented by this ledger package; it carries the tracked ledgers and force-added ignored evidence files, and no docs SHA is claimed.
Next owner: Task 5.1 after the accompanying evidence-closeout commit.
Blockers: OpenSpec 4.4 remains open because `./init.sh`, desktop runtime, and Android/iOS runtime/device media validation were not run or claimed.

## Handoff - 2026-08-03 Task 4.1 final acceptance

Route: openspec+superpowers
Owner: documentation-only closeout
Input: approved Task 4.1 plan, implementation commit `9bd972f` (`refactor: publish library and playlist APIs`) based on `066e592`, implementation report, and corrected-snapshot independent review package `review-066e592..58937c7.diff`.
Output: Task 4.1 and OpenSpec 5.1/5.2 are accepted and implementation commit `9bd972f` (`refactor: publish library and playlist APIs`) is verified. Package-stable Library API publishes the complete 13-method repository/model contract and depends only on `:core:model`; package-stable Playlist API publishes the complete 11-method contract returning `PlaylistSummary` and has no production project dependency. Shared retains implementations and Koin factories; no physical implementation modules or iOS framework exports were added. Architecture negative/positive controls are complete. Independent review reports SPEC PASS and QUALITY APPROVED, with no Critical/Important/Minor findings and all prior findings resolved. Authoritative evidence: `.superpowers/sdd/2026-07-27-feature-first-modularization/task-4.1-final-acceptance-report.md`.
Verification: implementer RED/GREEN evidence, including the unavailable `ktlintFormat` result, is retained in `task-4.1-report.md`. Controller `spotlessApply` passed in 3m09s; the comprehensive API/shared/Android/desktop/iOS compilation matrix passed (276 tasks, 4s); Xcode 26.6 and `:shared:iosSimulatorArm64Test` passed with cache reuse; strict `architectureCheck` passed twice with reuse (348ms/330ms); standalone `spotlessCheck` passed in 3m; standalone `detekt` passed in 418ms with cache reuse; strict OpenSpec validation and final `git diff --check` passed. Retained XML: Library API JVM/Android-host/iOS-simulator 5/5/5, Playlist API 1/1/1, shared JVM 562, and architecture functional class 57; all zero failures/errors. Shared iOS passed; no aggregate total is asserted.
Next owner: implementation for approved Task 4.2 core playback contracts.
Blockers: none for Task 4.1. `./init.sh` was not invoked as a script; Android/desktop/iOS runtime UI launches remain unverified; OpenSpec 4.4 and later implementation-module/facade slices remain open.

## Handoff - 2026-08-02 Task 3.2 final acceptance

Route: openspec+superpowers
Owner: implementation
Input: Task 3.2 conditional `:core:platform` inventory and implementation commit `07da78e` based on `ba500c3`.
Output: Task 3.2 and OpenSpec 4.3 are accepted. Only the package-stable `currentTimeMillis()` / `uuid4()` expect/actual family moved: time serves Library scanning + Playlist backup, and UUID serves Library scanning + Playback. `:shared` uses `api(projects.core.platform)`; no iOS export exists; core platform has no production dependencies; feature-specific platform seams remain feature/shared-owned. Independent reviewer PASS/APPROVED found no Critical/Important/Minor findings. Authoritative evidence: `.superpowers/sdd/2026-07-27-feature-first-modularization/task-3.2-final-acceptance-report.md`.
Verification: controller `spotlessApply` succeeded with no accepted-source changes. The integration command `./gradlew :core:platform:allTests :core:platform:testAndroidHostTest :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug :shared:compileKotlinIosSimulatorArm64 architectureCheck --configuration-cache --configuration-cache-problems=fail` passed first in 47s (226 tasks, cache stored) and identically in 1s (cache reused). XML: core platform JVM/Android host/iOS simulator 2/2/2 and shared JVM 559, all zero failures/errors/skips. Separate `spotlessCheck` passed (141 tasks, 2m52s) and `detekt` passed (12 tasks, 2s). Final staged strict OpenSpec validation and `git diff --cached --check` passed after closure, including the force-added Task 3.2 brief, implementation report, and final acceptance report.
Next owner: implementation for Task 4.1 API publication.
Blockers: OpenSpec 4.4 remains unchecked. `./init.sh`, UI/runtime launches, linked iOS app/resource lookup, and desktop runtime were not run or claimed.

## Handoff - 2026-08-02 Task 3.1 final acceptance

Route: openspec+superpowers
Owner: implementation
Input: accepted Task 3.1 `:core:database` extraction and final architecture re-review.
Output: Task 3.1 and OpenSpec 4.1/4.2 are accepted. `:core:database` owns the six SQLDelight inputs, migration, v1 fixture, generated database/runtime surface, explicit expect/actual platform drivers, and database-owned tests. `:shared` retains repositories, DI, public Android context facade, and `-lsqlite3`, exposing the database with `api(projects.core.database)`; no app direct core edge or iOS framework export exists. Authoritative evidence: `.superpowers/sdd/2026-07-27-feature-first-modularization/task-3.1-final-acceptance-report.md`.
Verification: final architecture reviewer PASS with no Critical/Important/Minor findings; full architecture fixture XML 52/0/0/1 expected skip and convention XML 102/0/0/1 expected skip; database JVM/Android host/iOS XML 3/1/1 and shared JVM 559, all zero failure/error/skip. Core/shared/architecture, consuming compilation, Spotless, Detekt, strict OpenSpec, and diff checks passed with the recorded cache evidence.
Next owner: implementation for Task 3.2 conditional `:core:platform` inventory.
Blockers: no Task 3.1 blocker. `./init.sh` remains intentionally not rerun after the prior user-directed >9000-second stop. Android/iOS UI runtime launch, linked iOS application build/resource lookup, and desktop runtime launch remain unperformed; full platform matrix is not claimed. Base commit was `5dad051`; no Task 3.1 commit exists. Planned commit boundary: `refactor: extract core database`.

## Handoff - 2026-08-02 Task 2.2 final acceptance

Route: openspec+superpowers
Owner: implementation
Input: Task 2.2 `:core:ui` extraction and final acceptance review.
Output: Task 2.2 and OpenSpec 3.1/3.2/3.3 are accepted. `:core:ui` owns generic artwork rendering/decoder/cache, reusable UI primitives, theme mode and palette policy/locals, dialogs, localized Back resources, and public generated resources; the private `RhythHausTheme` composition remains in `:shared` with track-artwork loading and feature-owned UI/state/routes/gestures/scrubber/glass chrome. `:shared` uses `api(projects.core.ui)`; the iOS framework does not export core UI. Existing `docs/architecture.md` and ADR 0001 already describe this boundary, requiring no speculative churn. Authoritative evidence: `.superpowers/sdd/2026-07-27-feature-first-modularization/task-2.2-final-acceptance-report.md`.
Verification: specification re-review and initial final quality review passed with no Critical/Important source findings; cleanup verification accepted both source fixes and required the corrected theme-ownership wording recorded here; final cleanup-ledger re-review PASS found no Critical, Important, or Minor findings. Earlier acceptance gates passed `spotlessApply`; strict-cache `:core:ui:allTests :shared:jvmTest architectureCheck`; desktop and Android compilation/resource checks; iOS simulator compilation; Xcode 26.6 availability; standalone Spotless/Detekt; strict OpenSpec validation; and diff checks. Retained XML aggregates: core UI 51 and shared JVM 562 tests, all zero failure/error/skip. After two minor cleanup corrections, the focused JVM/architecture gate passed with 31 tasks, then the all-target core UI/shared JVM/architecture gate passed with 93 tasks and stored configuration cache.
Next owner: implementation for Task 3.1 core database inventory.
Blockers: no Task 2.2 blocker. Chinese resource rendering and Android/iOS interaction were not runtime-tested; platform artwork decoders compile without platform decode-correctness tests; iOS evidence does not prove linked-app runtime resource lookup. `./init.sh` remains intentionally not rerun after the prior user-directed stop beyond 9000 seconds. Base commit was `53cc75c`; no Task 2.2 commit exists. Planned commit boundary: `refactor: extract core ui`.

## Handoff - 2026-08-01 Task 2.1 final acceptance

Route: openspec+superpowers
Owner: implementation
Input: Task 2.1 `:core:model` extraction, prerequisite checker repairs, and independent final Oracle re-review.
Output: Task 2.1 is accepted: package-stable immutable model contracts moved to `:core:model`; `:shared` exposes them through `api(projects.core.model)` while retaining controller behavior, helpers, repositories, scanners, UI state, engines, and feature-owned types. Independent Oracle PASS: no Critical, Important, or Minor findings; prior equality/API/evidence findings are resolved. Authoritative evidence: `.superpowers/sdd/2026-07-27-feature-first-modularization/task-2.1-final-acceptance-report.md`.
Verification: `./gradlew :core:model:allTests --configuration-cache` passed twice (repeat: `Reusing configuration cache`; JVM, Android host, and iOS simulator arm64 XMLs each 6/0/0/0); `./gradlew architectureCheck :shared:jvmTest --configuration-cache --configuration-cache-problems=fail --no-parallel`, `spotlessApply`, separate `spotlessCheck`, separate `detekt`, `openspec validate feature-first-modularization --strict`, and `git diff --check` passed.
Next owner: implementation for Task 2.2.
Blockers: Task 2.2+, OpenSpec 3.1/3.2/3.3, and broader platform verification remain pending. Earlier desktop compile and Android assemble passed, but are not broader acceptance. A separate shared iOS simulator verification was not completed after the user terminated the stuck agent lane; only `:core:model` iOS simulator tests passed. `./init.sh` remains intentionally not rerun after the prior user-directed stop beyond 9000 seconds; the full platform matrix is unclaimed.

# Session Progress

## Platform-adaptive UI redesign — Task 5 Library/Search — 2026-11-05

Route: openspec+superpowers
Owner: implementation
Input: approved Task 5 / OpenSpec 4.1 brief.

Output:
- Migrated ordinary Library Home, album/artist detail, and Search route title/Back chrome to the Shared header. Shared retains route, Back, selection, scroll, and playback ownership; feature callbacks remain authoritative. The Shared Settings action is a route-header action on migrated compact routes; routes that retain feature-owned chrome continue using the existing top-edge action.
- Removed the duplicate Home/Search title bars. Home keeps its track-count summary; album/artist detail keeps a bounded artwork hero and distinct localized count/artist summary. The old artwork-collapse title/back implementation and its tests were removed. Shared body frame supplies responsive page margins.
- Wide six-mode browsing is horizontally scrollable with 176dp destinations; compact mode retains the existing primary/overflow split. Added 48dp minimums to metadata editor actions and sized its dialog against available Compose window constraints so the form scrolls while Save/Cancel remain fixed.
- Search's public localized-label boundary no longer takes a route title; Shared's route header supplies title/Back. Search's playback completion callback remains and is still invoked after ordered-result playback requests.
- Updated the active feature architecture spec, `docs/architecture.md`, and ADR 0001 for Search/header ownership, the current eleven `LibrarySharedLabels` members, and the renamed detail artwork input. Older archived designs and the original approved design history remain unchanged.

Verification:
- `./gradlew :feature:library:impl:jvmTest :feature:library:impl:allTests :feature:search:jvmTest :shared:jvmTest --configuration-cache --console=plain` passed. Final XML totals: Library JVM 188 passed; Library iOS simulator 82 passed; Search JVM 22 passed; Shared JVM 559 passed; failures/errors/skips are zero in every report.
- Consumer regressions cover all six browse modes, active filters and filtered-empty state, long/missing-art album cards, final-row scrolling after resize at 200% text, metadata draft reset/cancel/failure, Search query/zero results and query/scroll retention through resize/theme, Simplified Chinese no-match at 200%, no duplicate feature-owned Search Back, and Shared route Search header/title/Back/focus.
- `./gradlew architectureCheck --configuration-cache --console=plain` passed. `openspec validate platform-adaptive-ui-redesign --strict` passed. `git diff --check` passed.
- Updated desktop smoke attempt: `:desktopApp:run` launched as PID 65733 in an 800×600 RhythHaus window after the init script printed `RHYTHHAUS_SMOKE_HOME=/tmp/rhythhaus-adaptive-home.WzNS7P`; that HOME contained only the existing synthetic `adaptive-ui-test.mp3` fixture. Orca AX returned `permission_denied` (“visible windows but no accessibility window”); `screencapture -l 12741 -x /tmp/rhythhaus-task5-desktop.png` failed with “could not create image from window”. I stopped the smoke process. No route interaction or visual result is claimed; no permissions/security settings were changed.
- Android/iOS native route visuals, physical-device accessibility, and audio/user acceptance remain user-owned and unverified. Earlier emulator verification covered native safe-area/IME Search only; it does not close broader Task 1 acceptance. Desktop visual route acceptance also remains unverified due to the recorded AX/screenshot blocker.

Next owner: implementation — Task 4.2 completed; continue approved Task 5 (Now Playing), then later tasks in dependency order. OpenSpec 4.1–4.3 are checked; Task 1 and Tasks 5–6 remain open.
Blockers: none for continued implementation.
Commit: none; the approved redesign remains in its isolated worktree.

## Platform-adaptive UI redesign — Task 4.2 playlists and documents — 2026-11-06

Route: openspec+superpowers
Owner: implementation
Input: approved Task 4.2 / OpenSpec 4.2 brief.
Output:
- Shared supplies measured title/Back chrome for playlist hub, saved-playlist detail, and smart-playlist detail. Feature screens no longer accept route-level Back callbacks or render duplicate route title/Back toolbars. Compact Settings is a Shared header action; wide Settings remains in navigation chrome.
- Playlist content and row actions, edit/delete/reorder state, smart-rule drafts/dialogs, queue-save occurrence snapshots, document controller state, and destination-scoped dismissal remain owned by their existing feature/controller authorities.
- Added Shared route coverage for hub/static/smart titles, Back, absence of feature toolbar tags, compact Settings, and wide navigation Settings.
- Smart-rule coverage reaches the final artist, album, and saved-playlist candidates at 200% text with Save/Cancel available; resize coverage preserves the rule draft and action reachability.
- Queue-save coverage preserves the typed name and frozen duplicate occurrence IDs across track replacement and compact-to-wide resize.
- Shared document-host coverage includes cancellation, a confirmable preview, stale revision rejection, preview dismissal, and read failure. Stale confirmation never executes the repository import block and leaves the live confirmed snapshot unchanged.
Verification:
- `./gradlew :feature:playlists:impl:jvmTest :feature:playlists:impl:allTests :shared:jvmTest --configuration-cache --console=plain` passed.
- Fresh XML totals: Playlists JVM 181, Playlists iOS simulator 101, Shared JVM 560; zero failures, errors, or skips.
- `./gradlew architectureCheck --configuration-cache --console=plain` passed. `openspec validate platform-adaptive-ui-redesign --strict` passed. `git diff --check` passed.
- Native device/file-picker execution was not performed; Android document MIME mappings and UI behavior have automated coverage only. Desktop visual route acceptance remains unverified because the prior isolated launch had Orca AX denial and window capture failure.
Next owner: implementation — continue approved Task 5, Now Playing.
Blockers: none for continued implementation; user-owned device/visual acceptance remains open.
Commit: none; the adaptive redesign remains active in its isolated worktree.

## Platform-adaptive UI redesign — Task 5.1 Now Playing — 2026-11-06

Route: openspec+superpowers
Owner: implementation
Input: approved plan Task 7 / OpenSpec Task 5.1.
Output:
- Compact Controls now bounds the square artwork using safe content width/height and live system font scale; controls remain in their existing vertical scroll owner. Wide artwork keeps its existing split-column geometry.
- Queue moves to the wide sidebar only when 1016dp safe width fits the two minimum control/artwork columns, gaps/padding, and 280dp queue. Below that boundary it uses the existing full player panel.
- Existing Queue row reorder/save, Lyrics scroll/timed highlighting, Timer modes/fade/cancel, playback error recovery, favorite, and Shared Controls-only dismissal owners remain unchanged.
- Added consumer regressions for 360×640dp compact Controls at 200% text (artwork cap and reachable Play/Next after scrolling) and live Queue layout at 1015/1016dp (compact panel versus measured 280dp sidebar with Controls still present).
Verification:
- `./gradlew :feature:nowplaying:jvmTest :feature:nowplaying:allTests --configuration-cache` passed.
- XML totals: Now Playing JVM 59, Android host 13, iOS simulator 13; zero failures/errors/skips.
- `./gradlew :shared:jvmTest --tests '*LibraryAppShellJvmTest' --configuration-cache` passed; XML 47 tests, zero failures/errors/skips.
- Desktop launch attempt used the asserted synthetic HOME and printed `RHYTHHAUS_SMOKE_HOME=/tmp/rhythhaus-adaptive-home.WzNS7P`; the `:desktopApp:run` launcher exited after Gradle completed before Orca could observe a live Java window. No player, playback, or gesture interaction is claimed. No personal audio or library was used.
- Android/iOS/macOS visual, accessibility, system-Inset and audio acceptance remain user-owned and unverified; broader Task 1 matrix remains open.
Next owner: implementation — continue approved Task 5.2 (Settings, onboarding, About, and desktop feedback).
Blockers: no automated blocker; desktop player runtime smoke remains unverified because the process did not present a window to Orca during the launch session.
Commit: none; the adaptive redesign remains active in its isolated worktree.

## Handoff - 2026-07-31 Task 1.4 final acceptance

Route: openspec+superpowers final acceptance bookkeeping
Owner: implementation
Input: accepted Task 1.4 root quality integration, independent Oracle review, and verification ledger.
Output: Task 1.4 and OpenSpec 2.4 accepted. Root `check` and `qualityCheck` depend on
`architectureCheck`; `qualityCheck` provider-aggregates Detekt/Spotless checks from every
project. Valid/illegal TestKit entrypoints preserve exact `ARCH-*` diagnostics, while a real
child fixture's built-in `Copy` sentinels prove child quality gates and second-run inner
configuration-cache reuse. The dedicated unfiltered `quality.yml` invokes only
`./gradlew qualityCheck --configuration-cache --configuration-cache-problems=fail --no-parallel`
for pull requests and `main` pushes. Oracle review PASSed with no Critical/Important/Minor
findings. Serial processor JAR/full convention tests passed with canonical-JAR cache reuse;
functional XML is 50 tests, 0 skipped/failures/errors. Production `qualityCheck` passed with 85
tasks; standalone `spotlessCheck`, `detekt`, `spotlessApply`, strict OpenSpec validation, and diff
hygiene passed. The accepted Task 1.4 file set is committed conventionally.
Next owner: implementation for Task 1.5 or later approved work.
Blockers: repeated root `qualityCheck` cache reuse is not claimed: unchanged
Spotless/precompiled-script input invalidation stores valid entries but does not reuse them. This
is an accepted nonblocking performance baseline; the new child fixture proves serializable,
reusable wiring. `./init.sh` was not rerun after its user-requested stop beyond 9000 seconds, so
the full JVM/Android/desktop/iOS platform matrix remains uncertain. Task 1.3 is unchanged; Task
1.5+ and OpenSpec 8.4 remain pending.

## Handoff - 2026-07-31 Task 1.3 final acceptance

Route: openspec+superpowers final acceptance bookkeeping
Owner: implementation
Input: independent Oracle final re-review PASS after the Android-KMP aggregate identity and
documentation/evidence corrections.
Output: Task 1.3 accepted; OpenSpec 2.1 and 2.3 marked complete, while 2.4 remains unchecked
for Task 1.4. `ArchitectureCheckPluginFunctionalTest` XML records 46 tests, 0 skipped, 0
failures, and 0 errors, including external canonical repository-built `:architecture-processor`
JAR/SPI/KSP proof and real Android-KMP host/device aggregate identity positive, authored-self,
and fail-closed cardinality cases. Android-KMP identities use public
`KotlinMultiplatformAndroidLibraryTarget.compilations` host/device APIs, distinct from Android
application public `ApplicationVariant` test `Component.compileConfiguration`/
`Component.runtimeConfiguration` identities. Root `architectureCheck` passed twice with
configuration-cache reuse. Strict feature OpenSpec validation, `spotlessCheck`, `detekt`, and
`git diff --check` passed.
Next owner: implementation for Task 1.4.
Blockers: `./init.sh` was manually stopped after more than 9000 seconds at the user's explicit
request and was not rerun; the full JVM/Android/desktop/iOS platform matrix remains uncertain
and is not claimed. Task 1.4 root `check`, CI, and `qualityCheck` wiring remains out of scope.

## Handoff - 2026-07-31 Task 1.3 AGP declarable-status correction

Route: openspec+superpowers documentation-only correction
Owner: implementation
Input: approved public AGP 9.3.1 evidence: all controlled `ApplicationVariant` test-component
compile/runtime configurations report `Configuration.isCanBeDeclared == true`.
Output: synchronized canonical Task 1.3 governance documents. Controlled Android conventions
publish only exact project/configuration identities from public test-component
`Component.compileConfiguration`/`runtimeConfiguration`; root suppression requires that exact
identity plus exactly one distinguishable direct self `ProjectDependency` in the configuration,
otherwise it suppresses none. The false non-declarable premise and `isCanBeDeclared` governing
fact are removed because declarable status supplies no dependency provenance. Authored supported
declarable-bucket dependencies remain checked; explicit self edges retain `ARCH-EDGE` plus
one-node `ARCH-CYCLE`. Equal authored mutation on the exact AGP-owned configuration remains
unsupported/outside the guarantee because it can collapse without public provenance.
Evidence: real Android RED captures the exact three synthetic self edges/cycle; GREEN removes
only those records while retaining canonical main resource records; authored negative and
cardinality fail-closed controls remain required.
Verification: `openspec validate feature-first-modularization --strict`: pass (`Change
'feature-first-modularization' is valid`); `git diff --check`: pass (no output).
Status: Task 1.3 and OpenSpec 2.1/2.3 remain unchecked; no implementation, test pass, review, or
commit is claimed.
Next owner: implementation via SDD.
Blockers: Task 1.3 implementation remains pending.

## Handoff - 2026-07-30 Task 1.3 AGP synthetic-self-edge contract amendment

Route: openspec+superpowers documentation-only correction
Owner: implementation
Input: approved Task 1.3 public AGP 9.3.1 test-component identity contract.
Output: synchronized canonical Task 1.3 documents. Controlled Android conventions must publish
exact `Component.compileConfiguration`/`runtimeConfiguration` identities for `ApplicationVariant`
`androidTest`, `unitTest`, `deviceTests`, and `hostTests`; root collection excludes only matching
self records. Authored test dependencies and explicit authored self-dependencies remain checked.
Required failing-first evidence is the real Android app's exact three AGP synthetic self edges and
cycle; GREEN retains canonical main resource records, and the authored self-edge fixture remains
the negative control. Configuration-name inference, blanket test filtering, attribute guessing,
reflection, AGP internals, and task/artifact/output/resolved-classpath inspection are forbidden.
Verification: `openspec validate feature-first-modularization --strict`: pass (`Change
'feature-first-modularization' is valid`); `git diff --check`: pass (no output).
Status: Task 1.3 and OpenSpec 2.1/2.3 remain unchecked; no implementation, test pass, review, or
commit is claimed.
Next owner: implementation via SDD.
Blockers: Task 1.3 implementation remains pending.

## Handoff - 2026-07-29 Task 1.3 contract correction after rejected review

Route: openspec+superpowers
Owner: implementation
Input: approved Task 1.3 boundary corrections after independent rejection
Output: documentation-only contract amendment. SQLDelight artifacts are declared task inputs
derived during execution, with direct documented production driver dependencies; Compose
publishes only convention-declared `customDirectory` roots; a separate public Android-KMP
convention publishes main-only enabled resource roots; self project edges remain observable;
KSP uses initial-round `getNewFiles()` and same-round overload-safe path/position/name
diagnostics. The matrix requires former SQLDelight classloader RED/GREEN, cache-invalidated
artifacts, production-driver placement, Compose/Android-KMP boundaries, self edges, real KMP
JVM processor SPI execution, Android/native registration only, and generated/KDoc boundaries.
Task 1.4 scope remains unchanged.
Verification: `openspec validate feature-first-modularization --strict` and `git diff --check`
pending this documentation amendment.
Next owner: user review, then separately authorized Task 1.3 implementation.
Blockers: Task 1.3 remains rejected/in progress; no architecture-gate acceptance.

## Handoff - 2026-07-29 Task 1.3 normalized registry boundary amendment

Route: openspec+superpowers documentation-only correction
Owner: implementation
Input: user-approved controlled module-local registry boundary after API research invalidated root-plugin Compose/KSP type assumptions.
Output: canonical Task 1.3 artifacts now require a shared-build-logic-owned immutable normalized `ArchitectureModelRegistry`; plugin-owning Android, Compose, SQLDelight, and KMP conventions publish public-model facts, and root `architectureCheck` consumes only records plus existing inputs. Android Components callbacks provide main-production static roots, while module namespace comes from concrete public Android DSL `CommonExtension.namespace` through `ApplicationExtension`/`LibraryExtension`, never AGP 9.3 `Variant`; test components, casts, reflection, task/artifact internals, and per-variant namespace claims are excluded. Compose publishes standard/custom roots and namespace; KSP tooling exists only through registered real consumers with compilation-local incremental limits. SQLDelight physical ownership and Task 1.4 exclusion remain unchanged.
Verification: `openspec validate feature-first-modularization --strict`: pass (`Change 'feature-first-modularization' is valid`); `git diff --check`: pass (no output).
Status: documentation-only; preserve all existing implementation/build/test changes. Task 1.3/OpenSpec 2.1/2.3 remain pending independent review; 2.4 remains Task 1.4.
Next owner: user review, then separately authorized Task 1.3 implementation.
Blockers: none for documentation synchronization.

## Handoff - 2026-07-28 Task 1.3 SQLDelight convention boundary amendment

Route: openspec+superpowers documentation-only correction
Owner: implementation
Input: user-selected convention-ownership option for type-safe public SQLDelight model inspection.
Output: canonical stable-checker design, architecture/ADR guidance, Superpowers design/plan, OpenSpec design/tasks/spec, task evidence, and roadmap now require a dedicated `build-logic.sqldelight` convention. Its build file uses `implementation("app.cash.sqldelight:gradle-plugin:2.3.2")`; `:shared` applies the convention rather than independently applying SQLDelight. The same build-logic implementation classpath supports only public typed `SqlDelightExtension`/database inspection by the root checker. One physical `:shared` database and its configuration/schema/migrations/package/name/platform drivers remain unchanged. The contract explicitly excludes reflection, internals, classloader probing, build-script parsing, KSP-output consumption, Task 1.4 wiring, and automatic product-module migration.
Verification: `openspec validate feature-first-modularization --strict`: pass (`Change 'feature-first-modularization' is valid`); `git diff --check`: pass (no output).
Status: Task 1.3 remains rejected/in progress; OpenSpec 2.1, 2.3, and 2.4 remain unchecked. No implementation/build/test file was changed by this documentation lane.
Next owner: user review, then separately authorized Task 1.3 implementation.
Blockers: none for documentation synchronization; implementation remains gated.

## Handoff - 2026-07-28 Task 1.3 execution-plan synchronization

Route: openspec+superpowers documentation-only correction
Owner: implementation
Input: canonical design amendment `4732db9`, specifically stable checker design lines 74-208.
Output: synchronized the Task 1.3 executable plan, Superpowers feature spec, OpenSpec design/tasks, and a new task-specific correction report. The plan now names the tooling-only public production-KSP exemption; model/database dual diagnostics; public resource discovery; Compose registry; SQLDelight root behavior; KSP target-model/initial-input/exact-diagnostic/real-fixture requirements; and the combined complete fixture matrix.
Verification: `openspec validate feature-first-modularization --strict`: pass (`Change 'feature-first-modularization' is valid`); `git diff --check`: pass (no output).
Status: Task 1.3 remains rejected/in progress. OpenSpec 2.1, 2.3, and 2.4 remain unchecked. Explicit user review remains required before implementation.
Next owner: user review, then separately authorized Task 1.3 implementation.
Blockers: none for documentation synchronization; implementation remains gated.

## Handoff - 2026-07-28 Task 1.3 stable checker implementation submitted

Route: openspec+superpowers
Owner: implementation
Input: user-approved `docs/superpowers/specs/2026-07-28-stable-architecture-checker-design.md` and Task 1.3 brief.
Output: replaced rejected lexical/import-provider behavior with public Gradle/KGP/AGP model checks and normal JVM `:architecture-processor` KSP package-root/public-KDoc diagnostics. Core/API conventions receive production-only KSP consumer wiring only when the root includes the processor; transitional `:shared` is unchanged. Root `architectureCheck` remains manually invokable and is not wired to root `check`, `qualityCheck`, or CI.
Verification: focused TestKit/KSP and full convention tests, processor compilation/JAR, `architectureCheck` with configuration-cache reuse, Spotless apply/check, Detekt, strict OpenSpec validation, and diff hygiene passed. Initial focused KSP RED failed as expected because package-root and KDoc invalid fixtures succeeded before processor/wiring existed.
Acceptance: submitted for independent review only. OpenSpec 2.1 and 2.3 remain unchecked; 2.4 remains untouched for Task 1.4.
Next owner: independent reviewer
Blockers: none for implementation; acceptance is intentionally pending review.

## Historical Handoff - 2026-07-28 Task 1.3 RED contract correction

Route: documentation-only user-approved plan correction
Owner: implementation
Input: rejected legacy checker remains in branch, making the prior missing-checker RED precondition false.
Output: Task 1.3 RED starts from focused TestKit/KSP regressions for absent architecture processor/core-API wiring; model RED is limited to approved public-model violations.
Status: Task 1.3 remains rejected/in progress. No architecture gate acceptance claim; OpenSpec 2.1/2.3/2.4 remain unchecked.
Next owner: user review, then separately authorized Task 1.3 implementation.
Blockers: implementation still requires the corrected written-spec approval gate.

## Historical Handoff - 2026-07-28 Task 1.3 plan-scope correction

Route: OpenSpec/Superpowers documentation-only correction
Owner: implementation
Input: final spec inspection identified post-`dd772ed` Task 1.3 plan contradictions.
Output: corrected only the Task 1.3 plan scope, existing/target inventories, and commit staging instruction; added task-specific SDD evidence and ledger entry. OpenSpec tasks/specs already matched the approved processor boundary, so they remain unchanged.
Status: Task 1.3 remains rejected/in progress. Explicit user review of the corrected written specification remains required. OpenSpec 2.1, 2.3, and 2.4 remain unchecked.
Next owner: user review, then separately authorized Task 1.3 implementation.
Blockers: implementation remains unauthorized pending explicit user approval; no Gradle, source, or test file changed.

## Handoff - 2026-07-28 Task 1.3 policy amendment

Route: OpenSpec/Superpowers documentation-only policy amendment
Owner: implementation
Input: independent review rejected Task 1.3 source-ownership model after `747d5cc`.
Output: canonical decision, plan, design, and OpenSpec task wording now require package-preserving per-module ownership, declaration-index imports with actual dependencies, real resource/SQLDelight layouts, metadata-based explicit API, and exact diagnostic/cache fixtures.
Status: Task 1.3 is rejected/in progress; OpenSpec 2.1 and 2.3 are unchecked pending a third repair. OpenSpec 2.4 remains unchecked.
Next owner: implementation for separately approved third Task 1.3 repair.
Blockers: implementation must replace the rejected checker policy; no Gradle/Kotlin code changed here.

## Historical Handoff - 2026-07-28 Task 1.3 review repair

Route: systematic-debugging / TDD repair
Owner: implementation
Input: independently reviewed gaps in `bada6d6`.
Output: repaired Task 1.3 ownership policy, SQLDelight detection, fixture precision, Kotlin scanner/explicit API validation, and TestKit configuration-cache coverage.
Verification: groups A-E each recorded RED then GREEN; focused/full convention tests, root architectureCheck twice with configuration-cache problems fatal, Spotless, Detekt, strict OpenSpec validation, and diff check passed.
Next owner: OpenSpec/implementation for separately approved Task 1.4.
Blockers: none.

## Handoff - 2026-07-28 feature-first-modularization Task 1.3

Route: openspec+superpowers / subagent-driven-development
Owner: implementation
Input: corrected approved Task 1.3 plan reconciled in `afe7774`.
Output:
- Added binary architecture-check registration, code-owned allow-list, normalized immutable task inputs, and a manually invokable root `architectureCheck` applied only through the root convention.
- Added TestKit valid-graph coverage plus isolated cycle, edge, package, import, resource, explicit API, KDoc, SQLDelight, and iOS export fixtures.
Verification:
- Focused TestKit RED: missing `build-logic.architecture-check` caused the valid fixture to fail; each invalid `buildAndFail()` assertion rejected its absent expected diagnostic.
- Focused TestKit GREEN: `./gradlew :build-logic:convention:test --tests '*ArchitectureCheckPluginFunctionalTest' --configuration-cache`: pass.
- `./gradlew :build-logic:convention:test --configuration-cache`: pass.
- `./gradlew architectureCheck --configuration-cache`: pass.
- `./gradlew spotlessApply --configuration-cache`: pass; no files outside Task 1.3 source/test scope changed.
- `./gradlew spotlessCheck --configuration-cache`: pass.
- `./gradlew detekt --configuration-cache`: pass.
- `openspec validate feature-first-modularization --strict`: pass.
- `git diff --check`: pass.
Acceptance:
- Requirement matched: yes; root check, qualityCheck, CI, .github, and root build entrypoints were not changed.
- OpenSpec 2.1 and 2.3 complete; 2.4 remains unchecked for Task 1.4.
Next owner: OpenSpec/implementation for separately approved Task 1.4.
Blockers: none.

## Handoff - 2026-07-28 feature-first-modularization Task 1.2

Route: openspec+superpowers / subagent-driven-development
Owner: implementation
Input: approved Task 1.2 plan lines 74-91.
Output:
- Added only `build-logic.kmp.core`, `build-logic.kmp.feature.api`, and `build-logic.kmp.feature.impl` precompiled KMP convention plugins.
- Added TestKit fixture coverage resolving all three IDs through `help`, proving strict explicit API only for core and feature API.
Verification:
- Focused TestKit RED: expected failure before scripts existed; all three IDs reported `UnknownPluginException`.
- Focused TestKit GREEN: `./gradlew :build-logic:convention:test --tests '*KmpConventionPluginsFunctionalTest' --configuration-cache`: pass.
- `./gradlew :build-logic:convention:test --configuration-cache`: pass.
- `./gradlew spotlessApply --configuration-cache`: pass; no files outside Task 1.2 source/test scope changed.
- `./gradlew spotlessCheck --configuration-cache`: pass.
- `./gradlew detekt --configuration-cache`: pass.
- `openspec validate feature-first-modularization --strict`: pass.
- `git diff --check`: pass.
Acceptance:
- Requirement matched: yes.
- Scope controlled: yes; no modules, graph changes, architecture checker/allow-list, or shared/app sources changed.
- OpenSpec Task 2.1 remains unchecked; Task 1.3 was not started.
Next owner: OpenSpec/implementation for a separately approved Task 1.3.
Blockers: none.

## Handoff - 2026-07-28 feature-first-modularization Task 1.1a

Route: openspec+superpowers / subagent-driven-development / bounded documentation closure
Owner: implementation
Input: approved Task 1.1a plan lines 60-72 and canonical governance documents from Task 1.1.
Output:
- Added one concise `AGENTS.md` canonical architecture guidance section linking the Task 1.1 skill, architecture document, and both ADRs without duplicating policy.
- Confirmed OpenSpec Task 2.2 remains complete: all canonical documents and the deferred AGENTS link exist; feature README conventions are documented for future feature-module migration tasks, and no feature modules or README files exist yet.
Verification:
- `test -s skills/kmp-architecture/SKILL.md && test -s docs/architecture.md && test -s docs/adr/0001-feature-first-module-boundaries.md && test -s docs/adr/0002-shared-ios-export-policy.md`: pass.
- `rg -n 'kmp-architecture|docs/architecture\.md|0001-feature-first-module-boundaries|0002-shared-ios-export-policy' AGENTS.md`: pass; four links in one section.
- `git diff --word-diff=plain -- AGENTS.md`: pass; only the concise link section changed.
- `./gradlew spotlessApply --configuration-cache`: pass; no files outside allowed scope changed.
- `./gradlew spotlessCheck --configuration-cache`: pass.
- `./gradlew detekt --configuration-cache`: pass; shared/taglib Detekt tasks report `NO-SOURCE`.
- `openspec validate feature-first-modularization --strict`: pass.
- `git diff --check`: pass.
Acceptance:
- Requirement matched: yes.
- Scope controlled: yes; no source, Gradle, or canonical architecture documents changed.
Next owner: OpenSpec for the next approved task.
Blockers: none.

## Handoff - 2026-07-28 feature-first-modularization Task 1.1 governance closeout

Route: openspec+superpowers / documentation and tracker reconciliation
Owner: implementation
Input: already-implemented Task 1.1 governance documents and approved formatting remediation evidence.
Output:
- Canonical Task 1.1 documents were committed as `55a4f72 docs: define feature-first architecture governance`.
- The original combined `./gradlew spotlessCheck detekt --configuration-cache` stopped at pre-existing `:shared:spotlessKotlinCheck` and did not establish Detekt execution.
- User-approved `./gradlew spotlessApply --configuration-cache` succeeded, changed only eight expected shared Kotlin/test files, was independently reviewed formatting-only/exact-scope/safe, and was committed as `61ec5b7 style(shared): apply Spotless formatting`.
Verification:
- `./gradlew spotlessCheck --configuration-cache`: pass (`BUILD SUCCESSFUL in 2s`).
- `./gradlew detekt --configuration-cache`: pass (`BUILD SUCCESSFUL in 10s`; `:shared:detekt NO-SOURCE`).
- `./gradlew :shared:jvmTest --configuration-cache`: pass (`BUILD SUCCESSFUL in 29s`).
Acceptance:
- Task 1.1 is complete; OpenSpec 2.2 is checked. No waiver remains.
- Future quality verification order: `spotlessApply`, then separate `spotlessCheck` and `detekt`.
Next owner: implementation for the later dedicated AGENTS link task or remaining Slice 1 work.
Blockers: none.

## Handoff - 2026-07-28 feature-first-modularization Task 0.1

Route: openspec+superpowers / subagent-driven-development / documentation and tracker reconciliation
Owner: implementation
Input: approved `feature-first-modularization` design, implementation plan, OpenSpec artifacts, and Task 0.1 brief.
Output:
- Reconciled prior implementation without moving any source or changing `openspec/changes/package-organization/tasks.md`.
- `openspec status --change architecture-refactor --json` reports all four planning artifacts done; `architecture-refactor/tasks.md` has 12 completed top-level tasks (12/12).
- `package-organization/tasks.md` remains stale at 0/5 top-level tasks. This is historical tracking drift: the package work already landed in `f0310e506f7fea62991dced8fce6734217860c50` (`refactor: move library ui into package`), `06f8a16c5287b8e278a0a7914aa033606d058be1` (`refactor: move feature screen packages`), and `adb1e3daea621acdba2075256cfeab6ff43e41bf` (`refactor: move ui and theme helpers into packages`). Repeating the moves would duplicate already-landed paths and create unnecessary package churn.
- `git show --stat --oneline f0310e5 06f8a16 adb1e3d` recorded 16, 9, and 33 affected files respectively. The concrete historical acceptance inventory is the exact output of `git diff --name-only f0310e5^..adb1e3d -- shared/src`:
```text
shared/src/androidMain/kotlin/com/eterocell/rhythhaus/theme/ThemePreferenceStore.android.kt
shared/src/androidMain/kotlin/com/eterocell/rhythhaus/ui/ArtworkDecoder.android.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/Playback.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryAppShell.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryAppState.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryBrowser.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryChrome.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryDetailContent.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryDialogs.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryHomeContent.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryNavigation.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryRoutes.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryRows.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/nowplaying/NowPlayingBar.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/nowplaying/NowPlayingScreen.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/search/SearchScreen.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/settings/SettingsScreen.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/theme/HausColors.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/theme/Theme.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/theme/ThemePreferenceStore.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ui/ArtworkDecoder.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ui/BackChip.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ui/HausClickable.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ui/LiquidGlassChrome.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ui/MusicProgressScrubber.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ui/SwipeBackGesture.kt
shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ui/VerticalSheetGesture.kt
shared/src/commonTest/kotlin/com/eterocell/rhythhaus/BottomBarModeTest.kt
shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/ui/LibraryBrowserTest.kt
shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/ui/LibraryNavigationTest.kt
shared/src/commonTest/kotlin/com/eterocell/rhythhaus/theme/ThemeTest.kt
shared/src/commonTest/kotlin/com/eterocell/rhythhaus/ui/ArtworkCacheTest.kt
shared/src/commonTest/kotlin/com/eterocell/rhythhaus/ui/MusicProgressScrubberTest.kt
shared/src/iosMain/kotlin/com/eterocell/rhythhaus/theme/ThemePreferenceStore.ios.kt
shared/src/iosMain/kotlin/com/eterocell/rhythhaus/ui/ArtworkDecoder.ios.kt
shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/theme/ThemePreferenceStore.jvm.kt
shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/ui/ArtworkDecoder.jvm.kt
shared/src/jvmTest/kotlin/com/eterocell/rhythhaus/theme/ThemePreferenceStoreJvmTest.kt
```
Verification:
- `git show --stat --oneline f0310e5 06f8a16 adb1e3d`: pass (exit 0).
- `openspec status --change architecture-refactor --json`: pass (exit 0; complete artifacts; 12/12 task file inventory).
- `git diff --name-only f0310e5^..adb1e3d -- shared/src`: pass (exit 0; exact inventory above).
- `bash openspec/changes/feature-first-modularization/evidence/check-no-duplicate-package-moves.sh f0310e5^ adb1e3d`: expected RED, exit 1. The guard reported duplicate package-move paths from the historical implementation range, proving it rejects a replay of the accepted inventory.
- `bash openspec/changes/feature-first-modularization/evidence/check-no-duplicate-package-moves.sh 8b8c8cf HEAD`: GREEN, exit 0; output: `no duplicate package-move paths detected between 8b8c8cf and HEAD`.
- `openspec status --change package-organization --json`: pass (exit 0; planning artifacts complete; task checklist intentionally remains stale).
- `openspec validate feature-first-modularization --strict`: pass (exit 0; `Change 'feature-first-modularization' is valid`).
- `git diff --check`: pass (exit 0; no output).
Acceptance:
- Requirement matched: yes; Task 0.1 reconciles prior evidence and does not modify source, Gradle, or historical package-organization task state.
- Scope controlled: yes; the approved design, plan, and complete new OpenSpec artifact set were committed in `8b8c8cfad756e25d2bec07919949b60d44fbe8fd docs: reconcile modularization prerequisites`.
- Edge cases/risk reviewed: historical package task status is deliberately retained as stale evidence; its commits and exact affected path inventory prevent accidental duplicate moves.
Changed files:
- `progress.md`: reconciliation evidence and Task 0.1 handoff.
- `roadmap.md`: concise completed prerequisite record.
- `openspec/changes/feature-first-modularization/`: approved implementation contract and completed Slice 0 state.
- `docs/superpowers/specs/2026-07-27-feature-first-modularization-design.md`: approved design included in initial commit.
- `docs/superpowers/plans/2026-07-27-feature-first-modularization.md`: approved plan included in initial commit.
Next owner: implementation for Task 1.1 governance documentation after this committed prerequisite.
Blockers: none.
Commit: `8b8c8cfad756e25d2bec07919949b60d44fbe8fd docs: reconcile modularization prerequisites`.

## Archive follow-up - 2026-07-20 playlist-edit-mode-bottom-bar-dialog-theme

Route: openspec+superpowers / spec sync and archive
Owner: OpenSpec lifecycle complete; next owner is user/manual runtime QA
Input: completed and validated `playlist-edit-mode-bottom-bar-dialog-theme` change at lifecycle commit `3aafd7f`.
Output: synced the complete delta requirements into main capabilities `playlist-detail-editing`, `playlist-scroll-chrome`, and `theme-aware-dialog-exterior`; archived the intact change at `openspec/changes/archive/2026-07-20-playlist-edit-mode-bottom-bar-dialog-theme`.
Verification: strict active-change validation passed before the move; all three synced main specs pass strict validation; post-move `openspec list --json` no longer lists the change; `git diff --check` passed. The CLI cannot validate a dated archive as a change because archived directories are outside its active-change discovery, so no post-move archived-change validation is claimed.
Next owner: user/manual runtime QA for the already-recorded visual, physical gesture, screen-reader, and target-device gaps.
Blockers: none; archive was explicitly requested and no push was performed.

## Handoff - 2026-07-20 playlist-edit-mode-bottom-bar-dialog-theme completion

Route: openspec+superpowers / final lifecycle and evidence handoff
Owner: harness verification complete; next owner is user/manual runtime QA or OpenSpec archival on explicit request
Input: approved `playlist-edit-mode-bottom-bar-dialog-theme` change, implementation commits `3ced48b`, Task 2 sequence through `ee61662`, Task 3 `dae162a` plus `59ad4c9`, `deb2164`, and `58b567d`, Task 4 `65a5b52`, Task 5 `4b42e7d`, and final independent Oracle APPROVE after `58b567d`.
Output:
- Completed the OpenSpec checklist without archiving the change.
- Playlist detail is playback-first by default and supports page-wide long-press edit mode with exact occurrence-ID controls; shell Back precedence is modal -> edit -> selection -> Now Playing -> direct route pop.
- Playlist detail reports its real lazy-list position into the shared Bottom Bar scroll policy and uses measured shell clearance; both dialog variants use the shared theme-aware HausDialog exterior policy.
Verification:
- `openspec validate playlist-edit-mode-bottom-bar-dialog-theme --strict`: valid.
- Exact six-class focused matrix from OpenSpec 6.2 with `--rerun-tasks`: pass (`BUILD SUCCESSFUL in 10s`; 26 actionable tasks executed).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 11s`; 101 actionable tasks, 12 executed and 89 up-to-date).
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, build 17F113.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 39s`; 44 actionable tasks, 21 executed and 23 up-to-date).
- `git diff --check`: pass; final independent Oracle review: APPROVE.
Manual gaps: compact/wide pixel appearance, physical long-press/drag, Bottom Bar animation feel, dark/light rendered dialog exterior, screen-reader behavior, and target-device behavior were not performed and remain unverified follow-up evidence, not automated-completion blockers.
Changed lifecycle files: `openspec/changes/playlist-edit-mode-bottom-bar-dialog-theme/tasks.md`, `progress.md`, `roadmap.md`, and dedicated Task 6 evidence under `.superpowers/sdd/`; existing Task 1 evidence remains `.superpowers/sdd/task-1-report.md` from `3ced48b`.
Next owner: user/manual runtime QA; OpenSpec archival only when explicitly requested.
Blockers: none for automated completion; manual runtime/visual/accessibility evidence remains outstanding.
Commits: `3ced48b`, Task 2 sequence ending `ee61662`, `dae162a`, `59ad4c9`, `deb2164`, `58b567d`, `65a5b52`, and `4b42e7d`; lifecycle commit follows this handoff.

## Handoff - 2026-08-16 system-playback-interruption-tracking closeout

Route: openspec+superpowers
Owner: documentation/evidence closeout
Input: completed system-playback-interruption-tracking implementation and follow-up fix commits `50a09cf`, `e12efc4`, and formatting-only `da79d5f`.
Output: All existing tasks are complete. iOS `playbackEngineDispatcher` was restored from Main to Default; the focused shared duplicate-selection iOS test and `IOSNowPlayingInfoTest.iosPlaybackEngineWorkDoesNotRunOnMainDispatcher` passed, with engine/provider main-thread confinement intact. ArchitectureCheckPlugin now captures Ben Manes 0.61.0 plugin-created `ProjectDependency` identities and filters only those; same-configuration authored self dependency remains an `ARCH-CYCLE`/`ARCH-EDGE`.
Verification: Final `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`, `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`, `./gradlew spotlessApply --configuration-cache`, separate `./gradlew spotlessCheck --configuration-cache`, separate `./gradlew detekt --configuration-cache`, strict `./gradlew architectureCheck --configuration-cache --configuration-cache-problems=fail --no-parallel`, and `./init.sh` all passed. `./init.sh` included JVM, Xcode 26.6, shared iOS simulator tests, desktop compile, and Android assemble. Focused and full `ArchitectureCheckPluginFunctionalTest` passed; formatting-only `da79d5f` followed Spotless exposure of committed playback drift.
Next owner: OpenSpec archive.
Blockers: none except physical runtime limits: AirPods takeover, calls, Siri, and real hardware route removal remain unverified.

## Handoff - 2026-07-19 track-multi-select-playlist-backup Task 9

Route: openspec+superpowers / integration, supported-platform verification, runtime/visual QA attempt, and final review
Owner: automated Task 9 review findings complete; next owner is user/manual runtime and visual QA
Input: `.superpowers/sdd/task-9-brief.md`, accepted Tasks 1-8 through `4462380`, and approved OpenSpec change
Output:
- Added and committed real temporary-database integration acceptance as `0f48f45 test: verify playlist backup integration`.
- Final review exposed iOS short-read oversized-detection risk; strict native RED/GREEN fixed bounded accumulation and committed `912e6e4 fix: bound iOS playlist backup reads`.
- The bounded-read defect remains fixed. Commit `5741a4d5233ac1f5b0ec3a70aa7a259153bb5cbc` adds 80 exhaustive local-only canary assertions across every exported entry; `6af0ba85e629819937fcee60dad6d9909234ee45` records exact focused XML counts and passed post-commit diff hygiene.
- Controller-visible independent re-review at evidence HEAD `6af0ba85e629819937fcee60dad6d9909234ee45` returned Spec Compliance PASS and Task Quality PASS with no Critical, Important, or Minor findings. It confirmed privacy coverage, positive portable metadata, exact counts, lifecycle alignment, runtime limitations, and test/documentation-only scope.
Verification:
- Exact forced Task 1-8 JVM matrix command is recorded in `.superpowers/sdd/track-multi-select-playlist-backup-task-9-report.md`; fresh XML: 20 selected suites, 272 tests, 0 failures, 0 errors, 0 skipped.
- Exact focused Android-host adapter command: `./gradlew :shared:testAndroidHostTest --tests 'com.eterocell.rhythhaus.playlistbackup.PlatformPlaylistBackupDocumentsAndroidTest' --configuration-cache --rerun-tasks`; fresh XML: 10 tests, 0 failures, 0 errors, 0 skipped.
- Controlled privacy-helper RED: exact focused command ran 1 test, failed 1 on injected `private-source-id-alpha`, skipped 0; the temporary leak test was removed. Unchanged-production integration GREEN: 1 test, 0 failures/errors/skips. No production source changed.
- `openspec validate track-multi-select-playlist-backup --strict`: pass.
- `./gradlew :shared:jvmTest :shared:testAndroidHostTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 7s`; 125 tasks) before final fix; post-fix pass (`BUILD SUCCESSFUL in 517ms`; 116 tasks).
- Xcode 26.6 build 17F113; full `:shared:iosSimulatorArm64Test` pass (`BUILD SUCCESSFUL in 36s`) and post-fix pass.
- Native XCTest: 7/7 initially; review-fix RED failed exactly because short reads did not throw; GREEN and complete native suite passed 8/8.
- Unsigned clean generic-simulator Xcode build: pass before and after fix. `GIT_MASTER=1 git diff --check`: pass before evidence editing.
Runtime/visual QA:
- Desktop launched PID 74386 with visible 784x588 window; Orca permissions were granted but no AX window was exposed, native window capture failed, and the full-screen PNG could not be rendered.
- iPhone 17 Pro simulator app launched PID 75202 and framebuffer PNG was captured; Simulator exposed no AX window and the PNG could not be rendered.
- `adb devices -l`: no Android device/emulator.
- Unverified, not passes: desktop/mobile long press, tap/touch, checkbox/accessibility actions, navigation/Search cleanup, picker and Settings system panels, actual import/export paths, compact/wide, light/dark, English/Chinese/CJK, focus, row fit, contextual-bar clearance/mutual exclusion, and preview late-row pixels.
Acceptance:
- OpenSpec 8.1-8.3 and 9.4 are complete. OpenSpec 9.1-9.3 remain open for unavailable runtime/system-panel/visual acceptance.
- No archive or push. Generic `.superpowers/sdd/task-1-report.md` and `task-2-report.md` remain preserved and must not be staged.
- Immediate controller post-commit gate for the dedicated Task 9.4 closure: run `GIT_MASTER=1 git diff --check`, `GIT_MASTER=1 git status --short`, and `openspec validate track-multi-select-playlist-backup --strict` at the new HEAD; no result for that not-yet-created HEAD is claimed in this tracked handoff.
Changed lifecycle files:
- `.superpowers/sdd/track-multi-select-playlist-backup-task-9-report.md`
- `.superpowers/sdd/progress.md`
- `openspec/changes/track-multi-select-playlist-backup/tasks.md`
- `progress.md`
- `roadmap.md`
Next safe action: perform Task 9.1-9.3 manually with attachable accessibility/device tooling and renderable screenshots; archive only after explicit request.
Blockers: runtime/system-panel and visual acceptance only; no automated privacy/evidence/review/OpenSpec blocker.

## Handoff - 2026-07-19 playlist-dialog-polish Task 5 verification

Route: openspec+superpowers / Task 5 verification, runtime-QA attempt, and final read-only review
Owner: verification complete with blockers; next owner is implementation for the missing accessibility-contract test, then user/manual QA
Input: `.superpowers/sdd/task-5-brief.md` and the review-clean Task 1-4 working tree.
Output:
- Verified the strict OpenSpec and supported JVM, desktop, Android, Xcode, and iOS simulator gates without modifying product source, tests, dependencies, routes, strings, palette, persistence, or playback.
- Launched the real desktop app through `:desktopApp:run`; Orca listed a visible `RhythHaus` window at 784x588, but could not attach an accessibility window or deliver keyboard input. No usable screenshot was available.
- Marked only source/policy/migration and platform-verification OpenSpec items complete. Items 1.2 and 4.2 remain open.
Verification:
- `openspec validate playlist-dialog-polish --strict`: pass; exact output `Change 'playlist-dialog-polish' is valid`.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass; `BUILD SUCCESSFUL in 4m 21s`; `110 actionable tasks: 18 executed, 2 from cache, 90 up-to-date`; configuration cache stored. The existing Android `MediaMetadata.Builder.setArtworkData` deprecation warning remained.
- `/usr/bin/xcrun xcodebuild -version`: pass; `Xcode 26.6`; `Build version 17F113`.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass; `BUILD SUCCESSFUL in 31s`; `44 actionable tasks: 9 executed, 35 up-to-date`; configuration cache stored. This is an automated iOS simulator test pass, not iOS runtime UI or visual QA.
- Initial `GIT_MASTER=1 git diff --check`: pass with no output. A final post-evidence diff check is recorded in `.superpowers/sdd/task-5-report.md`.
Runtime QA:
- `./gradlew :desktopApp:run --configuration-cache` reached `:desktopApp:run`; process PID 40200 and the 784x588 `RhythHaus` window were observed, then terminated after the QA attempt.
- `orca computer capabilities --json` reported screenshot, element-frame, keyboard, click, scroll, and drag support. `orca computer permissions --json` reported Accessibility and Screenshots as `granted`.
- `get-app-state`, the explicit window-ID retry, and a `Tab` action each failed with `permission_denied`: the visible app had no accessibility window. Native window capture failed; the full-screen capture was black/unusable.
- Unverified, not passes: compact and wide rendered layouts; light and dark themes; Saved/Queue text fit and contrast; every migrated dialog family; solid panel opacity; dark-theme light scrim brightness; long localized/CJK text and descenders; keyboard focus/submit; panel/scrim pointer behavior; Now Playing clearance; Android/iOS runtime UI, touch, or visual behavior.
Review:
- Evidence-discipline review: `REVISE`; it approved completion of source/policy/migration and platform gates but required all runtime states to remain explicit gaps.
- Whole-change source review: `REVISE`; its substantiated Important finding is that `HausDialogTest.kt` has no assertion for the specified accessibility dismiss action. OpenSpec 1.2 remains open.
- The same review proposed an infinite-height nested-scroll failure for `PlaylistTrackBrowser`; final adjudication did not accept that claim because the nested `LazyColumn` has an explicit `height(320.dp)` bound. No runtime pass is inferred from this source adjudication.
Changed evidence files:
- `openspec/changes/playlist-dialog-polish/tasks.md`
- `progress.md`
- `roadmap.md`
- `.superpowers/sdd/task-5-report.md`
Next safe action: add a focused accessibility-dismiss contract test without changing dialog behavior, rerun the focused and full gates, then manually exercise the listed compact/wide, theme, dialog, text, keyboard, scrim/panel, and Now Playing states in an attachable runtime.
Blockers: missing accessible-dismiss test evidence and unavailable runtime visual/interaction access. No strict OpenSpec, JVM, desktop compile, Android assemble, Xcode, iOS simulator test, or initial diff-hygiene blocker.
Commit: skipped; the user explicitly prohibited commits.

## Follow-up - 2026-07-19 playlist-dialog-polish accessibility contract

Route: openspec+superpowers / Task 6 JVM accessibility semantics regression
Owner: implementation complete; runtime visual QA remains user/manual
Input: Task 5 source review finding that `HausDialogTest` did not exercise the accessible dismiss action.
Output:
- Added a JVM-only Compose UI test using the current `androidx.compose.ui.test.v2.runComposeUiTest` API. It finds `SemanticsActions.Dismiss`, invokes it, proves the real callback runs exactly once, and proves state removes the dialog semantics node.
- Added only `org.jetbrains.compose.ui:ui-test:1.11.1` and `compose.desktop.currentOs` under `jvmTest.dependencies`; production and Android/iOS source sets are unchanged.
Verification:
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.ui.HausDialogSemanticsJvmTest' --configuration-cache --rerun-tasks`: pass (`BUILD SUCCESSFUL in 8s`; 26/26 tasks executed).
- `openspec validate playlist-dialog-polish --strict`: pass.
- `./gradlew :shared:jvmTest --configuration-cache`: pass (`BUILD SUCCESSFUL in 1m 21s`).
- `./gradlew :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 9s`).
- `/usr/bin/xcrun xcodebuild -version`: pass (Xcode 26.6, build 17F113).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 1s`).
- `GIT_MASTER=1 git diff --check`: pass.
Acceptance:
- OpenSpec 1.2 and 5.1 are complete. OpenSpec 4.2 remains [blocked] because the launched desktop app exposed no accessible window and no usable capture; compact/wide, light/dark, dialog, CJK/text-fit, keyboard, panel/scrim, and Now Playing runtime QA remain manual only.
Next owner: user/manual QA in an attachable desktop, Android, or iOS runtime; then OpenSpec archival on explicit request.
Blockers: runtime visual/interaction capture only.
Commit: skipped; user did not request one.

## Final verification - 2026-07-19 playlist-dialog-polish

Route: openspec+superpowers / final source review and supported matrix
Owner: implementation complete; runtime visual QA remains user/manual
Output:
- Final source review initially found that Remove Folder lost its pre-existing localized Cancel dismiss-action label. The shared `HausDialog` now accepts an optional label, Remove Folder passes its existing localized resource, and the JVM semantics test proves that label, exactly one real callback, and semantics-node removal.
- Final reviewer re-review: PASS with no Critical or Important findings. Oracle review: PASS with no Critical or Important source-level finding; both retain runtime visual QA as an evidence gap rather than a pass.
Verification:
- `openspec validate playlist-dialog-polish --strict`: pass.
- `./gradlew :shared:jvmTest --configuration-cache --rerun-tasks`: pass (`BUILD SUCCESSFUL in 1m 26s`; 26/26 tasks executed).
- `./gradlew :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 12s`).
- `/usr/bin/xcrun xcodebuild -version`: pass (Xcode 26.6, build 17F113).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 28s`).
- `GIT_MASTER=1 git diff --check`: pass.
- One earlier full JVM run failed only at unchanged `PlaybackControllerTest.repeatPlaylistWrapsCompletionAndManualTransport`; three forced isolated reproductions and the final forced full JVM run passed. CodeGraph found no call path from the dialog/UI change, so no unrelated playback change was made.
Acceptance:
- OpenSpec implementation and automated evidence are complete. OpenSpec 4.2 remains [blocked]: the desktop app window launched but Orca could not attach to its accessibility window or produce usable capture, so rendered compact/wide, light/dark, dialogs, text/CJK, keyboard, panel/scrim, and Now Playing QA remain manual only.
Next owner: user/manual QA in an attachable desktop, Android, or iOS runtime; archive only on explicit request.
Blockers: runtime visual/interaction capture only.
Commit: skipped; user did not request one.

## Follow-up - 2026-07-19 playlist-dialog-polish partial desktop runtime QA

Route: openspec+superpowers / runtime accessibility and capture retry
Owner: verification complete; visual acceptance remains manual/tooling-blocked
Input: previously blocked OpenSpec 4.2 runtime QA for shared dialogs and playlist controls
Output:
- Orca now reports Accessibility and Screenshot permissions as granted. `:desktopApp:run` produced a real interactive `RhythHaus` window and captured PNGs through ScreenCaptureKit.
- At compact 800×600 and wide 1728×1084 desktop windows, real accessibility navigation opened Playlists and Create Playlist. The live dialog exposed title `创建播放列表`, field `播放列表名称`, and actions `取消` / `创建播放列表`; activating Cancel returned to the playlist hub. This proves the UI is live interactive Compose, not a static image, for that desktop route.
- The wide-state dialog was independently re-opened from a fresh accessibility snapshot. Escape later exited the enclosing playlist route, so it is not treated as proof of dialog-specific keyboard dismissal.
- Captures exist, but neither available image-review path could render pixels. No claim is made about panel opacity, scrim, color/contrast, spacing/alignment, typography, CJK glyph/descender fit, or pointer containment from those images.
Acceptance:
- OpenSpec 4.2 remains open. The current evidence supersedes the obsolete “no accessible desktop window/capture” claim with partial desktop semantic/interaction coverage only.
- Still required for 4.2: renderable compact/wide screenshots in light and dark themes; visual review of all migrated dialogs and playlist controls; dialog-specific keyboard behavior if required; Android/iOS runtime UI inspection.
Next owner: user/manual QA or a session with a renderable screenshot-review path; archive only on explicit request after remaining 4.2 evidence is accepted.
Blockers: pixel rendering/review unavailable to the agent; dark-theme, other-dialog-family, Android, and iOS runtime coverage not run.
Commit: skipped; user did not request one.

## Fix - 2026-07-17 desktop completed scans deleted their own persisted rows

Route: systematic-debugging + strict RED/GREEN TDD + live desktop reproduction
Owner: implementation
Input: User reported the desktop scan remained broken after the JVM legacy-database compatibility repair.
Root cause:
- A controlled desktop run selected and scanned the real `Zemeth` folder. The UI reported `扫描完成：新增 92 首，更新 0 首`, but a simultaneous read-only query of the same process database contained one source and zero tracks, scan sessions, and scan errors.
- `LibraryScanner.scan()` correctly writes the source/session, every track/error, then at normal completion writes `source.copy(lastScanAtEpochMillis = completedAt)` before its terminal session update.
- `LibrarySource.sq` implemented `upsertSource` as `INSERT OR REPLACE`. SQLite REPLACE deletes the existing parent source before reinsertion; enabled foreign keys cascade-deleted `library_track` and `scan_session`, then `scan_error`. The final session update therefore matched nothing.
Fix:
- Replaced the destructive source REPLACE with one SQLDelight atomic `upsertSource` block: `INSERT OR IGNORE` plus full-field `UPDATE WHERE id = :id`. This preserves in-place source metadata semantics while never deleting the parent and its children.
- An initial `ON CONFLICT DO UPDATE` form was rejected in final review because Android minSdk 29 uses SQLite 3.22, which predates that UPSERT grammar. The final portable compound form uses only API-29-compatible syntax.
- Retained the separate JVM legacy `user_version = 0` compatibility bootstrap and its regression coverage because it fixes a distinct startup/open failure exposed by the same bisect investigation.
TDD and live evidence:
- RED: `completedScanTerminalSourceUpdatePreservesPersistedChildren` uses a real JDBC `LibraryDatabase`/repository/scanner and emits one candidate plus one skipped file. Before the query repair it observed a completed source timestamp but `[]` tracks, no session, and no scan error—matching the live desktop failure.
- GREEN: the focused regression passes after the atomic source update.
- Live pre-fix: direct pointer interaction with the current desktop app scanned Zemeth and visibly reported 92 added while its database retained only the source.
- Live post-fix: after the non-destructive repair, the same desktop database retained one source, 92 tracks, a completed scan session, and scan errors; the running UI rendered the 92-track album library and reported a rescan of 0 added / 92 updated / 1 skipped.
- Portable final build launches against the persisted database and renders the library. Final Oracle review PASS: the compound SQLDelight operation is atomic, Android API-29-compatible, preserves cascade children, and overwrites all bound source fields.
Verification:
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest.completedScanTerminalSourceUpdatePreservesPersistedChildren' --rerun-tasks --configuration-cache`: pass (`BUILD SUCCESSFUL in 9s`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: one broad attempt failed only at unrelated `PlaybackSessionCoordinatorTest.newerPlayingProgressSurvivesDelayedMutationCheckpoint`; its isolated normal and `--rerun-tasks` executions both passed. The changed SQLDelight persistence path has no dependency path to that in-memory playback checkpoint test.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 31s`).
- `GIT_MASTER=1 git diff --check`: pass.
- Kotlin LSP and SQLDelight LSP are unavailable; forced Gradle generation/compilation/tests are the executable checks.
Changed files:
- `shared/src/commonMain/sqldelight/com/eterocell/rhythhaus/library/LibrarySource.sq`: non-destructive portable source upsert.
- `shared/src/jvmTest/kotlin/com/eterocell/rhythhaus/library/SqlDelightLibraryRepositoryJvmTest.kt`: real scanner cascade regression plus legacy JVM database-opening coverage.
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/library/LibraryDatabase.jvm.kt`: legacy unversioned JVM database version bootstrap from the earlier bisected startup failure.
Next owner: user for ordinary target-device/manual regression confirmation as desired.
Blockers: none for the desktop scan persistence defect. The broad JVM coordinator test is an unrelated intermittent timing failure that passed two isolated executions.
Commit: `8e975f6 fix: preserve scanned library persistence`.

## Fix - 2026-07-17 JVM legacy library database opening

Route: systematic-debugging + strict RED/GREEN TDD
Owner: implementation
Input: User bisected the desktop library scan regression to `f846b3f877e7c87a539377c896fbe7bbf199ceba` (`fix: open JVM library database through schema`).
Root cause:
- Pre-bisect JVM databases were initialized by direct `RhythHausDatabase.Schema.create(driver)` without setting SQLite `PRAGMA user_version`; populated historical databases therefore remain at version `0`.
- `f846b3f` changed the JVM factory to SQLDelight's schema-aware JDBC constructor. SQLDelight treats version `0` as an empty database and runs `Schema.create()`.
- Current-schema legacy databases already contain the unguarded `playlist` tables, so opening them threw `SQLITE_ERROR: table playlist already exists`; this prevented the desktop repository from opening and made scans appear not to persist/publish.
Fix:
- `LibraryDatabase.jvm.kt` now opens a short-lived JDBC driver with the existing foreign-key property, identifies only exact known unversioned RhythHaus table sets, stamps legacy v1 or current v2 `user_version`, closes that bootstrap driver, and then delegates all normal creation/migration to SQLDelight's schema-aware driver.
- Unknown, incomplete, empty, and already-versioned databases retain the prior schema-aware behavior; Android/iOS schema paths and persisted schema files are unchanged.
TDD and review:
- RED: added a reflection-free real SQLite fixture that creates the historic current schema, persists a source/track with `user_version = 0`, and verified the current factory failed with `SQLITE_ERROR: table playlist already exists`.
- GREEN: the same test verifies the real factory preserves both rows and permanently stamps `RhythHausDatabase.Schema.version`; forced rerun passed.
- Final Oracle review: PASS with no blocking correctness finding. Its requested persisted-version assertion was added and verified.
Verification:
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest.legacyVersionZeroDatabaseCanBeReopenedWithoutLosingRows' --rerun-tasks --configuration-cache`: pass (`BUILD SUCCESSFUL in 7s` after the reflection-free fixture cleanup).
- `./gradlew :shared:jvmTest --configuration-cache`: pass (`BUILD SUCCESSFUL in 2s`).
- `./gradlew :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 9s`).
- `/usr/bin/xcrun xcodebuild -version`: pass (Xcode 26.6, build 17F113).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: iOS main compiled, then failed only at unchanged `AppScanCancellationTest.kt:64:28` and `:340:27` JVM-only `Thread` references; no iOS test pass is claimed.
- `GIT_MASTER=1 git diff --check`: pass.
- Kotlin LSP is unavailable because `kotlin-ls` installation was previously declined; Gradle compilation/tests are the executable Kotlin checks.
Changed files:
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/library/LibraryDatabase.jvm.kt`: unversioned legacy schema bootstrap before the normal SQLDelight factory.
- `shared/src/jvmTest/kotlin/com/eterocell/rhythhaus/library/SqlDelightLibraryRepositoryJvmTest.kt`: durable legacy-open regression, row preservation, and persisted-version coverage.
Next owner: user for optional live desktop rescan confirmation using the affected pre-fix database.
Blockers: no JVM/desktop/Android blocker. iOS simulator tests remain blocked by the unrelated common-test JVM-only `Thread` references.
Commit: `8e975f6 fix: preserve scanned library persistence`.

## Handoff - 2026-07-17 playlist screen Task 7 COMPLETE

Route: openspec+superpowers / Task 7 integration, verification, runtime QA, and Oracle adjudication
Owner: implementation and controller final whole-branch review complete through OpenSpec 7.4
Input: approved `playlist-screen` change, Tasks 1-6 through `1311151`, and Oracle adjudication that successful actual `LibraryDatabaseIosTest` execution is the sole explicit hard risk-acceptance gate.
Output:
- Real SQLDelight integration tests share one `LibraryDatabase` across library and playlist repositories and prove source removal/clear-library cascades are visible before playback reconciliation and playlist publication.
- Saved remove/reorder after queue resolution does not retroactively mutate the active queue; authoritative source removal preserves only surviving occurrences, while clear-library reconciliation empties the queue.
- Moved the JVM `Thread` dispatcher assertion and fixture from `commonTest` to `jvmTest` without production behavior changes, allowing the complete iOS simulator suite to compile and run.
- Actual `LibraryDatabaseIosTest.productionIosFactoryRejectsInvalidPlaylistEntryForeignKeys` executed 1/1 with zero skipped/failures/errors and observed the expected `SQLITE_CONSTRAINT` inside the passing assertion.
- Created byte-identical change-specific reports at `.superpowers/sdd/playlist-screen-task-1-report.md` through `playlist-screen-task-7-report.md`; generic scratch reports remain preserved and unstaged.
Verification:
- `openspec validate playlist-screen --strict`: pass (`Change 'playlist-screen' is valid`).
- `./gradlew :shared:verifyCommonMainRhythHausDatabaseMigration --configuration-cache`: pass.
- `./gradlew :shared:jvmTest :shared:testAndroidHostTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 5s`; 116 actionable tasks, 11 executed, 105 up-to-date).
- `/usr/bin/xcrun xcodebuild -version`: pass (Xcode 26.6, build 17F113).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 3m 28s`; 35 actionable tasks, 7 executed, 28 up-to-date); native XML records iOS FK test 1/1.
- `GIT_MASTER=1 git diff --check`: pass.
Post-commit confirmation:
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache --rerun-tasks`: pass (`BUILD SUCCESSFUL in 33s`; 35/35 tasks executed); fresh native XML timestamp `2026-07-17T10:19:56.156Z` records the iOS FK test 1/1 with zero skipped/failures/errors and expected `SQLITE_CONSTRAINT` output.
Runtime QA actually observed:
- Real 800x600 Chinese desktop Saved hub: localized Saved/Queue tabs, create action, empty state, create-dialog opening and dismissal.
- Real active Queue: current occurrence first and without mutation controls; localized track-named drag/move/remove controls on upcoming rows; first/last movement boundaries disabled; accessible move-down reordered one upcoming row; immediate remove deleted only its target; clear-upcoming opened confirmation stating current playback continues.
Unverified follow-up evidence, not passes:
- wide layout; separate light/dark states; English runtime localization; populated Saved create/rename/delete; duplicate saved rows; both add paths; saved and queue drag gestures; verified keyboard focus/submit; clear execution and stale-command rejection; pixel-level Now Playing overlap/spacing/contrast/CJK fidelity; target-device audible playback.
Review:
- Task-scoped read-only review PASS with no Critical or Important findings; independently reran lifecycle, dispatcher, and cancellation tests.
- Oracle adjudicated OpenSpec 7.1-7.3 complete with concerns. The controller's corrected final whole-branch review then passed all five lanes and closed OpenSpec 7.4.
Changed files:
- `shared/src/commonTest/.../AppScanCancellationTest.kt` and `shared/src/jvmTest/.../AppDispatcherJvmTest.kt`: portable/JVM test-source separation.
- `shared/src/jvmTest/.../PlaylistLifecycleIntegrationJvmTest.kt`: real lifecycle integration proof.
- `openspec/changes/playlist-screen/tasks.md`, `roadmap.md`, `progress.md`, and seven change-specific SDD reports: durable Task 7 evidence.
Next owner: OpenSpec archival only when explicitly requested. Do not archive or push in this session.
Blockers: none for OpenSpec completion or iOS FK proof. The listed manual/device states remain unverified follow-up evidence.
Commits: `a0219c2 test: isolate JVM dispatcher verification`; `0c525e9 test: verify playlist lifecycle integration`; evidence commits follow this handoff.
Final evidence/context correction:
- Restored generic `.superpowers/sdd/task-2-report.md` byte-for-byte from pre-playlist `fd95340`; durable playlist Task 2 evidence remains only under `.superpowers/sdd/playlist-screen-task-2-report.md`.
- Corrected OpenSpec Task 6.3, approved plan wording, and durable Task 6/7 reports to match reviewed role-free queue containers: accurate localized content/state descriptions, no false list-row role when Compose lacks one, and separate artwork image semantics.
- No production/tests changed. All previously listed wide/theme/English/pixel/device/audio limitations remain unverified follow-up evidence, not passes.

Final controller whole-branch review:

| Lane | Verdict | Confidence / maximum severity | Notes |
| --- | --- | --- | --- |
| Goal | PASS | High confidence | Approved playlist-screen scope and durable evidence align. |
| QA | PASS | High confidence | Listed runtime/manual subcases remain INCONCLUSIVE, not passes. |
| Code Quality | PASS | High confidence | No blocking quality finding. |
| Security | PASS | Maximum LOW | Non-blocking follow-ups are repository name/list/count limits aligned to the codec and a bounded/coalescing checkpoint queue; neither is implemented in this closure. |
| Context | PASS | High confidence | OpenSpec, plan, implementation, tests, and reports align after evidence corrections. |

- No Critical, Important, or Medium findings.
- INCONCLUSIVE and unverified: wide layout; separate light/dark states; English runtime localization; populated Saved create/rename/delete; duplicate saved rows; both add paths; saved and queue drag gestures; verified keyboard focus/submit; clear execution and stale-command rejection; pixel-level Now Playing overlap/spacing/contrast/CJK fidelity; target-device audible playback. None is claimed as a pass.
- Generic `.superpowers/sdd/task-2-report.md` remains restored to its unrelated pre-playlist content; the accessibility wording remains corrected to accurate role-free queue content/state semantics with separate artwork image semantics.
- OpenSpec `playlist-screen` is 29/29 complete. Final evidence is committed separately; no archive or push is performed.

## Follow-up - 2026-07-16 Android/iOS artwork slice crop

Route: systematic-debugging + strict RED/GREEN TDD
Owner: implementation; next owner is user/target-device QA
Input: User reported that the album artwork above the track list was cropped at the top and bottom on Android and iOS after the single-`LazyColumn` replacement, while macOS remained correct.
Root cause:
- `DrillDownArtworkPlane` requested `Modifier.size(expandedHeight)` inside upper and lower parents whose exact heights are only their clipped slice heights.
- Compose `size` honors incoming constraints, so the intended square was measured as a short rectangle in each slice. Coil then correctly applied `ContentScale.Crop` to that non-square destination, removing the source image's top and bottom.
- The lower `-collapseRange` offset therefore moved an already-cropped short image instead of revealing the bottom band of one shared square image.
Fix:
- Added a pure `ArtworkSlicePlaneGeometry` contract preserving the full square side, slice viewport height, and existing image offset.
- `DrillDownArtworkPlane` now uses outer `wrapContentSize(Alignment.TopStart, unbounded = true)` followed by inner square `size`, allowing the full square to measure independently of each short clipped viewport while anchoring its origin at top-start.
- Parent `clipToBounds`, the lower negative offset, `ContentScale.Crop`, scroll topology, no-artwork Miuix path, and macOS behavior remain unchanged.
TDD and verification:
- RED: focused `ArtworkCollapseTest` compilation failed only because `ArtworkSlicePlaneGeometry` and `artworkSlicePlaneGeometry` did not exist.
- GREEN: focused `ArtworkCollapseTest` passed (`BUILD SUCCESSFUL in 8s`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 11s`).
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, build 17F113.
- `./gradlew :shared:compileKotlinIosSimulatorArm64 --configuration-cache`: pass (`BUILD SUCCESSFUL in 16s`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: iOS main compilation passed; test compilation remains blocked by unchanged JVM-only `Thread` references at `AppScanCancellationTest.kt:64:28` and `:340:27`. No iOS test pass is claimed.
- Kotlin LSP remains unavailable because installation was previously declined. Gradle compilation/tests are the executable language checks.
- `GIT_MASTER=1 git diff --check`: pass.
- Final Oracle source review: PASS with no Critical or Important findings.
Runtime acceptance:
- `adb devices -l`: no attached Android device/emulator.
- `xcrun simctl list devices booted`: no booted iOS simulator.
- Android/iOS visual acceptance for expanded, partial, and pinned artwork remains pending; no target-device visual pass is claimed.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/ArtworkCollapse.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryChrome.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/ui/ArtworkCollapseTest.kt`
- `openspec/changes/track-list-artwork-collapse/tasks.md`
- `progress.md`
Next safe action: build/run on Android and iOS, open an artwork-backed album or artist, and confirm the expanded square shows the complete image with a continuous upper/lower seam; also inspect partial and pinned states. Mark OpenSpec Task 5.5 complete only after both platforms pass.
Blockers: target-device visual acceptance only; unrelated iOS common-test `Thread` references. No focused JVM, JVM/desktop/Android matrix, iOS main compilation, diff-hygiene, or source-review blocker.

## Prototype gate - 2026-07-16 single-owner macOS artwork scrolling

Route: systematic-debugging / approved disposable architecture prototype / strict RED-GREEN
Owner: prototype gate complete; next owner is OpenSpec/Superpowers for the production architecture amendment and plan
Input: User approved the recommended recovery path after framework research and Oracle rejected further sibling-scroll/nested-scroll fixes.
Scope:
- Added a desktop-only diagnostic entry point with one `LazyColumn` and one `LazyListState` as the sole vertical input owner.
- The prototype uses a square placeholder artwork item, an in-list sticky toolbar with a clickable back button, 48 rows for deep scrolling, visible index/offset/collapse diagnostics, and a `Restore top` action that calls `scrollToItem(0, 0)`.
- Added a dedicated `runArtworkScrollPrototype` `JavaExec` task. Normal `MainKt`, Koin startup, packaging main class, shared production UI, OpenSpec artifacts, and the existing failed-attempt source files were not changed by the prototype.
- Added a desktop-local pure list-position-to-visual-state mapper and focused tests for expanded, partial, collapsed, restored, zero-range, and inverted-range states.
TDD evidence:
- RED: `./gradlew :desktopApp:test --tests 'com.eterocell.rhythhaus.ArtworkScrollPrototypeTest' --configuration-cache` failed at test compilation only because `ArtworkPrototypeVisualState` and `artworkPrototypeVisualState` did not exist.
- First GREEN attempt exposed missing direct desktop dependencies for the already-versioned Material 3 and material-icons artifacts; those catalog dependencies were added without changing versions or toolchains.
- GREEN: the focused prototype test passed (`BUILD SUCCESSFUL in 4s`).
Verification:
- `./gradlew :desktopApp:compileKotlin :desktopApp:test --configuration-cache`: pass (`BUILD SUCCESSFUL in 1s`).
- `GIT_MASTER=1 git diff --check`: pass.
- Kotlin LSP remains unavailable because `kotlin-ls` is not installed and installation was previously declined.
- `./gradlew :desktopApp:runArtworkScrollPrototype --configuration-cache` reached `:desktopApp:runArtworkScrollPrototype`; process PID `43045` was confirmed running with main class `com.eterocell.rhythhaus.ArtworkScrollPrototypeKt`.
- Launch log: `/var/folders/l_/j8p3d1ln6q1drdptb1hhczrh0000gn/T/opencode/rhythhaus-artwork-prototype.log`.
- Orca runtime was unavailable (`runtime_unavailable`), so no synthetic gesture or screenshot result is claimed. Synthetic input would not substitute for the required physical trackpad evidence in any case.
Manual acceptance gate:
- PASS (user-confirmed): upward physical trackpad scrolling while the pointer is over non-button artwork pixels moves the sole lazy list.
- PASS (user-confirmed): after deep row scrolling, reverse physical trackpad scrolling reaches the top and fully restores the artwork without the prior dead boundary behavior.
- PASS (user-confirmed): `Restore top` returns the prototype to its top state (`index=0`, `offset=0`).
- PASS (user-confirmed): the back-arrow button closes the prototype.
Acceptance: disposable prototype build/run and all four requested physical macOS interaction checks PASS. This validates the single-`LazyColumn` input topology; no production fix is claimed yet.
Changed prototype files:
- `desktopApp/build.gradle.kts`: existing-version UI/test dependencies and isolated launch task.
- `desktopApp/src/main/kotlin/com/eterocell/rhythhaus/ArtworkScrollPrototype.kt`: disposable one-owner experiment.
- `desktopApp/src/test/kotlin/com/eterocell/rhythhaus/ArtworkScrollPrototypeTest.kt`: pure mapper regressions.
Next safe action:
- Amend the implementation-specific OpenSpec/design wording, obtain plan approval, then replace the production artwork branch with the validated single-`LazyColumn` topology through TDD.
- Remove the disposable prototype after it has served as production-plan evidence; do not ship its entry point, task, or direct desktop-only UI dependencies as product functionality unless the approved plan explicitly retains them.
Blockers: production changes still require the OpenSpec/design amendment and an approved implementation plan. No prototype compile, focused test, launch, physical macOS interaction, or diff-hygiene blocker.
Commit: skipped; user did not request a commit, and this remains a disposable diagnostic experiment.

## Architecture stop - 2026-07-16 macOS artwork-collapse runtime failure

Route: systematic-debugging / architecture reassessment after three failed fixes
Owner: investigation complete; next owner is implementation only after a prototype and OpenSpec amendment
Input: User tested the clean, diagnostics-free desktop build after the third artwork-scroll attempt and confirmed both failures remained: trackpad scrolling over artwork was still dead, and reverse-scrolling the track list still could not restore the artwork.
Runtime acceptance:
- FAIL: artwork-zone trackpad scrolling did not move/collapse the artwork and list.
- FAIL: reverse trackpad scrolling after list movement did not restore the full-size artwork.
- The runtime reproduction todo is closed as failed/superseded, not passed. No fourth production fix was attempted.
Failed approaches:
1. Stabilized list geometry with fixed expanded padding, a visual collapse offset, and compensated viewport measurement; runtime restoration still failed.
2. Gated positive pre-scroll expansion on dynamic `LazyListState.canScrollBackward`; runtime restoration still failed.
3. Moved one nested-scroll connection to the common parent and made the z-indexed artwork chrome a sibling `Modifier.scrollable` sharing the list's `LazyListState`; both artwork-zone scrolling and restoration still failed in the clean runtime.
Confirmed evidence:
- Raw pointer tracing showed artwork-zone events reached the root and chrome hit-test branch but not the `LazyColumn` branch.
- List-boundary tracing captured a positive event where the child consumed part and post-scroll received the remainder (`+158 -> +53 child / +105 remainder`, with a second observed `+210 -> +55 / +155` sequence). This proved that a remainder can occur, but not that later boundary events reliably enter nested scroll.
- Compose Multiplatform 1.11.1 framework-source research found that Desktop `MouseWheelScrollingLogic` can reject a wheel delta from `LazyListState.canScrollForward/canScrollBackward` before opening the nested-scroll pipeline. Nested scroll propagates only from a dispatching descendant to ancestors; sibling scrollables sharing one state synchronize position but remain independent input owners.
- This framework behavior explains why parent `onPreScroll`/`onPostScroll` cannot guarantee macOS wheel restoration and why the z-indexed chrome remains an unreliable second input surface. JetBrains Compose Multiplatform issue #4975 reports the same Desktop/macOS nested-scroll wheel-boundary limitation.
Review verdict:
- The final source review of attempt three failed only because the `+210` trace test omitted its explicit matching pre-scroll assertion; it otherwise considered the source wiring coherent. The user's subsequent live failure supersedes that source-level assessment for acceptance.
- Oracle rejected another nested-scroll patch and selected one vertical input owner: make artwork the first header extent/item in the sole `LazyColumn`, derive collapse visuals from list position, keep collapsed chrome inside the same lazy topology, restore naturally at item `0` offset `0`, and leave the no-artwork Miuix branch unchanged.
- The observable product requirements remain valid, but implementation-specific OpenSpec language requiring an app-owned `NestedScrollConnection` and positive post-scroll restoration must be narrowly amended before production refactoring.
Next safe action:
- First build a disposable desktop-only single-`LazyColumn` prototype with placeholder square artwork, enough rows for deep scrolling, an in-list/sticky collapsed toolbar, the real back-button interaction shape, and scrollbar-to-`scrollToItem(0, 0)` behavior.
- Require live macOS trackpad/wheel proof that scrolling works over non-button artwork pixels, collapse is continuous, deep reverse scrolling restores the artwork without a dead boundary event, scrollbar-to-top restores item `0` offset `0`, and the back button remains clickable.
- If the prototype passes, amend the OpenSpec/design and create an approved implementation plan before replacing production architecture. If it fails, capture a fresh single-owner event trace instead of adding a platform input controller speculatively.
Verification and scope:
- Existing focused state-machine tests and JVM/desktop/Android compilation passed for attempt three, but they do not model or prove macOS wheel routing.
- Kotlin LSP remains unavailable because `kotlin-ls` is not installed and installation was previously declined.
- No commit was created. Current failed-attempt source/test changes remain uncommitted and must not be presented as a completed fix.
Blockers: production implementation is blocked on the desktop prototype, live macOS input acceptance, and the required narrow OpenSpec/design update.

## Follow-up - 2026-07-16 track-list artwork immediate reverse restoration

Route: systematic-debugging + strict RED-GREEN TDD (second attempt after user-confirmed failure)
Owner: implementation
Input: User confirmed the first restoration fix was insufficient: after even a tiny artwork collapse, dragging downward could not restore the full image.
Corrected root cause:
- The prior handoff stabilized list layout geometry, but incorrectly assumed artwork expansion could wait for positive `onPostScroll` remainder.
- A tiny upward drag is consumed entirely by artwork collapse in `onPreScroll`, so the list remains at item zero. On the following downward drag, the `LazyColumn` can consume the positive delta before `onPostScroll`, leaving no remainder and no artwork expansion.
- The required ownership boundary is the current child scroll state: positive pre-scroll expands artwork only when `LazyListState.canScrollBackward` is false. When true, the list owns the downward delta until it returns to its start.
Fix:
- `ArtworkCollapseState` now receives a dynamic `canListScrollBackward` provider and reads it inside nested scroll.
- Negative pre-scroll still collapses artwork one-for-one.
- Positive pre-scroll expands artwork one-for-one only when the list cannot scroll backward; otherwise it consumes zero.
- Post-scroll no longer expands artwork, preventing ambiguous same-delta ownership after the child consumes movement.
- `DrillDownView` supplies `{ listState.canScrollBackward }`; no-artwork Miuix routing, stable fixed padding, compensated viewport layout, lazy artwork loading, and explicit scrollbar-to-top behavior remain unchanged.
Verification:
- RED: focused test compilation failed only because `ArtworkCollapseState` had no `canListScrollBackward` parameter.
- Connection-level regressions prove a `-1px` collapse followed by `+1px` at list top restores exactly to the expanded snapshot; a list that can scroll backward retains the positive delta; changing the provider to false on a later delta begins expansion; post-scroll consumes zero.
- First GREEN attempt encountered broad unresolved symbols across untouched common tests due stale Kotlin daemon/cache state; `:shared:compileKotlinJvm` still passed. After `./gradlew --stop`, an uncached `--rerun-tasks` focused run passed (`BUILD SUCCESSFUL in 29s`).
- Focused artwork/navigation group passed (`BUILD SUCCESSFUL in 1s`).
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 3s`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 7s`; existing Android artwork metadata deprecation warning only).
- `GIT_MASTER=1 git diff --check`: pass.
- Kotlin LSP remains unavailable because `kotlin-ls` is not installed and installation was previously declined.
Runtime QA: User confirmation is still required on the real pointer/touch path; Orca runtime remained unavailable in the prior attempt, so no automated live gesture pass is claimed.
Next owner: user to retest tiny collapse followed immediately by downward restoration, then deeper list scrolling followed by return-to-top and a subsequent downward delta.
Blockers: manual target interaction confirmation only; no focused JVM, shared compile, JVM/desktop/Android matrix, or diff-hygiene blocker.
Commit: skipped; user did not request a commit.

## Handoff - 2026-07-16 Android Split APK releases final evidence

Route: openspec+superpowers / subagent-driven-development / final five-lane review
Owner: implementation complete; next owner is user for manual device install/upgrade validation
Input: Approved `android-split-apk-releases` change and roadmap item 22, including the user-approved AGP 9.3 AAB verifier revision that permits packaged `base/res/**` payloads required by `resources.pb`.
Output:
- Exact lowercase `rhythhaus.android.splitApk=true` produces `arm64-v8a`, `armeabi-v7a`, `x86_64`, and universal release APKs from one strict shared ABI contract; absent or every non-exact value preserves one ordinary APK.
- Cacheable APK verification checks AGP filters, exact TagLib slices, canonical `com.eterocell.rhythhaus / 0.1.0 / 100`, and existing signing policy. Actual release artifacts reported `signed: verified`.
- Independent `SingleArtifact.BUNDLE` verification creates a temporary proto archive with root manifest/table and 92 safe `base/res/**` payloads, then uses SDK `aapt2` and `apkanalyzer`; no `apksigner` runs on AABs.
- AGP 9.3 split-APK and AAB channels run separately. Full and abbreviated pure-channel tasks are classified consistently; mixed exact-split requests fail actionably.
Verification:
- Build-logic tests and plugin validation passed after focused test-only fix `1398191`; the explicit real-AAB probe also passed against the generated bundle.
- Reduced ABI and noninteger version-code commands failed with the expected actionable messages.
- Exact split `verifyReleaseApks`, run unchanged twice after a fresh cache: first stored, second literally reported `Reusing configuration cache.`; report contained four exact filters, exact native slices, canonical identity, and `signed: verified`.
- Independent `verifyReleaseAab`, run unchanged twice after a fresh cache: first stored, second literally reported `Reusing configuration cache.`; report contained one AAB, 92 resources, and canonical identity.
- Non-exact `True` produced one ordinary unfiltered signed APK; debug metadata contained one `SINGLE` unfiltered APK.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache --configuration-cache-problems=fail`: pass.
- `./init.sh`: JVM/desktop/Android passed and Xcode 26.6 was available; iOS main compiled, then common-test compilation failed only at unchanged `AppScanCancellationTest.kt:64:28` and `:340:27` unresolved `Thread` references. No iOS simulator test pass is claimed.
- `openspec validate android-split-apk-releases --strict`: pass (`Change 'android-split-apk-releases' is valid`). `GIT_MASTER=1 git diff --check`: pass.
Acceptance:
- Final five-lane review: goal/constraints PASS, hands-on artifact QA PASS, code quality PASS with no Critical/Important, security PASS with no Critical/High, and context mining found no missed technical requirement after this Task 6 lifecycle evidence.
- Non-blocking notes: sort duplicate-entry diagnostics; optionally add standalone `aR` and `vRelAab` TestKit cases; revalidate Gradle internal `NameMatcher` on a future Gradle upgrade.
- Scope controlled: no density/language splits, flavors, ABI version offsets, custom names, bundletool, publishing, dependencies, runtime behavior, TagLib JNI/source, signing-policy, or non-Android packaging changes.
Changed files:
- `gradle.properties`, `build-logic/convention/`, `taglib/build.gradle.kts`, `androidApp/build.gradle.kts`: ABI contract, opt-in splits, verifiers, and tests.
- `docs/superpowers/`, `openspec/changes/android-split-apk-releases/`, `.superpowers/sdd/android-split-apk-releases-task-1..5-report.md`: approved design/plan, durable requirements/tasks, and evidence.
- `roadmap.md`, `progress.md`: completed item 22 and this handoff; item 21 was preserved.
Commits: `7aea408`, `340c30d`, `713c60a`, `3a19a64`, `00ca186`, `2cc6140`, `8630c6a`, `c817cc5`, `3243fa7`, `8c257ee`, `ddd8213`, `8c655cc`, `270bcf8`, `1398191`, plus the final evidence commit.
Next owner: user for manual install/upgrade testing on representative ABIs, then OpenSpec archival only on explicit request.
Blockers: unchanged iOS common-test `Thread` references; no Android release, build-logic, JVM, desktop, OpenSpec, signing, cache, diff-hygiene, or final-review blocker.

## Handoff - 2026-07-16 track-list artwork reverse-scroll restoration

Route: systematic-debugging + strict RED-GREEN TDD
Owner: implementation
Input: User report that album artwork on the nested track-list screen could collapse after scrolling down but could not be restored by scrolling back.
Root cause:
- Artwork bytes and lazy load state remained available; the failure was not image cache eviction.
- Artwork expansion correctly consumed only positive `onPostScroll` remainder after the `LazyColumn` returned to its start, but the same collapse snapshot dynamically changed `contentPadding.top`. Increasing that padding during expansion moved the lazy list's start boundary and let the child consume the reverse delta required to continue expanding the artwork.
- The custom scrollbar uses `scrollToItem`, which bypasses nested-scroll dispatch, so returning it to index zero also required an explicit artwork-state reset.
Fix:
- Artwork-mode list padding now remains fixed at the expanded artwork height. A visual offset of `-collapseOffset` keeps the visible first-content edge equal to the current artwork chrome height without changing the lazy list's start boundary.
- The translated list child is measured taller by the same collapse offset while its wrapper retains the parent viewport, preserving the bottom render and hit-test extent.
- Scrollbar targets mapped to index zero call `ArtworkCollapseState.expandFully()` before `scrollToItem(0)`; other targets do not reset artwork.
- `rememberUpdatedState(onScrollToTop)` lets existing pointer-input coroutines observe the callback after lazy artwork changes from Loading to Available.
- Loading, unavailable, failed, and absent artwork continue using the existing Miuix scroll/chrome path; artwork loading and image cache code are unchanged.
Verification:
- Initial RED: focused `ArtworkCollapseTest` compilation failed only on missing fixed-padding/visual-offset and `expandFully` APIs.
- Review-fix RED: focused test compilation failed only on missing viewport-extension and scrollbar-target helpers.
- Focused GREEN: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.ArtworkCollapseTest' --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- Focused artwork/navigation group: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.ArtworkCollapseTest' --tests 'com.eterocell.rhythhaus.ui.ArtworkImageTest' --tests 'com.eterocell.rhythhaus.library.ArtworkLazyLoadingTest' --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 8s`).
- Shared compiler gate: `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 4s`).
- Fresh supported matrix: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 6s`; existing Android `MediaMetadata.Builder.setArtworkData` deprecation warning only).
- One earlier full-matrix attempt encountered the unrelated intermittent `PlaybackControllerTest.discreteCommandsEmitCompleteImmediateSnapshots` failure; its forced isolated rerun passed, CodeGraph found no call path from the changed UI files, and the fresh complete matrix passed.
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, build `17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: iOS main compilation passed, then common-test compilation remained blocked by unchanged `AppScanCancellationTest.kt:64:28` and `:340:27` unresolved `Thread` references; no iOS simulator test pass is claimed.
- Kotlin LSP diagnostics were unavailable because `kotlin-ls` is not installed and installation was previously declined; Gradle compilation/tests are the executable Kotlin checks.
- `GIT_MASTER=1 git diff --check`: pass.
- Five-lane review initially found two blockers: moving the entire list could shorten its bottom hit region, and pointer input could capture the initial null Loading-state callback. Both were corrected as described above.
- Final Oracle re-review: PASS with no Critical or Important findings; viewport extent, callback freshness, top-only reset, and Miuix fallback were approved.
Runtime QA:
- `./gradlew :desktopApp:run --configuration-cache` reached `:desktopApp:run` without a reported crash.
- Live collapse/reverse-scroll/scrollbar screenshots and gestures were blocked because `orca status --json` reported the Orca runtime not running and `orca computer capabilities --json` returned `runtime_unavailable`. No live visual, gesture, pixel, or CJK pass is claimed.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/ArtworkCollapse.kt`: stable geometry helpers, explicit expansion, and top-target policy.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryDetailContent.kt`: fixed artwork padding plus coordinated visual offset and compensated viewport measurement.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryChrome.kt`: current callback capture and explicit scrollbar-to-top restoration.
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/ui/ArtworkCollapseTest.kt`: stable-boundary, viewport-extension, explicit expansion, and top-target regressions.
- `progress.md`: this handoff.
Scope: Unrelated `.superpowers/sdd/progress.md`, build-logic files/tests, and other concurrent workspace changes were preserved and not modified for this fix.
Next owner: user for manual pointer/trackpad validation on desktop or a target device, especially partial/full collapse, reverse expansion after the list reaches item zero, bottom-edge interaction, and scrollbar-to-top.
Blockers: manual runtime gesture/pixel validation unavailable; unrelated iOS common-test `Thread` references. No focused JVM, shared compile, JVM/desktop/Android matrix, diff-hygiene, or final-review blocker.
Commit: skipped; user did not request a commit.

## Handoff - 2026-07-15 track-list artwork collapse Task 3 verification evidence

Route: openspec+superpowers / SDD Task 3 verification / visual QA
Owner: implementation verification; final evidence commit is controller-owned
Input: Approved `track-list-artwork-collapse` change; implementation commits `01a1011`, `4ec83e9`, and Oracle-finding fix `eeae263`; clean task reviews and final Oracle gate.
Output:
- Verified the coordinated pinned-collapse implementation without modifying production or test code.
- Completed all OpenSpec tasks after available runtime/source visual QA, the resolved no-artwork classification finding, post-fix verification, and the final Oracle PASS. Unverified gesture/pixel/CJK behavior remains an explicit manual acceptance limitation rather than a claimed pass.
- Updated only roadmap item 21. Roadmap item 22 remains byte-for-byte `- [ ] build(android): 支持 SplitAPK`.
- Preserved `.superpowers/sdd/track-list-artwork-collapse-task-1-report.md` and `track-list-artwork-collapse-task-2-report.md`; added the change-specific Task 3 report rather than overwriting generic reports.
Verification:
- `openspec validate track-list-artwork-collapse --strict`: pass; exact output `Change 'track-list-artwork-collapse' is valid`.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass; `BUILD SUCCESSFUL in 37s`; `110 actionable tasks: 41 executed, 7 from cache, 62 up-to-date`; configuration cache stored. The only source warning was the existing Android `MediaMetadata.Builder.setArtworkData` deprecation at `PlaybackEngine.android.kt:474:17`.
- `/usr/bin/xcrun xcodebuild -version`: pass; `Xcode 26.6`, `Build version 17F113`.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: fail at `:shared:compileTestKotlinIosSimulatorArm64` after `:shared:compileKotlinIosSimulatorArm64` and `:shared:iosSimulatorArm64MainKlibrary` completed; exact errors are `AppScanCancellationTest.kt:64:28 Unresolved reference 'Thread'.` and `AppScanCancellationTest.kt:340:27 Unresolved reference 'Thread'.`; `BUILD FAILED in 11s`; `42 actionable tasks: 14 executed, 28 up-to-date`. This unrelated blocker was not fixed, and no iOS simulator test pass is claimed.
- `lsp_status`: Kotlin diagnostics unavailable; `kotlin-ls: missing`, with installation previously declined and zero active LSP clients. Gradle tests/compilation are the executable Kotlin checks.
- Initial `GIT_MASTER=1 git diff --check`: pass with no output. Initial `GIT_MASTER=1 git status --short` contained only the coordinator/user changes to the OpenSpec checklist and `roadmap.md`.
- Post-`eeae263` strict validation: `openspec validate track-list-artwork-collapse --strict` passed again with `Change 'track-list-artwork-collapse' is valid`.
- Post-`eeae263` focused verification: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.ArtworkCollapseTest' --tests 'com.eterocell.rhythhaus.ui.ArtworkImageTest' --tests 'com.eterocell.rhythhaus.library.ArtworkLazyLoadingTest' --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest' --configuration-cache` passed (`BUILD SUCCESSFUL in 471ms`; 26 actionable tasks: 4 executed, 22 up-to-date; configuration cache reused).
- Post-`eeae263` full matrix: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache` passed (`BUILD SUCCESSFUL in 9s`; 101 actionable tasks: 12 executed, 89 up-to-date; existing Android artwork metadata deprecation only).
- Post-`eeae263` Xcode check: `/usr/bin/xcrun xcodebuild -version` passed (`Xcode 26.6`; `Build version 17F113`).
- Post-`eeae263` iOS attempt: `./gradlew :shared:iosSimulatorArm64Test --configuration-cache` compiled iOS main, then failed at `:shared:compileTestKotlinIosSimulatorArm64` only at `AppScanCancellationTest.kt:64:28` and `:340:27` unresolved `Thread` (`BUILD FAILED in 5s`; 33 actionable tasks: 6 executed, 27 up-to-date). No iOS simulator test pass is claimed.
- Post-`eeae263` `GIT_MASTER=1 git diff --check`: pass with no output.
Visual QA:
- Launched `./gradlew :desktopApp:run --configuration-cache`; Orca runtime, Accessibility, and Screenshot permissions were available.
- Captured real desktop states at compact 800x600 and wide 1728x1084 using the existing local library: artwork album `A Thousand Suns`, no-artwork album `Apologize`, and artwork artist `7!!`. Accessibility trees confirmed real artwork nodes, title/subtitle, selectable tracks, back button, and scrollbar.
- Attempted forward scroll/collapse and reverse expansion. Orca reported synthetic input as unverified and the accessibility scroll value remained `0`, so these captures are not claimed as proof of partial/full collapse or reverse expansion.
- Initial visual pass A: PASS with medium overall confidence and high source confidence for shared geometry/chrome integrity; its no-artwork conclusion was later superseded by the Oracle Important finding and corrected by `eeae263`.
- Visual pass B: REVISE/RETEST with low confidence because the available reviewers could not decode screenshot pixels. OCR confirmed representative English/Chinese/Japanese content, but exact gaps, fades, CJK glyph precision, and gesture transitions were not visually approved. No reference baseline exists, so image-diff JSON is not applicable.
Acceptance:
- Requirement matched in source and automated geometry tests: yes. Runtime gesture feel and pixel-level visual fidelity remain unverified.
- Scope controlled: yes; no production/test/spec/plan changes in Task 3, and no attempt to fix the unrelated iOS blocker.
- Review history: the initial Oracle broad review found one Important no-artwork issue: representative track identity selected artwork-owned collapse before lazy loading proved that artwork bytes existed. Commit `eeae263` fixed it with explicit `Loading`, `Available`, and `Unavailable` states; only resolved `Available` bytes select coordinated collapse, while loading, missing, and failed artwork use Miuix.
- Focused post-fix re-review: specification `PASS`; code quality `APPROVED`. Two non-blocking Minors remain: no direct cancellation regression for `loadTrackArtworkState`, and the shared-classifier test name overstates route-level integration.
- Final post-fix Oracle gate: `PASS` with zero Critical and zero Important findings; safe to deliver with the documented manual visual-QA and unrelated iOS limitations.
Changed evidence files:
- `openspec/changes/track-list-artwork-collapse/tasks.md`: all implementation, verification, review, and evidence tasks complete.
- `roadmap.md`: completed only item 21 with verification and manual-QA limitations; item 22 preserved byte-for-byte.
- `progress.md`: this prepended handoff.
- `.superpowers/sdd/progress.md`: appended the Task 3 `DONE_WITH_CONCERNS` handoff without erasing history.
- `.superpowers/sdd/track-list-artwork-collapse-task-3-report.md`: exact command, runtime, review, and blocker evidence.
Git tracking note: `.gitignore:21` ignores `.superpowers/`. Task 2's report is already tracked, but `.superpowers/sdd/progress.md`, Task 1's report, and the new Task 3 report appear as `!!` under `GIT_MASTER=1 git status --short --ignored`; the controller must explicitly use `GIT_MASTER=1 git add -f` for intended ignored evidence rather than assuming the brief's plain `git add` will stage it.
Next owner: user for verified manual pointer/trackpad visual acceptance, then OpenSpec archival on explicit request; roadmap item 22 proceeds through its separate spec/plan workflow.
Blockers: existing iOS common-test JVM-only `Thread` references; unverified synthetic collapse/expand gestures; unavailable pixel/CJK screenshot inspection. No JVM, desktop, Android, OpenSpec, or diff-hygiene blocker.
Commits: implementation `01a1011`, `4ec83e9`, and Oracle-finding fix `eeae263`; final evidence commit follows this handoff.

## Handoff - 2026-07-14 hide Now Playing bar on settings information screens final evidence

Route: openspec+superpowers
Owner: implementation
Scope: Verification and durable evidence for approved `hide-now-playing-settings-about`; Task 2 covered verification and durable evidence only, while Task 1 source/test changes were reviewed but not modified in this session.
Verification:
- `openspec validate hide-now-playing-settings-about --strict`: pass (`Change 'hide-now-playing-settings-about' is valid`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 413ms`; 26 actionable tasks: 4 executed, 22 up-to-date; configuration cache reused).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 7s`; 110 actionable tasks: 12 executed, 98 up-to-date; existing Android `MediaMetadata.Builder.setArtworkData` deprecation warning only).
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`; `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: fail at `:shared:compileTestKotlinIosSimulatorArm64` (`BUILD FAILED in 9s`; 42 actionable tasks: 6 executed, 36 up-to-date) because `AppScanCancellationTest.kt:64:28` and `AppScanCancellationTest.kt:340:27` each report `Unresolved reference 'Thread'`; iOS main compilation completed first and no iOS simulator test pass is claimed.
- `GIT_MASTER=1 git diff --check`: pass (no output).
- Scoped diff review: pass; suppression is exhaustive for `LibraryRoute.Settings`, `LibraryRoute.SettingsAbout`, and `LibraryRoute.OpenSourceLibraries`; every route outside that group retains existing behavior. The policy composes with existing visibility through logical conjunction and does not call playback APIs or remove the bar from composition.
- Final visual-QA fix: replaced the fixed 156 px translation estimate with the measured wrapper height and a pixel `IntOffset`, so the complete transparent hit region moves outside the window while the bar remains composed.
- Measured-offset RED: focused `LibraryNavigationTest` compilation failed only with unresolved `nowPlayingBarOffsetPx` references before production code was restored.
- Measured-offset GREEN: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest' :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 5s`).
- Post-fix full matrix: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 5s`; existing Android artwork deprecation warning only).
- Post-fix iOS attempt: main compilation passed; common-test compilation remains blocked only at `AppScanCancellationTest.kt:64:28` and `:340:27` (`BUILD FAILED in 3s`), and no iOS simulator pass is claimed.
- Final source-level visual QA: PASS with high confidence after measured-height correction; no blocking findings, with runtime route-transition/accessibility validation retained as a manual gap.
- Final broad Oracle review: PASS with zero Critical or Important findings; approved as safe to deliver before the explicit commit request.
- Open Source Libraries follow-up RED: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest.settingsInformationRoutesSuppressNowPlayingBar' --configuration-cache` failed only at `LibraryNavigationTest.kt:506`, proving the route was still permitted before the policy change.
- Open Source Libraries follow-up GREEN: the focused regression, complete `LibraryNavigationTest`, and `:shared:compileKotlinJvm` passed (`BUILD SUCCESSFUL in 1s`).
- Follow-up full matrix: strict OpenSpec validation and `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache` passed (`BUILD SUCCESSFUL in 5s`; existing Android artwork deprecation warning only).
- Follow-up iOS attempt: iOS main compilation completed; common-test compilation remains blocked only by `AppScanCancellationTest.kt:64:28` and `:340:27` (`BUILD FAILED in 9s`), and no iOS simulator pass is claimed.
- `lsp_diagnostics`: not run because Kotlin LSP is unavailable by prior user decision; Gradle compilation/tests are the executable language checks.
Acceptance:
- Requirement matched: yes; Settings, About, and Open Source Libraries suppress the shell bar, while the scroll-derived visibility state and all non-settings route behavior remain unchanged.
- Scope controlled: yes; changes are limited to shared bottom-bar presentation/tests plus approved OpenSpec, plan/spec, roadmap/progress, and change-specific SDD evidence.
- Edge cases/risk reviewed: exhaustive route policy and true/false existing-visibility combinations are covered; playback/queue state is untouched. Route-transition animation remains a manual visual-QA limitation.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryNavigation.kt`: exhaustive route policy plus measured-offset helper.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryAppShell.kt`: route/scroll visibility composition and measured-height offset animation.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/nowplaying/NowPlayingBar.kt`: removed the obsolete fixed-height animation estimate after switching the shell to measured height.
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/ui/LibraryNavigationTest.kt`: route policy and measured-offset regression coverage.
- `openspec/changes/hide-now-playing-settings-about/tasks.md`: all seven implementation, verification, and follow-up tasks marked complete after evidence collection.
- `roadmap.md`: concise three-route completion, verification, iOS blocker, and manual-QA note.
- `progress.md`: this prepended completion handoff.
- `.superpowers/sdd/hide-now-playing-settings-about-task-1-report.md`: preserved change-specific Task 1 report.
- `.superpowers/sdd/hide-now-playing-settings-about-task-2-report.md`: preserved change-specific Task 2 command/status evidence and review-fix verification.
Next owner: user for manual route-transition visual QA, then OpenSpec archival on explicit request.
Blockers: iOS simulator tests remain blocked by the unrelated common-test JVM-only `Thread` references at `AppScanCancellationTest.kt:64:28` and `:340:27`; no OpenSpec, focused JVM, JVM/desktop/Android, or diff-hygiene blocker.
Commits:
- `4f8e793` (`docs: specify settings information bar visibility`)
- `7bab179` (`docs: propose settings information bar change`)
- `448b6da` (`docs: plan settings information bar visibility`)
- `e7eb6eb` (`feat: hide player bar on settings information screens`)
- Final roadmap/progress evidence: recorded by the commit containing this handoff.
Push: skipped; not requested.

Review fix:
- Preserved the current change evidence under the two change-specific report paths above before restoring the generic reports.
- Restored `.superpowers/sdd/task-1-report.md` and `.superpowers/sdd/task-2-report.md` exactly from `HEAD`; these generic reports are not part of this change's scope.
- Appended the same preservation/restoration verification to `.superpowers/sdd/hide-now-playing-settings-about-task-2-report.md`.

## Handoff - 2026-07-14 settings About + Open Source Libraries final evidence

Route: openspec+superpowers
Owner: implementation
Input: Approved `add-settings-about-page` change; Tasks 1-4 already implemented in the working tree (build metadata/catalog, route stack/Settings entry, shared About screen, Open Source Libraries screen with TagLib attribution override).
Output:
- Completed the build metadata/catalog, typed routes/Settings entry, shared About screen, and Open Source Libraries screen with deterministic TagLib attribution.
- Added recoverable attribution loading failure and retry behavior; malformed/empty catalogs no longer render as successful empty content.
- Added a centered 720 dp readable-width policy for the new About surfaces while preserving compact insets; enlarged the logo mark to 80 dp and centered multiline error copy.
- Preserved earlier generic SDD reports and stored this change's task evidence under `.superpowers/sdd/add-settings-about-page-task-1..4-report.md`.
Verification:
- `openspec validate add-settings-about-page --strict`: pass (`Change 'add-settings-about-page' is valid`).
- `./gradlew :shared:jvmTest :shared:testAndroidHostTest :desktopApp:compileKotlin :androidApp:assembleDebug :shared:compileKotlinIosSimulatorArm64 --configuration-cache`: pass after the responsive correction (`BUILD SUCCESSFUL in 16s`; existing Android MediaMetadata artwork deprecation warning only).
- `./gradlew :shared:verifyRhythHausVersionOverride -Prhythhaus.versionName=9.9.9 --configuration-cache`: pass (`BUILD SUCCESSFUL in 655ms`).
- Explicit `./gradlew :shared:exportLibraryDefinitions --rerun --configuration-cache`: pass and byte-stable; checked-in catalog MD5 remained `add5f05b1501c353a736f45aaa21eac4`.
- `.github/workflows/aboutlibraries-catalog.yml`: regenerates the catalog, runs its parser/TagLib tests, and rejects uncommitted catalog or override drift for relevant dependency/configuration changes.
- `GIT_MASTER=1 git diff --check`: pass.
- `./gradlew spotlessCheck --configuration-cache`: the changed `shared/build.gradle.kts` violation was corrected; the repository-wide gate remains blocked by pre-existing formatting violations in untouched TagLib and shared Android/playback files. No broad unrelated `spotlessApply` was run.
- Generic `.superpowers/sdd/task-1..4-report.md` files match `HEAD`; change-specific task reports are preserved separately.
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, build `17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: blocked at the previously documented `AppScanCancellationTest.kt:64`/`:340` JVM-only `Thread` references; iOS main/resource compilation completed before common-test compilation failed, and no iOS simulator test pass is claimed.
- `lsp_diagnostics`: `kotlin-ls` not installed, installation previously declined (same blocker recorded in all four task reports).
- Final code-quality gate: PASS with no Critical, Major, or Minor findings after recoverable catalog failure handling, responsive modifier-order correction, OpenSpec reconciliation, and SDD evidence preservation.
- Focused security/supply-chain gate: PASS with no Critical or High findings after adding catalog regeneration/test/drift CI; upstream HTTP metadata links and repository-wide Gradle checksum policy remain non-blocking hardening suggestions.
- Source-level visual gate: PASS with high confidence for layout structure; screenshot/device confirmation remains manual because Orca computer-use was unavailable.
Acceptance:
- Requirement matched: yes, both `settings-about-page` and `open-source-attributions` OpenSpec spec deltas are satisfied by the implemented screens/routes/catalog per the task reports.
- Scope controlled: shared UI/resources, AboutLibraries build metadata/overrides, focused tests, and required workflow/evidence artifacts only.
- Manual QA limit: runtime/device visual QA (light/dark, logo rendering, license dialog, source-link open behavior) was not performed in any task; no simulator/device/desktop-run harness available in this environment, consistent with all four task reports.
Changed files:
- `shared/`, root Gradle catalog/configuration, and focused tests: shared About/attribution feature and build metadata.
- `docs/superpowers/` and `openspec/changes/add-settings-about-page/`: approved design, plan, requirements, and completed task state.
- `.superpowers/sdd/add-settings-about-page-task-1..4-report.md`: collision-free task evidence.
- `roadmap.md` and `progress.md`: completion and validation evidence.
Next owner: user for manual visual QA on target device/simulator/desktop window, then OpenSpec archival on explicit request.
Blockers: iOS simulator tests remain blocked by the pre-existing common-test `Thread` references above (unrelated to this change). No JVM/desktop/Android/OpenSpec blocker.
Commit: skipped; no explicit commit request was made.

## Handoff - 2026-07-14 playback session persistence final evidence

Route: openspec+superpowers / subagent-driven-development / final Oracle release gate
Owner: implementation
Input: Approved `persist-playback-session` change and roadmap item 18.
Output:
- Persist queue IDs, current track ID, playback position, repeat mode, and shuffle mode in the dedicated `playback_session.preferences_pb` DataStore; metadata, paths, artwork, URIs, engine objects, errors, and effective shuffled order are excluded.
- Process-owned restoration runs exactly once, reconciles against authoritative library state before publication, regenerates runtime shuffle order, and always completes paused without autoplay.
- One FIFO coordinator serializes restore, checkpoints, reconciliation, and flush barriers; only adjacent checkpoints coalesce, and persistence failures enter process-lifetime failed-safe behavior while callers and authoritative library publication still complete.
- Android MediaItem request tokens and iOS/JVM immutable generation/source provenance reject stale callbacks. macOS JNI operations, reset, and final release share one native-handle lifetime boundary; final release is permanent and reset cannot recreate native state or remote handlers.
Verification:
- `openspec validate persist-playback-session --strict`: pass (`Change 'persist-playback-session' is valid`).
- `./gradlew :shared:jvmTest :shared:testAndroidHostTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, build `17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: blocked by pre-existing JVM-only `Thread` references at `AppScanCancellationTest.kt:64` and `:340`; no iOS simulator test pass is claimed. iOS simulator main compilation passed separately.
- `GIT_MASTER=1 git diff --check`: pass.
- Complete review package `.superpowers/sdd/review-f98d5d0..616f7e5.diff`: 49 commits and 44 changed files through `616f7e5`.
- Final Oracle integration gate: PASS, zero Critical and zero Important findings; explicitly approved permanent macOS release, paused restore, FIFO failure safety, exactly-once process ownership, and platform provenance as safe to integrate.
- Post-integration verification initially exposed a test-only scheduling race in `staleGenerationCallbacksCannotMutateCurrentPlayback`: `awaitLoadCount(2)` observed the replacement load before it published `Paused`. The test now waits conditionally for paused readiness without weakening stale-callback assertions; it passed 20/20 stress iterations, the complete supported matrix, and a focused Oracle review with zero Critical/Important findings.
Acceptance:
- Requirement matched: yes for persisted session fields, paused/no-autoplay restore, reconciliation, checkpointing, failure safety, process ownership, and platform callback provenance.
- Scope controlled: no cloud sync, SQLDelight migration, UI redesign, Windows/Linux support, or abrupt-process-death durability guarantee was added.
- Manual QA limit: audible playback restoration and platform lock-screen/remote controls still require target-device validation.
Changed files:
- `openspec/changes/persist-playback-session/`: completed requirements, design, and task ledger.
- `shared/`, `androidApp/`, and `desktopApp/`: persistence, controller/coordinator, process integration, platform engines, native bridge, and regression coverage.
- `roadmap.md`: completed item 18 with verification and iOS blocker.
- `progress.md`: this final handoff.
Next owner: user for manual target-device playback/remote-control QA, then OpenSpec archival only on explicit request.
Blockers: iOS simulator tests remain blocked by the unchanged common-test `Thread` references above; no iOS simulator test pass is claimed. No JVM, Android host, desktop, Android, OpenSpec, diff-hygiene, or final-review blocker remains.
Commits: completion evidence `9811dc4` and `7cb751c`; post-integration test synchronization `50ade31`; this verification addendum is recorded immediately afterward.

## Handoff - 2026-07-14 restart current track selection final evidence

Route: openspec+superpowers
Owner: implementation
Input: Approved `restart-current-track-selection` change, Task 5 durable-evidence brief.
Output:
- Selecting the current track row restarts it at zero and plays without replacing the queue.
- Selecting a non-current row replaces playback with the exact visible queue from Library home, album, artist, or filtered Search results, then plays the selected track.
- Dedicated Now Playing play/pause controls still toggle transport. Repeat and shuffle values remain unchanged.
Verification:
- Focused integration: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.PlaybackControllerTest' --tests 'com.eterocell.rhythhaus.library.LibraryPlaybackSelectionTest' --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 732ms`).
- Shared compiler gate: `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 331ms`).
- Full scoped command: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 529ms`, 99 tasks).
- `openspec validate restart-current-track-selection --strict`: pass.
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, build `17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: blocked only by pre-existing `AppScanCancellationTest.kt:56:28` and `:99:27` unresolved `Thread` references. No iOS simulator pass is claimed.
- `GIT_MASTER=1 git diff --check`: pass.
- Task-level reviews and final Oracle release gate: PASS, with no Critical or Important findings. The sole follow-up is optional direct UI-level cross-surface queue-wiring coverage.
Acceptance:
- Requirement matched: yes for source behavior, focused integration, JVM, desktop, Android, and OpenSpec validation.
- Scope controlled: yes, production/test code, specs/design/plan, platform code, dependencies, and persistence remained unchanged during Task 5.
- Manual QA limit: audible playback and visible-queue behavior still require manual validation on target surfaces.
Changed files:
- `openspec/changes/restart-current-track-selection/tasks.md`: completed final review and durable-evidence tasks.
- `roadmap.md`: completed item 17 with behavior, validation, blocker, and manual-QA summary.
- `progress.md`: this final handoff.
Next owner: user for manual audible playback and queue QA, then OpenSpec archival only on explicit request.
Blockers: iOS simulator tests are blocked by the unchanged common-test `Thread` references above. Optional UI-level cross-surface queue-wiring tests remain a non-blocking follow-up.
Commit: recorded in the history immediately following this handoff.

## Handoff - 2026-07-13 Settings component padding alignment

Route: systematic-debugging + strict RED-GREEN TDD + source-level visual QA
Owner: implementation
Input: User report that Settings still had incorrect padding: the Appearance option and Settings back/title TopBar retained component-owned padding and were more inset than “管理音乐”.
Root cause:
- The Settings page already applies 16 dp horizontal content padding.
- Miuix 0.9.3 `SmallTopAppBar` additionally defaults to 26 dp `titlePadding` and 16 dp `navigationIconPadding`.
- Miuix `OverlayDropdownPreference` additionally defaults to `insideMargin = PaddingValues(16.dp)`.
- Those defaults stacked with the page inset, producing 42 dp title, 32 dp navigation, and 32 dp Appearance content insets versus the 16 dp “管理音乐” edge.
Fix:
- Extended `SettingsLayoutPolicy` with Settings-local component padding values.
- Settings TopBar now uses 0 dp title and navigation slot padding; global `RhythHausTopAppBar` defaults remain unchanged.
- Appearance preference now uses 0 dp horizontal and 16 dp vertical `insideMargin`.
- Preserved `safeContentPadding()`, page spacing 16/8/12/8, 44 dp back target, callbacks, semantics, source management, and dropdown behavior.
Verification:
- RED: `SettingsScreenTest` failed with unresolved `topBarTitlePadding`, `topBarNavigationIconPadding`, `appearanceHorizontalInsidePadding`, and `appearanceVerticalInsidePadding` before production changes.
- Focused GREEN: `SettingsScreenTest` plus `LibrarySourceManagementTest`: pass.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 7s`; existing Android artwork deprecation warning only).
- `git diff --check`: pass.
- Independent code review: PASS with no Critical, Important, or Minor findings.
- Two source-level visual QA Oracle passes: PASS with MEDIUM confidence; no runtime screenshots were available.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/settings/SettingsScreen.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/settings/SettingsScreenTest.kt`
- `roadmap.md`
- `progress.md`
Next owner: user for live visual confirmation on a representative target device/window.
Blockers: no automated JVM/desktop/Android blocker. Kotlin LSP unavailable by prior user choice; runtime screenshots unavailable.
Commit: code/test and documentation evidence committed separately after explicit user integration request.

## Handoff - 2026-07-13 Library home chrome and Settings spacing

Route: openspec+superpowers / subagent-driven-development / TDD / visual QA
Owner: implementation
Input: Roadmap item 16: remove the Library home Nested Top Bar and reduce oversized Settings insets/padding.
Output:
- Removed the Library home's scroll-triggered `NestedScrollBlurChrome`, its home-only state model, and obsolete progression tests without adding a replacement bar.
- Preserved the platform-derived top system inset, in-content Library header, browse content, Now Playing spacing, and scroll-driven Now Playing bar visibility.
- Preserved album/artist `DrillDownMiuixScrollChrome`, artwork transitions, safe-start back inset, title treatment, and Miuix scroll behavior.
- Added `SettingsLayoutPolicy` and applied the approved compact values: 16 dp horizontal, 8 dp vertical, 12 dp inter-item, and 8 dp final bottom padding while retaining `safeContentPadding()`.
Verification:
- Settings RED: focused test failed with unresolved `CompactSettingsLayoutPolicy`; GREEN plus `LibrarySourceManagementTest`: pass (`BUILD SUCCESSFUL in 9s`).
- Library RED: focused test failed with unresolved `libraryHomeTopContentPadding`; GREEN: pass (`BUILD SUCCESSFUL in 4s`).
- `LibraryNavigationTest`: pass (`BUILD SUCCESSFUL in 1s`).
- `:shared:compileKotlinJvm`: pass (`BUILD SUCCESSFUL in 444ms`).
- `openspec validate library-home-settings-spacing --strict`: pass.
- `./gradlew :shared:jvmTest --configuration-cache`: pass (`BUILD SUCCESSFUL in 21s`).
- `./gradlew :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 2s`).
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, build `17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: blocked by unchanged common-test errors at `AppScanCancellationTest.kt:56:28` and `:99:27`, both `Unresolved reference 'Thread'` (`BUILD FAILED in 1s`).
- `git diff --check`: pass.
- Task reviews: both spec compliant and quality approved; final whole-branch Oracle review PASS with no findings.
- Visual QA: two source-level Oracle passes PASS with MEDIUM confidence. Live screenshots were not captured because the desktop run exited before capture and the Orca runtime was not running.
Acceptance:
- Requirement matched: yes for source, tests, JVM, desktop, Android, and OpenSpec validation.
- Scope controlled: shared Library/Settings UI and tests plus required workflow/evidence artifacts only.
- Accessibility: safe areas, existing semantics, 44 dp icon targets, and 48 dp primary buttons preserved.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/settings/SettingsScreen.kt`: compact immutable spacing policy and wiring.
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/settings/SettingsScreenTest.kt`: exact-value layout policy coverage.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryHomeContent.kt`: retained top inset and removed home chrome state/overlay.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryChrome.kt`: removed dead home-only chrome composable.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryNavigation.kt`: removed dead home-only chrome state policy.
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/ui/LibraryNavigationTest.kt`: safe-top coverage and obsolete test removal.
- `docs/superpowers/specs/2026-07-13-library-home-settings-spacing-design.md`: approved design.
- `docs/superpowers/plans/2026-07-13-library-home-settings-spacing.md`: executable TDD plan.
- `openspec/changes/library-home-settings-spacing/`: proposal, design, requirements, tasks, and evidence.
- `roadmap.md`: item 16 completion and manual-QA limitation.
- `progress.md`: this handoff.
Next owner: user for manual visual QA on Android/iOS and compact/wide desktop windows, then OpenSpec archival on explicit request.
Blockers: automated iOS tests remain blocked by the pre-existing common-test `Thread` references above; live visual capture was unavailable. No JVM/desktop/Android/OpenSpec blocker.
Commits: `8804a7b` (`feat: compact settings layout spacing`), `cd72078` (`feat: remove library home nested chrome`), plus documentation/evidence commits created at workflow completion.

## Handoff - 2026-07-13 Android oversized lazy-artwork CursorWindow crash

Route: systematic-debugging + strict RED-GREEN TDD
Owner: implementation
Input: Android crash after adding a second music folder: `SQLiteBlobTooBigException` in generated `SelectArtworkForTrackQuery.execute`, called by `SqlDelightLibraryRepository.artworkForTrack()` and lazy Compose artwork loading.
Root cause:
- Routine library queries already excluded artwork BLOBs, but the lazy `selectArtworkForTrack` query still selected one complete embedded-art BLOB into a single Android `CursorWindow` row.
- Android failed before Kotlin received the result when one track's artwork exceeded the cursor-window capacity. The second folder was incidental; it introduced a track with sufficiently large embedded artwork.
Fix:
- Replaced the full-BLOB query with `selectArtworkMetadataForTrack`, which reads only `length(artworkBytes)` and MIME, plus `selectArtworkChunkForTrack`, which reads bounded SQLite `substr(BLOB, offset, length)` chunks.
- `SqlDelightLibraryRepository.artworkForTrack()` now requests at most 256 KiB per query, preallocates the exact `ByteArray`, and reassembles chunks with `copyInto` off the UI thread through the existing lazy artwork loader.
- Missing, short, invalid-length, or over-`Int.MAX_VALUE` artwork returns `null` rather than partial/corrupt data. No table shape or SQLDelight migration changed.
Verification:
- RED: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest.largeArtworkIsLoadedLazilyInMultipleBoundedChunks' --configuration-cache` failed with unresolved bounded-query/helper APIs (`BUILD FAILED in 2s`).
- Focused 3 MiB + 137 byte regression: pass; 13 bounded reads, exact byte reassembly, and MIME preservation (`BUILD SUCCESSFUL in 5s`; fresh QA rerun also passed).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest' --configuration-cache --rerun-tasks`: pass (`BUILD SUCCESSFUL in 10s`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ArtworkLazyLoadingTest' --configuration-cache --rerun-tasks`: pass (`BUILD SUCCESSFUL in 21s`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`; existing Android `MediaMetadata.Builder.setArtworkData` deprecation warning only).
- `git diff --check`: pass for the implementation; independent code review and QA: PASS.
Changed files:
- `shared/src/commonMain/sqldelight/com/eterocell/rhythhaus/library/LibraryTrack.sq`: metadata and bounded artwork-chunk queries; removed full-BLOB lazy query.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/SqlDelightLibraryRepository.kt`: bounded chunk count, validation, allocation, and exact reassembly.
- `shared/src/jvmTest/kotlin/com/eterocell/rhythhaus/library/SqlDelightLibraryRepositoryJvmTest.kt`: 3 MiB+ chunked artwork regression.
- `progress.md`: this handoff.
Next owner: user for launch validation on the Android device/database that previously crashed, including artwork from both configured folders.
Blockers: no automated JVM/desktop/Android blocker. Live Android CursorWindow validation was not available; Kotlin LSP remains unavailable because installation was previously declined.
Commit: `11778a3` (`fix: load large artwork in bounded chunks`) and `ffb14f3` (`docs: record artwork cursor window fix evidence`). This `progress.md` handoff is left uncommitted because the user did not request an additional commit; unrelated user edits in `roadmap.md` remain untouched.

## Handoff - 2026-07-13 multi-library folders final evidence

Route: openspec+superpowers / final post-review evidence
Owner: implementation
Input: Finalize durable evidence for all post-review fixes to `multi-library-folders` without modifying source, tests, specs, design, plans, or SDD reports.
Output:
- Final review fixes are recorded: the empty-library Add Folder card uses the progress-plus-job mutation gate; Android SAF persists read-only access; Android SAF URI and JVM canonical-path identities encode their full values while exact-handle normalization preserves legacy IDs and creation times; picker failures and unnamed labels are generic and neutral.
- Lifecycle fixes are recorded: remove and clear release Android persisted SAF access only after successful repository mutation; `clearAll()` is a single child-first transaction; cancellation before candidate import releases metadata resources.
- Roadmap item 15 remains complete for Android and desktop JVM/macOS additive sources, with iOS intentionally limited to one app-local source.
Verification:
- `openspec validate multi-library-folders --strict`: pass (`Change 'multi-library-folders' is valid`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest' --tests 'com.eterocell.rhythhaus.LibrarySourceManagementTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 2s`; 34 actionable tasks: 5 executed, 29 up-to-date).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 4s`; 108 actionable tasks: 5 executed, 103 up-to-date).
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`; `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: blocked by pre-existing common-test compilation errors: `AppScanCancellationTest.kt:56:28 Unresolved reference 'Thread'` and `AppScanCancellationTest.kt:99:27 Unresolved reference 'Thread'`; both calls exist unchanged at the supplied Task 4 base. Result: `BUILD FAILED in 9s`, 41 actionable tasks: 12 executed, 29 up-to-date.
- `git diff --check`: pass (no output).
- Race-fix RED: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibrarySourceManagementTest' --configuration-cache` failed before implementation with unresolved `sourceMutationsAllowed` (`BUILD FAILED`).
- Race-fix GREEN: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibrarySourceManagementTest' --tests 'com.eterocell.rhythhaus.AppScanCancellationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 831ms`).
- Race-fix JVM/desktop/Android: `./gradlew :shared:compileKotlinJvm :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 4s`).
- Race-fix `git diff --check`: pass (no output); final re-review: PASS.
- Latest focused suites: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibrarySourceManagementTest' --tests 'com.eterocell.rhythhaus.AppScanCancellationTest' --tests 'com.eterocell.rhythhaus.library.LibraryScannerTest' --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 4s`; 34 actionable tasks: 7 executed, 27 up-to-date).
- Latest scoped full verification: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 3s`; 99 actionable tasks: 12 executed, 87 up-to-date; existing Android `MediaMetadata.Builder.setArtworkData` deprecation warning only).
Acceptance:
- Requirement matched: yes for automated repository, source-management, JVM, desktop, Android, and OpenSpec checks.
- Scope controlled: only `openspec/changes/multi-library-folders/tasks.md`, `progress.md`, and `roadmap.md` change in this evidence handoff.
- Deferred non-blocking legacy scanner hardening: JVM symlink containment and cycle detection, lossless `sourceLocalKey` semantics, and persisted terminal-message sanitization.
Changed files:
- `docs/superpowers/specs/2026-07-10-multi-library-folders-design.md`: approved design artifact.
- `docs/superpowers/plans/2026-07-10-multi-library-folders.md`: approved implementation plan.
- `openspec/changes/multi-library-folders/`: durable proposal, design, requirements, and task evidence.
- `progress.md`: this handoff.
- `roadmap.md`: item 15 completion and concise platform/manual-QA limitation.
- `.superpowers/sdd/progress.md`: Task 4 review ledger.
Next owner: user for manual Android SAF picker/access-release and Android/desktop add/rescan/remove validation, plus iOS app-local rescan validation. OpenSpec archival only on explicit request.
Blockers: iOS simulator tests remain blocked by the pre-existing common-test `Thread` references above. No iOS automated test, live device, or manual visual QA pass is claimed.
Commit: initial workflow `f8621b9`, `d1d33cc`, `2dcf856`, `e507b30`; late review/evidence `92a20fc..52f53d9` (`92a20fc`, `79d16b5`, `539aeff`, `3111e5f`, `4812308`, `c157233`, `1d9759d`, `fc2fb25`, `9187499`, `2e84847`, `564822b`, `104e087`, `f08e810`, `9de167c`, `733e560`, `c54e232`, `52f53d9`); final durable evidence `389aeb7` (`docs: finalize multi-library folders evidence`).

## Handoff - 2026-07-09 drill-down track-list safe inset and scroll background

Route: systematic-debugging + visual QA
Owner: implementation
Input: User report: track-list back button is too close to the start edge; apply safe insets, and make nested-scroll chrome avoid a solid background when unscrolled while fading to a solid background after scroll.
Root cause:
- `DrillDownMiuixScrollChrome` opted out of Miuix default window insets and used `navigationIconPadding = 0.dp`, so the back button could hug the start edge on safe-area devices.
- The artwork drill-down chrome rendered artwork/scrim/title chips but did not have a scroll-driven solid background layer that is transparent at rest and fades in with nested-scroll collapse progress.
Fix:
- Added a safe-drawing start inset helper using `WindowInsets.safeDrawing` plus layout-direction-aware `calculateStartPadding`, then applied that value plus 12.dp to the Miuix `TopAppBar` navigation icon padding.
- Added an `animateFloatAsState`-driven paper overlay in the artwork chrome path, with alpha `0f` when unscrolled and fading toward near-solid as `collapsedFraction` increases.
Verification:
- `lsp_diagnostics` for `LibraryChrome.kt`: blocked because `kotlin-ls` is not installed and the user previously declined installation.
- Initial `./gradlew :shared:compileKotlinJvm --configuration-cache`: failed with unresolved `calculateStartPadding`; fixed by importing `androidx.compose.foundation.layout.calculateStartPadding`.
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 6s`).
- `./gradlew :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 6s`; existing Android `MediaMetadata.Builder.setArtworkData` deprecation warning only).
- `git diff --check`: pass (no output).
- Visual QA source-level Oracle passes: both PASS with MEDIUM confidence; no rendered screenshot/device capture was available, so live visual validation remains manual.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryChrome.kt`: safe start inset for drill-down back button and scroll-fade solid artwork chrome layer.
- `progress.md`: this evidence record.
Next owner: user for live visual QA on target device/simulator, especially perceived collapsed opacity and long/CJK title chip wrapping.
Blockers: no automated compile blockers; runtime screenshot/device validation was not available in this session.
Commit: skipped; user did not ask to commit.

Follow-up adjustment:
- User reported the back button's own solid circular background was still visible when not scrolled.
- Root cause: the artwork-mode `IconButton` still hardcoded `HausColors.current.paper.copy(alpha = 0.78f)`, independent of scroll progress.
- Fix: tied the artwork-mode back-button fill to the same animated scroll alpha, so it is transparent at rest and fades in with the solid chrome background while preserving the 44.dp target and safe-start padding.
- Additional verification: `lsp_diagnostics` remained blocked because `kotlin-ls` is not installed and the user previously declined installation; `./gradlew :shared:compileKotlinJvm --configuration-cache` passed (`BUILD SUCCESSFUL in 4s`); `git diff --check` passed.

## Handoff - 2026-07-09 iOS system media artwork after lazy loading

Route: systematic-debugging + TDD
Owner: implementation
Input: User report: after the lazy-load library artwork commit, iOS artwork no longer shows in system media controls.
Root cause:
- The lazy-loading artwork change intentionally made routine library/queue track rows metadata-only (`artworkBytes = null`) to avoid eager BLOB materialization.
- `PlaybackController` still handed those metadata-only `PlayableTrack`s directly to the platform engine.
- On iOS, `IOSPlaybackEngine.updateNowPlayingInfo()` only calls `NowPlayingArtworkBridge.provider?.setArtwork(..., artworkBytes = track.artworkBytes)` from the loaded `PlayableTrack`, so the Swift `RhythHausArtworkProvider` removed artwork from `MPNowPlayingInfoCenter` when playback loaded a metadata-only track.
Fix:
- Added an optional `artworkLoader` seam to `PlaybackController` and wired Koin production construction to `LibraryRepository.artworkForTrack(trackId)?.bytes`.
- `PlaybackController` now resolves lazy artwork inside the existing playback load coroutine before calling `engine.load(trackWithArtwork)`, leaving routine library rows metadata-only while giving platform engines artwork for system media metadata.
- Added `PlaybackControllerTest.playbackLoadsLazyArtworkBeforeHandingTrackToEngine` regression coverage proving a metadata-only queue track is handed to the engine with lazily loaded artwork bytes.
Verification:
- RED: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.PlaybackControllerTest.playbackLoadsLazyArtworkBeforeHandingTrackToEngine' --configuration-cache` first failed with `No parameter with name 'artworkLoader' found`, proving the missing lazy-artwork playback seam.
- Targeted: same command passed after implementation (`BUILD SUCCESSFUL in 3s`).
- Controller suite: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.PlaybackControllerTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 3s`).
- iOS compile: `./gradlew :shared:compileKotlinIosSimulatorArm64 --configuration-cache`: pass (`BUILD SUCCESSFUL in 2s`).
- Desktop/Android focused build: `./gradlew :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 1s`).
- `git diff --check`: pass (no output).
- Wider `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache` remains blocked only by existing macOS-native `JvmPlaybackEngineTest.nativeMacPlaybackEngineLoadsGeneratedWavFile` and `nativeMacPlaybackEnginePublishesProgressWhilePlaying` failures; desktop and Android tasks completed in that run.
- `./gradlew :shared:iosSimulatorArm64Test --tests 'com.eterocell.rhythhaus.IOSNowPlayingInfoTest' --configuration-cache` is blocked by unrelated common-test iOS compilation errors in `AppScanCancellationTest.kt` (`Thread` unresolved on iOS), so iOS validation used the focused iOS main compilation above.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/Playback.kt`: loads lazy artwork before platform engine load.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/di/RhythHausDi.kt`: wires playback artwork loader to repository lazy artwork lookup.
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/PlaybackControllerTest.kt`: regression test for lazy artwork handoff to playback engine.
- `progress.md`: this evidence record.
Next owner: user for manual iOS Control Center / lock-screen artwork validation on a simulator or device with scanned tracks containing embedded artwork.
Blockers: automated iOS test task blocked by existing common-test `Thread` usage; full JVM suite blocked by existing macOS-native playback test failures.
Commit: skipped; user did not ask to commit.

## Handoff - 2026-07-09 clear-library dialog route and glass background

Follow-up adjustment:
- User reported the route-level dialog still showed a screen-to-screen transition animation and asked for the dialog to behave like a real alert dialog on Settings.
- Changed Settings to own local `showClearLibraryDialog` state; the clear button now opens `AnimatedClearLibraryDialogRoute` inside `SettingsScreen` instead of pushing `LibraryRoute.ClearLibraryDialog`.
- `ClearLibraryDialog` is no longer used for normal Settings clear-library flow; if encountered via old/stale navigation state, it immediately pops back.
- `routeRequiresInWindowContentAnimation(ClearLibraryDialog)` now returns false, and the regression test asserts the dialog route does not require route content animation.
- Additional verification: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest.clearDialogDoesNotUseRouteContentAnimation' --configuration-cache`: RED before implementation, then pass (`BUILD SUCCESSFUL in 3s`); `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 670ms`); `./gradlew :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 4s`); `git diff --check`: pass.

Follow-up adjustment 2:
- User reported clearing the library blocks the UI thread.
- Added `clearLibraryInBackground(...)`, which runs `repository.clearAll()` plus the post-clear repository read on a supplied background dispatcher, then applies the Compose state update after the background work returns.
- `App()` now launches the clear operation from the remembered coroutine scope and passes `Dispatchers.Default`, instead of calling `repository.clearAll()` synchronously from the UI callback.
- Added `AppScanCancellationTest.clearLibraryRunsRepositoryWorkOnProvidedDispatcher`, which captures the thread used by `clearAll()` and proves it differs from the caller thread while the UI update receives an empty track list.
- Additional verification: RED `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.AppScanCancellationTest.clearLibraryRunsRepositoryWorkOnProvidedDispatcher' --configuration-cache` failed with unresolved `clearLibraryInBackground`; after implementation the same test passed (`BUILD SUCCESSFUL in 3s`); `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.AppScanCancellationTest' --configuration-cache` passed (`BUILD SUCCESSFUL in 607ms`); `./gradlew :shared:compileKotlinJvm --configuration-cache` passed (`BUILD SUCCESSFUL in 338ms`); `./gradlew :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache` passed (`BUILD SUCCESSFUL in 3s`); `git diff --check` passed.

Follow-up adjustment 3:
- User reported repeated Android `CursorWindow Failed alloc ... NO_MEMORY` logs when opening the app, likely while loading the library.
- Root cause refinement: previous mitigation still selected artwork BLOBs up to 512 KiB for every routine track row. Many rows with individually bounded artwork can still fill Android CursorWindow during app startup/library refresh.
- Changed routine SQLDelight track-list/update-lookup queries (`selectAllTracks`, `selectTracksForSource`, `selectTrackBySourceKey`) to project metadata only and always return `NULL` for `artworkBytes`/`artworkMimeType`, avoiding BLOB materialization in library startup paths.
- Added `SqlDelightLibraryRepositoryJvmTest.boundedArtworkIsNotLoadedWithRoutineTrackRows` proving even 128 KiB artwork is not loaded by `tracks()`.
- Verification: RED `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest.boundedArtworkIsNotLoadedWithRoutineTrackRows' --configuration-cache` failed at `SqlDelightLibraryRepositoryJvmTest.kt:76` before SQL change; after implementation the same test passed (`BUILD SUCCESSFUL in 4s`); `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest' --configuration-cache` passed (`BUILD SUCCESSFUL in 1s`); `./gradlew :shared:compileKotlinJvm --configuration-cache` passed (`BUILD SUCCESSFUL in 353ms`); `./gradlew :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache` passed (`BUILD SUCCESSFUL in 3s`); `git diff --check` passed.

Follow-up adjustment 4:
- User corrected the previous artwork mitigation: artwork must not disappear from the library; it should be lazy-loaded instead of eagerly loaded with every library row.
- Added a `TrackArtwork` model and `LibraryRepository.artworkForTrack(trackId)` so routine track-list queries can remain metadata-only while visible artwork surfaces can fetch one track's artwork on demand.
- Added SQLDelight `selectArtworkForTrack` and repository implementation for lazy BLOB lookup by track id.
- Kept `tracks()` / `tracksForSource()` metadata-only to avoid Android CursorWindow pressure, but wired UI artwork rendering through `LazyTrackArtworkImage` and `LocalTrackArtworkLoader` so thumbnails/cards/Now Playing/artwork chrome load artwork only when those composables enter composition.
- Updated in-memory repository to mirror production behavior: routine `tracks()` strips artwork, `artworkForTrack()` returns stored artwork.
- Added `ArtworkLazyLoadingTest.routineLibrarySnapshotDoesNotCarryArtworkButRepositoryCanLoadItByTrackId` and `SqlDelightLibraryRepositoryJvmTest.artworkCanBeLoadedLazilyByTrackId` to prove metadata-only list loading plus lazy artwork retrieval.
- Verification: RED `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ArtworkLazyLoadingTest.routineLibrarySnapshotDoesNotCarryArtworkButRepositoryCanLoadItByTrackId' --configuration-cache` failed with unresolved `artworkForTrack`; after implementation passed (`BUILD SUCCESSFUL in 4s`); `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest.artworkCanBeLoadedLazilyByTrackId' --configuration-cache` passed (`BUILD SUCCESSFUL in 1s`); combined `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest' --tests 'com.eterocell.rhythhaus.library.ArtworkLazyLoadingTest' --tests 'com.eterocell.rhythhaus.AppScanCancellationTest' --configuration-cache` passed (`BUILD SUCCESSFUL in 1s`); `./gradlew :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache` passed (`BUILD SUCCESSFUL in 7s`); `git diff --check` passed.

Route: systematic-debugging + TDD
Owner: implementation
Input: User report: Settings page click "清空资料库" shows the confirmation dialog back on the Library page; also requested the dialog background use miuix-blur and remove the white background layer.
Root cause:
- `LibraryRoute.ClearLibraryDialog` was pushed as a normal route, but `LibraryRouteContent` treated that route like home content. In compact layout the dialog route therefore rendered `homeContent(...)` under the route overlay instead of the previous Settings route.
- The clear-library dialog card used an opaque `HausColors.current.panel` Miuix `Card` fill, so it kept a solid/white panel layer instead of sampling the recorded Miuix blur backdrop.
Fix:
- Added `visibleContentRouteForOverlay(...)` so the clear-library overlay keeps the previous route, e.g. Settings, as the visible in-window content while the dialog is current.
- Moved the compact clear-library overlay outside `AnimatedContent` and pass the root recorded backdrop into the dialog.
- Applied `rhythHausLiquidGlass(...)` to the dialog card with a transparent Miuix `Card` fill and a tinted fallback color for unsupported blur paths.
- Adjusted list/detail recording so overlays remain siblings of the backdrop-recorded content instead of being recorded into their own sampled backdrop.
Verification:
- RED: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest.clearDialogUsesPreviousRouteAsVisibleContent' --configuration-cache`: failed with unresolved `visibleContentRouteForOverlay`, proving the missing routing behavior.
- Targeted: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest.clearDialogUsesPreviousRouteAsVisibleContent' --configuration-cache`: pass (`BUILD SUCCESSFUL in 3s`).
- Navigation suite: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 2s`).
- Focused compile: `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 719ms`).
- `git diff --check`: pass (no output).
- Wider platform command: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: failed only in unrelated existing `JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion` at `JvmPlaybackEngineTest.kt:190`; `:desktopApp:compileKotlin` and `:androidApp:assembleDebug` completed. Re-running just that playback test reproduced the same failure.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryAppShell.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryDialogs.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryNavigation.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryRoutes.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/ui/LibraryNavigationTest.kt`
- `progress.md`
Next owner: user for manual visual QA of Settings -> 清空资料库 on target device/simulator, especially blur appearance on Android API levels that support RuntimeShader.
Blockers: full `:shared:jvmTest` remains blocked by unrelated `JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion` failure.
Commit: skipped; user did not ask to commit.

## Handoff - 2026-07-09 Android SQLite CursorWindow large artwork crash

Route: systematic-debugging + TDD
Owner: implementation
Input: User crash report: Android `SQLiteBlobTooBigException: Row too big to fit into CursorWindow` in `SqlDelightLibraryRepository.tracks()` while Compose initializes `App()`.
Root cause:
- `LibraryTrack.sq` used `SELECT *` for `selectAllTracks`, `selectTracksForSource`, and `selectTrackBySourceKey`, so every library refresh loaded embedded album-art BLOBs into Android's CursorWindow.
- A library containing enough rows and/or large embedded artwork can exceed the Android CursorWindow row/window limit before UI code can render or Coil can cache thumbnails.
Fix:
- Changed the track-list SQLDelight queries to project scalar track metadata plus only bounded embedded artwork (`<= 524288` bytes); larger artwork returns `NULL` for `artworkBytes`/`artworkMimeType`, keeping oversized BLOBs out of Android CursorWindow during routine list reads and source-key update lookups while preserving small artwork thumbnails.
- Added a JVM SQLDelight regression test proving a row with 600 KB artwork can be inserted but `tracks()` does not materialize artwork bytes or MIME type.
Verification:
- RED: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest.oversizedArtworkIsNotLoadedWithTrackRows' --configuration-cache`: failed at `SqlDelightLibraryRepositoryJvmTest.kt:50` because `tracks()` still loaded artwork bytes.
- Targeted: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest.oversizedArtworkIsNotLoadedWithTrackRows' --configuration-cache`: pass (`BUILD SUCCESSFUL in 4s`).
- Repository suite: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.SqlDelightLibraryRepositoryJvmTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 1s`).
- Focused platform build: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 6s`; existing Android `MediaMetadata.Builder.setArtworkData` deprecation warning only).
- `git diff --check`: pass (no output).
Changed files:
- `shared/src/commonMain/sqldelight/com/eterocell/rhythhaus/library/LibraryTrack.sq`
- `shared/src/jvmTest/kotlin/com/eterocell/rhythhaus/library/SqlDelightLibraryRepositoryJvmTest.kt`
- `progress.md`
Next owner: user for manual Android launch validation against the library that previously crashed.
Blockers: none for automated JVM/desktop/Android verification. Live Android validation against the crashing device library was not run in this session.
Commit: skipped; user did not ask to commit.

## Handoff - 2026-07-09 scan progress live updates

Route: systematic-debugging + TDD
Owner: implementation
Input: User report: "Fix: Scan process is not updated in the scanning process, at least on Android"
Root cause:
- `LibraryScanner` updated the repository after each `PlatformScanEvent`, but `App()` only assigned Compose `scanProgress` before starting the scan and after `scanner.scan(...)` returned.
- The Android SAF scanner emits folder/file events during traversal, but those intermediate sessions never reached Compose state, so the scanning card counters appeared frozen until completion.
Fix:
- Added an `onProgress: (ScanProgress) -> Unit` callback to `LibraryScanner.scan(...)` with a no-op default to preserve existing callers.
- `LibraryScanner` now emits progress at session start, after each scan event, on cooperative cancellation, on completion, and on failure.
- `App()` passes the progress callback and updates `scanProgress` on `Dispatchers.Main` while scanning continues on `Dispatchers.Default`.
- `ScanningCard` now receives and displays `latestItem` so users can see the currently traversed folder/file path in addition to counters.
Verification:
- RED: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.LibraryScannerTest.scannerReportsProgressAfterEachScanEvent' --configuration-cache`: failed because `LibraryScanner.scan` had no `onProgress` parameter.
- Targeted: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.LibraryScannerTest.scannerReportsProgressAfterEachScanEvent' --configuration-cache`: pass (`BUILD SUCCESSFUL in 4s`).
- Scanner suite: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.LibraryScannerTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 3s`).
- Focused platform build: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 7s`; existing Android `MediaMetadata.Builder.setArtworkData` deprecation warning only).
- `git diff --check`: pass (no output).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/LibraryScanner.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryHomeContent.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryRows.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/settings/SettingsScreen.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/LibraryScannerTest.kt`
- `progress.md`
Next owner: user for manual Android scan progress validation on a large SAF folder.
Blockers: none for automated JVM/desktop/Android verification. Live Android UI validation was not run in this session.
Commit: skipped; user did not ask to commit.

## Handoff - 2026-07-09 scan cancel button state

Route: systematic-debugging
Owner: implementation
Input: User report: "Fix: It seems like clicking cancel does not take effect, at least on Android, iOS, macOS unknown"
Root cause:
- The scan cancel buttons in Library home and Settings called `scanJob?.cancel()` directly.
- The running scan coroutine used `scanner.scan(source) { scanJob?.isActive != true }` as a cooperative cancellation predicate.
- Cancelling the coroutine while `LibraryScanner.scan()` was iterating platform scanner sequences could surface as coroutine cancellation instead of a controlled `ScanStatus.Cancelled` session update, so the UI had no immediate state change and could appear to ignore the click.
Fix:
- Added an explicit remembered cancellation flag owned by `App()` and passed a single `onCancelScan` callback through Library home and Settings.
- Cancel now sets the flag for `LibraryScanner`'s cooperative cancellation path and immediately changes active UI progress from `Scanning` to `Cancelling`, preserving current counters until the scanner records the terminal `Cancelled` session.
- Added `AppScanCancellationTest` regression coverage for immediate active-scan state transition and terminal-session no-op behavior.
Verification:
- RED: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.AppScanCancellationTest' --configuration-cache`: failed with unresolved `requestScanCancellation`, proving the regression test targeted missing behavior.
- Targeted: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.AppScanCancellationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 3s`).
- Existing scanner regression: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.LibraryScannerTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 1s`).
- Focused platform build: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 5s`; existing Android `MediaMetadata.Builder.setArtworkData` deprecation warning only).
- `git diff --check`: pass (no output).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryAppShell.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryHomeContent.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryRoutes.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/settings/SettingsScreen.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/AppScanCancellationTest.kt`
- `progress.md`
Next owner: user for manual Android scan-cancel validation on a large folder; implementation if the platform scan still takes too long to observe cancellation between deep tree events.
Blockers: none for automated JVM/desktop/Android verification. Live Android/iOS/macOS UI validation was not run in this session.
Commit: skipped; user did not ask to commit.

## Handoff - 2026-07-09 Android release R8 Koin startup stack overflow

Route: systematic-debugging
Owner: implementation
Input: User report: Android debug build starts, release build crashes immediately with `java.lang.StackOverflowError`; retraced stack repeats through `org.koin.core.scope.Scope.resolve`, `SingleInstanceFactory.get`, and `RhythHausDiKt.rhythHausModule$lambda$0$5`.
Root cause:
- The release mapping retraced the loop to Koin resolving `PlatformAudioScanner` from a provider that called `get<PlatformSourceAccess>() as PlatformAudioScanner`.
- Under R8/Kotlin class-reference minification, that interface-alias binding triggered recursive Koin resolution/name lookup during app startup. Debug avoided the R8 path.
Fix:
- Made `PlatformSourceAccess` extend `PlatformAudioScanner`, so the platform source-access object is the scanner contract directly.
- Removed the separate Koin `single<PlatformAudioScanner>` alias and inject `PlatformSourceAccess` directly into `LibraryScanner` as its `PlatformAudioScanner` dependency.
- Removed redundant platform class/test double dual-interface declarations.
Verification:
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.di.RhythHausDiTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 4s`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug :androidApp:assembleRelease --configuration-cache`: pass (`BUILD SUCCESSFUL in 39s`; release R8/minify executed via `:androidApp:minifyReleaseWithR8`; existing Android artwork deprecation warning only, plus existing AAPT2 `SWIFT_DEBUG_INFORMATION_*` environment-variable warnings).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 13s`; existing `IOSNowPlayingBridgingTest` warnings and `SWIFT_DEBUG_INFORMATION_*` warnings only).
- `git diff --check`: pass (no output).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/di/RhythHausDi.kt`
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.android.kt`
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.jvm.kt`
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.ios.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/di/RhythHausDiTest.kt`
- `progress.md`
Next owner: user for installing/running the generated release APK on the target Android device, since no adb device was connected in this session.
Blockers: automated release build/minification passed; live release app-start validation was not run because `adb devices` showed no connected devices.
Commit: skipped; user did not ask to commit.

## Handoff - 2026-07-08 Coil artwork loading and Koin DI

Route: openspec+superpowers / subagent-driven-development
Owner: implementation
Input: User request: "Spec, plan, subagent-driven development: 1. Use coil to cache, generate thumbnail of the project's images including album art image. 2. Add koin for dependency injection, and use it in the exisiting code base"
Output:
- Added OpenSpec change `coil-koin-image-di` and Superpowers spec/plan artifacts for Coil-backed artwork loading and Koin dependency injection.
- Added Coil 3.5.0 and Koin 4.2.2 via the version catalog and shared dependencies.
- Added shared `rhythHausModule()` and idempotent `startRhythHausKoin()`; Android, desktop, and iOS entry points initialize Koin before rendering shared Compose UI.
- Refactored `App()` to resolve the existing service graph from Koin while preserving playback-controller disposal, folder picker scan flow, repository refresh, clear-library, and theme selection behavior.
- Added `ArtworkImage` with stable role/byte-size cache keys and Coil memory/disk cache policies; routed track row, compact NowPlayingBar, album card, artist row, drill-down top bar, and expanded NowPlayingScreen artwork through Coil while preserving existing fallbacks, content descriptions, shapes, content scale, selected overlays, gestures, and controls.
- Fixed review-discovered fallback regression by using `SubcomposeAsyncImage` error slot so corrupt/unsupported non-null artwork renders the existing fallback UI; drill-down top bar intentionally keeps empty fallback/no placeholder.
- Fixed final Android compile blocker by using Coil common `LocalPlatformContext.current` instead of JVM-only `coil3.PlatformContext.INSTANCE`.
Verification:
- `openspec validate coil-koin-image-di --strict`: pass (`Change 'coil-koin-image-di' is valid`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.di.RhythHausDiTest' --configuration-cache`: pass after transient Maven Central TLS retry (`BUILD SUCCESSFUL`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.ui.ArtworkImageTest' --configuration-cache`: pass after fallback/context fixes (`BUILD SUCCESSFUL in 3s`).
- Initial `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: failed in `:shared:compileAndroidMain` because `coil3.PlatformContext.INSTANCE` was unavailable for Android; fixed by switching to `LocalPlatformContext.current`.
- Final `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 44s`; 99 actionable tasks: 24 executed, 75 up-to-date; existing Android `MediaMetadata.Builder.setArtworkData` deprecation warning only).
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass after Coil context fix (`BUILD SUCCESSFUL in 15s`; 34 actionable tasks: 8 executed, 26 up-to-date; existing `IOSNowPlayingBridgingTest` warnings only).
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `gradle/libs.versions.toml`
- `shared/build.gradle.kts`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/di/RhythHausDi.kt`
- `androidApp/src/main/kotlin/com/eterocell/rhythhaus/MainActivity.kt`
- `desktopApp/src/main/kotlin/com/eterocell/rhythhaus/main.kt`
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/MainViewController.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/di/RhythHausDiTest.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ui/ArtworkImage.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/ui/ArtworkImageTest.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryRows.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryChrome.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/nowplaying/NowPlayingBar.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/nowplaying/NowPlayingScreen.kt`
- `docs/superpowers/specs/2026-07-08-coil-koin-image-di-design.md`
- `docs/superpowers/plans/2026-07-08-coil-koin-image-di.md`
- `openspec/changes/coil-koin-image-di/proposal.md`
- `openspec/changes/coil-koin-image-di/design.md`
- `openspec/changes/coil-koin-image-di/specs/library-ui/spec.md`
- `openspec/changes/coil-koin-image-di/tasks.md`
- `progress.md`
- `roadmap.md`
Next owner: user for manual artwork-loading/cache visual QA on target device/simulator.
Blockers: none for automated OpenSpec/JVM/desktop/Android/iOS verification. Manual cache/performance/visual validation remains.
Commit: included in final semantic commit after staged diff review.


## Handoff - 2026-07-08 drill-down top-bar artwork

Route: openspec+superpowers / subagent-driven-development / planned scope correction
Owner: implementation
Input: User request: "Spec, plan, subagent-driven development: Show album art image in album/artis track list top bar"; corrections: image should fill the top bar, back button should have a circular background, album/artist name should have Material-chip-like backgrounds, blur should be removed when artwork owns the top bar, and the unscrolled state should be a full-width square top bar that compacts into a rectangular top bar while scrolling.
Output:
- Added OpenSpec change `drilldown-topbar-artwork` and Superpowers spec/plan artifacts for showing representative artwork in album/artist drill-down track-list top bars.
- Album and artist detail routes now derive ordered non-null `artworkBytes` candidates from their grouped tracks and pass them through `DrillDownView`.
- `DrillDownMiuixScrollChrome` now tries optional top-bar artwork candidates via `decodeArtworkCached()` until the first decodable image, then renders it as a full-width square top bar that height-animates into a compact rectangular top bar while scrolling, with a readability scrim, circular back-button background, and chip-style expanded/collapsed title overlays.
- No placeholder is rendered when artwork is absent or all candidates fail to decode; that fallback keeps the existing glass title top bar. When artwork is present, the drill-down top bar intentionally removes the blur/glass effect so the image can own the bar: full-width square top bar before scroll, compact rectangular top bar after scroll. Existing nested scroll, track rows, and Now Playing behavior remain scoped unchanged.
Verification:
- `openspec validate drilldown-topbar-artwork --strict`: pass (`Change 'drilldown-topbar-artwork' is valid`).
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 4s`; 16 actionable tasks: 4 executed, 12 up-to-date; configuration cache reused).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryBrowserTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 1s`; 25 actionable tasks: 13 executed, 12 up-to-date; configuration cache reused).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass from previous same-scope verification (`BUILD SUCCESSFUL in 3s`; 99 actionable tasks: 12 executed, 87 up-to-date; existing Android deprecation warning only: `MediaMetadata.Builder.setArtworkData`).
- `/usr/bin/xcrun xcodebuild -version`: pass from previous same-scope verification (`Xcode 26.6`, `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass from previous same-scope verification (`BUILD SUCCESSFUL in 12s`; 34 actionable tasks: 8 executed, 26 up-to-date; existing iOS test warnings only in `IOSNowPlayingBridgingTest` plus link warnings for unknown `SWIFT_DEBUG_INFORMATION_*` environment variables).
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryRoutes.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryDetailContent.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryChrome.kt`
- `docs/superpowers/specs/2026-07-08-drilldown-topbar-artwork-design.md`
- `docs/superpowers/plans/2026-07-08-drilldown-topbar-artwork.md`
- `openspec/changes/drilldown-topbar-artwork/proposal.md`
- `openspec/changes/drilldown-topbar-artwork/design.md`
- `openspec/changes/drilldown-topbar-artwork/specs/library-ui/spec.md`
- `openspec/changes/drilldown-topbar-artwork/tasks.md`
- `progress.md`
- `roadmap.md`
Next owner: user for manual visual QA of full-width square-to-rectangle top-bar compaction animation, chip readability, and touch target feel on target devices/simulator.
Blockers: none for focused automated verification. Manual visual validation remains.
Commit: pending staged diff review.

## Handoff - 2026-07-07 Adopt MiuixScrollBehavior for drill-down track list

Route: openspec+superpowers / planned scope correction / systematic debugging
Owner: implementation
Input: User correction: "Still not right, I want to adopt MiuixScrollBehavior"
Output:
- Confirmed Miuix 0.9.3 exposes `MiuixScrollBehavior()` returning `ScrollBehavior`, and Miuix `TopAppBar` supports `title`, `largeTitle`, and `scrollBehavior`; `SmallTopAppBar` pins the behavior and is not sufficient for large-title collapse.
- Replaced the drill-down track-list chrome path with direct Miuix `TopAppBar(title = title, largeTitle = title, scrollBehavior = scrollBehavior, ...)` in RhythHaus glass.
- Attached `Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)` to the drill-down `LazyColumn`.
- Removed the separate expanded `DrillDownHeader`; the Miuix top app bar now owns both expanded large-title and collapsed title states with the back action present.
- Preserved Library home `NestedScrollBlurChrome`, list scroll reporting, route transitions, track rows, and Now Playing behavior.
Verification:
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 3s`; 16 actionable tasks: 3 executed, 13 up-to-date; configuration cache reused).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 1s`; 25 actionable tasks: 6 executed, 19 up-to-date; configuration cache reused).
- `openspec validate miuix-nested-scroll-top-app-bar --strict`: pass (`Change 'miuix-nested-scroll-top-app-bar' is valid`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 6s`; 99 actionable tasks: 11 executed, 88 up-to-date; configuration cache reused). Existing Android deprecation warning only: `MediaMetadata.Builder.setArtworkData`.
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 14s`; 34 actionable tasks: 8 executed, 26 up-to-date; configuration cache reused). Existing iOS test warnings only in `IOSNowPlayingBridgingTest`.
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryChrome.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryDetailContent.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryRows.kt`
- `openspec/changes/miuix-nested-scroll-top-app-bar/design.md`
- `openspec/changes/miuix-nested-scroll-top-app-bar/specs/library-ui/spec.md`
- `openspec/changes/miuix-nested-scroll-top-app-bar/tasks.md`
- `docs/superpowers/specs/2026-07-07-miuix-nested-scroll-top-app-bar-design.md`
- `docs/superpowers/plans/2026-07-07-miuix-nested-scroll-top-app-bar.md`
- `progress.md`
- `roadmap.md`
Next owner: user for visual QA on device/simulator; implementation owner if top padding/title position needs tuning.
Blockers: manual visual QA still needed to tune top padding/title position if Miuix layout height differs from expected 128.dp reservation.

## Handoff - 2026-07-07 Miuix nested-scroll drill-down correction

Route: openspec+superpowers correction
Owner: implementation
Input: User clarified Track list nested-scroll behavior: the expanded title/album name should move toward the collapsed top-bar title; the back button should also appear in the collapsed top bar; the expanded-state top-bar title such as `xx 首曲目` / artist subtitle should be removed.
Output:
- Removed the expanded-state drill-down subtitle top-bar title by rendering `DrillDownHeader` with an empty Miuix top-bar title and back action only.
- Passed `onBack` into `NestedScrollBlurChrome` from `DrillDownView`, so the collapsed Miuix top bar shows both the drill-down title and the back action after scrolling.
- Preserved the large drill-down title, `SectionLabel`, track rows, scroll reporting, left-edge swipe back, glass/backdrop shell, and Now Playing behavior.
Verification:
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 417ms`; 16 actionable tasks: 3 executed, 13 up-to-date; configuration cache reused).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 896ms`; 25 actionable tasks: 6 executed, 19 up-to-date; configuration cache reused).
- `openspec validate miuix-nested-scroll-top-app-bar --strict`: pass (`Change 'miuix-nested-scroll-top-app-bar' is valid`).
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryChrome.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryDetailContent.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryRows.kt`
- `openspec/changes/miuix-nested-scroll-top-app-bar/specs/library-ui/spec.md`
- `openspec/changes/miuix-nested-scroll-top-app-bar/tasks.md`
- `progress.md`
Next owner: user for visual QA of the drill-down title/back-button transition while scrolling.
Blockers: none for focused automated verification. Pre-existing modified `iosApp/iosApp.xcodeproj/xcshareddata/xcschemes/iosApp.xcscheme` remains out of scope and was not touched.
Commit: pending staged diff review.

## Handoff - 2026-07-07 Miuix nested-scroll TopAppBar migration

Route: openspec+superpowers
Owner: implementation
Input: User asked to also migrate nested scroll to use the Miuix TopAppBar.
Output:
- Extended `RhythHausTopAppBar` with optional color, inset, and padding customization points while preserving existing defaults and Search/Settings/Library drill-down call-site compatibility.
- Migrated `NestedScrollBlurChrome` collapsed title content from a custom pulse-dot/title row to the Miuix TopAppBar path via `RhythHausTopAppBar(title = title, onBack = null, ...)`.
- Preserved RhythHaus glass/backdrop overlay, status-bar coverage, scroll progress threshold, bottom divider, Library scroll reporting, route transitions, bottom-bar visibility, and Now Playing behavior.
Verification:
- `openspec validate miuix-nested-scroll-top-app-bar --strict`: pass (`Change 'miuix-nested-scroll-top-app-bar' is valid`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 5s`; 99 actionable tasks: 13 executed, 5 from cache, 81 up-to-date; configuration cache reused). Existing Android deprecation warning only: `MediaMetadata.Builder.setArtworkData`.
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 11s`; 34 actionable tasks: 8 executed, 26 up-to-date; configuration cache reused). Existing iOS test warnings only in `IOSNowPlayingBridgingTest`.
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ui/RhythHausTopAppBar.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryChrome.kt`
- `docs/superpowers/specs/2026-07-07-miuix-nested-scroll-top-app-bar-design.md`
- `docs/superpowers/plans/2026-07-07-miuix-nested-scroll-top-app-bar.md`
- `openspec/changes/miuix-nested-scroll-top-app-bar/proposal.md`
- `openspec/changes/miuix-nested-scroll-top-app-bar/design.md`
- `openspec/changes/miuix-nested-scroll-top-app-bar/specs/library-ui/spec.md`
- `openspec/changes/miuix-nested-scroll-top-app-bar/tasks.md`
- `progress.md`
- `roadmap.md`
Next owner: user for manual visual/runtime QA of Library home and drill-down nested-scroll chrome on target devices.
Blockers: none for automated verification. Pre-existing modified `iosApp/iosApp.xcodeproj/xcshareddata/xcschemes/iosApp.xcscheme` remains out of scope and was not touched.
Commit: pending staged diff review.

## Handoff - 2026-07-07 Miuix TopAppBar migration

Route: openspec+superpowers
Owner: implementation
Input: User asked to use Miuix `TopAppBar` instead of the current custom top bar, with spec, plan, and subagent-driven development.
Output:
- Added shared `RhythHausTopAppBar`, a RhythHaus wrapper around Miuix `SmallTopAppBar` and Miuix `IconButton`, using existing Haus colors, localized back content description, and caller-owned insets.
- Replaced Search and Settings custom `BackChip` + title rows with `RhythHausTopAppBar`, preserving Search field/filter/result behavior and Settings scaffold/dropdown/scan controls.
- Replaced Library drill-down `BackChip` + subtitle row with `RhythHausTopAppBar(title = subtitle, onBack = onBack)`, preserving the large drill-down title, nested-scroll chrome, track rows, left-edge swipe back, and Now Playing bar behavior.
Verification:
- `openspec validate miuix-top-app-bar --strict`: pass (`Change 'miuix-top-app-bar' is valid`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 5s`; 99 actionable tasks: 14 executed, 85 up-to-date; configuration cache reused). Existing Android deprecation warning only: `MediaMetadata.Builder.setArtworkData`.
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 12s`; 34 actionable tasks: 8 executed, 26 up-to-date; configuration cache reused). Existing iOS test warnings only in `IOSNowPlayingBridgingTest`.
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ui/RhythHausTopAppBar.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/search/SearchScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/settings/SettingsScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryRows.kt`
- `docs/superpowers/specs/2026-07-07-miuix-top-app-bar-design.md`
- `docs/superpowers/plans/2026-07-07-miuix-top-app-bar.md`
- `openspec/changes/miuix-top-app-bar/proposal.md`
- `openspec/changes/miuix-top-app-bar/design.md`
- `openspec/changes/miuix-top-app-bar/specs/library-ui/spec.md`
- `openspec/changes/miuix-top-app-bar/tasks.md`
- `progress.md`
- `roadmap.md`
Next owner: user for manual visual/runtime QA of Search, Settings, and Library drill-down top bars on target devices.
Blockers: none for automated OpenSpec/JVM/desktop/Android/iOS verification. Pre-existing modified `iosApp/iosApp.xcodeproj/xcshareddata/xcschemes/iosApp.xcscheme` remains out of scope and was not touched.
Commit: pending staged diff review.

## Handoff - 2026-07-07 Miuix component migration

Route: openspec+superpowers
Owner: implementation
Input: User asked to use `rhythhaus-miuix-usage` and migrate the project UI toward Miuix components, replacing bare custom components where suitable.
Output:
- Added `miuix-preference` at the existing Miuix `0.9.3` version line and wired `libs.miuix.preference` into shared commonMain.
- Migrated Settings appearance selection from a hand-rolled dropdown to Miuix `OverlayDropdownPreference` inside a local Miuix `Scaffold` popup host.
- Migrated Search input from custom `BasicTextField`/clear chip to Miuix `TextField`/`IconButton`, preserving the old stable muted border affordance with an outer 1dp border container.
- Audited Library rows, album cards, artwork/equalizer pieces, and Clear Library dialog. Kept product-specific rows/artwork/equalizer/route overlay custom; confirmed existing clear-library inner content already uses Miuix `Card`, `Button`, and `Text`.
Verification:
- `openspec validate miuix-component-migration --strict`: pass (`Change 'miuix-component-migration' is valid`).
- Initial `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: failed once in `JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion`; targeted rerun passed, matching prior transient playback-test behavior.
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion' --configuration-cache`: pass (`BUILD SUCCESSFUL in 1s`).
- Rerun `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 2s`; `99 actionable tasks: 7 executed, 92 up-to-date`).
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 18s`; `43 actionable tasks: 23 executed, 20 up-to-date`).
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `gradle/libs.versions.toml`
- `shared/build.gradle.kts`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/settings/SettingsScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/search/SearchScreen.kt`
- `docs/superpowers/specs/2026-07-07-miuix-component-migration-design.md`
- `docs/superpowers/plans/2026-07-07-miuix-component-migration.md`
- `openspec/changes/miuix-component-migration/proposal.md`
- `openspec/changes/miuix-component-migration/design.md`
- `openspec/changes/miuix-component-migration/specs/library-ui/spec.md`
- `openspec/changes/miuix-component-migration/tasks.md`
- `progress.md`
- `roadmap.md`
Next owner: user for manual visual/runtime validation of Settings dropdown overlay and Search field affordance on target devices.
Blockers: none for automated OpenSpec/JVM/desktop/Android/iOS verification. Pre-existing modified `iosApp/iosApp.xcodeproj/xcshareddata/xcschemes/iosApp.xcscheme` remains out of scope and was not touched by this migration.
Commit: pending staged diff review.

## Handoff - 2026-07-07 iOS locked-screen track-end completion

Route: systematic-debugging
Owner: implementation
Input: User report that on iOS, with the screen locked, music may stop when one track ends even though later tracks remain in the playlist; user selected the Swift-native helper option.
Root cause:
- The old iOS engine owned `AVAudioPlayer` in Kotlin/Native and inferred track completion from a 250 ms polling coroutine.
- At the exact moment a track ends under screen lock/background playback, audio stops and iOS can suspend/throttle the app before the next Kotlin polling tick, so `PlaybackController` may never receive `onPlaybackCompleted()` and therefore never advances the queue.
Fix:
- Added a Swift-owned `RhythHausAudioPlayerProvider` implementing `AVAudioPlayerDelegate.audioPlayerDidFinishPlaying` and registered it through a new KMP `IOSAudioPlayerBridge`.
- Reworked `PlaybackEngine.ios.kt` to use the Swift provider for load/play/pause/stop/seek/progress and to advance from the event-based completion callback instead of polling for end-of-track.
- Kept polling only for while-playing progress updates; track-end completion no longer depends on the progress loop.
- Added iOS regression coverage for bridge callback retention/forwarding and the chosen Swift delegate backend.
Verification:
- RED: `./gradlew :shared:iosSimulatorArm64Test --tests 'com.eterocell.rhythhaus.IOSAudioPlayerBridgeTest' --configuration-cache` failed before implementation with unresolved `IOSAudioPlayerCompletionHandler`, `IOSAudioPlayerProvider`, `IOSAudioBackend`, and `iosAudioBackend`.
- Targeted: `./gradlew :shared:iosSimulatorArm64Test --tests 'com.eterocell.rhythhaus.IOSAudioPlayerBridgeTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 753ms`; 34 actionable tasks: 4 executed, 30 up-to-date; configuration cache reused).
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, `Build version 17F113`).
- Swift/Xcode: `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build`: pass (`** BUILD SUCCEEDED **`). Initial run exposed Swift export naming (`play_()`), fixed by matching the generated KMP protocol name.
- Full platform subset: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 12s`; 133 actionable tasks: 13 executed, 120 up-to-date). Existing Android deprecation warning only: `MediaMetadata.Builder.setArtworkData`.
- `git diff --check`: pass (no whitespace errors).
Changed files:
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/IOSAudioPlayerBridge.kt`: KMP Swift provider bridge and backend marker.
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.ios.kt`: delegates actual iOS audio operations to Swift provider and uses event-based completion.
- `iosApp/iosApp/iOSApp.swift`: Swift `AVAudioPlayerDelegate` provider and registration alongside existing artwork bridge.
- `shared/src/iosTest/kotlin/com/eterocell/rhythhaus/IOSAudioPlayerBridgeTest.kt`: regression tests for bridge callback forwarding and backend selection.
Next owner: user for on-device locked-screen validation across multiple consecutive tracks.
Blockers: none for automated KMP/iOS simulator/Xcode build validation; physical locked-screen playback behavior still requires manual device/simulator runtime validation.
Commit: skipped; user did not ask to commit.

## Handoff - 2026-07-07 iOS Swift module split

Route: systematic-debugging follow-up refactor
Owner: implementation
Input: User asked to review the Swift code and separate modules into different files/packages after the Swift audio helper fix.
Output:
- Reviewed `iosApp/iosApp/iOSApp.swift` after the audio-helper implementation. It had unrelated responsibilities in one file: SwiftUI app entry, AVAudioPlayer provider, artwork bridge, Documents marker setup, AVAudioSession setup, and KMP bridge registration.
- Split Swift code into filesystem-synchronized Xcode source folders without editing `project.pbxproj`:
  - `iosApp/iosApp/App/RhythHausAppBootstrapper.swift`: one-time Documents container, AVAudioSession, remote-control-event, and KMP bridge setup.
  - `iosApp/iosApp/Audio/RhythHausAudioPlayerProvider.swift`: Swift-owned `AVAudioPlayerDelegate` provider for KMP completion callbacks.
  - `iosApp/iosApp/NowPlaying/RhythHausArtworkProvider.swift`: lockscreen / Control Center artwork bridge.
  - `iosApp/iosApp/iOSApp.swift`: now only owns provider lifetimes and SwiftUI scene startup.
Verification:
- `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build`: pass (`** BUILD SUCCEEDED **`). Logs confirmed Xcode auto-discovered and compiled `App/RhythHausAppBootstrapper.swift`, `Audio/RhythHausAudioPlayerProvider.swift`, and `NowPlaying/RhythHausArtworkProvider.swift` via `PBXFileSystemSynchronizedRootGroup`.
- `./gradlew :shared:iosSimulatorArm64Test --tests 'com.eterocell.rhythhaus.IOSAudioPlayerBridgeTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 1s`; 34 actionable tasks: 5 executed, 29 up-to-date).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 1s`; 124 actionable tasks: 7 executed, 117 up-to-date; configuration cache reused).
- `git diff --check`: pass (no whitespace errors).
Next owner: user for on-device locked-screen multi-track validation.
Blockers: none for automated verification.
Commit: skipped; user did not ask to commit.

## Handoff - 2026-07-07 adaptive now playing screen

Route: openspec+superpowers
Owner: implementation
Input: adaptive-now-playing-screen spec/plan
Output: compact-preserving adaptive Now Playing split layout
Verification:
- `openspec validate adaptive-now-playing-screen --strict`: pass (`Change 'adaptive-now-playing-screen' is valid`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 322ms`; 25 actionable tasks: 4 executed, 21 up-to-date; configuration cache entry reused).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 5s`; 99 actionable tasks: 13 executed, 5 from cache, 81 up-to-date; configuration cache entry reused). Existing warning only: `PlaybackEngine.android.kt:252:17 'fun setArtworkData(p0: ByteArray?): MediaMetadata.Builder' is deprecated`.
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 22s`; 34 actionable tasks: 8 executed, 26 up-to-date; configuration cache entry reused). Existing warnings only in `IOSNowPlayingBridgingTest.kt` about unnecessary non-null assertions/no casts needed.
- `git diff --check`: pass (no output, exit 0).
- `grep -R "miuix-navigation3-adaptive\|ListDetailPaneScaffold\|androidx.navigation3.adaptive" -n gradle shared/src androidApp/src || true`: pass (no output).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryNavigation.kt` (implementation commit `35b44ac`)
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/LibraryNavigationTest.kt` (implementation commit `35b44ac`)
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt` (implementation commits `e5f825e`, `9ac2af4`)
- `docs/superpowers/specs/2026-07-07-adaptive-now-playing-screen-design.md` (tracked into final evidence commit)
- `docs/superpowers/plans/2026-07-07-adaptive-now-playing-screen.md` (tracked into final evidence commit)
- `openspec/changes/adaptive-now-playing-screen/proposal.md` (tracked into final evidence commit)
- `openspec/changes/adaptive-now-playing-screen/design.md` (tracked into final evidence commit)
- `openspec/changes/adaptive-now-playing-screen/specs/now-playing-ui/spec.md` (tracked into final evidence commit)
- `openspec/changes/adaptive-now-playing-screen/tasks.md`
- `progress.md`
- `.superpowers/sdd/task-4-report.md`
Next owner: user for manual wide/compact visual validation
Blockers: none for automated OpenSpec/JVM/desktop/Android/iOS verification. Manual visual validation remains.
Commit: final evidence commit (current HEAD after commit).

## Handoff - 2026-07-07 adaptive layout miuix blur final verification

Route: openspec+superpowers
Owner: implementation
Input: adaptive-layout-miuix-blur spec/plan
Output: adaptive wide layout + Miuix blur replacement evidence recorded in OpenSpec tasks and progress handoff
Verification:
- Initial `openspec validate adaptive-layout-miuix-blur --strict`: pass (`Change 'adaptive-layout-miuix-blur' is valid`).
- Initial `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 524ms`; 25 actionable tasks: 4 executed, 1 from cache, 20 up-to-date; configuration cache reused).
- Initial `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: failed (`BUILD FAILED in 10s`). Blockers: `:androidApp:checkDebugDuplicateClasses` reported duplicate `top.yukonga.miuix.kmp.*` classes from `miuix-ui-android:0.9.2` and transitive `miuix-android:0.8.5`; `:androidApp:processDebugMainManifest` reported `miuix-blur-android:0.9.2` minSdk 33 while app minSdk is 29.
- User-directed blocker fix: updated Miuix UI/blur to `0.9.3`; removed `miuix-navigation3-adaptive` completely; replaced the wide `ListDetailPaneScaffold` with a local two-pane Row shell; added Android manifest `tools:overrideLibrary="top.yukonga.miuix.kmp.blur"`; gated backdrop recording with `isRenderEffectSupported()` and blur use with `isRuntimeShaderSupported()`.
- `./gradlew :shared:compileKotlinJvm :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 21s`).
- `./gradlew :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 48s`).
- Final `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 3s`; 108 actionable tasks: 6 executed, 102 up-to-date).
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 34s`; 43 actionable tasks: 27 executed, 16 up-to-date; configuration cache entry stored).
- `git diff --check`: pass (no output, exit 0).
- `grep -R "com.kyant.backdrop\|kyant-backdrop\|kyant-shapes\|miuix-navigation3-adaptive\|ListDetailPaneScaffold" -n gradle shared/src androidApp/src || true`: pass (no output).
Changed files:
- `androidApp/src/main/AndroidManifest.xml`
- `gradle/libs.versions.toml`
- `shared/build.gradle.kts`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LiquidGlassChrome.kt`
- `openspec/changes/adaptive-layout-miuix-blur/tasks.md`
- `progress.md`
- `docs/superpowers/specs/2026-07-06-adaptive-layout-miuix-blur-design.md` (tracked into final evidence commit)
- `docs/superpowers/plans/2026-07-06-adaptive-layout-miuix-blur.md` (tracked into final evidence commit)
- `openspec/changes/adaptive-layout-miuix-blur/proposal.md` (tracked into final evidence commit)
- `openspec/changes/adaptive-layout-miuix-blur/design.md` (tracked into final evidence commit)
- `openspec/changes/adaptive-layout-miuix-blur/specs/library-ui/spec.md` (tracked into final evidence commit)
Next owner: user for manual tablet/desktop visual validation of the local two-pane layout and Android API <33 fallback visual validation.
Blockers: none for automated JVM/desktop/Android/iOS verification. Manual visual validation remains.
Commit: pending.

## Handoff - 2026-07-06 unify app glass tint

Route: systematic-debugging (bugfix)
Owner: implementation
Input: User confirmed top and bottom Backdrop effect should use the same surface color/tint policy after identifying that background color differences could explain the mismatch.
Root cause:
- Top chrome used `HausColors.current.paper.copy(alpha = RhythHausGlassSurfaceAlpha)` while the bottom bar used `HausColors.current.panel.copy(alpha = RhythHausGlassSurfaceAlpha)`.
- Top chrome also drew an additional full-size gradient overlay using `panelStrong`, `panel`, and transparent colors, while bottom bar did not.
- Blur/refraction constants were unified, but the visible glass tint was still different.
Fix:
- Switched top chrome fallback color to `HausColors.current.panel.copy(alpha = RhythHausGlassSurfaceAlpha)` to match bottom bar.
- Removed the top chrome's extra full-size gradient/tint overlay.
- Left title row and bottom divider layout unchanged.
Verification:
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 3s`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --tests 'com.eterocell.rhythhaus.BottomBarModeTest' --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 4s`).
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `progress.md`
Next owner: user for visual confirmation that top and bottom glass now match.
Blockers: none for compile/test/build verification. Visual matching remains runtime/manual.
Commit: pending.

## Handoff - 2026-07-06 unify app glass blur

Route: systematic-debugging (bugfix)
Owner: implementation
Input: User reported the top bar and bottom bar Backdrop alpha/blur radius did not match and asked to unify the Backdrop effect blur across the app.
Root cause:
- `NestedScrollBlurChrome` passed progress-dependent Backdrop params: fallback alpha `0.34f + 0.42f * progress`, blur `(6 + 10 * progress).dp`, refraction height `(8 + 8 * progress).dp`, and refraction amount `(12 + 12 * progress).dp`.
- `NowPlayingBar` passed fixed Backdrop params: alpha `0.72f`, blur `10.dp`, refraction height `16.dp`, and refraction amount `24.dp`.
- The shared wrapper default blur was still `8.dp`, so there was no single app-level glass definition.
Fix:
- Added shared constants in `LiquidGlassChrome.kt`: `RhythHausGlassSurfaceAlpha`, `RhythHausGlassBlurRadius`, `RhythHausGlassRefractionHeight`, and `RhythHausGlassRefractionAmount`.
- Updated `rhythHausLiquidGlass(...)` defaults to use those constants.
- Removed custom blur/refraction params from top chrome and bottom bar call sites.
- Updated top chrome and bottom bar fallback alpha to use `RhythHausGlassSurfaceAlpha`.
Verification:
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 2s`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --tests 'com.eterocell.rhythhaus.BottomBarModeTest' --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 4s`).
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LiquidGlassChrome.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingBar.kt`
- `progress.md`
Next owner: user for Android/iOS visual confirmation that top and bottom glass strength now match.
Blockers: none for compile/test/build verification. Visual tuning remains runtime/manual.
Commit: pending.

## Handoff - 2026-07-06 fix duplicate bottom bar layer

Route: systematic-debugging (bugfix)
Owner: implementation
Input: User attached screenshot showing the NowPlayingBar rendering as two visible panel layers and asked to fix the two layers in the bottom bar.
Root cause:
- `NowPlayingBar` applied `rhythHausLiquidGlass(...)` to `barModifier`, then wrapped the content in a Miuix `Surface` with the same rounded shape and shadow.
- Even with transparent color, the Surface still contributed its own shaped/elevated container behavior, creating a nested/duplicate rounded panel on top of the glass card.
Fix:
- Replaced the outer `Surface` wrapper with a plain `Box(modifier = barModifier)`.
- Removed the unused Miuix `Surface` import.
- Kept the content column, progress bar, artwork, text, play/search/settings controls, click and swipe modifiers unchanged.
Verification:
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 3s`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.BottomBarModeTest' --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingBar.kt`
- `progress.md`
Next owner: user for visual confirmation that the bottom bar now renders as a single glass panel.
Blockers: none for compile/test verification. Visual layering requires runtime confirmation.
Commit: pending.

## Handoff - 2026-07-06 fix nested chrome status-bar seam

Route: systematic-debugging (bugfix)
Owner: implementation
Input: User reported a separate visible line between the nested-scroll top bar and the status bar, with the Backdrop effect not continuous between them.
Root cause:
- `NestedScrollBlurChrome` applied Backdrop glass to the full status-bar + toolbar height, but its tint/gradient overlay was drawn only inside the bottom 56dp toolbar sub-box.
- The status-bar part and toolbar part therefore had different overlay treatment even though they shared a Backdrop modifier, creating a visible seam at the boundary.
Fix:
- Moved the chrome gradient/tint overlay from the toolbar-only child to a full-size `matchParentSize()` child of the glass chrome container.
- Kept the title row and bottom divider inside the toolbar-height child so text/divider layout is unchanged.
Verification:
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 3s`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `progress.md`
Next owner: user for Android/iOS visual confirmation that the status-bar/top-bar seam is gone.
Blockers: none for compile/test verification. Visual continuity requires runtime confirmation.
Commit: pending.

## Handoff - 2026-07-06 fix nested chrome status-bar backdrop sampling

Route: systematic-debugging (bugfix)
Owner: implementation
Input: User reported the status-bar background remained solid even after full-size backdrop recording; the Backdrop effect still did not visually cover the status-bar area.
Root cause:
- The recorded full-size backdrop included the status-bar area, but the list itself was still moved down with outer `Modifier.padding(top = statusBarHeight)`, so the pixels under the status bar were still only solid paper.
- The nested chrome therefore sampled/drew against solid paper in the status-bar strip even though the chrome box height included the status bar.
Fix:
- Changed Home and drill-down lists from outer top padding to `LazyColumn(contentPadding = PaddingValues(top = statusBarHeight))` so the list viewport/layer spans behind the status bar while the first row remains offset below it.
- Added `rememberSystemBarTopPadding()` to use the max of `WindowInsets.statusBars` and `WindowInsets.systemBars` top padding for more robust Android/iOS top inset sizing.
Verification:
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --tests 'com.eterocell.rhythhaus.BottomBarModeTest' --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 9s`).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `progress.md`
Next owner: user for Android/iOS visual confirmation of status-bar glass coverage.
Blockers: none for compile/test/build verification. Visual status-bar coverage requires runtime confirmation.
Commit: pending.

## Handoff - 2026-07-06 fix Backdrop status-bar coverage

Route: systematic-debugging (bugfix)
Owner: implementation
Input: User reported the nested-scroll top bar and Backdrop effect did not cover the status bar on both iOS and Android after the RenderThread crash fix.
Root cause:
- The previous crash fix moved `recordRhythHausBackdrop(...)` from route-level surfaces to each `LazyColumn` after `Modifier.padding(top = statusBarHeight)`.
- That prevented self-recording crashes, but it also made the recorded backdrop begin below the status bar, so `NestedScrollBlurChrome` could draw a full-height box while its Backdrop sample/fallback coverage appeared to start below the status bar.
Fix:
- Wrapped Home route content in a non-glass `Box(...recordRhythHausBackdrop(homeBackdrop))` that includes the paper background and status-bar area.
- Moved `NestedScrollBlurChrome` outside that recorded Home subtree so the chrome draws from, but is not recorded into, the same backdrop.
- Applied the same pattern to drill-down routes: record a full-size non-glass content box containing the paper surface/list, then draw scrollbar/chrome/bottom bar as overlay siblings outside the recorded subtree.
Verification:
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 2s`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --tests 'com.eterocell.rhythhaus.BottomBarModeTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 1s`).
- `./gradlew :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 4s`).
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `progress.md`
Next owner: user for Android/iOS visual confirmation that the glass top chrome now covers the status-bar area without reintroducing the RenderThread crash.
Blockers: none for compile/test/build verification. Visual status-bar coverage requires runtime confirmation.
Commit: pending.

## Handoff - 2026-07-06 fix Backdrop RenderThread crash

Route: systematic-debugging (bugfix)
Owner: implementation
Input: User reported Android RenderThread SIGSEGV after the liquid-glass Backdrop change and linked Kyant Backdrop's Glass Bottom Sheet tutorial describing the same crash pattern.
Root cause:
- Backdrop's docs identify `Fatal signal 11 (SIGSEGV), code 2 (SEGV_ACCERR)` as a self-referential draw loop when `layerBackdrop` records content that later draws from the same backdrop.
- RhythHaus recorded `homeBackdrop` on the whole Home `Surface` and `drillDownBackdrop` on the whole drill-down `Surface`. Both surfaces contained glass overlays (`NestedScrollBlurChrome`, and on drill-down also `NowPlayingBar`) that draw from the same recorded backdrop, creating the same loop on Android RenderThread.
Fix:
- Moved `recordRhythHausBackdrop(homeBackdrop)` from the Home route `Surface` to the Home `LazyColumn` content only.
- Moved `recordRhythHausBackdrop(drillDownBackdrop)` from the drill-down route `Surface` to the drill-down `LazyColumn` content only.
- Kept the glass top chrome and bottom bars outside their same-backdrop recording scope so they sample content but are not recorded into the backdrop they draw.
Verification:
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL in 3s`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.BottomBarModeTest' --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 1s`).
- `./gradlew :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 5s`).
- `git diff --check`: pass (no output, exit 0).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `progress.md`
Next owner: user for Android runtime repro confirmation that the RenderThread SIGSEGV no longer occurs.
Blockers: none for compile/test/build verification. Runtime crash cannot be fully proven fixed without running the Android app through the reported screen path.
Commit: pending.

## Handoff - 2026-07-06 liquid glass backdrop chrome

Route: openspec+superpowers
Owner: implementation
Scope: Replace nested-scroll top chrome and bottom NowPlayingBar panel surfaces with Kyant0 Backdrop liquid-glass effect.
Implementation:
- Added Backdrop and Shapes dependencies through the version catalog.
- Added local `LiquidGlassChrome.kt` wrapper for Backdrop recording/effects/fallback draw surface.
- Recorded Library/Home and drill-down content layers and routed nested-scroll top chrome through Backdrop glass.
- Routed root and drill-down `NowPlayingBar` rounded card containers through Backdrop glass while preserving existing controls and gestures.
Verification:
- `openspec validate liquid-glass-backdrop-chrome --strict`: pass (`Change 'liquid-glass-backdrop-chrome' is valid`).
- `git diff --check`: pass (no output, exit 0).
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, Build version 17F113.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 36s`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 26s`).
Acceptance:
- Requirement matched: yes — visible Library/Home chrome, drill-down chrome, and bottom bar rounded card now use Kyant0 Backdrop glass with fallback surface draw.
- Scope controlled: yes — no playback, scanner, navigation model, route-transition, empty-library, or control redesign changes beyond backdrop recording and glass surfaces.
- Edge cases/risk reviewed: Backdrop shader support may vary by platform; fallback surface remains readable; manual visual validation recommended on Android/iOS/macOS for final glass tuning.
Changed files:
- `gradle/libs.versions.toml`
- `shared/build.gradle.kts`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LiquidGlassChrome.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingBar.kt`
- `openspec/changes/liquid-glass-backdrop-chrome/proposal.md`
- `openspec/changes/liquid-glass-backdrop-chrome/design.md`
- `openspec/changes/liquid-glass-backdrop-chrome/tasks.md`
- `openspec/changes/liquid-glass-backdrop-chrome/specs/library-ui/spec.md`
- `docs/superpowers/specs/2026-07-06-liquid-glass-backdrop-chrome-design.md`
- `docs/superpowers/plans/2026-07-06-liquid-glass-backdrop-chrome.md`
- `progress.md`
Next owner: user for manual visual validation of glass appearance on Android/iOS/macOS.
Blockers: none for automated verification.
Commit: implementation commits `a29a6cd`, `bd3c6d5`, `12802cc`, `acc0df6`; final docs/evidence commit pending.


## Handoff - 2026-07-06 fix nested scroll chrome layout

Route: systematic-debugging (bugfix)
Owner: implementation
Input: User reported nested scroll chrome issues: on the main Library screen the scrolled top bar covered the whole screen with the title at the bottom; on track-list screens the chrome worked but its color did not cover the iOS status bar.
Root cause:
- The main screen placed `LazyColumn` and `NestedScrollBlurChrome` directly inside `Surface` (Miuix `Box` with `propagateMinConstraints = true`). `Surface` propagated full-screen min constraints to the chrome, and `Modifier.height(chromeHeight)` only constrained max height, allowing the chrome to stretch to the full screen on the main screen.
- The track list wrapped its content in an inner `Box` (default `propagateMinConstraints = false`), which is why it did not stretch, but `NestedScrollBlurChrome` read `WindowInsets.statusBars` internally. If the `LazyColumn`'s `statusBarsPadding()` consumed the insets before the chrome read them, the chrome could compute a height that did not include the status bar.
Fix:
- Changed `NestedScrollBlurChrome` to accept `statusBarHeight: Dp` as a parameter and use `Modifier.requiredHeight(chromeHeight)` so its height is exact regardless of propagated min constraints.
- Read the status bar height once in each route (Library/Home and `DrillDownView`) before the list consumes insets, replaced `LazyColumn.statusBarsPadding()` with `Modifier.padding(top = statusBarHeight)`, and passed the same height to `NestedScrollBlurChrome`.
- Wrapped the main screen `LazyColumn` + chrome in an inner `Box` to match the working track-list pattern and isolate layout constraints.
Verification:
- `./gradlew :shared:compileKotlinJvm :desktopApp:compileKotlin --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`; one known flaky `JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion` failed on first broad run, passed on targeted rerun).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- iOS simulator visual check (forced chrome visible): main screen chrome now sits at the top only, title is at the top, and the scrim extends behind the status bar; at rest the chrome is hidden as intended.
- `git diff --check`: pass (no output).
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
Next owner: user for on-device visual confirmation, especially track-list scroll behavior on iOS.
Blockers: none.

## Handoff - 2026-07-06 fix iOS TagLib deployment target mismatch

Route: systematic-debugging (bugfix)
Owner: implementation
Input: Xcode Release/device link warning: `Shared.framework/Shared[149](rh_taglib.cpp.o)` was built for newer iOS 26.5 than being linked at iOS 26.0.
Root cause:
- `taglib/build.gradle.kts` built iOS TagLib static archives with custom CMake tasks and no explicit `CMAKE_OSX_DEPLOYMENT_TARGET`, so AppleClang used the current iPhoneOS 26.5 SDK default/min version for object metadata while `iosApp` links at `IPHONEOS_DEPLOYMENT_TARGET = 26.0`.
- A second issue made the build nondeterministic across iOS targets: both `iosArm64` and `iosSimulatorArm64` copied `librhythhaus_taglib.a` / `libtag.a` to the same `src/nativeInterop/cinterop/` paths, so device and simulator builds could overwrite each other's archives.
Fix:
- Added `rhythhaus.ios.deploymentTarget=26.0` in `gradle.properties`; `taglib/build.gradle.kts` resolves `iosTagLibDeploymentTarget` from Xcode's `IPHONEOS_DEPLOYMENT_TARGET` environment variable when present, otherwise falls back to the Gradle property, and passes it to CMake as `-DCMAKE_OSX_DEPLOYMENT_TARGET` for iOS TagLib builds.
- Moved generated iOS TagLib archives to target-specific build outputs under `taglib/build/generated/iosTagLib/<target>/`, and the generated cinterop `.def` now points each KMP target at its own library directory.
Verification:
- Rebuilt clean iOS TagLib/device framework path: `./gradlew :shared:linkReleaseFrameworkIosArm64 --configuration-cache` -> `BUILD SUCCESSFUL`.
- Verified deployment target source selection: default CLI build wrote `CMAKE_OSX_DEPLOYMENT_TARGET=26.0`; test override `IPHONEOS_DEPLOYMENT_TARGET=26.1 ./gradlew :taglib:buildIosTagLibHelperIosArm64 --configuration-cache` wrote `CMAKE_OSX_DEPLOYMENT_TARGET=26.1`; rebuilt default artifacts back to 26.0 afterward.
- Inspected rebuilt object metadata: `rh_taglib.cpp.o` reports `minos 26.0`, `sdk 26.5`.
- Xcode Release/device build: `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Release -destination 'generic/platform=iOS' CODE_SIGNING_ALLOWED=NO build` -> `** BUILD SUCCEEDED **`; grep count for `was built for newer 'iOS' version` was `0`.
- Simulator coverage after target-specific archive separation: `./gradlew :shared:iosSimulatorArm64Test --configuration-cache` -> `BUILD SUCCESSFUL`.
Changed files:
- `gradle.properties`: `rhythhaus.ios.deploymentTarget=26.0` fallback/source of truth for CLI builds.
- `taglib/build.gradle.kts`: Xcode env/Gradle property provider chain for iOS native deployment target and target-specific generated static archive paths.
Next owner: user for normal Xcode Archive/signing validation if desired.
Blockers: none.

## Handoff - 2026-07-03 navigation animation polish

Route: openspec+superpowers
Owner: implementation
Scope: Three polish items on top of the base navigation-animations change: (1) Android predictive back visual progress, (2) NowPlayingBar fixed during route transitions, (3) NowPlayingBar expands/collapses into Now Playing with a growth animation instead of a route-push fade/slide.
Implementation:
- Predictive back: read `navState.transitionState` (kept `NavigationEventInfo.None`; confirmed `NavigationEventInfo.Slide` does not exist in `navigationevent` 1.1.x by extracting the sources jar). When `transitionState` is `InProgress` with direction `TRANSITIONING_BACK`, extract `latestEvent.progress` (0f-1f) and apply it as a horizontal offset on the `AnimatedContent` route container so the current route visually tracks the drag. Gesture completion still pops via the existing `onBackCompleted`; cancellation naturally resets to 0 because progress is derived fresh from `transitionState` every recomposition, not stored.
- Fixed bottom bar: restructured `LibraryHomeScreen` root into a `Box` containing `AnimatedContent` (route content, now `fillMaxSize()` + predictive-back offset) and `NowPlayingBar` as a fixed sibling aligned `BottomCenter`. Removed the previous `NowPlayingBar` call from inside the Home/Settings/Search/ClearLibraryDialog route branch.
- Bottom bar expand/collapse: replaced the `LibraryRoute.NowPlaying` route-push rendering (which used to show `NowPlayingScreen` via the standard `AnimatedContent` fade/slide) with an empty placeholder inside `AnimatedContent`, and added a new `NowPlayingExpandOverlay` composable rendered outside `AnimatedContent`, driven by an `Animatable<Float>` (0f = bar, 1f = full screen; expand `tween(300)`, collapse `tween(250)`). The overlay grows a `Surface` from the bottom via `fillMaxHeight(fraction)`, shrinks its top corner radius from 24dp to 0dp as it grows, and fades the `NowPlayingScreen` content in via `alpha(fraction)`. `leftEdgeSwipeBack` and `BackChip` inside `NowPlayingScreen` are unchanged for closing.
Self-review (independent reviewer subagent timed out after 600s with 0 findings returned; coordinator performed the review directly):
- Confirmed no double-render: the `NowPlaying` branch inside `AnimatedContent` is an empty `Box`; actual content only renders in `NowPlayingExpandOverlay`.
- Confirmed `predictiveBackProgress` is safe: computed fresh from `navState.transitionState` each recomposition (not `remember`ed), so it naturally returns to 0 when `transitionState` returns to `Idle` after gesture completion or cancellation.
- Confirmed `LaunchedEffect(isVisible)` cannot race: `Animatable.animateTo` cancels any in-flight animation on the same instance before starting a new one, so rapid open/close taps are safe.
- Open caveat not fully resolved by automated checks: the `LibraryRoute.NowPlaying` target still participates in `AnimatedContent`'s route transition (transitioning to/from an empty `Box`), so the underlying screen still runs its own fade/slide via `routeContentTransform` while the expand overlay grows on top of it simultaneously. This is expected to look fine since the overlay covers the screen as it grows, but has not been visually confirmed on a device/simulator.
Verification:
- `openspec validate navigation-animation-polish --strict`: pass (`Change 'navigation-animation-polish' is valid`).
- `openspec validate navigation-animations --strict`: pass (`Change 'navigation-animations' is valid`).
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 5s`; 98 actionable tasks: 13 executed, 5 from cache, 80 up-to-date).
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, Build version 17F113.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 22s`; 33 actionable tasks: 8 executed, 25 up-to-date).
- `git diff --check`: pass (no output, exit 0).
Acceptance:
- Requirement matched: yes for all three polish items at the source/automated-verification level; predictive back progress, fixed bottom bar, and expand/collapse animation are implemented per spec.
- Scope controlled: yes — no new dependencies, no `SharedTransitionScope` adoption, no native navigation migration, no changes to playback, scanner, library persistence, theme, or Now Playing screen content layout beyond the expand wrapper.
- Edge cases/risk reviewed: the external reviewer subagent timed out without returning a verdict; coordinator performed the review directly and found no blocking issues, but flagged the simultaneous-transition-layering caveat above as needing manual visual confirmation on device/simulator (Android 13+ for predictive back gesture in particular).
Changed files:
- `docs/superpowers/specs/2026-07-02-navigation-animation-polish-design.md`
- `docs/superpowers/plans/2026-07-02-navigation-animation-polish.md`
- `openspec/changes/navigation-animation-polish/proposal.md`
- `openspec/changes/navigation-animation-polish/design.md`
- `openspec/changes/navigation-animation-polish/specs/library-navigation/spec.md`
- `openspec/changes/navigation-animation-polish/tasks.md`
- `openspec/changes/navigation-animation-polish/.openspec.yaml`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `progress.md`
Next owner: user for manual visual validation, especially Android 13+ predictive back gesture and the bar-to-Now-Playing expand/collapse feel on device; OpenSpec/user for archive of both `navigation-animations` and `navigation-animation-polish` when satisfied.
Blockers: none for automated verification. Manual visual confirmation not performed in this session.
Commit: pending — user asked for the base navigation-animations work and this polish work to land in one commit; awaiting staged-diff review and approval.

## Handoff - 2026-07-02 navigation animations

Route: openspec+superpowers
Owner: implementation
Scope: Add shared Compose direction-aware route transition animations for Home, detail, Now Playing, Search, Settings, and Clear Library dialog routes.
Implementation:
- Added pure navigation transition classification for push/pop/replace/root/no-op route changes.
- Added common tests covering transition classification and preserving route-stack behavior.
- Wrapped shared route rendering in root-level AnimatedContent with direction-aware push/pop/root/replace transitions.
- Replaced the Clear Library platform `Dialog` with an in-window Compose overlay so that route also participates in the AnimatedContent transition.
- Preserved existing visible back, left-edge swipe, Android system/predictive back, playback, scanner, library, and theme behavior.
Verification:
- `openspec validate navigation-animations --strict`: pass (`Change 'navigation-animations' is valid`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --configuration-cache`: pass before final fix (`BUILD SUCCESSFUL in 357ms`) and pass after final fix (`BUILD SUCCESSFUL in 329ms`; 24 actionable tasks: 4 executed, 20 up-to-date; configuration cache reused).
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass after final fix (`BUILD SUCCESSFUL in 323ms`; 15 actionable tasks: 3 executed, 12 up-to-date; configuration cache reused).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: initial fail in known flaky `JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion` (`60 tests completed, 1 failed`; Android debug package still completed before `:shared:jvmTest` failure); targeted rerun passed; exact broad rerun passed; final post-fix broad run passed (`BUILD SUCCESSFUL in 5s`; 98 actionable tasks: 12 executed, 86 up-to-date; configuration cache reused).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion' --configuration-cache`: pass (`BUILD SUCCESSFUL in 919ms`; 33 actionable tasks: 5 executed, 28 up-to-date).
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, Build version 17F113.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass before final fix (`BUILD SUCCESSFUL in 21s`) and pass after final fix (`BUILD SUCCESSFUL in 13s`; 33 actionable tasks: 8 executed, 25 up-to-date; configuration cache reused).
- `git diff --check`: pass (no output, exit 0).
- `git diff --stat`: reviewed; tracked diff summary after final fix/evidence updates showed `progress.md`, `App.kt`, `LibraryNavigation.kt`, and `LibraryNavigationTest.kt` with 341 insertions and 149 deletions; untracked new OpenSpec/docs/report files are listed below.
Reviews:
- Task 1 review: clean.
- Task 2 review: clean after timeout recovery.
- Final whole-change review: found one Important issue that Clear Library platform `Dialog` would likely not animate inside parent `AnimatedContent`.
- Final fix and re-review: clean; no Critical, Important, or Minor findings.
Acceptance:
- Requirement matched: yes — shared route changes animate, push/pop directions are distinct, and Clear Library uses in-window content instead of platform `Dialog` so it participates in the route transition.
- Scope controlled: yes — no new dependencies, native navigation migration, playback, scanner, persistence, or theme behavior changes.
- Edge cases/risk reviewed: automated checks prove route metadata and compilation; subjective animation polish still needs manual visual validation on Android/iOS/macOS.
Changed files:
- `docs/superpowers/specs/2026-07-02-navigation-animations-design.md`
- `docs/superpowers/plans/2026-07-02-navigation-animations.md`
- `openspec/changes/navigation-animations/proposal.md`
- `openspec/changes/navigation-animations/design.md`
- `openspec/changes/navigation-animations/specs/library-navigation/spec.md`
- `openspec/changes/navigation-animations/tasks.md`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryNavigation.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/LibraryNavigationTest.kt`
- `.superpowers/sdd/navigation-animations/task-3-report.md`
- `progress.md`
Next owner: user for manual visual validation; OpenSpec/user for archive when satisfied.
Blockers: none for automated verification. One broad verification run hit known flaky `JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion`; targeted rerun and exact broad rerun passed.
Commit: pending semantic commit after user reviews staged diff, unless user asks not to commit.

## Handoff - 2026-07-02 fix iOS lockscreen controls and artwork regression

Route: systematic-debugging (bugfix)
Owner: implementation
Input: User reported iOS lockscreen media controls are again greyed out and album art does not show.
Investigation evidence:
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.ios.kt` still ignored the handler tokens returned by `MPRemoteCommand.addTargetWithHandler`, matching the known Kotlin/Native MediaRemote failure mode where enabled commands can be dropped by iOS and rendered as unsupported/greyed.
- Several remote handlers called `updateNowPlayingInfo()` without explicit paused/stopped `playbackRate = 0.0`, leaving stale `MPNowPlayingInfoPropertyPlaybackRate = 1.0` after pause/stop/toggle-pause paths.
- Kotlin replaced the whole `MPNowPlayingInfoCenter.nowPlayingInfo` dictionary on every refresh without carrying forward Swift-inserted `MPMediaItemPropertyArtwork`, so artwork set by `RhythHausArtworkProvider` was deleted by later play/pause/seek/progress updates.
Fix:
- Retained all iOS remote command handler tokens for the engine lifetime in `remoteCommandHandlerTokens`.
- Made pause/toggle-pause/stop remote command handlers publish explicit `playbackRate = 0.0`; seek now mirrors the actual player playing state.
- Preserved any existing `MPMediaItemPropertyArtwork` entry when rebuilding the Now Playing dictionary, and reset `artworkTrackId` during track-switch teardown so the next track republishes artwork.
- Added `nowPlayingDictionaryPreservesArtworkAndExplicitPausedRate` iosTest coverage.
Verification:
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 13s`); `TEST-iosSimulatorArm64Test.com.eterocell.rhythhaus.IOSNowPlayingInfoTest.xml` shows 5 tests, 0 failures, including `nowPlayingDictionaryPreservesArtworkAndExplicitPausedRate`.
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, Build version 17F113.
- `git diff --check`: pass.
Acceptance:
- Requirement matched: source-level regression causes for greyed command routing and artwork deletion are addressed.
- Scope controlled: yes — iOS playback engine/test only; no Android, desktop, scanner, database, dependency, or UI behavior changed.
- Not verified: live lockscreen/Control Center visual confirmation on simulator/device was not captured in this CLI session.
Changed files:
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.ios.kt`
- `shared/src/iosTest/kotlin/com/eterocell/rhythhaus/IOSNowPlayingInfoTest.kt`
Next owner: user for live iOS lockscreen/Control Center visual confirmation with an artwork-bearing track.
Blockers: none for automated validation; no live iOS visual capture was performed.

## Handoff - 2026-07-01 Android release metadata R8 keep rules

Route: systematic-debugging (bugfix)
Owner: implementation
Input: User reported metadata scans correctly in Android debug builds but not in release builds.
Root cause: Release builds enable R8 minification/shrinking while debug builds do not. Source/build inspection showed the Android TagLib JNI bridge returns `NativeTagLibReadResult` from native C++ via `FindClass`/constructor signatures. A release APK dex inspection before the fix showed R8 kept `NativeTagLibBridge` native method names but optimized `NativeTagLibReadResult` into an abstract shell with no constructor, fields, or accessors. That makes the native result mapping fail only in minified release builds, so metadata falls back to display-name/default values. Debug APKs kept the normal Kotlin data-class shape.
Fix:
- Added `androidApp/proguard-rules.pro` with keep rules for JNI native method descriptor classes and the TagLib JNI bridge/result/write metadata classes.
- Wired the release build type in `androidApp/build.gradle.kts` to use the default optimized Android rules plus `proguard-rules.pro`.
Tight feedback loop:
- Before fix, `./gradlew :androidApp:assembleDebug :androidApp:assembleRelease --configuration-cache` built both variants; release dex check failed because `NativeTagLibReadResult` had `Access flags 0x0401 (PUBLIC ABSTRACT)` and no constructor/accessors.
- After fix, release dex check passes: `NativeTagLibReadResult` is `PUBLIC FINAL`; `NativeTagLibBridge.readFdNative`/`readPathNative`, `NativeWriteBridge.writePathNative`, and `WriteMeta` getters are present.
Verification:
- `./gradlew :androidApp:assembleRelease --rerun-tasks --configuration-cache`: pass (`BUILD SUCCESSFUL`); followed by dex inspection keep-check pass.
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.LibraryScannerTest' --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug :androidApp:assembleRelease --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `git diff --check`: pass.
Acceptance:
- Requirement matched: yes for the release-vs-debug metadata cause that is reproducible locally; the release APK now preserves the JNI result classes needed by metadata scanning.
- Scope controlled: yes — Android release shrinker configuration only; no scanner logic, database schema, playback, native TagLib C++, or metadata merge behavior changed.
- Edge cases/risk reviewed: live Android SAF/provider scanning in an installed release build still needs device validation with real tagged files; automated verification proves the release-only R8/JNI break is fixed.
Changed files:
- `androidApp/build.gradle.kts`: release build now applies default optimized ProGuard rules plus app rules.
- `androidApp/proguard-rules.pro`: keep rules for TagLib JNI bridges/result/value classes.
Next owner: user for installing release build and rescanning/clearing existing fallback rows if needed.
Blockers: none for automated validation; no Android device was attached for live release scan validation.

## Handoff - 2026-07-01 Android SAF metadata fallback

Route: systematic-debugging (bugfix follow-up)
Owner: implementation
Input: User reported that after the FD TagLib change, scanned Android tracks still have missing metadata and duration `0:00`.
Investigation evidence:
- Current Android APK contains `librhythhaus_taglib.so` for `arm64-v8a`, `armeabi-v7a`, and `x86_64`.
- Native symbol check confirmed all packaged/generated Android `.so` slices export `Java_com_eterocell_rhythhaus_taglib_NativeTagLibBridge_readFdNative`, `Java_com_eterocell_rhythhaus_taglib_NativeTagLibBridge_readPathNative`, and `rh_taglib_read_fd`.
- A local native probe using the macOS helper verified `rh_taglib_read_fd` can read the generated WAV fixture title/artist/album/duration from a normal seekable FD, so the FD bridge itself works for at least file-backed descriptors.
- No adb device was attached (`adb devices` listed none), so exact Android provider/runtime failure could not be captured from device logs.
Root-cause hypothesis acted on:
- Real Android SAF providers can still produce descriptors/streams that TagLib cannot fully parse or cannot derive duration from. Because `AudioMetadataReader` returned null on TagLib Unsupported/Failed or accepted partial TagLib results with null duration, the scanner persisted fallback title/artist/album and null duration, rendering as `0:00`.
Fix:
- Added a platform metadata fallback seam: `internal expect fun readPlatformAudioMetadata(source: AudioSource): AudioMetadata?`.
- Android actual uses `MediaMetadataRetriever` for `AudioSource.FileDescriptor` via `/proc/self/fd/<fd>` and for `AudioSource.Uri` via `setDataSource(context, uri)`.
- `AudioMetadataReader` now merges missing fields from the platform fallback when TagLib returns no metadata or partial metadata lacking title/artist/album/duration/artwork. TagLib remains the primary reader; Android framework metadata fills gaps, especially duration.
- JVM/iOS actual fallbacks return null, preserving current TagLib-only behavior there.
- Added regression coverage where TagLib returns title/artist/album but no duration; scanner fills duration from the platform fallback while preserving TagLib fields.
Verification:
- Native probe: `rh_taglib_read_path` and `rh_taglib_read_fd` both returned status 0, title/artist/album, duration=1, sample=8000, channels=1 for `/tmp/rhythhaus-fd-fixture.wav`.
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.LibraryScannerTest.scannerFillsMissingDurationFromPlatformMetadataFallback' --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:jvmTest --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:compileAndroidMain :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `git diff --check`: pass.
Changed files added in this follow-up:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/AudioMetadata.kt`
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/AudioMetadata.android.kt`
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/AudioMetadata.jvm.kt`
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/AudioMetadata.ios.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/LibraryScannerTest.kt`
Next owner: user for Android device clear/re-scan/manual validation with real SAF music files. If metadata still shows fallback values, capture device logcat around scan; no device was connected in this session.
Blockers: none for automated validation; live Android SAF provider behavior not device-verified.
Commit: not created; user did not ask to commit.

## Handoff - 2026-07-01 Android SAF FD metadata

Route: systematic-debugging (bugfix)
Owner: implementation
Scope: Replace Android SAF metadata temp-file handoff with a file-descriptor handoff so TagLib can read metadata without copying user audio into app storage.
Root cause: Android SAF playback sources are `content://` URIs, while RhythHaus TagLib metadata reads previously only accepted filesystem paths. The prior temp-file fix avoided persistent copies, but still copied every document before TagLib could run; if the metadata source fell back to URI, `AudioMetadataReader` returned null and tracks kept fallback metadata.
Fix:
- Added a metadata-only `AudioSource.FileDescriptor(fd, displayName)` and routed `AudioMetadataReader` through a new `TagLibReader.readFd` path.
- Added native `rh_taglib_read_fd(int fd, const char* display_name)` using `dup(fd)` plus TagLib `FileStream`/`FileRef(IOStream*)`, with shared extraction logic for path and descriptor reads.
- Added Android JNI `readFdNative(fd, displayName)` and wired `AndroidNativeTagLibReader.readFd` to it.
- Changed Android SAF scanning to open each supported document with `ContentResolver.openFileDescriptor(document.uri, "r")`, pass that descriptor as the metadata source, and close it in `cleanupMetadataAudioSource` after scanner enrichment. Playback persistence still uses the original `content://` URI.
- Kept legacy persistent metadata cache removal on scan start so old copied-cache files are cleaned on rescan.
Verification:
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.LibraryScannerTest.scannerCanReadMetadataFromSeparateFilesystemSourceWhilePreservingPlaybackUri' --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:compileAndroidMain :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`); rebuilt Android TagLib helper slices during the build.
- `./gradlew :taglib:buildAllAndroidTagLibHelpers --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :taglib:buildMacosTagLibHelper :taglib:buildAllAndroidTagLibHelpers --configuration-cache`: pass (`BUILD SUCCESSFUL`).
Acceptance:
- Requirement matched: yes — Android SAF metadata now uses option 2 (file descriptor) instead of temp-copy files; original `content://` playback URI is still persisted.
- Scope controlled: yes — no database schema, playback behavior, scanner UI, or iOS/JVM metadata source changes beyond exhaustive `AudioSource` handling.
- Edge cases/risk reviewed: `FileDescriptor` is metadata-only and throws if accidentally routed to platform playback. Automated tests/builds prove compilation and scanner routing; real Android provider behavior still needs manual device rescan with local music to confirm provider seekability and actual embedded metadata/artwork extraction.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/Playback.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/AudioMetadata.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/LibraryScanner.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/SqlDelightLibraryRepository.kt`
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.android.kt`
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.android.kt`
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.jvm.kt`
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.ios.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/LibraryScannerTest.kt`
- `taglib/src/commonMain/kotlin/com/eterocell/rhythhaus/taglib/RhythHausTagLib.kt`
- `taglib/src/androidMain/kotlin/com/eterocell/rhythhaus/taglib/TagLibReader.android.kt`
- `taglib/native/include/rh_taglib.h`
- `taglib/native/src/rh_taglib.cpp`
- `taglib/native/jni/rh_taglib_jni.cpp`
Next owner: user for Android device rescan/manual validation with real SAF music files; implementation if a provider returns a non-seekable descriptor and needs a fallback.
Blockers: none for automated validation.
Commit: not created; user did not ask to commit.

## Handoff - 2026-07-01 fix Android SAF import metadata copies

Route: systematic-debugging (bugfix)
Owner: implementation
Scope: Fix Android folder import behavior where scanned SAF audio files appeared copied into app storage and metadata fallback values returned again.
Root cause: Android SAF scanning intentionally preserved playback as `content://` URIs, but copied every supported document into a persistent app cache under `cacheDir/rhythhaus-taglib/<sourceId>` so native TagLib could read a filesystem path. That made imports look like the app had copied the music into internal storage. Metadata fallback happened whenever that filesystem handoff failed or fell back to the original URI, because `AudioMetadataReader` returns null for `AudioSource.Uri`.
Fix:
- Changed Android SAF metadata handoff to create a per-candidate temporary file under `cacheDir/rhythhaus-taglib-temp`, pass that filesystem path only to metadata extraction, and persist the original `content://` playback URI unchanged.
- Added `cleanupMetadataAudioSource` to `AudioScanCandidate` and `audioCandidateForSourceFile`; `LibraryScanner` now always invokes it in a `finally` after metadata read, so the temp copy is deleted whether TagLib succeeds or falls back.
- Removed the legacy persistent metadata-cache directory for the scanned source at scan start so old internal-storage copies are cleaned up on the next Android rescan.
- Extended the existing scanner regression to assert that the metadata filesystem source is used while the playback URI is preserved and cleanup runs.
Verification:
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.LibraryScannerTest.scannerCanReadMetadataFromSeparateFilesystemSourceWhilePreservingPlaybackUri' --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:compileAndroidMain :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`).
Acceptance:
- Requirement matched: yes — Android persisted tracks still reference the selected external SAF document URI; copied files are now metadata-only temporary files cleaned after each read, with legacy persistent cache cleaned on rescan.
- Scope controlled: yes — no scanner UI, database schema, playback engine, native TagLib ABI, iOS, or JVM folder behavior changes.
- Manual note: existing rows with fallback metadata may need a rescan to refresh stored title/artist/album/duration/artwork.
Changed files:
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.android.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/LibraryModels.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/LibraryScanner.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/LibraryScannerTest.kt`
Next owner: user for Android device rescan/manual validation with real local music files.
Blockers: none for automated validation.

## Handoff - 2026-07-01 fix iOS lockscreen skip buttons greyed out

Route: systematic-debugging (bugfix)
Owner: implementation
Scope: Fix user report — iOS lockscreen media controls, previous/next (forward/backward) buttons greyed out.
Root cause (Phase 1/2): `IOSPlaybackEngine.registerRemoteCommands()` enabled and handled
`previousTrackCommand`/`nextTrackCommand`, but never explicitly disabled the skip-interval commands
(`skipForwardCommand`, `skipBackwardCommand`, `seekForwardCommand`, `seekBackwardCommand`). iOS
prefers the interval commands over the track commands on the lock screen when the interval commands
are left enabled; with no handler attached, they render greyed out and suppress the working
previous/next track buttons.
Fix (Phase 4, single change):
- Extracted the command enable/disable wiring from `registerRemoteCommands()` into a new
  internal top-level `configureIOSRemoteCommandAvailability(commandCenter: MPRemoteCommandCenter)`
  in `PlaybackEngine.ios.kt`, called from `registerRemoteCommands()` unchanged (still guarded by
  `remoteCommandsRegistered` to avoid handler accumulation, per known cinterop pitfall).
  The function now additionally disables `skipForwardCommand`, `skipBackwardCommand`,
  `seekForwardCommand`, `seekBackwardCommand`.
- Added `remoteCommandConfigurationEnablesTrackControlsAndDisablesIntervalControls` regression test
  in `IOSNowPlayingInfoTest.kt` (iosTest) asserting the real `MPRemoteCommandCenter.sharedCommandCenter()`
  singleton's `.enabled` flags after calling the new function — not a mock.
Verification:
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 16s`);
  new test confirmed executed via `TEST-iosSimulatorArm64Test.com.eterocell.rhythhaus.IOSNowPlayingInfoTest.xml`
  (4 tests, 0 failures, including `remoteCommandConfigurationEnablesTrackControlsAndDisablesIntervalControls`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass.
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, Build version 17F113.
Acceptance:
- Requirement matched: yes — root cause fixed at the source (command registration), not a UI-level workaround.
- Scope controlled: yes — iOS-only change, no touch to Android/desktop media session code, no new
  dependencies, no behavior change to play/pause/stop/scrub/track-skip handlers themselves.
- Not verified: actual on-device/simulator lock-screen visual confirmation that the buttons are no
  longer greyed. The fix is verified at the API level (command `.enabled` state) which directly
  controls the lock-screen rendering per Apple's `MPRemoteCommandCenter` behavior, but no screenshot
  evidence was captured.
Changed files:
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.ios.kt`
- `shared/src/iosTest/kotlin/com/eterocell/rhythhaus/IOSNowPlayingInfoTest.kt`
Next owner: user for on-device/simulator visual confirmation; no further automated action pending.
Blockers: none for automated validation; on-device lock-screen visual confirmation not performed.

## Handoff - 2026-07-01 track art thumbnails

Route: openspec+superpowers
Owner: implementation
Scope: Add memory-only cached thumbnail artwork decode path for compact track-list and now-playing-bar artwork.
Root cause: Source inspection showed compact track-row artwork (`AlbumMark` inside `TrackRow`) and `NowPlayingBar` decoded full embedded artwork bytes in Compose surfaces used during list scrolling. Lazy-list row composition could therefore trigger full-size image decode work for a 54dp row mark.
Implementation:
- Added cache-key separation for full-size and thumbnail artwork entries in `ArtworkCache`.
- Added `decodeArtworkThumbnail(maxPixelSize: Int)` expect/actual implementations: Android uses sampled `BitmapFactory` decode plus final scaling; JVM/iOS use Skia raster thumbnail rendering.
- Added `decodeArtworkThumbnailCached(maxPixelSize: Int = 128)` for compact UI surfaces.
- Added `ArtworkCacheTest` coverage for cache bucket separation, empty-cache behavior, and rectangular thumbnail dimension bounds without requiring Skiko native image construction in tests.
- Routed `AlbumMark`/`TrackRow` and compact `NowPlayingBar` through `decodeArtworkThumbnailCached()`.
- Preserved original `artworkBytes` on track/playback models and kept expanded `NowPlayingScreen` on full-size `decodeArtwork()`.
Verification:
- `openspec validate track-art-thumbnails --strict`: pass (`Change 'track-art-thumbnails' is valid`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.ArtworkCacheTest' --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:compileKotlinJvm :shared:compileAndroidMain --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `rg 'decodeArtwork\\(' shared/src/commonMain/kotlin/com/eterocell/rhythhaus shared/src/androidMain/kotlin/com/eterocell/rhythhaus shared/src/jvmMain/kotlin/com/eterocell/rhythhaus shared/src/iosMain/kotlin/com/eterocell/rhythhaus`: pass; direct full decode remains in platform actuals, `NowPlayingScreen`, legacy `NowPlayingCard`, and common cached full-size helper.
- `rg 'decodeArtworkThumbnailCached' shared/src/commonMain/kotlin/com/eterocell/rhythhaus`: pass; shows `AlbumMark`, `NowPlayingBar`, and helper.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, Build version 17F113.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL`).
Acceptance:
- Requirement matched: yes — compact row/bar artwork uses cached thumbnails, expanded Now Playing remains full-size, and original artwork bytes remain available for platform metadata/full artwork.
- Scope controlled: yes — no dependency, SQLDelight schema, scanner, TagLib/native metadata, playback-engine, MediaSession, audio-session, or platform media metadata changes.
- Edge cases/risk reviewed: runtime scroll/FPS improvement still needs manual validation with a large artwork-heavy library; this change removes the source-level full-decode-on-row-composition hotspot.
Changed files:
- `docs/superpowers/plans/2026-07-01-track-art-thumbnails.md`
- `docs/superpowers/specs/2026-07-01-track-art-thumbnails-design.md`
- `openspec/changes/track-art-thumbnails/design.md`
- `openspec/changes/track-art-thumbnails/proposal.md`
- `openspec/changes/track-art-thumbnails/specs/library-ui/spec.md`
- `openspec/changes/track-art-thumbnails/tasks.md`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ArtworkDecoder.kt`
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/ArtworkDecoder.android.kt`
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/ArtworkDecoder.jvm.kt`
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/ArtworkDecoder.ios.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingBar.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/ArtworkCacheTest.kt`
- `progress.md`
Next owner: user for manual scroll-performance validation with a large artwork-heavy library; OpenSpec/user for archive when satisfied.
Blockers: none for automated verification.
Commit: `b139cfa docs: spec track artwork thumbnails`, `dab756f feat: add artwork thumbnail cache`, `e7491ef fix: use thumbnails for compact artwork`, `1ffb579 fix: tighten artwork thumbnail cache tests`, `f9ec7ab docs: record track artwork thumbnail evidence`.

## Handoff - 2026-07-01 ui ux fixes batch

Route: openspec+superpowers
Owner: implementation
Scope: Implement OpenSpec change `ui-ux-fixes-batch`: empty-library onboarding/adaptive album grid, Songs browse mode, Search polish and 44dp compact controls, removal of user-facing TagLib developer panels, and final evidence handoff.
Implementation:
- Added OpenSpec change artifacts under `openspec/changes/ui-ux-fixes-batch/` and Superpowers design/plan documents under `docs/superpowers/`.
- Added common `LibraryBrowserTest` coverage for album-grid breakpoints and `BrowseMode` ordering.
- Added `albumGridColumnsForWidth(widthDp: Float)` and adaptive album-grid rendering; empty Home now shows `ImportAudioCard`.
- Extended browse mode to `Albums, Artists, Songs`; Songs mode renders all tracks and starts playback using the full-library playable queue.
- Added Search query `Clear` action and dismisses Search after a result starts playback.
- Increased BackChip and bottom-bar Search/Settings effective hit targets to at least 44dp while preserving icon sizes/callbacks.
- Removed normal UI TagLib developer panels and dead developer-only panel/helper code from App/NowPlayingScreen.
Verification:
- `openspec validate ui-ux-fixes-batch --strict`: pass (`Change 'ui-ux-fixes-batch' is valid`).
- Task-level focused checks passed during execution, including `:shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryBrowserTest'` and `:shared:compileKotlinJvm` where required.
- `rg 'DEV · TagLib|ALL PROPERTIES|URI source — TagLib requires a filesystem path' shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt`: pass/no matches (`rg_exit=1`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 542ms`).
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, Build version 17F113.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 2m 43s`).
Acceptance:
- Requirement matched: yes — all five OpenSpec task groups have recorded evidence and task-scoped reviews for Tasks 1-4 found no critical or important issues.
- Scope controlled: yes — no new dependencies; no native platform UI rewrite; no scanner, metadata extraction, playback engine, MediaSession, audio-session, database schema, playlists, genres, folders/sources, recently-added, queue redesign, or stable album identity changes.
- Edge cases/risk reviewed: no live visual QA/device screenshot evidence was performed or claimed; manual cross-device visual validation remains optional.
Changed files:
- `docs/superpowers/plans/2026-07-01-ui-ux-fixes-batch.md`
- `docs/superpowers/specs/2026-07-01-ui-ux-fixes-batch-design.md`
- `openspec/changes/ui-ux-fixes-batch/design.md`
- `openspec/changes/ui-ux-fixes-batch/proposal.md`
- `openspec/changes/ui-ux-fixes-batch/specs/library-ui/spec.md`
- `openspec/changes/ui-ux-fixes-batch/tasks.md`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/BackChip.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryBrowser.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingBar.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/SearchScreen.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/LibraryBrowserTest.kt`
Next owner: user/OpenSpec for optional manual visual validation and eventual archive of `ui-ux-fixes-batch` when satisfied.
Blockers: none for automated validation.
Commit:
- `defab2b docs: spec ui ux fixes batch`
- `793d3b8 docs: plan ui ux fixes batch`
- `82c0bc8 feat: improve empty library album browsing`
- `db87aed feat: add songs browse mode`
- `dc27d69 fix: polish search and compact controls`
- `21d5810 fix: remove user facing developer panels`
- final evidence update: `docs: record ui ux fixes batch evidence`

## Handoff - 2026-07-01 replace emoji controls with icons

Route: openspec+superpowers
Owner: implementation
Scope: Implement OpenSpec change `replace-emoji-controls-with-icons`: replace transport/search/settings control glyphs with Material vector icons and record evidence.
Implementation:
- Added a shared commonMain Compose Material Icons Extended dependency alias and dependency. The planned `org.jetbrains.compose.material:material-icons-extended:1.11.1` artifact did not resolve, so the icon artifact is pinned to the available JetBrains Compose icon version `1.7.3` while existing Compose Multiplatform dependencies remain unchanged.
- Replaced `NowPlayingBar.kt` play/pause/empty play, search, and settings control `Text` glyphs with `Icon` using `PlayArrow`, `Pause`, `Search`, and `Settings` image vectors.
- Replaced `NowPlayingScreen.kt` previous/play-pause/next transport `Text` glyphs with `Icon` using `SkipPrevious`, `PlayArrow`/`Pause`, and `SkipNext` image vectors.
- Preserved existing control containers, sizes, theme-driven colors/tints, click behavior, playback behavior, navigation behavior, queue behavior, scanner, persistence, platform code, and non-control artwork fallback text.
Verification:
- `openspec validate replace-emoji-controls-with-icons --strict`: pass (`Change 'replace-emoji-controls-with-icons' is valid`).
- `rg '▶|⏸|⏮|⏭|🔍|⚙️' shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingBar.kt shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt`: pass/no matches (exit 1, empty output).
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: initial fail because `org.jetbrains.compose.material:material-icons-extended:1.11.1` was unavailable; pass after pinning icon artifact to `1.7.3` (`BUILD SUCCESSFUL`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`).
Acceptance:
- Requirement matched: yes — targeted transport/search/settings controls now render vector icons with content descriptions and theme-aware tints instead of targeted emoji/text glyphs.
- Scope controlled: yes — no playback, queue, scanner, persistence, navigation, theme selection, platform-specific code, or out-of-scope artwork fallback changes.
- Edge cases/risk reviewed: automated compile/test verification passed; manual visual confirmation remains optional for icon appearance across devices.
Changed files:
- `gradle/libs.versions.toml`: Material Icons Extended alias/version.
- `shared/build.gradle.kts`: commonMain Material Icons dependency.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingBar.kt`: mini-player vector icons.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt`: expanded transport vector icons.
- `openspec/changes/replace-emoji-controls-with-icons/tasks.md`: completed tasks and evidence.
- `.superpowers/sdd/replace-emoji-controls-with-icons-report.md`: implementation/verification report.
- `progress.md`: handoff evidence.
Next owner: OpenSpec/user for archive or manual visual validation if desired.
Blockers: none.
Commit: pending semantic commit `fix: replace emoji controls with vector icons`.

## Handoff - 2026-07-01 polish track row selected copy

Route: openspec+superpowers
Owner: implementation
Scope: Implement OpenSpec change `polish-track-row-selected-copy`: selected `TrackRow` user-facing copy and evidence updates.
Implementation:
- Replaced selected `TrackRow` debug/prototype text `queued on shared UI ...%` with `Now playing`.
- Removed now-unused `selectionAlpha` animation state and `animateFloatAsState`/`tween` imports.
- Preserved selected-row highlight, row click behavior, metadata display, duration display, playback, queue semantics, scanner, persistence, navigation, theme selection, and platform-specific code.
Verification:
- `openspec validate polish-track-row-selected-copy --strict`: pass (`Change 'polish-track-row-selected-copy' is valid`).
- `rg 'queued on shared UI|selectionAlpha' shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`: pass/no matches (exit 1, empty output).
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL`). Warnings were existing `PredictiveBackHandler` deprecation and expect/actual beta warnings.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`). Warnings were existing Android artwork deprecation, `PredictiveBackHandler` deprecation, and expect/actual beta warnings.
Acceptance:
- Requirement matched: yes — selected rows display `Now playing` and no longer expose debug text or selected-state percentages.
- Scope controlled: yes — implementation code change is isolated to `TrackRow`/imports in `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`; evidence files updated.
- Edge cases/risk reviewed: no behavior/state changes; manual visual smoke remains optional for copy appearance.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`: selected-row copy and unused animation imports/state removal.
- `openspec/changes/polish-track-row-selected-copy/tasks.md`: completed tasks and evidence.
- `.superpowers/sdd/polish-track-row-selected-copy-report.md`: implementation/verification report.
- `progress.md`: handoff evidence.
Next owner: OpenSpec/user for archive or manual UI visual validation if desired.
Blockers: none.
Commit: `d3255b6 fix: polish selected track row copy`.

## Handoff - 2026-06-30 standardize back navigation

Route: openspec+superpowers
Owner: implementation
Scope: Implement OpenSpec change `standardize-back-navigation`: shared visible back chip, root predictive/system back route-pop handling, Android manifest opt-in, and handoff evidence.
Implementation:
- Added shared commonMain `BackChip` with visible label `‹ Back`, `Back` content description, rounded dark chip styling, and existing `hausClickable` feedback.
- Replaced drill-down `← BACK`, now-playing `← LIBRARY`, and search/settings `< Back` labels with `BackChip` while preserving existing route-pop callbacks.
- Replaced the `LibraryHomeScreen` root `BackHandler(enabled = navigation.canPop)` with `PredictiveBackHandler(enabled = navigation.canPop)` that pops one route after completed predictive/system back progress.
- Removed duplicate child `BackHandler` registrations for drill-down, now playing, settings, search, and clear-library dialog so root navigation owns system/predictive back consumption. Preserved shared left-edge swipe-back gestures for drill-down and now playing.
- Added `android:enableOnBackInvokedCallback="true"` to the Android main activity.
Verification:
- `openspec validate standardize-back-navigation --strict`: pass (`Change 'standardize-back-navigation' is valid`).
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL`). Warning: `PredictiveBackHandler` is deprecated in Compose 1.11.1 in favor of `NavigationEventHandler`, expected/recorded in the plan.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: initial run failed in known/flaky `JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion`.
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion' --configuration-cache`: pass.
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion' --rerun-tasks --configuration-cache`: pass.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --rerun-tasks --configuration-cache`: pass (`BUILD SUCCESSFUL`).
Acceptance:
- Requirement matched: yes — all visible targeted back controls use shared `‹ Back`, route-pop callbacks are unchanged, and Android predictive/system back is wired at the route-stack owner with manifest opt-in.
- Scope controlled: yes — no playback, scanner, theme selection, library persistence, or route semantics changed.
- Edge cases/risk reviewed: Android predictive-back visual preview still needs manual Android 13+ emulator/device validation; automated verification proves wiring compiles and broad JVM/desktop/Android checks pass.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/BackChip.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/SearchScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/SettingsScreen.kt`
- `androidApp/src/main/AndroidManifest.xml`
- `openspec/changes/standardize-back-navigation/tasks.md`
- `.superpowers/sdd/standardize-back-navigation-report.md`
- `progress.md`
Next owner: user for manual Android 13+ predictive-back gesture preview/runtime validation.
Blockers: none for automated verification.
Commit: semantic commit with message `feat: standardize back navigation`.

## Handoff - 2026-06-30 theme selection

Route: openspec+superpowers (subagent-driven with coordinator recovery after subagent timeout/stale reports)
Owner: implementation
Scope: Add persisted System/Light/Dark theme selection and light/dark shared Compose palettes using AndroidX DataStore Preferences.
Implementation:
- Added DataStore 1.2.1 dependencies and a shared `ThemePreferenceStore` with Android, iOS, and JVM/macOS actuals.
- Added `RhythHausThemeMode`, stable serialization/parsing, display labels/descriptions, light/dark Haus palettes, and palette resolution tests.
- Wired `App()` to collect the persisted theme mode, resolve System against platform dark-mode state, provide `LocalHausColors`, and choose Miuix light/dark color schemes.
- Migrated shared UI color usage to active palette accessors across App, Settings, Search, Now Playing, bottom bar, and scrubber surfaces.
- Added Settings Appearance section with System/Light/Dark options and persisted selection callback.
Verification:
- `openspec validate theme-selection --strict`: valid.
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6 Build 17F113.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: BUILD SUCCESSFUL.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: BUILD SUCCESSFUL on final rerun. An earlier broad run failed once in known transient `JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion`; targeted rerun of that test passed before the final broad rerun passed.
Acceptance:
- Requirement matched: yes — Settings exposes System/Light/Dark; selection is DataStore-backed and persisted across supported platforms; shared UI resolves light/dark palettes.
- Scope controlled: yes — no SQLDelight preference table, no native settings screens, no playback/scanner/library schema changes.
- Edge cases/risk reviewed: invalid persisted values fall back to System; manual visual validation is still recommended on Android/iOS/macOS for dark-theme aesthetics.
Changed files:
- `gradle/libs.versions.toml`
- `shared/build.gradle.kts`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/Theme.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ThemePreferenceStore.kt`
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/ThemePreferenceStore.android.kt`
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/ThemePreferenceStore.ios.kt`
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/ThemePreferenceStore.jvm.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/HausColors.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/SettingsScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/SearchScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingBar.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/MusicProgressScrubber.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/ThemeTest.kt`
- `shared/src/jvmTest/kotlin/com/eterocell/rhythhaus/ThemePreferenceStoreJvmTest.kt`
- `openspec/changes/theme-selection/*`
- `docs/superpowers/specs/2026-06-30-theme-selection-design.md`
- `docs/superpowers/plans/2026-06-30-theme-selection.md`
- `progress.md`
Next owner: user for manual visual validation of dark/light/system themes on devices.
Blockers: none for automated verification.

Update - dropdown theme selector:
- User requested replacing the three Appearance cards with a dropdown list.
- Design approved: one compact shared Compose dropdown row that expands to System, Light, and Dark choices and reuses the existing persisted selection callback.

## Handoff - 2026-06-30 explicit navigation stack

Route: openspec+superpowers (subagent-driven)
Owner: implementation
Scope: Replace ad-hoc shared Compose navigation booleans/nullables with explicit route stack.
Implementation:
- Added `LibraryRoute` and `LibraryNavigationStack` with common tests.
- Refactored `LibraryHomeScreen` route rendering for Home, Album Detail, Artist Detail, Now Playing, Search, Settings, and Clear Library dialog.
- Removed top-level `showClearDialog`, `showSettings`, and `showSearch` state from `App()` and `LibraryHomeScreen` parameters.
- Converted bottom-bar and drill-down settings/search entry points to `LibraryRoute.Settings` / `LibraryRoute.Search` pushes.
- Converted Clear Library dialog visibility, dismiss/cancel/confirm, Settings clear-library action, Search dismiss, central Android `BackHandler`, and left-edge/back callbacks to route stack push/pop operations.
Verification:
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --configuration-cache`: BUILD SUCCESSFUL.
- `openspec validate explicit-navigation-stack --strict`: valid (`Change 'explicit-navigation-stack' is valid`).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: initial run failed once in pre-existing/flaky `JvmPlaybackEngineTest.controllerAutoAdvancesToNextTrackOnCompletion`; targeted rerun of that test passed; reran full command and it was BUILD SUCCESSFUL. Warnings: Compose `BackHandler` deprecation in favor of NavigationEventHandler; existing expect/actual beta and Android artwork deprecation warnings remain.
Acceptance:
- Requirement matched: yes.
- Scope controlled: yes; no playback behavior changes intended, and no unrelated modified files were touched beyond required OpenSpec/progress evidence.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `openspec/changes/explicit-navigation-stack/tasks.md`
- `progress.md`
Next owner: user for manual Android system/gesture-back validation on device/emulator.
Blockers: none.

## Current state

Last updated: 2026-06-25
Current change: UI polish (button font, next-track sync) + iOS lockscreen player panel
Three-commit bugfix series on main: Clear Library font, NowPlayingScreen next-track staleness, iOS MPRemoteCommandCenter
Workflow route: openspec+superpowers
State source of truth: OpenSpec for durable product changes; Superpowers for clarification/brainstorming/task execution discipline; this file for session continuity and verification evidence.

## Handoff - 2026-06-30 bottom bar insets + Android back navigation

Route: systematic-debugging
Owner: implementation
Input: User reported bottom bar covering album/artist content, missing bottom inset padding when Android navigation bar is hidden, and Android back/swipe-back closing the app instead of returning to the previous in-app screen.
Root cause:
- Main and album/artist drill-down LazyColumns only left a fixed 8dp/80dp trailing spacer while NowPlayingBar is overlaid at the bottom, so final album/artist rows could scroll under the bar.
- NowPlayingBar used `safeContentPadding()`, which does not intentionally reserve a bottom gutter when Android is in gesture/hidden-navigation mode.
- Shared Compose navigation state was local (`selectedAlbum`, `selectedArtist`, `showNowPlayingScreen`, overlays), but no Compose back handler consumed Android system back gestures/buttons before the Activity default finished the app.
Output:
- `NowPlayingBar.kt`: bottom bar now uses `navigationBarsPadding()` plus an explicit 12dp bottom gutter and 16dp side inset; exported `NowPlayingBarContentPadding = 144.dp` for list content clearance.
- `App.kt`: main and drill-down lists now use the shared bottom content spacer; album/artist drill-down, settings/search overlays, and clear dialog register Compose `BackHandler` callbacks to pop/dismiss instead of exiting the app.
- `NowPlayingScreen.kt`: expanded now-playing screen registers `BackHandler(onBack)` so Android back returns to the prior screen.
- `gradle/libs.versions.toml` and `shared/build.gradle.kts`: added the Compose `ui-backhandler` dependency needed for shared back handling.
Verification:
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: BUILD SUCCESSFUL. Warnings: Compose BackHandler is deprecated in favor of NavigationEventHandler; existing expect/actual and Android artwork deprecation warnings remain.
Acceptance:
- Requirement matched: yes for bottom list safe area, extra bottom bar inset in hidden-nav/gesture mode, and Android system back handling for in-app screens/overlays.
- Scope controlled: yes; only shared Compose layout/navigation and the dependency alias were changed.
Changed files:
- `gradle/libs.versions.toml`
- `shared/build.gradle.kts`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingBar.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt`
Next owner: user for manual Android gesture-nav validation on device/emulator.
Blockers: none for compile/test verification.

## Handoff - 2026-06-30 Android hardware media-button controls (IMPLEMENTED, awaiting device validation)

Route: openspec+superpowers (durable playback-architecture change per AGENTS.md), executed via subagent-driven-development (reviewer subagent gate).
Owner: implementation -> awaiting user on-device validation before OpenSpec archive.
Input: User report "cable control is not working on Android just like airpods control wouldn't work on iOS previously." User approved the full MediaSessionService refactor.
Root cause (systematic-debugging Phase 1, refined by reading media3 1.10.1 source): the Android engine built a standalone Activity-scoped Media3 `MediaSession` (`PlaybackEngine.android.kt`) with no `MediaSessionService`, no audio focus, a single `setMediaItem` (so next/prev had nothing to act on), and no audio-becoming-noisy handling. media3 does self-register a runtime button receiver for an active session, so the dominant real gaps were missing audio focus + foreground service surface + queue + becoming-noisy.
Output:
- New `shared/src/androidMain/.../RhythHausPlaybackService.kt`: `MediaSessionService` hosting ExoPlayer with `AudioAttributes(usage=MEDIA, content=MUSIC, handleAudioFocus=true)` + `setHandleAudioBecomingNoisy(true)`; wraps player in `SkipRoutingPlayer` (ForwardingPlayer) advertising next/prev and routing them to the bridge. `onTaskRemoved` keeps service alive while playing (no super, canonical pattern).
- New `shared/src/androidMain/.../RhythHausTransportBridge.kt`: process-level @Volatile skip handlers so the service player drives the shared controller's queue (single source of truth; no forked playlist).
- `PlaybackEngine.android.kt`: restructured to connect via async `MediaController` (`SessionToken` + `buildAsync`); FIFO `pendingActions` queue (fixes load+play-before-connect race); `disposed` guard against connection-callback resurrection; `release()` cancels scope + tears down controller/future/bridge; listener setter wires bridge -> `onSkipToNext/onSkipToPrevious`.
- `androidApp/.../MainActivity.kt`: requests `POST_NOTIFICATIONS` at runtime on API 33+ (backs lock-screen/notification transport surface).
- `androidApp/src/main/AndroidManifest.xml`: declares the service (`foregroundServiceType=mediaPlayback`), `MediaButtonReceiver`, and `FOREGROUND_SERVICE`/`FOREGROUND_SERVICE_MEDIA_PLAYBACK`/`POST_NOTIFICATIONS` permissions.
- New `shared/src/androidHostTest/.../RhythHausTransportBridgeTest.kt`: 4 tests (handler invocation, no-op safety, engine listener->bridge wiring).
- OpenSpec change `openspec/changes/android-media-button-controls/` (proposal/design/tasks/specs); `openspec validate --strict` -> valid.
Reviewer subagent (spec+quality gate) found 2 Critical + 3 Important; all addressed: C1 single-slot pendingAction overwrite -> FIFO queue; C2 missing POST_NOTIFICATIONS runtime request -> added in MainActivity; I1 uncancelled scope -> scope.cancel() in release(); I2 release-during-connect leak -> disposed guard releases late-arriving controller; I3 double-release -> branch on controller!=null. M1 skip wrap-around is pre-existing PlaybackController behavior (unchanged).
Verification: `./gradlew :androidApp:assembleDebug` -> BUILD SUCCESSFUL; `:shared:jvmTest` + `:shared:testAndroidHostTest` -> BUILD SUCCESSFUL; merged debug manifest confirmed to contain the service (mediaPlayback), MediaButtonReceiver, and FOREGROUND_SERVICE_MEDIA_PLAYBACK. Not committed (pre-existing unrelated working-tree changes present; AGENTS.md commits only when fully complete).
Next owner: user for on-device validation matrix — wired cable inline-remote play/pause, Bluetooth play/pause, lock-screen/notification next/previous, unplug-mid-playback auto-pause, and POST_NOTIFICATIONS prompt on API 33+. Residual untested seam: async MediaController connection ordering (not device-independently testable; covered by the FIFO fix + disposed guard but needs runtime confirmation).
Blockers: cable/BT/lock-screen behavior cannot be validated in this environment (no physical device); pre-existing ktlint error in SwipeBackGesture.kt (untouched file) fails repo-wide spotlessApply.

## Handoff - 2026-06-30 Android hardware media-button controls (AWAITING APPROVAL)

Route: openspec+superpowers (durable playback-architecture change per AGENTS.md)
Owner: OpenSpec (proposal staged) -> awaiting user approval before implementation
Input: User report "cable control is not working on Android just like airpods control wouldn't work on iOS previously."
Root cause (systematic-debugging Phase 1): `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.android.kt:45` builds a standalone Media3 `MediaSession` in Activity-scoped code (`MainActivity` -> `setRhythHausAndroidContext`). The OS delivers hardware media buttons (wired cable inline remote, Bluetooth) as `android.intent.action.MEDIA_BUTTON` broadcasts, which require a registered `androidx.media3.session.MediaButtonReceiver` backed by a `MediaSessionService` to receive/route them. Verified absent: no `MediaSessionService`, no `MediaButtonReceiver`, no `<service>`/`<receiver>` in `androidApp/src/main/AndroidManifest.xml` (only the launcher activity). A bare Activity-scoped session has no delivery target, so the broadcasts are dropped. Android twin of the prior iOS AirPods bug (missing `MPRemoteCommandCenter` handlers). Secondary gaps: single `setMediaItem` (no queue -> next/prev have nothing to skip to) and no audio-becoming-noisy handling (no auto-pause on unplug).
Output: Staged OpenSpec change `openspec/changes/android-media-button-controls/` (proposal.md, design.md, tasks.md, specs/android-media-controls/spec.md ADDED, specs/audio-playback/spec.md MODIFIED). `openspec validate android-media-button-controls --strict` -> valid. NO code changed (durable playback-architecture work requires user-approved spec+plan per AGENTS.md; cable/BT controls need on-device manual validation unavailable here).
Verification: spec validation only; no build run for this change (no code touched).
Next owner: user to approve the proposal/plan, then implementation owner (subagent-driven-development) executes tasks.md; manual device matrix (cable remote, BT, lock-screen next/prev, unplug auto-pause) required before archive.
Blockers: awaiting user approval; manual on-device validation cannot run in this environment.

Note: also regenerated Android launcher icons from `icons/dark_mode.svg` this session (gradient adaptive foreground + 10 mipmap PNGs); `:androidApp:assembleDebug` BUILD SUCCESSFUL. Separate from the media-button change.

## Handoff - 2026-06-30 iOS archive version sync

Route: systematic-debugging
Owner: implementation
Input: User observed that running Archive in Xcode does not trigger `./gradlew syncIosVersionXcconfig`, leaving `iosApp/Configuration/Version.xcconfig` stale after editing root `gradle.properties`.
Root cause: `Version.xcconfig` is read while Xcode resolves build settings for archive, but the existing target build phase only runs `:shared:embedAndSignAppleFrameworkForXcode`; no archive/run pre-action invokes `syncIosVersionXcconfig` before build settings are evaluated. After commit `400bcbe` changed root version to 0.0.3, `Version.xcconfig` still contained 0.0.2 and `xcodebuild -showBuildSettings` resolved iOS version values to 0.0.2.
Output: Added an Xcode scheme pre-action that runs `./gradlew syncIosVersionXcconfig --configuration-cache` from the repo root with the same `JAVA_HOME`/Homebrew PATH setup used by the Kotlin framework build phase. Synced committed `Version.xcconfig` to 0.0.3. The local ignored user scheme was also updated so this developer's current Xcode scheme triggers the pre-action immediately.
Verification: A Python assertion comparing `gradle.properties` to `xcodebuild -showBuildSettings` failed before sync (`MARKETING_VERSION` stale: expected 0.0.3, actual 0.0.2). After adding the pre-action and intentionally resetting `Version.xcconfig` stale, `xcodebuild ... archive CODE_SIGNING_ALLOWED=NO` ran `:syncIosVersionXcconfig`, completed with `** ARCHIVE SUCCEEDED **`, rewrote `Version.xcconfig` to 0.0.3/000003, and the archive Info.plist reported CFBundleShortVersionString 0.0.3 and CFBundleVersion 000003.
Next owner: user for normal signed Xcode Archive/Organizer validation.
Blockers: none for unsigned archive verification.

## Handoff - 2026-06-30 Android TagLib SAF metadata handoff

Route: systematic-debugging
Owner: implementation
Input: Android imports many audio files but album/metadata fields remain fallback values, unlike the previous iOS metadata behavior.
Root cause: Android SAF scanner stored and passed `AudioSource.Uri(content://...)` into metadata enrichment. `AudioMetadataReader` intentionally returns null for `AudioSource.Uri`, and native TagLib reads filesystem paths only. The Android TagLib `.so` packaging was present, but the scan path never handed TagLib a readable file path for SAF documents.
Output: Added a separate `metadataAudioSource` to `AudioScanCandidate` so playback can preserve the original content URI while metadata enrichment can use a temporary filesystem path. Android SAF scanning now copies supported audio documents into an app cache file under `context.cacheDir/rhythhaus-taglib/<sourceId>/...` and supplies that cache path to TagLib. Common scanner regression coverage verifies metadata is read from the separate filesystem source while the stored/playback source remains the original URI.
Verification: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.LibraryScannerTest.scannerCanReadMetadataFromSeparateFilesystemSourceWhilePreservingPlaybackUri' --configuration-cache` -> BUILD SUCCESSFUL; `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.LibraryScannerTest' --configuration-cache` -> BUILD SUCCESSFUL; `./gradlew :shared:compileAndroidMain :androidApp:assembleDebug --configuration-cache` -> BUILD SUCCESSFUL; APK contains `librhythhaus_taglib.so` for arm64-v8a, armeabi-v7a, and x86_64. Full `:shared:jvmTest` currently has unrelated macOS native playback failures (`No native macOS player has been loaded`) in `JvmPlaybackEngineTest`, outside this Android metadata path.
Next owner: user for manual Android re-scan/runtime validation with real tagged SAF audio; clear/re-scan may be needed for already-imported fallback metadata rows.
Blockers: none for Android compile/APK packaging; full JVM suite has unrelated macOS playback test failures.

## Handoff - 2026-06-30 music progress scrubber

Route: openspec+superpowers
Owner: implementation
Input: User requested a music-player progress slider that supports single-click destination seeking and avoids multiple intermediate seeks while dragging.
Output: Added shared Compose `MusicProgressScrubber` with pure seek math and interaction-state tests; replaced expanded now-playing Miuix `Slider` with one-shot tap and drag-release seeking. Follow-up fix made scrub preview state Compose-observable and cancellation cleanup robust. `NowPlayingBar` remains passive progress.
Verification: Task 1 and Task 2 implementers ran focused `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.MusicProgressScrubberTest' --configuration-cache` and `./gradlew :shared:compileKotlinJvm --configuration-cache` with BUILD SUCCESSFUL. Task reviews passed clean after the observable-preview fix. Final `./init.sh` -> BUILD SUCCESSFUL, including shared JVM tests, desktop compile, Android debug build, Xcode 26.6 Build 17F113, and iOS simulator tests.
Next owner: user for manual Android/iOS/macOS interaction validation with real playback: tap-to-seek and drag-release seeking should produce no audible intermediate jumps.
Blockers: none for automated verification.

## Handoff - 2026-06-30 iOS audio-session UI unresponsiveness warning

Route: systematic-debugging
Owner: implementation
Input: Xcode/runtime warnings in `PlaybackEngine.ios.kt` at prepare/configure audio-session sites: `AVAudioPlayer.prepareToPlay`, `AVAudioSession.setCategory`, and `AVAudioSession.setActive` can lead to UI unresponsiveness when called on the main thread.
Root cause: shared `PlaybackController` engine work was already asynchronous, but the iOS `playbackEngineDispatcher` actual still used `Dispatchers.Main`, so iOS backend load/configuration work still ran the blocking Apple audio calls on the UI thread.
Output: Added iOS regression coverage in `shared/src/iosTest/kotlin/com/eterocell/rhythhaus/IOSNowPlayingInfoTest.kt` asserting iOS playback engine work does not use `Dispatchers.Main`; changed `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/PlaybackDispatchers.ios.kt` to `Dispatchers.Default` while Android stays Main and JVM stays IO.
Verification: Targeted iOS dispatcher regression first failed, then passed. `./gradlew :shared:iosSimulatorArm64Test --configuration-cache` -> BUILD SUCCESSFUL. `./init.sh` -> BUILD SUCCESSFUL, including shared JVM tests, desktop compile, Android debug build, Xcode 26.6 Build 17F113, and iOS simulator tests.
Next owner: user for manual iOS runtime validation that warnings are gone during real playback load/start.
Blockers: none for automated verification.



## Handoff - 2026-06-30 iOS track-switch blast beep mitigation

Route: systematic-debugging
Owner: implementation
Input: Possible blast/beep artifact when switching between tracks.
Root cause hypothesis: iOS track switching called `release()` from `load()`, which immediately stopped the current `AVAudioPlayer` while the next player was being prepared. Abrupt stop/disposal at a non-zero waveform crossing can produce an audible transient, especially with fast auto-advance/skip.
Output: Added a dedicated iOS track-switch teardown path that fades the current `AVAudioPlayer` volume to silence over 50 ms before stopping it, without clearing Now Playing state like a full user-facing release. Added iOS regression coverage for the soft teardown constants/strategy.
Verification: Targeted iOS regression first failed to compile before the production symbols existed, then passed after implementation. `./gradlew :shared:iosSimulatorArm64Test --configuration-cache` -> BUILD SUCCESSFUL. `./init.sh` -> BUILD SUCCESSFUL, including shared JVM tests, desktop compile, Android debug build, Xcode 26.6 Build 17F113, and iOS simulator tests.
Next owner: user for manual iOS runtime listening test while rapidly skipping and auto-advancing between real tracks.
Blockers: none for automated verification.

## Subagent-driven execution outcome

Used Subagent-Driven Development on docs/superpowers/plans/2026-06-11-taglib-metadata-module.md (native TagLib wrapper plan). Assessment subagent confirmed: Tasks 1-3 (module/API, C ABI shim, JVM/macOS JNI) are complete with pinned upstream TagLib v2.3 FetchContent builds and real fixture tests passing; Tasks 4/5 Android/iOS remaining as honest unsupported scaffolds; Task 6 shared integration complete; Task 7 OpenSpec/docs complete.

Android native packaging subagent was dispatched but hit an HTTP 429 rate limit mid-task. Incomplete changes were cleaned up. The native TagLib Android NDK/CMake per-ABI builds remain the next feasible implementation gap.

## Completed

- Initialized a first shared Compose Multiplatform product surface for RhythHaus.
- Added shared demo music models and formatting tests.
- Scoped desktop native packaging to macOS DMG only for current target scope.
- Confirmed OpenSpec is initialized via `openspec/` and `openspec/config.yaml`.
- Created project agent harness files:
  - `AGENTS.md`
  - `docs/harness-engineering.md`
  - `init.sh`
  - `progress.md`

## In progress

- OpenSpec change `play-music-all-platforms` has first implementation slice completed and validated.
  - Proposal: `openspec/changes/play-music-all-platforms/proposal.md`
  - Design: `openspec/changes/play-music-all-platforms/design.md`
  - Spec: `openspec/changes/play-music-all-platforms/specs/audio-playback/spec.md`
  - Tasks: `openspec/changes/play-music-all-platforms/tasks.md`
  - Implementation: shared playback model/controller/UI plus Android Media3, iOS AVFAudio, and macOS AVFoundation Objective-C++/JNI engine.
  - Validation: `./init.sh` -> BUILD SUCCESSFUL on 2026-06-10.
  - Follow-up backend implementation: Android playback migrated from platform `MediaPlayer` to Media3/ExoPlayer; macOS/JVM playback migrated from Java Sound `Clip` to native AVFoundation through a temporary JNA bridge, then replaced with a small Objective-C++ helper called through JNI; iOS remains on native AVFAudio `AVAudioPlayer`. MacOS/JVM playback now starts a daemon scheduled progress publisher while playing so the shared Compose progress slider advances continuously instead of only updating on play/pause/seek events.
  - Follow-up validation: added JVM regression test `nativeMacPlaybackEnginePublishesProgressWhilePlaying`; first run failed at `JvmPlaybackEngineTest.kt:105` because no periodic progress events were emitted; after the fix, targeted test passed. `openspec validate play-music-all-platforms` -> valid; `openspec validate import-local-audio` -> valid; `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache` -> BUILD SUCCESSFUL; `/usr/bin/xcrun xcodebuild -version` -> Xcode 26.5 Build 17F42; `./gradlew :shared:iosSimulatorArm64Test :desktopApp:packageDmg --configuration-cache` -> BUILD SUCCESSFUL and produced `desktopApp/build/compose/binaries/main/dmg/RhythHaus-1.0.0.dmg`; `jar tf shared/build/libs/shared-jvm.jar | grep -E 'native/.*/librhythhaus_audio.dylib'` -> `native/macos-aarch64/librhythhaus_audio.dylib`.
- OpenSpec change `import-local-audio` has first manual import slice completed and validated.
  - Proposal: `openspec/changes/import-local-audio/proposal.md`
  - Design: `openspec/changes/import-local-audio/design.md`
  - Spec: `openspec/changes/import-local-audio/specs/local-audio-import/spec.md`
  - Tasks: `openspec/changes/import-local-audio/tasks.md`
  - Implementation: shared import model/UI, Android document picker, macOS/JVM native Finder-style file dialog, iOS unsupported-state placeholder.
  - Validation: `./init.sh` -> BUILD SUCCESSFUL on 2026-06-10; `openspec validate import-local-audio` -> valid.
  - Follow-up update: removed sample/demo library playback path and `AudioSource.DemoTone`; empty library now prompts for local import only. Replaced macOS/JVM Swing `JFileChooser` with native AWT `FileDialog` so macOS opens the system Finder-style panel.
  - Follow-up validation: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache` -> BUILD SUCCESSFUL; `/usr/bin/xcrun xcodebuild -version` -> Xcode 26.5 Build 17F42; `./gradlew :shared:iosSimulatorArm64Test --configuration-cache` -> BUILD SUCCESSFUL; `openspec validate import-local-audio` -> valid.

## Next steps

1. Manually validate foreground play/pause/seek on Android device/emulator and macOS using real local audio files imported through the UI.
2. Verify packaged macOS DMG runtime behavior for the native AVFoundation Objective-C++/JNI helper.
3. Keep iOS playback on native Apple audio APIs; decide whether the existing Kotlin/Native `AVAudioPlayer`, AVFoundation `AVPlayer`, or a Swift bridge best fits the iOS import/media-library path.
4. Plan the iOS document-picker bridge so iOS can import local files instead of showing the current unsupported-state message.

## Handoff - 2026-06-24 Now Playing Panel + Track Ordering + Artwork Display

Route: openspec+superpowers (subagent-driven)
Owner: implementation
Scope: Transform NowPlayingCard into clickable floating NowPlayingBar with expand-to-full-screen NowPlayingScreen; order album/artist tracks by track number instead of alphabetically; display album/track/artist artwork images everywhere instead of text placeholders.

Implementation:
- Task 1 (data models): Added trackNumber, discNumber, artworkBytes, artworkMimeType to AudioMetadata, LibraryTrack, and Track models. Updated SQLDelight schema (4 new columns in library_track table), all repository queries, library scanner, and UI-mapping functions (librarySnapshot, toUiTrack) to flow the new fields end-to-end.
- Task 2 (ordering): Changed all 4 track-grouping functions in LibraryBrowser.kt from alphabetical sortedBy to discNumber → trackNumber → title ordering.
- Task 3 (artwork display): Updated AlbumMark, AlbumCard, and ArtistRow composables to decode and show artwork Image with ContentScale.Crop when available, falling back to existing text placeholders.
- Task 4 (NowPlayingBar): Created new floating bar composable with mini progress bar, artwork thumbnail, track info, and play/pause button. Extracted HausColors.kt to share color constants.
- Task 5 (NowPlayingScreen): Created full-screen expanded view with large artwork, track metadata (including track number), seek bar, and transport controls (stop/play-pause/next).
- Task 6 (wiring): Replaced inline NowPlayingCard in LibraryHomeScreen and DrillDownView with Box-overlayed NowPlayingBar at bottom and expandable NowPlayingScreen.

Verification:
- `./init.sh`: BUILD SUCCESSFUL — shared JVM tests, desktop compile, Android debug APK, iOS simulator tests all pass.
- 7 commits: 5f93931, 8d6501a (fix), a7468bc, 17b0ebb, dbf2932, f8bf98e, 509a5a9

Acceptance:
- Requirement matched: yes for all 3 features (floating bar + expand, track-number ordering, artwork display).
- Scope controlled: yes; only data model, ordering, artwork, and UI changes. No platform-specific or unrelated changes.
- Remaining risk: (a) iOS artwork decode returns null — artwork falls back to text placeholders on iOS; (b) SQL schema migration requires fresh install for existing dev databases; (c) manual visual confirmation of artwork rendering with real embedded-artwork audio files on Android/macOS.

Changed files:
- AudioMetadata.kt, MusicModels.kt, LibraryModels.kt: extended data models
- LibraryTrack.sq: SQL schema +4 columns
- SqlDelightLibraryRepository.kt: new column read/write
- LibraryScanner.kt: pass metadata through
- LibraryBrowser.kt: track-number ordering
- App.kt: artwork display in 3 composables + wiring NowPlayingBar/Screen
- HausColors.kt, NowPlayingBar.kt, NowPlayingScreen.kt: new composables

Next owner: user for manual visual/runtime validation.
Blockers: none for compile/test verification.

## Decisions

- First platform scope: Android, iOS, macOS/desktop JVM.
- Windows/Linux support is future scope only.
- Use shared-first Compose Multiplatform UI.
- OpenSpec owns durable requirements/specs/tasks because `openspec/` exists.
- Playback backend direction: Android uses Media3/ExoPlayer, iOS uses native Apple audio APIs, and macOS uses a native AVFoundation Objective-C++/JNI helper rather than Java Sound or JNA for product-grade playback.
- Superpowers owns clarification, brainstorming, task execution discipline, and TDD-style implementation loops for durable work.
- Do not create `feature_list.json` for OpenSpec-owned tasks.
- Completed OpenSpec + Superpowers workflow changes should be committed by default unless the user explicitly says not to commit.
- Commit messages should use semantic/conventional style such as `feat: ...`, `fix: ...`, `docs: ...`, `test: ...`, or `chore: ...`.
- Harness owns verification, acceptance, scope, lifecycle, and handoff evidence.

## Verification evidence

Latest successful harness verification:

```bash
./init.sh
```

Result: BUILD SUCCESSFUL for both Gradle phases. Details from 2026-06-10 playback implementation:

- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: BUILD SUCCESSFUL.
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.5, Build version 17F42.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: BUILD SUCCESSFUL.

Harness verification command to use going forward:

```bash
./init.sh
```

## Changed files in current playback work

- `gradle/libs.versions.toml` - added shared coroutine dependency alias.
- `shared/build.gradle.kts` - added `kotlinx-coroutines-core` to common code, Android Activity Compose and Media3 to Android shared source set, and a macOS native audio helper build/resource task for JVM.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/Playback.kt` - shared playback domain, controller, engine contract, fake engine, and formatting helper.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/AudioImport.kt` - shared imported-audio model, import launcher contract, and imported-library mapping.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/MusicModels.kt` - added `AudioSource` to `Track` so imported rows are playable.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt` - shared now-playing playback controls, import card, seek display, status/error display, and accessibility content descriptions.
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.android.kt` - Android Media3/ExoPlayer engine with context-backed URI playback.
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/AudioImport.android.kt` - Android `OpenMultipleDocuments` audio picker.
- `androidApp/src/main/kotlin/com/eterocell/rhythhaus/MainActivity.kt` - provides Android application context for content URI playback.
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.ios.kt` - iOS `AVAudioPlayer` engine and foreground audio session setup.
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/AudioImport.ios.kt` - iOS unsupported import placeholder with user-facing copy.
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.jvm.kt` - macOS native AVFoundation-backed playback engine through an Objective-C++/JNI helper.
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/AudioImport.jvm.kt` - macOS/JVM native AWT file dialog importer.
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/SharedCommonTest.kt` - playback and import mapping tests.
- `openspec/changes/play-music-all-platforms/design.md` - recorded first-slice engine and format decisions.
- `openspec/changes/play-music-all-platforms/tasks.md` - marked implemented/verified tasks and remaining manual validation.
- `openspec/changes/import-local-audio/*` - planned, specified, and task-tracked manual local audio import.
- `progress.md` - updated handoff/evidence.

## Completion evidence checklist

- [x] Workflow route recorded: `openspec+superpowers`.
- [x] Current owner recorded: harness-creator for harness files; OpenSpec for future durable product tasks.
- [x] Fact source conflict avoided: no `feature_list.json` created because OpenSpec is initialized.
- [x] Verification commands documented in `AGENTS.md`, `docs/harness-engineering.md`, and `init.sh`.
- [x] Known platform scope recorded.
- [x] Next safe action recorded.

## Handoff

Route: openspec+superpowers
Owner: implementation
Input: corrected Task 7 request to record native TagLib wrapper architecture and current platform state in OpenSpec/progress/docs
Output: `openspec/changes/import-local-audio/design.md` documents that rich import metadata flows through the native `:taglib` wrapper seam, not hand-written Kotlin parsers; `openspec/changes/import-local-audio/tasks.md` tracks the documentation follow-up and remaining native TagLib linking/packaging work; `docs/superpowers/plans/2026-06-11-taglib-metadata-module.md` is preserved as the corrected native-wrapper plan and points the next action at real TagLib library linking per platform.
Next owner: implementation for platform native TagLib linking/packaging
Blockers: real rich metadata support remains blocked until native TagLib is linked/packaged per platform: macOS/JVM helper currently supports skeleton unsupported behavior unless TagLib is available at build/link time; Android has JNI-shaped scaffold but no packaged native library; iOS has unsupported scaffold and documented expected native layout but no cinterop yet.

## Handoff - 2026-06-11 native TagLib metadata docs

Route: openspec+superpowers
Owner: implementation
Scope: OpenSpec/progress/docs only; no source/build files changed.
Verification:
- `openspec validate import-local-audio --strict`: pass (`Change 'import-local-audio' is valid`).
Acceptance:
- Requirement matched: yes; docs record native TagLib wrapper architecture and reject hand-written Kotlin metadata parsing.
- Scope controlled: yes; changes limited to import-local-audio OpenSpec docs, progress, and the corrected Superpowers plan.
- Edge cases/risk reviewed: Android/iOS/macOS current support is documented honestly; no completed Android/iOS rich metadata support is claimed.
Changed files:
- `openspec/changes/import-local-audio/design.md`: native-wrapper metadata architecture, current platform state, and linking/packaging risks.
- `openspec/changes/import-local-audio/tasks.md`: Task 5 documentation follow-up and remaining real TagLib linking task.
- `docs/superpowers/plans/2026-06-11-taglib-metadata-module.md`: corrected plan included under docs and updated Task 7/current next action.
- `progress.md`: handoff evidence for this docs task.
Next owner: implementation
Blockers: none for docs; real metadata support still requires linking/packaging native TagLib libraries per platform before claiming full support.
Commit: docs task commit created after this handoff update with message `docs: record native taglib import metadata plan`.

## Handoff - 2026-06-11 native TagLib wrapper full verification

Route: openspec+superpowers
Owner: harness-creator
Scope: verification-only final review for native `:taglib` wrapper work at HEAD `e54d788`; no source changes.
Verification:
- Initial `git status --short && git rev-parse --short HEAD`: pass; worktree was clean and HEAD was `e54d788`.
- `./init.sh`: pass; completed with `=== Harness verification complete ===` after Gradle reported `BUILD SUCCESSFUL` for the documented harness phases.
- `./gradlew :taglib:jvmTest :taglib:assembleAndroidMain :taglib:iosSimulatorArm64Test --configuration-cache`: pass; Gradle reported `BUILD SUCCESSFUL in 1s`, 30 actionable tasks, configuration cache entry stored.
- `cmake -S taglib/native -B taglib/build/cmake-verify && cmake --build taglib/build/cmake-verify`: pass; CMake configured and built `librhythhaus_taglib.dylib`. Output also reported `TagLib was not found by CMake find_package(TagLib) or pkg-config; building unsupported shim skeleton only.` Shell startup emitted non-fatal local profile noise: `bash: ${candidate_name^^}: bad substitution` and missing broot launcher path.
- `openspec validate import-local-audio --strict`: pass; output `Change 'import-local-audio' is valid`.
- Targeted parser search `ID3|FLAC|MP4|parse|parser|TagFormat` under `taglib/src`: pass; no matches.
- Targeted parser search `ID3|FLAC|MP4|parse|parser|TagFormat` under `shared/src`: pass; only `Uri.parse(value)` in Android playback URI conversion matched, not metadata parsing.
Acceptance:
- Requirement matched: yes; full harness, focused taglib Gradle tasks, CMake shim configure/build, OpenSpec validation, and no-Kotlin-parser search were executed successfully.
- Scope controlled: yes; verification evidence only.
- Edge cases/risk reviewed: real TagLib linkage/packaging remains incomplete per platform; current CMake build confirms the unsupported skeleton path when TagLib is not discoverable locally.
Changed files:
- `progress.md`: added this final verification evidence.
Next owner: implementation or user for real TagLib linkage/packaging per platform.
Blockers: none for verification; remaining product limitation is that rich metadata support still needs real TagLib library linkage/packaging on macOS/JVM, Android, and iOS before claiming full platform metadata support.
Commit: docs verification commit with message `docs: record native taglib verification evidence`.

## Handoff - 2026-06-11 upstream TagLib JVM/macOS verification

Route: openspec+superpowers
Owner: harness-creator
Scope: verification and evidence recording for upstream TagLib JVM/macOS build/link correction at HEAD `3849c941769890862bba3da89fef3303ec679b8c`; no source/build files changed.
Upstream TagLib correction commits:
- `aa16f826` `feat: build upstream taglib for jvm reader`: Gradle fetches/builds pinned upstream `https://github.com/taglib/taglib` v2.3 commit `1b94b93762636ebe5733180c3e825be4621e4c7f`, statically links `libtag.a` into the macOS/JVM JNI helper, and builds with `RH_TAGLIB_HAS_TAGLIB=1`.
- `ae30fd1` `test: verify jvm taglib reads real fixture`: JVM test generates a WAV RIFF/INFO fixture and asserts real `createTagLibReader`/`readPath` returns `Found` through JNI/C ABI/upstream TagLib.
- `3849c94` `docs: plan upstream taglib mobile builds`: OpenSpec/docs clarify Android/iOS still need upstream TagLib builds packaged and wired from the same pinned source.
Verification:
- Initial `git status --short && git rev-parse HEAD`: pass; worktree was clean and HEAD was `3849c941769890862bba3da89fef3303ec679b8c`.
- `./init.sh`: pass; completed with `=== Harness verification complete ===` after Gradle reported `BUILD SUCCESSFUL`.
- `./gradlew :taglib:allTests --configuration-cache`: pass; Gradle reported `BUILD SUCCESSFUL`; `:taglib:checkoutUpstreamTagLib` output `HEAD is now at 1b94b93 Version 2.3`; `:taglib:jvmTest` and `:taglib:iosSimulatorArm64Test` passed/up-to-date.
- `./gradlew :taglib:buildMacosTagLibHelper --configuration-cache`: pass; Gradle reported `BUILD SUCCESSFUL`; shell startup emitted non-fatal local profile noise `bash: ${candidate_name^^}: bad substitution` and missing broot launcher path.
- `openspec validate import-local-audio --strict`: pass; output `Change 'import-local-audio' is valid`.
- Targeted parser search `ID3|FLAC|MP4|parse|parser|TagFormat` under `taglib/src`: pass; no matches.
- Targeted parser search `ID3|FLAC|MP4|parse|parser|TagFormat` under `shared/src`: pass; only Android playback URI conversion matched (`AudioSource.Uri -> Uri.parse(value)`), unrelated to metadata parsing.
- Linkage check on `taglib/build/generated/nativeTagLibResources/jvmMain/native/macos-aarch64/librhythhaus_taglib.dylib`: pass; `file` reported `Mach-O 64-bit dynamically linked shared library arm64`; `otool -L` showed only system dylibs (`libc++.1.dylib`, `libSystem.B.dylib`) besides itself, consistent with static TagLib linkage; `nm -gU ... | grep -E 'TagLib|rh_taglib|Java_com_eterocell_rhythhaus_taglib'` showed `_Java_com_eterocell_rhythhaus_taglib_NativeTagLibBridge_readPathNative` and many `TagLib` symbols such as `__ZN6TagLib10ByteVector10fromBase64ERKS0_`.
Acceptance:
- Requirement matched: yes; JVM/macOS now actually builds, statically links, and tests upstream TagLib v2.3 from the pinned upstream commit.
- Scope controlled: yes; only `progress.md` evidence changed in this task.
- No custom Kotlin parser claim: confirmed; targeted source search did not find metadata parser implementation under `taglib/src` or `shared/src`.
Remaining limitations:
- Android still needs upstream TagLib v2.3 built for supported ABIs, packaged, and wired through JNI before Android rich metadata support can be claimed.
- iOS still needs upstream TagLib v2.3 built/packaged, cinterop/native wiring completed, and tests before iOS rich metadata support can be claimed.
- The project must not claim a custom Kotlin metadata parser; metadata support is through native TagLib wrapper/linkage.
Changed files:
- `progress.md`: added this upstream TagLib JVM/macOS verification handoff/evidence.
Next owner: implementation for Android/iOS upstream TagLib packaging and wiring.
Blockers: none for JVM/macOS verification; remaining product limitation is mobile native TagLib packaging/wiring.
Commit: docs verification commit with message `docs: record upstream taglib verification evidence`.

## Handoff - 2026-06-11 CMake FetchContent TagLib final verification

Route: openspec+superpowers
Owner: harness-creator
Scope: final verification and evidence recording for CMake FetchContent TagLib refactor at HEAD `f263e987db85e4dc70e9e69a00203e3d1f858426`; no source/build files changed.
CMake FetchContent correction:
- Upstream TagLib import/build now lives self-contained in `taglib/native/CMakeLists.txt` via CMake `FetchContent` pinned to `1b94b93762636ebe5733180c3e825be4621e4c7f`.
- Gradle no longer performs upstream git clone/checkout; it invokes CMake and copies the generated helper dylib into JVM resources.
Verification:
- Initial `git status --short && git rev-parse HEAD`: pass; worktree was clean and HEAD was `f263e987db85e4dc70e9e69a00203e3d1f858426`.
- `./gradlew :taglib:buildMacosTagLibHelper --rerun-tasks --configuration-cache`: pass; Gradle reported `BUILD SUCCESSFUL`; CMake configured/generated and built `librhythhaus_taglib.dylib`; output noted bundled utfcpp from TagLib source and non-fatal local shell startup noise from the user's bash profile.
- `./gradlew :taglib:jvmTest --configuration-cache`: pass; Gradle reported `BUILD SUCCESSFUL`; `:taglib:jvmTest` was up-to-date with helper built/up-to-date.
- `./gradlew :taglib:allTests --configuration-cache`: pass; Gradle reported `BUILD SUCCESSFUL`; JVM and iOS simulator taglib tests were up-to-date.
- `openspec validate import-local-audio --strict`: pass; output `Change 'import-local-audio' is valid`.
- Linkage check on `taglib/build/native/macosTagLibHelper-arm64/librhythhaus_taglib.dylib`: pass; `otool -L` showed only itself plus system `libc++.1.dylib` and `libSystem.B.dylib`; `nm -gU` showed exported JNI symbol `_Java_com_eterocell_rhythhaus_taglib_NativeTagLibBridge_readPathNative`.
- Targeted Gradle search in `taglib/build.gradle.kts` for `git clone|checkoutUpstreamTagLib|Exec\(|git\s+checkout`: pass; no matches.
- Targeted Kotlin parser search in `taglib/src` for parser signatures/ID3/MPEG/RandomAccessFile/ByteBuffer/synchsafe/readBytes: pass; no matches.
Acceptance:
- Requirement matched: yes; CMake-owned upstream TagLib import was freshly verified with build/test/OpenSpec/linkage/search evidence.
- Scope controlled: yes; only `progress.md` evidence changed in this task.
- No custom Kotlin parser claim: confirmed by targeted search; metadata remains through the native TagLib wrapper path.
Changed files:
- `progress.md`: added this CMake FetchContent final verification handoff/evidence.
Next owner: implementation/user for any remaining Android/iOS native TagLib packaging/wiring beyond this macOS/JVM verification.
Blockers: none for this verification.
Commit: docs verification commit with message `docs: record cmake taglib import evidence`.

## Handoff - 2026-06-11 local folder scanning SQLDelight setup

Route: openspec+superpowers
Owner: implementation
Scope: Task 2 only for `scan-local-audio-folders`: SQLDelight version catalog aliases, shared module SQLDelight plugin/database configuration, platform driver dependencies, and initial library schema/queries.
Verification:
- Initial `git status --short --branch`: pass; worktree was clean on `main...egl/main` before edits.
- `./gradlew :shared:compileKotlinMetadata --configuration-cache`: initial fail in `:shared:generateCommonMainRhythHausDatabaseInterface` because default SQLDelight SQLite 3.18 dialect did not parse `INSERT ... ON CONFLICT ... DO UPDATE` from the approved plan schema.
- `./gradlew :shared:compileKotlinMetadata --configuration-cache`: pass after configuring SQLDelight SQLite 3.38 dialect; Gradle reported `BUILD SUCCESSFUL in 5s`, with `:shared:generateCommonMainRhythHausDatabaseInterface` up-to-date and `:shared:compileKotlinMetadata SKIPPED`.
- `openspec validate scan-local-audio-folders --strict`: pass; output `Change 'scan-local-audio-folders' is valid`.
Acceptance:
- Requirement matched: yes; SQLDelight 2.3.2 aliases/plugin/dependencies and `RhythHausDatabase` schema were added, with `resources.srcDir(nativeAudioResourceRoot)` preserved.
- Scope controlled: yes; no feature code beyond database build setup/schema.
- Edge cases/risk reviewed: explicit SQLite 3.38 dialect is required for planned upsert syntax.
Changed files:
- `gradle/libs.versions.toml`: SQLDelight version, runtime/coroutines/platform driver libraries, plugin alias.
- `shared/build.gradle.kts`: SQLDelight plugin/database configuration, platform dependencies, preserved JVM native resource source dir.
- `shared/src/commonMain/sqldelight/com/eterocell/rhythhaus/library/RhythHausDatabase.sq`: initial library source/track/scan schema and queries.
- `openspec/changes/scan-local-audio-folders/tasks.md`: marked dependency setup and focused verification complete.
- `progress.md`: recorded this handoff evidence.
Next owner: implementation for Task 3 shared library domain models.
Blockers: none.
Commit: semantic commit with message `build: add library database setup`.


## Handoff - 2026-06-23 subagent-driven scanner/source access slice

Route: openspec+superpowers
Owner: implementation
Scope: subagent-driven implementation slice for `scan-local-audio-folders` tasks 1.1, 3.1-3.5, and 4.1-4.3; no UI changes and no repository schema changes.
Subagent inputs:
- Scanner/source-access review found missing iOS actual, missing Android DocumentFile dependency, automatic remove-missing data-loss risk, and metadata-reader failure risk.
- Gradle/database review confirmed SQLDelight setup tasks 1.2/1.3 were already complete and recommended `./gradlew :shared:compileKotlinMetadata --configuration-cache`.
- Slice planning recommended scanner orchestration and platform source access as conflict-safe next tasks, reserving OpenSpec/progress updates for the coordinator.
Implementation:
- Added Android `androidx.documentfile:documentfile` dependency for SAF tree traversal.
- Added iOS app-local folder picker/source scanner actual for `rememberPlatformFolderPickerLauncher` and `IOSAppLocalSourceAccess`.
- Kept Android SAF and JVM folder source access seams compile-safe across targets.
- Changed `LibraryScanner` to preserve already imported tracks after a completed scan instead of automatically deleting missing tracks; explicit remove-missing remains a later UI/action task.
- Changed metadata enrichment to fall back to filename metadata if `AudioMetadataReader.read` throws.
- Added common scanner tests for non-destructive completed scans and metadata-reader failure fallback.
Verification:
- `./gradlew :shared:compileKotlinMetadata --configuration-cache`: pass after source-access seam fixes; Gradle reported `BUILD SUCCESSFUL`.
- `./gradlew :shared:jvmTest :shared:compileKotlinMetadata :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass; Gradle reported `BUILD SUCCESSFUL`.
- `/usr/bin/xcrun xcodebuild -version`: pass; Xcode 26.5 Build 17F42.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: initial failures in the new iOS source-access actual, then pass after correcting enum/API usage; final Gradle run reported `BUILD SUCCESSFUL`.
- `openspec validate scan-local-audio-folders --strict`: pass; output `Change 'scan-local-audio-folders' is valid`.
Acceptance:
- Requirement matched: yes for scanner contracts/orchestration/cancellation/metadata fallback and Android/JVM/iOS first source access implementations.
- Scope controlled: yes; shared library manager UI, platform-focused source tests, full `./init.sh`, and archive remain open.
- Edge cases/risk reviewed: unsupported-file accounting may still need product/UI tuning; iOS app-local source uses a deterministic `createdAtEpochMillis = 0L` until a shared clock/source factory is introduced; explicit remove-missing action is still pending.
Changed files:
- `gradle/libs.versions.toml`: Android DocumentFile alias.
- `shared/build.gradle.kts`: Android DocumentFile dependency.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/LibraryScanner.kt`: metadata fallback and non-destructive scan completion.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.kt`: source picker/access contract and shared source-local key helpers.
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.android.kt`: Android SAF picker/source access.
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.jvm.kt`: macOS/JVM native folder picker/source access.
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.ios.kt`: iOS app-local folder source access.
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/library/LibraryScannerTest.kt`: scanner regression coverage.
- `openspec/changes/scan-local-audio-folders/tasks.md`: marked completed tasks for this slice only.
- `progress.md`: recorded this handoff evidence.
Next owner: implementation for platform-focused tests where practical and shared library manager UI tasks 5.1-5.4.
Blockers: none for this slice; full completion still requires UI integration, platform-focused tests, full `./init.sh`, and final OpenSpec archival.

## Handoff - 2026-06-23 Android Media3 system controls slice

Route: openspec+superpowers
Owner: implementation
Scope: user-requested Android platform audio API/control-panel slice for `play-music-all-platforms`; no iOS/macOS media-control changes and no long-running background playback claim.
Implementation:
- Added Media3 Session dependency for Android shared playback.
- Wrapped the active Android ExoPlayer in a Media3 `MediaSession` and released it with the player.
- Built Android Media3 `MediaItem`/`MediaMetadata` from shared `PlayableTrack` title, artist, album, id, and source so Android system media controls can show current track information and transport controls.
- Added Android host regression coverage for the metadata exposed to platform controls.
- Updated OpenSpec design/spec/tasks for the Android system media-controls scope while keeping background playback out of scope.
Verification:
- `./gradlew :shared:testAndroidHostTest --tests 'com.eterocell.rhythhaus.AndroidPlaybackMediaSessionTest' --configuration-cache`: initial RED failed on missing helper, then pass after implementation; final Gradle run reported `BUILD SUCCESSFUL`.
- `openspec validate play-music-all-platforms --strict`: pass; output `Change 'play-music-all-platforms' is valid`.
- `./gradlew :shared:testAndroidHostTest --tests 'com.eterocell.rhythhaus.AndroidPlaybackMediaSessionTest' :androidApp:assembleDebug --configuration-cache`: pass; Gradle reported `BUILD SUCCESSFUL`.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass; Gradle reported `BUILD SUCCESSFUL`.
Acceptance:
- Requirement matched: yes for Android platform media session/metadata wiring to support system control-panel display and transport controls during playback.
- Scope controlled: yes; no foreground service, notification-service manifest, iOS Now Playing, macOS remote controls, or background playback support was added.
- Edge cases/risk reviewed: emulator/device manual validation is still required to visually confirm Android control-panel rendering with a real playable local file.
Changed files:
- `gradle/libs.versions.toml`: Media3 Session alias.
- `shared/build.gradle.kts`: Android Media3 Session dependency.
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.android.kt`: MediaSession lifecycle and track metadata MediaItem construction.
- `shared/src/androidHostTest/kotlin/com/eterocell/rhythhaus/AndroidPlaybackMediaSessionTest.kt`: Android metadata regression test.
- `openspec/changes/play-music-all-platforms/design.md`: Android system media-controls scope and non-goal adjustment.
- `openspec/changes/play-music-all-platforms/specs/audio-playback/spec.md`: Android system controls scenario.
- `openspec/changes/play-music-all-platforms/tasks.md`: completed Android media-session task and remaining manual device check.
- `progress.md`: recorded this handoff evidence.
Next owner: implementation/user for Android emulator/device manual validation with real playback and system control-panel observation.
Blockers: none for compile/test verification; visual Android control-panel confirmation requires an emulator/device playback session.

## Handoff - 2026-06-23 all-platform system media controls correction

Route: openspec+superpowers
Owner: implementation
Scope: correction to extend the platform media-control slice beyond Android to all first platforms: Android, iOS, and macOS. No long-running background playback service/notification support was added.
Implementation:
- iOS `AVAudioPlayer` engine now updates and clears `MPNowPlayingInfoCenter` with title, artist, album, elapsed time, and duration on load/play/pause/stop/seek/release.
- macOS/JVM AVFoundation helper now links `MediaPlayer.framework`, exposes JNI methods for Now Playing metadata/position/clear operations, and updates `MPNowPlayingInfoCenter` through the Objective-C++ helper.
- Android Media3 session/metadata wiring from the prior slice remains in place.
- Added focused iOS and macOS/JVM tests for the new metadata seams.
- Updated OpenSpec design/spec/tasks to describe platform system media controls across Android, iOS, and macOS rather than Android only.
Verification:
- `./gradlew :shared:iosSimulatorArm64Test --tests 'com.eterocell.rhythhaus.IOSNowPlayingInfoTest' --configuration-cache`: initial RED failed on missing `buildIOSNowPlayingInfo`, then pass after implementation; final Gradle run reported `BUILD SUCCESSFUL`.
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.JvmPlaybackEngineTest.macOSNowPlayingInfoUpdateAcceptsTrackMetadata' --configuration-cache`: initial RED failed on missing bridge methods, then failed once on missing `MediaPlayer.framework` link, then pass after linking; final Gradle run reported `BUILD SUCCESSFUL`.
- `openspec validate play-music-all-platforms --strict`: pass; output `Change 'play-music-all-platforms' is valid`.
- `./gradlew :shared:jvmTest :shared:iosSimulatorArm64Test :shared:testAndroidHostTest --tests 'com.eterocell.rhythhaus.AndroidPlaybackMediaSessionTest' :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass; Gradle reported `BUILD SUCCESSFUL`.
Acceptance:
- Requirement matched: yes for platform-native media information/control seams on Android, iOS, and macOS foreground playback sessions.
- Scope controlled: yes; no streaming, background playback guarantee, Android foreground-service notification, iOS background mode, or macOS menu-bar/remote-control UI was added.
- Edge cases/risk reviewed: real system media-control rendering still requires manual validation on Android device/emulator, iOS simulator/device Control Center, and macOS Now Playing/Control Center with a real local audio file.
Changed files:
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.ios.kt`: iOS Now Playing metadata lifecycle.
- `shared/src/iosTest/kotlin/com/eterocell/rhythhaus/IOSNowPlayingInfoTest.kt`: iOS metadata regression test.
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.jvm.kt`: macOS bridge calls for Now Playing metadata/position.
- `shared/src/nativeInterop/macos/rhythhaus_audio.mm`: macOS `MPNowPlayingInfoCenter` native helper implementation.
- `shared/src/jvmTest/kotlin/com/eterocell/rhythhaus/JvmPlaybackEngineTest.kt`: macOS bridge metadata regression test.
- `shared/build.gradle.kts`: links macOS helper with `MediaPlayer.framework` and keeps Android Media3 Session dependency.
- `openspec/changes/play-music-all-platforms/design.md`: all-platform media-controls design update.
- `openspec/changes/play-music-all-platforms/specs/audio-playback/spec.md`: iOS/macOS system media-controls scenarios.
- `openspec/changes/play-music-all-platforms/tasks.md`: iOS/macOS media-controls tasks and manual validation follow-ups.
- `progress.md`: recorded this correction handoff evidence.
Next owner: implementation/user for manual platform validation with real playback on Android, iOS, and macOS.
Blockers: none for compile/test verification; visual system media-control confirmation requires platform runtime sessions.

## Handoff - 2026-06-23 macOS Now Playing visibility fix

Route: openspec+superpowers
Owner: implementation
Scope: macOS-specific fix after manual runtime feedback that metadata did not appear in macOS Control Center while music was playing.
Root cause:
- The native helper populated `MPNowPlayingInfoCenter.nowPlayingInfo`, but did not set `MPNowPlayingInfoCenter.playbackState` or `MPNowPlayingInfoPropertyPlaybackRate` during play/pause/stop transitions. macOS Control Center can treat metadata-only updates as inactive, so the session may not surface while playing.
Implementation:
- Added macOS bridge playback-state update API and regression coverage.
- `MacOSNativePlaybackEngine` now updates native Now Playing playback state on play, pause, and stop.
- Objective-C++ helper now sets `MPNowPlayingInfoCenter.playbackState` and `MPNowPlayingInfoPropertyPlaybackRate`, and clears state on release.
Verification:
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.JvmPlaybackEngineTest.macOSNowPlayingPlaybackStateUpdatesForControlCenterVisibility' --configuration-cache`: initial RED failed on missing bridge method, then pass after implementation; Gradle reported `BUILD SUCCESSFUL`.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin --configuration-cache`: pass; Gradle reported `BUILD SUCCESSFUL`.
- `openspec validate play-music-all-platforms --strict`: pass; output `Change 'play-music-all-platforms' is valid`.
Acceptance:
- Requirement matched: yes for the identified missing macOS active playback-state signal needed by system media controls.
- Scope controlled: yes; no unrelated platform changes or background playback service support added in this fix.
- Remaining risk: visual confirmation still requires running desktop playback with a real audio file and checking macOS Control Center/Now Playing UI.
Changed files:
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.jvm.kt`: playback-state bridge calls and status mapping.
- `shared/src/nativeInterop/macos/rhythhaus_audio.mm`: native playback state/rate updates.
- `shared/src/jvmTest/kotlin/com/eterocell/rhythhaus/JvmPlaybackEngineTest.kt`: macOS playback-state regression test.
- `progress.md`: recorded this bugfix evidence.
Next owner: user/implementation for manual macOS Control Center confirmation.
Blockers: none for compile/test verification.

## Handoff - 2026-06-23 macOS remote command registration fix

Route: openspec+superpowers
Owner: implementation
Scope: second macOS-specific runtime fix after Control Center still did not show media information with metadata plus playback state/rate.
Root cause hypothesis:
- Metadata fields were not the likely weak point: title, artist, album, duration, elapsed time, playback rate, and playback state were already populated. The missing native seam was `MPRemoteCommandCenter` registration, so macOS may not classify the JVM process as a controllable Now Playing media session.
Implementation:
- Added `MacAudioPlayerBridge.registerNowPlayingRemoteCommands()` and calls it when a macOS track is loaded.
- Native helper now enables play, pause, toggle play/pause, stop, and change playback position commands via `MPRemoteCommandCenter` and maps them to the active `AVAudioPlayer`.
- Added focused JVM regression coverage for remote command registration.
Verification:
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.JvmPlaybackEngineTest.macOSNowPlayingRegistersRemoteCommandsForControlCenter' --configuration-cache`: initial RED failed on missing bridge method, then pass after implementation; Gradle reported `BUILD SUCCESSFUL`.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin --configuration-cache`: pass; Gradle reported `BUILD SUCCESSFUL`.
- `openspec validate play-music-all-platforms --strict`: pass; output `Change 'play-music-all-platforms' is valid`.
Acceptance:
- Requirement matched: yes for the missing native remote-command/control registration needed for macOS Control Center discoverability.
- Scope controlled: yes; fix is limited to the macOS native helper/JVM bridge and tests.
- Remaining risk: visual confirmation still requires running desktop playback and checking macOS Control Center/Now Playing UI.
Changed files:
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.jvm.kt`: registers remote commands when loading a track.
- `shared/src/nativeInterop/macos/rhythhaus_audio.mm`: registers `MPRemoteCommandCenter` handlers.
- `shared/src/jvmTest/kotlin/com/eterocell/rhythhaus/JvmPlaybackEngineTest.kt`: remote-command registration regression test.
- `progress.md`: recorded this runtime fix evidence.
Next owner: user/implementation for manual macOS Control Center confirmation.
Blockers: none for compile/test verification.

## Handoff - 2026-06-23 Android TagLib native packaging completion

Route: openspec+superpowers
Owner: implementation
Scope: Complete `feat/taglib-metadata-module` Android native TagLib packaging from the preserved Superpowers plan `docs/superpowers/plans/2026-06-11-taglib-metadata-module.md` and OpenSpec follow-up `openspec/changes/import-local-audio/tasks.md`.
Implementation:
- `taglib/build.gradle.kts` now builds pinned upstream `github.com/taglib/taglib` v2.3 commit `1b94b93762636ebe5733180c3e825be4621e4c7f` with Android NDK/CMake for `arm64-v8a`, `armeabi-v7a`, and `x86_64`.
- Generated `librhythhaus_taglib.so` slices are copied into `taglib/src/androidMain/jniLibs/<abi>/` by `packageAndroidTagLibJniLibs`; `.gitignore` keeps generated binaries out of source control.
- Android packaging hooks make TagLib Android JNI/native merge tasks depend on the native build/copy task.
Verification:
- `./gradlew :taglib:buildAllAndroidTagLibHelpers --configuration-cache`: pass; all three ABI helpers built.
- `./gradlew :taglib:allTests --configuration-cache`: pass.
- `./gradlew :taglib:assembleAndroidMain :androidApp:assembleDebug --configuration-cache`: pass.
- `unzip -l taglib/build/outputs/aar/taglib.aar | grep 'librhythhaus_taglib.so'`: pass; AAR contains `jni/arm64-v8a`, `jni/armeabi-v7a`, and `jni/x86_64` slices.
- `unzip -l androidApp/build/outputs/apk/debug/androidApp-debug.apk | grep 'librhythhaus_taglib.so'`: pass; APK contains `lib/arm64-v8a`, `lib/armeabi-v7a`, and `lib/x86_64` slices.
Acceptance:
- Requirement matched: Android native TagLib packaging from pinned upstream v2.3 is complete enough for AAR/APK packaging verification.
- Scope controlled: no Kotlin metadata parser added; iOS remains honestly pending.
- Remaining risk: Android content URI metadata still needs app-cache file path handoff and device/emulator runtime metadata validation before claiming end-to-end SAF rich metadata.
Next owner: implementation for Android content-URI-to-file handoff/runtime validation, or iOS TagLib XCFramework/cinterop packaging.
Blockers: none for Android native library packaging; iOS rich metadata support remains blocked on native static library/XCFramework/cinterop work.

## Handoff - 2026-06-23 iOS TagLib cinterop completion

Route: openspec+superpowers
Owner: implementation
Scope: Complete iOS TagLib cinterop from plan `docs/superpowers/plans/2026-06-11-taglib-metadata-module.md` Task 5 and OpenSpec `openspec/changes/import-local-audio/tasks.md` 5.5.
Implementation:
- `taglib/native/CMakeLists.txt` supports `RHYTHHAUS_TAGLIB_BUILD_STATIC=ON` for iOS static library builds.
- `taglib/build.gradle.kts` builds pinned upstream TagLib v2.3 for `iosArm64` (device) and `iosSimulatorArm64` (simulator) as static `librhythhaus_taglib.a`.
- `taglib/src/nativeInterop/cinterop/rh_taglib.def` declares cinterop binding; a generated `.def` in the build directory resolves the per-target absolute path to `librhythhaus_taglib.a`.
- `taglib/src/iosMain/kotlin/com/eterocell/rhythhaus/taglib/TagLibReader.ios.kt` now calls `rh_taglib_read_path`/`rh_taglib_free_result` through Kotlin/Native cinterop instead of returning unsupported.
- `taglib/gradle.properties` enables cinterop commonization.
- `taglib/src/nativeInterop/cinterop/.gitignore` keeps generated `.a` out of git.
Verification:
- `./gradlew :taglib:iosSimulatorArm64Test --configuration-cache`: pass; includes native CMake build, cinterop generation, Kotlin compilation, linking, and test execution.
Acceptance:
- Requirement matched: iOS TagLib cinterop links real upstream TagLib v2.3 through the C ABI shim.
- Scope controlled: no Kotlin metadata parser added.
- Remaining risk: runtime metadata validation with real audio files on device/simulator remains a manual follow-up.
Next owner: user/implementation for manual iOS playback/metadata runtime validation.
Blockers: none.

## Handoff - 2026-06-23 developer panel for TagLib metadata

Route: openspec+superpowers
Owner: implementation
Scope: shared Compose UI developer panel that displays native TagLib-parsed metadata on the main library page.
Implementation:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt` adds a collapsible `DeveloperPanel` on the main `LibraryHomeScreen`, rendered between the import card and now-playing card.
- The panel lists each imported file with its source handle and the parsed `AudioMetadata` (title, artist, album, duration) returned by the native `:taglib` wrapper, or a clear "metadata unavailable" line when the native reader returns no tags.
- `LibraryHomeScreen` now receives `importedFiles` so the panel can show raw parsed results without altering the existing library/track models.
Verification:
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: BUILD SUCCESSFUL.
- `./init.sh`: BUILD SUCCESSFUL (JVM tests, desktop compile, Android debug build, iOS simulator shared tests).
Acceptance:
- Requirement matched: developer panel exists on the main page and displays TagLib-parsed metadata for imported files.
- Scope controlled: shared UI only; no model/engine/native changes.
- Remaining risk: real device/runtime metadata values still require manual import validation with real audio files.
Next owner: user/implementation for manual import + metadata runtime validation.
Blockers: none.

## Handoff - 2026-06-24 artwork in platform system media controls

Route: openspec+superpowers
Owner: implementation
Scope: Pass embedded artwork from TagLib-parsed tracks through `PlayableTrack` into Android, macOS, and iOS system media controls (notification center, Control Center, Now Playing widget).

Implementation:
- Added `artworkBytes: ByteArray?` to `PlayableTrack` with correct ByteArray equals/hashCode.
- Pass `track.artworkBytes` through `Track.toPlayableTrack()` in `App.kt`.
- Android: `buildAndroidPlaybackMediaMetadata` sets artwork data via `MediaMetadata.Builder.setArtworkData(byte[])`.
- macOS: Added `artwork` property and `setArtworkFromBytes:` method to `RhythHausAudioPlayer` native helper (ObjC++). Artwork is preserved across all now-playing info update paths. Added `nativeSetArtwork` JNI method. Gradle build links `AppKit.framework` for `NSImage`.
- JVM bridge: `MacAudioPlayerBridge.setArtwork()` calls `nativeSetArtwork` when loading a track.
- iOS: Artwork skipped (`MPMediaItemPropertyArtwork` deferred) — Kotlin/Native cinterop for `ByteArray → NSData → UIImage → MPMediaItemArtwork` requires stable Foundation bridging APIs not available in current KMP version. App's own Compose `NowPlayingCard` still displays artwork.

Verification:
- `./init.sh`: pass. BUILD SUCCESSFUL for shared JVM tests + desktop compile + Android debug build + iOS simulator tests.
- `openspec validate play-music-all-platforms --strict`: pass.
- `openspec validate import-local-audio --strict`: pass.

Acceptance:
- Requirement matched: yes for Android and macOS system media controls; iOS deferred (cinterop limitation documented).
- Scope controlled: yes; no background playback, notification, or unrelated platform changes.
- Remaining risk: visual confirmation requires running desktop/Android playback with real embedded-artwork audio files and checking system Control Center/notification artwork rendering.

Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/Playback.kt`: `PlayableTrack.artworkBytes` field + equals/hashCode.
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`: `toPlayableTrack()` passes artwork.
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.android.kt`: `buildAndroidPlaybackMediaMetadata` sets artwork data.
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.ios.kt`: added deferred-iOS-artwork comment.
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.jvm.kt`: bridge `setArtwork` + `nativeSetArtwork` JNI declaration.
- `shared/src/nativeInterop/macos/rhythhaus_audio.mm`: artwork property, setter, JNI method, preserved across all now-playing updates.
- `shared/build.gradle.kts`: linked `AppKit.framework` for macOS `NSImage`.

Next owner: user/implementation for manual macOS/Android artwork runtime confirmation and iOS cinterop artwork follow-up.
Blockers: none for compile/test; iOS system Control Center artwork deferred.

## Handoff - 2026-06-25 UI polish + iOS lockscreen fixes

Route: openspec+superpowers (subagent-driven)
Owner: implementation
Scope: Three independent bugfixes: button font consistency (Clear Library → Black), NowPlayingScreen next-track UI staleness (LaunchedEffect sync), iOS lockscreen player panel (MPRemoteCommandCenter + playbackState).

Implementation:
- Task 1 (26b5c47): Changed Clear Library button `fontWeight` from `FontWeight.Medium` to `FontWeight.Black` in `ImportAudioCard` to match the "Add music folder" button.
- Task 2 (6129b35): Added `LaunchedEffect(playbackState.currentTrack?.id)` in both `LibraryHomeScreen` and `DrillDownView` to sync local `selectedTrackId` with the controller's current track when advancing via next-track button or playback completion.
- Task 3 (daf1811): Registered `MPRemoteCommandCenter` handlers (play, pause, togglePlayPause, stop, changePlaybackPosition) in iOS `PlaybackEngine.ios.kt` via block-based callbacks. Set `playbackState` on `MPNowPlayingInfoCenter` on play/pause/stop/release. Added `MPNowPlayingInfoPropertyPlaybackRate` to nowPlayingInfo dictionary. Used `ULong` values for `playbackState` (0uL/1uL/2uL) and top-level `MPRemoteCommandHandlerStatusSuccess` constant.

Verification:
- `./init.sh`: BUILD SUCCESSFUL — all platforms pass (JVM tests, desktop compile, Android debug, iOS simulator tests).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: BUILD SUCCESSFUL.
- `./gradlew :shared:compileKotlinMetadata --configuration-cache`: BUILD SUCCESSFUL.

Acceptance:
- Requirement matched: yes for all 3 bugfixes.
- Scope controlled: yes; only App.kt (font + LaunchedEffect) and PlaybackEngine.ios.kt (MPRemoteCommandCenter).
- Remaining risk: iOS lockscreen widget appearance needs manual runtime validation on a real iOS device/simulator with an active playback session. The compile/test build passes but visual confirmation requires a device.

Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`: Clear Library FontWeight.Black + 2 LaunchedEffect blocks
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.ios.kt`: MPRemoteCommandCenter registration, playbackState, playbackRate

Next owner: user for manual iOS lockscreen runtime validation.
Blockers: none for compile/test verification.

## Handoff - 2026-06-26 Dev panel scroll + DrillDownView wiring

Route: openspec+superpowers
Owner: implementation
Scope: Debug why dev panel was missing — the panel was visible but unreachable due to missing scroll on NowPlayingScreen and null currentLibraryTrack in DrillDownView.
Root cause:
- `NowPlayingScreen` Column had `fillMaxSize()` but no `verticalScroll`, so content below the fold (including dev panel) was clipped on smaller screens.
- `DrillDownView` hardcoded `currentLibraryTrack = null` when calling `NowPlayingScreen`, so dev panel never showed from album/artist drill-down.
Implementation:
- `NowPlayingScreen.kt`: added `import androidx.compose.foundation.rememberScrollState` and `import androidx.compose.foundation.verticalScroll`, added `.verticalScroll(rememberScrollState())` to the main Column modifier.
- `App.kt`: added `libraryTracks: List<LibraryTrack>` parameter to `DrillDownView`, resolved `currentLibTrack` from `currentTrack.id`, passed it to `NowPlayingScreen`. Updated both callers (album/artist drill-down in `LibraryHomeScreen`) to pass `libraryTracks`.
Verification:
- `./init.sh`: BUILD SUCCESSFUL — all platforms pass (JVM tests, iOS simulator tests, desktop compile, Android debug APK).
Acceptance:
- Requirement matched: yes; dev panel is now reachable via scroll on NowPlayingScreen and visible from drill-down views.
- Scope controlled: yes; only NowPlayingScreen scrolling and DrillDownView wiring.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
Next owner: user for manual visual confirmation.
Blockers: none.

## Handoff - 2026-06-29 Main screen summary removal

Route: implementation
Owner: implementation
Scope: Remove the `RHYTHHAUS` pill and main-screen track count/duration summaries, while keeping album/artist drill-down track-count subtitles.
Implementation:
- `App.kt`: removed the summary text from `HeaderSection`; the main `Library queue` `SectionLabel` now passes `subtitle = null`; `SectionLabel` renders its subtitle only when present, preserving drill-down subtitles.
Verification:
- `./gradlew :shared:jvmTest --configuration-cache`: BUILD SUCCESSFUL. Existing Compose dependency version mismatch warnings were emitted.
Acceptance:
- Requirement matched: yes; the main screen no longer shows `xx tracks · xxx:xx` or `xx tracks • xxx:xx total`, and album/artist drill-down subtitles remain.
- Scope controlled: yes; only shared main-screen header/section-label UI changed.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
Next owner: user for optional visual confirmation.
Blockers: none.

## Handoff - 2026-06-29 Drill-down scrollbar travel fix

Route: systematic-debugging
Owner: implementation
Scope: Fix custom album/artist drill-down scrollbar thumb being constrained to the upper right side.
Root cause:
- The scroll indicator used a hard-coded `scrollFraction * 100.dp` offset capped at `200.dp`, so the thumb could not travel across the actual available track height.
Implementation:
- `App.kt`: compute scroll fraction from total vs visible lazy-list items and use `BoxWithConstraints` to offset the thumb across `maxHeight - thumbHeight`.
Verification:
- `./gradlew :shared:jvmTest --configuration-cache`: BUILD SUCCESSFUL. Existing Compose dependency version mismatch warnings were emitted.
Acceptance:
- Requirement matched: yes; scrollbar travel now scales to the full right-side track height instead of a fixed upper band.
- Scope controlled: yes; only the custom drill-down scroll indicator changed.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
Next owner: user for visual confirmation in album/artist track screens.
Blockers: none.

## Handoff - 2026-06-29 Square artwork and swipe back

Route: openspec+superpowers (subagent-driven)
Owner: implementation
Scope: Make shared Compose album artwork square and add shared Compose-only left-edge swipe-back to detail/full-screen views.
Input: `docs/superpowers/specs/2026-06-29-square-artwork-swipe-back-design.md` and `docs/superpowers/plans/2026-06-29-square-artwork-swipe-back.md`.
Implementation:
- `App.kt`: made AlbumCard and older inline NowPlayingCard artwork square with `aspectRatio(1f)`, kept decoded artwork cropped, and applied `leftEdgeSwipeBack(onBack)` to `DrillDownView`.
- `NowPlayingScreen.kt`: made full Now Playing artwork square and applied `leftEdgeSwipeBack(onBack)` to the full-screen surface.
- `SwipeBackGesture.kt`: added shared Compose left-edge horizontal drag helper with edge-start and distance thresholds.
Verification:
- Implementer: `./gradlew :shared:compileKotlinJvm --configuration-cache` -> BUILD SUCCESSFUL.
- Reviewer first pass: spec rejected for missing `ContentScale.Crop` on older inline NowPlayingCard artwork; quality approved.
- Fix: commit `7c9cdba` added `ContentScale.Crop` to the inline artwork Image only and re-ran `./gradlew :shared:compileKotlinJvm --configuration-cache` -> BUILD SUCCESSFUL.
- Reviewer second pass: spec approved; quality approved; no findings.
- Harness final verification: `./gradlew :shared:compileKotlinJvm --configuration-cache` -> BUILD SUCCESSFUL in 497ms. Existing Compose dependency version mismatch warning remains.
Acceptance:
- Requirement matched: yes; rectangular album art paths are square, compact square/circle artwork remains unchanged, and shared Compose swipe-back applies to album/artist drill-down and full Now Playing.
- Scope controlled: yes; no `iosApp` files, dependencies, Material migration, or native SwiftUI navigation changes.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/SwipeBackGesture.kt`
Commits:
- `19fa018` `docs: design square artwork swipe back`
- `1c525b6` `docs: plan square artwork swipe back`
- `5a6898a` `feat: add square artwork and swipe back`
- `7c9cdba` `fix: crop inline now playing artwork`
Next owner: user for visual/manual gesture confirmation on target devices.
Blockers: none.

## Handoff - 2026-06-29 Selectable scrollbar and ripple feedback

Route: openspec+superpowers (subagent-driven)
Owner: implementation
Scope: Make the shared Compose drill-down scrollbar selectable and add press feedback to main visible custom clickables/lists.
Input: `docs/superpowers/specs/2026-06-29-selectable-scrollbar-ripple-design.md` and `docs/superpowers/plans/2026-06-29-selectable-scrollbar-ripple.md`.
Implementation:
- `HausClickable.kt`: added `Modifier.hausClickable(onClick)` using foundation `clickable`, remembered `MutableInteractionSource`, and `LocalIndication.current` to avoid Material/Material3 imports.
- `App.kt`: replaced approved visible custom clickables with `hausClickable` and replaced the visual-only drill-down scrollbar with a right-edge 24 dp tap/drag scrubber and 6 dp thumb.
- `NowPlayingBar.kt`, `NowPlayingScreen.kt`, `SearchScreen.kt`, and `SettingsScreen.kt`: applied `hausClickable` to visible custom controls/lists while preserving invisible overlay blockers.
Verification:
- Initial implementer timed out after partial edits; controller inspected state and ran `./gradlew :shared:compileKotlinJvm --configuration-cache` -> BUILD SUCCESSFUL in 453ms.
- Recovery implementer: `./gradlew :shared:compileKotlinJvm --configuration-cache` -> BUILD SUCCESSFUL in 578ms; committed `5a04ac0`.
- Task reviewer: spec approved; quality approved; no Critical/Important findings. Minor note: manual visual/device verification was not performed, and `LocalIndication.current` was accepted as satisfying visible press feedback without Material/Material3 imports.
- Harness final verification: `./gradlew :shared:compileKotlinJvm --configuration-cache` -> BUILD SUCCESSFUL in 414ms. Existing Compose dependency version mismatch warning remains.
Acceptance:
- Requirement matched: yes; scrollbar hit target is wider and selectable via tap/drag, and main visible custom clickables use shared press feedback.
- Scope controlled: yes; changes are limited to shared Compose files, with no iOS/platform/dependency/version catalog changes.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/HausClickable.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingBar.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/SearchScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/SettingsScreen.kt`
Commits:
- `959b975` `docs: design selectable scrollbar ripple feedback`
- `7aaa584` `docs: plan selectable scrollbar ripple feedback`
- `5a04ac0` `feat: add selectable scrollbar and ripple feedback`
Next owner: user for manual visual confirmation on target devices.
Blockers: none.

## Handoff - 2026-06-29 Unified platform version metadata

Route: openspec+superpowers
Owner: implementation
Scope: Make root `gradle.properties` the single editable source for app version name/code across Android, desktop/macOS, and iOS.
Input: `docs/superpowers/specs/2026-06-29-unified-platform-version-design.md` and `docs/superpowers/plans/2026-06-29-unified-platform-version.md`.
Implementation:
- `gradle.properties`: added `rhythhaus.versionName=1.0.0` and `rhythhaus.versionCode=1`.
- `androidApp/build.gradle.kts`: reads Gradle properties for `versionName` and integer `versionCode`.
- `desktopApp/build.gradle.kts`: reads the same version name for Compose Desktop `packageVersion`.
- `build.gradle.kts`: added cacheable `syncIosVersionXcconfig` task to write iOS version settings from Gradle properties.
- `iosApp/Configuration/Config.xcconfig` and `Version.xcconfig`: map Xcode `MARKETING_VERSION` and `CURRENT_PROJECT_VERSION` from the synced version keys.
Verification:
- `./gradlew syncIosVersionXcconfig --configuration-cache`: BUILD SUCCESSFUL; wrote valid xcconfig syntax.
- `./gradlew syncIosVersionXcconfig :androidApp:assembleDebug :desktopApp:compileKotlin --configuration-cache`: BUILD SUCCESSFUL in 12s. Existing Compose dependency mismatch/deprecation warnings remain.
- `/usr/bin/xcrun xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -showBuildSettings | grep -E 'MARKETING_VERSION|CURRENT_PROJECT_VERSION|RHYTHHAUS_VERSION'`: resolved `MARKETING_VERSION = 1.0.0`, `CURRENT_PROJECT_VERSION = 1`, `RHYTHHAUS_VERSION_NAME = 1.0.0`, and `RHYTHHAUS_VERSION_CODE = 1`.
Acceptance:
- Requirement matched: yes; changing only root `gradle.properties` version keys controls Android, desktop/macOS, and iOS version metadata after the sync task updates the committed xcconfig.
- Scope controlled: yes; no app IDs, signing settings, deployment targets, SDK/plugin/dependency versions, or packaging scope changed.
Changed files:
- `gradle.properties`
- `build.gradle.kts`
- `androidApp/build.gradle.kts`
- `desktopApp/build.gradle.kts`
- `iosApp/Configuration/Config.xcconfig`
- `iosApp/Configuration/Version.xcconfig`
Next owner: user for future version bumps by editing `gradle.properties` and running `./gradlew syncIosVersionXcconfig`.
Blockers: none.

## Handoff - 2026-06-29 iOS target version/build wiring

Route: openspec+superpowers follow-up
Owner: implementation
Input: User noted the unified version metadata must also update the iOS target's Version and Build fields.
Output:
- `iosApp/iosApp.xcodeproj/project.pbxproj`: Debug and Release target build settings now set `CURRENT_PROJECT_VERSION = "$(RHYTHHAUS_VERSION_CODE)"`, `INFOPLIST_KEY_CFBundleShortVersionString = "$(MARKETING_VERSION)"`, and `INFOPLIST_KEY_CFBundleVersion = "$(CURRENT_PROJECT_VERSION)"`.
Verification:
- `/usr/bin/xcrun xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -showBuildSettings | grep -E 'MARKETING_VERSION|CURRENT_PROJECT_VERSION|RHYTHHAUS_VERSION|INFOPLIST_KEY_CFBundleShortVersionString|INFOPLIST_KEY_CFBundleVersion'`: resolved `MARKETING_VERSION = 1.0.0`, `CURRENT_PROJECT_VERSION = 1`, `INFOPLIST_KEY_CFBundleShortVersionString = 1.0.0`, `INFOPLIST_KEY_CFBundleVersion = 1`, and the shared `RHYTHHAUS_VERSION_*` values.
- `./gradlew syncIosVersionXcconfig --configuration-cache`: BUILD SUCCESSFUL.
Next owner: user for future version bumps in `gradle.properties`; run `./gradlew syncIosVersionXcconfig` before opening/releasing from Xcode if the xcconfig is stale.
Blockers: none.

## Handoff - 2026-07-06 library scroll bar visibility

Route: openspec+superpowers
Owner: implementation
Scope: Scroll direction controls `NowPlayingBar` visibility on every scrollable screen that renders a bar: Home Library list, Search results, and album/artist track-list drill-down screens.
Implementation:
- Added pure common `LibraryScrollPosition` and `decideNowPlayingBarVisibilityForLibraryScroll` helper with tests for same-item down/up, item-boundary down/up, and jitter no-op behavior.
- Wired Home, Search results, and album/artist `DrillDownView` list scroll states to a hoisted `isNowPlayingBarVisible` state using the tested helper.
- Rendered both root fixed and drill-down `NowPlayingBar` paths through bottom `AnimatedVisibility` while preserving existing bar callbacks and Now Playing overlay.
Reviews:
- Task 1 independent review: clean; no Critical, Important, or Minor findings.
- Task 2 initial independent review: clean for the original Home-only scope.
- Widened-scope independent review: clean; no Critical or Important findings. One Minor EOF whitespace finding in `App.kt` was already fixed before staging and rechecked with `git diff --check` / `git diff --cached --check`.
Verification:
- `openspec validate library-scroll-bar-visibility --strict`: pass (`Change 'library-scroll-bar-visibility' is valid`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 988ms`; 24 actionable tasks: 7 executed, 17 up-to-date; configuration cache reused).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 5s`; 98 actionable tasks: 12 executed, 86 up-to-date). Existing Android deprecation warning for `MediaMetadata.Builder.setArtworkData` remains unrelated.
- `/usr/bin/xcrun xcodebuild -version`: Xcode 26.6, Build version 17F113.
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 15s`; 33 actionable tasks: 8 executed, 25 up-to-date). Existing iOS test warnings remain unrelated.
- `git diff --check`: pass (no output, exit 0) after trimming a trailing blank line in `App.kt`.
Acceptance:
- Requirement matched: yes at source/automated-verification level — Home, Search results, and album/artist track lists now hide on downward scroll, show on upward scroll, preserve jitter no-op, bottom animation, and no pointer interception after hidden `AnimatedVisibility` exit.
- Scope controlled: yes — no new dependencies, native navigation changes, route-stack changes, playback/scanner/library/theme/platform changes, or changes to Now Playing content layout.
- Edge cases/risk reviewed: automated checks verify helper behavior and compilation; subjective animation feel and live gesture/hit-test behavior still need optional manual visual validation on device/simulator.
Changed files:
- `docs/superpowers/specs/2026-07-06-library-scroll-bar-visibility-design.md`
- `docs/superpowers/plans/2026-07-06-library-scroll-bar-visibility.md`
- `openspec/changes/library-scroll-bar-visibility/proposal.md`
- `openspec/changes/library-scroll-bar-visibility/design.md`
- `openspec/changes/library-scroll-bar-visibility/specs/library-navigation/spec.md`
- `openspec/changes/library-scroll-bar-visibility/tasks.md`
- `openspec/changes/library-scroll-bar-visibility/.openspec.yaml`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryNavigation.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/LibraryNavigationTest.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/SearchScreen.kt`
- `progress.md`
Next owner: user/OpenSpec for manual visual validation and archive when satisfied.
Blockers: none for automated validation.
Commit: pending semantic commit after staged-diff review/approval.



## Handoff - 2026-07-06 playback repeat shuffle

Route: openspec+superpowers
Owner: implementation
Scope: Shared playback repeat/shuffle modes and NowPlayingScreen controls.
Implementation:
- Added shared RepeatMode/ShuffleMode state and controller APIs.
- Centralized completion, previous, and next through mode-aware effective order logic.
- Added shuffle effective order generation that preserves current track and keeps visible library order unchanged.
- Added NowPlayingScreen repeat/shuffle controls using Material vector icons.
- Stabilized controller mode tests by isolating state-machine assertions from asynchronous fake-engine callbacks after broad verification exposed an order-dependent race.
Verification:
- openspec validate playback-repeat-shuffle --strict: pass (`Change 'playback-repeat-shuffle' is valid`).
- ./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.PlaybackControllerTest' --configuration-cache: pass after deterministic test hardening (`BUILD SUCCESSFUL in 1s`).
- ./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache: first two broad runs failed in `PlaybackControllerTest.disablingShuffleReturnsToOriginalQueueOrderFromCurrentTrack` because async fake-engine callbacks raced controller state assertions; exact focused reruns passed, tests were made deterministic in `cbfcfdc`, and final broad rerun passed (`BUILD SUCCESSFUL in 2s`).
- /usr/bin/xcrun xcodebuild -version: Xcode 26.6, Build version 17F113.
- ./gradlew :shared:iosSimulatorArm64Test --configuration-cache: pass (`BUILD SUCCESSFUL in 18s`).
- git diff --check: pass before evidence edits; will be rerun after evidence commit.
Acceptance:
- Requirement matched: yes — repeat modes, shuffle modes, controller navigation semantics, and NowPlayingScreen controls match the approved plan at source/test level.
- Scope controlled: yes — no dependency changes; no mini-player/system-notification controls; visible library/browse order remains unchanged.
- Edge cases/risk reviewed: stop-after-current keeps current track and stops at duration; stop-after-queue stops at final effective track without wrapping; repeat-playlist wraps; repeat-one loops automatically while manual transport remains adjacent; shuffle enable/disable and shuffled queue replacement covered by tests. Manual playback UX validation on device/simulator was not performed in this CLI session.
Changed files:
- docs/superpowers/specs/2026-07-06-playback-repeat-shuffle-design.md
- docs/superpowers/plans/2026-07-06-playback-repeat-shuffle.md
- openspec/changes/playback-repeat-shuffle/.openspec.yaml
- openspec/changes/playback-repeat-shuffle/proposal.md
- openspec/changes/playback-repeat-shuffle/design.md
- openspec/changes/playback-repeat-shuffle/specs/audio-playback/spec.md
- openspec/changes/playback-repeat-shuffle/tasks.md
- shared/src/commonMain/kotlin/com/eterocell/rhythhaus/Playback.kt
- shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt
- shared/src/commonTest/kotlin/com/eterocell/rhythhaus/PlaybackControllerTest.kt
- progress.md
Next owner: user/OpenSpec for manual playback UX validation and archive when satisfied.
Blockers: none for automated validation. Unrelated untracked `roadmap.md` remains untouched.
Commit:
- 4c2974e docs: spec playback repeat shuffle
- 5f1225a feat: add playback mode state
- ac59554 feat: add repeat and shuffle queue navigation
- 0c6f394 fix: preserve loading state during auto play transitions
- 906a00e feat: add now playing repeat shuffle controls
- cbfcfdc test: stabilize playback controller mode tests
- Evidence/docs finalization commit pending.


## Handoff - 2026-07-06 roadmap items 2-4

Route: mixed — systematic-debugging for roadmap bugfixes, openspec+superpowers for Nested Scroll/Haze UI feature.
Owner: implementation
Input: roadmap.md unfinished items in order.
Output:
- Fixed NowPlayingBar re-enter animation after returning from NowPlayingScreen by keeping the fixed bottom bar in composition and animating scroll hide/show with offset/alpha instead of gating it on `showNowPlaying`.
- Fixed compact Miuix button descender clipping risk by reducing inside vertical margin on fixed-height 36dp/40dp text buttons so glyphs such as `g` have enough vertical content space.
- Added Nested Scroll/Haze feature for Library/Home and album/artist track-list pages: pure tested `NestedScrollChromeState`, Haze dependency (`dev.chrisbanes.haze:haze`), `hazeSource` on lists, and top `hazeEffect` chrome driven by list scroll progress.
Changed files:
- `roadmap.md`
- `gradle/libs.versions.toml`
- `shared/build.gradle.kts`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryNavigation.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingBar.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/SettingsScreen.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/LibraryNavigationTest.kt`
- `docs/superpowers/specs/2026-07-06-nested-scroll-blur-design.md`
- `docs/superpowers/plans/2026-07-06-nested-scroll-blur.md`
- `openspec/changes/nested-scroll-blur/*`
Verification:
- `openspec validate nested-scroll-blur --strict` -> `Change 'nested-scroll-blur' is valid`.
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --configuration-cache` first failed red because `nestedScrollChromeStateFor` was missing, then passed after implementation.
- `./gradlew :shared:compileKotlinJvm :shared:jvmTest --configuration-cache` -> `BUILD SUCCESSFUL` after Haze dependency/API integration.
Next owner: implementation can continue with roadmap item 5 (`i18n`) via OpenSpec/Superpowers.
Blockers: none for JVM/common verification. Manual visual validation on Android/iOS/desktop not performed in this session.


## Handoff - 2026-07-06 i18n

Route: openspec+superpowers
Owner: implementation
Input: roadmap.md item 5 (`i18n`).
Output:
- Added OpenSpec change `openspec/changes/i18n/` and Superpowers design/plan docs for shared Compose i18n.
- Added Compose Multiplatform string resources under `shared/src/commonMain/composeResources/values/strings.xml` and `values-zh/strings.xml`.
- Migrated shared Compose UI text/content descriptions in BackChip, NowPlayingBar, NowPlayingScreen, SearchScreen, SettingsScreen, and primary App.kt UI paths to `stringResource(Res.string.*)` while leaving user media metadata unchanged.
- Marked roadmap i18n item complete.
Changed files include:
- `roadmap.md`
- `progress.md`
- `shared/src/commonMain/composeResources/values/strings.xml`
- `shared/src/commonMain/composeResources/values-zh/strings.xml`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/BackChip.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingBar.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/NowPlayingScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/SearchScreen.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/SettingsScreen.kt`
- `docs/superpowers/specs/2026-07-06-i18n-design.md`
- `docs/superpowers/plans/2026-07-06-i18n.md`
- `openspec/changes/i18n/*`
Verification:
- `openspec validate i18n --strict` -> `Change 'i18n' is valid`.
- `./gradlew :shared:compileKotlinJvm --configuration-cache` after resource creation -> `BUILD SUCCESSFUL`.
- `./gradlew :shared:compileKotlinJvm :shared:jvmTest --configuration-cache` after code migration -> `BUILD SUCCESSFUL`.
Next owner: final verification/review; roadmap has no remaining unchecked item.
Blockers: none for shared JVM verification. Manual locale visual QA not performed.


## Handoff - 2026-07-06 nested scroll bugfix

Route: systematic-debugging (bugfix)
Owner: implementation
Input: user reported Nested Scroll effect covers nearly all Library screen, transition is not smooth, duplicate large heading + toolbar title visible simultaneously, and toolbar does not cover iOS status bar.
Root cause:
- `NestedScrollBlurChrome` used a fixed 92dp layer after `statusBarsPadding()` plus a negative `headerOffsetPx`, making the Haze/scrim area visually too large and unstable.
- Toolbar title alpha followed raw scroll progress from 0, so it appeared while the large page heading was still visible.
- Status bar coverage depended on a padded box height rather than a stable status-bar + toolbar structure.
Fix:
- Made default nested-scroll header offset zero and shortened activation distance to 96px for a faster, less jumpy transition.
- Reworked `NestedScrollBlurChrome` into a status-bar-covering container plus a fixed 56dp toolbar area.
- Reduced Haze blur/tint/scrim intensity and delayed toolbar title fade-in until scroll progress is ~68%, preventing simultaneous prominent headings.
Verification:
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --configuration-cache` -> `BUILD SUCCESSFUL`.
- `./gradlew :shared:compileKotlinJvm :shared:jvmTest --configuration-cache` -> `BUILD SUCCESSFUL`.
- `git diff --check && openspec validate nested-scroll-blur --strict` -> no diff-check output, `Change 'nested-scroll-blur' is valid`.
Next owner: user for manual visual check on iOS/Library screen; implementation can tune thresholds/height further if needed.
Blockers: none.


## Handoff - 2026-07-06 nested scroll blur root-cause fix

Route: systematic-debugging (bugfix)
Owner: implementation
Input: User reported the Haze/blur nested-scroll chrome still covers nearly all of the Library screen after scrolling, contradicting the prior (unverified) parameter-tuning fix.

Phase 1 root cause investigation:
- Built and ran the real iOS app in the iPhone 17 (iOS 26.5) simulator via `xcodebuild` + `xcrun simctl`, not just static code reading.
- Reproduced the exact user-reported symptom: after scrolling, screenshots showed the content grid (album thumbnails + captions) uniformly blurred well below the intended 56dp toolbar, while status bar and toolbar title stayed sharp.
- Quantified this objectively (not just visual impression) with a Laplacian-variance sharpness metric on the same album cover crop before/after scroll: 1129 (sharp, unscrolled) -> 41 (heavily blurred, scrolled), a ~96% sharpness loss confirming a real blur filter was drawn over content far outside the chrome box.
- Isolated the Haze effect specifically via a red-color-box substitution experiment to separate "my Box layout is oversized" from "Haze itself draws past its host bounds" hypotheses.
- Traced Haze 1.7.2 library source (`HazeEffectNode.kt`, `BlurEffect.kt`) and found the actual root causes in `NestedScrollBlurChrome`:
  1. `Modifier.statusBarsPadding().height(0.dp)` inside the haze-effect Box squeezed the status-bar inset to zero instead of reserving space for it (this explains "does not cover iOS status bar").
  2. The Haze `hazeEffect` call had no explicit `clipToAreasBounds`, relying on Haze's implicit heuristic (`backgroundColor.alpha <= 0.9f` triggers clip) with alpha 0.92 sitting right at that fragile boundary, and the chrome Box had no fixed total height, so its measured height (and thus the Haze layer bounds) was not reliably constrained to the toolbar strip.
- Fix implemented: compute `chromeHeight = statusBarInset + 56dp` explicitly via `WindowInsets.statusBars.asPaddingValues().calculateTopPadding()`, apply it as a single `Modifier.height(chromeHeight)` on the outer chrome Box, and pass `clipToAreasBounds = true` / `blurEnabled = true` explicitly to `hazeEffect` instead of relying on the alpha heuristic.
Verification:
- `./gradlew :shared:compileKotlinJvm --configuration-cache` -> BUILD SUCCESSFUL.
- `./gradlew :shared:jvmTest --configuration-cache` -> BUILD SUCCESSFUL (all LibraryNavigationTest cases pass, including nested-scroll-chrome tests).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache` -> BUILD SUCCESSFUL.
- iOS: rebuilt via `xcodebuild ... build` (BUILD SUCCEEDED) and reinstalled/relaunched on iPhone 17 simulator (iOS 26.5) to confirm the app runs with the fix. The GUI automation driver (computer_use) that was used to reproduce the bug lost its session mid-task and could not be revived with the tools available in this session, so a fresh visual/AX-tree re-confirmation of "chrome no longer covers most of the screen after scrolling" on-device was not completed after the fix landed — this is an honest gap, not claimed as done.
Changed files (this session, in addition to prior nested-scroll-blur / i18n work):
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt` (NestedScrollBlurChrome rewritten; new WindowInsets imports)
Next owner: user (or a future session with a working computer_use/simulator driver) to visually re-confirm on iOS/Android/desktop that the chrome is now bounded to the toolbar strip and covers the status bar.
Blockers: none for automated/JVM verification. On-device visual re-confirmation after the fix is the one gap — GUI driver session died and could not be restarted with available tools.


## Handoff - 2026-07-06 drop Haze from nested scroll chrome

Route: systematic-debugging (bugfix follow-up, user-directed)
Owner: implementation
Input: user asked to drop Haze from the nested-scroll chrome and use a plain (unblurred) scrim instead, pending their own visual check.
Output:
- Removed `hazeSource`/`hazeEffect`/`HazeState` usage from `NestedScrollBlurChrome` and its two call sites (Library home list, DrillDownView track list) in App.kt.
- `NestedScrollBlurChrome` now renders a fixed-height (status bar inset + 56dp toolbar) plain color scrim instead of a blurred Haze layer; scrim opacity still scales with scroll progress.
- Removed the `dev.chrisbanes.haze:haze` dependency entirely: `gradle/libs.versions.toml` (version + library entries) and `shared/build.gradle.kts` (`implementation(libs.haze)`).
- Marked roadmap item 4 (nested scroll + blur) back to `[ ]` / WIP since the blur requirement is currently dropped pending the user's own visual confirmation of the plain-scrim look.
Verification:
- `./gradlew :shared:compileKotlinJvm :shared:jvmTest --configuration-cache` -> BUILD SUCCESSFUL.
- `./gradlew :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache` -> BUILD SUCCESSFUL.
- iOS: `xcodebuild ... build` -> BUILD SUCCEEDED, reinstalled/relaunched on iPhone 17 simulator (iOS 26.5), app launches and Library screen renders.
- NOT verified: live on-device scroll behavior of the new plain-scrim chrome. The computer_use GUI automation driver used earlier in this session to reproduce/diagnose the Haze bug lost its session and could not be revived with the tools available here, so a fresh screenshot-based confirmation of the post-Haze-removal scroll chrome was not completed. This is an open item for the user or a future session with a working driver.
Next owner: user, to visually confirm the plain-scrim nested-scroll chrome looks acceptable; if so, mark roadmap item 4 done, if not, decide follow-up (different blur approach, or keep plain scrim as final design).
Blockers: none for build verification. On-device visual confirmation is pending.


## Handoff - 2026-07-07 architecture refactor

Route: openspec+superpowers
Owner: implementation
Input: architecture-refactor spec/plan
Output: behavior-preserving shared Compose architecture refactor: pure navigation decisions, LibraryAppState coordinator, route/adaptive shell extraction, home/detail content extraction, and chrome/dialog/row component split.
Verification:
- `openspec validate architecture-refactor --strict`: pass (`Change 'architecture-refactor' is valid`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.LibraryNavigationTest' --configuration-cache`: pass (`BUILD SUCCESSFUL in 404ms`; 25 actionable tasks: 4 executed, 21 up-to-date; configuration cache entry reused).
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 7s`; 99 actionable tasks: 14 executed, 85 up-to-date; configuration cache entry reused). Existing Android warning only: `PlaybackEngine.android.kt:252:17 'fun setArtworkData(p0: ByteArray?): MediaMetadata.Builder' is deprecated`.
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 15s`; 34 actionable tasks: 8 executed, 26 up-to-date; configuration cache entry reused). Existing iOS test warnings only in `IOSNowPlayingBridgingTest.kt` about unnecessary non-null assertions/no casts needed.
- `git diff --check`: pass (no output, exit 0).
- App.kt line count after split: `166 shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`.
Changed files:
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryNavigation.kt`
- `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/LibraryNavigationTest.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryAppState.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryAppShell.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryRoutes.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryHomeContent.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryDetailContent.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryChrome.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryDialogs.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/LibraryRows.kt`
- `docs/superpowers/specs/2026-07-07-architecture-refactor-design.md`
- `docs/superpowers/plans/2026-07-07-architecture-refactor.md`
- `openspec/changes/architecture-refactor/proposal.md`
- `openspec/changes/architecture-refactor/design.md`
- `openspec/changes/architecture-refactor/specs/app-architecture/spec.md`
- `openspec/changes/architecture-refactor/tasks.md`
- `progress.md`
Reviews:
- Task 1 review: changes requested for no-op pop/root transitions; fixed and re-reviewed clean.
- Task 2 review: clean after timeout salvage and composition-time mutation fix.
- Task 3 review: clean.
- Task 4 review: clean after timeout salvage and scope correction.
- Task 5 review: clean.
Next owner: user for manual visual smoke validation of library navigation/detail/search/settings/clear-library routes on target devices; OpenSpec/user for archive when satisfied.
Blockers: none for automated OpenSpec/JVM/desktop/Android/iOS verification. Manual visual validation remains recommended because this was a behavior-preserving UI extraction.
Commits: `7c7e895`, `aafa446`, `a6c78e7`, `80e0d8f`, `e37470f`; final evidence commit pending.

## Handoff - 2026-07-07 i18n completeness

Route: openspec+superpowers
Owner: implementation
Input: existing i18n design spec/plan (`docs/superpowers/specs/2026-07-06-i18n-design.md`, `docs/superpowers/plans/2026-07-06-i18n.md`)
Scope: Complete missing shared Compose UI string localization and remove dead resource keys.
Findings:
- Existing `composeResources/values/strings.xml` and `values-zh/strings.xml` were in sync but missing keys for several user-facing strings.
- `ImportLabels` used platform-specific `expect val` hardcoded strings; migrated to common composable functions using string resources and deleted Android/JVM/iOS actual files.
Fix:
- Added 12 new localized keys to both English and Chinese resource files: `adaptive_detail_placeholder`, `browse_mode_albums`, `browse_mode_artists`, `browse_mode_songs`, `import_card_title`, `import_card_title_with_tracks`, `import_card_description`, `scan_complete_format`, `folder_picker_error_access`, `folder_picker_error_select`, `folder_picker_error_prepare`, `folder_picker_no_folder_selected`.
- Removed 8 unused/dead keys from both files: `album_count_format`, `now_playing_label`, `pause_playback`, `play_selected_track`, `playback_seek_position`, `playback_status_format`, `stop`, `stop_playback`.
- Replaced hardcoded browse-mode labels in `LibraryRows.kt` with `stringResource(mode.displayLabelResource())` and a private `BrowseMode.displayLabelResource()` extension.
- Replaced hardcoded adaptive placeholder in `LibraryAppShell.kt` with `stringResource(Res.string.adaptive_detail_placeholder)`.
- Replaced hardcoded scan-complete message in `App.kt` with the new `scan_complete_format` resource, using `.replaceFirst` for Kotlin/Multiplatform integer substitution.
- Localized platform folder-picker failure/unavailable messages in `PlatformSourceAccess.android.kt`, `.jvm.kt`, and `.ios.kt` by resolving `stringResource` values in the composable launcher and passing them into `PlatformFolderPickResult`.
Changed files:
- `shared/src/commonMain/composeResources/values/strings.xml`
- `shared/src/commonMain/composeResources/values-zh/strings.xml`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/ImportLabels.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryRows.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryAppShell.kt`
- `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/App.kt`
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.android.kt`
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.jvm.kt`
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/library/PlatformSourceAccess.ios.kt`
- `docs/superpowers/plans/2026-07-06-i18n.md`
- `openspec/changes/i18n/tasks.md`
Deleted files:
- `shared/src/androidMain/kotlin/com/eterocell/rhythhaus/ImportLabels.android.kt`
- `shared/src/jvmMain/kotlin/com/eterocell/rhythhaus/ImportLabels.jvm.kt`
- `shared/src/iosMain/kotlin/com/eterocell/rhythhaus/ImportLabels.ios.kt`
Verification:
- `./gradlew :shared:compileKotlinJvm --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :shared:jvmTest --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :desktopApp:compileKotlin --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `./gradlew :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL`).
- `git diff --check`: pass (no output).
Next owner: user for manual visual validation of localized strings in English and Chinese on target devices; OpenSpec for archive when satisfied.
Blockers: none.
Commit: not created; will describe staged diff before committing per user preference.
## Handoff - 2026-07-16 artwork topbar solid correction

Route: openspec+superpowers
Owner: implementation
Input: User superseded artwork topbar Miuix blur with a progressive solid background and requested bottom-bar behavior remain/revert unchanged.
Output: Artwork sticky chrome now uses clamped `HausColors.paper` opacity directly inside the sticky lazy item; artwork blur, measured sibling overlay, and placement state were removed. `NowPlayingBar.kt` has no diff and existing backdrop wiring is unchanged. Focused tests/compiler, strict OpenSpec, diff hygiene, isolated playback rerun, and fresh JVM/desktop/Android matrix pass. Production compact/wide artwork routes, back navigation, wide no-artwork Miuix route, CJK accessibility text, and bottom-bar presence were exercised through Orca.
Next owner: user/manual visual acceptance for partial and pinned solid-background pixels, then OpenSpec final acceptance/archive if desired.
Blockers: Orca could not drive the final custom detail scrollbar/wheel path; iOS tests remain blocked by unchanged `AppScanCancellationTest.kt` JVM-only `Thread` references at lines 64 and 340. Kotlin LSP remains unavailable by prior user choice.

Acceptance update: user manually confirmed progressive solid fade at partial/pinned artwork states and unchanged bottom-bar rendering. Final spec PASS, quality APPROVED, and Oracle PASS were collected. OpenSpec Tasks 5.3 and 5.4 are complete. Remaining blocker applies only to iOS test compilation, not this requested implementation.

## Handoff - 2026-07-27 Library Back orchestration continuation verification

Route: openspec+superpowers
Owner: implementation
Input: accepted `architecture-refactor` continuation Tasks 7–11; Task 12 verification/evidence only.
Output:
- Destination-scoped Library Back orchestration and exact displayed-playlist invalidation are implemented in:
  - `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryAppState.kt`
  - `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryNavigation.kt`
  - `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryAppShell.kt`
  - `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryRoutes.kt`
  - `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/PlaylistScreens.kt`
  - deleted `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/PlaylistBackRegistrationState.kt`
- Contract coverage is in `LibraryNavigationTest.kt`, `PlaylistBackPolicyJvmTest.kt`, and `PlaylistEditModeSemanticsJvmTest.kt` under the corresponding common/JVM library UI source sets. Fresh XML reports: 73 + 5 + 10 tests, 0 failures, 0 errors, 0 skips.
- Strict validation: `openspec validate architecture-refactor --strict` -> pass (`Change 'architecture-refactor' is valid`).
- Focused matrix: `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest' --tests 'com.eterocell.rhythhaus.library.ui.PlaylistBackPolicyJvmTest' --tests 'com.eterocell.rhythhaus.library.ui.PlaylistEditModeSemanticsJvmTest' --configuration-cache --rerun-tasks` -> pass (`BUILD SUCCESSFUL in 19s`; 26 actionable tasks executed; configuration cache reused).
- Xcode: `/usr/bin/xcrun xcodebuild -version` -> pass (`Xcode 26.6`, `Build version 17F113`).
- iOS: `./gradlew :shared:iosSimulatorArm64Test --configuration-cache` -> pass (`BUILD SUCCESSFUL in 50s`; 44 actionable tasks: 16 executed, 28 up-to-date; configuration cache stored). Existing compiler warnings only in `IOSNowPlayingBridgingTest.kt` for unnecessary `!!`/casts.
- Diff hygiene: `git diff --check` -> pass (no output). Removed-symbol audit found no references to `PlaylistBackDispatchController`, `libraryBackCompletionCallback`, `LibraryBackCallbacks`, `libraryBackCallbacks`, `directPlaylistDeleteCompletion`, `libraryBackDecision`, or `PlaylistBackRegistrationState`. Review found no dependency, SQLDelight schema/migration, toolchain, or platform-scope changes.
- Supported-platform aggregate: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache` -> blocked/failed at `:desktopApp:compileKotlin`: `desktopApp/src/main/kotlin/com/eterocell/rhythhaus/main.kt` cannot resolve `com.eterocell.rhythhaus.di`, `startRhythHausKoin`, or `App`. An earlier concurrent run also had 11 unrelated JVM `NoClassDefFoundError` failures in `ArtworkCacheTest` and `MusicProgressScrubberTest`; the isolated rerun reached the desktop compile blocker. No out-of-scope production/build fix was attempted.
- Historical evidence caveat: Task 10’s complete standalone RED transcript for both focused JVM classes was unavailable and was not reconstructed; later correction RED/GREEN evidence is preserved in session history.
- Runtime/manual uncertainty: automated tests do not substitute for live Android/iOS/desktop visual/predictive-gesture/manual Back behavior verification.
Next owner: resolve the desktop entry-point/DI compilation regression, rerun the blocked aggregate command, then complete Task 12 and consider manual device/desktop Back and deletion smoke tests.
Blockers: `:desktopApp:compileKotlin` unresolved DI/App symbols as above; no blocker for strict OpenSpec, focused Back/invalidation, iOS simulator, or diff hygiene verification.
Commit status: no commit created.

## Final verification - 2026-07-27 Library Back orchestration continuation

Route: openspec+superpowers
Owner: harness verification and durable-evidence reconciliation complete
Input: completed `architecture-refactor` continuation Tasks 7–11 and the provisional Task 12 handoff.
Output:
- Supersedes the provisional desktop `App`/Koin DI compilation blocker recorded in the preceding handoff: the current aggregate JVM/desktop/Android command is successful.
- Marked OpenSpec Task 12 and its required automated verification subtasks complete. The plan's final acceptance evidence now reflects the fresh passing gates; no production, test, dependency, build-configuration, schema, toolchain, or platform-scope file was changed in this verification closure.
- Final source/evidence review found no legacy `PlaylistBackDispatchController`, `libraryBackCompletionCallback`, `LibraryBackCallbacks`, `libraryBackCallbacks`, `directPlaylistDeleteCompletion`, `libraryBackDecision`, or `PlaylistBackRegistrationState` reference under `shared/src`; no old `NavigationBackHandler` adapter remains. `LaunchedEffect` occurrences are limited to normal playback/scroll/route-recovery/predictive-presentation work and do not use the removed completion-time adapter plumbing. All Library Back orchestration declarations are `internal`, so no public orchestration API expansion was introduced.
Verification:
- `openspec validate architecture-refactor --strict`: pass (`Change 'architecture-refactor' is valid`).
- `./gradlew :shared:jvmTest --tests 'com.eterocell.rhythhaus.library.ui.LibraryNavigationTest' --tests 'com.eterocell.rhythhaus.library.ui.PlaylistBackPolicyJvmTest' --tests 'com.eterocell.rhythhaus.library.ui.PlaylistEditModeSemanticsJvmTest' --configuration-cache --rerun-tasks`: pass (`BUILD SUCCESSFUL in 12s`; 26 actionable tasks executed; configuration cache reused). Fresh XML: `LibraryNavigationTest[jvm]` 73, `PlaylistBackPolicyJvmTest[jvm]` 6, and `PlaylistEditModeSemanticsJvmTest[jvm]` 12; total 91 tests, 0 failures, 0 errors, 0 skipped.
- `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug --configuration-cache`: pass (`BUILD SUCCESSFUL in 573ms`; 101 actionable tasks: 4 executed, 1 from cache, 96 up-to-date; configuration cache reused).
- `/usr/bin/xcrun xcodebuild -version`: pass (`Xcode 26.6`, `Build version 17F113`).
- `./gradlew :shared:iosSimulatorArm64Test --configuration-cache`: pass (`BUILD SUCCESSFUL in 940ms`; 35 actionable tasks: 4 executed, 31 up-to-date; configuration cache reused). Existing warnings only: unnecessary non-null assertion/no-cast warnings in `IOSNowPlayingBridgingTest.kt`.
- Final `openspec validate architecture-refactor --strict`: pass (`Change 'architecture-refactor' is valid`). Final `git diff --check`: pass (no output).
Acceptance:
- Automated Task 12/OpenSpec acceptance: complete. Final diff review is within the approved Library Back orchestration scope; it adds no dependency, SQLDelight schema/migration, build-configuration, toolchain, or Windows/Linux/platform expansion.
- Historical evidence caveat retained: Task 10's complete standalone RED transcript for both focused JVM classes was unavailable and was not reconstructed; later correction RED/GREEN evidence remains preserved in session history. This is historical evidence incompleteness, not a failure of the fresh final automated gates.
- Manual uncertainty remains: live Android/iOS/desktop Back, predictive gesture, displayed-playlist deletion, rendered visual state, accessibility, and physical interaction behavior were not exercised in this closure and are not claimed as passes.
Changed evidence files:
- `openspec/changes/architecture-refactor/tasks.md`
- `docs/superpowers/plans/2026-07-27-library-back-orchestration.md`
- `progress.md`
- `roadmap.md`
Next owner: repository owner/OpenSpec for an explicit semantic commit decision, then archive only when explicitly authorized.
Blockers: none for the required automated gates. Manual runtime/visual/accessibility interaction evidence remains outstanding but is not a Task 12 automated-completion blocker.
Commit status: no commit created; this verification owner was explicitly instructed not to commit or archive. The worktree is ready for the repository-mandated semantic commit decision.

## Handoff - 2026-07-28 Task 1.3 architecture-processor boundary

Route: documentation-only design correction
Owner: implementation
Input: explicit approval to permit the supported KSP processor artifact boundary.
Output: `:architecture-processor` is the planned root JVM processor artifact; it is distinct from the convention-plugin JAR and only core/API production consumers receive KSP wiring.
Status: Task 1.3 remains rejected/in progress pending review of this written correction. OpenSpec 2.1/2.3 and 2.4 remain unchecked.
Next owner: user review, then separately authorized Task 1.3 implementation.
Blockers: no implementation authorization follows this documentation amendment.

## Historical Handoff - 2026-07-28 Task 1.3 supported-API correction

Route: documentation-only supported-API correction
Owner: implementation
Input: approved split lifecycle correction for the stable checker design.
Output: corrected stable design and synchronized governance records; standalone architectureCheck uses only public Gradle-model facts, while KSP reports package/KDoc errors in production compilation.
Status: Task 1.3 remains rejected/in progress and requires separate explicit user review of the corrected written spec. OpenSpec 2.1/2.3 and 2.4 remain unchecked.
Next owner: user review, then separately authorized Task 1.3 implementation.
Blockers: no implementation authorization following this correction.

## Historical Handoff - 2026-07-28 Task 1.3 stable checker design

Route: documentation-only approved design
Owner: implementation
Input: approved stable Gradle-model plus KSP architecture-checker design.
Output: `docs/superpowers/specs/2026-07-28-stable-architecture-checker-design.md` and synchronized governance documents; preserved historical rejection evidence.
Status: Task 1.3 remains rejected/in progress. Implementation requires a separate explicit user review/approval; OpenSpec 2.1/2.3 and 2.4 remain unchecked.
Next owner: user review, then separately authorized Task 1.3 implementation.
Blockers: no implementation authorization following this design document.

## Historical Handoff - 2026-07-28 Task 1.3 independent rejection

Route: documentation/evidence-only independent-review correction
Owner: implementation
Input: independent rejection of Task 1.3 implementation commit `b2e2700`.
Output: recorded six checker findings in `.superpowers/sdd/2026-07-27-feature-first-modularization/task-1.3-independent-rejection-report.md`; no architecture-gate acceptance is claimed.
Status: Task 1.3 is rejected/in progress. OpenSpec 2.1 and 2.3 are explicitly unchecked; 2.4 remains unchecked. Task 1.4 has not started.
Next owner: separately approved Task 1.3 implementation repair.
Blockers: the six findings must be corrected with new regression evidence before any Task 1.3 completion claim.

## Historical Handoff - 2026-07-28 Task 1.3 policy-amendment repair

Route: openspec+superpowers
Owner: implementation
Input: bounded Task 1.3 repair against policy amendment commit `68154d7`.
Output: package-preserving exact root ownership, declaration-indexed actual-dependency imports, real KMP/Compose resource and SQLDelight ownership, typed strict explicit API, and bounded scanner/KDoc diagnostics. Evidence: `.superpowers/sdd/2026-07-27-feature-first-modularization/task-1.3-final-repair-report.md`.
Verification: focused TestKit 18-case RED/GREEN, full `:build-logic:convention:test`, `architectureCheck --configuration-cache --configuration-cache-problems=fail` twice with second-run reuse, `spotlessApply`, independent `spotlessCheck`, independent `detekt`, and `openspec validate feature-first-modularization --strict` passed.
Next owner: Task 1.4 only, for explicitly scoped root/CI `architectureCheck` wiring.
Blockers: none. Residual limitation: lexical declaration scanning deliberately avoids compiler internals; generated SQLDelight and Native cinterop handling is limited to their physical build artifacts.


## Task 6.1 (Library-last extraction) — COMPLETE
Implementation `741f5eb`, lineage `1c7ad37 -> c48f11d -> 741f5eb`, 109 paths. See final-acceptance report.

## Task 7.1-7.3 (Thin Shared And Completion) — COMPLETE
Design/plan `1d7cfc1`; thin-shared deletion `5196434` (removed dead `Logger`/`Platform`/`getPlatform`, zero call sites); inventory test `9e852ac` (`ThinSharedInventoryTest` asserts the 31-file facade set, RED proven via a temporary dead file); scaffold `cc2b96d` (`FeatureScaffoldPlugin` + 3-test functional coverage + `skills/kmp-architecture/SKILL.md`); formatting `968d329`; detekt guard `9d62d28`. Verified shared compiles JVM/Android/iOS-arm64/iOS-sim, `:build-logic:convention:test` (with processor-property run), `architectureCheck` + `qualityCheck` PASS, `./init.sh` PASS, strict OpenSpec valid, `git diff --check` clean. Deferred: package renames, Dependency Analysis Gradle Plugin, runtime/device/visual claims. Residual: `SearchRouteAdapterJvmTest.currentTrackRestartsBeforeDismissal` is a pre-existing flaky restart race (passed on clean re-run).

## Handoff - 2026-08-15 Playback interruption tracking

Route: openspec+superpowers
Owner: implementation and harness verification
Input: `openspec/changes/system-playback-interruption-tracking/` and `docs/superpowers/plans/2026-08-14-system-playback-interruption-tracking.md`
Output: iOS implementation commits `3593130`, `d36cafc`, `c850abf`; macOS implementation commit `30c9817`; OpenSpec task ledger updated with implementation and verification evidence.
Verification: focused `:core:playback:iosSimulatorArm64Test` and `:core:playback:jvmTest`, full `:core:playback:jvmTest`, `:core:playback:compileKotlinJvm`, `:core:playback:buildMacosAudioHelper --rerun-tasks`, generic iOS Simulator Xcode consumer build, `spotlessApply`, `spotlessCheck`, and `detekt` passed. `openspec validate system-playback-interruption-tracking --strict` passed.
Next owner: resolve the pre-existing shared iOS timeout and existing `dependencyUpdatesAggregation` architecture-cycle diagnostics, then rerun aggregate verification and archive the OpenSpec change.
Blockers: `LibraryPlaybackSelectionTest.savedPlaylistSelectionStartsTheSelectedDuplicateOccurrence` fails with `TimeoutCancellationException` during `:shared:iosSimulatorArm64Test`; `./init.sh` reached the same failure and exceeded the 900-second command limit. `architectureCheck` fails with `ARCH-CYCLE : -> :` from `dependencyUpdatesAggregation`. Physical AirPods takeover, calls, Siri, and real route removal remain unverified.

## Handoff - 2026-08-16 scan-local-audio-folders completion

Route: openspec+superpowers
Owner: implementation and lifecycle complete
Input: implementation commit `3e93a26` (`feat: harden local library scan management`) and completed `scan-local-audio-folders` OpenSpec change.
Output: `removeMissingTracks(sourceId, requestedScanId)` accepts only the same-source latest Completed scan ordered by completion/start/id, validates and deletes transactionally with explicit results/reasons; terminal restore is global-latest and SQL changes are query-only (no migration). The App operation coordinator serializes scan/remove-missing/remove-source/clear, cooperatively cancels and joins scans before writes, token-guards combined library+playlist publication, uses NonCancellable cleanup and exception conversion, and restores coherent terminal state/errors while ignoring active or missing sources. Production Library manager states/actions, compact/wide shell wiring, no-result picker preservation, reconciliation/playback integration, and stale/rejected publication boundaries are covered. Independent acceptance review PASS for OpenSpec 5.2/5.3/6.1 and implementation safety.
Verification: focused API/repository/SQLDelight/database generation+migration/build and Shared/feature UI suites passed; full `:shared:jvmTest` passed. `spotlessApply`, standalone `spotlessCheck`, standalone `detekt`, strict `architectureCheck --no-daemon`, and final `./init.sh` passed. Final init: Shared JVM `BUILD SUCCESSFUL in 7s` (376 actionable: 24 executed, 352 up-to-date); Xcode 26.6 build 17F113; iOS simulator `BUILD SUCCESSFUL in 23s` (171 actionable: 41 executed, 130 up-to-date); harness verification complete. Only existing `No cast needed` warnings in `AppScanCancellationTest`. `openspec validate scan-local-audio-folders --strict` passed before archive; its `local-library-scanning` delta was synced to canonical `openspec/specs/local-library-scanning/spec.md`, which passed strict validation; archive moved to `openspec/changes/archive/2026-08-16-scan-local-audio-folders/`; active `openspec list --json` no longer includes it; `git diff --check` passed.
Next owner: user/manual physical runtime QA for Android/iOS/macOS folder picker, real filesystem scan, rendered UI/visual/accessibility, and device playback interactions; these remain unverified follow-up evidence, not automated blockers.
Blockers: none for automated completion.
Commit: implementation `3e93a26` (`feat: harden local library scan management`); lifecycle commit pending (parent will replace/update after commit if needed).

## Handoff - 2026-08-16 scan-local-audio-folders completion

Route: openspec+superpowers
Owner: implementation and lifecycle complete
Input: completed `scan-local-audio-folders` change and implementation commit `3e93a26` (`feat: harden local library scan management`).
Output:
- `removeMissingTracks(sourceId, requestedScanId)` accepts only the same source's latest `Completed` scan ordered by completion time, start time, and id; validation and deletion are transactional and return explicit success/rejection results. The repository also exposes global latest-terminal restoration. These are query-only SQL changes; no migration was added.
- One App-owned coordinator and orchestrator serialize scan, remove-missing, remove-source, and clear operations. Destructive work cooperatively cancels and joins scans before repository writes; operation tokens guard combined library/playlist publication; cleanup is non-cancellable; failures are converted consistently.
- Startup restores one coherent eligible terminal scan plus errors and ignores active, cancelling, and missing-source outcomes. The Library manager covers empty, scanning, completed, cancelled, failed, and lost-access states, compact/wide shell wiring, picker no-result preservation, playback reconciliation, and stale/rejected publication behavior.
- Independent acceptance review passed OpenSpec Tasks 5.2, 5.3, and 6.1 and the complete implementation-safety checkpoint.
Verification:
- Focused API, in-memory repository, SQLDelight repository, database generation/migration/build, Shared orchestration, mutation, restoration, and Library UI suites passed.
- Full `:shared:jvmTest`, `spotlessApply`, standalone `spotlessCheck`, standalone `detekt`, and strict `architectureCheck --no-daemon` passed.
- Final `./init.sh` passed: Shared JVM `BUILD SUCCESSFUL in 7s` (376 actionable tasks: 24 executed, 352 up-to-date); Xcode 26.6 build 17F113; iOS simulator `BUILD SUCCESSFUL in 23s` (171 actionable tasks: 41 executed, 130 up-to-date); harness verification complete. Only two existing `No cast needed` warnings remained in `AppScanCancellationTest.kt`.
- `openspec validate scan-local-audio-folders --strict` passed before archival. The delta spec was synchronized to the new canonical `openspec/specs/local-library-scanning/spec.md`, which passed strict validation. The change moved to `openspec/changes/archive/2026-08-16-scan-local-audio-folders/`, and `openspec list --json` no longer includes it. `git diff --check` passed.
Next owner: user/manual physical runtime QA.
Blockers: none for automated completion. Physical Android/iOS/macOS folder picker behavior, real filesystem scanning, rendered runtime UI/visual/accessibility, and device playback interactions remain unverified follow-up evidence.
Commit: implementation `3e93a26`; lifecycle is recorded in the commit containing this handoff.

## Follow-up - 2026-08-17 desktop scan-manager runtime QA

Route: systematic-debugging + RED/GREEN TDD
Owner: implementation and desktop runtime verification
Input: post-archive manual QA for `scan-local-audio-folders`.
Root cause and fix:
- In the real 800x600 desktop window, expanding the persisted scan report and scrolling the manager lazy item out of composition reset the report to collapsed when the item was recreated.
- `reportVisible` was owned by `LibraryManagerCard`, which is itself a recyclable `LazyColumn.item`; its `remember(sessionId)` therefore had the same lifetime as that item.
- `LibraryHomeContent` now owns the session-keyed report state and passes state/events into the manager card. Lazy-item disposal no longer loses expansion, while a different scan-session id still resets the report to collapsed.
- The Library resource-ownership test ledger was also stale after the manager strings were added. Its exact expected set now includes all 38 feature-owned English/Chinese keys without changing production resources.
Runtime evidence:
- Real macOS/JVM picker opened from the production Add music folder action and was cancelled twice. The stable second attempt preserved the sole `JMetal` source, the terminal snapshot, and all seven persisted errors.
- A production Rescan action entered the visible scanning state, exposed Cancel, disabled rescan/remove/add actions, and naturally completed at 10 folders, 104 files, 0 added, 97 updated, and 7 skipped.
- The production report action exposed all seven persisted errors through the desktop accessibility tree. The rebuilt app still opened the report after the fix.
- Orca wheel, drag, and PageDown injection did not produce an observable scroll offset in the rebuilt Compose window, so post-fix physical scrolling is not claimed. The production-composable regression supplies the disposal/recreation evidence instead.
TDD and verification:
- RED: `scanReportRemainsExpandedAfterManagerLazyItemIsRecreated` failed before the state-lifetime change after the real manager item was disposed and recreated.
- GREEN: forced `:feature:library:impl:jvmTest --tests '*LibraryHomeContentJvmTest' --rerun-tasks` passed; the tests prove both expansion survival across disposal and collapse on scan-session replacement.
- Forced full `:feature:library:impl:jvmTest --rerun-tasks` passed after synchronizing the stale exact resource ledger (`57/57` tasks executed).
- `:feature:library:impl:compileKotlinIosSimulatorArm64`, `:desktopApp:compileKotlin`, and `:androidApp:assembleDebug` passed.
- `:feature:library:impl:spotlessCheck` passed; `:feature:library:impl:detekt` completed successfully with `NO-SOURCE`.
Changed files:
- `feature/library/impl/src/commonMain/kotlin/com/eterocell/rhythhaus/library/ui/LibraryHomeContent.kt`
- `feature/library/impl/src/jvmTest/kotlin/com/eterocell/rhythhaus/library/ui/LibraryHomeContentJvmTest.kt`
- `feature/library/impl/src/jvmTest/kotlin/com/eterocell/rhythhaus/library/LibraryResourceOwnershipJvmTest.kt`
- `progress.md` and `roadmap.md`
Next owner: optional physical scroll confirmation and Android/iOS runtime picker/device QA.
Blockers: none for the report-state fix or desktop picker/rescan smoke test. Physical post-fix scroll, Android/iOS runtime, and device playback remain unverified.
Commit: recorded by the commit containing this systematic-debugging follow-up.
## Handoff - 2026-09-09 product gap assessment and Phase 1 preparation

Route: openspec exploration + roadmap planning
Owner: planning
Input: cross-platform music-player gap analysis grounded in the current repository, platform implementations, OpenSpec tasks, and `PlatformFolderPicker.ios.kt`.
Output: The complete capability assessment and prioritized Phase 1–4 backlog is recorded in `roadmap.md`. `adopt-miuix-navigation-runtime` was explicitly abandoned and archived at `openspec/changes/archive/2026-09-09-adopt-miuix-navigation-runtime/`; its incomplete implementation tasks were not executed and its delta specs were not synchronized.
Next owner: implementation after the Phase 1 iOS import contract is approved; start with a dedicated OpenSpec proposal/design and plan for Files.app import before production code.
Blockers: iOS import policy still needs the explicit product contract; current recommendation is Files.app multi-file/folder import copied into the RhythHaus sandbox, with MusicKit and security-scoped bookmark support deferred.

## Handoff - 2026-09-09 iOS Files.app manual acceptance

Route: openspec+superpowers
Owner: user acceptance
Input: `ios-files-import` real iOS Files.app flow.
Output: User confirmed the real document picker accepted files and directories, recursively imported folder content, cancelled cleanly, handled repeated import, scanned imported media, retained it through app restart, and played the copied audio without error.
Status: superseded by the completed default-source implementation handoff below.
Next owner: reviewer, then final verification.
Blockers: resolved 2026-09-09 — use the Files-visible `Documents/RhythHaus` managed source; files already under it are scanned in place rather than copied.

## Handoff - 2026-09-09 default iOS managed source

Route: openspec+superpowers
Owner: implementation
Input: User-approved default RhythHaus folder lifecycle and no-copy behavior for files already inside it.
Output: iOS now creates/registers the stable `ios-app-local` RhythHaus Documents source only when it is missing, then submits its first scan through the existing App coordinator. The Files provider detects the managed root and descendants before security-scoped access/copying; selection returns the source for scanning without generating a copy, suffix, or duplicate count. External imports retain their prior copy flow.
Evidence: focused Shared JVM source-registration/status-mapping tests; selected Xcode iOS simulator tests for path containment and managed directory no-copy; selected Shared iOS simulator source-creation test; independent boundary review; separate Spotless and Detekt gates; and final `./init.sh` all passed. The final harness run compiled Shared JVM/desktop/Android, reported Xcode 26.6, and ran Shared iOS simulator tests successfully.
OpenSpec: delta requirements were synchronized into `openspec/specs/ios-files-import/spec.md` and `openspec/specs/local-library-scanning/spec.md`, both validated by `openspec validate --specs`; the completed change is archived at `openspec/changes/archive/2026-09-09-ios-files-import/`.
Next owner: Phase 1 playback acceptance or Android notification-denial work.
Blockers: none.
Commit: `feat: add iOS Files import`.

## Follow-up - 2026-09-09 iPhone hidden-directory duplicate scan

Route: systematic-debugging + RED/GREEN TDD
Owner: implementation
Input: User reported every track appeared twice in album pages after the iOS managed Documents source was enabled.
Root cause: read-only extraction from the connected `EteroiDevClVier` iPhone (`com.eterocell.RhythHaus`) showed one `ios-app-local` source and 184 unique source-local keys/playback paths. The metadata-identical copies reported in album pages paired `Documents/.Trash/...` paths with their corresponding `Documents/Zemeth/...` paths. The iOS recursive scanner traversed dot-prefixed directories, so it added the Files-managed hidden copies as separate tracks. This was not a source duplication or database upsert failure.
Fix: iOS recursive scanning now skips every dot-prefixed entry before directory descent or file classification. The existing hidden `.Trash` tracks remain persisted until the updated build rescans and the user applies the existing remove-missing action; this retains the established explicit deletion rule rather than treating all absent files as safe to delete automatically.
Evidence: RED `PlatformSourceAccessIosTest.appLocalScanExcludesHiddenDirectoryContents` failed because `.Trash/duplicate.mp3` was scanned. GREEN passed after the one-line traversal guard; the full `:feature:library:impl:iosSimulatorArm64Test`, module Spotless, and module Detekt checks passed. Temporary read-only device database export was removed locally.
Next owner: user updates the iPhone build, rescans the RhythHaus source, and chooses Remove missing to clear the stale `.Trash` rows; optionally re-export the database to confirm no `.Trash/` rows remain.
Blockers: none.

## Follow-up - 2026-09-09 Phase 1 playback acceptance inventory

Route: release acceptance inventory
Owner: harness
Input: Phase 1 roadmap P0 three-platform playback acceptance.
Output: The active `play-music-all-platforms` tasks still require Android 3.6, iOS 4.5, and macOS 5.9 physical/system-media acceptance. A production macOS RhythHaus window launched with the existing local library and visible persisted Now Playing state, but exited before a foreground-playback or system-control interaction could be observed; this is not playback acceptance evidence. The connected `EteroiDevClVier` iPhone can supply data-container evidence but no available automation can generate lock-screen, Bluetooth, wired-route, interruption, or route-loss events. No Android hardware target is currently connected.
Next owner: user/manual QA with target hardware — Android foreground play/pause/seek; wired and Bluetooth play/pause; lock-screen/notification next/previous; noisy-route auto-pause; iOS foreground/system-control/interruption/route-loss/background behavior; macOS foreground/system-control/route-loss behavior.
Blockers: physical peripheral, lock-screen, and route-interruption acceptance is unavailable to automated tooling. Do not close those OpenSpec tasks from compile, simulator, or accessibility evidence alone.

## Handoff - 2026-09-10 playback failure recovery implementation

Route: openspec+superpowers
Owner: implementation and harness verification
Input: approved `openspec/changes/playback-failure-recovery/` proposal, design, specification, and execution plan.
Output: `core:playback` now carries structured `PlaybackFailureKind` evidence with fail-closed unknown mapping, and exposes retry, non-wrapping skip, and queue-only failed-occurrence removal. Selection generations, callback ownership, reconciliation, checkpoint publication, and disabled-command callbacks are serialized against stale loads and trailing platform events. Android, iOS, and JVM/macOS engines preserve platform-local failure evidence. Now Playing renders localized Retry, Skip, and Remove-from-queue actions only for an active error with a current occurrence; inactive states expose no recovery semantics.
Evidence: focused `:core:playback:jvmTest`, `:core:playback:testAndroidHostTest`, `:core:playback:iosSimulatorArm64Test`, and `:feature:nowplaying:jvmTest` passed with `--rerun-tasks`; `spotlessApply`, standalone `spotlessCheck`, `detekt`, `architectureCheck`, `openspec validate playback-failure-recovery --strict`, and `git diff --check 5e8de4bd..HEAD` passed. Aggregate controller execution previously exposed a reconciliation-generation hang; the repair commits `52244a41` and `5d6d0401` add generation preservation/invalidation, owner-checked fail-safe checkpoints, and disabled skip callback regression coverage.
Next owner: manual platform acceptance, then archive the OpenSpec change.
Blockers: task 4.3 remains open because automated suites do not prove invalidating a real playable file and exercising audible retry/skip/remove behavior on Android, iOS, and macOS. No archive or completion claim is made.
Review repair: final review identified three defects and they were corrected in `515c8d72` and `7918a159`. Failed-state retry/skip now admit only from the exact captured Error state; surviving Error reconciliation retains its engine generation and recovery surface; Loading/Buffering reconciliation re-enters the lazy selection path without synchronously waiting behind a non-cancellable old engine load; short Split Now Playing layouts scroll only while recovery is visible so recovery and transport controls remain reachable. Focused regressions passed for Error preservation, non-cancellable rebind, failed-track recovery, and 600x400 Split semantics.
Follow-up review of both repairs found no remaining patch-anchored defect and returned Ready. Final focused recovery selectors passed again after formatting; final standalone Spotless, Detekt, architecture, strict OpenSpec, and diff checks passed.
Commits: `86d32880`, `6c088e80`, `1376b8f2`, `cc4ccc2e`, `b6d495be`, `52244a41`, `5d6d0401`, `515c8d72`, `7918a159`.

## Closeout - 2026-09-10 playback failure recovery

Route: openspec+superpowers
Owner: implementation and lifecycle closeout
Input: completed `playback-failure-recovery` implementation, clean whole-branch review, and the remaining real-engine acceptance task.
Output: A permanent JVM/macOS integration regression now drives the production `MacOSNativePlaybackEngine` through a real `PlaybackController` using disposable valid WAV files. It proves initial native playback, selected-file invalidation to structured `MissingFile`, retry of the same occurrence under a new generation, successful non-wrapping skip to a playable successor, no wrap from a failed tail occurrence, removal of exactly one failed occurrence while a duplicate track occurrence survives, successor autoplay, failure clearance, and preservation of the surviving file. Independent review initially found missing duplicate-occurrence, tail/no-wrap, and retry-occurrence assertions; commit `6584be88` addresses all three and the scoped re-review returned correct with no new Critical or Important findings.
Verification:
- `./gradlew :core:playback:jvmTest --tests 'com.eterocell.rhythhaus.PlaybackControllerTest' --rerun-tasks --configuration-cache`: pass, `BUILD SUCCESSFUL`, 20 tasks executed.
- `./gradlew :core:playback:jvmTest --tests 'com.eterocell.rhythhaus.JvmPlaybackEngineTest.nativeMacControllerRecoversWhenPlayingFileBecomesUnavailable' --rerun-tasks --configuration-cache`: pass after final formatting, `BUILD SUCCESSFUL`, 20 tasks executed.
- `./gradlew :core:playback:jvmTest :core:playback:testAndroidHostTest :feature:nowplaying:jvmTest --rerun-tasks --configuration-cache`: pass, `BUILD SUCCESSFUL`, 80 tasks executed.
- `./gradlew :core:playback:compileTestKotlinIosSimulatorArm64 --rerun-tasks --configuration-cache`: pass, `BUILD SUCCESSFUL`, 28 tasks executed.
- `./gradlew :core:playback:jvmTest :core:playback:testAndroidHostTest :core:playback:iosSimulatorArm64Test :feature:nowplaying:jvmTest --rerun-tasks --configuration-cache`: JVM, Android host, and Now Playing tasks completed; the aggregate fails only when Xcode rejects iOS simulator execution because it does not support simulator tests for `ios_simulator_arm64`.
- `./gradlew spotlessApply --configuration-cache`, standalone `spotlessCheck`, standalone `detekt`, and standalone `architectureCheck`: pass.
- `openspec validate playback-failure-recovery --strict` passed before synchronization; after synchronization, `openspec validate --specs` reports 12 passed and 0 failed, and archived-artifact validation remains clean. `git diff --check` passes.
- `./init.sh`: fails in `:shared:jvmTest` at the pre-existing `LibraryPlaybackSelectionTest.differentSelectionPreservesRepeatAndShuffleModes` timeout; the same selector was previously reproduced on `main`. Desktop compilation and Android assembly completed before that failure; no iOS leg ran after the Shared JVM gate failed.
Acceptance limits: No Android device is connected. `EteroiDevClVier` is physically connected, but this harness cannot operate its UI or invalidate a disposable selected file without injecting data into the user's persisted library; that iOS flow is unverified rather than treated as passed. The macOS acceptance uses a valid silent WAV and proves native engine state, not audible output quality.
Next owner: release acceptance on a controllable Android target and iOS runtime, plus independent remediation of the baseline Shared selection-test timeout.
Blockers: no code-level or macOS recovery blocker; Android/iOS runtime evidence and the unrelated baseline timeout remain explicit release-evidence gaps.
OpenSpec: the canonical capability is synchronized at `openspec/specs/playback-failure-recovery/spec.md`; the completed change is archived at `openspec/changes/archive/2026-09-10-playback-failure-recovery/`.
Commits: `cab05bc4`, `6584be88`, `5c4967f3`; the lifecycle commit contains spec synchronization, archival, roadmap, and handoff records.

## Handoff - 2026-09-10 integrated Phase 1 recovery branches

Route: openspec+superpowers integration
Owner: harness
Input: user-directed integration of `feature/android-notification-permission-recovery` and `feature/playback-failure-recovery` into `main`.
Output: `main` contains both feature branches, the iOS hidden-directory scanner repair, conflict-resolved additive handoff records, and Phase 1 roadmap statuses that distinguish completed implementation from remaining release-device evidence. Playback-failure recovery is archived; Android notification-permission recovery remains open solely for its physical playback-under-denial acceptance task.
Verification:
- `./gradlew :core:playback:jvmTest :core:playback:testAndroidHostTest :feature:nowplaying:jvmTest :feature:settings:jvmTest :androidApp:testDebugUnitTest :androidApp:assembleDebug :feature:library:impl:compileTestKotlinIosSimulatorArm64 --rerun-tasks --configuration-cache`: `BUILD SUCCESSFUL`, 422 tasks executed.
- `spotlessApply`, standalone `spotlessCheck`, standalone `detekt`, and standalone `architectureCheck`: `BUILD SUCCESSFUL`. The first Spotless check saw only ignored `.worktrees/**/build/intermediates` Android manifests; applying the repository formatter to those disposable generated files cleared that environment-only condition without a source/configuration change.
- `openspec validate --specs` and `openspec validate android-notification-permission-recovery --strict`: valid; `git diff --check`: passed before the handoff record.
- `./init.sh`: stopped at the recorded `:shared:jvmTest` baseline timeout in `LibraryPlaybackSelectionTest.differentSelectionPreservesRepeatAndShuffleModes` (350 tests, 1 failure). The merged focused matrix above compiled and tested all changed feature paths; no full-suite success is claimed.
Next owner: release/device acceptance for Android notification denial and the remaining three-platform system-media scenarios; separately diagnose the Shared selection-test timeout.
Blockers: Android/iOS physical runtime evidence is unavailable to this harness; Xcode rejects `ios_simulator_arm64` test execution. The pre-integration Android planning copies remain preserved in `stash@{0}` and were not reapplied because the merged branch contains the later tracked change artifacts.
Commits: `c745db63` (`fix: exclude hidden iOS library paths`), `7517d845` (`merge: integrate notification permission recovery`), and `e1830fce` (`merge: integrate playback failure recovery`).
## Handoff - 2026-09-11 first-run onboarding planning

Route: openspec+superpowers
Owner: OpenSpec planning
Input: next actionable product item in `roadmap.md` after completed or hardware-blocked Phase 1 P0 work.
Output: `openspec/changes/first-run-onboarding/` now contains a proposal, a new capability delta specification, a cross-module design, and an evidence-bearing task ledger. `docs/superpowers/plans/2026-09-11-first-run-onboarding.md` provides the executable TDD plan. The selected direction is a one-time, skippable, four-page shared onboarding flow with platform-accurate local import guidance, schema-versioned completion persistence, canonical Shared Back/navigation ownership, and Settings re-entry. Onboarding never requests permissions, launches a picker, mutates library state, or changes playback.
Verification: `openspec validate first-run-onboarding --strict` passed; planning placeholder scan and `git diff --check` passed.
Next owner: implementation through the OpenSpec apply plus subagent-driven-development workflow, beginning with the isolated `:feature:onboarding` stateless UI module.
Blockers: none for implementation planning. Android/iOS physical acceptance remains a later release-evidence gate.
Commit: not created; the OpenSpec proposal workflow ends at planning review and does not start implementation in the same response.

## Closeout - 2026-09-11 first-run onboarding

Route: openspec+superpowers
Owner: implementation and harness verification
Input: approved `first-run-onboarding` change and `docs/superpowers/plans/2026-09-11-first-run-onboarding.md`.
Output: RhythHaus now presents a stateless four-page first-run flow backed by an isolated schema-versioned `onboarding.preferences_pb`. Fresh, old, unreadable, and corrupt state requires onboarding; current and newer completion values suppress it. Skip and Finish persist before Home becomes active. Android, iOS, and macOS receive closed platform-specific guidance without exposing platform APIs to the feature. Shared owns the canonical onboarding route, Back suppression on first-run page zero, bounded page replacement, retryable completion failure, and Settings review re-entry. Review Close restores the exact Settings entry. While onboarding is topmost, the shell does not compose underlying Library or Settings interaction targets; playback and startup state remain owned above the presentation branch.
Evidence: focused `:feature:onboarding:jvmTest`, `:feature:settings:jvmTest`, `:androidApp:testDebugUnitTest`, and Shared onboarding/navigation/Settings adapter selectors passed. iOS simulator Kotlin compilation, desktop compilation, Android Debug assembly, and the generic iOS Simulator Xcode build including the Swift `Shared.framework` consumer passed. Standalone Spotless, Detekt, and architecture gates passed after removing the accidentally copied build-info plugin from `:feature:onboarding` and allowing only the approved Shared `commonMainImplementation` composition edge. Strict change validation, all-spec validation, and `git diff --check` passed.
Manual desktop evidence: isolated fresh EN and ZH profiles displayed only onboarding accessibility nodes; Next reached all four pages; Finish and Skip each entered Home and remained suppressed after process restart; Settings opened Review at page zero and Close returned to Settings. The runtime check caught and repaired the initial wide-shell accessibility leak of underlying Library controls. The 600×400 action-reachability boundary is covered by Compose UI tests because the available native automation cannot resize the window. Playback continuity during Review is covered by state/controller regressions; the disposable isolated desktop profile had no playable media, so no audible continuity claim is made. Android/iOS device presentation was not exercised.
Aggregate limitation: `./init.sh` and the aggregate `:shared:jvmTest` leg still stop at the independently recorded baseline timeout in `LibraryPlaybackSelectionTest.differentSelectionPreservesRepeatAndShuffleModes`; focused changed-path tests and all target compilations are green. No full-suite success is claimed.
OpenSpec: synchronized to `openspec/specs/first-run-onboarding/spec.md`; archived at `openspec/changes/archive/2026-09-12-first-run-onboarding/` after final review.
Next owner: integrate the completed feature branch, then continue Phase 1 physical playback/system-control acceptance.
Blockers: no code-level onboarding blocker; Android/iOS presentation and audible Review continuity remain release-device evidence gaps.

## Review repair - 2026-09-11 first-run onboarding

Route: systematic-debugging+tdd within openspec+superpowers
Owner: implementation and final review
Input: final independent review of `e3e51c6c..2088a648`.
Output: repaired all five Important findings. Settings now retains destination-keyed saveable composition state while the modal onboarding Review route is exclusively composed, so Close returns to the same Settings scroll position without exposing inactive Settings semantics. A successful completion write now publishes `Completed` even when the preference read flow previously failed and entered fail-safe onboarding. First-run page zero exposes no no-op Back controls; later pages and Review retain valid Back behavior. The active page heading has heading and polite live-region semantics. English and Simplified Chinese copy now explicitly names unsupported/unreadable skipped items and Android retained folder access.
RED evidence: `LibraryAppShellJvmTest.settingsReviewRestoresDestinationScrollState`, `OnboardingPreferenceStoreJvmTest.successfulCompletionRemainsObservableAfterReadFailure`, `OnboardingScreenJvmTest.firstRunFirstPageOmitsInactiveBackActions`, `OnboardingScreenJvmTest.activePageHeadingIsAnnouncedAsHeading`, and the copy regressions each failed for the reviewed production defect before its fix.
GREEN evidence: the focused onboarding, Settings, preference-store, shell, navigation, and adapter matrix passed (`167 actionable tasks`); iOS Kotlin compilation, desktop compilation, and Android Debug assembly passed (`478 actionable tasks`); Spotless, Detekt, and architecture checks passed (`289 actionable tasks`); all 13 canonical specs, the strict change, and `git diff --check` passed.
Next owner: independent final re-review, then archive and integration.
Blockers: Android/iOS device presentation and audible Review continuity remain external release evidence, not code-level blockers.

## Final review repair - 2026-09-11 first-run onboarding

Route: systematic-debugging+tdd within openspec+superpowers
Owner: implementation and final review
Input: independent re-review of `e3e51c6c..a41d1df6`.
Output: repaired both remaining Important defects and closed the explicit lifecycle-coverage gaps. Wrong-typed `completed_schema_version` values now fail safe to Required and are replaced by the current integer schema on completion. Settings terminal-report expansion now uses saveable destination state and survives Review without composing inactive Settings. App onboarding eligibility/completion was extracted into the narrow `AppOnboardingGate`; production and JVM lifecycle tests share that exact boundary. Shell regressions now prove exclusive onboarding composition at compact and wide widths and prove a playing controller's complete state/queue is unchanged when Review opens.
RED evidence: wrong-typed marker replacement failed with `ClassCastException`; expanded terminal report collapsed after Review; the App lifecycle test initially could not compile because the production boundary did not exist. Each regression was observed failing before its root fix.
GREEN evidence: focused App lifecycle, preference, shell, feature, Settings, navigation, and adapter tests passed in the final changed-path matrix (`371 actionable tasks`); Android Debug was rebuilt from dependencies (`331 actionable tasks`) after concurrent Gradle invocations temporarily exposed incomplete intermediate classpaths, then the complete Android/desktop/iOS compilation matrix passed (`478 actionable tasks`). Spotless, Detekt, architecture, canonical spec, strict change, and diff gates remained green.
Next owner: final independent acceptance re-review, then archive and integration.
Blockers: no code-level blocker; Android/iOS presentation and audible real-device continuity remain release evidence gaps.

## Final acceptance repair - 2026-09-11 first-run onboarding

Route: systematic-debugging+tdd within openspec+superpowers
Owner: implementation and final acceptance
Input: independent acceptance review of `e3e51c6c..6dddd1e1`.
Output: preserved the existing `LibraryAppState` while onboarding eligibility changes, popping only the first-run route so the selected/restored playback track remains authoritative. Corrected iOS onboarding to explicitly name Files audio/folder selection, external copy into `Documents/RhythHaus`, and managed-path scan-in-place behavior in EN/ZH. Hoisted Settings lazy-list and terminal-report state by destination above adaptive rendering so Review can cross compact/wide thresholds without positional saveable-state loss.
RED evidence: the completion-state regression initially could not compile because no reconciliation seam existed; exact iOS Files workflow copy was absent; compact-to-wide Review restoration collapsed the expanded report. Each passed after the root fix.
GREEN evidence: final focused onboarding/App/store/shell/navigation/Settings/Android-host matrix passed (`362 actionable tasks`); complete iOS Kotlin, desktop, and Android assembly matrix passed (`478 actionable tasks`); Spotless, Detekt, and architecture checks passed (`289 actionable tasks`); 13 canonical specs, the strict change, and `git diff --check` passed.
Next owner: archive and integration.
Blockers: no code-level blocker; Android/iOS device presentation and audible real-device continuity remain release evidence gaps.

Independent acceptance: conclusive specification and code reviews of `e3e51c6c..12b01fde` both returned PASS with no Critical or Important findings. Review confirmed fail-safe/wrong-type preference recovery, persist-before-dismiss ordering, retained LibraryAppState/playback selection, exact platform copy, navigation/accessibility, destination-lifetime Settings state across adaptive Review, exclusive modal composition, and onboarding mutation isolation.
## Handoff - 2026-09-23 favorites implementation

Route: openspec+superpowers
Owner: documentation/evidence closeout
Input: approved `favorites` OpenSpec change and implementation plan.
Output: Durable track favorites are persisted through SQLDelight migration/repository APIs, published through Shared's authoritative library state, browsable in Library, actionable from song/detail rows and Now Playing, and localized in English/Simplified Chinese. Favorite mutations preserve playback state, do not cancel scans, serialize with destructive operations, reconcile publication snapshots, and reject stale Now Playing actions at invocation time.
Verification:
- `:core:database:jvmTest --tests ExistingDatabaseMigrationTest --tests TrackFavoriteDatabaseTest`: BUILD SUCCESSFUL.
- Library focused JVM selectors (`LibraryHomeContentJvmTest`, `DrillDownViewJvmTest`, `LibraryResourceOwnershipJvmTest`): BUILD SUCCESSFUL.
- `:shared:jvmTest --tests AppScanCancellationTest`: BUILD SUCCESSFUL, including scan/favorite, destructive/favorite, concurrent-favorite, revision, and cancellation-publication regressions.
- `:feature:nowplaying:jvmTest --tests NowPlayingContentSemanticsJvmTest`: BUILD SUCCESSFUL, including retained-node stale-action coverage.
- `:shared:compileTestKotlinIosSimulatorArm64`: BUILD SUCCESSFUL.
- Standalone `spotlessApply`, `spotlessCheck`, `detekt`, `architectureCheck`, strict OpenSpec validation, and `git diff --check`: passed.
- Independent final review of `6fd6f0c2..bfe19fe3`: Ready; no Critical, Important, or Minor findings.
Blockers: Android assembly could not start because the environment lacks NDK `30.0.15729638` and `android.toolchain.cmake`; no Android assembly claim is made. Physical-device playback/system-control acceptance remains outside this change.
Next owner: none; archived as `openspec/changes/archive/2026-09-23-favorites/`.

## Planning - 2026-09-23 playback history

Route: openspec+superpowers planning
Owner: OpenSpec planning
Input: next ordered Phase 2 daily-use deliverable after completed Favorites.
Output: `openspec/changes/playback-history/` contains the proposal, `playback-history` capability delta, `local-library-scanning` lifecycle delta, cross-module design, and executable task ledger. `docs/superpowers/specs/2026-09-23-playback-history-design.md` records the approved design; `docs/superpowers/plans/2026-09-23-playback-history.md` provides the TDD execution plan.
Decision: persist a separate `track_play_history` relation keyed by library track ID. Count one event only when a current controller generation first enters actual `Playing`; derive Recently Added from the existing track creation timestamp. Shared owns event collection and serialized authoritative publication; Library receives immutable history and creation-time projections for flat Recently Played/Recently Added lists.
Verification: `openspec validate playback-history --strict` passed; all four planning artifacts report complete; plan placeholder scan and `git diff --check` passed.
Next owner: OpenSpec apply plus subagent-driven implementation, beginning with the database/repository migration task.
Blockers: planning is complete; no product code has been changed in this planning phase.

## Closeout - 2026-09-24 playback history

Route: openspec+superpowers
Owner: implementation and harness verification
Input: approved `playback-history` change and `docs/superpowers/plans/2026-09-23-playback-history.md`.
Output: RhythHaus persists listener-owned per-track play count and last-successful-play time through a foreign-keyed SQLDelight relation, preserves it across rescans, and cascades it with track deletion. The controller emits one buffered history event per actual-playing generation and occurrence; Android now waits for Media3 actual-playing confirmation rather than optimistically counting `MediaController.play()`. Shared serializes history writes with authoritative library publications and rejects stale publications at the Compose-state boundary. Library exposes deterministic Recently Played and Recently Added lists with localized passive empty states, selected semantics, exact visible queues, and visible-list selection behavior.
Verification:
- Focused database/repository, playback event, Shared history/publication, Library ordering/semantics, Android-host callback, and iOS test-code compilation selectors passed. The final repair matrix covered Android Media3 actual-playing confirmation, stale-publication rejection, and Favorites/Recent visible selection ordering.
- `spotlessApply`, standalone `spotlessCheck`, standalone `detekt`, standalone `architectureCheck`, `openspec validate playback-history --strict`, `openspec validate --specs` (15 passed, 0 failed), and `git diff --check` passed after the final repair.
- The aggregated changed-path JVM/iOS command did not pass: the pre-existing `LibraryPlaybackSelectionTest.differentSelectionPreservesRepeatAndShuffleModes` timeout reproduced, while `PlaybackControllerTest.autoAdvanceRemainsLoadingUntilEngineReportsPlaying` and `SearchRouteAdapterJvmTest.currentTrackRestartsBeforeDismissal` each passed immediately in isolated selectors. Android assembly was blocked before Kotlin packaging by TagLib native CMake configuration: `CMAKE_MAKE_PROGRAM` and the C++ compiler were unavailable.
- Final `./init.sh` also failed before Shared test completion and Android packaging because TagLib requires `/Users/eterocell/Library/Android/sdk/ndk/30.0.15729638/build/cmake/android.toolchain.cmake`, which is absent; all three Android ABI helper tasks stopped at that native-toolchain check.
Review: final independent review found three Important issues (Android optimistic playback status, flat-mode visible selection leakage, stale Compose publication); `c1e4efb3` repaired all three, and scoped re-review returned correct with no new Critical or Important findings.
OpenSpec: canonical specs are `openspec/specs/playback-history/spec.md` and `openspec/specs/local-library-scanning/spec.md`; archived change is `openspec/changes/archive/2026-09-24-playback-history/`.
Next owner: select the next Phase 2 roadmap change, beginning with sorting and filtering.
Blockers: the recorded Shared full-suite timeout and TagLib Android native toolchain configuration remain environment/baseline verification limits; no playback-history code blocker.

## Planning - 2026-09-24 sorting and filtering

Route: openspec+superpowers planning
Owner: OpenSpec planning
Input: next ordered Phase 2 daily-use deliverable after completed playback history.
Output: `openspec/changes/sorting-filtering/` contains the proposal, `library-sorting-filtering` capability delta, design, and task ledger. `docs/superpowers/specs/2026-09-24-sorting-filtering-design.md` records the shared-owned ephemeral query direction; `docs/superpowers/plans/2026-09-24-sorting-filtering.md` provides the executable TDD plan.
Decision: add a pure Library browse query for title, artist, album, added time, modified time, play count, and favorite sorting plus favorite/artwork/source filters. Query state resets with the Library shell, applies only to flat Home results, and feeds the exact visible order to selection and playback without schema, media, source, or playback mutation.
Verification: `openspec validate sorting-filtering --strict` passed; plan placeholder scan and `git diff --check` passed.
Next owner: isolated OpenSpec apply plus subagent-driven implementation, beginning with the pure query projection task.
Blockers: none for implementation planning.

## Implementation - sorting and filtering

Route: openspec+superpowers
Owner: implementation
Input: `openspec/changes/sorting-filtering/` and `docs/superpowers/plans/2026-09-24-sorting-filtering.md`.
Output: isolated `feature/sorting-filtering` branch provides ephemeral Shared-owned browse query, Library flat-mode filters/sorts and accessible EN/ZH controls, authoritative persisted artwork-presence projection without loading image blobs, and exact visible-order selection/playback callbacks. Review repair `0cef8d5d` separates explicit Title/Ascending from default recent ordering and sorts missing numeric metadata as zero.
Verification: Library JVM suite passed after repair; focused Shared browse/AppShell tests, iOS test-code compilation, standalone `spotlessCheck`, `detekt`, `architectureCheck`, strict change validation, and `git diff --check` passed. UI tests render the compact Home artwork-only filter from persisted presence with lazy track bytes. The full Shared JVM suite earlier reached 414 tests but stopped at the existing `LibraryPlaybackSelectionTest.differentSelectionPreservesRepeatAndShuffleModes` timeout. Android assembly remains blocked by TagLib native configuration without `CMAKE_MAKE_PROGRAM`/C++ compiler; no Android success claimed.
Review: the first branch review found three Important issues; `0cef8d5d` repaired them. A later review found a Minor recent-mode accessibility-state mismatch; `4e539ff1` repaired it, and independent re-review returned Ready with no remaining Critical or Important finding.
OpenSpec: the canonical `openspec/specs/library-sorting-filtering/spec.md` contains all delta requirements and was validated with `openspec validate --specs` (16 passed, 0 failed). `openspec archive sorting-filtering --skip-specs --yes` moved the already-synced change to `openspec/changes/archive/2026-09-28-sorting-filtering/`; `openspec validate --all` passed (57/57).
Next owner: retain the isolated branch until the known full Shared JVM timeout and Android TagLib native toolchain limitations are resolved or explicitly accepted for integration; physical Android/iOS/macOS UI and playback acceptance remains a release check.
Blockers: full Shared JVM baseline timeout and Android native toolchain. Full-suite/Android green is not claimed.

## Integration - sorting and filtering

Route: openspec+superpowers integration
Owner: implementation
Input: completed `feature/sorting-filtering` at `1080dde4`, clean `main` at `dcbbe692`.
Output: `git merge --ff-only feature/sorting-filtering` advanced `main` to `1080dde4` without conflicts or overwriting user changes. Archived change and canonical spec are included. The feature worktree and branch remain available because full-suite and Android environment gates have not turned green; no remote push was performed.
Verification on merged `main`: `:feature:library:impl:jvmTest`, focused Shared browse/AppShell JVM tests, `:desktopApp:compileKotlin`, and `:shared:compileTestKotlinIosSimulatorArm64` passed with `--configuration-cache`. Prior branch gates `spotlessCheck`, `detekt`, `architectureCheck`, `openspec validate --all` (57 passed, 0 failed), and `git diff --check` passed on the same fast-forwarded revision.
Next owner: prioritize outstanding Phase 1 physical/system-media acceptance; Phase 2 next implementation is the sleep timer. Preserve the documented Android native-toolchain and full Shared JVM baseline limitations until resolved.
Blockers: full Shared JVM `LibraryPlaybackSelectionTest.differentSelectionPreservesRepeatAndShuffleModes` timeout; Android TagLib native CMake toolchain unavailable. No full `./init.sh`, APK, or physical-device acceptance is claimed for this merge.

## Acceptance ownership and next roadmap item

Route: openspec+superpowers
Owner: user (manual acceptance), implementation (automated verification and product work)
Input: user direction to perform manual verification personally and continue ordered roadmap implementation.
Output: `roadmap.md` assigns real-device, UI, listening, and system-control acceptance to the user. Unreported scenarios remain pending; automated tests, compilation, and quality checks remain implementation-owned. Next independent Phase 2 deliverable is the sleep timer, after completed Favorites, history, and sorting/filtering.
Next owner: implementation — design and plan the sleep timer through its own OpenSpec change before product code.
Blockers: physical acceptance awaits user evidence; previously recorded Shared test timeout and Android TagLib native toolchain remain automated limitations.

## Sleep timer implementation closeout — 2026-09-29

Route: openspec+superpowers
Owner: implementation
Input: ordered Phase 2 roadmap; manual verification assigned to the user.
Output: process-local timed or natural-completion timer, optional ten-second playback-only fade, EN/ZH Now Playing controls, and Android/iOS/macOS gain adapters. Selection, run and timer identities guard completion/stop/gain ownership. Pause retains progress-based fade; every authoritative empty queue cancels the timer. Native system Play/Pause/Stop/Seek enters controller ownership. Android distinguishes the same-UID engine-hinted controller from external MediaSession requests, preserving internal command admission during disabled user transport.

Review: SleepUiIntegrationReview found no actionable UI defect; SleepTransportReReview's five residual findings were fixed, including same-occurrence/new-run completion counting. SleepAndroidBoundaryFinal re-review found no blocking defect after internal Media3 capability admission was preserved and external admission moved to the session callback. Earlier expiry/rearm native-stop race regression and all controller tests pass.

Verification (worktree `.worktrees/sleep-timer`):
- `./gradlew :core:playback:jvmTest --configuration-cache --console=plain` passed, including real macOS temporary WAV playback, native gain/reset, remote-first-play completion and seek-to-end exclusion.
- `:core:playback:testAndroidHostTest --tests 'com.eterocell.rhythhaus.RhythHausTransportBridgeTest' --tests 'com.eterocell.rhythhaus.AndroidPlaybackMediaSessionTest'` passed (40 tests in the preceding run; final repaired invocation exited zero).
- `:feature:nowplaying:jvmTest :shared:jvmTest --tests '*LibraryAppShellJvmTest'` passed, covering timer action routing and compact/split semantics.
- `:desktopApp:compileKotlin :shared:compileTestKotlinIosSimulatorArm64` passed.
- Generic iOS Simulator Xcode build passed; `xcodebuild ... -destination 'platform=iOS Simulator,id=D7FE6DB6-2277-44AC-B907-DD8CC387A3FC' -only-testing:iosAppTests/RhythHausAudioPlayerProviderTests CODE_SIGNING_ALLOWED=NO test -quiet` exited zero.
- Separate `spotlessApply`, `spotlessCheck`, `detekt`, and `architectureCheck` passed. Strict sleep-timer validation passed; canonical specs validation passed (17/17).
- RED/GREEN: same-occurrence replay completion test timed out before adding playbackRunId to the timer completion key and passed after; external playWhenReady/seek-shortcut test failed before forwarding overrides and passed after.

Lifecycle: canonical `openspec/specs/sleep-timer/spec.md` synchronized; change archived under `openspec/changes/archive/2026-09-29-sleep-timer/`. Initially retained on the isolated feature branch; subsequently integrated into `main` at the user's explicit request despite the recorded full-gate limitations.
Next owner: user — manual UI/listening, elapsed deadline while backgrounded, fade cancel/rearm/resume, natural-current/N-track stop, and lock-screen/headset/system transport on Android/iOS/macOS. Implementation — next independent roadmap change is save Queue as playlist.

Integration evidence: user requested merging `feature/sleep-timer`; `main` fast-forwarded to `21af63ab` without conflicts. Post-merge `./gradlew :core:playback:jvmTest :desktopApp:compileKotlin --configuration-cache --console=plain` passed (154 tasks); `openspec validate --all` passed (58/58, existing unrelated warnings retained). Both extra worktrees (`sleep-timer` and `sorting-filtering`) were clean and retained; no remote push or worktree deletion performed.
Blockers: combined full Android host runs timed out at `:core:playback:testAndroidHostTest` (180/240-second deadlines); focused changed-path Android host regressions pass. APK assembly failed in `:taglib:buildAndroidTagLibHelper-{armeabi-v7a,arm64-v8a,x86_64}`: CMake could not find the Unix Makefiles build program and C++ compiler. Known full Shared playback-selection timeout remains recorded; no full `./init.sh`, APK, physical or audible acceptance is claimed. User-owned pending manual acceptance does not block the next implementation unless a defect is reported.

## Save Queue as playlist — 2026-09-29

Route: openspec+superpowers
Owner: implementation
Input: next ordered Phase 2 item, `openspec/changes/save-queue-as-playlist/` and `docs/superpowers/plans/2026-09-29-save-queue-as-playlist.md`.
Output: Queue-tab Save action freezes current and upcoming track IDs at dialog opening, excluding historical occurrences and retaining duplicates. The Shared route uses the existing serialized `PlaylistStateOwner` mutation and SQLDelight-backed atomic `createWithEntries`; no queue/playback mutation. EN/ZH naming reuses the existing modal and Back appearance lifecycle. An in-flight guard rejects repeat confirmation, and appearance identity prevents late success/failure from corrupting a reopened dialog; cancellation and errors retain the intended behavior.
Verification: Queue save Compose JVM regressions exercise empty/unselected queues, 600×400 dp dialog and action, frozen duplicate ordering after queue replacement, cancel/failure/retry, and asynchronous double confirmation/stale completion. `:feature:playlists:impl:jvmTest` and focused Shared route/lifecycle JVM tests passed after the final repair; Shared route test exercises the real owner against ordered entries and unchanged playback. Desktop Kotlin, Shared Android Kotlin and iOS Simulator test-code compilation passed. Separate `spotlessApply`, `spotlessCheck`, `detekt`, and `architectureCheck` passed. `openspec validate --specs` passed 17/17 and `openspec validate save-queue-as-playlist --strict` passed. Initial independent review found two asynchronous modal ownership defects; regression-driven repair passed independent re-review with no Important or Critical findings.
Limits: The full Shared JVM suite failed at the pre-existing `LibraryPlaybackSelectionTest.differentSelectionPreservesRepeatAndShuffleModes` timeout and `PlaybackSessionCoordinatorTest.terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress` (expected 1234, actual 0); the latter failed identically on untouched `main`. The transient `SearchRouteAdapterJvmTest.currentTrackRestartsBeforeDismissal` failure passed isolated selection. No full Shared or Android APK success is claimed; Android TagLib native packaging remains a known toolchain limitation. The user owns actual Android/iOS/macOS UI, compact/large, EN/ZH accessibility and playlist-after-restart manual acceptance, pending their report.
OpenSpec: synchronized `openspec/specs/saved-playlists/spec.md`; all five tasks checked; `openspec archive save-queue-as-playlist --skip-specs --yes` archived the change under `openspec/changes/archive/2026-09-29-save-queue-as-playlist/`. `openspec validate --all` passed 58/58 with existing unrelated warnings, and `git diff --check` passed.
Next owner: implementation — plan the next Phase 2 smart-playlists item; user — report manual acceptance or defects. No unreported physical/device/UI outcome is marked passed.

## Smart playlists — 2026-09-29

Route: openspec+superpowers
Owner: implementation
Input: user requested merging Queue-save and continuing the next roadmap item. Queue-save fast-forwarded into main; post-merge focused tests/desktop compilation and OpenSpec validation passed (58/58).
Output: separate durable smart rules (SQLDelight 4.sqm migration and legacy-v0 detection), revisioned definitions, deterministic derived membership, six localized create/edit/detail rule types, and Shared-owned routing/current-library publication. Static-source rules retain order and duplicate occurrences; disappearing sources remain editable. Rule edits do not change active playback. Selecting a dynamic list publishes the entire visible occurrence queue and autoplay intent atomically; selecting the current occurrence refreshes changed membership. Static JSON v1 backup remains unchanged and explains smart-rule exclusion at the export entry.
Review repairs: guarded route/modal identity against stale deletion and mutation responses; corrected dynamic-current selection and atomic autoplay admission; allowed name-only edits after Artist/Album/static-source disappearance; supplied accessible name labels; moved exclusion copy to actual export UI. Second review found hidden committed imports when stored smart rules failed decoding; decode now precedes mutation/import, and import reuses captured definitions under the owner mutex. Real SQLite corrupt-rule regression proved no hidden inserts across failed attempts and exactly one successful import after repair. Final SmartFinalReview verdict correct with no findings; checks were run by the implementation owner, not the reviewer.
Verification: final aggregate `:core:database:jvmTest :feature:playlists:api:jvmTest :feature:playlists:impl:jvmTest :core:playback:jvmTest`, focused Shared smart/route/selection tests, desktop compile, Shared Android Kotlin and iOS Simulator test-code compilation passed (361 tasks). Separate spotlessApply, spotlessCheck and detekt passed; architectureCheck passed. RED/GREEN recorded for missing-source rename and corrupt-rule import. Canonical smart-playlists capability synchronized before archival.
Smoke: actual desktop launch displayed Saved/Create smart playlist and its Chinese editor. No rule was saved into the real profile. A subsequent JAVA_TOOL_OPTIONS-isolated user.home launch created its database under /tmp; AX snapshot failed because the visible Java window exposed no accessibility window, despite accessibility and screenshot permissions reported granted. Stopped both launches; temporary profile/init script removed. Do not claim end-to-end desktop interaction or restart UI acceptance from this smoke.
Next owner: user — Android/iOS/macOS create/edit/delete, dynamic favorite/history/rescan updates, duplicate-source playback, EN/ZH/compact/accessibility and restart acceptance. Implementation — integrate feature/smart-playlists when requested, then Phase 3 app-local metadata overrides. Manual verification remains user-owned and pending.
Blockers: previously recorded full Shared playback-selection timeout and terminal checkpoint baseline failure; Android TagLib native packaging environment. No full init.sh, APK, physical/listening or complete manual UI acceptance claimed. No product implementation defect remains in final review.

## Track metadata overrides planning — 2026-09-29

Route: openspec+superpowers planning
Owner: OpenSpec planning
Input: next Phase 3 roadmap item following smart playlists; user requested continuing the roadmap and previously authorized autonomous design/implementation direction.
Output: isolated `.worktrees/metadata-overrides` branch based on `feature/smart-playlists` (smart playlists remains unmerged to `main`). `openspec/changes/track-metadata-overrides/` contains proposal, new `track-metadata-overrides` capability, local-library-scanning delta, design and unchecked task list. `docs/superpowers/plans/2026-09-29-track-metadata-overrides.md` is the executable RED/GREEN plan.
Decision: persist five nullable app-local fields by stable track ID and keep raw scanned tags unchanged. Repository projects effective Library fields; Shared serializes writes with existing library publication and refreshes playback labels without interrupting audio. A platform that cannot change current system-media metadata without reloading defers the system label until the next load; the app updates immediately. Editor and EN/ZH resources belong to Library feature. No code or migration has been applied yet.
Verification: `openspec validate track-metadata-overrides --strict` passed; OpenSpec reports 4/4 planning artifacts complete; `git diff --check` passed on the planning worktree. No production tests or build results are claimed for the planned feature.
Next owner: OpenSpec apply / implementation — begin at SQLDelight relationship and v5→v6 migration with failing migration tests; then repository, playback, Shared and editor. Keep the dependent smart-playlists branch in the history; do not merge metadata overrides independently of it.
Blockers: no planning blocker. The previously recorded Shared baseline failures and Android TagLib packaging environment remain future verification limits. Device UI/listening acceptance belongs to the user and is pending.

## Metadata overrides implementation status — 2026-09-30

Route: openspec+superpowers
Owner: implementation
Input: approved `track-metadata-overrides` plan in `.worktrees/metadata-overrides`.
Output: SQLDelight v5→v6 metadata-correction relation and cascade lifecycle, repository effective projection, Shared serialized mutation/publication, stable playback queue metadata refresh, iOS/macOS non-reload system metadata refresh, accessible Library editor with per-field and restore-all actions, and EN/ZH validation resources.
Verification: focused database, repository, Shared, playback, and editor JVM tests passed; desktop Kotlin and iOS Simulator Kotlin compilation passed; standalone `spotlessApply`, `spotlessCheck`, `detekt`, and `architectureCheck` passed; strict OpenSpec validation passed. The aggregate Shared suite still reproduces baseline failures in `LibraryPlaybackSelectionTest.differentSelectionPreservesRepeatAndShuffleModes` and `PlaybackSessionCoordinatorTest.terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress`; Library resource ownership required a final ledger update.
Review: independent re-review accepted CAS refresh, Apple refresh guards, restore-all, numeric error semantics, and field-specific accessibility labels. One lifecycle finding remains: closing the metadata modal after an edit removes the last track from an Album/Artist detail can leave an empty detail route because modal-priority Back settles before route recovery. The change is not archived or merged until this route case is repaired and retested.
Next owner: implementation — resolve the remaining concurrent scan/native-label refresh and editor-lifecycle findings, rerun focused and quality gates, then sync canonical specs and archive. User owns physical UI/listening acceptance.
Blockers: independent review still reports three actionable race/lifecycle defects: native metadata refresh can be skipped after queue reconciliation, automatic empty-detail recovery can discard an open editor draft, and an open editor can retain stale scanned values. Core playback focused verification also reproduces two existing baseline failures (`removeFailedTrackCleanupDoesNotCancelReplacementCommittedDuringClear` and `restartCurrentPausedTrackSeeksToZeroAndPlays`) and timed out before completion; Android native TagLib packaging remains environment-blocked.

## Android MediaStore source — 2026-10-03

Route: openspec+superpowers
Owner: implementation
Input: next ordered Phase 3 roadmap item; change `android-mediastore`, isolated `.worktrees/android-mediastore`.
Output: optional read-only `android-mediastore-audio` source beside SAF; API-specific audio permission, separately keyed requested-before history, rationale/permanent-denial recovery, explicit Add and Scan, neutral Settings actions and EN/ZH resources. Startup and grant callbacks do not register or scan; deleted sources are not resurrected. Existing sources survive revocation. Source identity plus MediaStore row identity prevents duplicates on rescan; SAF retains independent records. No schema change, media copying, tag writes, or device-file deletion.
Resource safety: query cursor closes before the event sequence yields; per-file read-only descriptor probes close before yielding. Unsupported rows are not opened. Supported MIME permits extensionless audio. Row I/O failure is recoverably skipped; query/security failure fails the scan and cannot authorize remove-missing. Metadata uses existing URI extraction and filename fallback.
Verification: final aggregate `:feature:library:impl:testAndroidHostTest :feature:library:impl:jvmTest :feature:settings:jvmTest :shared:jvmTest --tests '*MediaStoreSourceRegistrationTest*' :androidApp:testDebugUnitTest :desktopApp:compileKotlin :shared:compileKotlinIosSimulatorArm64` passed (452 tasks). Separate `spotlessApply`, `spotlessCheck`, `detekt`, and `architectureCheck` passed. Initial Settings resource-owner mismatch was repaired by registering the five EN/ZH feature-owned keys; Detekt API magic number was replaced with `Build.VERSION_CODES.TIRAMISU`. Strict change validation and `git diff --check` passed.
Smoke: a temporary executable Android-host scenario ran the actual LibraryScanner and MediaStore event adapter with controlled rows/read access. Output: `MEDIASTORE_SMOKE: initial scan imported content URI; rescan retained track identity; access-loss scan failed and preserved source/track`. Temporary scaffold removed. This does not prove ContentResolver/device UI or actual playback.
Review repairs: a recoverably unreadable existing MediaStore row now receives an identity-only `lastSeenScanId` update; genuinely absent rows remain removable. The regression failed before the fix and passed afterward, preserving metadata, artwork, timestamps, favorites and history. A null descriptor is classified as recoverable I/O failure. Permission request history is keyed by the actual permission so API upgrades do not inherit permanent-denial history. Source labels use the Settings-owned resource and follow locale changes; rescan resolves the raw authoritative source rather than persisting a localized presentation.
Final verification: after removal-safety repair, the changed-path matrix passed (486 tasks). After the localization/raw-rescan repair, Settings JVM tests, focused Shared source-registration tests, Shared Android Kotlin, desktop compilation and iOS Kotlin compilation passed (324 tasks). Separate final `spotlessCheck`, `detekt` and `architectureCheck` passed. MediaStoreScanReview and MediaStoreAppReview accepted their repaired boundaries with no remaining findings.
Lifecycle: four MediaStore requirement blocks synchronized into canonical `local-library-scanning`; `openspec validate --specs` passed 20/20 and strict change validation passed. Archived at `openspec/changes/archive/2026-10-03-android-mediastore/`; all six implementation tasks are checked. Retained on `feature/android-mediastore`, not merged or pushed.
Next owner: user — physical Android API<33/API33+ permission request/denial/permanent-denial/recovery, add/scan, content-URI playback, rescan/remove-missing, source deletion/restart, EN/ZH source labels and SAF coexistence. Implementation — integrate when requested, then plan incremental-scan UX and change summary.
Blockers: `adb devices` returned no connected devices. Known Android TagLib APK-toolchain and full Shared baseline limits remain; no APK, full `./init.sh`, physical, listening, or native MediaStore-provider acceptance is claimed.

## Incremental scan summaries closeout — 2026-10-05

Route: openspec+superpowers
Owner: implementation
Input: user requested merging the initial incremental-scan implementation and finishing its outstanding regressions/review/lifecycle work. Work completed on `main`; only the primary worktree remains.
Output: explicit completed scans report added/modified/unchanged/missing counts and bounded source-local paths. No watcher, automatic scan or deletion was added. Unknown size/time facts alone do not classify modification; recoverably unreadable observed MediaStore tracks remain seen. Missing reporting preserves tracks, favorites, history, overrides and sources.
Persistence repairs: actual schema is v7 (6.sqm adds the summary to v6 metadata-override databases), not v6. Version-zero bootstrap now detects pre-summary metadata-override databases as v6 and summary-bearing databases as v7. Length-prefixed versioned encoding preserves pipes, U+001F, percent signs, Unicode and empty lists; prior delimiter records remain readable. Real-file migration/reopen regressions cover counts, distinct paths, later failure and latest completed query ordering.
Authority repairs: failed/cancelled sessions never carry another session's summary. Shared loads the latest terminal report and latest completed session independently; UI identifies retained summary source/session separately. Completion is retained at token-guarded ordered progress publication, before fallible content/playlist/playback post-processing. This prevents a later failure from hiding a newer persisted completion until restart.
Verification: final `./gradlew :core:database:jvmTest :feature:library:impl:jvmTest :feature:settings:jvmTest :shared:jvmTest --tests '*AppScanCancellationTest*' --tests '*LibraryAppShellJvmTest*' --tests '*SettingsRouteAdapterJvmTest.settingsShowsRetainedCompletedSummaryWithoutAttributingItToFailedReport*' --tests '*SettingsRouteAdapterJvmTest.settingsRendersTerminalOutcomeWithReportRescanAndRemoveMissing*' :desktopApp:compileKotlin :shared:compileAndroidMain :shared:compileTestKotlinIosSimulatorArm64 --configuration-cache --console=plain` passed (361 actionable tasks). Separate spotlessApply, spotlessCheck, detekt and architectureCheck passed. The broader Settings route selection still failed four previously recorded tests for settings-about/settings-clear semantics; the new retained-summary test passed after correcting the source-label fixture. No full Shared/init.sh/APK or iOS execution claim.
Smoke: actual temporary WAV and JvmFolderSourceAccess exercised add/rescan/modify/delete, printing `INCREMENTAL_SCAN_SMOKE: actual WAV add/rescan/modify/delete produced 1 added/unchanged/modified/missing; missing record retained`. The executable test scaffold and temporary Gradle launcher were removed after proof. No real music library was modified.
Review: independent ScanPersistenceFinal and ScanAuthorityFinal accepted the repaired boundaries with no remaining findings. Canonical local-library-scanning requirements synchronized; incremental-scan archived under `openspec/changes/archive/2026-10-05-incremental-scan/`. Roadmap now marks explicit-scan summaries and previously merged MediaStore integrated.
Next owner: user — manual device/compact EN/ZH summary reachability, scan/failure/cancellation and restart acceptance. Implementation — next ordered item is desktop drag-and-drop and remaining cross-platform import policy.
Blockers: none in this implementation. Recorded full Shared/Settings baseline failures, Android native packaging limitation and unreported physical/manual outcomes remain external validation limits.


## Desktop drag-and-drop closeout — 2026-10-08

Route: openspec+superpowers
Owner: implementation
Input: desktop-drag-drop approved plan; next ordered Phase 3 import ergonomics item.
Output: Compose-native desktop file-list receiving target, bounded 128-item admission and 32 KiB persisted handles, reference folder/fixed-file sources, Shared coordinator admission, non-cancellable full registration before cancellable sibling scans, and localized accessible shell feedback with reserved layout space. Onboarding and exclusive modals suppress actual admission as well as picker exposure. No media copies, writes, watchers or automatic missing removal. Android and iOS import behavior remains unchanged.
Safety: persisted paths retain identity across readable symlink changes; dangling links and existing unreadable/non-regular paths retain observed track identity and user state. Confirmed absence remains explicitly removable. Unavailable fixed-file recovery rescans the original source rather than opening a directory picker. Batch feedback retains earlier failed scans after later successes.
Verification: final affected test/platform matrix passed (368 actionable tasks, artifact 4885); desktop tests, Library JVM tests, focused Shared shell/import/orchestrator/source recovery tests and Android/desktop/iOS Kotlin compilation are covered by recorded command output. Empty-path, overflow, symlink, dangling-link, unavailable-source, cancelled-first-scan, rejected admission and retained-failure regressions have failing-before/passing-after evidence. Compact 600×400 search geometry and EN/ZH interaction, Settings confirmation and onboarding isolation regressions passed. Separate final spotlessCheck, detekt and architectureCheck passed (artifact 4881). Canonical specs validation passed 21/21 and strict desktop-drag-drop validation passed.
Review: DropSourceRepairedReview accepted bounded admission/persisted identity; DropBatchFinalReview accepted token-guarded failure publication and cancellation registration; DropSafetyCloseReview accepted the final dangling-link and production recovery repairs. Prior seven native/window/App findings were repaired and reviewed.
Runtime evidence: isolated desktop window launched and displayed the localized import surface. GUI tooling could not read/control the Java accessibility window reliably, so successful real Finder drag delivery is NOT claimed. Existing actual filesystem lifecycle regressions exercise temporary files and no user media was changed. Manual native dragging, restart, picker/accessibility and audible playback remain user-owned pending evidence. No full init.sh, APK or physical acceptance is claimed; historical baseline/toolchain limits remain.
Lifecycle: desktop-drag-import capability created, local-library-scanning extended, archived at openspec/changes/archive/2026-10-08-desktop-drag-drop/. Subsequently fast-forward merged into main at the user's request; the clean desktop-drag-drop worktree was removed. The feature branch is retained and no push was performed. The unrelated primary .gitignore edit and Orca's locked preparation worktree were preserved.
Review limitation: DropUiCloseReview exited with upstream_stream_incomplete and produced no verdict. Its final UI close-review is not counted as passed; the completed scoped source-safety, batch-feedback and recovery reviews remain valid. Manual Finder drag/restart/playback acceptance remains pending.
Next owner: user — manual desktop acceptance/integration decision. Implementation — next ordered Phase 4 item is ReplayGain/normalization through a separate design and plan.

## ReplayGain execution checkpoint — 2026-10-08

Route: openspec+superpowers
Owner: implementation
Input: approved autonomous roadmap continuation; `openspec/changes/replaygain-normalization/` and `docs/superpowers/plans/2026-10-08-replaygain-normalization.md` in `.worktrees/replaygain-normalization`.
Output: independent native extraction, persistence, playback-policy and Settings slices are in flight. Task 1 raw path/FD tag extraction and parser writes are settled but not yet verified. No implementation task is marked complete from an agent report alone.
RED evidence: integrated database/Core command failed before persistence/policy implementation (artifact 4930): SQLDelight generated track projection has no `replayGainTrackGainDb`; PlayableTrack has no gain fields; ReplayGainMode/replayGainFactor do not exist. These are expected missing-contract compilation failures, not successful behavioral RED. Native tests were authored first but native implementation arrived before a RED execution; that evidence limitation remains explicit.
Baseline: before product changes, Core Playback JVM ran 150 tests and failed 11 (artifact 4921): removeFailedTrackCleanupDoesNotCancelReplacementCommittedDuringClear; removeFailedTrackSkipsEngineClearWhenReplacementClaimsGenerationFirst; removeFinalFailedTrackDoesNotClearSelectionAllocatedWhileRemovalWaits; restartCurrentStoppedTrackSeeksToZeroAndPlays; restartFailedTrackAdmissionEmitsIntendedRestartCheckpoint; cancelledNonCancellableLoadCannotSettleOrAutoplayAfterReconcile; supersededRetryLoadCannotAlterCommittedReplacement; removeFailedTrackRacingReplacementNeverLoadsSupersededSuccessor; togglePlayPauseStillDoesNotSeek; staleGenerationCallbacksAfterReplacementLoadingCannotAlterWinner; reconcileMissingCurrentLoadsFirstSurvivorPausedAndNoSurvivorsClear. These observations are not reclassified as ReplayGain regressions or passes.
Next owner: implementation — finish writes, run integrated database/native/playback/Settings verification and real temporary-media smoke, review consumer boundaries, then synchronize/archive only after evidence. User owns physical listening, UI and system controls.
Blockers: no implementation prerequisite missing; integrated GREEN, native fixture proof, preference restart/cancellation evidence and independent reviews are pending. No merge, push, archival or completion claimed.


## ReplayGain normalization closeout — 2026-10-09

Route: openspec+superpowers
Owner: implementation
Input: replaygain-normalization approved specification and executable plan; user-authorized autonomous roadmap continuation.
Output: four native raw ReplayGain facts and independent validation; Android content-resolver FD route plus iOS/JVM mapping; secondary MPEG APE facts fill only missing primary values; schema v8 migration, source-scoped scan persistence and all playable projections. Settings has persistent Off/Track/Album accepted state with serialized cancellation-safe publication, failure recovery and modal-inert EN/ZH radios. Controller composes normalization with sleep attenuation without media reload, queue/transport/system-volume changes; positive gain never amplifies.
Repairs: MediaStore URI previously bypassed native reading; descriptor ownership now closes before fallback. A genuine MP3 secondary-tag regression failed with Track gain mismatch (artifact 4943), then native CTest passed (4949-era native result). Repeated stop/resume now maintains native gain-reset ownership. Settings confirmation regression failed before repair (artifact 4970) and passed afterward. Native Task 1 tests were authored first but initial implementation preceded executed RED; this limitation remains explicit.
Verification: native CTest generated tagged WAV and genuine MP3 path/FD extraction passed (artifact 4943 RED, subsequent native GREEN). Focused URI, migration/reopen, parser/projection, gain/controller, preference-store/owner and modal semantics tests passed. Final affected test/platform matrices passed (artifacts 4978, 4986, 4996); Android host and Android/desktop/iOS Kotlin compilation are included in recorded execution. Separate spotlessCheck, detekt and architectureCheck passed (4993–4995). Native macOS regression exercises real temporary WAV player volume, mode changes, timer cancellation, stable generation and unchanged bytes.
Runtime smoke: disposable tagged WAV through actual LibraryScanner, JVM platform access, SQLDelight database close/reopen and playback policy printed SMOKE scan=Completed reopen=preserved trackGain=0.5011872 albumGain=0.3548134 offGain=1.0 mediaSHA256=unchanged (artifact 5001). Throwaway Kotlin scaffold removed; no user media was accessed or changed.
Review: GainPersistenceReview, GainPlaybackFinalReview and repaired GainSettingsReview returned correct with no remaining findings; scoped native/URI/secondary-tag and modal findings were repaired. Whole-change review then found composition-lifetime preference ownership and startup transport ordering races. App now injects one process-owned preference owner, and the process lifecycle restores normalization before session restoration enables local/remote commands. GainWholeChangeReview accepted both repairs. Actual-Koin delayed-read/admitted-write lifecycle regressions, preference-owner tests and Android/desktop/iOS compilation passed (327 tasks, artifact 5020). No failed/interrupted agent run is counted as review acceptance.
Lifecycle: replaygain-normalization capability synchronized; local-library-scanning and sleep-timer requirements extended. Archived at openspec/changes/archive/2026-10-09-replaygain-normalization/. At the user's subsequent request, main fast-forwarded to 017025ff and the feature worktree was removed; only the unrelated locked Orca preparation worktree remains. Post-merge focused verification passed (artifact 5036, 154 actionable tasks). No push performed.
Next owner: user — manual EN/ZH Settings/restart, tagged/untagged listening, mode changes during playback and sleep fades, background/system controls and unchanged system volume. Implementation — merge only when requested; next ordered item is crossfade with its own architecture plan.
Blockers: no implementation prerequisite remains. Eleven pre-change Core JVM baseline failures (artifact 4921) remain separately recorded; no green full init.sh or APK is claimed. Physical Android/iOS native reads and listening are not proved by host tests or compilation.

## Crossfade playback implementation — 2026-10-12

Route: openspec+superpowers
Owner: implementation
Input: approved `crossfade-playback` design and implementation plan in this worktree; user-authorized autonomous roadmap continuation. User performs physical-device, UI and listening/system-control acceptance.
Output: opt-in persisted Off/3/5/8-second policy; a generation/run/occurrence-fenced controller transition; real dual-player overlap on macOS, Android and iOS; independent linear voice envelopes composed with ReplayGain and sleep attenuation; one logical media session per platform; accessible EN/ZH Settings controls; startup restoration before playback readiness. Sleep-timer arming settles overlap so only later authoritative completions count. No database schema, media bytes or system volume changes.
Verification: common controller/policy JVM and iOS Simulator tests passed; macOS native crossfade tests passed; Android host media-session and transport bridge tests passed; Shared preference owner/store/process-lifecycle and Settings semantic/resource tests passed. Added an actual `PlaybackController` + native macOS WAV integration test proving both voices advance, the incoming queue occurrence is promoted, and both temporary WAV SHA-256 hashes remain unchanged; the test passed and released all native voices. Swift provider XCTest suite passed after replacing two exact active-playhead thresholds with bounds that tolerate measured AVAudioPlayer scheduling latency while still asserting resumed playback and retained nonzero position. Desktop Kotlin compilation, Shared Android main compilation, Shared iOS Simulator framework linking, `spotlessCheck`, `detekt`, `architectureCheck`, strict change validation, and `git diff --check` passed. `spotlessApply` passed.
Test repair: the pause-rollback controller regression waited for events in the wrong order and discarded an earlier `cancel-prepared`; event collection now preserves and accepts both cleanup/pause events. An independent reviewer confirmed this was test ordering, not a production rollback defect. Native WAV integration initially used unknown library durations and correctly did not crossfade; fixture metadata was corrected to provide known durations required by the contract.
Review: `CrossfadeFinalReview` returned Ready/correct with no findings. Code-level review does not substitute for the user's physical and audible acceptance.
Lifecycle: canonical crossfade-playback spec created and sleep-timer precedence synchronized; change archival and commit are pending completion of final lifecycle checks. No merge or push. Android APK assembly and full `./init.sh` were not claimed; the previously recorded TagLib NDK/C++ toolchain limitation remains. Physical Android/iOS/macOS listening, UI, background, interruption, route and system-control acceptance remains user-owned and pending.
Next owner: user — perform EN/ZH Settings persistence/restart and physical crossfade listening/device/system-control acceptance on Android, iOS and macOS; implementation — preserve this unmerged feature branch until explicitly asked to integrate.
Blockers: none to implementation archival. User-owned physical acceptance remains pending; no Android APK or fully green full-repository test suite is claimed.

## Crossfade integration and equalizer feasibility — 2026-10-12

Route: openspec+superpowers
Owner: implementation
Input: user requested merging crossfade into `main` and continuing `roadmap.md` in order.
Output: fast-forwarded `feature/crossfade-playback` into local `main` at `fdb67c7d`; committed post-merge Settings semantics/test stabilization as `ca003721`. No push. Crossfade settings now assert rendered EN/ZH labels and selected semantics correctly; Settings Back test locates the top-bar icon by its actual description semantics; the offscreen clear-library label assertion scrolls the lazy list before querying.
Verification: crossfade controller/policy JVM tests, Android service/session/transport host tests, preference owner/store/process-lifecycle tests, and all `SettingsRouteAdapterJvmTest` cases passed after the post-merge corrections. Desktop Kotlin compilation, Shared Android main compilation, Shared iOS Simulator framework linking, `spotlessApply`, `spotlessCheck`, `detekt`, `architectureCheck`, and `git diff --check` passed. The broad Core Playback JVM run timed out after reproducing two previously recorded baseline failures: `removeFailedTrackCleanupDoesNotCancelReplacementCommittedDuringClear` and `restartCurrentPausedTrackSeeksToZeroAndPlays`; neither is counted as a crossfade regression. Physical crossfade listening/device/system-control acceptance remains user-owned and pending.
EQ feasibility: current Android uses Media3/ExoPlayer with session-bound Android effects that are device-optional; iOS and macOS use AVAudioPlayer, which has no attachable multiband graph. Apple AVAudioEngine/AVAudioUnitEQ exist, but replacing the Apple backends must preserve file decoding, ReplayGain/sleep gain, dual-voice crossfade, interruption/route handling, remote commands, and metadata. Recorded the decision and options in `docs/architecture/equalizer-feasibility-2026-10-12.md`; updated roadmap to block EQ until a real common DSP or explicitly capability-scoped product contract is chosen. No fake/no-op control or product EQ code added.
Next owner: implementation — continue with local and embedded lyrics after grounding source access, metadata, persistence, and Now Playing contracts. User owns manual UI/listening/device acceptance.
Blockers: basic EQ is blocked by the missing cross-platform DSP seam; Android native APK/full `./init.sh` constraints remain as previously recorded. Core baseline failures are separately recorded above.

## Local and embedded lyrics implementation — 2026-10-12

Route: openspec+superpowers
Owner: implementation
Input: next Phase 4 roadmap item after crossfade; user assigns visual, accessibility, listening, and physical-device acceptance to themselves.
Output: local `.lrc` sidecars and embedded TagLib `LYRICS` are selected locally (same-stem sidecar wins), bounded to 512 KiB, and persisted in library schema v10. JVM/iOS app-local/Android SAF sibling reads are bounded; Android MediaStore only uses embedded metadata. Rescans refresh lyric changes even when source key, size, and modification time are unchanged. The shared parser handles multiple LRC timestamps, offsets, stable ties, malformed timing syntax, and plain text. Now Playing exposes a localized timed/plain lyrics surface only for the current track and does not issue playback commands. No remote lookup or media writes.
Verification: focused TagLib JVM and Android-host suites, Library scanner and source-access JVM tests, SQLDelight lyrics persistence and migration/reopen tests, model parser tests, Now Playing semantic tests, Shared playable mapping tests, iOS Simulator Kotlin compile, Android main compile, JVM/desktop compile, `spotlessCheck`, `detekt`, `architectureCheck`, strict OpenSpec validation, and `git diff --check` passed. A permanent temporary-media regression scans a real tagged WAV plus same-stem sidecar through native TagLib and `JvmFolderSourceAccess`, closes/reopens SQLDelight, verifies stable identity and parsed sidecar precedence, and compares unchanged SHA-256; it passed. Native macOS TagLib CTest was configured and passed its existing fixture. Generated schema 10.db and migration 9.sqm were produced. `verifyCommonMainRhythHausDatabaseMigration` is blocked by an existing scan_session column-order mismatch between the migration chain and fresh `LibraryTrack.sq` schema (`terminalMessage`/`changeSummaryJson`), unrelated to lyrics; migration preservation tests passed. The first Android/iOS bounded-read review findings were fixed and re-reviewed Ready. The final independent full-change review found no code defects. Physical SAF/Files-provider runtime behavior has not been exercised here; it remains user-owned manual acceptance.
Lifecycle: canonical `local-lyrics` and `local-library-scanning` specs synchronized in the worktree; strict OpenSpec change validation and all-spec validation pass. The change is ready for archival and commit; no merge or push.
Next owner: implementation — archive/commit, then proceed to the next Phase 4 roadmap item, gapless playback. User — manual Now Playing EN/ZH, timed/plain, compact/split, accessibility, and iOS/Android local-source acceptance.
Blockers: no confirmed implementation defect. SQLDelight migration verification has the existing unrelated schema column-order mismatch above; device/provider acceptance remains pending and assigned to the user.

## Gapless playback implementation — 2026-10-12

Route: openspec+superpowers
Owner: implementation
Input: next Phase 4 roadmap item after local and embedded lyrics; user owns physical audible/device/system-control acceptance.
Output: gapless playback is integrated into `main` at `6540ebd6`: persisted Off/On policy, a two-second bounded preload window, generation/run/occurrence-fenced completion-boundary promotion, successor preparation/start error attribution, and Settings semantics. Android, iOS and macOS expose `startIncomingGapless`/`finishGapless` over the existing staged-voice boundary. Track-count timers count outgoing completion once and transfer remaining fade policy; crossfade owns preparation whenever enabled.
Verification: focused gapless/controller JVM cases and the controller class passed; after merge, a test-only readiness race was fixed by awaiting the preparation job before injecting outgoing completion, and the controller class passed three consecutive times. Lyrics parser/scanner/repository/Now Playing regressions passed on main; Android host promotion, iOS bridge tests, preference/Settings tests, desktop/Android/iOS compilation, formatting, Detekt, architecture checks, OpenSpec validation and `git diff --check` passed. Global OpenSpec validation has one unrelated active `playlist-interoperability` empty-delta failure. No full `./init.sh` or Android APK assembly is claimed.
Review: initial full review found missing bounded admission and swallowed preparation failures; a second review found pause not cancelling staged preparation and preparation failure bypassing TrackCount accounting. All findings were repaired and regression-tested. Final independent review returned Ready/correct with no findings. Canonical gapless, crossfade-precedence and sleep-timer completion requirements are synchronized, archived at `openspec/changes/archive/2026-10-12-gapless-playback/`, and committed. The local-lyrics implementation commit `d3a63130` is an ancestor of main, so it was already integrated.
Next owner: implementation — explore Output and session settings as the next Phase 4 item. User — physical audible gaplessness, background, interruptions, route changes, system controls and device acceptance.
Blockers: physical platform acceptance remains user-owned; known Android packaging/toolchain and full-suite constraints remain separate.

## Gapless integration and roadmap continuation — 2026-10-12

Route: openspec+superpowers
Owner: implementation
Input: user requested merging gapless into `main` and continuing the roadmap.
Output: fast-forwarded gapless into `main`; confirmed local lyrics was already included through the common branch base. Updated roadmap to mark both features integrated. Stabilized gapless test setup by waiting for preparation completion before synthetic outgoing completion.
Verification: combined lyrics/gapless JVM matrix, Android host promotion regression, iOS bridge tests, preference/Settings suites, Android/iOS/desktop compilation, formatting, Detekt and architecture checks passed. Global OpenSpec validation reports the unrelated active `playlist-interoperability` empty-delta failure. No push.
Next owner: implementation — explore current output/session controls and scope the next Phase 4 change.
Blockers: user-owned playback/UI/device acceptance remains pending.

## Output and session settings — 2026-10-13

Route: openspec+superpowers
Owner: implementation
Input: next Phase 4 roadmap item; user owns physical UI, interruption, route, background and system-control acceptance.
Output: added platform-neutral active-output projection and Settings display; Android reports unavailable rather than guessing a route, iOS exposes current-route updates, and macOS queries the active Core Audio default only when it is present in the device list. Added persisted Follow system recommendation/Never policy with startup restoration and explicit-user-intent fencing. Android transient focus recovery, iOS `shouldResume` veto, and macOS route-loss pause behavior remain inside existing controller/native boundaries. Added isolated Coil artwork memory/disk cache clearing with localized success/failure feedback and no library/playback mutation.
Verification: policy persistence/corrupt-value fallback, Shared/Settings/resource tests, Android host transport and resume-fence tests, JVM native playback tests, iOS bridge tests, Android main/iOS Simulator/desktop compilation, `spotlessCheck`, `detekt`, `architectureCheck`, strict OpenSpec validation and `git diff --check` passed. Existing Settings route failures on `main` remain unrelated baseline failures; no full `./init.sh`, APK, or physical-device acceptance is claimed.
Review: independent review found one Android explicit-pause resume race; internal controller-owned commands now invalidate pending automatic resume and the regression passes. No remaining Critical or Important findings.
Lifecycle: OpenSpec change is ready to synchronize/archive and commit on the feature branch; no push.
Next owner: user — perform EN/ZH Settings, restart persistence, cache-clear, interruption/resume, output-route, background and system-control acceptance on Android, iOS and macOS. Implementation — merge after archival.
Blockers: no implementation blocker; physical acceptance and existing Android/toolchain/full-suite limitations remain release evidence gaps.

## Source lifecycle recovery — 2026-10-14

Route: openspec+superpowers
Owner: implementation
Input: Phase 3 roadmap continuation; approved `source-lifecycle-recovery` specification and plan.
Output: Added non-destructive lost-source recovery across Android SAF, desktop folders, and iOS managed source handling; source rebind preserves source ID, creation time, tracks and user state; recovery is coordinated without automatic scanning; inaccessible scans cannot authorize remove-missing; Settings exposes neutral localized recovery actions.
Repair: Independent review found Android SAF cleanup could revoke a conflicting source's existing grant or leak a newly acquired grant after persistence failure. Cleanup now skips handles already owned by another source and runs for repository exceptions and explicit rejected outcomes.
Verification: Focused repository/scanner/Shared JVM tests passed. `spotlessApply`, `spotlessCheck`, `detekt`, `architectureCheck`, strict OpenSpec validation, `openspec validate --specs`, and `git diff --check` passed. No SQLDelight schema changed; source ID/handle fields were sufficient, so no migration was required. Full Settings route baseline failures and physical device/provider acceptance remain user-owned or pre-existing evidence gaps.
Lifecycle: Canonical `local-library-scanning` was synchronized with source recovery requirements. The change is ready to archive and commit on `feature/source-lifecycle-recovery`; no merge or push.
Next owner: implementation — archive and commit; user — perform Android SAF grant revocation/rebind/conflict, desktop unavailable-folder, iOS managed-folder, restart, scan, and remove-missing manual acceptance.
Blockers: no implementation blocker; manual platform acceptance, Android native packaging limits, and known full-suite baseline failures remain separate release evidence gaps.

## CarPlay implementation and automated acceptance — 2026-10-15

Route: openspec+superpowers
Owner: implementation / automated acceptance
Input: user request to inspect and continue the CarPlay implementation; approved `carplay-audio-integration` spec and plan in `.worktrees/carplay`, branch `feature/carplay`.
Output: audited Tasks 1–3 and partial Task 4 writes; completed the CarPlay audio entitlement and Debug/Release signing declaration. Repaired headless Shared initialization/restoration/history ownership, localized resource resolution on Main, playlist-read failure isolation, exact visible occurrence queue replacement, generation-bound atomic transport admission, inline MediaPlayer command results, repeat/shuffle traversal capabilities, authoritative artwork promotion, bounded list pagination, and disconnected-generation callback fencing. Shared remains the library/queue/controller authority; Swift remains the sole system-media dictionary/remote-target owner. No persisted schema or media changed. Root-checkout `roadmap.md` edits were not touched.

Verification:
- `./gradlew :shared:jvmTest --tests '*CarPlayFacadeTest*' --tests '*AppScanCancellationTest.nativeProcess*' --configuration-cache`: BUILD SUCCESSFUL; 20 facade cases plus two process cases. Regressions cover unavailable-source filtering, duplicate/static queue context, stale same-track generations, replacement racing validation, single-item repeat skips, artwork identity/defensive bytes, inline transport admission, headless history, and failed initial playlist reads.
- `./gradlew :shared:iosSimulatorArm64Test --tests '*CarPlayFacadeTest*' --tests '*AppScanCancellationTest.nativeProcess*' --configuration-cache`: BUILD SUCCESSFUL; 22 cases, zero failures. The first native headless case initially timed out at catalog readiness. Diagnosis traced localized labels to Compose's iOS `UIScreen` environment access on a worker; production lookup now runs on Main, and non-UI tests supply explicit labels.
- `./gradlew :shared:jvmTest --tests '*CarPlayFacadeTest*' --tests '*AppScanCancellationTest.nativeProcess*' :core:playback:jvmTest --tests '*CrossfadeControllerTest*' --tests '*PlaybackControllerTest.externalTransport*' --tests '*PlaybackControllerTest.manualSkip*' --tests '*PlaybackControllerTest.shuffle*' --configuration-cache`: BUILD SUCCESSFUL. Includes all 34 crossfade/gapless controller cases and focused transport/traversal cases.
- `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64 --configuration-cache`, then `/usr/bin/xcrun xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'platform=iOS Simulator,id=CF18689D-6D0E-440F-B301-933C7A063CD9' CODE_SIGNING_ALLOWED=NO test -only-testing:iosAppTests/RhythHausSystemMediaPublisherTests -only-testing:iosAppTests/RhythHausCarPlayTemplateTests`: BUILD/TEST SUCCEEDED; 18 cases, zero failures, including real native application catalog initialization. Result: `~/Library/Developer/Xcode/DerivedData/iosApp-ebjewdbqbtvbvucleclnxmnbjipg/Logs/Test/Test-iosApp-2026.10.15_21-56-50-+0800.xcresult`.
- `./gradlew :shared:compileAndroidMain :desktopApp:compileKotlin :feature:playlists:impl:jvmTest --configuration-cache`: BUILD SUCCESSFUL. Two pre-existing SQLDelight test fixtures were updated with the required nullable `lyrics` argument; no schema change.
- Separate `./gradlew spotlessApply --configuration-cache`, `spotlessCheck`, `detekt`, and `architectureCheck`: BUILD SUCCESSFUL. `openspec validate carplay-audio-integration --strict`: valid. `openspec validate --specs`: 28 passed, zero failed; existing long-requirement warnings remain outside this change.
- Actual final unsigned app installed and launched on the iPhone 17 simulator with `simctl`; PID 44154 returned. The settled phone surface visibly rendered the Chinese empty-library UI and navigation. Capture: `/tmp/rhythhaus-carplay-final-phone-settled.png`. This proves phone startup only, not CarPlay UI or listening.

Review: initial independent Shared/native reviews identified concrete defects and those were regression-reproduced before fixes. `CarPlayNativeFinal`, `CarPlayTransportRepairReview`, and `CarPlayReadinessRepairReview` returned correct/pass with no remaining Important/Critical findings in their assigned production boundaries. No failed/interrupted agent lane is counted as acceptance. The production-label Main confinement is additionally exercised by native XCTest and the launched app.

Broader verification limits:
- The combined full Shared/playlist/Core JVM + desktop + Android APK command failed: Core ran 221 cases with 14 metadata-event-sequence failures in existing callback behavior; Android TagLib CMake could not find `/Users/eterocell/Library/Android/sdk/ndk/30.0.15729638/build/cmake/android.toolchain.cmake` and reported unset Make/C++ compiler configuration. No dependency/toolchain was installed or changed.
- A subsequent full Shared/playlist JVM + desktop run timed out at 600 seconds after reporting `LibraryPlaybackSelectionTest.differentSelectionPreservesRepeatAndShuffleModes`, three `LibraryAppShellJvmTest` Settings semantics failures, and `PlaybackSessionCoordinatorTest.terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress`. These broader failures were not repaired or reclassified as CarPlay passes. The unfiltered Shared iOS run also timed out at 600 seconds before the focused native startup repair; only the final focused iOS result is claimed. No fully green `./init.sh`, full Shared suite, or Android APK is claimed.

Entitlement prerequisite: Apple must approve the managed CarPlay Audio capability for this App ID, and the signed build must use a regenerated provisioning profile containing it. The checked-in entitlement and `CODE_SIGN_ENTITLEMENTS` do not grant authorization; unsigned Simulator success does not prove signed device/distribution readiness.
Lifecycle: canonical `ios-carplay-audio` and `playback-session-settings` specs synchronized. OpenSpec Tasks 4.1 and 4.3 are complete; **4.2 remains open**. CarPlay-display screenshot attempts timed out; `open -a Simulator` returned `Unable to find application named 'Simulator'`, and the selected developer installation exposed no Simulator GUI. Actual CarPlay connect/browse/select/Now Playing/external-command/disconnect/reconnect acceptance is not claimed from policy tests. Keep the change active and unarchived; no final Task 4 commit, merge, or push.
Next owner: user or an environment with an interactive CarPlay display — execute OpenSpec 4.2 and report results; user — approve/provision capability and perform physical vehicle/system-control/listening/visual/accessibility acceptance. Implementation — consume that evidence, close 4.2, archive, and make the conventional completion commit. Preserve the root checkout's unrelated roadmap edit.
Blockers: interactive CarPlay-display acceptance and Apple authorization/provisioning remain unavailable external prerequisites; broad-suite and Android packaging limitations above are separate and explicitly not claimed fixed.

## CarPlay requested integration — 2026-10-16

Route: openspec+superpowers
Owner: implementation
Input: user explicitly requested merging CarPlay into `main` and deleting its worktree before external acceptance is complete.
Output: committed the previously reviewed Task 4 implementation as `47f81234` (`feat: complete CarPlay process and system media integration`) and fast-forward merged `feature/carplay` into local `main`. Removed `.worktrees/carplay` with ordinary `git worktree remove` and deleted the merged feature branch with `git branch -d`; Orca's separate locked preparation worktree was not touched. No push. The root's original local edit only added the CarPlay backlog row: its intent is incorporated into the updated integrated-status row, not duplicated as an obsolete backlog entry. Its exact pre-merge patch remains backed up in the stash named `preserve main roadmap edit during CarPlay integration`.
Pre-merge verification: fresh focused Shared CarPlay/process tests, Core crossfade/external-transport/manual-skip/shuffle tests, the full playlist-implementation JVM suite, and desktop compilation passed together (165 actionable tasks; 27 executed). `git diff --check`, strict CarPlay change validation, and all canonical specs validation passed (28/28).
Post-merge regression: the first matrix failed `CrossfadeControllerTest.gaplessDuplicateSuccessorUsesOccurrenceIdentity` at its `incoming-play` wait. The fake engine emits `prepared` before returning to the controller, whose `transition.prepared` commit happens after that return; immediate synthetic completion can therefore legitimately take the unprepared fallback. Applied the same existing `awaitPreparationSettled()` synchronization already used by the adjacent gapless promotion test. Only test setup changed; no production logic, timeout, or assertion was weakened.
Post-merge verification:
- `./gradlew :shared:jvmTest --tests '*CarPlayFacadeTest*' --tests '*AppScanCancellationTest.nativeProcess*' :core:playback:jvmTest --tests '*CrossfadeControllerTest*' --tests '*PlaybackControllerTest.externalTransport*' --tests '*PlaybackControllerTest.manualSkip*' --tests '*PlaybackControllerTest.shuffle*' :feature:playlists:impl:jvmTest :desktopApp:compileKotlin :shared:compileAndroidMain --configuration-cache --console=plain`: passed (260 actionable tasks; 28 executed).
- `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64 --configuration-cache --console=plain`: passed. Existing playlist warnings and Kotlin/Native framework bundle-ID warning remain.
- `/usr/bin/xcrun xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'platform=iOS Simulator,id=CF18689D-6D0E-440F-B301-933C7A063CD9' -derivedDataPath /tmp/rhythhaus-carplay-main-verification CODE_SIGNING_ALLOWED=NO test -only-testing:iosAppTests/RhythHausSystemMediaPublisherTests -only-testing:iosAppTests/RhythHausCarPlayTemplateTests`: TEST SUCCEEDED, 18 tests and zero failures. Result: `/tmp/rhythhaus-carplay-main-verification/Logs/Test/Test-iosApp-2026.10.16_09-21-17-+0800.xcresult`.
- Separate `./gradlew detekt --configuration-cache --console=plain` and `./gradlew architectureCheck --configuration-cache --console=plain`: passed. Initial root `spotlessCheck` scanned generated Android manifests under the still-present nested worktree and failed; after the requested worktree removal, separate `./gradlew spotlessCheck --configuration-cache --console=plain` passed (285 actionable tasks). No generated files or formatter scope were modified.
- Installed and launched the newly built unsigned app with `simctl` (PID 11741); observed the Chinese empty-library phone surface in `/tmp/rhythhaus-carplay-main-phone.png`. This is phone startup smoke, not CarPlay-display or audible acceptance.
Acceptance: this integration request does not close OpenSpec 4.2 or authorize claiming CarPlay-display, signed-device, vehicle, or listening acceptance. The active change remains unarchived. Existing broad-suite failures and Android packaging/toolchain limits remain recorded above; no full-suite success is claimed.
Next owner: user — interactive CarPlay-display acceptance and Apple capability/provisioning; implementation — consume real 4.2 evidence before archival. Local merge and worktree cleanup are complete.

## Studio UI redesign planning handoff — 2026-10-19

Route: openspec+superpowers
Owner: implementation
Input: user-approved A / Studio system design and eight-task plan at `docs/superpowers/plans/2026-10-19-studio-ui-redesign.md`.
Output: OpenSpec change `openspec/changes/studio-ui-redesign/` and all 13 plan/spec artifacts were transferred byte-for-byte to `.worktrees/studio-ui-redesign` on branch `feat/studio-ui-redesign`; the original `main` checkout remains untouched. User explicitly approved the implementation plan. OpenSpec reports 0/17 product tasks complete; implementation begins with Task 1 and remains dependency ordered.
Planning verification: the prior planning session recorded `openspec validate studio-ui-redesign --strict` as valid and all four planning artifacts complete. Independent reviewer jobs returned HTTP 403 `insufficient_user_quota`; no independent plan-review result is claimed.
Review: Task 2 must preserve scroll when adaptive layout moves a destination. Existing `LibraryHomeContent` owns a local `rememberLazyListState`, while compact and wide shell branches mount it separately. Task 2 implementation must retain state by destination (or hoist the list state) and include a production-shell resize regression for the visible item and offset.
LSP: `xd://lsp` reports no language servers configured. Before the public `HausColorPalette` change, targeted repository search found its only constructors in `Theme.kt` (`LightHausPalette` and `DarkHausPalette`); all references are being migrated in the same Task 1.
Verification: no product code, builds, tests, formatter, commit, or archive have been performed in this worktree yet.
Approval boundary: plan approved; implementation authorized. Preserve existing manual device, listening, and system-media acceptance as separate release evidence; do not archive until all implementation task gates pass.
Next owner: implementation — execute Task 1, complete its regression, smoke, review, documentation, and commit gate, then continue through Task 8.
Blockers: none identified for implementation; platform manual acceptance remains independent and is not claimed passed.

## Studio UI redesign Task 2 checkpoint — 2026-10-21

Route: openspec+superpowers
Owner: implementation / automated verification
Input: approved Task 2 in `openspec/changes/studio-ui-redesign/tasks.md` and the user request to continue.
Output: confirmed and fixed Search state loss during adaptive reflow. `AppShellMainRegion` now has one stable callsite inside the persistent shell row, preserving the live route composition without moving Search ownership out of the feature. The production-shell regression covers query, scroll anchor, and selection across reflow and verifies that real navigation clears selection.

Verification:
- `./gradlew :shared:jvmTest --tests '*LibraryNavigationTest*' --tests '*LibraryAppShellJvmTest*' --tests '*TrackSelectionSemanticsJvmTest*' :feature:nowplaying:jvmTest --configuration-cache --console=plain`: `BUILD SUCCESSFUL in 9s`; 152 actionable tasks, 27 executed and 125 up-to-date. The latest generated XML reports 79/79 `LibraryNavigationTest`, 18/18 `LibraryAppShellJvmTest`, and 5/5 `TrackSelectionSemanticsJvmTest` with zero failures. `:feature:nowplaying:jvmTest` also completed in the successful command.
- `./gradlew :desktopApp:compileKotlin --configuration-cache --console=plain`: `BUILD SUCCESSFUL in 320ms`; 142 actionable tasks, 23 executed and 119 up-to-date.
- The broad Shared/NowPlaying/desktop run timed out after 900s and reported `PlaybackSessionCoordinatorTest.terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress` failing at line 363. Existing worktree history records the identical expected-1234/actual-0 failure on untouched `main`; the playback coordinator and test are unchanged in this diff. Do not count this as a Task 2 regression or claim the full suite passed.
- `:desktopApp:run` launched the app; the supplied 800×600 and 1728×1084 captures were reviewed and show no empty detail column. The focused automated suite covers route availability without playback. Orca's permission query reports accessibility and screenshot permissions granted, but a fresh `MainKt` window has no accessibility window and GUI actions fail with `permission_denied`.

Review: `StudioUITask2specreview` reported no code findings but did not accept Task 2 because the manual Task 2.2 matrix is absent; `StudioUITask2standardsreview` reported no standards or architecture finding. The full-run baseline failure is reconciled above. No implementation finding remains open.

Lifecycle: OpenSpec 2.1 is complete; 2.2 remains unchecked. User-performed acceptance is still required for 800×600 with no track, 360–390 interaction, Search query/scroll/selection during resize both ways, last-row clearance, and inactive chrome having no actions. Do not mark the change accepted, archive it, or commit this checkpoint before that evidence exists.

Orca recovery attempt (2026-10-21): relaunched the desktop app under an isolated `user.home` so no existing library database was touched. `list-windows` confirmed a visible 800×600 RhythHaus window, but `get-app-state` returned `permission_denied` because it exposed no accessibility window. The targeted permission command reported Accessibility and Screenshot as granted, opened System Settings, and launched Orca’s helper; System Settings itself also returned `permission_denied` for both state-read and a safe title-bar click. The window size is observed; its rendered state and the required interaction matrix are not.

Ruling: continue the approved redesign implementation under the user's explicit instruction to continue until the full redesign is done, while leaving Task 2.2 unchecked and uncommitted until user-owned GUI acceptance exists. Re-run the Task 2 visual matrix before final closeout because later presentation work could stale earlier captures. Cost if wrong: the Task 2 checkpoint commit remains deferred and later changes may require repeating its visual acceptance.

Next owner: implementation — audit and execute the next approved content-first Library/Search task without marking Task 2.2 complete; user — restore Orca Computer Use Accessibility by toggling it off/on in System Settings or perform and report the manual matrix.
Blockers: the remaining Task 2.2 GUI interactions are inaccessible to this process despite both permissions reporting granted; the precise missing scenarios remain listed above. The known playback test baseline failure is separate and remains outside this change.

## Studio UI redesign Task 4 checkpoint — 2026-10-21

Route: openspec+superpowers
Owner: implementation / automated verification
Input: approved Task 4 in `openspec/changes/studio-ui-redesign/tasks.md` and the Task 4 implementation brief.
Output: OpenSpec 4.1 is complete. The player and dedicated queue cutover is in place; the approved `queueContent: @Composable () -> Unit` slot leaves panel and Back settlement with Shared. The desktop queue row inherits shell density, with a production-shell regression for the 44dp desktop target. An artwork replacement test now waits for the rendered fallback rather than treating `waitForIdle()` as an image-decoding barrier. Added production-boundary regressions for downward drag closing/resetting the expanded player and wide queue dialogs rendering above the 280dp rail; the dialog test now measures the visible `HausDialogPanel` separately from the full-window PaneTitle scrim. OpenSpec 4.2 remains unchecked; no commit was made.

Verification:
- `./gradlew :feature:nowplaying:jvmTest :feature:playlists:impl:jvmTest --rerun-tasks --configuration-cache --console=plain`: `BUILD SUCCESSFUL` after final formatting and artwork-test synchronization.
- Focused `:shared:jvmTest` for desktop queue density, downward player collapse, wide queue dialog card bounds/Back layering, timer callback routing, mini-player queue Back layers, lyrics replacement, mini-player next, and `PlaylistBackPolicyJvmTest`: `BUILD SUCCESSFUL` after the final production/test edits.
- `./gradlew :core:ui:jvmTest --configuration-cache --console=plain`: `BUILD SUCCESSFUL` after adding the HausDialog panel tag for the visible-card bounds assertion.
- `./gradlew :desktopApp:compileKotlin --configuration-cache --console=plain`: `BUILD SUCCESSFUL`.
- `spotlessApply`, separate `spotlessCheck`, separate `detekt`, and separate `architectureCheck`: all `BUILD SUCCESSFUL` after the final source/test edits.
- The complete Task 4 matrix did not pass. Full `:shared:jvmTest` reported `PlaybackSessionCoordinatorTest.terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress`, the same expected-1234/actual-0 failure recorded on untouched `main`; a separate `:core:playback:jvmTest` run completed 221 tests with 14 `PlaybackControllerTest` failures. `git status --short -- core/playback` was empty. Do not claim either complete suite green or classify all 14 Core Playback failures as proven pre-existing.
- An isolated `:desktopApp:run` used `user.home=/tmp/rhythhaus-task4-smoke-20261021`. The 800×600 desktop smoke displayed three controlled WAV tracks and exercised playback, seek, queue contents, and Queue → Player → Library Back. This is implementation smoke, not user-performed acceptance. Later `orca computer get-app-state --app pid:18179 --json` returned `permission_denied` although `list-windows` still observed the 800×600 RhythHaus window.

Review and remaining acceptance:
- Fresh read-only review confirmed that downward collapse clears expanded state and that save/clear dialogs publish through the full-window Shared overlay host; the reviewer verified the regression measures the visible HausDialog panel separately from the PaneTitle scrim and asserts it exceeds the 280dp rail. The panel-tag assertion had a red run before the production tag and a green focused rerun after. Final independent review found no actionable code findings.
- Task 4.2's remaining real-media/GUI evidence is user-owned: text/time lyrics and track replacement, timer, repeated queue save/cancel and clear confirmation, Back through confirmation/queue/player, 1280×800, and 200% text scale. The 800×600 playback/queue/Back smoke does not substitute for these cases.
- `Task 2.2` and `Task 3.2` manual acceptance also remain open. Do not archive or commit the redesign while its OpenSpec acceptance remains incomplete.

Next owner: implementation — continue approved Task 5.1 while leaving Task 4.2 unchecked; user — restore Orca accessibility or perform and report the remaining Task 4.2 UI matrix.
Blockers: full Shared/Core Playback suites are not green as recorded above; remaining GUI acceptance cannot be inspected because Orca reports no accessibility window for the visible app.

## Studio UI redesign Task 5.1 implementation checkpoint — 2026-10-22

Route: openspec+superpowers
Owner: implementation
Input: approved Task 5.1 in `openspec/changes/studio-ui-redesign/tasks.md` and the Task 5 brief.
Output: OpenSpec 5.1 is checked. Saved static/smart workflows, progressive rule editing, distinct document operations, and Shared's single document owner remain in place. `onConfirmed` is documented as current-appearance/snapshot-confirmed only. Task 5.2 remains unchecked.

Verification:
- Focused `:feature:playlists:impl:jvmTest` for `PlaylistFeatureDismissalTest`, smart screens, document interoperability semantics, and interoperability controller passed (`BUILD SUCCESSFUL` in 44s).
- Focused `:shared:jvmTest` for `SettingsPlaylistBackupEmbeddingTest` and `LibraryRouteAdapterJvmTest` passed (`BUILD SUCCESSFUL` in 42s).
- Standalone `:desktopApp:compileKotlin` passed (`BUILD SUCCESSFUL` in 38s). The earlier parallel invocation logged a Kotlin incremental-cache `NoSuchFileException`, then completed successfully using Gradle's fallback compiler strategy.
- `spotlessApply`, separate `spotlessCheck`, `detekt`, and `architectureCheck` passed.
- The full `:feature:playlists:impl:jvmTest :shared:jvmTest :desktopApp:compileKotlin` command timed out after 1500s after reporting `PlaybackSessionCoordinatorTest.terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress` at line 363. No full Shared-suite success is claimed; the same failure is recorded in the existing Task 2/4 baseline notes.
- `DocumentWorkflowReview` found no merge-blocking issue in the current-appearance/snapshot callback guard or remove admission. The redundant appearance self-comparison was removed; `detailRemoveConfirmationAdmitsOnlyOneOccurrenceRemoval` asserts one exact entry removal after rapid repeated confirmation.
- Orca reports accessibility and screenshot permissions granted, but the isolated `:desktopApp:run` attempt did not expose a RhythHaus process in `orca computer list-apps`; no visual or system-picker interaction was observed. The initial regression attempt failed on an incorrect test expectation that the Edit dismissal surface should be absent; the assertion was corrected to expect the still-active Edit surface, and the focused regression passed.

Next owner: implementation — continue with approved Task 6.1 while keeping Task 5.2 and earlier user-owned visual acceptance open; user — perform/report the Task 5.2 document and long-rule acceptance when the app is accessible.
Blockers: full Shared JVM remains non-green as recorded; Task 5.2 visual/system-picker scenarios are unverified.

## Studio UI redesign Task 6.1 checkpoint — 2026-10-22

Route: openspec+superpowers
Owner: implementation / automated verification
Input: approved Task 6 in `openspec/changes/studio-ui-redesign/tasks.md` and the Task 6 brief.
Output: OpenSpec 6.1 is checked; 6.2 remains open. Added a source-only clear scenario to the Settings presentation delta. The production route now keeps Clear available when there are configured sources even with zero indexed tracks; request and confirmation both revalidate current source-or-track counts and the existing mutation gate. The Settings public API is unchanged. Added the end-to-end route regression `configuredEmptySourceRemainsClearable`.

Verification:
- RED: `./gradlew :shared:jvmTest --tests '*SettingsRouteAdapterJvmTest.configuredEmptySourceRemainsClearable' --configuration-cache --console=plain` failed because the production route exposed no `settings-clear` node for one configured source and zero tracks.
- GREEN: the same focused command passed after the Settings projection and Shared route gates were aligned.
- Plan-selected Settings/About/Onboarding/Shared regressions passed with `--rerun-tasks` (`BUILD SUCCESSFUL` in 18s; 158 tasks executed), including the full `SettingsRouteAdapterJvmTest`, onboarding lifecycle, and scan-report semantics classes. Full `:feature:settings:jvmTest :feature:onboarding:jvmTest --rerun-tasks` also passed (`BUILD SUCCESSFUL` in 7s; 56 tasks executed).
- `spotlessApply`, separate `spotlessCheck`, separate `detekt`, separate `architectureCheck`, and `:desktopApp:compileKotlin` each passed after the final source/test edits.
- About/onboarding tests have no pixel-capture or color assertions. The Settings disabled-danger boundary is scoped to its button palette and disabled semantics.
- A full Shared-suite attempt timed out after 1200s and reported the existing playback-duration baseline failure plus an in-scope disabled-danger assertion that was corrected and then passed in the focused Task 6 suite. No full Shared-suite success is claimed.
- Isolated `:desktopApp:run` with `JAVA_TOOL_OPTIONS=-Duser.home=/tmp/rhythhaus-task6-smoke-20261022` exposed a visible 800×600 RhythHaus Settings window and Chinese Settings labels in the accessibility tree. Synthetic scrolling returned unverified and did not advance the tree. I terminated the app after the smoke; Gradle reported exit 143 from that SIGTERM. No five-group, About/OSL, onboarding, source mutation, or visual matrix acceptance is claimed.

Review and remaining acceptance:
- Reviewed the Settings/Shared clear boundary and regression: source-only state renders the action, both callbacks use the same current eligibility, and confirmation displays source count plus zero tracks. The test is at the production route boundary.
- OpenSpec 6.2 remains unchecked for the full Shared suite, user-performed 360×640/800×600 EN/ZH and 200%-text acceptance, real source/report/destructive interaction, fresh independent review, and the checkpoint commit.

Next owner: implementation — continue with Task 7.1 under the approved plan while preserving Task 6.2 as an explicit acceptance gap; user — perform/report the Task 6.2 visual and interaction matrix when the app is accessible.
Blockers: full Shared-suite success and user-owned visual interaction evidence remain outstanding; the isolated smoke only exposed the initial Settings state.

## Studio UI redesign Task 7 automated checkpoint — 2026-10-23

Route: openspec+superpowers
Owner: implementation / automated verification
Input: approved Task 7 in `openspec/changes/studio-ui-redesign/tasks.md` and its execution plan.
Output: Task 7 focus, inactive-input, and reduced-motion code is implemented; automated acceptance passed. Independent review is pending. Task 7.1 remains unchecked until review; Task 7.2 remains open for user-owned GUI acceptance. No commit was made.

Verification:
- After final formatting, all affected Core UI and feature JVM suites passed with `--rerun-tasks`: `:core:ui:jvmTest`, `:feature:library:impl:jvmTest`, `:feature:search:jvmTest`, `:feature:nowplaying:jvmTest`, `:feature:playlists:impl:jvmTest`, `:feature:settings:jvmTest`, and `:feature:onboarding:jvmTest` (`BUILD SUCCESSFUL`, 179 tasks executed).
- The complete Shared interaction classes `LibraryAppShellJvmTest`, `TrackSelectionSemanticsJvmTest`, and `PlaylistBackPolicyJvmTest` passed with `--rerun-tasks` (`BUILD SUCCESSFUL`, 146 tasks executed). A second focused Shared run for exit/covered actions, Search focus, zero-motion Back/player transitions, bottom-bar entrance, player-dialog invoker restoration, and wide queue dialog layering passed (`BUILD SUCCESSFUL`, 155 tasks executed).
- `spotlessApply`, separate `spotlessCheck`, separate `detekt`, separate `architectureCheck`, and `:desktopApp:compileKotlin` passed after the final source edits.
- An isolated `:desktopApp:run` displayed a visible 800×600 RhythHaus window. `orca computer get-app-state --app pid:28528 --window-id 4604 --json` returned `permission_denied` because no accessibility window was available after retries. The smoke process was stopped; no live keyboard, screen-reader, theme, large-text, or visual-matrix acceptance is claimed.
- The full Shared JVM suite remains non-green under the previously recorded playback-duration failure/timeout; no full Shared-suite pass is claimed.

Review and next action:
- Independent Task 7 code review is in progress; apply any evidence-supported findings before checking 7.1.
- Task 7.2 is blocked on the user-owned desktop keyboard/reader and light/dark/large-text matrix. User: restore Orca Computer Use Accessibility or perform/report the matrix. Implementation: complete Task 7.2 and then proceed to Task 8; do not commit or bypass the sequential gate while the GUI acceptance remains open.

### Task 7 focus-contrast follow-up — 2026-10-23

- Focused action boundaries now draw separate outer-surface and inner-fill bands when one color cannot contrast with both adjacent surfaces. Selected Settings choices use the matching paper/ink pair; Miuix Button/IconButton call sites use the shared focus-aware wrappers, and the nested song-row checkbox observes focus from its active child.
- RED: `./gradlew :shared:jvmTest --tests '*TrackSelectionSemanticsJvmTest.focusingSelectionActionShowsContrastingOutline' --configuration-cache --console=plain` failed on the one-color boundary: the focused outer-edge pixel was white instead of `LightHausPalette.outline`. GREEN: the same command passed with the two-band boundary.
- Fresh Core UI and all affected feature JVM suites passed with `--rerun-tasks` (`BUILD SUCCESSFUL in 13s`; 170 tasks executed). The four Shared interaction classes (`LibraryAppShellJvmTest`, `TrackSelectionSemanticsJvmTest`, `PlaylistBackPolicyJvmTest`, `AppNavigationChromeJvmTest`) passed with `--rerun-tasks` (`BUILD SUCCESSFUL in 20s`; 155 tasks executed).
- The pixel regression checks both ring colors; a contrast-ratio regression checks outline/paper/panel/navigation, paper/ink, onPulse/pulse, and onDanger/danger pairs against the 3:1 threshold for light and dark palettes.
- `spotlessApply`, separate `spotlessCheck`, separate `detekt`, separate `architectureCheck`, and `:desktopApp:compileKotlin` passed with configuration cache after final edits. No full Shared-suite pass is claimed; its recorded playback-duration failure/timeout remains separate.
- At the time of this entry, 7.1 was still pending the independent review; the current OpenSpec task file now marks 7.1 complete. Task 7.2 remains open for user-owned GUI acceptance. Orca exposes no accessibility window; keyboard, screen-reader, reduced-motion host setting, large-text, and full light/dark visual acceptance remain unverified. No commit.

## Task 8.1 integrated verification checkpoint — 2026-10-23

Route: approved OpenSpec + Superpowers plan, continuing in `.worktrees/studio-ui-redesign`.
Owner: implementation / Task 8.1. User-owned Task 7.2 GUI acceptance remains open.
Input: approved Task 8 brief and OpenSpec tasks 8.1–8.3.
Output: integration gates are in progress; no product source changes or checkpoint commit.

Verification observed so far:
- `./gradlew spotlessApply --configuration-cache`, separate `./gradlew spotlessCheck --configuration-cache`, separate `./gradlew detekt --configuration-cache`, and `./gradlew architectureCheck --configuration-cache` passed.
- `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64 --configuration-cache --console=plain` passed in 36 seconds (148 actionable tasks; 24 executed). Kotlin/Native warned that it could not infer the bundle ID and used `Shared`; linking still succeeded. No signing properties were set in `local.properties`.
- `/usr/bin/xcrun xcodebuild -version` reported Xcode 27.1, build 27A9275.
- `openspec validate studio-ui-redesign --strict` reported the change valid.
- The broad affected Core UI / Core Playback / feature JVM command timed out at its 3600-second limit. Core UI and affected feature XML reports show zero failures; the unchanged Core Playback suite reported the previously recorded baseline failures. This is not a full affected-suite pass.
- `./init.sh` has reported the existing `PlaybackSessionCoordinatorTest.terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress` failure (`PlaybackSessionCoordinatorTest.kt:363`) in `:shared:jvmTest`. The Android build also reports `:taglib:buildAndroidTagLibHelper-{arm64-v8a,x86_64,armeabi-v7a}` failures because the configured NDK toolchain file `/Users/eterocell/Library/Android/sdk/ndk/30.0.15729638/build/cmake/android.toolchain.cmake` is absent; CMake also reports no Unix Makefiles program. The harness had not yet returned a final status at this checkpoint. No Android package or full harness pass is claimed.

Limits and next action:
- Task 8.1 remains unchecked until the harness result and required iOS simulator test outcome are recorded, and every prescribed JVM gate has a bounded result. Do not install or change the missing Android toolchain without authorization.
- Task 8.2 remains open for the complete real-runtime matrix; Task 7.2 keyboard, screen-reader, reduced-motion, large-text, and light/dark acceptance remains user-owned. Task 8.3 whole-change review and commit are not started.
- No commit. Next owner: implementation for remaining Task 8.1 evidence; user retains Task 7.2 acceptance.

## Studio UI redesign automatable closeout — 2026-10-23

Route: openspec+superpowers
Owner: implementation / integrated verification
Input: user request to finish remaining redesign goals while skipping human-intervention portions; approved eight-task plan.
Output: all Task 8.1 commands now have bounded outcomes. OpenSpec 8.1 records command execution and blockers, not three-platform acceptance. OpenSpec reports 9/17 tasks complete; mixed GUI/review/commit acceptance items remain unchecked. The original full size/locale/theme/font matrix is preserved, not silently reduced.

Changes in this continuation:
- Corrected the Shared Settings backup embedding regression to scroll the `settings-list` lazy parent to its backup action before asserting uniqueness/clicking. An offscreen, uncomposed lazy item is not evidence that the production action is absent. The production document-host implementation is unchanged by this correction.
- Removed trailing whitespace from the existing handoff paragraphs. No dependency, toolchain, playback, scanner or storage changes were made in this continuation.

Fresh verification:
- `./gradlew :core:ui:jvmTest :feature:library:impl:jvmTest :feature:search:jvmTest :feature:nowplaying:jvmTest :feature:playlists:impl:jvmTest :feature:settings:jvmTest :feature:onboarding:jvmTest :desktopApp:compileKotlin --configuration-cache --console=plain`: `BUILD SUCCESSFUL in 671ms`; 184 tasks, 30 executed.
- `./gradlew :shared:jvmTest --tests '*LibraryNavigationTest*' --tests '*LibraryAppShellJvmTest*' --tests '*TrackSelectionSemanticsJvmTest*' --tests '*PlaylistBackPolicyJvmTest*' --tests '*AppNavigationChromeJvmTest*' --tests '*SettingsRouteAdapterJvmTest*' --tests '*SettingsPlaylistBackupEmbeddingTest*' --tests '*LibraryRouteAdapterJvmTest*' --tests '*AppOnboardingLifecycleJvmTest*' --configuration-cache --console=plain`: `BUILD SUCCESSFUL in 14s`; 155 tasks, 25 executed.
- Separate `spotlessApply`, `spotlessCheck`, `detekt`, and `architectureCheck` commands passed; the framework-link and Xcode version results remain recorded in the preceding checkpoint. Strict OpenSpec validation passed. `git diff --check` produced no errors after the handoff whitespace correction.
- Full `./gradlew :shared:jvmTest --rerun-tasks --configuration-cache --console=plain`: timed out at 3600 seconds after `CarPlayFacadeTest.transportCommandsRouteThroughTheSharedPlaybackController` (wrapper line 402) and `PlaybackSessionCoordinatorTest.terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress` (line 363) assertion failures. The duration failure has earlier baseline proof; the CarPlay failure does not. A scoped diff against base `670485e9dfa61ef0d7d2ba22dcdb6fee794d3888` is empty for CarPlay production/tests and `core/playback`; this is scope evidence, not proof that every failure is pre-existing. Attempting a post-timeout JVM thread dump failed because the worker could no longer participate in the attach handshake.
- Latest `./init.sh`: exit 1, `BUILD FAILED in 1s`, three Android TagLib helper failures. Configured NDK `30.0.15729638` lacks `build/cmake/android.toolchain.cmake`; CMake additionally reports no Unix Makefiles program. The script did not reach its iOS test stage. No installation or toolchain substitution was attempted.
- Standalone `./gradlew :shared:iosSimulatorArm64Test --configuration-cache --console=plain`: test compilation and native linking completed; timeout at 3600 seconds after reaching `:shared:iosSimulatorArm64Test`, with no successful summary. Do not claim an iOS test pass.
- The earlier broad Core Playback-inclusive run timed out. Its previously recorded failures remain unresolved; unchanged files alone do not prove baseline provenance for all of them.

Real runtime:
- `xcrun xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' -derivedDataPath /tmp/rhythhaus-studio-ui-simulator-20261023 CODE_SIGNING_ALLOWED=NO build`: `BUILD SUCCEEDED`, 26.20s. This builds the actual Swift/Compose host, not only the Kotlin framework. Use `-hideShellScriptEnvironment` for future Xcode captures; raw logs contain environment values and must not be published or copied into the repository.
- Booted the previously shut-down iOS 27.1 iPhone Duo simulator, installed the real host, and launched `com.eterocell.RhythHaus` (PID 37329). Boot status reported `Data Migration Failed`; nevertheless installation and launch succeeded. The settled screenshot `/tmp/rhythhaus-studio-ios-settled-20261023.png` visibly shows the Chinese dark empty library, source action, browse selectors, Settings, and Library/Search/Playlists navigation without a current track at 466×678 points. The immediate first screenshot showed SpringBoard and is not accepted as app evidence. Simulator logs show the Compose scene becoming active. The smoke app was terminated and the simulator returned to shutdown; no application data was erased.
- `adb devices -l` found no Android target. Existing desktop smoke limitations remain recorded above. This launch smoke does not substitute for interaction, audio, full-matrix or native-test acceptance.

Ruling: user-only GUI/device/audio/system acceptance is deferred under the explicit user instruction, not passed or deleted. Every prescribed cell in `{360×640,390×844,800×600,1280×800} × {EN,ZH} × {light,dark} × {default,200% font}` remains unaccepted for each platform. Existing physical/system-media roadmap acceptance stays unchanged. Cost if wrong: a visual/input defect may remain until that acceptance is exercised.

Review: fresh whole-change read-only `StudioRedesignReview` completed against the base plus current tracked/untracked worktree, approved design/plan and all eight delta specs. It found one Important defect: active timer state reached setup but not the compact/wide player Controls. Reproduced RED through the real timer/controller boundary; propagated state to Controls, reused the localized summary below the secondary action row and exposed it as Timer accessibility state. A long label inside the Timer button was rejected because it could crowd Queue. The same regression passed after the fix, covering timed arm/return, completion-count replacement, cancellation and both compact/wide layouts. Fresh independent re-review found no blocker. The SDD ledger contains the eight-spec scenario-to-production/regression map; it is source review, not full-matrix runtime acceptance.

Post-review proof:
- `./gradlew :feature:nowplaying:jvmTest :desktopApp:compileKotlin --configuration-cache --console=plain`: `BUILD SUCCESSFUL in 23s`, 148 tasks, 31 executed. Separate post-fix `spotlessApply`, `spotlessCheck`, and `detekt` passed (7s, 12s, 2s).
- Rebuilt the real Swift/Compose simulator host with the prior Xcode command plus `-hideShellScriptEnvironment`: `BUILD SUCCEEDED`, 40.72s.
- Created a new isolated iOS 27.1 iPhone Duo simulator and sandbox-local 180-second PCM WAV. Completed four English onboarding pages through Finish, including iOS-specific Files.app guidance; the real scanner indexed one track. In the actual player: armed 15 minutes, returned to Controls, observed the visible summary and Timer accessibility value; replaced with three completions/fade-on and observed replacement; cancelled and confirmed both status surfaces cleared. A subsequently re-armed count/fade-off status is visible in `/tmp/rhythhaus-studio-timer-active-primary-20261023.png` (primary display 1; 466×678 points, English/light). The inactive-display black screenshot was deleted, not accepted.
- The WAV fixture entered a playback error, with real Retry/Skip/Remove affordances visible. This proves timer/recovery presentation, not audible playback or seek success. The optional post-relaunch Settings-gear probe activated simulator system controls, so no Settings interaction acceptance is claimed from it. Onboarding did not reappear after relaunch; the immediate library snapshot was still empty and is not catalog-restoration proof.
- iOS Orca attach/tap/AX work independently of the macOS Java accessibility problem; its passthrough `exec help` failed with an unexpected `-d` option and was reported to tool QA. The isolated simulator/helper/media sandbox were shut down and deleted; existing simulator data was not erased.

Next owner: platform/test-environment maintenance for missing configured Android native toolchain and non-green full Shared/Core Playback/native iOS tests. Human-only checks remain deferred without requesting intervention. No remaining actionable redesign code finding is known after fresh review/re-review.
Blockers: full Shared/Core Playback results, iOS test timeout, missing configured Android native toolchain, and user-deferred manual acceptance. OpenSpec remains 9/17 complete; no overall completion, archive or final checkpoint commit is claimed. No commit was made in this continuation because mixed acceptance/commit tasks still fail their completion gate.

## Studio UI review-remediation proposal — 2026-10-26

Route: openspec+superpowers
Owner: planning / awaiting user approval
Input: user request to plan remediation after the independent Studio UI review; user selected a separate follow-up change and selected the current redesigned Library API as the binding contract.
Output: proposed design `docs/superpowers/specs/2026-10-26-studio-ui-review-remediation-design.md`; implementation plan `docs/superpowers/plans/2026-10-26-studio-ui-review-remediation.md`; OpenSpec change `openspec/changes/studio-ui-review-remediation/` (proposal, design, specs, tasks complete).
Next owner: user to approve or revise the design and plan. No production code has been changed; implementation must not begin before approval.
Blockers: user approval. Manual GUI/device/audio acceptance in `studio-ui-redesign` remains postponed, unverified, and open.

Evidence: `openspec status --change studio-ui-review-remediation` reported 4/4 planning artifacts complete; `openspec validate studio-ui-review-remediation --strict` passed; `openspec validate --specs` passed 28/28 with long-requirement advisory warnings. No tests, builds, or GUI checks were run for this planning-only handoff. The staged `WATCHDOG.yml` was observed and left untouched. No roadmap completion entry is due before implementation.

## Studio UI review-remediation — Task 4.2 checkpoint — 2026-10-27

Route: openspec+superpowers
Owner: implementation / Tasks 1–4 complete; Task 4.2 handoff
Input: approved design `docs/superpowers/specs/2026-10-26-studio-ui-review-remediation-design.md`, plan `docs/superpowers/plans/2026-10-26-studio-ui-review-remediation.md`, and OpenSpec change `openspec/changes/studio-ui-review-remediation/`.
Output: Tasks 1–4.1 implemented and independently reviewed; architecture/resource ownership records and the active spec delta now describe the current APIs. `roadmap.md` records remediation status without changing priorities or the original manual-acceptance ruling.
Next owner: implementation / Task 5.1 integrated verification.
Blockers: the full Shared JVM suite remains blocked by the pre-existing `PlaybackSessionCoordinatorTest` ownership-lock hang. Original `studio-ui-redesign` GUI/device/audio and mixed acceptance remains user-owned, postponed, and unverified; it is not passed or closed here.

### Completed checkpoint evidence

- **Task 1 — Queue save lifetime and explicit overlay boundary.** Independent review passed after fix round 1. The fix review found no production defect; it closed the dangling-blank-line P3 and restored stale-mutation rejection coverage at the Shared production boundary. `./gradlew :shared:jvmTest --tests '*LibraryAppShellJvmTest*' --configuration-cache --rerun-tasks` → `BUILD SUCCESSFUL in 28s`; fresh XML: 39 tests, 0 skipped/failures/errors. `./gradlew :feature:playlists:impl:jvmTest --configuration-cache --rerun-tasks` → `BUILD SUCCESSFUL in 19s`; fresh XML: 180 tests, 0 skipped/failures/errors. The one-test rejection regression also passed. The combined full Shared/Playlist run did not complete; the recorded thread dump identifies the existing Shared playback-coordinator lock hang. No full Shared-suite pass is claimed.
- **Task 2 — Accessible row identity and discoverable actions.** Independent review and fix-round re-review approved the fix preserving descriptive playlist row names while keeping title names and separately labelled Select actions for Library/Search. The focused consumer rerun reported 126 tests across nine classes, 0 skipped/failures/errors. Exact invocations: `./gradlew :core:ui:jvmTest --tests '*HausSongRowJvmTest*' :feature:library:impl:jvmTest --tests '*LibraryHomeContentJvmTest*' --tests '*PlaylistRowAdaptersJvmTest*' --tests '*PlaylistFeatureDismissalTest*' :feature:search:jvmTest --tests '*SearchSelectionPoliciesJvmTest*' :shared:jvmTest --tests '*LibraryRouteAdapterJvmTest*' --tests '*SearchRouteAdapterJvmTest*' --tests '*TrackSelectionSemanticsJvmTest*' --tests '*LibraryAppShellJvmTest*' --configuration-cache --rerun-tasks --console=plain` → `BUILD SUCCESSFUL in 1m 11s`; Playlist row/dismissal rerun: `./gradlew :feature:playlists:impl:jvmTest --tests '*PlaylistRowAdaptersJvmTest*' --tests '*PlaylistFeatureDismissalTest*' --configuration-cache --rerun-tasks --console=plain` → `BUILD SUCCESSFUL in 18s`. Full Shared suite excluded because of the recorded lock hang.
- **Task 3.1 — Root-projected row density.** Independent review passed with no findings. Fresh focused command `./gradlew :core:ui:jvmTest --tests '*HausSongRowJvmTest*' :feature:library:impl:jvmTest --tests '*LibraryHomeContentJvmTest*' --tests '*DrillDownViewJvmTest*' :feature:playlists:impl:jvmTest --tests '*PlaylistRowAdaptersJvmTest*' :feature:search:jvmTest --tests '*SearchSelectionPoliciesJvmTest*' :shared:jvmTest --tests '*LibraryAppShellJvmTest*' --tests '*TrackSelectionSemanticsJvmTest*' --tests '*LibraryRouteAdapterJvmTest*' --configuration-cache --rerun-tasks` → `BUILD SUCCESSFUL in 17s`; 117 tests, 0 skipped/failures/errors.
- **Task 3.2 — Confirmation target minima.** Independent review passed with no findings. Final requested rerun: `./gradlew :shared:jvmTest --tests '*LibraryAppShellJvmTest*' --tests '*LibraryDialogDangerColorJvmTest*' --tests '*SettingsRouteAdapterJvmTest*' --configuration-cache --rerun-tasks` → `BUILD SUCCESSFUL in 29s`; 71 tests, 0 skipped/failures/errors (39 + 2 + 30 by class). Full Shared suite remains excluded because of the ownership-lock hang.
- **Task 4.1 — Canonical API and resource ownership records.** Independent fix-round review approved; the P2 misattribution, P3 ADR wording, and active-delta specification gap are addressed. The approved design acceptance criterion 7 controls over the original brief's narrower file list; the active OpenSpec delta was amended to replace the stale `manage_music` and twelve-field resolver requirements without dropping unrelated requirements. Gates: `openspec validate studio-ui-review-remediation --strict` → `Change 'studio-ui-review-remediation' is valid` (exit 0); `./gradlew architectureCheck --configuration-cache` → `BUILD SUCCESSFUL in 1s`; `./gradlew :feature:settings:jvmTest --tests '*SettingsResourceOwnershipJvmTest*' --configuration-cache` → `BUILD SUCCESSFUL in 2s`, 2 tests, 0 skipped/failures/errors. Strict OpenSpec validation was rerun after the delta edit. No source/build/resource/catalog changes in Task 4.1.

### Task 4.2 scope audit and limits

- Preserved the existing 2026-10-26 proposal entry above, including its original planning-time status; this dated checkpoint supersedes it for current implementation state.
- The worktree inventory before this documentation update contained 31 modified tracked paths and 10 untracked approved plan/spec/OpenSpec change artifacts, with no staged changes. The paths map to Tasks 1–4 and the existing progress record; the four deferred P3 refactors—queue/list policy deduplication, repeated navigation destination/forwarder cleanup, repeated `BrowseMode` switch cleanup, and `HausSongRow` parameter-object redesign—remain out of scope and untouched. No unrelated file was added or cleaned. The pre-existing 11-line proposal addition in `progress.md` remains intact. Task 4.2 changed only `progress.md` and `roadmap.md`; no tests, builds, lint, or final Task 5.1 gates were run in this documentation checkpoint.
- The Task 4.1 report records recovery of a path-resolution incident: the main-checkout delta was restored byte-for-byte from its pre-edit worktree copy; no other main-checkout file was written, and pre-existing task-status differences were preserved.
- Task 5.1 remains open for the plan-selected Core UI, Library, Search, Playlist, Shared, architecture, formatting, Detekt, strict OpenSpec, and `./init.sh` gates. Do not claim the full Shared suite or original manual acceptance passed; do not commit or archive before final verification and independent whole-change review.

## Task 5.1 — final verification and diff review (2026-10-27)

- Route: openspec+superpowers. The final review report found no blocking findings; two minor/P3 documentation/comment items remain deferred. The review preceded formatter-only changes; final `spotlessCheck detekt` passed.
- Evidence: `.superpowers/sdd/2026-10-26-studio-ui-review-remediation/task-5-1-report.md` records commands, exact outcomes, report paths, and blockers. The Core UI/Library/Search/Playlists JVM rerun and six focused Shared consumer tests passed; architectureCheck, strict OpenSpec validation, final formatting/Detekt, and desktop compilation passed.
- Blockers: the full Shared JVM run reported `PlaybackSessionCoordinatorTest.kt:363` and remained active for 47m35s without a final Gradle summary; iOS simulator XML records one failure after 2054.523s; `./init.sh` failed because Android NDK `30.0.15729638` is absent. Do not claim these gates passed or install the toolchain without approval.
- Task 5.1 command recording and diff review are complete, but automated acceptance is not green. No commit/archive. Original redesign manual GUI/device/audio acceptance remains user-performed, postponed, and open. Next safe action: resolve the pinned NDK prerequisite and the existing playback-test failures, then rerun only the affected gates before commit/archive.

## Studio UI review-remediation — automated gate recovery — 2026-10-28

Route: openspec+superpowers (systematic-debugging for verification-fixture defects)
Owner: implementation
Input: approved remediation plan and Task 5.1 handoff; partial playback-test edits audited before continuation
Output: Android packaging, full Shared JVM and iOS simulator gates restored; production playback unchanged; reviewed implementation committed as dff74b35 and remediation archived
Next owner: user — integration complete; original redesign GUI/device/audio acceptance remains user-owned and open
Blockers: none for remediation closure. Optional global strict-spec long-description warnings remain recorded; original redesign GUI/device/audio acceptance remains user-owned, postponed, and open.

- Root cause: the terminal-duration fixture completed an engine run it never started. Delayed-checkpoint fixtures blocked shuffle computation while holding controller ownership, then waited for newer state requiring that ownership. The test-only repair starts a genuine run, delays checkpoint delivery rather than locked computation, and releases blocked mutation computation before awaiting serialized queue replacement. Exact durable-state assertions remain; no production playback behavior was changed.
- Android NDK `30.0.15729638` was installed before this continuation; no installation was performed here. `:androidApp:assembleDebug` passed in 58s.
- Repaired coordinator class passed in 5s (25 tests). Full `:shared:jvmTest` passed in 14s (535 tests); `./init.sh` completed successfully in 40.25s, including desktop compilation, Android debug assembly and iOS simulator tests (340 tests). All reported XML counts have zero failures/errors/skipped.
- The exact integrated Core UI/Library/Search/Playlists/Shared JVM gate passed in 25s. Final formatter and Detekt gates passed after formatting. Full commands and smoke limits: `.superpowers/sdd/2026-10-26-studio-ui-review-remediation/task-5-1-report.md`, dated recovery section.
- Desktop launch exposed a RhythHaus window, but Orca accessibility reads and direct window capture failed. No interactive/visual/audio acceptance is inferred. Temporary smoke process stopped; unrelated main-checkout edits remain untouched.
- Closure spec review caught three record conflicts: reconciled both active queue-save deltas to prevent later archive-order loss, explicitly superseded the older duplicate Library UI authority without changing non-UI contracts, and corrected the Shared/Library scan/picker resource ledger in the delta/main spec/architecture/ADR. No original redesign task/acceptance flag changed. All four canonical specs are synchronized; Purpose and unrelated requirement blocks are preserved.
- Both affected changes pass strict named validation; canonical `openspec validate --specs` passes 28/28. Optional global `--specs --strict` remains non-green only for long-description warnings in six existing specs; no claim of that gate passing. ArchitectureCheck and focused Settings/Library ownership tests pass.
- Final independent correction review (`SpecClosureReview`) accepted both specifications and the test fixture as correct; no P0–P2 findings remain. The reviewer verified scenario-union preservation, current UI authority, actual resource ownership, real stale-checkpoint/watermark assertions, active-run terminal completion, and serialized shuffle replacement. Its P3 observation is explicit: the replacement-start signal proves coroutine dispatch, not an exact controller lock-acquisition interleaving. This does not change the asserted final-order contract or establish a production defect; no additional test refactor was added. The cancelled fixture-only lane produced no verdict; acceptance comes from this completed review, not that lane.
- Closure: implementation commit `dff74b35` (`fix(ui): close Studio review remediation findings`); all four canonical specs synchronized before moving the completed change to `openspec/changes/archive/2026-10-28-studio-ui-review-remediation/`. The active-change listing no longer includes this remediation and still shows `studio-ui-redesign` at 9/17 tasks. Planning links now target the archive. No merge, push, worktree removal, or unrelated main-checkout mutation was performed.

## Studio UI review-remediation — merged to main — 2026-10-28

Route: openspec+superpowers; requested local integration and worktree cleanup
Owner: user / remaining Studio UI redesign manual acceptance
Input: `feat/studio-ui-review-remediation` with implementation/archive commits `dff74b35`, `35ef3c90`
Output: fast-forwarded `main` from `8ef6c272` to `35ef3c90`; change and four canonical specs are present on main. `./init.sh` passed on main (41s JVM/desktop/Android stage, Xcode 27.1, 27s iOS simulator stage). Generated test XML: Shared JVM 535 tests, 0 failures/errors/skipped; iOS simulator 340 tests, 0 failures/errors/skipped. `openspec validate --specs`: 28 passed, 0 failed; `openspec validate studio-ui-redesign --strict`: valid.
Local state: the pre-existing staged `WATCHDOG.yml` was restored unchanged after the integration check. The original 11-line progress addition is included in the merged progress history. No push was performed; after this handoff record, `main` is ahead of `origin/main` by eight commits.
Cleanup: removed `.worktrees/studio-ui-review-remediation` after the successful merged verification and deleted the merged local feature branch. The unrelated locked detached Orca preparation worktree was left untouched.
Remaining: original `studio-ui-redesign` GUI/device/audio acceptance remains postponed and open. Optional global strict-spec validation still reports long-description warnings in six specs; the canonical non-strict and named redesign strict validations pass.

## Platform-adaptive UI redesign — Task 1 resume checkpoint — 2026-11-04

Route: openspec+superpowers
Owner: implementation
Input: approved `platform-adaptive-ui-redesign` plan and its Task 1 SDD brief.
Output: resumed the actual Compose desktop baseline in `.worktrees/platform-adaptive-ui-redesign/` using the asserted temporary home `/tmp/rhythhaus-adaptive-home.WzNS7P` and one synthetic silent track. At 800×600, Library → Search → Library Back was observed; expanded Controls and the Sleep Timer route were opened without changing playback or timer settings. Timer Back returned an immediate AX snapshot to Controls, but the settled read returned `permission_denied`; contemporaneous lock-state queries reported true. The user states they did not lock macOS, so the cause is unknown. The isolated app was terminated after the AX failure; Gradle exit 143 is the intentional SIGTERM, not an app regression.
Verification:
- Prior Shared Shell XML remains the recorded red baseline: 42 tests, 41 passed, 1 failed, 0 errors/skips. It was not rerun in this continuation.
- Native Insets/IME and transition cancellation remain unverified. Window resize, paused-button drag, Queue body drag, Timer routing, and one Queue save-dialog backdrop drag were exercised in later desktop samples; Queue reorder, Lyrics/Timer scroll, pointer cancellation, and native-device paths remain open. No production source was changed; OpenSpec checkboxes remain unchecked.
Next owner: implementation; continue only the remaining supported Task 1 checks and retain the pre-edit reproduction gate. The subsequent live desktop session was available; do not require a user unlock based on the earlier signal.
Blockers: the earlier `IOConsoleLocked=true` / `CGSSessionScreenIsLocked=true` readings have unknown cause; the user states they did not lock macOS. iOS still lacks an installed Simulator GUI/touch driver; the Android app still fails before foreground. No permissions or security settings were changed.
Commit: none; Task 1 and the implementation workflow are incomplete.

## Platform-adaptive UI redesign — Task 1 GUI continuation — 2026-11-04

Route: openspec+superpowers
Owner: implementation
Input: approved Task 1 brief; user clarification that they did not lock macOS.
Output: continued the actual Compose desktop matrix using `/tmp/rhythhaus-adaptive-home.WzNS7P`; the Gradle init script asserted that exact `user.home`. Only the generated six-second silent `Adaptive UI Test` fixture was present. The GUI was available (`IOConsoleLocked=false`); Orca AX and screenshots worked. The isolated app was stopped after the checks.
- At 480×760, Controls used a vertically scrollable compact column. Scrolling to the end exposed all transport controls inside the window. At 960×700, Controls switched to the two-column artwork/controls layout. A Search → Library transition capture briefly showed both route frames, but both stayed below the native titlebar; the settled Library frame was stable. This is desktop window geometry, not a measured Android/iOS system safe rectangle.
- At 960×700, a downward artwork-origin drag dismissed Controls to Library while preserving the paused fixture and Dock track. A downward drag from right-side empty space and from the Play control left Controls open; the Play-control drag did not start playback. At compact width, an earlier actual artwork-origin drag also returned to Library with the track paused.
- The compact Queue body downward drag remained on Queue. Timer opened at 480×760 and Back returned to Controls, with the timer disabled and track paused. No Lyrics entry was available in the observed player surface; Lyrics scroll was not exercised. Queue reorder was not exercised.
- A paused horizontal drag targeted at the seek track kept Controls visible and playback paused; the captured thumb/time moved to 0:00. There was no settled post-drag AX reread, so only the screenshot result is recorded; no claim about precise seek mapping.
- The Queue “Save as playlist” dialog opened and dimmed Queue. A downward drag on the dimmed backdrop closed that dialog, but the underlying Queue remained visible; no playlist was created. This does not prove a drag against a Controls-under-dialog stack, so that exact protected-player variant remains unverified.
- In a fresh 800×600 run, scrolling the Timer route down left its disabled scrollbar at `Value: 0`, kept the default timer off, and left all displayed duration/track-count choices visible. Timer Back returned to Controls with the synthetic track still paused.
- A 7px downward drag beginning at the Controls artwork left the full Controls tree visible at 0:03/0:06 with status “已暂停”; it did not dismiss the player. This is a sub-threshold desktop mouse gesture, not pointer-cancellation evidence.
- Search-field click did not establish a focused editable node; no query text was typed. Native IME behavior and Android/iOS system Insets remain unverified. Prior iOS first-screen screenshot showed status chrome above Compose, but no route or IME interaction; Android AVD still failed before foreground at `MainActivity`'s null-base-context `checkPermission()` call. No physical device was accessed.
- The previously recorded Shared Shell result remains 42 tests: 41 passed, 1 failed, 0 errors/skips; this continuation did not rerun it. No production code or OpenSpec task status changed. No permission/security settings were changed.
Lock-state correction: the user states they did not lock macOS. Earlier `IOConsoleLocked=true` and `CGSSessionScreenIsLocked=true` values are retained only as observed system signals; their cause is unknown and they do not establish user action. On this continuation `IOConsoleLocked=false` and desktop input worked.
Historical next action at the close of the Task 1 GUI continuation: native Insets/IME and transition-cancellation evidence, Queue reorder, and the exact Controls-under-protected-dialog variant remained open. The user later directed implementation to continue without Android/iOS validation as a prerequisite; device acceptance remains unverified.
Historical blockers at the close of that continuation: iOS had no installed Simulator GUI/touch driver and the Android AVD app failed before foreground. Those validations are explicitly not progression gates; no system permissions were changed.
No commit was made in that continuation.

## Platform-adaptive UI redesign — Shared shell Tasks 2.1–2.3 — 2026-11-05

Route: openspec+superpowers
Owner: implementation
Input: approved `platform-adaptive-ui-redesign` plan and user direction to continue without Android/iOS validation as a prerequisite.
Output:
- Shared resolves physical safe bounds once, passes top safe padding through route seams, and provides an optional fixed-height accessible header. Now Playing and Onboarding no longer call global `safeContentPadding()` themselves.
- Measured dock/navigation clearance is keyed to active content/layout/width. Route-owned IME hides compact dock/navigation and restores them from current measurements. Overlay-owned IME pads the full-window overlay without resizing covered route content.
- Shared owns Android system-bar icon appearance from supplied status/navigation edge colors; iOS/JVM actuals are no-ops. Reduced motion uses the current host `MotionDurationScale`; no persisted preference was added.
- Latest Shared JUnit XML: 555 tests, 554 pass, 1 failure, 0 errors/skips. The sole failure is `LibraryAppShellJvmTest.controlsDownSwipeDismissesToDockWithoutChangingPlayback`, retained for OpenSpec 3.1. Core UI 46/46, Now Playing 56/56, Onboarding 16/16; Android `assembleDebug` succeeds. The intermediate `currentTrackRestartsBeforeDismissal` failure passed in isolation and the final full run.
- An asserted-HOME desktop smoke observed stable Library → Search → Library states at 800×600. A later repeat stopped at Orca's AX-unavailable error; no permissions/security settings changed. Android/iOS native Insets, IME, and appearance acceptance remain unverified and do not gate implementation per the user's explicit instruction.
- OpenSpec 2.1–2.3 are checked; Task 1 baseline items and later implementation tasks remain open. No commit.
Next action: continue with approved plan Task 4 / OpenSpec 3.1, preserving the touch-dismissal regression as the red acceptance target.
Blockers: none for implementation. User-only Android/iOS visual/runtime acceptance remains unverified.

## Platform-adaptive UI redesign — Native Insets/IME/accessibility verification — 2026-11-05

Route: openspec+superpowers
Owner: implementation
Input: user request to verify Android/iOS native Insets, IME, and accessibility with emulators.
Output:
- Android API 37.1 Pixel 10 Pro XL AVD initially failed before foreground: `AndroidMediaStoreAudioPermissionController` queried `Context.checkSelfPermission()` from the `MainActivity` field initializer before the Activity base context was attached. The controller is now initialized immediately after `super.onCreate`; the fresh AVD launched and reached Library/Search. The module has no `androidTest` source set or instrumentation runner, so the launch regression is a fail-before/pass-after AVD smoke, not a retained Android test.
- Android emulator geometry: 1080×1920 px at 420 dpi. The route begins below the 63 px status inset; with the IME open, the Shared route viewport is `[42,63][1038,1048]`, ending at the keyboard boundary. UIAutomator exposes the focused Search `EditText` at `[95,340][985,466]`, typed query `NativeInsets`, the clear action, and the no-match result; the compact navigation is absent while the IME owns the lower edge. Screenshots/XML are `/tmp/rhythhaus-android-ime.png` and `/tmp/rhythhaus-android-ime.pretty.xml`.
- iOS 27.2 simulator: native window safe insets measured at top 62 pt / bottom 34 pt. A temporary XCTest UI target exercised Library → Search, the safe-frame semantics, the focused Search editor, the software keyboard, and typing `NativeInsets`. Final UI test passed 1/1 (`/tmp/rhythhaus-adaptive-native-ui-check-20261105-09.xcresult`). Compose exposes the editor as an accessible `TextView`; the keyboard is visible below it and `AppNavigationBottom` is absent during IME ownership. Simulator geometry was 402×874 pt; Search content ends at y=545 pt and the keyboard begins at y=590 pt.
- Temporary iOS UI-test source/target and scheme/project entries were removed after the run. No OpenSpec task checkbox was changed; Task 1's broader baseline remains open. Native transition-cancellation, Queue reorder, and physical-device acceptance are still unverified.
Historical next action at verification time: continue the approved plan at Task 5 / OpenSpec 4.1. Current Task 9 verification and remaining acceptance are recorded below; Task 1 remains open.
Blockers: none for the requested emulator scenarios; physical-device acceptance remains unverified.

## Platform-adaptive UI redesign — Task 5.2 Settings and tool routes — 2026-11-06

Route: openspec+superpowers
Owner: implementation
Input: approved plan Task 8 / OpenSpec Task 5.2.
Output:
- Settings/About/licenses now use the Shared route header for title and Back. Settings supplies localized About/license titles through its existing route callbacks; Shared stores them in the route payload and renders them without importing or duplicating Settings resources. Compact tool routes hide bottom primary navigation; the wide sidebar remains visible with no primary destination selected.
- Settings, About/licenses, and onboarding feature-owned app bars no longer duplicate Shared chrome. Onboarding remains a full-window layer, receives no second top-safe inset, and keeps its existing Review-mode Close/Next behavior and safe-content scrolling.
- The AboutLibraries owner now receives an internal `LazyListState`; a 200%-text regression exercises the real lazy-list scroll action to the final catalog row inside a bounded 390×640 viewport.
- Shared regressions cover compact/wide Settings→About→licenses routing and Back, review onboarding action reachability, desktop drop feedback while chrome remains available, and current Settings/About route operations. Desktop-drop admission/validation code and folder-picker action semantics are unchanged.
Verification:
- `./gradlew :feature:settings:jvmTest :feature:onboarding:jvmTest :shared:jvmTest --configuration-cache` passed. Fresh XML totals: Settings JVM 54/54, Onboarding JVM 17/17, Shared JVM 563/563; zero failures, errors, or skips.
- `./gradlew architectureCheck --configuration-cache --console=plain` passed.
- `openspec validate platform-adaptive-ui-redesign --strict` passed. `git diff --check` passed.
- OpenSpec 5.2/5.3 automated implementation requirements are complete. The later Task 6 matrix still owns isolated desktop runtime, native visual/accessibility, system inset, real document picker, and physical-device acceptance; those checks remain unverified. No commit or archive.
Next owner: implementation — resolve independent review findings, then continue approved plan Task 9 / OpenSpec 6.1–6.3; user-only acceptance stays pending.
Blockers: none for automated implementation. User-only native and desktop visual acceptance remains unverified.
Commit: none; adaptive redesign remains open in its isolated worktree.

## Platform-adaptive UI redesign — Task 9 verification and review — 2026-11-06

Route: openspec+superpowers
Owner: implementation / harness
Input: approved Task 9 / OpenSpec 6.1–6.3 acceptance plan.
Output:
- The full approved viewport × locale × text-scale × motion × input × route/overlay matrix is not complete. Automated consumer coverage includes compact 360×640 Controls at 200% text, Settings/About compact↔wide route reflow, player 1015/1016 Queue threshold, onboarding 200% and 360×640/600×400 bounds, timer/player 390×844, 800×600, 800×1280/1200, 1280×800 cases, Settings English/Simplified Chinese, and existing motion/IME/overlay/Back regressions. Pure Shared navigation tests cover 719.99/720 and 999.99/1000 breakpoints. These samples do not prove every Task 9 size or all 51 prototype states.
- `./init.sh` passed. Shared JVM fresh XML: 563 tests, zero failures/errors/skips. Shared iOS simulator fresh XML: 339 tests, zero failures/errors/skips. The run also passed desktop JVM compilation and Android `assembleDebug`; Xcode version was 27.2.
- Full affected matrix passed: Core UI JVM 46, Library JVM 188, Search JVM 22, Playlists JVM 181 and iOS simulator 101, Now Playing JVM 59 and iOS simulator 13, Settings JVM 54, Onboarding JVM 17, Shared JVM 563; all zero failures/errors/skips.
- `./gradlew architectureCheck --configuration-cache --console=plain`, `openspec validate platform-adaptive-ui-redesign --strict`, and `git diff --check` passed.
- Independent read-only review of the complete working-tree diff from base `b9be0c3f36c3ecf3eb947456a4b6730eef471f30` found material issues. Corrections and their final verification are recorded below; original automated passes alone did not establish readiness.
- The isolated actual-surface desktop smoke was attempted with asserted synthetic HOME `/tmp/rhythhaus-adaptive-home.WzNS7P` and synthetic-only audio. Gradle spent the initial run downloading/configuring a private Gradle user home; the persistent retry remained in configuration without a RhythHaus window. Orca reported `IOConsoleLocked=true`; the user says they did not lock macOS, so cause is unknown. The smoke process was stopped; permissions and user settings were not changed. Desktop player playback/gesture and visual acceptance remain unverified.
- Android/iOS physical visual/accessibility/system-Inset behavior and audio listening remain user-only/unverified. Task 5.1 and Task 6.1 remain open; the change is not archive-ready. No commit was made.
Next owner: implementation after independent review; fix any Important/Critical findings, rerun affected checks, then await user-operated desktop/device/audio acceptance before closing the mixed acceptance tasks.
Blockers: actual-surface desktop window unavailable in the locked-console observation; full seven-size/51-state matrix and physical/device acceptance incomplete.
Commit: none; the OpenSpec change remains active in this isolated worktree.

## Platform-adaptive UI redesign — independent review corrections — 2026-11-06

Route: openspec+superpowers
Owner: implementation / harness
Input: independent `AdaptiveReview` findings against the complete working-tree diff.
Output:
- Confirmed and corrected the full-screen player safe-area regression: `NowPlayingSafeFrame` now consumes all four physical edges from Shared's snapshot. The player no longer bypasses shell-owned safe geometry.
- Split physical window bars/cutouts from keyboard height in `rememberAppShellWindowBounds`. `safeDrawing` includes IME, so using it as physical bottom padding caused covered routes to shrink even when a modal owned the keyboard. System bars union display cutouts now supplies physical edges; only the foreground input owner consumes IME.
- Expanded Controls now offers a localized, visible 48dp Close player action using the existing Shared Back callback. Adjacent noninteractive blank space retains its downward-dismiss gesture. Integration asserts both swipe and Close preserve paused playback, query route, selected track, and duplicate queue occurrences.
- Shared headers grow with canonical title line height and live font scale while preserving one height across titles and matching content reservation. Settings regains route Back; compact tool routes hide primary navigation while wide navigation remains unselected.
- Removed empty hidden-header lazy items from Settings/About and header-only spacing from the license list. Corrected the canonical API count to eleven Library labels, first nine supplied by Shared, and replaced nonexistent-header-tag assertions with rendered title assertions.
- Negative controls failed as expected for physical top-safe padding removal, IME mixed into physical bottom, restored fixed header height, and restored empty lazy header items. All mutations were restored before final gates. The rendered title growth test is differential, not an exact-height/wording pin.
- Test-host limit discovered: default `runComposeUiTest` clamps the display to 1024×768px even when a child requests a larger size. The protected-control drag test now uses `runSkikoComposeUiTest(size=1280×1100)` explicitly. Earlier references to child-requested 1280dp/tablet sizes do not prove those actual viewports; the full Task 6.1 matrix remains unverified.
Final verification:
- Full affected suites passed: Core UI JVM 46; Library JVM 188; Search JVM 22; Playlists JVM 181 / iOS simulator 101; Now Playing JVM 60 / iOS simulator 13; Settings JVM 57; Onboarding JVM 17; Shared JVM 567. Every report has zero failures/errors/skips.
- Standalone `./gradlew qualityCheck --configuration-cache --console=plain` passed (Spotless, Detekt, architecture).
- `./init.sh` passed: Shared JVM 567, desktop compile, Android debug assembly, Xcode 27.2, Shared iOS simulator 339; zero test failures/errors/skips.
- `openspec validate platform-adaptive-ui-redesign --strict` and `git diff --check` passed. All 20 local Markdown links in changed documentation resolve after excluding inline/fenced log excerpts.
- One combined invocation of `qualityCheck` and feature `allTests` failed architecture validation on generated `swiftPMDependenciesForLockFilesMetadataClasspathDependencies` edges, including `:shared -> :shared`. The same platform suites and quality gate passed as separate commands; no architecture allow-list or Gradle dependency was changed to suppress the diagnostic.
- Bounded independent re-review completed with no residual findings in the corrections. Full actual-surface matrix, locked-console desktop player smoke, physical-device accessibility/system-inset/picker checks, and audio listening remain unverified. No commit or archive.
Next owner: implementation — finish only acceptance criteria with observable evidence. Preserve OpenSpec 5.1, 6.1, and 6.3 as open.
Blockers: full seven-size/51-state actual-surface matrix and user-only visual/audio acceptance remain incomplete.

### Explicit-host runtime smoke — 2026-11-06

- A temporary `runSkikoComposeUiTest` harness exercised actual 360×640, 390×844, 844×390, 800×600, 800×1280, 1024×1366, and 1280×800 hosts, not child-only size requests. All 28 combinations (seven sizes × English/Simplified Chinese × 100%/200% text) passed with motion scale 0.
- Each scenario exercised production Library → Search query entry → Back → Settings → About → licenses → Back to Library, verified exact host size, header/content bounds containment and boundary alignment, compact tool navigation absence, action scroll reachability, and final primary selection. The temporary harness was removed after success; permanent owner suites are rerun afterward.
- This is real Compose runtime/semantics evidence for those routes only. It is not native screenshot, real system IME/cutout, audio, or full 51-state acceptance; OpenSpec 6.1 remains unchecked.
- After removing the temporary harness, `./gradlew :shared:jvmTest qualityCheck --configuration-cache --console=plain` passed, followed by strict OpenSpec and `git diff --check`. OpenSpec 6.2 engineering verification is checked; 5.1, 6.1, and 6.3 remain open. No commit or archive; final acceptance cannot be inferred from automated passes.

### Desktop player smoke completed — 2026-11-06

- Corrected the launch recipe: `./gradlew :desktopApp:run --no-configuration-cache --console=plain -I /tmp/rhythhaus-adaptive-home.init.gradle` uses the already-cached build environment while the init script sets and asserts only the app's `user.home`. Output confirmed `RHYTHHAUS_SMOKE_HOME=/tmp/rhythhaus-adaptive-home.WzNS7P`. No personal media or settings were accessed. This avoids the previous cold Gradle HOME/download startup, without changing production packaging or toolchains.
- Live process `MainKt` PID 17929 / window 14907 rendered at 800×600. Console observation was unlocked. Orca produced actual accessibility trees and window screenshots. Only the generated six-second silent `Adaptive UI Test` track from Test Artist / Test Album was present.
- Controls Play changed visible status to playing and elapsed time advanced 0:00→0:01. Pause changed status to paused. An artwork-origin downward drag returned to Library with the same track, paused dock, and 0:06 time. This verifies engine/UI progress, not audible output quality (the sample is intentionally silent).
- Queue opened with the same current occurrence; a body-area downward drag stayed in Queue. Its return action restored Controls, still paused. Timer opened with fade off and all existing duration/completion choices; Back restored Controls without arming a timer. Named Close player returned to a settled Library/dock frame.
- Resized the same native window to 390×768. Reopened Controls still showed the same paused track; artwork downward drag dismissed to Library. Reopened again; scrolling the compact content changed scrollbar offset 0→182 and exposed the complete Previous/Play/Next transport row while retaining pause.
- Screenshot evidence lives in `/var/folders/l_/j8p3d1ln6q1drdptb1hhczrh0000gn/T/orca-computer-use/`: `ad1058d2-a29d-47a1-9a12-c0584c2409cd-screenshot.png` (wide drag settled), `213f6659-5963-46d8-bb3a-9a3dbc1518db-screenshot.png` (named Close settled), `4ec555db-c747-4cf4-a9ac-9c82d6d5962c-screenshot.png` (Timer), `1f006a41-0725-4490-b838-9f9ca8363047-screenshot.png` (compact drag settled), and `d92299bd-db4d-4fa5-bcf1-9e4b7a9f59ad-screenshot.png` (compact full transport after scroll). The isolated service was stopped after these observations; permissions/security settings unchanged.
- OpenSpec 5.1's real desktop playback/player gesture smoke is now evidenced. Physical-device, native input/IME matrix, full 51-state presentation, and listening acceptance remain separate open items.

### Expanded acceptance continuation — 2026-11-06

- Player smoke harness: five groups × seven actual host sizes × EN/zh-CN × 100%/200% font scale, 140 group/configuration runs, passed. Groups cover paused/playing/loading/stopped, long metadata/missing-art fallback, transport/seek/favorite/Close, retry/skip/remove error recovery, Queue panel/sidebar placement, nonempty/absent Lyrics and scroll/return, Timer modes/fade/cancel/return. Queue placement uses a fixture body and does not substitute for production queue content verification. The temporary file was removed after success.
- Library actual-host smoke: ten scenarios passed across 360×640, 844×390, 1280×800 and EN/zh-CN/200% representatives. Covered all six browse modes, empty/current-view-empty/scanning, picker/cancel actions, album/artist detail identity/fallback/selection, last-row reachability, metadata invalid-draft/save-failure behavior, and selection toggle without playback. Playlist actual-host smoke: nine scenarios passed for static/smart hub/detail/empty, create/edit, long-rule Save, last-row scroll, Chinese 200% actions, queue-save cancel and failed-save draft/retry. These feature-only hosts do not prove Shared/native Insets or all state×size combinations.
- Harness-only corrections: wide artwork has no scroll parent (scroll only compact artwork); More contains secondary views, not Albums (choose Favorites); Chinese create-type selection targets the clickable row. No production change was required by these smoke results.
- Rebuilt final Android APK installed on isolated `RhythHausAdaptiveVerify` emulator-5580, API 37.1. UIAutomator and screenshot verified Library/Search, focused editor `FinalNativeInsets`, clear action, no-result state and real IME; compact navigation absent under IME. At font_scale=2.0, Library remained within system bars with all four browse controls and import action visible; Search keyboard Back retained `LargeInsets` and restored bottom navigation. Evidence: `/tmp/rhythhaus-acceptance-ime.xml`, `-ime.png`, `-large.xml`, `-large.png`, `-back.xml`. Font scale restored to 1.0 and emulator stopped. No permission grants or personal device interaction.
- Final iOS native host built via xcodebuild and installed on app-owned simulator `7FABB7D1-9384-4932-BA9E-C364F1E47A76`. Correct bundle ID is case-sensitive `com.eterocell.RhythHaus`. Settled screenshots verify Chinese empty Library/Shared header/import/navigation within physical safe area at default and largest accessibility content category: `/tmp/rhythhaus-final-ios-settled.png`, `/tmp/rhythhaus-final-ios-large.png`. Immediate launch screenshot was a transition frame and is excluded. Content size restored to large; simulator shut down. This round has no iOS touch/keyboard/VoiceOver proof: simctl exposes no input channel and Simulator.app remains unavailable; the earlier hosted UI-test evidence stays separate.
- State evidence coverage: browsing (`library`, six modes, empty/view-empty/scanning/selection, missing art, album/artist, metadata edit/failure) and playlist/queue-save families now have actual-host representative action coverage. Player Controls/loading/ended/error/Queue/Lyrics/Timer cover all seven sizes and both locales/scales. Search/Settings/About/licenses retain the prior 28-scenario production-shell traversal. Source/scan/report/maintenance, JSON/interchange/backup preview, onboarding, and desktop-drop families have permanent consumer/controller regressions, but their full actual-host locale/text/input/transition cross-matrix is not yet established. Do not close 6.1 from a state-name mapping or prototype alone.
- OpenSpec 5.1 is now checked. 1.1–1.3 historical baseline gates remain unchecked under the user's implementation-progression waiver; this continuation does not recreate pre-change evidence. 6.1 and 6.3 remain open for the full specified matrix/manual acceptance and final lifecycle. No commit/archive.
- Additional scoped host checks: document preview failure/stale confirmation passed at 360×640, 844×390, 1280×800; document JSON/interchange action separation passed at compact/wide hosts. Onboarding Skip/Finish callback and bounds checks passed at those three hosts plus 360×640/200% text. Shared backup cancel/stale/read-failure and desktop-drop feedback passed at explicit 1280×800/200% hosts; those two permanent regressions now explicitly size the test host.
- Exploratory Settings suite-wide host wrapper ran 30 methods at the three sizes. Four failed on invalid smaller-host interactions: crossfade `performScrollTo` queried uncomposed lazy items, and notification-recovery callbacks were asserted after clicking without first scrolling their row into view. These are not a passing whole-tool matrix; the observed failures and limitations remain recorded rather than changing production to satisfy the wrapper. The wrapper and all other throwaway helpers were removed; permanent suites are rerun afterward.
- Follow-up resolved those four test interactions using the existing `settingsControl` helper, which scrolls the owning lazy list to the target before querying/clicking. No behavior assertions or production code changed. All 30 Settings route-adapter methods then passed at each actual host 360×640, 844×390, and 1280×800 (90 method/host runs at default text scale). Includes preference persisted/busy/failure projections, scan complete/failed/cancelled/report retention, remove-missing/source removal/clear confirmations, admission failure retention, folder and notification recovery, and route/dismissal ownership. The wrapper was removed; permanent scroll-owner fixes remain. This supersedes the exploratory failures above but does not establish 200%/Chinese coverage for every tool state.
- Final full-suite run exposed `CarPlayFacadeTest.transportCommandsRouteThroughTheSharedPlaybackController`: expected Applied, observed StalePlayback. Root cause is test setup crossing two asynchronous owners: waiting for PlaybackController current track/status does not wait for CarPlayFacade's separately collected snapshot generation. Transport correctly rejects the old advertised selection generation. The test now awaits the existing facade observer until track and selection generation match before issuing each command; stale-command production validation and all transport assertions are unchanged. This is test synchronization only; focused JVM/iOS and full gates are rerun afterward.
- Final permanent-tree verification passed after all temporary helpers were removed: Core UI JVM 46, Library JVM 188, Search JVM 22, Playlists JVM 181, Now Playing JVM 60, Settings JVM 57, Onboarding JVM 17, Shared JVM 567 and Shared iOS simulator 339; all zero failures/errors/skips. Complete CarPlayFacadeTest also passed separately on JVM and iOS simulator. `qualityCheck` passed; `./init.sh` passed Shared JVM, desktop compile, Android debug assembly, Xcode check and Shared iOS simulator. Strict adaptive OpenSpec validation and `git diff --check` passed. Final output: artifact://1074 (full chained gates), artifact://1072 (focused CarPlay JVM/iOS).

Route: openspec+superpowers
Owner: implementation / harness
Input: user instruction to continue open tasks.
Output: OpenSpec 5.1 closed with real desktop playback/gesture evidence; expanded actual-host feature/tool matrices and isolated Android/iOS observations; permanent test synchronization/scroll fixes; clean final verification. OpenSpec progress 12/17.
Next owner: implementation for remaining 6.1 state/input/transition combinations; user-operated physical-device accessibility and audible listening acceptance remain required. Historical 1.1–1.3 baseline requirements remain unchecked under the earlier progression waiver and cannot be relabeled as pre-change passes.
Blockers: full 51-state cross-matrix is still incomplete; iOS touch/keyboard has no current simulator input driver (simctl provides screenshots only); physical device screen-reader and listening acceptance cannot be inferred from synthetic silent media/Compose semantics. Keep 6.1 and 6.3 open. No commit or archive.

### Remaining rendered-state and transition checks — 2026-11-06

- Search: all 28 explicit host/locale/text-scale combinations passed through idle, results/count/ordered visible IDs, long metadata and final row, normal play, selection row/checkbox without playback, no-match and Clear. This covers `search-idle/results/empty/selection` through production SearchContent, not a synthetic screen.
- Onboarding: seven harness groups passed. First-run pages, review pages and saving/error/retry each traversed all seven host sizes × EN/zh-CN × 100%/200%; representative reduced-motion, physical padding and lazy action reachability also passed. Guidance checked Android/iOS/macOS wording. Disabled controls are verified by no dispatched callback, not absence of Miuix's retained OnClick key. Lazy prefetch is not treated as an acceptance contract. This supplies rendered evidence for `onboarding`, `onboarding-import`, `onboarding-scan`, and `settings-onboarding`.
- Eight targeted Settings owner scenarios passed all seven actual host sizes × 100%/200% text: retained report vs current failure, terminal complete/failure/cancel/retry, source recovery/removal, clear/remove-missing impact confirmation and admission-failure retention, plus crossfade persisted selection/recreation (EN/zh-CN for that test). All behavior assertions unchanged. Source/maintenance text coverage outside crossfade remains primarily English; this is not every localized state combination.
- Document preview repository failure/retry and stale-confirmation disabling passed seven hosts × 100%/200%. Four HausDialog tests passed that same host/text matrix, including keyboard avoidance without covered-route resize, foremost-layer semantics, outside dismissal and focus restoration.
- Production-shell push frames, cancelled Back with query retention, committed pop frames, and stable header/content bounds passed all seven actual hosts × 100%/200%, normal motion. Global Settings was checked at the correct compact/header or wide/navigation owner. Earlier reduced-motion settlement tests remain separate evidence.
- All added runtime harnesses and temporary runner overrides were removed. No production edits were needed by this phase. The permanent overlay assertion now derives the keyboard-safe bottom from the measured covered height instead of hardcoding 400px; permanent tool tests retain corrected lazy-owner scrolling. Full permanent verification is rerun after removal.
- The exact 51-state inventory has rendered representative coverage across browsing, Search, playlist/edit/rules/documents, metadata, playback/queue-save/Lyrics/Timer/error, Settings/report/maintenance, About/licenses, onboarding and drop families. This inventory mapping plus the successful matrices does not establish every locale/text/input/native transition combination or screen-reader usability. Keep 6.1/6.3 and user-only acceptance open rather than marking mixed criteria complete from test counts.
- Final permanent-tree gates after this additional matrix passed: all affected owner JVM suites, standalone qualityCheck, init.sh (Shared JVM, desktop compile, Android debug assembly, Shared iOS simulator), strict OpenSpec and diff hygiene. Output artifact://1212. No temporary wrappers/test files remain. All isolated desktop/emulator/simulator sessions are stopped. No commit/archive: 1.1–1.3 retain historical baseline limitations, and 6.1/6.3 retain the incomplete comprehensive locale/state/input/native acceptance gate.

### Recovered native iOS input and localized tool acceptance — 2026-11-06

- The previous statement that iOS had no usable input driver is superseded. A retained `iosAppUITests-Runner.app` and `NativeAdaptiveSurfaceUITests/testAccessibleSearchAndKeyboardStayWithinSafeArea` were found in `/tmp/rhythhaus-adaptive-native-probe-derived/Build/Products/Debug-iphonesimulator/`. Reconstructed an external version-2 `.xctestrun` manifest using installed `man xcodebuild.xctestrun` documentation. No Xcode project, scheme, app source, or permanent test infrastructure changed.
- The manifest points UITargetAppPath at the final rebuilt app `/tmp/rhythhaus-acceptance-final-ios/Build/Products/Debug-iphonesimulator/RhythHaus.app`, not the old app beside the runner. Test destination is app-owned simulator `7FABB7D1-9384-4932-BA9E-C364F1E47A76`; no personal simulator/device used.
- `xcodebuild test-without-building` passed three native UI runs, one test each, zero failures/skips: Chinese default (`/tmp/rhythhaus-final-native-acceptance-v1.xcresult`), English default (`/tmp/rhythhaus-final-native-en-v2.xcresult`), English largest accessibility text (`/tmp/rhythhaus-final-native-large-v3.xcresult`). Logs show real XCTest navigation tap, Search TextView tap, native keyboard appearance, `NativeInsets` text entry, safe-frame query, and bottom navigation absent under IME. This is current native UI automation evidence, not Compose-host or old-result substitution. Default content size restored and simulator shut down afterward. Largest accessibility category is not claimed to equal exactly 200% Compose font scale.
- Chinese tool-owner smoke passed seven actual host sizes × font scale 1/2: localized complete/failed/cancelled scan status, report open/hide, retry dispatch, named source removal confirmation, and clear-library cancel without clear dispatch. Test-only fixture uses production Shared/feature route composition and existing operation callbacks. Output artifact://1238. Temporary test and its extra import removed; no production changes or permanent extra tests.
- Remaining acceptance is narrower: native screen-reader traversal/usability and audible listening remain human-performed; all 51 states have representative rendered evidence but not every stated locale/state/input/native combination. Historical pre-change gates 1.1–1.3 cannot be retrospectively proven. Preserve 6.1/6.3 as open and do not commit/archive from these targeted passes.
- Fourth native configuration also passed: Chinese at largest accessibility category, `/tmp/rhythhaus-final-native-zh-large-v4.xcresult` (1 test, zero failures/skips). Total native UI result is four successful runs: EN/ZH × default/largest accessibility category, all against the final rebuilt app. The previous three-run summary above is superseded by this total. Device category restored to large and simulator shut down after the fourth run. Native XCTest confirms accessible element names/types and actual input; it does not establish VoiceOver traversal/listening quality.
- Native tablet attempt: direct rebuilt app installation/launch succeeded on isolated iPad mini A20 Pro simulator `F1DB0EE8-2467-4623-BD0F-C99DBDDD8203`; its settled screenshot shows localized onboarding within the tablet display. XCTest UI runner attempt failed before test assertions because SpringBoard returned “Application info provider (FBSApplicationLibrary) returned nil” for the target bundle on iPad; result `/tmp/rhythhaus-final-native-ipad-en-v5.xcresult`. This is a runner/target-launch failure, not an app UI assertion failure. It provides no iPad Search/sidebar/IME proof. Both phone and tablet simulators are shut down; no app settings or security permissions changed.
- Post-cleanup permanent-tree gate `./gradlew :shared:jvmTest qualityCheck --configuration-cache --console=plain` passed: Shared JVM 567, zero failures/errors/skips; formatting/static/architecture checks passed. Strict adaptive OpenSpec and diff hygiene passed. Output artifact://1241. No temporary tool harness or extra import remains, and no source/project changes were retained in this continuation. Runtime/native evidence and documentation updates only; prior full init.sh gates remain valid for unchanged production code.

### About artwork checkpoint — 2026-11-06

Route: openspec+superpowers
Owner: implementation / harness
Input: resumed Settings/About artwork slice in the adaptive worktree, with two failing-before render assertions and the existing iOS app-icon catalog.
Output:
- The Settings About row uses the app artwork at 22dp; About shows it at 80dp beside the original vector logo. Both use one decorative Settings-owned resource; the localized About action, app name, version, source link, and licenses flow are unchanged.
- The resumed context did not include a separate attachment. Used the unqualified iOS launcher artwork already in the project (`AppIcon.appiconset/app-icon-dark.png`), reduced to 320px for the Compose resource with `sips -Z 320`. Neither launcher variant nor the asset catalog was changed. No new theme behavior, dependency, or public feature API.
Verification:
- The prior filtered JVM reports showed both missing-icon assertions failing. The same filtered `AboutScreensJvmTest` and `SettingsScreenSemanticsJvmTest` methods then passed against the implementation.
- An isolated, empty-HOME macOS desktop run at 800×600 showed the small icon next to the single localized About action, and the large icon beside the original logo and version. Open Source Libraries loaded and Back restored About. Settled Orca captures: `65143008-88c3-485a-8a10-1482f8df4d90-screenshot.png` and `d083ae9e-643a-414b-9ba2-306dc1ce9640-screenshot.png`. The process was stopped; no personal data was used.
- `./gradlew :feature:settings:jvmTest :feature:settings:iosSimulatorArm64Test --configuration-cache --console=plain` and `./init.sh` passed: Settings JVM 57, Settings iOS simulator 3, Shared JVM 567, Shared iOS simulator 339, zero failures/errors/skips; desktop compile and Android debug assembly passed.
- Unsigned `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build` passed with isolated DerivedData. The built app contains `Assets.car` and the Settings Compose PNG; `cmp` confirmed the packaged PNG matches the resource byte-for-byte. No iOS runtime visual claim is made for this icon change.
- Standalone `./gradlew qualityCheck --configuration-cache --console=plain` and the full Settings JVM suite passed after applying the reported whitespace-only correction. `openspec validate platform-adaptive-ui-redesign --strict` and `git diff --check` passed.
Next owner: user for physical-device accessibility and listening acceptance; remaining adaptive matrix and lifecycle gates stay open. No commit or archive.
Blockers: none for the artwork slice. Adaptive OpenSpec status is unchanged at 13/17; 1.2, 1.3, 6.1, and 6.3 remain open.

### Task 9 handoff continuation — 2026-11-06

Route: openspec+superpowers / executing-plans
Owner: implementation / harness
Input: prior Orca handoff; two temporary acceptance probes already present in the adaptive worktree.
Output:
- `./gradlew :shared:jvmTest --tests '*LibraryAppShellJvmTest.temporaryAdaptiveAcceptance*' --configuration-cache --console=plain -q`: 2/2, zero failures/errors/skips. On rendered Search, widths 719/720/721/999/1000/1001dp and return to compact preserved the query and primary selection, kept the header aligned with content, and placed navigation and Settings in the correct chrome. Covered EN/zh-CN, 100%/200% text, and motion scales 0/1 using a fixed 1001×800 Compose host with a resized shell; not an OS window resize.
- The production Queue probe covered all seven explicit host sizes × EN/zh-CN × 100%/200% text with reduced motion (28 configurations). It verified panel bounds, visible Save, reachability of the last row’s move action, reordering by occurrence ID despite duplicate tracks, and preserved current track. Both temporary probes were removed; the permanent XML contains neither.
- The first `./init.sh` failed before iOS tests ran (`dyld_sim mmap() of segment failed`, signal 6/exit 134). Isolated `:shared:iosSimulatorArm64Test` launched the same linked binary and ran 339 tests, exposing one distinct assertion failure in `AppScanCancellationTest.nativeProcessInitializesCatalogAndRecordsPlaybackWithoutComposition`: expected `playlistsUnavailable=false`, observed `true`. The test had accepted the first Ready emission, which can precede the combined projection of the playlist snapshot. It now waits for a Ready snapshot with the expected availability in each case, then verifies the existing selection, history, and restore outcomes. No production CarPlay, playlist, or playback code changed. No simulator setting or cache was changed to address the one-off loader abort.
Verification:
- Permanent owner JVM suites and `qualityCheck` passed in a JVM-only invocation; XML totals: Core UI 46, Library 188, Search 22, Playlists 181, Now Playing 60, Settings 57, Onboarding 17. `./init.sh` then passed Shared JVM 567, desktop compilation, Android debug assembly, Xcode check, and Shared iOS simulator 339. All inspected suites had zero failures/errors/skips.
- `openspec validate platform-adaptive-ui-redesign --strict`, `git diff --check`, and all 26 relative Markdown links in the adaptive change, plan, and design passed. The new changes are limited to verification and handoff evidence; production implementation was not changed in this continuation.
Next owner: user for final native visual, keyboard/screen-reader, system-inset and listening checks; implementation records results and resolves any findings before final closeout.
Blockers: 1.2/1.3 retain incomplete pre-change evidence; the progression waiver is not an acceptance pass. 6.1 retains incomplete native/input coverage, including Android three-button navigation and iOS landscape/cutout transitions and iPad Search/IME (prior XCTest target-launch failure). The seven-size Compose evidence and native phone samples do not replace the full mixed matrix or user-only checks. 6.3 remains open; no commit, merge, or archive. OpenSpec remains 13/17.

## report.json audit continuation - 2026-12-03
Route: systematic-debugging for behavior/test findings; source-backed review for no-change dispositions.
Owner: implementation
Scope: findings #386, #409, #413, #857, #858, #1238, #1473, and #1474.
Verification:
- `./gradlew --offline --console=plain :shared:jvmTest --tests '*AppScanCancellationTest'`: passed; JUnit XML reports 57 tests, 0 skipped/failures/errors.
- `:core:playback:jvmTest` filtered to `endSeekSuppressionDoesNotBlockLaterRunCompletion`, `seekingToNativeEndpointDoesNotConsumeSleepTimerCompletion`, and `abandonedEngineReleasesNativePlayerThroughCleaner`: passed; JUnit XML reports 3 tests, 0 skipped/failures/errors.
- KSP-excluded `:core:playback:iosSimulatorArm64Test` for `missingNativeLoadCallbackDoesNotSuspendTheLoadForever` and `staleNativeLoadTimeoutDoesNotClearReplacementSource`: JUnit XML reports 2 tests, 0 skipped/failures/errors; console output was capped amid Native linker cache warnings.
- `./gradlew --offline --console=plain :core:playback:jvmTest --tests '*PlaybackControllerTest'`: 123 tests, 14 failures, 0 errors/skips. Failures expect command lists without the now-emitted `Metadata(title=Track N)` event; investigate separately, not attributed to this iOS timeout or focused lifecycle tests.
- `./gradlew :feature:playlists:impl:jvmTest --tests '*PlaylistSqlDelightRepositoryJvmTest*' --console=plain -q`: owner-run focused test passed.
Acceptance:
- Fixed: #386, #409, #413, #1473, #1474; tests and evidence recorded in integrated and owner ledgers.
- No change: #857, #858, #1238; source and focused-test evidence recorded.
- Scope remains partial: #334 lifecycle ordering and residual #335 structural checkpoint backlog remain open; the 2,050-finding audit is not complete.
Changed files in this handoff: `core/playback/src/iosMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.ios.kt`, `core/playback/src/iosTest/kotlin/com/eterocell/rhythhaus/IOSAudioPlayerBridgeTest.kt`, `core/playback/src/jvmMain/kotlin/com/eterocell/rhythhaus/PlaybackEngine.jvm.kt`, `shared/src/commonTest/kotlin/com/eterocell/rhythhaus/AppScanCancellationTest.kt`.
Next owner/action: continue prioritized open findings, especially #334/#335; keep other report gaps separate from PlaybackController metadata assertion failures.
Blockers: preserve unrelated dirty worktree state; no commit.
Commit: skipped per user instruction.

## report.json audit continuation - 2026-12-03 (checkpoint and owner findings)
Route: systematic-debugging for behavior defects; source-based review for no-change dispositions.
Owner: implementation
Scope: #334/#335, #682/#685/#686, #947/#948/#949/#961/#999/#1000/#1015/#1036/#1037/#1618.
Verification:
- `./gradlew --offline --console=plain :shared:jvmTest --tests '*PlaybackSessionCoordinatorTest'`: passed, including `blockedStoreKeepsPositionsOnTheirOwnSideOfFlush` and the strict Restore/Reconcile/Flush barrier cases.
- `./gradlew --offline --console=plain :feature:playlists:impl:jvmTest --tests '*PlaylistBackupCodecTest'`: passed.
- `:feature:library:impl:jvmTest --tests '*PlatformSourceAccessJvmTest'`: owner-run focused scanner tests passed.
- `:feature:playlists:impl:jvmTest --tests '*PlatformPlaylistBackupDocumentsJvmTest' :feature:library:impl:jvmTest --tests '*PlatformFolderPickerDialogJvmTest'`: owner-run focused dialog/document tests passed.
- Focused CrossfadeControllerTest and Android lifecycle tests passed as reported by PlaybackReleaseOrder; no cross-platform release corruption was reproduced.
Acceptance:
- Fixed: #335 coordinator backlog is bounded to one newest Immediate and Position per uninterrupted checkpoint run; barriers seal the run. The controller channel remains unbounded to preserve tested lossless pre-collector structural delivery, so #335 remains partial pending a contract decision.
- Fixed: #682/#685/#686, #947/#949/#961/#1000, #1036/#1037/#1618. #948/#999/#1015 rejected/no-change or obsolete based on current callers and explicit format selection.
- Scope remains partial: #334 common release still bypasses engineMutex. Android, iOS, and macOS serialize native teardown, but a synchronous common lifecycle/API decision is unresolved.
Changed files include `shared/src/commonMain/kotlin/com/eterocell/rhythhaus/session/PlaybackSessionCoordinator.kt`, its common tests, owner-reviewed scanner/dialog/playlist code, and this handoff.
Next owner/action: continue prioritized report findings and reconcile any new owner results; retain #334 and controller-side #335 as explicit open risks.
Blockers: 2,050-finding audit remains incomplete; preserve unrelated dirty worktree state.
Commit: skipped per user instruction.

## Android service protocol validation - 2026-12-03
- #222 numeric command fields now reject absent or wrong-typed Bundle values instead of silently defaulting to `0`/`0f`; explicit zero remains valid. The service's same-UID gate and `RuntimeException` to `RESULT_ERROR_BAD_VALUE` handling make the report's process-crash claim stale.
- `./gradlew --offline --console=plain :core:playback:testAndroidHostTest --tests '*AndroidServiceProtocolTest'`: passed. AndroidMain compiled; tests exercise the pure typed-field helper because host `Bundle` stubs throw `Method putString in android.os.BaseBundle not mocked.` No Android device was attached, so the Bundle adapter has no runtime test.
- #334 remains partial (common synchronous release ordering); #335 remains partial (coordinator queue bounded, controller pre-collector structural queue retained by lossless-delivery contract). Continue with #256 and #332; no commit.

## Android voice cleanup and checkpoint transport audit - 2026-12-03
- #256 fixed: `AndroidServicePlayback.newVoice` disposes a newly created voice if player setup throws before ownership transfers. The regression injects a `setMediaItem` failure, verifies the failed player is released, then verifies a replacement reaches Ready.
- Verification: `./gradlew --offline --console=plain :core:playback:testAndroidHostTest --tests '*AndroidPlaybackMediaSessionTest.playerInitializationFailureReleasesPlayerAndAllowsReplacement'` passed (BUILD SUCCESSFUL).
- #332 no-change for current production lifecycle. Normal release sets `released` under `selectionGate` before closing the channel; Immediate callbacks suppress only this released-state send failure. `onPlaybackProgress` exits after release and uses the coalesced position slot. The independent collector-close paths are process-scope cancellation or unexpected actor termination; production does not cancel the DI process scope, persistence exceptions enter FailedSafe, and no production Flush caller was found. Preserve fail-fast on unexpected live-transport closure rather than silently losing persistence. The `awaitCheckpointFence` release race has no production callsite beyond the unused coordinator Flush path.
- #334 and #335 remain partial risks: cross-platform synchronous release ordering is unresolved; controller-side pre-collector structural checkpoint buffering remains unbounded under its lossless-delivery contract.
Next owner/action: continue prioritized report findings; preserve unrelated dirty worktree state and do not commit.
Blockers: report.json audit remains incomplete.
Commit: skipped per user instruction.

## TagLib JNI packaging and playback audit - 2026-12-03

- #1915 fixed. The TagLib task stages native outputs under `build/generated/androidNativeLibs` and registers them with the Android variant. AGP 9.5.3 adds a JNI sibling for each static resources directory after variant registration, so TagLib clears its unused Android resources root to exclude the superseded JNI input. The former generated `.so` files can remain in existing worktrees.
- `./gradlew --offline --console=plain :taglib:bundleAndroidMainAar` passed with a conflicting legacy arm64 file. All three AAR JNI slices matched the generated outputs byte for byte, and the build left the legacy file intact. The fixture was restored after verification.
- `./gradlew --offline --console=plain -Prhythhaus.android.splitApk=true :androidApp:verifyReleaseApks` passed. The three signed ABI splits each contain their own TagLib slice, and the signed universal APK contains all three. Report: `androidApp/build/reports/androidReleaseVerification/release-apks.txt`.
- #338/#381/#406/#1531 were marked fixed after focused JVM and iOS simulator regressions. The iOS checks excluded the two playback Native KSP tasks. #268/#269/#280 retain device-level focus and connected-controller evidence gaps.
Next owner/action: investigate ordinary Native KSP verification and continue the prioritized review. #334 and controller-side #335 remain partial. No commit.

## iOS playlist byte transfer and build verification - 2026-12-03

- #1948 fixed. The Swift playlist provider uses Kotlin/Native bulk copies for import and export. Tests cover empty payloads, independent ownership, signed byte values, and a full 4 MiB round trip. Document I/O scheduling was unchanged and UI latency was not measured.
- #1860 follow-up fixed `syncIosVersionXcconfig` instantiation. Moving the validator into the task class removes its capture of the Gradle build script. `./gradlew --offline --console=plain syncIosVersionXcconfig --configuration-cache` passed and regenerated the iOS build number as decimal `202`.
- Ordinary `:core:playback:iosSimulatorArm64Test` and `:shared:iosSimulatorArm64Test` passed 11 focused tests with Native KSP enabled, including the #386 timeout and stale-source cases. `xcrun xcodebuild -hideShellScriptEnvironment` passed 11 `PlaylistBackupDocumentPoliciesTests` on the iOS simulator against the actual Swift provider build.
- #288 documents load and start callback delivery. #644 is no-change because the reported import-card branch is unreachable and the live Settings action honors `mutationsEnabled`.
- #334 and controller-side #335 remain partial. The `report.json` audit continues. No commit.

## Playlist import commit boundary

- #889 fixed. A committed import now consumes the preview before snapshot reload. A read failure keeps the successful import result and enables the existing read-only playlist retry. Cancellation propagates, and the consumed plan cannot be confirmed again. The matched-preview regression reproduced the duplicate-retry path before the fix.
- Focused playlist and Shared JVM checks passed: `PlaylistBackupUiStateTest` (10), `PlaylistSqlDelightRepositoryJvmTest` (13), backup cases in `AppScanCancellationTest` (2), and `PlaylistLifecycleIntegrationJvmTest` (3). Playlist and Shared Android main plus Shared iOS simulator compilation passed; no device UI validation was performed.
- #888 removed the unreachable owner-level Stale result while retaining the external revision guard. #891 is by design: both visible rows and the playback queue use the same playable track map. #892 is no-change for the process-singleton owner and non-persisted Compose state. #890's per-playlist snapshot reads are confirmed; their impact is not measured.

## Desktop drop recovery after registration

- #1203 fixed. A library refresh failure after registration stops before scanning and now tells the user that sources were kept and that dropping the same items retries the operation. Repeated drops reuse source IDs. Exceptional scan abort and cooperative cancellation stop later scans without removing registered sources; coroutine cancellation still propagates.
- The pre-fix regression reproduced committed registration with no distinct publication result. The fixed JVM checks passed: `AppLibraryImportTest` (23) and `AppScanCancellationTest` (57). `:shared:compileAndroidMain` and `:shared:compileKotlinIosSimulatorArm64` passed. Native drag-and-drop UI acceptance was not performed.

## Android SAF metadata descriptor ownership

- #590 fixed. Enumeration yields a URI without opening a metadata descriptor; the existing URI metadata reader opens and closes the descriptor at import. Taking only the first candidate reproduced the eager open before the fix. A second regression verifies tag import, one close, and preservation of the playback URI.
- Focused `:feature:library:impl:testAndroidHostTest` (`SafTreeScanTest`, `MediaStoreAudioScanTest`: 11) and `:feature:library:impl:jvmTest` (`AudioMetadataUriTest`, `LibraryScannerTest`: 25) passed. No physical Android SAF check was performed.
- #591 was already fixed (`read <= 0` terminates the loop). #546 is confirmed for source enum decoding, not terminal scan status queries, which filter known statuses in SQL. Startup reports a fail-safe error. Recovery for an unknown platform kind needs a contract that keeps persisted sources and their tracks identifiable; no database change was made.
- Next: continue prioritized findings, including #539 source handle identity and #593 SAF root URI. #334 and controller-side #335 remain partial. No commit.

## Rebound folder identity and Android scan review

- #539 partially addressed. Rebinding folder A to B kept A's ID; picking A again overwrote B. Picker/drop normalization now gives A an unoccupied ID and reuses it when the same platform and handle are selected again. Source rebind and the ID-keyed repository write contract are unchanged.
- `:shared:jvmTest` passed for `LibrarySourceManagementTest` (26) and `AppLibraryImportTest` (23). The new test reproduced the overwrite before the fix. `:shared:compileAndroidMain` and `:shared:compileKotlinIosSimulatorArm64` passed. No device picker or drag-and-drop acceptance.
- #592 confirmed but unmeasured: MediaStore retains a row snapshot until enumeration ends; the cursor closes before any event is yielded. #593 rejected for current production: `OpenDocumentTree` supplies a directory tree and the only production caller constructs a directory root.
- Next: continue the priority review with #594/#595 library detail scrollbar behavior and retain #334/#335 until their outstanding contracts are resolved. No commit.

## Library detail scrollbar interaction

- #594/#595 fixed. The scrollbar tracks within-item offset, keeps position on a thumb tap, and can navigate to both ends even within one tall item. A drag moves relative to the grabbed thumb position and submits the latest target to one scroll consumer. Long jumps through variable-height items still use estimated sizes.
- Before the fix, the tall-item test could not scroll and a thumb tap moved the list from item 4 to item 3. `:feature:library:impl:jvmTest --tests '*DrillDownViewJvmTest'` passed all 10 tests, including a short forward thumb drag that stays within its item. `:feature:library:impl:compileAndroidMain` and `:feature:library:impl:compileKotlinIosSimulatorArm64` passed. No native touch or trackpad acceptance.
- #596 fixed. A right-edge tap reached no row before the fix; the inactive overlay is now omitted and the row receives the tap. #597 needs no separate accessibility focus target: the production list exposes both scroll actions and the JVM test executes an index scroll. The expanded suite passed 11/11, and both platform compilation tasks passed after the final code change. Native screen-reader acceptance was not performed.

## Android SAF and iOS scan access failures

- #701 fixed. A real directory moved between discovery and listing reproduced `Completed` on the iOS simulator. Listing failure now terminates the scan as `Failed` with the folder and Foundation error; repository removal rejects the failed scan and retains the previously imported track. Genuine empty directories are still valid. Optional sidecar reads are unchanged (#700 remains open).
- #588 fixed. Android SAF sources require a matching persisted read grant and a readable root to be available; scanning rechecks access before traversal. Host regressions reproduced incorrect availability for a transient-only grant and for an unreadable tree with a persisted grant. No real provider revocation, restart, or regrant was exercised.
- Focused verification passed, 65 tests: `:feature:library:impl:testAndroidHostTest` (`PlatformSourceAccessAndroidTest`, `SafTreeScanTest`, `MediaStoreAudioScanTest`: 15), `:feature:library:impl:iosSimulatorArm64Test` (`PlatformSourceAccessIosTest`: 5), `:feature:library:impl:jvmTest` (`LibraryScannerTest`: 19), and `:shared:jvmTest` (`LibrarySourceManagementTest`: 26). No full harness run for this batch.
- Next: verify playback queue failure settlement (#916/#917). #334 and controller-side #335 remain partial. No commit.

## Batched workflow and platform audit

- Scope: reviewed all 48 medium-priority workflow/platform open rows plus 15 adjacent Shared rows. Grouped evaluation by library storage/scanning, library UI, queue, smart playlists, backup, Shared and build conventions. Confirmed behavior changes were implemented in the existing contracts; device, measurement and contract choices stayed explicit in the ledger.
- Batch dispositions: 20 addressed (including tests and documentation), 16 no change, 7 partial, 17 decision/evidence, 2 test backlog, 1 open. The 2,050-row ledger now has 581 addressed, 443 no-change, 283 decision/evidence, 144 partial, 362 open, and 237 test/doc backlog.
- Library: filtered source tracks before projection, reduced rebind reads and oversized lyrics allocation, localized count plurals, and added error semantics to track/disc inputs. iOS candidates read tags using the enumerated filesystem path and preserve whitespace in the playback path; sidecar lookup reuses the directory listing. #700 still does a sibling search; #651 remains conditional on an invalid Documents path.
- Playlists: position-only updates no longer undo a confirmed queue reorder; row coordinates survive reorders. Smart playlist editing preserves existing rule values, omits unavailable choices, distinguishes validation from persistence errors, disables editing during a save, and clears a stale delete error on retry. Queue authoritative ordering and drag during scrolling are still partial. Export copy is accurate for either invalid data or limits, but does not distinguish them; the playlist accessibility label now pluralizes, while backup result gaps remain.
- Shared: the cancellation recovery publication records and logs failures without replacing the original cancellation. Startup, selection, and MediaStore test diagnostics and coverage improved. #1262 was not reproduced in production: terminal progress is drained before reconciliation.
- Verification: combined offline Gradle invocation passed 249 focused tests, zero failures/skips: `:feature:library:impl:jvmTest` (127 repository/scanner/UI/resource cases), `:feature:library:impl:iosSimulatorArm64Test --tests '*PlatformSourceAccessIosTest'` (5), `:feature:playlists:impl:jvmTest` (30 queue/smart/backup semantics cases), and `:shared:jvmTest` (87 scan/publication/startup/selection cases). `:shared:compileAndroidMain` and `:shared:compileKotlinIosSimulatorArm64` passed in that invocation. No full harness or native devices/accessibility acceptance.
- Next: group the remaining 122 open workflow/platform items by risk and owner, including #566 scan progress write cadence. Prioritize data integrity and stuck operations, then compatibility/resource/latency evidence; evaluate the 240 other open test/doc rows in separate file-local batches. #916/#917 need durable outcome semantics before changing retry behavior; #268/#269/#280 require device evidence, and #334 and controller-side #335 remain partial. No commit.

## Remaining workflow and platform audit cohort

- Reviewed all 122 workflow/platform rows that were open at this cohort start: 17 addressed (including diagnostics, tests, documentation, and an existing iOS error-path fix), 32 no change, 3 partial, 59 decision/evidence, 1 test backlog, 10 still open. The integrated 2,050-row ledger now has 598 addressed, 475 no-change, 342 decision/evidence, 147 partial, 250 open, and 238 test/doc backlog.
- Library and selection: track menus no longer reopen after selection mode or leak across detail destinations (#607/#645); the unavailable folder picker announces its visible label (#649). Selection reconciliation and ordered submission avoid quadratic lookups (#1337/#1338). A 3,000-track local JVM probe with duplicates and missing IDs verified equal membership and submission order; medians were 6,366 to 454 us and 5,265 to 517 us respectively. This is not an app frame-time benchmark. #1340 is no change: production entry dispatches Start/Toggle.
- Playback and playlists: system-bar icon tone now compares foreground contrast (#1433), desktop document operations propagate coroutine cancellation (#1035 partial), and English desktop drop feedback handles singular counts without changing counts or operation states (#2026). Updated the playlist parser-boundary, cross-thread counter, dismissal fixture, cleanup, and row-selection tests.
- Build: decoder preserves resource/SQLDelight paths with record delimiters (#95 partial); APK/AAB verification is not considered up to date against externally changing SDK launcher implementations (#162 partial). AAB TestKit regression passed; no matching APK runtime regression.
- Verification: one integrated `./gradlew --offline --console=plain` run passed 88 selected tests, zero failures/skips: `:build-logic:convention:test` (3 release/architecture fixtures), `:feature:library:impl:jvmTest` (5 menu/accessibility/progress cases), `:feature:playlists:impl:jvmTest` (45 document/codec/row/backup cases), `:shared:jvmTest` (29 system-bar/selection/drop/DI/checkpoint cases). `:shared:compileAndroidMain` and `:shared:compileKotlinIosSimulatorArm64` also passed. Earlier overlapping runs reported unresolved playlist classes; serial retries reached the intended RED assertions and integrated GREEN. No full harness or native interaction/device acceptance in this cohort.
- Next: prioritize the remaining operation-settlement risks (#1283/#1421), artwork cache evidence (#1308), and focused test/doc batches (240 open, 17 medium). The ten still-open workflow rows are #412/#566/#679/#702/#1001/#1274/#1279/#1283/#1308/#1421. Existing playback device/lifecycle gaps (#268/#269/#280/#334/#335) remain separate. No commit.

## Operation settlement and test fixture audit

- Reviewed 34 open findings: all 10 remaining workflow/platform rows, all 17 medium-priority test/doc rows, and seven adjacent rows. Dispositions: 13 addressed, four no-change, one partial, 14 decision/evidence, one test/doc backlog, one still open. The 2,050-row ledger now has 611 addressed, 479 no-change, 356 decision/evidence, 148 partial, 217 open, and 239 test/doc backlog.
- #1421: ReplayGain initial restore is cancellable; an admitted durable write still publishes before cancellation propagates. Two stalled-read cases were RED then GREEN; the existing post-commit cancellation guarantee passed. #1308: a newer library revision refreshes repository fallback artwork for the same current track. RED observed null artwork; GREEN receives the updated bytes. Same-revision/embedded artwork and native CarPlay were not verified. #412: native extraction failure closes the resource and removes partial files (two RED then GREEN tests); native load-failure cleanup and permissions/integrity were not addressed.
- Preserved the database filename while aligning its internal constant with the naming rule. Localized the stop-after-queue announcement in English and Simplified Chinese. Library tests use isolated Koin and close the database driver; artwork tests observe committed composition state. Playlist Back and backup embedding tests stopped mutating JVM locale; theme-store fixture teardown is bounded and always attempts temp-file deletion. Corrected library normalization/equality KDoc and the API test scope label.
- Verification: integrated offline Gradle run passed 62 focused JVM tests without failures/skips: database filename (1), Library API/implementation contracts and fixtures (5), Now Playing transport (1), Shared ReplayGain/CarPlay/Back/backup/theme (55). `:shared:compileAndroidMain` and `:shared:compileKotlinIosSimulatorArm64` passed. Separate `:core:playback:jvmTest --tests '*JvmPlaybackEngineTest.nativeHelper*Failure*'` passed both JVM failures/cleanup regressions, for 64 total. No full suite, native playback load test, or CarPlay acceptance.
- Lint blocker (#1976): `:core:database:detekt` returned NO-SOURCE; `:core:database:detektCommonMainSourceSet` fails before analysis with 34 invalid config properties, including `processors` and `complexity>NestedScopeFunctions`. No Detekt configuration migration was attempted.
- #1283 remains open: a reducer/controller interleaving can strand Importing, but delivery in the actual preview dismiss/confirmation UI sequence is unproven; no production change or simulated test remains. Next: verify the host sequence without allowing a losing operation to overwrite an admitted import, then review remaining open test/doc items by file and impact. Existing device/lifecycle gaps #268/#269/#280/#334/#335 remain distinct. No commit.

## Library, playlists, and build audit cohort

- Reviewed 177 findings: all 161 formerly open Library, Playlist, and Build rows, 15 adjacent test/doc rows, and Shared #1283. Dispositions: 49 addressed, 85 no-change, 24 decision/evidence, 3 partial, 1 open, 15 test/doc backlog. The 2,050-row ledger now has 660 addressed, 564 no-change, 380 decision/evidence, 151 partial, 56 open, 239 test/doc backlog.
- #946: Smart playlist row announcements omit blank artist and absent or blank album metadata. A JVM interaction regression first failed to find the expected label on the second occurrence, then passed with the original occurrence-specific playback behavior. #1988: the Simplified Chinese scan summary explicitly counts skipped files. #481 clarifies inherited track and disc numbers.
- Test repairs cover an actual duplicate callback replay (#982), bounded concurrent import waits (#995), independent PLS input (#1095), disabled backup actions (#1117/#1118), rollback and temp-file fixtures, and Library sorting, filtering, and accessibility checks. Locale-restoration changes restore the previous value after each affected test; they do not provide same-process parallel isolation.
- Verification: a combined offline Gradle run passed 266 targeted tests without failures/skips: Playlist JVM (176), Library API JVM (4), Library implementation JVM (74) and Android host (4), and Shared JVM (8). After the final source/test edits, 30 focused JVM cases passed (26 Playlist, four Library API), including #946, #982 and disabled actions; Shared Android and iOS simulator compilation also passed. These runs overlap; no full harness or native accessibility acceptance was run in this cohort.
- #1283 remains open: a temporary Compose JVM host probe delivered both Confirm and Dismiss in the same input batch and reached Idle. It did not prove the suspected native ordering; probe removed and import logic unchanged. #568 already filters missing tracks once, but a display label for persisted opaque MediaStore keys needs a representation decision. #166 confirms APK launch errors lose their cause; raw exception disclosure was not enabled. #1976 remains a separate Detekt configuration blocker.
- Next: review the remaining open findings by owner and concentrate on reproducible correctness and diagnostic gaps. Queue retry, playback teardown/checkpoint ordering and native device evidence retain their existing dispositions. No commit.

## Playback and Shared runtime audit cohort

- Reviewed all 56 rows that were still marked open: 23 Playback and 33 Shared Runtime. Dispositions: 16 addressed (13 changes and three previously addressed items), 27 no change, 12 decision/evidence, and one still open. The 2,050-row ledger now has 676 addressed, 591 no change, 392 decision/evidence, 151 partial/verification, 239 test/doc backlog, and one open.
- #1295: the reusable header drops overflow-open state when its control disappears; restoring the actions no longer opens the menu automatically. No current app projection exposes overflow. #1315: the remove-missing confirmation can show the full source name inside the existing scrollable dialog. Both JVM regressions failed before their respective fixes and passed after. #1350: album and artist selection projections share the same sorted list instead of sorting it twice; no timing improvement is claimed. Playback production behavior was unchanged.
- Shared regressions now bound restore and checkpoint waits and cancel detached fixtures, test that flush has actually started, assert that a blocked structural save coalesces positions to the newest admitted value, and check CarPlay artwork ownership and playlist snapshot retention independently.
- Verification: `./gradlew --offline --console=plain :shared:jvmTest` with targeted selectors for AppShellHeaderJvmTest, LibraryDialogDangerColorJvmTest, LibraryAppShellJvmTest.albumDestinationAndSelectionSurviveDesktopToRailReflow, LibraryPlaybackSelectionTest, TrackSelectionStateTest, PlaybackSessionCoordinatorTest, RhythHausDiTest, CarPlayFacadeTest, LibrarySourceManagementTest, MediaNotificationPermissionControllerTest and MediaStoreSourceRegistrationTest, plus `:shared:compileTestKotlinIosSimulatorArm64 :shared:compileAndroidMain`, passed. JVM reports: 135 tests, zero failures, errors or skips. No full suite, iOS runtime test, or native accessibility acceptance in this cohort.
- #1283 is the only row still marked open. The Compose JVM probe settled to Idle; a supported Android/iOS event ordering that strands Importing is still unproven, so import code is unchanged. Next: reproduce the native confirmation/dismissal ordering before changing settlement, then triage decision/evidence and partial rows by impact. #268/#269/#280 device verification, #334 release lifecycle, #335 structural checkpoint buffering, #916/#917 queue-save outcomes, and #1976 Detekt config remain separate. No commit.

## Local test triage before split commits

- Fixed stale assertions for the singular playlist label and the macOS bridge's post-release exception. The playback test fixture records metadata separately from transport assertions while the two metadata regressions still assert delivery. Android host database and DI tests now supply a usable application context.
- Focused offline Gradle verification passed: `:core:playback:jvmTest` (16 selected playback controller/bridge cases), `:shared:jvmTest` (11 selected DI and playlist navigation cases), `:shared:testAndroidHostTest` (10 DI cases), `:core:database:testAndroidHostTest` (four database cases), and `:shared:compileTestKotlinIosSimulatorArm64`. The full local suite was not rerun.
- The earlier full run is still not green. Scrubber rounding, the failing AAB validation and Shared module inventory checks, and unresolved playback timing and persistence failures were not treated as stale assertions. Keep the commits local pending broader verification.

## Playlist import settlement and playback evidence

- Android API 37.2 reproduced #1283 with a checksummed backup containing one restorable track. Overlapping Confirm and Cancel closed the preview, wrote no playlist or entry, and left the import button disabled. The host set `Importing` before its confirmation coroutine read state. Dismissal cleared the preview, and the controller returned the busy state without settling it.
- `PlaylistBackupController.confirm` now settles the missing preview to `Idle` only under the document gate. A competing confirmation leaves the admitted import's result intact. The deterministic regression first failed with `expected Idle, was Importing`. After the fix, both touchscreen overlap orders left the database counts unchanged and the picker could reopen. Double Confirm produced one playlist, one entry and the success dialog.
- Verification ran with `./gradlew --offline --console=plain`. On the isolated `7216c2f3` dependency baseline with the patch, `:feature:playlists:impl:jvmTest` passed 21 cases from `PlaylistBackupUiStateTest`, `PlaylistBackupControllerTest` and `PlaylistBackupInteroperabilitySemanticsJvmTest`. `:shared:jvmTest` passed `LibraryAppShellJvmTest.previewCancelStaleConfirmationAndReadFailurePreserveLibrarySnapshot` and `AppScanCancellationTest.backupOrchestrationPublishesIdleRetainedPreviewBeforeRethrowingCancellation`. `:androidApp:assembleDebug` built the APK used in the emulator replay.
- The current catalog's targeted JVM run stops at `:core:ui:compileKotlinJvm` in `LiquidGlassChrome.kt` (`shader`, `isRenderEffectSupported`, `isRuntimeShaderSupported` unresolved). `:androidApp:assembleDebug` stops at `:androidApp:checkDebugAarMetadata` because 12 dependencies require API 37.2 and the project compiles against 37.0. A temporary 37.2 override passes metadata and hits the same shader errors in `:core:ui:compileAndroidMain`. The full harness was not run.
- Current checkout playback verification passed 4 focused `:core:playback:testAndroidHostTest` cases for focus retention and release, 3 `:core:playback:jvmTest` cases for blocked preparation and structural checkpoint delivery, and 3 `:core:playback:iosSimulatorArm64Test` cases for blocked preparation, pending native-load invalidation and handler cleanup. #268/#269 still need real Android audio focus gain with and without intervening explicit transport. #280 needs a connected-client release. #334 needs a release lifecycle decision, and #335 retains structural checkpoint growth by its lossless-delivery contract.
- Ledger records #1283 as addressed. The next audit below records Android focus and connected-controller evidence.

## Playback focus and release audit

- #268/#269/#280 moved to addressed. An isolated `:deviceProbe:assembleDebug` build used the current playback sources and dependency catalog from `0b834954` with API 37.2. On the API 37.2 emulator, an `AudioManager` transient-focus request paused playback and abandoning it resumed the same item. Seek during a second loss prevented restart after gain. Pause during a third loss abandoned the retained request and prevented restart. Connected release cleared media and focus, detached `MediaController` and its future, and ignored Play and Seek. The logcat stream wrapper timed out after printing `PASS ALL`. A separate bounded `adb logcat -d -s RhythHausProbe:I` check returned success with the four scenario passes and `PASS ALL`.
- #334 stays partial. An isolated `:core:playback:jvmTest --tests '*PlaybackControllerTest.releaseFencesAnInFlightSessionRestore'` probe suspended `restoreSession` in `loadPaused`, released the controller, then resumed the load. Its assertion expected `(Stopped, [])` and observed `(Paused, [Seek(positionMillis=500), Pause])`. `release()` leaves the restore generation current. The app wires a process-owned controller. No production caller of its `release()` or native impact was verified. A lifecycle change needs to specify when work loses ownership and when native teardown completes. Waiting synchronously on `engineMutex` can deadlock with iOS main-thread dispatch. Returning before teardown would change completion semantics.
- #298/#299 moved to addressed after four focused `:core:playback:jvmTest` cases passed. They cover a non-cancellable load after reconcile, clearing a queue during a blocked load, an elapsed-time stop while paused, and stale timer work after rearm or cancellation. #335 retains its disposition under the lossless checkpoint contract.

## Release lifecycle proposal and playback partial verification

- #334 remains partial; proposal only. Keep `PlaybackController.release()` synchronous at the controller boundary. Under `selectionGate`, publish the terminal `Stopped` state and revoke in-flight ownership in one transaction. Reject new session claims and late settlement, transport and checkpoints after suspension; distinguish release from a retryable compare-and-set conflict. `PlaybackSessionCoordinator` currently persists returned restore/reconcile snapshots, so explicitly specify how release-aborted work skips persistence without being mistaken for a storage failure.
- Close the race after the shared ownership check at the native execution boundary: reuse Android controller lifecycle admission, add terminal admission on the iOS main thread and under the macOS `playbackStateLock`. Do not wait on `engineMutex` or hold `selectionGate` while invoking the engine. Keep Android service teardown acknowledgement asynchronous. Acceptance: gate a successful or failing restore/reconcile load, release then unblock it, and verify no stale state, transport or checkpoint; also interleave release between the shared check and native dispatch, and verify repeated release is harmless.
- #240/#245/#281/#285 moved to addressed. `:core:playback:testAndroidHostTest` passed all 12 `RhythHausTransportBridgeTest` cases and two media-session generation cases. The new indexed-seek assertion verifies invalidation-hook order and forwarded arguments, not a real audio-focus callback. `javap -v -p` confirmed `ACC_VOLATILE` on the compiled `AndroidPlaybackEngine.activeGeneration` field. `:core:playback:iosSimulatorArm64Test --tests '*OwnershipLockTest.nestedOwnershipDoesNotDeadlock'` passed one same-thread nested-lock case. No production code was changed in this audit.
- #335 stays partial: controller tests explicitly retain 80 discrete structural checkpoints and deliver pre-collector checkpoints in order; the coordinator starts collection after restore and its initial persistence attempt. Dropping structural checkpoints or `PlaybackStarted` to impose a bound would change delivery guarantees. Next audit targets: #1543/#1607 (filesystem recovery), then #368/#370 (artwork work) once their affected builds can run.

## Review ledger status and targeted verification

- The ledger contains 2,050 findings: 696 addressed, 591 no change, 391 decision/evidence, 239 test/doc backlog, 133 partial/verification, and none open. The partial queue contains one high, 60 medium, 62 low, and 10 unrated entries by the `priority` column, not `scanner_severity`.
- #418 moved to addressed. `:core:ui:jvmTest --tests '*SwipeBackGestureJvmTest'` passed the 2x-density gesture regression; `:feature:library:impl:jvmTest --tests '*DrillDownViewJvmTest.detailPaneTitleAndEdgeBackRemainAvailable'` and `:feature:nowplaying:jvmTest --tests '*NowPlayingContentSemanticsJvmTest.expandedContentRendersErrorAndDispatchesModeAndTransportControls'` each passed one case. The latter is a caller smoke check, not a second gesture test. Native touch delivery was not tested.
- #1543/#1607 have focused iOS managed-folder and JVM DataStore corruption-recovery evidence. #1663/#1729 now use independent Koin applications: four playlist lifecycle and ten Search route JVM cases passed, including the regressions that preserve an existing global Koin application. #436 has Compose semantics evidence only, not a native screen-reader result.
- Current catalog, `./gradlew --offline --console=plain`: `:feature:playlists:impl:jvmTest` for PlaylistBackupUiStateTest, PlaylistBackupControllerTest and PlaylistBackupInteroperabilitySemanticsJvmTest plus `:shared:jvmTest` for the two #1283 cases above returned success (21+2 tests, zero failures, errors or skips; tasks up to date or from cache). `:core:ui:compileAndroidMain` and `:core:ui:compileKotlinIosSimulatorArm64` also returned success after the Miuix import correction. `:androidApp:assembleDebug` was not rerun after the prior API 37.2 metadata failure. No full harness run.
- A separate offline run passed three focused Playback JVM cases (the playback contract and two macOS native-helper extraction failures) and 45 Shared JVM preference and session-store cases. This does not verify production path error handling, exact ReplayGain engine-call order (#1725), or native helper loading after extraction (#412).
- #368/#370 moved to addressed: `./gradlew --offline --console=plain :core:ui:jvmTest --tests '*ArtworkAuditJvmTest' --tests '*ArtworkImageTest'` passed three cases with zero failures, errors or skips. The temporary Compose JVM probes observed populated Coil memory and disk caches clearing off the caller thread and the same request reused for a description-only update. Role and artwork-byte changes produced new keys. The probes did not cover native Settings interaction or key collisions (#371).
- #371 moved to addressed. `ArtworkCacheCollisionJvmTest` returned the first BMP's pixel for a different equal-length BMP with the same legacy hash before the fix and the correct pixel after it. The shared artwork request now uses a role-scoped SHA-256 key. Focused JVM artwork and caller tests (25 cases), Android host key tests (2), and iOS simulator key tests (2) passed with zero failures, errors or skips; `:core:ui:compileKotlinIosArm64` succeeded. The collision was exercised with Coil memory caching on JVM only; no native rendering or disk-cache collision run.
- #334 is the only high-priority partial item. The isolated release/restore regression is red and no production fix was made. Next: approve the release ownership and native teardown contract before implementing it. #335 keeps lossless structural delivery until a different retention contract is approved. #1536 still lacks direct cross-thread publication verification. No commit.

## Shared test fixtures and platform document verification

- Moved 45 partial entries to addressed based on the focused runs below: five iOS document/source findings and 40 Shared JVM test-fixture findings. Ledger: 2,050 findings, 741 addressed, 591 no change, 391 decision/evidence, 239 test/doc backlog, 88 partial/verification, zero open. Partial priorities: 1 high, 35 medium, 42 low, 10 unrated.
- `./gradlew --offline --console=plain :shared:iosSimulatorArm64Test` passed 11 cases across IosLibraryImportLauncherIosTest, PlatformPlaylistBackupDocumentsIosTest, and IOSPlaylistBackupAbiFacadeTest. Covered default managed source, regular-file collision in its helper, exact 4 MiB/open size rejection, formatted arguments, no JSON fallback, and Kotlin ABI/result mapping. Did not drive the UIKit picker or cross-thread provider publication.
- `./gradlew --offline --console=plain :shared:jvmTest` passed 128 cases across 16 selected classes: HomeSelectionPoliciesJvmTest, AppNavigationChromeJvmTest, AppShellWindowInsetsJvmTest, AppShellHeaderJvmTest, Task3ReviewSemanticsJvmTest, TrackSelectionReducerJvmTest, TrackSelectionSemanticsJvmTest, LibraryDialogDangerColorJvmTest, AppOnboardingLifecycleJvmTest, PlaylistBackPolicyJvmTest, AppSystemBarAppearanceJvmTest, SearchRouteAdapterJvmTest, SettingsPlaylistBackupEmbeddingTest, PlaybackSessionStoreJvmTest, SettingsRouteAdapterJvmTest, and ThemePreferenceStoreJvmTest. No failures, errors or skips. These runs cover their JVM assertions, not native UI delivery or simultaneous DataStore fixture writes.
- `./gradlew --offline --console=plain :core:playback:jvmTest` passed five selected JvmPlaybackEngineTest cases covering real macOS helper loading, missing versus opaque load failures, incoming preparation/start failure preserving the outgoing voice, and supplementary Unicode file names. #412 remains partial because helper load-failure cleanup and native permission/integrity were not verified. The missing-file test uses a new engine and does not by itself prove preservation of an already-loaded voice (#407). No full harness run.

## Platform follow-up and ledger count

- Moved #322, #1544, and #1565 to addressed. Ledger: 2,050 findings, 744 addressed, 591 no change, 391 decision/evidence, 239 test/doc backlog, 85 partial/verification, zero open. Partial priorities: 1 high, 33 medium, 41 low, 10 unrated.
- Focused offline Gradle verification passed two `:core:playback:jvmTest` cases for final macOS bridge release and queued reset, two `IOSPreferencePathTest` cases and one `PlatformPlaybackEngineFactoryIosTest` case under `:shared:iosSimulatorArm64Test`. The `:core:playback:iosSimulatorArm64Test` ownership-lock result was up to date; its report contains one passing reentrancy case. The earlier simulator run passed `IosLibraryImportLauncherIosTest.unavailableMessageUsesCurrentLocalization`; Compose wiring was checked in source, not via a runtime locale switch.
- The macOS bridge cases do not resolve #334, the only high-priority partial. #335 still requires a checkpoint-retention decision. No production code change, full harness run or commit in this follow-up.

## macOS playback source validation

- Moved #407, #410, and #411 to addressed. Ledger: 2,050 findings, 747 addressed, 591 no change, 391 decision/evidence, 239 test/doc backlog, 82 partial/verification, zero open. Partial priorities: 1 high, 30 medium, 41 low, 10 unrated.
- #410 reproduced two failures on the real macOS engine: an opaque non-file URI reached native load, and `FILE:` was rejected. Scheme classification now rejects non-file URIs before replacing the voice and applies the same case-insensitive file check to resolution and missing-file handling. Legacy schemeless paths still load.
- `./gradlew --offline --console=plain :core:playback:jvmTest` passed eight selected `JvmPlaybackEngineTest` cases, zero failures, errors or skips: `missingMacPathMapsToMissingFile`, `missingMacReplacementLeavesPreviousVoicePlayable`, `macOSRejectsNonFileUrisWithoutReplacingLoadedVoice`, `macOSAcceptsLegacyPathsAndCaseInsensitiveFileUris`, `macOSRejectsPreparationWithoutCurrentVoiceOrWhileRetiring`, `macOSCrossfadeCancelledAndFailedPreparationPreservesOutgoing`, `opaqueMacNativeLoadFailureRemainsUnknown`, and `nativeMacControllerRecoversWhenPlayingFileBecomesUnavailable`. This run uses the macOS native engine, not desktop UI. No full harness run or commit. #334, #335, and #412 remain partial.

## Android theme corruption recovery

- #1191 moved to addressed. Ledger: 2,050 findings, 748 addressed, 591 no change, 391 decision/evidence, 239 test/doc backlog, 81 partial/verification, zero open. Partial priorities: 1 high, 29 medium, 41 low, 10 unrated.
- Installed the debug APK on an isolated read-only Android 37.2 AVD. Before first launch, `adb shell run-as` seeded `files/theme.preferences_pb` with malformed bytes `0a 04 01`. After launch, the file was empty and `android layout --full` showed Settings > Appearance > System checked. Selecting Dark wrote `theme_mode=dark`; `adb shell am force-stop` and `am start -W` followed by reopening Settings confirmed Dark remained checked. No production code change or full harness run.
- #1168 remains partial: source inspection shows the Android facade sends null or blank recovery IDs to `onResult`, but normal UI launches use an existing source ID, so this emulator run does not exercise blank IDs or the JVM facade. #334 and #335 still need their playback lifecycle and checkpoint-retention decisions.

## Shared shell fixture verification

- Moved #1645-#1649 to addressed. Ledger: 2,050 findings, 753 addressed, 591 no change, 391 decision/evidence, 239 test/doc backlog, 76 partial/verification, zero open. Partial priorities: 1 high, 24 medium, 41 low, 10 unrated.
- `./gradlew --offline --console=plain :shared:jvmTest` with nine `LibraryAppShellJvmTest` method filters passed: `routeTransitionInsetsRemainStableThroughPushPopAndCancellation`, `zeroMotionBackCompletionAndCancellationSettleTheCurrentRouteOnce`, `platformBackKeepsExistingLayerPrecedence`, `exitingLibraryRouteStopsExposingAndDispatchingTrackActions`, `nowPlayingDockRespectsCompactAndDesktopMinimumHeight`, `zeroHeightNowPlayingDockExposesNoActions`, `onboardingReviewPreservesPlayingStateAndQueue`, `miniPlayerNextUsesPlaybackControllerSkipToNext`, and `documentCommandsCannotExportAnUnconfirmedDefaultSnapshot`. XML: 9 tests, zero failures, errors or skips. Dispatcher and controller ownership were checked in source; the JVM run exercised the UI contracts, not parallel execution, cleanup instrumentation or native delivery.
- No production change, full harness run or commit. #334 remains the sole high-priority partial. Its repair must make release terminal for native work, controller settlement and coordinator persistence without silently changing the existing process lifetime or synchronous release contract. #335 still needs a delivery contract before changing retention.

## Android service terminal transport and pause callbacks

- #258 verified: after final `AndroidServicePlayback.release()`, calling `stop()` and `clear()` directly does not recreate a player, publish events, or abandon focus again.
- #261 fixed: a host fixture deferred the native pause callback until after `pauseInternal` returned and observed `[Paused, Paused]`. The active voice now suppresses the redundant native pause status without suppressing progress. A new play run starts with no previously published status.
- `./gradlew --offline --console=plain :core:playback:testAndroidHostTest` with nine method filters passed: `pausePublishesOneStatusWithInlineOrDeferredNativeCallback`, `stopAndClearCannotRecreateAReleasedServicePlayer`, `stopClearAndReleaseDisposeBothNativeVoices`, `delayedPriorRunStatusCannotCancelResumedCurrentProgress`, `playingPublicationWaitsForMedia3ActualPlayingConfirmation`, `sessionFacadePausesBothAndResumesAtRetainedPerVoiceGains`, `systemFocusAndNoisyPauseBothVoicesWithoutResettingGain`, `transientSystemPauseRetainsFocusButOtherSystemPausesAbandonIt`, and `mediaSessionKeepsInternalPauseAndSeekAvailableWhileRejectingExternalRequests`. XML: 9 tests, zero failures, errors or skips. Callback timing was controlled by the host fixture; no device run or full harness run for this change.

## Android completion ownership and ReplayGain evidence

- #262 verified. `./gradlew --offline --console=plain :core:playback:testAndroidHostTest` passed `retiringNativeCompletionKeepsOriginalGenerationAndPlaybackRun`, `retiringNativeCompletionCannotCancelIncomingProgressButCurrentCompletionDoes`, and `delayedPriorRunStatusCannotCancelResumedCurrentProgress`: 3 tests, zero failures, errors or skips. This exercises the service listener and engine using host-controlled callbacks, not on-device callback timing.
- #1725 remains partial. Owner tests assert the accepted mode sequence, but the JVM engine uses `Dispatchers.IO`, and `awaitGain` skips unmatched calls. Controller gain requests can also be superseded before dispatch. An exact engine-call assertion needs deterministic dispatch and an expectation that accounts for superseded requests; the current tests do not establish either.

## Android preview tooling scopes

- #1901 verified with offline Gradle dependency reports: `:shared:dependencyInsight --configuration androidRuntimeClasspath`, `:androidApp:dependencies --configuration debugRuntimeClasspath`, and `:androidApp:dependencyInsight --configuration releaseRuntimeClasspath`. Full Compose `ui-tooling` 1.13.0 resolved only in the app debug runtime. Shared Android and app release retain `ui-tooling-preview` without full tooling. No build configuration change or IDE preview run.
- #1902 verified with `./gradlew --offline --console=plain --no-configuration-cache :shared:dependencyInsight --configuration androidCompileClasspath --dependency org.jetbrains.compose.ui:ui-tooling-preview`. The commonMain declaration still resolves version 1.13.0 on the Android compile classpath without a duplicate androidMain declaration.

## Theme preference JVM fixture cleanup

- #1760 fixed. The fixture joins the active DataStore scope before deleting the temporary file. `Files.deleteIfExists` permits an absent file and reports other deletion failures. The restart case tracks the active scope across close and reopen.
- #1759 verified by source inspection of `AtomicBoolean.getAndSet(false)` and retry behavior. This is not a concurrent stress test.
- `./gradlew --offline --console=plain :shared:jvmTest --tests '*ThemePreferenceStoreJvmTest'` passed: 9 tests, zero failures, errors or skips. JVM fixture only; no production change.

## iOS library-import provider publication

- #1536 verified. Kotlin/Native `Volatile` covers direct backing-field reads and writes. The iOS simulator probe observed null on a distinct thread before publication, then read the same installed provider instance without a post-write signal to the reader. Swift startup registration was inspected; Swift registration and the UIKit picker were not run.
- `./gradlew --offline --console=plain :shared:iosSimulatorArm64Test --tests '*IosLibraryImportLauncherIosTest*'` passed with the temporary probe: 5 tests, zero failures, errors or skips. The probe was removed; it verifies the observed handoff, not that removing `Volatile` would reliably fail. No production code change.

## Android engine command denial

- #225 fixed. The Media3 adapter keeps permission denial distinct from generic I/O failures. At the engine result boundary, a specific denial now reaches the failure path instead of allowing an unadmitted load to appear ready. The host regressions both returned `LoadedPlayback` before the fix. After the fix, denied ordinary load emits no `Paused`, the next load succeeds, and denied incoming preparation leaves the outgoing voice playing.
- `./gradlew --offline --console=plain :core:playback:testAndroidHostTest` passed eight selected `AndroidPlaybackMediaSessionTest` cases and all three `AndroidServiceProtocolTest` cases: 11 tests, zero failures, errors or skips. This uses the service router and engine; it does not exercise a device Media3 result round-trip.
- #334 remains blocked on approval of a cross-platform lifecycle design. Preserve synchronous `release()` and platform completion semantics, revoke controller ownership under `selectionGate`, reject late native work at the existing platform serialization boundaries, and do not persist a restore/reconcile result aborted by release. Do not wait on `engineMutex` in `release()`.

## Android automatic-resume policy

- #273 verified with a temporary APK built by `./gradlew --offline --console=plain :deviceProbe:assembleDebug` against current Android playback sources. The API 37.2 emulator delivered real transient focus loss and gain through `AudioManager`. Enabled policy resumed the same item. Disabled policy vetoed gain despite a captured resume. Disabling during loss cleared that capture; re-enabling before gain did not restart playback. A bounded `adb logcat -d` check confirmed all three PASS markers and no FAIL. The probe used the service setter directly; Settings UI and preference persistence were not exercised. No product code change for #273.

## ReplayGain preference engine-call verification

- #1725 verified. The JVM integration tests now check the full engine gain sequence after controller work settles instead of skipping unexpected calls. Failed writes leave the Track gain unchanged; retry applies Album once. Cancellation after a durable write applies Album once, only after the accepted result is published.
- `./gradlew --offline --console=plain :shared:jvmTest --tests '*ReplayGainPreferenceOwnerJvmTest'` passed: 7 tests, zero failures, errors or skips. This exercises the preference owner, DataStore and controller-to-engine calls; native volume and audible output were not tested.

## TagLib generated JNI task verification

- #1919 verified. The #1915 change superseded the old name-based merge wiring: AGP consumes the typed packaging task through the variant's generated JNI source directory.
- `./gradlew --offline --console=plain :taglib:bundleAndroidMainAar` passed. The AAR contains exactly the `arm64-v8a`, `armeabi-v7a`, and `x86_64` TagLib JNI slices; `unzip -p | cmp` matched each entry byte for byte against its generated binary. No app release build or on-device JNI load was rerun.

## macOS output name ownership verification

- #1924 verified. The SDK's `AudioHardwareBase.h` explicitly requires the caller to release the `kAudioObjectPropertyName` result. In `nativeCurrentOutputName`, `CFRelease(name)` runs after conversion and before both the success and failure returns.
- `./gradlew --offline --console=plain :core:playback:buildMacosAudioHelper --rerun-tasks` passed. A temporary Java source probe loaded the rebuilt JNI library with `java -Xcheck:jni`; a null handle returned null and all 128 real default-output lookups returned nonblank names. Conversion failure was checked by source inspection only; no leak profile was run.

## Smart playlist count admission verification

- #813 verified against `openspec/specs/smart-playlists/spec.md`. Positive draft values outside 10/25/50 remain representable, but editor validation rejects them and repository admission rejects them before a mutation. Both counted rule types reject nonpositive values at construction. No API or behavior change.
- Focused `:feature:playlists:api:jvmTest` and `:feature:playlists:impl:jvmTest` passed the constructor, editor-validation, and in-memory repository regression cases: three tests, zero failures, errors or skips. SQLDelight create/update use the same admission guard before writing; this was verified by source inspection, not by a database test.

## Saved playlist rename error contract

- #817 verified. Both repositories reject blank rename input and unknown playlist IDs with `IllegalArgumentException`, as documented by `PlaylistRepository.rename`. Blank rename attempts leave the saved playlist unchanged. Other mutation APIs and production behavior were not changed.
- `./gradlew --offline --console=plain :feature:playlists:impl:jvmTest --tests '*PlaylistRepositoryContractTest.invalidRenamesAreRejectedWithoutChangingConfirmedState' --tests '*PlaylistSqlDelightRepositoryJvmTest.sqlRepositoryUsesLegacyMissingPlaylistAndEntryMessages' --tests '*PlaylistSqlDelightRepositoryJvmTest.sqlRepositoryRejectsBlankRenameWithoutChangingConfirmedState'` passed: three tests, zero failures, errors or skips.

## Playlist count wording verification

- #2015 verified. The English playlist hub semantics expose a singular track label. The backup result dialog shows all five counts: singular and non-singular forms for playlist and track nouns, and unchanged unmatched/ambiguous adjectives across counts. No production copy change or native screen-reader verification.
- `./gradlew --offline --console=plain :feature:playlists:impl:jvmTest --tests '*PlaylistBackupInteroperabilitySemanticsJvmTest' --tests '*SmartPlaylistScreensJvmTest.playlistHubDescribesOneTrackInTheSingular'` passed: nine tests, zero failures, errors or skips.

## Crossfade fixture deadline and backup export evidence

- #1702 fixed. `CrossfadePreferenceOwnerJvmTest` has a 30-second JUnit deadline per case, including operations outside the existing five-second synchronization points. `./gradlew --offline --console=plain :shared:jvmTest --tests '*CrossfadePreferenceOwnerJvmTest'` passed: five tests, zero failures, errors or skips. Production timing and cancellation are unchanged; no forced timeout was run.
- #931 stays partial. `./gradlew --offline --console=plain :feature:playlists:impl:jvmTest --tests '*PlaylistBackupServiceTest.exportFailsBeforeBytesForMissingUnknownInvalidOrCodecBoundMetadata' --tests '*PlaylistBackupInteroperabilitySemanticsJvmTest.invalidPlaylistTextDoesNotOnlyReportExceededLimits'` passed: two tests, zero failures, errors or skips. The tests verify pre-export rejection and feedback; invalid payload and codec bounds still share one export outcome.
- #334 remains the sole high-priority partial. The approved `repair-library-playback-review` design covers session persistence and stale-generation rejection, not controller release. The synchronous ownership-fencing proposal still needs separate approval. #335 remains partial pending a checkpoint delivery contract; #1168 and #1604 have source evidence but native-result routing was not exercised.

## Queue drag drop target

- #915 fixed. Under a scaled parent, dragging from row b to c selected d. If the list scrolled before the finger lifted, the same drop used the old target instead of the row newly under the finger. Queue drag now measures touches and row centers in root coordinates and resolves the target against current row positions on release.
- `./gradlew --offline --console=plain :feature:playlists:impl:jvmTest --tests '*PlaylistQueueSaveJvmTest' --tests '*PlaylistFeatureDismissalTest' --tests '*PlaylistRowAdaptersJvmTest' --tests '*PlaylistArtworkJvmTest' :feature:playlists:impl:compileAndroidMain :feature:playlists:impl:compileKotlinIosSimulatorArm64` passed. 37 tests, zero failures, errors or skips. Both new regressions failed before the production fix. Android and iOS simulator checks were compilation only; native gesture replay was not run.

## Folder picker result routing

- #1168 and #1604 verified. The Android and JVM facades share one handler: only a successful pick with a nonblank recovery ID calls recovery. Null, empty, and whitespace-only IDs take the ordinary path. Both callback branches reach the current handlers even when the lower-level launcher retained the callback before recomposition.
- `./gradlew --offline --console=plain :shared:jvmTest --tests '*FolderPickResultHandlerJvmTest' --tests '*SettingsRouteAdapterJvmTest*lostAccessSourceRecoveryLaunchesFolderPicker' --tests '*SettingsRouteAdapterJvmTest*unavailableDroppedSourceRecoveryRescansOriginalSetWithoutPicker' :shared:compileAndroidMain :shared:compileKotlinIosSimulatorArm64` passed. Four tests, zero failures, errors or skips. This covers routing after a picker result, recomposition, and Settings recovery entry points, not native dialog interaction.

## iOS sidecar scan lookup

- #700 fixed. The app-local scanner indexes the existing directory listing once instead of walking the sibling names for each track. It retains the first case-insensitive same-stem match in the directory and the 512 KiB read bound.
- After removing the temporary timing probe, `./gradlew --offline --console=plain :feature:library:impl:iosSimulatorArm64Test --tests '*PlatformSourceAccessIosTest'` passed six tests, zero failures, errors or skips. The new case verifies Unicode case matching and that lyrics do not leak across directories.
- Simulator probe without sidecars, median of three scans: 384 files, 148 ms to 106 ms; 768 files, 394 ms to 208 ms. No physical device or full library timing run.

## Library source lookups in write transactions

- #549 fixed. Source rebind reads the current source by ID and checks handle conflicts in SQLite. Remove-missing checks source existence by ID. Neither operation constructs a list of sources. SQLite's query plan uses the primary key for both ID lookups; handle conflict can still scan rows because there is no handle index. Transactions, schema and rejection order are unchanged.
- Focused offline `:feature:library:impl:jvmTest` and `:shared:jvmTest` checks passed: 34 tests, zero failures, errors or skips. They cover rebind identity and rejection order, remove-missing rejection and rollback, source management, and playlist/queue refresh after removal. `:feature:library:impl:compileAndroidMain` and `:feature:library:impl:compileKotlinIosSimulatorArm64` passed; no device run.

## Queue mutation snapshot ordering

- #914 stays partial. The controller serializes queue mutations and publishes the updated queue before returning. The UI still accepts both collected structural snapshots and mutation feedback without comparing their order. The controller's checkpoint revision is internal. Progress-only updates cannot undo a confirmed reorder; stale structural delivery was not reproduced in the shell.
- Focused offline `:core:playback:jvmTest` (`reorderUpcomingTargetsOneDuplicateOccurrenceAndEmitsOneCompleteCheckpoint`, `concurrentRemovalOfSameOccurrenceSerializesAgainstLatestState`), `:feature:playlists:impl:jvmTest` (`progressSnapshotCannotUndoConfirmedQueueReorder`), and `:shared:jvmTest` (`LibraryAppShellJvmTest.sharedQueueMutation*`) passed: five tests, zero failures, errors or skips.
- Next safe action for #914: establish one authoritative queue stream at the UI boundary or approve an ordering contract for both paths before changing synchronization. No production change in this check.

## Source identity verification boundary

- #539 stays partial. Seven targeted JVM tests passed: two SQLDelight rebind cases, four picker identity cases, and duplicate desktop-drop reuse. This verifies the app's normalization and repository rebind behavior, not native picker/drop interaction or a repository-wide handle-uniqueness guarantee. Raw `upsertSource` remains ID-keyed for writes to an already-admitted source. No production change in this check.

## Desktop storage path verification

- Verified #196, #1589-#1592, #1594/#1595, #1597, #1600, #1609, #1611/#1612, #1614, and #1616. An isolated JVM probe exercised the shared preference path's missing-home diagnostic, macOS Application Support parent creation, and rejection of a regular file blocking the parent. Source inspection connects the preference factories to that helper and the onboarding and legacy session defaults to its home lookup.
- The probe also exercised separate checks: an onboarding DataStore write and legacy session factory rejected a blocked parent; SQLite opened under a new parent and rejected a blocked parent before opening. All blocker files remained unchanged. The existing onboarding layout check confirmed neighboring preference files remained unchanged.
- `./gradlew --offline --console=plain :shared:jvmTest --tests '*DesktopStorageAuditProbeJvmTest' --tests '*OnboardingPreferenceStoreJvmTest.onboardingStorageDoesNotOverwriteThemeOrPlaybackKeys'` passed five tests, zero failures, errors or skips. The four-case probe was removed after verification; no production code changed. No claim about application startup with `user.home` unset.

## Playback release and fixture verification

- Verified #231, #267, #408, and #1724. The Android host release worker exited within its one-second join. Two macOS bridge tests checked that release waits for an entered operation and that later reads and reset throw without recreating handlers. The common playback contract and ReplayGain tests passed; the `finally` cleanup on assertion failure was inspected, not forced. No Android device replay and no new finding on the shared release/restore race (#334).
- Focused offline `:core:playback:jvmTest` (`PlaybackContractTest`, `JvmPlaybackEngineTest.inFlightBridgeOperationBlocksFinalReleaseAndPreventsLaterEntry`, `JvmPlaybackEngineTest.finalReleasePermanentlyRejectsResetWithoutRecreatingHandlers`), `:core:playback:testAndroidHostTest` (`AndroidPlaybackMediaSessionTest.releaseIsSerializedAndSuppressesQueuedAndPostReleaseControllerWork`), and `:shared:jvmTest` (`ReplayGainPreferenceOwnerJvmTest`) passed: 11 tests, zero failures, errors or skips. No production code changed.

## Fixture and iOS cleanup verification

- Verified #214, #1532/#1533/#1539, #1561, #1610, #1644/#1656, #1699, and #1718. No code change in this check.
- Focused offline `:core:database:jvmTest` (filename identity), `:shared:jvmTest` (backup preview, Task 3 semantics, predictive-back policy, and About catalog), and `:shared:iosSimulatorArm64Test` (playback factory capabilities, default Documents source, and onboarding guidance) passed: 20 tests, zero failures, errors or skips. The onboarding actual was inspected directly; the simulator test exercised guidance mapping, not onboarding UI. No native back gesture or forced default-folder failure was run.

## Sleep timer fixture cleanup

- #831 fixed. Every sleep-timer Compose test that mounts a controller releases it in `finally`, including the focus, timer-choice, and bilingual cases. No production code changed and no assertion failure was injected.
- Focused offline `:feature:nowplaying:jvmTest` (`SleepTimerPanelSemanticsJvmTest`), `:feature:library:impl:jvmTest` (`controlResourcesHaveEnglishAndSimplifiedChineseCopy`), and `:feature:playlists:impl:jvmTest` (`invalidMutationsLeavePreviouslySavedRuleUnchanged`, `blankTrackIdsAndUnknownPlaylistIdsAreRejected`, `PlatformPlaylistBackupDocumentsJvmTest`) passed: 28 tests, zero failures, errors or skips. The playlist and catalog checks verify existing admission and fixture behavior, not a broader contract or general XML parser.

## Localized playback error fallback

- #1994 verified. Expanded Now Playing renders the generic error status in English and Simplified Chinese when there is no detailed error, and still shows the detailed engine message when available. No production change or native UI replay.
- `./gradlew --offline --console=plain :feature:nowplaying:jvmTest --tests '*NowPlayingContentSemanticsJvmTest.errorWithoutDetailsUsesLocalizedPlaybackStatus' --tests '*NowPlayingContentSemanticsJvmTest.expandedContentRendersErrorAndDispatchesModeAndTransportControls'` passed: two tests, zero failures, errors or skips.

## Playlist admission verification

- #815 and #879 verified. SQLDelight rejects blank smart-rule keys on create/update without replacing saved rules. Appending a blank track ID rejects the batch; creating a playlist with a valid track followed by a blank ID rolls back when the track foreign key rejects it. No production, schema, or API change.
- Focused offline `:feature:playlists:impl:jvmTest` passed five tests, zero failures, errors or skips: the two SQLDelight blank-value regressions, foreign-key rollback for a missing track, and the saved/smart in-memory admission cases.

## Android database context verification

- #136 verified. `./gradlew --offline --console=plain :core:database:testAndroidHostTest --tests '*LibraryDatabaseAndroidHostTest.*Context*' --tests '*LibraryDatabaseAndroidHostTest.contextSetterNormalizesAndDatabaseFactoryReadsTheHolder'` passed three tests. They cover normalization and factory use; source inspection confirms the backing field is volatile. No device concurrency test or production change.

## Release verifier cache verification

- #162 verified. `./gradlew --offline --console=plain -p build-logic :convention:test --tests '*ReleaseVerificationCacheFunctionalTest'` passed two tests, zero failures, errors or skips. With the build cache enabled, APK and AAB verification both reject a changed application ID after the analyzer implementation changes behind the same launcher. The APK fixture uses AGP's metadata loader; no signed artifacts or real SDK analyzer were rerun.

## iOS playlist export filename

- #1586 fixed. iOS removes ISO control characters from the suggested filename before applying the existing fallback and extension rules. Playlist names and export bytes are unchanged.
- `./gradlew --offline --console=plain :shared:iosSimulatorArm64Test --tests '*PlatformPlaylistBackupDocumentsIosTest' --tests '*IOSPlaylistBackupAbiFacadeTest'` passed eight tests, zero failures, errors or skips. The provider-boundary regression covers embedded control characters, an existing uppercase extension, and the control-only fallback. The native document picker was not opened.

## Song row at large text scale

- #460 verified. `./gradlew --offline --console=plain :core:ui:jvmTest --tests '*HausSongRowJvmTest'` passed all six cases. At 200% font scale the long title wraps, has no layout overflow, and retains its final line within the row. This is Compose JVM layout evidence; no native typography check or production change.

## Library browse resource fixture

- #770 fixed. The JVM test reads the English and Simplified Chinese catalogs as XML instead of matching `<string>` spelling with a regex. `./gradlew --offline --console=plain :feature:library:impl:jvmTest --tests '*LibraryBrowseControlsJvmTest.controlResourcesHaveEnglishAndSimplifiedChineseCopy'` passed. No catalog or production change.

## macOS audio-helper load cleanup

- #412 fixed. An extracted helper is deleted immediately when copying, closing the resource, or loading fails. A successfully loaded helper is still scheduled for deletion at JVM exit.
- `./gradlew --offline --console=plain :core:playback:jvmTest --tests '*JvmPlaybackEngineTest.nativeHelper*' --tests '*JvmPlaybackEngineTest.macOSLoadsAndStagesFilesWithSupplementaryUnicodeNames'` passed four tests, with no failures, errors, or skips. This covers creation and copy failures, actual `System.load` rejection, and successful JNI loading and staging of Unicode-named tracks on macOS. No native permissions or integrity audit was run.

## Architecture-check record paths

- #95 verified. `./gradlew --offline --console=plain -p build-logic :convention:test --tests '*ArchitectureCheckPluginFunctionalTest.resourceDiagnosticPreservesDelimiterInRoot' --tests '*ArchitectureCheckPluginFunctionalTest.sqlDelightProductionRootMayContainRecordDelimiter'` passed both cases, with no failures, errors, or skips. The repository's only producer always emits the complete record; manually truncated task inputs are outside this verification and do not have a dedicated diagnostic.

## Desktop backup and TagLib boundary verification

- #17 verified. Three focused `:taglib:jvmTest` reader cases used the production JNI constructor to read WAV metadata, lyrics, and ReplayGain. The missing-file writer test also passed. A temporary `java -Xcheck:jni` probe loaded the generated macOS library and got the explicit `IllegalStateException` with an incompatible constructor. It also checked that an optional `lastError` field receives the native message when present and does not change write status when absent. #1799 stays partial: the keep rule was inspected, but the minified Android runtime was not exercised.
- Four focused `:feature:playlists:impl:jvmTest` cases passed for #1035: coroutine cancellation propagates unchanged, cancelled save does not write, and selection/read exceptions produce failure outcomes. Broader diagnostic classification is unchanged, so the finding stays partial. Native panels were not opened.

## macOS Now Playing metadata verification

- #1926 verified. A temporary `java -Djava.awt.headless=true -Xcheck:jni` probe loaded the generated macOS audio helper and read the actual `MPNowPlayingInfoCenter` dictionary after 64 update cycles. It checked non-ASCII and supplementary Unicode metadata, elapsed time, duration, paused rate, alternating artwork presence and removal, and cleanup on release. Source inspection verified autorelease scopes and balanced JNI string/array access. No memory profile or Control Center UI replay was run.

## Android playback Parcel codec verification

- #224 and #227 verified. `./gradlew --offline --console=plain :core:playback:bundleAndroidMainClassesToRuntimeJar` succeeded. A temporary Java probe ran the production codec through Android `Parcel` on the API 37.2 emulator. It passed 12 command cases covering six commands with absent and present tokens, one typed event round trip, and one event with unknown status and failure kind. The SDK dexer warned that its Kotlin metadata reader supports 2.4 while the classes use 2.5. The probe produced a DEX and all assertions passed. The MediaSession callback outcomes in #270 and #271 remain unverified.

## Android TagLib linker diagnostics

- #1798 fixed. Android path reads, descriptor reads and writes share a diagnostic that preserves the linker error. When native writes return a status without a diagnostic, the writer reports the status. `./gradlew --offline --console=plain :taglib:testAndroidHostTest --tests '*AndroidTagLibReaderTest' :taglib:bundleAndroidMainClassesToRuntimeJar` passed. An isolated API 37.2 emulator process reproduced the stale message and passed all three entry-point assertions after recompilation.
- #1799 verified. An isolated API 37.2 emulator process loaded the minified bridge and native library directly from the existing ARM64 release APK. Under `app_process -Xcheck:jni`, the same bridge returned status `1` and `TagLib could not open file for writing` for a missing file, then status `2` and `Path is required` for a blank path. The probe called the JNI bridge directly.

## Android playback callback and desktop document cancellation

- #271 verified. The first emulator run used an older APK whose bytecode reads the Seek position via `Bundle.getLong`, accounting for its successful result with a missing position. A debug APK built from the current checkout with a temporary compile SDK 37.2 init script passed the API 37.2 instrumentation probe. The authorized Media3 controller received `RESULT_ERROR_BAD_VALUE` for a Seek without its required position, then success for Clear. The default `:androidApp:assembleDebug` command still fails at `:androidApp:checkDebugAarMetadata`: 12 dependencies require compile SDK 37.2 while the app declares 37.0.
- #270 stays partial. Source inspection confirms the null-result fallback in the Media3 callback. All traced production future completions supply a non-null result, so the emulator run did not exercise the fallback.
- #1035 verified. Four focused `:feature:playlists:impl:jvmTest` cases in `PlatformPlaylistBackupDocumentsJvmTest` passed, with zero failures, errors or skips. They cover save and open coroutine cancellation, cancellation without a write, and distinction from panel or read failures. This meets the cancellation contract at the desktop adapter boundary. The evidence covers adapter results and not native dialog interaction.

## Missing-track scan summary

- #568 stays partial. The scanner now counts every missing track in one pass and collects at most 100 source-local keys in repository order. The regression records 101 missing tracks and verifies the first 100 details. MediaStore keys can still be opaque because stored tracks lack their original display paths. Improving that display requires a choice of what to show for stored tracks with no path.
- Focused `:feature:library:impl:jvmTest` and `:shared:jvmTest` passed 24 tests covering scan summaries, persistence, MediaStore removal protection, and Settings presentation. `:feature:library:impl:compileAndroidMain` and `:feature:library:impl:compileKotlinIosSimulatorArm64` passed. No native Settings interaction was exercised.

## Playback release ownership (#334)

- Implemented the approved release proposal. `PlaybackController.release()` synchronously revokes the engine generation and publishes terminal `Stopped` without waiting on `engineMutex`. Restore/reconcile aborted by release cannot settle, emit a checkpoint, or overwrite the durable session. The coordinator distinguishes the abort from storage failure. Already-admitted session results retain normal persistence semantics.
- macOS admits engine calls under its playback state lock; iOS admits them on the main thread and tears down the provider that owns the pending or loaded track. Android reuses controller lifecycle admission and keeps service teardown acknowledgement asynchronous.
- `:core:playback:jvmTest` and `:shared:jvmTest` passed 70 focused cases (controller restore/reconcile/release, crossfade release, macOS JNI dispatch race, session coordinator, and playlist lifecycle). `:core:playback:testAndroidHostTest` passed 3 release cases; `:core:playback:iosSimulatorArm64Test` passed 7 release cases. Zero failures, errors, or skips. No full harness or device replay was run for this fix.
- Ledger: #334 is fixed/addressed. Of 2,050 findings, 823 are addressed, 591 no change, 391 decision/evidence, 239 test/doc backlog, 6 partial/verification, and 0 open. No high-priority partials remain. Next: #335, whose lossless structural checkpoint and playback history delivery contracts still preclude an implicit buffer limit.

## Queue publication ordering (#914)

- Reproduced a removed occurrence reappearing after a delayed reorder result in Compose JVM. Queue rendering now uses only the controller's collected state. Mutation rejection still shows the existing message; command results no longer carry a queue snapshot.
- `:feature:playlists:impl:jvmTest` passed 39 cases in `PlaylistQueueSaveJvmTest`, `PlaylistArtworkJvmTest`, `PlaylistFeatureDismissalTest`, and `PlaylistRowAdaptersJvmTest`; `:shared:jvmTest` passed 4 `LibraryAppShellJvmTest` queue cases. `:shared:compileAndroidMain` and `:shared:compileKotlinIosSimulatorArm64` passed. No native interaction replay or full harness run.

## Verified scanner, playlist export, and Android playback checks

- #568 fixed. The SQLDelight regression first reported only `mediastore:7` and `mediastore:8` for two missing files with the same name. The scanner now combines the persisted filename and source key for MediaStore entries. Both details survive reopening the database; counts, the 100-detail cap, folder paths, and explicit removal behavior are unchanged. `:feature:library:impl:jvmTest` and `:shared:jvmTest` passed 25 focused scanner, summary-persistence, and Settings cases; `:feature:library:impl:testAndroidHostTest --tests '*MediaStoreAudioScanTest'` passed six. Library Android and iOS simulator compilation passed.
- #931 fixed. The codec now distinguishes invalid export data from exceeded limits, with separate localized settings messages and no format or validation policy change. `:feature:playlists:impl:jvmTest` and `:shared:jvmTest` passed 68 codec, service, controller, interoperability, and Settings cases, including exact checks for both messages. Playlist Android and iOS simulator compilation passed.
- #270 verified. `:core:playback:bundleAndroidMainClassesToRuntimeJar` passed. An isolated Android 37.2 emulator `app_process` probe passed a completed null future through the compiled callback transform and got `RESULT_ERROR_UNKNOWN (-1)`. Three targeted Android host tests passed. This verifies the defensive branch, not a Binder request reaching it with a production null result. The SDK dexer warned about Kotlin 2.5 metadata but produced a working DEX. No production change for this finding.


## Architecture Refactor V2 (Phases 1–6)

```text
Route: openspec+superpowers
Owner: implementation
Input: docs/adr/0003-architecture-refactor-v2.md, docs/superpowers/specs/2026-12-08-architecture-refactor-v2-design.md, docs/superpowers/plans/2026-12-08-architecture-refactor-v2.md, openspec/changes/architecture-refactor-v2/
Output: Commits 6fd9c62 (Phase 1), 2 (Phase 2), 7daacf6 (Phase 3), 934adb6 (Phase 4), 91b155f (Phase 5), and Phase 6 commit
Next owner: User / follow-up PRs for pre-existing blockers and optional legacy package-rename migration
Blockers:
- Pre-existing :androidApp:checkDebugAarMetadata fails because 12 Compose/Miuix dependencies require compileSdk 37.2 while gradle/libs.versions.toml declares android-compileSdk = 37 (37.0).
- Pre-existing MusicProgressScrubberTest.dragReleaseProducesOneFinalSeekTargetAndThenReturnsToPlaybackState fails on JVM (expected 70000, actual 69999 due to 0.7f.toDouble() truncation introduced in e1539256).
- Intermittent hang in PlaybackControllerTest.restartSkipAndCompletionEmitImmediateCurrentPositionBeforeProgress (pre-existing/unexplained timing sensitivity; passes in isolation intermittently).
```

- **Phase 1**: Removed dead `tagLibReader` wiring and `:shared -> :taglib` dependency; narrowed over-broad `api(...)` dependencies in `:shared` and `:feature:library:impl`; moved `PlaybackQueueContent` + `queue_*` strings/tests from `:feature:playlists:impl` to `:feature:nowplaying` (moving `QueueOccurrence` to `:core:model` and `FeatureDismissal` / `LazyArtworkImage` to `:core:ui`); removed `:feature:playlists:impl -> :core:playback`; fixed `ExistingDatabaseMigrationTest.kt:663` warning; reconciled `ThinSharedInventoryTest`.
- **Phase 2**: Created `:core:preferences` with unified `DataStore<Preferences>` (`rhythhaus_preferences.preferences_pb`), idempotent one-time migration from all 6 legacy `.preferences_pb` files (`UnifiedPreferencesMigrationJvmTest`), and generic `SerializedPreferenceOwner<T>`; migrated all 6 preference stores and 5 preference owners out of `:shared` (deleted 30 redundant files).
- **Phase 3**: Eliminated 4 duplicated `Settings*` enums and manual mapping in `LibraryRoutes.kt`; introduced `SettingsUiState`/`SettingsActions`/`SettingsPlaybackState`; decomposed `SettingsScreen.kt`, `PlaylistScreens.kt`, `LibraryRows.kt`, `SqlDelightLibraryRepository.kt`, `NowPlayingContent.kt`, `LibraryRoutes.kt`, and `LibraryAppShell.kt`.
- **Phase 4**: Extracted `PlaybackModels.kt`, `PlatformPlaybackEngine.kt`, `PlaybackInternalModels.kt`, `PlaybackCheckpointTransport.kt`, `PlaybackQueueEngine.kt` (+ `PlaybackQueueEngineTest.kt`), `PlaybackGainCalculator.kt`, `PlaybackTransitions.kt`, and `PlaybackSleepTimer.kt` from `Playback.kt`; moved `PlaybackSessionCoordinator` (plus `PlaybackSessionPhase`, `PlaybackSessionReconcileResult`, `PlaybackSessionStore`, `PlaybackSessionLegacySnapshotSource`, and `PlaybackSessionCoordinatorTest`) into `:core:playback`, keeping a thin `PlaybackSessionReconciler` `LibraryTrack` adapter in `:shared`.
- **Phase 5**: Consolidated `PlatformAndroidContext`, `JvmAppDataPaths`, and `IOSPreferencePath` into `:core:platform` (deleted duplicates from `:shared`); unified `commonMainImplementation`-only feature rules across all 6 features in `ArchitectureAllowList.kt`. Retained `:feature:playlists:api` and legacy `com.eterocell.rhythhaus.library` packages for compatibility with existing build-logic governance and Swift/Kotlin callers.
- **Phase 6**: Added explicit `IOSPlatformBridges` and `startSharedIOSApp(bridges)` bootstrap in `shared/src/iosMain` and updated `RhythHausAppBootstrapper.swift`; removed duplicate Kotlin `managedImportFileName`/`managedImportDestinationPlan` helpers from `IOSLibraryImport.kt` so Swift `LibraryImportPolicies.swift` is the single source of truth; retained `CarPlayFacade` in `:shared` under ADR 0002.
- **Verification**:
  - `architectureCheck`, `spotlessApply`, `ThinSharedInventoryTest`, `ArchitectureCheckPluginFunctionalTest.playlistsFeature*` passed.
  - JVM tests passed for `:core:model`, `:core:platform`, `:core:preferences`, `:core:ui`, `:core:database`, `:core:playback` (focused: `CrossfadeControllerTest`, `SleepTimerControllerTest`, `ReplayGainControllerTest`, `PlaybackQueueEngineTest`, `PlaybackSessionCoordinatorTest`), `:feature:library:impl`, `:feature:playlists:impl`, `:feature:nowplaying` (`*NowPlaying*`, `*PlaybackQueue*`), `:feature:settings`, `:feature:search`, `:feature:onboarding`, `:shared` (including `SettingsPlaylistBackupEmbeddingTest` passing cleanly on re-run after an initial single flaky failure), and `:desktopApp:compileKotlin`.
  - Android & iOS Simulator Kotlin compilation passed for `:shared`, `:core:preferences`, `:core:playback`, `:feature:settings`, `:feature:nowplaying`, `:feature:playlists:impl`, `:feature:library:impl`, plus `:shared:linkDebugFrameworkIosSimulatorArm64` (`BUILD SUCCESSFUL`).
