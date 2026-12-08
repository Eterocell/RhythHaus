# ADR 0003: Architecture Refactor V2 — Thin Shared, Consolidated Preferences, Modular Playback, and Disjoint Boundaries

## Status

Accepted

## Context

ADR 0001 and ADR 0002 successfully broke RhythHaus out of a single-module monolith into feature-first KMP modules with a narrow iOS export surface. However, subsequent feature growth exposed structural bottlenecks caused by several early constraints:

1. **Passive leaf UI inverted `:shared` into a 16K-LOC adapter layer.** Forcing leaf screens to take only primitive/mirror inputs produced 83-parameter (`LibraryRouteScreen`) and 54-parameter (`SettingsScreen`) composables, 6 `*SharedLabels` string-relay structs, 4 duplicated playback enums in `:feature:settings`, and dead pass-throughs (`tagLibReader` -> `:shared -> :taglib`).
2. **Fragmented preference stacks.** Retaining 6 separate preference stores and 5 copy-pasted `*PreferenceOwner` classes in `:shared` created 30 files (~1,667 LOC) and 7 separate `.preferences_pb` files.
3. **`PlaybackController` grew into a 3,914-LOC multi-lock god class** (`Playback.kt`, 4,476 LOC, 144 methods, 243 lock/mutex sites), while `PlaybackSessionCoordinator` and its stores remained split in `:shared`.
4. **Ownership and packaging drift.** `PlaybackQueueContent` lived in `:feature:playlists:impl` under `...library.ui`; `:feature:playlists:api` had zero other-feature consumers; `:core:platform` held only 67 LOC; `CarPlayFacade` (980 LOC) compiled on Android and Desktop inside `shared/commonMain`; 8 packages remained split across modules; and `ArchitectureAllowList` / `:architecture-processor` carried hardcoded symbol exemptions.
5. **iOS bootstrap relied on implicit global mutable bridge singletons** (`IOSAudioPlayerBridge`, `IOSLibraryImportBridge`, `IOSPlaylistBackupDocumentBridge`) and duplicated import filename/deduplication helpers across Kotlin and Swift.

## Decision

We evolve the ADR 0001 architecture in six verified, behavior-preserving phases:

1. **Phase 1 — Boundary hygiene & queue ownership:** Remove dead `tagLibReader` wiring and `:shared -> :taglib`; narrow over-broad `api(...)` edges to `implementation(...)`; move `PlaybackQueueContent` and `queue_*` resources from `:feature:playlists:impl` to `:feature:nowplaying`; fix `ThinSharedInventoryTest` drift; verify SQLDelight migration continuity.
2. **Phase 2 — Consolidated `:core:preferences`:** Introduce `:core:preferences` with one unified `DataStore<Preferences>` (plus automatic one-time migration from legacy `.preferences_pb` files), a single generic `SerializedPreferenceOwner<T>`, and shared preference value types (`GaplessPlaybackMode`, `AutomaticResumePolicy`) usable by both `:shared` and `:feature:settings`.
3. **Phase 3 — Cohesive feature contracts, shared UI strings, & file decomposition:** Move cross-feature UI verbs/labels to `:core:ui` (deleting `*SharedLabels` bags), delete duplicated Settings enums, introduce cohesive route state/action contracts & feature state holders to eliminate 40–83 parameter prop-drilling, and split monolithic feature files (`SettingsScreen.kt`, `PlaylistScreens.kt`, `LibraryRows.kt`, `SqlDelightLibraryRepository.kt`, `NowPlayingContent.kt`, `LibraryAppShell.kt`).
4. **Phase 4 — Modular `:core:playback` & unified session ownership:** Decompose `Playback.kt` (4,476 LOC) into focused cohesive components (`PlaybackModels`, `PlatformPlaybackEngine`, `PlaybackQueueEngine`, `PlaybackGainCalculator`, `PlaybackSleepTimer`, `PlaybackTransitions`, `PlaybackCheckpointTransport`, `PlaybackSessionBridge`, and a thin coordinator `PlaybackController`), and unify session coordination/persistence out of `:shared` into `:core:playback` (or `:core:session`) while preserving all public contracts and synchronous state-publication invariants.
5. **Phase 5 — Rebalanced modules, disjoint packages, & stronger architecture checks:** Collapse unused `:feature:playlists:api` into `:feature:playlists`; consolidate real shared platform utilities into `:core:platform`; align module package roots to be strictly disjoint where compatible with persisted/platform entry points; enforce disjoint package roots and uniform `implementation`-only feature edges in `ArchitectureCheckTask`; remove ad-hoc symbol exemptions in `:architecture-processor`.
6. **Phase 6 — iOS bridge injection, import deduplication, & CarPlay extraction:** Introduce explicit `IOSPlatformBridges` bootstrap injection from Swift into Koin, remove duplicated Kotlin/Swift import planning helpers so one source of truth remains, and extract `CarPlayFacade` into `:feature:carplay`.

## Consequences

- `:shared` shrinks from a 16K-LOC adapter/orchestration hub back toward a genuinely thin composition root and iOS facade.
- Every core/feature module owns cohesive state/UI/persistence boundaries without cross-feature implementation coupling.
- Existing persisted user data (SQLDelight database schema/name and legacy DataStore preference files) migrates seamlessly without data loss.
- iOS `Shared` framework facade (`MainViewController`, exported playback contracts, CarPlay entry) remains explicit and verified with Xcode builds and simulator tests.
