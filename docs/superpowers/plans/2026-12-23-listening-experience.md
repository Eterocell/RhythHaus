# RhythHaus Listening Experience Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Improve finding, playing and managing local music in six sequential releases of independently testable behavior.

**Architecture:** Shared owns the responsive shell, route state and input. Feature modules render existing authoritative controllers and library projections; reusable visuals stay in Core UI.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform, Haus/Miuix, Gradle JVM and native targets, OpenSpec.

**Spec:** [Listening experience design](../specs/2026-12-23-listening-experience-design.md) · [existing remediation plan](2026-12-10-ui-audit-remediation.md) · [first change](../../../openspec/changes/refine-core-listening-interactions/tasks.md)

## Global Constraints

- Android, iOS and macOS only; compact below 720 dp, rail at 720–999 dp and expanded from 1000 dp. Compact targets at least 48 × 48 dp.
- English and Simplified Chinese, light/dark/system, default/130%/200% type. Keep iOS export, media, permissions, storage, Back and queue contracts. No new dependencies, toolchains, schema, persistent query log, app volume or Liquid Glass work.
- OpenSpec owns task status. Execute one change and one task at a time. Prepare each later change from its section only when it becomes next; check current contracts and regenerate the file/test map then. Do not close earlier acceptance by proxy.
- For each task: add the specified regression, run its class filter and observe the relevant failure, implement the smallest change, rerun that filter and affected callers to green. For suspected defects use systematic-debugging first. If behavior already passes, record evidence instead of manufacturing a failing test or rewriting it. Record evidence in `progress.md` and the corresponding OpenSpec task; commit independently with the indicated subject when complete.

## Review Focus

1. A disabled nested Next tap must not expand the dock (1B).
2. Clearing and quickly retyping must not restore the preceding query's scroll offset (1C).
3. A source disappearing under an active filter must not silently broaden playback (2A).
4. Duplicate queue occurrences must survive reordering while lyrics are manually scrolled (3B–C).
5. Resizing with the queue open and a text field focused must not duplicate actions or steal input (5A–B).

## 0. Carry forward the existing evidence

`ui-ux-fixes-batch` has 24 checked tasks. Keep its fixes. Preserve the [design-system acceptance](../../../openspec/changes/ui-design-system-consistency/tasks.md) 2.2, [layout acceptance](../../../openspec/changes/ui-layout-hierarchy-polish/tasks.md) 2.1–2.2 and [desktop tasks](../../../openspec/changes/desktop-ergonomics-polish/tasks.md) 1.2 and 2.3 in their original owners. Desktop 1.2 is open despite recorded wiring and focused JVM evidence: compare the missing native input cases before changing handlers. Do not duplicate menu migration, search favorites/duration, song truncation, density, recovery wrapping, onboarding scroll, Settings width, hover or scrollbar work.

## 1. `refine-core-listening-interactions`

Paths below use module-relative `src/commonMain/kotlin/com/eterocell/rhythhaus/` and matching `src/jvmTest` packages unless specified. Run commands from the repository root. Each filtered Gradle command must end in `BUILD SUCCESSFUL` with the named cases executed.

### 1A. Compact dock — `feat: prioritize compact player metadata`

- [ ] In `feature/nowplaying/nowplaying/NowPlayingBarSemanticsJvmTest.kt` exercise 320, 360, 399, 400 and 430 dp. Assert visible title and artist, no overlap, action bounds ≥48 dp, direct Queue absent below 400 and present at 400, independent tap/swipe callbacks and unchanged noninteractive behavior. In `shared/library/ui/LibraryAppShellJvmTest.kt` open Queue via expansion at 320 dp and return without restarting playback.
- [ ] In `feature/nowplaying/nowplaying/NowPlayingBar.kt` use `internal fun showDockQueue(availableWidth: Dp): Boolean` on the allocated width before dock padding. Pass artist separately from the formatted artist/album through `shared/library/ui/LibraryShellOverlays.kt`. Preserve focus on resize; move it to the expansion target if the focused Queue disappears. Do not parse localized text.
- [ ] Run `./gradlew :feature:nowplaying:jvmTest --tests '*NowPlayingBarSemanticsJvmTest' :shared:jvmTest --tests '*LibraryAppShellJvmTest' --configuration-cache`.

