# Architecture Refactor V2 — Design Specification

Date: 2026-12-08  
Status: Approved (User directive: "Plan and do all")  
ADR: `docs/adr/0003-architecture-refactor-v2.md`  
OpenSpec Change: `openspec/changes/architecture-refactor-v2/`

## Goal

Refactor RhythHaus across six incremental, behavior-preserving phases to eliminate structural bottlenecks identified during the full architecture audit:
- Dead dependencies and leaky `api(...)` compile surfaces
- Misplaced playback queue UI inside `:feature:playlists:impl`
- 30-file / 7-DataStore / 5-copy-pasted `*PreferenceOwner` duplication in `:shared`
- 40–83 parameter prop-drilling, 6 `*SharedLabels` adapters, 4 duplicated Settings enums, and 1,000–2,400 LOC monolithic feature screens
- 3,914-LOC `PlaybackController` god class and split session ownership across `:core:playback` and `:shared`
- Unused `:feature:playlists:api` split, under-scoped `:core:platform`, split Kotlin packages, and ad-hoc KSP exemptions
- Implicit global mutable iOS bridge singletons, Kotlin/Swift import-policy duplication, and CarPlay living in `shared/commonMain`

## Non-Goals

- Changing user-facing product behavior, UI visuals, or playback semantics.
- Breaking persisted SQLDelight databases or losing existing user preferences on upgrade.
- Adding Windows/Linux packaging or unsupported targets.

## Phase Designs

### Phase 1: Boundary Hygiene & Queue Ownership
1. **Dead `tagLibReader` removal:** Remove `tagLibReader` from `App.kt`, `AppLibraryContentHost.kt`, `LibraryAppShell.kt`, `NowPlayingScreen.kt`, and `LibraryAppShellJvmTest.kt`. Drop `implementation(projects.taglib)` from `shared/build.gradle.kts` (`commonMain`) and remove `":taglib"` from `ArchitectureAllowList` for `:shared`. Keep `TagLibReader` Koin ownership inside `:feature:library:impl`.
2. **Narrow `api(...)` edges:** Replace unnecessary `api(...)` project dependencies with `implementation(...)` across `:feature:library:impl`, `:feature:playlists:impl`, `:feature:nowplaying`, `:feature:settings`, and `:shared` wherever consumer code does not require transitive compile visibility.
3. **Move `PlaybackQueueContent` to `:feature:nowplaying`:** Move `PlaybackQueueContent.kt`, `queue_*` string resources (`values/strings.xml`, `values-zh/strings.xml`), and queue unit/UI tests from `:feature:playlists:impl` to `:feature:nowplaying`. Preserve `onSaveAsPlaylist` callback so playlists and nowplaying stay decoupled. Remove `PlaybackQueueContent`'s `:core:playback` API exposure pressure from `:feature:playlists:impl`.
4. **Audit SQLDelight migration tests & fix `ThinSharedInventoryTest`:** Verify full SQLDelight migration chain (`1 -> 12`), fix redundant conversion warning in `ExistingDatabaseMigrationTest.kt:663`, and reconcile `ThinSharedInventoryTest` with current approved `:shared` files (and update it after each phase as `:shared` shrinks).

### Phase 2: Consolidated `:core:preferences`
1. Create `:core:preferences` (KMP: Android library, JVM, `iosArm64`, `iosSimulatorArm64`, `explicitApi()`).
2. Centralize platform preferences storage:
   - Single `PlatformPreferencesDirectory` / `createPreferencesDataStore(fileName)` helper using `JvmAppDataPaths` / `IOSPreferencePath` / Android `Context.filesDir`.
   - Unified `rhythhaus_preferences.preferences_pb` DataStore with **automatic idempotent one-time migration** reading keys from legacy files (`theme.preferences_pb`, `replaygain.preferences_pb`, `crossfade.preferences_pb`, `gapless.preferences_pb`, `automatic_resume.preferences_pb`, `onboarding.preferences_pb`) when present so existing user preferences are preserved seamlessly.
3. Provide one generic **`SerializedPreferenceOwner<T>`** capturing the exact `Mutex` + `NonCancellable` + `isBusy`/`saveFailed` + `restore()`/`select()` contract verified by all existing preference owner tests.
4. Move `GaplessPlaybackMode`, `AutomaticResumePolicy`, `ThemePreferenceState`, `OnboardingPreferenceStore`, and all preference stores/owners into `:core:preferences`, removing ~20+ boilerplate files from `:shared` while keeping thin Koin wiring in `:shared`.

### Phase 3: Feature State Holders, Shared UI Strings, & Screen Decomposition
1. **Shared UI strings in `:core:ui`:** Move genuinely cross-feature strings (`play`, `pause`, `cancel`, `delete`, `remove`, `save`, `close`, `album_artwork`, `track_artist_album_format`, `add_music_folder`, `folder_picker_unavailable`, `clear_library`, etc.) into `core/ui/src/commonMain/composeResources/` so features resolve them directly without `*SharedLabels` relay bags.
2. **Eliminate Settings enum mirroring & prop-drilling:** Allow `:feature:settings` to depend on `:core:preferences` and `:core:playback` value enums (or `:core:model` shared playback option enums) directly; delete `SettingsReplayGainMode`, `SettingsCrossfadeDuration`, `SettingsGaplessMode`, `SettingsAutomaticResumePolicy`, and `LibraryRoutes.kt`'s manual enum mapping.
3. **Cohesive state/action bundles & feature state holders:**
   - Replace 54-parameter `SettingsScreen` with `SettingsUiState` + `SettingsActions` + `SettingsStateHolder`.
   - Replace 83-parameter `LibraryRouteScreen` and 37-parameter `LibraryRouteContent` with cohesive route state/action contracts (`LibraryRouteHostState`, `LibraryRouteActions`, `LibraryHomeState`, `LibraryHomeActions`, `SearchRouteState`, `PlaylistRouteState`).
   - Decompose monolithic UI and repository files:
     - `SettingsScreen.kt` (2,378 LOC) → focused section files + reusable preference card component.
     - `PlaylistScreens.kt` (2,169 LOC) → dismissal, presentation, hub, detail, dialogs.
     - `LibraryRows.kt` (1,547 LOC) → track rows, browse controls, collection rows, scan panels.
     - `SqlDelightLibraryRepository.kt` (1,043 LOC) → extract `ScanSummaryCodec` and `ArtworkChunkStore`.
     - `NowPlayingContent.kt` (1,152 LOC) → compact/wide layouts, controls, lyrics panel.
     - `LibraryAppShell.kt` (2,068 LOC) → separate overlay/bottom-bar/route-transition helpers from shell coordination.

