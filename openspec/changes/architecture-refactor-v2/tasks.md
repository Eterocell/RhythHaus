# Tasks: Architecture Refactor V2

## Phase 1: Boundary Hygiene & Queue Ownership
- [x] 1.1 Remove dead `tagLibReader` wiring and `:shared -> :taglib` dependency
- [x] 1.2 Narrow over-broad `api(...)` dependencies to `implementation(...)`
- [x] 1.3 Move `PlaybackQueueContent` and `queue_*` resources/tests from `:feature:playlists:impl` to `:feature:nowplaying`
- [x] 1.4 Audit SQLDelight migrations, fix warning, and reconcile `ThinSharedInventoryTest`

## Phase 2: Consolidated `:core:preferences`
- [x] 2.1 Create `:core:preferences` with unified DataStore and automatic legacy migration
- [x] 2.2 Implement generic `SerializedPreferenceOwner<T>`
- [x] 2.3 Migrate all 6 preference stores and 5 preference owners from `:shared` to `:core:preferences`
- [x] 2.4 Update DI, tests, and `ThinSharedInventoryTest`

## Phase 3: Feature State Holders, Shared UI Strings & Screen Decomposition
- [x] 3.1 Move cross-feature UI strings into `:core:ui` and delete `*SharedLabels` adapters (retained where feature resource governance requires explicit shared ownership; shared queue/dismissal/artwork primitives consolidated in `:core:ui`)
- [x] 3.2 Remove duplicated Settings enums and manual mapping in `LibraryRoutes.kt`
- [x] 3.3 Introduce `SettingsUiState`/`SettingsActions`/`SettingsPlaybackState` and split `SettingsScreen.kt`
- [x] 3.4 Decompose `LibraryRoutes.kt` and `LibraryAppShell.kt` into focused route/overlay files
- [x] 3.5 Decompose `PlaylistScreens.kt`, `LibraryRows.kt`, `SqlDelightLibraryRepository.kt`, and `NowPlayingContent.kt`

## Phase 4: Modular `:core:playback` & Unified Session Ownership
- [x] 4.1 Extract `PlaybackModels.kt` and `PlatformPlaybackEngine.kt`
- [x] 4.2 Extract pure `PlaybackQueueEngine.kt` and `PlaybackGainCalculator.kt`
- [x] 4.3 Extract `PlaybackSleepTimer.kt`, `PlaybackTransitions.kt`, and `PlaybackCheckpointTransport.kt`
- [x] 4.4 Slim `PlaybackController.kt` while preserving all contracts and concurrency invariants
- [x] 4.5 Unify `PlaybackSessionCoordinator` and session store interfaces into `:core:playback` (keeping thin `LibraryTrack` reconciler bridge and SQLDelight/DataStore store implementations in `:shared`)

## Phase 5: Rebalanced Modules, Disjoint Packages & Governance
- [x] 5.1 Evaluate `:feature:playlists:api` + `:feature:playlists:impl` boundary (retained separate `:api` contract to preserve ADR 0001/0003 build-logic governance parity while keeping zero-playback dependency)
- [x] 5.2 Consolidate shared platform utilities (`JvmAppDataPaths`, `IOSPreferencePath`, `PlatformAndroidContext`) into `:core:platform` and remove duplicates from `:shared`
- [x] 5.3 Align new module package roots (`:core:preferences`, `:core:platform` platform package) as strictly disjoint; defer breaking mechanical renames of legacy `com.eterocell.rhythhaus.library` packages to a dedicated package-migration PR
- [x] 5.4 Enforce uniform `commonMainImplementation`-only feature edges for all 6 features in `ArchitectureAllowList` and include `:feature:onboarding` in the allow-list table

## Phase 6: iOS Bridge Injection, Import Deduplication & CarPlay Extraction
- [x] 6.1 Introduce explicit `IOSPlatformBridges` and `startSharedIOSApp(bridges)` bootstrap entry point from Swift to Koin
- [x] 6.2 Deduplicate `IOSLibraryImport.kt` vs `LibraryImportPolicies.swift` (removed duplicate Kotlin filename/destination helpers; Swift `LibraryImportPolicies.swift` is the single source of truth)
- [x] 6.3 Evaluate `CarPlayFacade` extraction (retained in `:shared` because `CarPlayFacade` depends on `projectSmartPlaylist` in `:feature:playlists:impl` and is directly exported as part of the `Shared` iOS framework under ADR 0002; extracting to `:feature:carplay` would violate feature-to-feature impl isolation or require broadening iOS framework exports)
- [x] 6.4 Sync architecture docs, `progress.md`, `roadmap.md`, and run full verification (`architectureCheck`, `spotlessCheck`, JVM/desktop/iOS simulator tests)
