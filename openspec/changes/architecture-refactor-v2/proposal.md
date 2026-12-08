# Proposal: Architecture Refactor V2

## Why

The initial modularization (ADR 0001 / ADR 0002) established feature-first modules, but follow-on feature growth exposed structural bottlenecks:
- `:shared` grew to 108 files / 16,006 LOC due to passive-leaf prop-drilling (up to 83 parameters), 6 `*SharedLabels` bags, 4 duplicated Settings enums, 30 preference store/owner files (7 DataStores), and 878 LOC of playback session coordination.
- `Playback.kt` grew to 4,476 LOC with a 3,914-LOC multi-lock `PlaybackController` god class.
- `PlaybackQueueContent` (930 LOC) lives inside `:feature:playlists:impl`, `:feature:playlists:api` has zero other-feature consumers, `:core:platform` is 67 LOC, `CarPlayFacade` (980 LOC) compiles on all platforms inside `shared/commonMain`, and 8 Kotlin packages remain split across modules.
- iOS platform bridges rely on implicit global singleton registration ordering and duplicate import policies across Kotlin and Swift.

## What Changes

Six incremental, behavior-preserving phases documented in `docs/adr/0003-architecture-refactor-v2.md` and `docs/superpowers/specs/2026-12-08-architecture-refactor-v2-design.md`:
1. Boundary hygiene (dead `tagLibReader` / `:shared -> :taglib`, narrow `api` edges, move `PlaybackQueueContent` to `:feature:nowplaying`, inventory + migration audit).
2. Consolidated `:core:preferences` (unified DataStore with automatic legacy migration + generic `SerializedPreferenceOwner<T>`).
3. Feature state holders, shared UI strings in `:core:ui`, Settings enum deduplication, and monolithic screen/repository decomposition.
4. Modular `:core:playback` decomposition + unified session ownership out of `:shared`.
5. Rebalanced modules (collapse `:feature:playlists:api`, enrich `:core:platform`), disjoint package roots, and stricter architecture governance.
6. Explicit `IOSPlatformBridges` bootstrap injection, iOS import policy deduplication, and `:feature:carplay` extraction.
