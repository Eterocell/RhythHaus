# Architecture Refactor V2 — Implementation Plan

Date: 2026-12-08  
Spec: `docs/superpowers/specs/2026-12-08-architecture-refactor-v2-design.md`  
ADR: `docs/adr/0003-architecture-refactor-v2.md`  
OpenSpec: `openspec/changes/architecture-refactor-v2/`

## Execution Order & Milestones

### Phase 1 — Boundary Hygiene, Queue Ownership & Inventory Fix
- **Task 1.1:** Remove dead `tagLibReader` wiring (`App.kt`, `AppLibraryContentHost.kt`, `LibraryAppShell.kt`, `NowPlayingScreen.kt`, `LibraryAppShellJvmTest.kt`), drop `implementation(projects.taglib)` from `shared/build.gradle.kts` (`commonMain`), and remove `":taglib"` from `ArchitectureAllowList` for `:shared`.
- **Task 1.2:** Narrow over-broad `api(projects.*)` edges to `implementation(projects.*)` in `:feature:library:impl`, `:feature:playlists:impl`, `:feature:nowplaying`, `:feature:settings`, and `:shared`.
- **Task 1.3:** Move `PlaybackQueueContent.kt`, `queue_*` string resources (English + Chinese), and queue tests from `:feature:playlists:impl` to `:feature:nowplaying`. Update callers in `:shared` and verify `:feature:playlists:impl` no longer exposes `PlaybackQueueContent`.
- **Task 1.4:** Fix redundant conversion warning in `ExistingDatabaseMigrationTest.kt`, audit SQLDelight migration coverage, and update `ThinSharedInventoryTest` to pass cleanly.
- **Verify & Commit:** `:core:database:jvmTest`, `:feature:nowplaying:jvmTest`, `:feature:playlists:impl:jvmTest`, `:feature:library:impl:jvmTest`, `:shared:jvmTest`, `:build-logic:convention:test`, `architectureCheck`, `spotlessApply` -> commit `refactor(arch): phase 1 boundary hygiene and queue ownership`.

### Phase 2 — Consolidated `:core:preferences` Module
- **Task 2.1:** Create `:core:preferences` (`settings.gradle.kts`, `build.gradle.kts`, `ArchitectureAllowList.kt`) with unified `PlatformPreferencesStore` (`androidMain`, `iosMain`, `jvmMain`) using one `rhythhaus_preferences.preferences_pb` DataStore + automatic one-time migration from legacy `.preferences_pb` files.
- **Task 2.2:** Implement generic `SerializedPreferenceOwner<T>` in `:core:preferences` with exact `Mutex` + `NonCancellable` + `isBusy`/`saveFailed` semantics.
- **Task 2.3:** Migrate `ReplayGain`, `Crossfade`, `Gapless`, `AutomaticResume`, `Theme`, and `Onboarding` preference stores/owners and shared value types (`GaplessPlaybackMode`, `AutomaticResumePolicy`, `ThemePreferenceState`) from `:shared` to `:core:preferences`.
- **Task 2.4:** Wire `:core:preferences` in `RhythHausDi.kt`, add migration + generic owner unit tests, update `ThinSharedInventoryTest`.
- **Verify & Commit:** `:core:preferences:jvmTest`, `:core:preferences:iosSimulatorArm64Test`, `:shared:jvmTest`, `:build-logic:convention:test`, `architectureCheck`, `spotlessApply` -> commit `refactor(preferences): phase 2 consolidate preferences into core:preferences`.

### Phase 3 — Feature State Holders, Shared UI Strings, & Monolithic File Decomposition
- **Task 3.1:** Move shared UI strings (`play`, `pause`, `cancel`, `remove`, `album_artwork`, etc.) into `:core:ui` Compose resources; eliminate `*SharedLabels` adapter structs across features.
- **Task 3.2:** Allow `:feature:settings` to use shared playback/preference value enums directly; remove `SettingsReplayGainMode`, `SettingsCrossfadeDuration`, `SettingsGaplessMode`, `SettingsAutomaticResumePolicy`, and manual mapping in `LibraryRoutes.kt`.
- **Task 3.3:** Introduce cohesive `SettingsUiState`/`SettingsActions` + `SettingsStateHolder` and split `SettingsScreen.kt` (2,378 LOC) into focused files.
- **Task 3.4:** Introduce cohesive route state/action bundles and feature route entry points to collapse 83-parameter `LibraryRouteScreen` / 40-parameter `LibraryHomeContent` / 37-parameter `LibraryRouteContent`, and split `LibraryAppShell.kt` (2,068 LOC).
- **Task 3.5:** Decompose `PlaylistScreens.kt` (2,169 LOC), `LibraryRows.kt` (1,547 LOC), `SqlDelightLibraryRepository.kt` (1,043 LOC), and `NowPlayingContent.kt` (1,152 LOC) into cohesive responsibility-focused files.
- **Verify & Commit:** All feature + `:core:ui` + `:shared` JVM tests, `:androidApp:assembleDebug`, `:desktopApp:compileKotlin`, `:build-logic:convention:test`, `architectureCheck`, `spotlessApply` -> commit `refactor(ui): phase 3 feature state holders, shared ui strings, and screen decomposition`.