### Phase 4: Modular `:core:playback` & Unified Session Ownership
1. Decompose `core/playback/.../Playback.kt` (4,476 LOC) into focused, well-tested files/collaborators with explicit state ownership:
   - `PlaybackModels.kt` — public enums, data classes, `PlaybackState`, `PlaybackStarted`, `QueueMutationResult`.
   - `PlatformPlaybackEngine.kt` — `PlaybackEngineListener`, `LoadedPlayback`, `PlatformPlaybackEngine`, `FakePlaybackEngine`.
   - `PlaybackQueueEngine.kt` — pure immutable queue/occurrence/repeat/shuffle state transitions & navigation (lock-free).
   - `PlaybackGainCalculator.kt` — pure ReplayGain + sleep attenuation + crossfade gain computation.
   - `PlaybackSleepTimer.kt` — isolated sleep-timer state, timed & completion-count scheduling, fade calculation.
   - `PlaybackTransitions.kt` — isolated crossfade & gapless transition preparation, promotion, and tick loops.
   - `PlaybackCheckpointTransport.kt` — isolated checkpoint channel, conflated position slot, fence barrier, and lifecycle shutdown.
   - `PlaybackController.kt` — concise coordinator integrating these collaborators while preserving every public method, synchronous state invariant, and release safety guarantee.
2. Unify `PlaybackSessionCoordinator`, `PlaybackSessionStore`, `SqlDelightPlaybackSessionStore`, and `DataStorePlaybackSessionLegacySource` out of `:shared` into `:core:playback` (or `:core:session` — using a storage interface so `:core:playback` stays database-agnostic, with SQLDelight adapter in `:core:database` or `:core:session`), removing `shared/.../session/` completely.

### Phase 5: Rebalanced Modules, Disjoint Packages, & Stronger Governance
1. **Collapse `:feature:playlists:api` + `:feature:playlists:impl` -> `:feature:playlists`** (single feature module matching `:feature:nowplaying`, `:feature:search`, `:feature:settings`, `:feature:onboarding`).
2. **Strengthen `:core:platform`:** Move shared platform utilities (`JvmAppDataPaths`, `IOSPreferencePath`, `OwnershipLock`, platform dispatchers) into `:core:platform` and modernize `currentTimeMillis`/`uuid4` cleanly.
3. **Disjoint package roots:** Align Kotlin package roots across modules so no two modules claim overlapping production packages (preserving Android manifest/exported component classes and SQLDelight generated package cleanly).
4. **Upgrade governance checks:**
   - Enforce strictly disjoint `packageRoots` in `ArchitectureCheckTask`.
   - Fix `:feature:onboarding` allow-list inconsistency and require `commonMainImplementation` for all feature modules consumed by `:shared`.
   - Remove hardcoded symbol-name exemptions in `ArchitectureProcessorProvider.kt` and replace with clean structural rules.
   - Update `ThinSharedInventoryTest` to reflect the genuinely thin `:shared`.

### Phase 6: iOS Bridge Injection, Import Policy Deduplication, & CarPlay Extraction
1. **Explicit `IOSPlatformBridges` injection:** Replace global mutable singleton registration ordering (`IOSAudioPlayerBridge`, `IOSLibraryImportBridge`, `IOSPlaylistBackupDocumentBridge`) with a single `IOSPlatformBridges` container passed from `RhythHausAppBootstrapper.swift` into `startSharedApp(bridges)` -> Koin.
2. **Deduplicate iOS import policy:** Eliminate duplicated filename/destination/extension policy logic between `IOSLibraryImport.kt` and `LibraryImportPolicies.swift`, keeping one authoritative source of truth and updating both Kotlin and Swift tests.
3. **Extract `:feature:carplay`:** Move `CarPlayFacade.kt` (980 LOC) and its tests out of `:shared` into `:feature:carplay`, keeping iOS CarPlay export clean via `:shared` only where Swift requires it.

## Verification Strategy

After each phase:
- Run focused Gradle test suites for all touched modules (`jvmTest`, `testAndroidHostTest`, `iosSimulatorArm64Test` as applicable).
- Run `./gradlew architectureCheck :build-logic:convention:test --configuration-cache`.
- Run `./gradlew spotlessApply` and verify clean diff.
- Commit each verified phase with a semantic commit message.

At final completion:
- Run `./init.sh` (full JVM + Desktop compile + Android debug assemble + Xcode check + iOS simulator tests).
- Run `./gradlew check` / `architectureCheck` / `:build-logic:convention:test` / `spotlessCheck`.
- Run `xcodebuild` build/test check for `iosApp` if simulator is available.
- Update `docs/architecture.md`, `skills/kmp-architecture/SKILL.md`, `progress.md`, and `roadmap.md`.