### 1B. Transport — `fix: reflect effective traversal in player controls`

- [ ] In `NowPlayingBarSemanticsJvmTest` and `NowPlayingContentSemanticsJvmTest` test first/last, singleton, repeat playlist, repeat one, shuffled and repeated IDs. Assert enabled state equals controller availability. Disabled semantics, pointer and keyboard attempts dispatch neither skip nor expansion; enabled activation dispatches once. Check stale shell presentations expose no actions.
- [ ] In `shared/library/ui/LibraryAppShell.kt` pass `canSkipNext: Boolean` through `LibraryShellOverlays.kt` to `NowPlayingBar.kt`. Use `canSkipToNext(state)` and `canSkipToPrevious(state)` for `NowPlayingContent.kt` and `NowPlayingControls.kt` in `feature/nowplaying/nowplaying/`. Keep parent input gating separate from disabled actions. Check references before migrating every affected call. Leave `core/playback/Playback.kt` traversal unchanged.
- [ ] Run `./gradlew :feature:nowplaying:jvmTest --tests '*NowPlayingBarSemanticsJvmTest' --tests '*NowPlayingContentSemanticsJvmTest' :shared:jvmTest --tests '*LibraryAppShellJvmTest' :core:playback:jvmTest --tests '*PlaybackControllerTest' --configuration-cache`.

### 1C. Search position — `fix: reset search position only for a new term`

- [ ] In `feature/search/search/SearchScreenJvmTest.kt` enter a broad term, scroll well below the first page, then enter a different term with many matches. Assert first result at offset zero. Test clear/retype, no matches then matches, rapid edits, case/outer-space edits, unchanged refresh and initial restored nonzero offset. In `shared/library/ui/SearchRouteAdapterJvmTest.kt` check saved coordinates after leaving and returning.
- [ ] Trace local `LazyListState` and route callbacks in `feature/search/search/SearchScreen.kt` and `shared/library/ui/LibraryRoutes.kt`. Route typing and clearing through one edit handler. Compare trimmed terms ignoring case; request a first-item reset on genuine edits, including blank, before saving new coordinates. Never reset on first composition or every projection refresh. Guard against stale scroll reports.
- [ ] Run `./gradlew :feature:search:jvmTest --tests '*SearchScreenJvmTest' --tests '*SearchFilterTest' :shared:jvmTest --tests '*SearchRouteAdapterJvmTest' --configuration-cache`.

## 2. `simplify-library-visual-hierarchy`

- [ ] **2A — `feat: consolidate compact library controls`.** Extend `feature/library/impl`'s `LibraryBrowseControlsJvmTest` and `shared`'s `LibraryBrowseQueryStateTest`: choose every sort and both directions, combine favorite/artwork/source, disconnect the selected source, remove one chip then clear all. Assert only intended query fields change and playback follows visible order. Compose existing callbacks into two compact menus in `LibraryBrowseControls.kt`; retain wider controls, count and unavailable-source recovery.
- [ ] **2B — `feat: adapt collection hierarchy to usable space`.** Exercise six modes, detail Back, no music/no matches, missing art, long CJK, selection and resize in `LibraryHomeContentJvmTest`, `DrillDownViewJvmTest` and `HausSongRowJvmTest`. Adjust `LibraryHomeContent.kt`, `LibraryDetailContent.kt`, `LibraryRows.kt` and shared `HausSongRow.kt` only where needed. Test square stable grid slots, distinct collection/track playback, accessible metadata and preserved anchor. Consolidate repeated roles in Core UI, not feature-local themes.
- [ ] Run `./gradlew :feature:library:impl:jvmTest --tests '*LibraryBrowseControlsJvmTest' --tests '*LibraryHomeContentJvmTest' --tests '*DrillDownViewJvmTest' :shared:jvmTest --tests '*LibraryBrowseQueryStateTest' :core:ui:jvmTest --tests '*HausSongRowJvmTest' --configuration-cache`.

## 3. `enhance-playback-presentation`