### Phase 4 — Modular `:core:playback` & Unified Session Ownership
- **Task 4.1:** Extract `PlaybackModels.kt` and `PlatformPlaybackEngine.kt` from `Playback.kt`.
- **Task 4.2:** Extract pure, lock-free `PlaybackQueueEngine.kt` and `PlaybackGainCalculator.kt` with dedicated unit tests.
- **Task 4.3:** Extract `PlaybackSleepTimer.kt`, `PlaybackTransitions.kt` (crossfade + gapless), and `PlaybackCheckpointTransport.kt` from `PlaybackController`.
- **Task 4.4:** Slim `PlaybackController.kt` into a readable coordinator over the extracted collaborators while preserving 100% of existing public API and concurrency invariants.
- **Task 4.5:** Move `PlaybackSessionCoordinator` + `PlaybackSessionStore` + `SqlDelightPlaybackSessionStore` + `DataStorePlaybackSessionLegacySource` out of `:shared` into `:core:playback` (or `:core:session`) so `...session` is single-module owned.
- **Verify & Commit:** `:core:playback:jvmTest`, `:core:playback:testAndroidHostTest`, `:core:playback:iosSimulatorArm64Test`, `:shared:jvmTest`, `:build-logic:convention:test`, `architectureCheck`, `spotlessApply` -> commit `refactor(playback): phase 4 decompose PlaybackController and unify session ownership`.

### Phase 5 — Rebalanced Modules, Disjoint Packages, & Governance Upgrades
- **Task 5.1:** Collapse `:feature:playlists:api` + `:feature:playlists:impl` into `:feature:playlists`.
- **Task 5.2:** Move shared platform infra (`JvmAppDataPaths`, `IOSPreferencePath`, `OwnershipLock`, dispatchers) into `:core:platform`.
- **Task 5.3:** Align Kotlin packages to strictly disjoint module roots across `:core:*`, `:feature:*`, and `:shared`, updating imports, Koin modules, and tests cleanly.
- **Task 5.4:** Enforce strictly disjoint `packageRoots` and uniform `commonMainImplementation` feature rules in `ArchitectureCheckTask` / `ArchitectureAllowList`; remove hardcoded symbol exemptions in `ArchitectureProcessorProvider.kt`; update `build-logic` functional tests and `ThinSharedInventoryTest`.
- **Verify & Commit:** Full module tests, `:build-logic:convention:test`, `architectureCheck`, `:androidApp:assembleDebug`, `:desktopApp:compileKotlin`, `spotlessApply` -> commit `refactor(modules): phase 5 rebalance modules, disjoint packages, and governance`.

### Phase 6 — iOS Bridge Injection, Import Deduplication, & CarPlay Extraction
- **Task 6.1:** Introduce explicit `IOSPlatformBridges` bootstrap injection from `RhythHausAppBootstrapper.swift` into Kotlin/Koin, removing implicit global registration-order hazards.
- **Task 6.2:** Deduplicate `IOSLibraryImport.kt` vs `LibraryImportPolicies.swift` to a single source of truth; update Kotlin + Swift tests.
- **Task 6.3:** Extract `CarPlayFacade.kt` and its tests out of `:shared` into `:feature:carplay`, keeping iOS framework export clean.
- **Task 6.4:** Sync `docs/architecture.md`, `skills/kmp-architecture/SKILL.md`, `progress.md`, `roadmap.md`, and `openspec/changes/architecture-refactor-v2/tasks.md`.
- **Final Verification & Commit:** Run `./gradlew spotlessCheck architectureCheck :build-logic:convention:test`, `./init.sh` (JVM + Desktop + Android + iOS simulator tests), and `xcodebuild` check -> commit `refactor(ios): phase 6 ios bridge injection, carplay extraction, and docs sync`.