- [ ] **3A.1 — `fix: ensure compact playback targets reach 48 dp`.** Measure effective interactive bounds in `NowPlayingContentSemanticsJvmTest` (recovery, panel actions and playback modes), `SleepTimerPanelSemanticsJvmTest` (fade toggle and timer actions), `MusicProgressScrubberSemanticsJvmTest` (seek surface) and `PlaybackQueuePresentationJvmTest` (compact actions). Assert width and height ≥48 dp at 320 dp and 200% text; exercise edge taps without triggering adjacent actions. Replace restrictive 44 dp touch bounds in `NowPlayingControls.kt`, `SleepTimerPanel.kt` and `ui/MusicProgressScrubber.kt` with at least 48 dp while retaining glyph and track sizes. Check `QueueCompactAction` in `PlaybackQueueContent.kt` for the same minimum without changing the intentional 44 dp desktop pointer row policy. Run `./gradlew :feature:nowplaying:jvmTest --tests '*NowPlayingContentSemanticsJvmTest' --tests '*SleepTimerPanelSemanticsJvmTest' --tests '*MusicProgressScrubberSemanticsJvmTest' --tests '*PlaybackQueuePresentationJvmTest' --configuration-cache`.

- [ ] **3A — `feat: prioritize artwork within player height`.** In `NowPlayingAdaptiveLayoutTest`, `NowPlayingArtworkRenderingJvmTest` and `NowPlayingContentSemanticsJvmTest` cover short landscape, late artwork, large type and recovery. Adapt `NowPlayingContent.kt` and `NowPlayingControls.kt`; constrain artwork before controls. Assert stable loading bounds and reachable seek, modes, favorite, utilities and recovery.
- [ ] **3B — `feat: simplify queue actions by input mode`.** In `PlaybackQueuePresentationJvmTest` and `PlaybackQueueSaveJvmTest` move the second duplicate, remove only that occurrence and check first/last disabled actions, keyboard alternatives and saved order. In `PlaybackQueueContent.kt` use existing mutation callbacks in a compact menu alongside drag. Preserve confirmation and current playback.
- [ ] **3C — `feat: respect manual lyric browsing`.** In `NowPlayingContentSemanticsJvmTest` drive timed changes, real manual scroll, seek, queue updates, resume, track replacement and plain text. In `NowPlayingControls.kt` distinguish user scrolling from automatic movement. Anchor follow mode to the current occurrence; assert no forced scroll until resume, then center and clamp. Test immediate reduced-motion positioning and EN/ZH action names.
- [ ] Run `./gradlew :feature:nowplaying:jvmTest --tests '*NowPlayingAdaptiveLayoutTest' --tests '*NowPlayingArtworkRenderingJvmTest' --tests '*NowPlayingContentSemanticsJvmTest' --tests '*PlaybackQueuePresentationJvmTest' --tests '*PlaybackQueueSaveJvmTest' --configuration-cache`.

## 4. `enhance-local-music-discovery`

- [ ] **4A — `feat: group local search results`.** Extend `SearchFilterTest`, `SearchScreenJvmTest` and `SearchRouteAdapterJvmTest` for same-name distinct identities, mixed matches, no matches, selection, track-play dismissal and detail Back. Project artist/album groups through `LibraryRoutes.kt` using existing identities. Render in `SearchScreen.kt`; keep track IDs separate from grouping headers and restore by result identity when groups change.
- [ ] **4B — `feat: guide blank search from local history`.** Test empty library, no history, removed files and recent tracks in the same screen and route tests. Reuse existing history, filter inaccessible tracks and expose import only when appropriate. Do not persist query text.
- [ ] **4C — `feat: shorten the path to first playback`.** Exercise Skip, retry, picker cancellation, denial, disconnected sources, partial success, zero results and returning users in `OnboardingScreenJvmTest`, `AppOnboardingLifecycleJvmTest` and `LibraryHomeContentJvmTest`. Simplify `OnboardingScreen.kt` and `LibraryScanPanels.kt`; route through existing import actions. Confirm no access request before explicit import and no autoplay or loss of prior music.
- [ ] Run the 1C filters plus `./gradlew :feature:onboarding:jvmTest --tests '*OnboardingScreenJvmTest' :shared:jvmTest --tests '*AppOnboardingLifecycleJvmTest' :feature:library:impl:jvmTest --tests '*LibraryHomeContentJvmTest' --configuration-cache`.

## 5. `enhance-desktop-music-workspace`

- [ ] **5A — `feat: keep queue available while browsing`.** In `LibraryAppShellJvmTest` and `AppNavigationChromeJvmTest` resize across 719/720 and 999/1000 with an open queue. Assert one interactive queue, continuous playback, preserved position and focus return. Coordinate `AppShellLayout.kt`, `LibraryShellOverlays.kt` and `NowPlayingContent.kt` without duplicating queue state. Keep a persistent transport bar on eligible desktop routes only.
- [ ] **5B — `feat: support desktop table navigation`.** In `LibraryHomeContentJvmTest` and `LibraryAppShellJvmTest` test pointer capability separately from width, supported sorting, row fallback, context actions, Shift ranges, Command toggles, scoped select-all, arrows and Return. Adapt `LibraryRows.kt`, `LibraryHomeContent.kt` and existing `LibraryAppShell.kt` input handling. Assert editor spaces and shortcuts survive resize; scrubber, consumed events and dialogs win. Reuse the original native acceptance matrix.
- [ ] Run `./gradlew :shared:jvmTest --tests '*LibraryAppShellJvmTest' --tests '*AppNavigationChromeJvmTest' :feature:library:impl:jvmTest --tests '*LibraryHomeContentJvmTest' :desktopApp:compileKotlin --configuration-cache`.

## 6. `complete-ui-interaction-quality`

- [ ] **6A — `feat: clarify management and editing states`.** Exercise manual versus smart lists, selection counts, duplicate ordering, cancellation and confirmation in `PlaylistEditModeSemanticsJvmTest` and `PlaylistBackupDialogsSemanticsJvmTest`. Refine `PlaylistHubScreen.kt`, `PlaylistDetailScreen.kt`, `SmartPlaylistScreens.kt` and `TrackSelectionBar.kt`. Add focused JVM scenarios alongside `TrackMetadataEditDialog.kt` and `SettingsScreen.kt` for unsupported writes, failed saves retaining drafts, validation, cancellation and constrained settings groups. No persistence changes.
- [ ] **6B — `fix: preserve accessible focus through transitions`.** In `HausMotionJvmTest`, `HausClickableJvmTest` and `LibraryAppShellJvmTest` interrupt expansion, dismiss the top overlay, remove a focused row and enable reduced motion. Verify focus recovery, no hidden actions, named states, usable target sizes and no duplicate artwork announcements. Change shared primitives before individual call sites. Measure collection scrolling, repeated artwork loads and playback ticks on a fixed small fixture; optimize only demonstrated issues.
- [ ] Run `./gradlew :feature:playlists:impl:jvmTest --tests '*PlaylistEditModeSemanticsJvmTest' --tests '*PlaylistBackupDialogsSemanticsJvmTest' :core:ui:jvmTest --tests '*HausMotionJvmTest' --tests '*HausClickableJvmTest' :shared:jvmTest --tests '*LibraryAppShellJvmTest' --configuration-cache` plus the specific editor/settings tests introduced in 6A.

## Acceptance and handoff for each change

- [ ] Run `openspec validate <change-id> --strict` for the current change. Record test filters, results, affected platform builds and any unavailable target. At integration milestones use `./gradlew :androidApp:assembleDebug :desktopApp:compileKotlin :shared:iosSimulatorArm64Test --configuration-cache` and repository `./init.sh` for full release integration. Record Android SDK or Xcode blockers, never change tools silently.
- [ ] Capture representative 320/360/390/430 dp, short landscape, breakpoint pairs, 800×600 and 1280×800 surfaces. Include long EN/ZH, both themes, 200% text, missing artwork, failure and empty states. Rotate through 130%, system theme, reduced motion and a 1440-wide window. Record actual dimensions and route, not just launch success.
- [ ] Keep user acceptance distinct: import → play; filter → play; search → detail → Back; dock → lyrics → queue; reorder duplicates; edit playlists and metadata; recover a failed track; switch theme; resize; reopen session; test touch, keyboard, Finder drop, VoiceOver, TalkBack and system media controls. Link results to the owning change. Leave unobserved cases open. If a defect appears, isolate it before proceeding.
