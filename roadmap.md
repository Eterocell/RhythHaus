# RhythHaus roadmap

> **Scope.** RhythHaus is a local-first music player for Android, iOS, and macOS/desktop JVM. Windows, Linux, cloud sync, accounts, streaming, and recommendations are intentionally out of scope unless explicitly approved.
>
> **How to use this file.** This is the current product roadmap: active work, priority order, and release evidence. Detailed implementation evidence and historical handoffs live in [`progress.md`](progress.md); durable requirements, designs, and task state live under [`openspec/`](openspec/).

> **Verification ownership.** The user performs manual UI, listening, physical-device, background, and system-media-control acceptance. The implementation owner runs automated behavior tests, native smoke, compilation and static checks. Pending manual acceptance is not a passed check and does not block the next planned implementation unless it exposes a defect.

## Current focus — Phase 1: release closure and first-run usability

Android Baseline Profiles (archived 2026-11-26): app-owned cold startup and Library Songs scroll rules were collected on a disposable API 34 emulator. The ordinary optimized APK was decoded to confirm coverage from both journeys; ordinary APK, split APK and AAB contract checks passed without a device. The authorized Pixel 7 Pro run failed in AndroidX UiAutomation before measurement. The user [waived paired timing for this change](openspec/changes/archive/2026-11-26-add-android-baseline-profiles/tasks.md); no performance improvement is claimed. See the [canonical spec](openspec/specs/android-baseline-profiles/spec.md).

TagLib Android packaging (#1915/#1919) uses AGP's generated JNI inputs. The AAR passed a conflicting legacy-file regression, and signed release verification passed for all three ABI splits and the universal APK. See [`progress.md`](progress.md) for the build evidence.

The macOS TagLib JNI probe verified a clear diagnostic for an incompatible metadata constructor (#17). The minified ARM64 Android release writer returned distinct native statuses and diagnostics for missing and blank paths on the API 37.2 emulator (#1799).

Android TagLib reads and writes preserve the original linker error when the binding is unavailable (#1798). An Android 37.2 emulator probe covered both read entry points and writes.

APK and AAB verification rechecks analyzer output when the implementation behind the launcher changes (#162); both build-cache fixtures passed.

Rebinding preserves the existing source ID; picking the original folder again allocates a different ID (#539). Nine focused JVM tests verified identity, conflict rejection, and duplicate-drop reuse. Android SAF rebind and re-pick and native macOS drag-and-drop checks are still pending.

Folder rebind and removal of missing tracks no longer load every library source (#549). Focused JVM tests confirmed the existing rejection and refresh behavior; Android and iOS simulator compilation passed.

Scan summaries count all missing tracks and retain only the first 100 details (#568). Missing MediaStore entries show the stored filename and source key, so same-name files stay distinguishable after reopening the database. Focused JVM and Android host tests passed.

Directory access failures no longer look like successful empty scans on iOS, and Android SAF sources require both durable read permission and a readable root (#701, #588). Focused simulator, host, and JVM regressions passed. Real Android provider revocation and recovery remain unverified.

iOS app-local scanning indexes adjacent lyrics once per folder without changing which lyric file is selected or the read limit (#700). Six iOS simulator tests passed; the 768-file simulator probe without sidecars measured 394 ms before and 208 ms after. No physical device timing was run.

The Library detail scrollbar tracks scrolling within tall items, preserves position when the thumb is tapped, and leaves the right edge interactive when the list fits (#594-#596). Focused JVM interaction tests and Android/iOS simulator compilation passed. Native touch, trackpad, and screen-reader checks are pending.

The workflow audit improved Library labels and field accessibility, iOS scan metadata paths and sidecar reads, queue reorder and drag behavior, and smart-playlist validation and retry feedback. Focused Compose JVM and iOS simulator tests passed. The smart-playlist count checks (#813) confirm invalid drafts cannot be saved. JVM tests confirm that both saved-playlist repositories reject blank names and missing IDs on rename (#817), and cover English count wording in the hub and backup result (#2015). Queue save/retry settlement and native interaction verification remain open.

Queue reordering now selects the intended row when the queue is scaled or scrolls before release (#915). Both cases passed in Compose JVM; Android and iOS simulator compilation passed, without native gesture replay.

JVM database tests confirm that blank smart-rule keys cannot replace saved rules and invalid track IDs cannot leave a partially saved playlist (#815/#879).

Queue contents now follow the controller state alone, so a late command result cannot restore a removed row (#914). Compose JVM tests cover that ordering and the rejection message; Android and iOS simulator compilation passed.

Playlist JSON export reports malformed data separately from exceeded limits (#931), without changing the backup format or limits. Focused JVM tests verified both Settings messages; Android and iOS simulator compilation passed.

Releasing playback now prevents a suspended restore or reconcile from reactivating playback or replacing the saved session (#334). Focused JVM, Android host, and iOS simulator regressions passed. Checkpoint retention limits (#335) still require a delivery contract decision.

The next workflow cohort fixed track-menu state across detail destinations and selection mode, unavailable-picker announcements, Android system-bar contrast choice, and desktop drop feedback. Large-page selection avoids repeated linear lookups; desktop playlist document cancellation stays cancellable. Focused JVM tests and Shared Android/iOS simulator compilation passed; device interaction remains unverified.

Android and desktop folder picker results use the same recovery routing: blank recovery IDs go through the ordinary picker callback, and results reach the latest handlers after recomposition (#1168/#1604). Shared JVM tests passed; the native dialogs were not exercised in this check.

The follow-up made initial ReplayGain restore cancellable without interrupting committed settings and refreshed CarPlay fallback artwork on new library revisions. The macOS audio helper now removes temporary files after extraction or load failure (#412); both load rejection and successful JNI loading were verified on macOS. Native CarPlay still needs verification.

The macOS JNI probe confirmed Now Playing publishes Unicode metadata and adds or removes artwork across repeated updates (#1926). Control Center display and memory usage were not measured.

Android 37.2 emulator verification covered optional command tokens and forward-compatible playback event decoding through the production Parcel codec (#224/#227).

With a temporary compile SDK 37.2 override, the current Debug APK passed the authorized Media3 callback check for a missing Seek position and a subsequent valid command (#271). The default Android build still fails at AAR metadata validation. Desktop adapter JVM tests confirmed silent cancellation without writes and distinct document failure outcomes (#1035).

Smart playlist accessibility labels now omit missing metadata without dangling punctuation. The Simplified Chinese scan summary labels skipped files explicitly. Focused JVM interaction tests and Shared Android/iOS simulator compilation passed. Native accessibility still needs verification.

A compact song row keeps a long title visible at 200% text scale in the Compose JVM layout test (#460). Native typography was not exercised.

The remove-missing confirmation shows full source names, and the reusable header no longer reopens overflow when actions return. Album and artist selection reuse the same sorted track list. Targeted Shared JVM interaction and state tests passed. Native dialog interaction still needs verification.

Playlist backup import stays available when overlapping Confirm and Cancel dismiss a preview before import starts (#1283). Android emulator replay passed on the previous dependency catalog; the current catalog has successful results for 23 focused JVM cases and core UI Android/iOS compilation. Current-catalog Android app assembly has not been reverified after the API 37.2 metadata failure. See [`progress.md`](progress.md) for the build details.

Android emulator verification covered same-item audio focus recovery, explicit Seek and Pause during transient loss, and playback release with a connected MediaController (#268/#269/#280). The defensive null-result conversion (#270) was verified by injection into the compiled callback, not by a production Binder request.

Crossfade preference JVM tests now fail on a per-case deadline rather than waiting indefinitely for owner operations (#1702). All five focused tests passed; production playback and preference behavior are unchanged.

Sleep-timer Compose JVM tests release their playback controllers even on assertion failure (#831). All eight cases passed; production playback is unchanged.

Expanded Now Playing shows a generic playback error in English and Simplified Chinese only when there is no specific message (#1994, verified on Compose JVM).

Isolated desktop JVM checks verified the preferences path's missing-home diagnostic and rejection of files blocking preferences or SQLite directories. The supported macOS Application Support layout is unchanged.

Android host tests confirm shared database setup uses the process application context (#136); no device concurrency test was run.

Android host regressions confirmed that Stop and Clear cannot recreate a released service player (#258) and that a delayed native pause callback no longer publishes a second pause status (#261). The pause fix has not been retested on-device.

Denied Android playback commands no longer report an unadmitted load as ready (#225). Host regressions verify that an ordinary load can be retried and an incoming preload denial leaves the current track playing. Device-level command round-trip was not rerun.

API 37.2 emulator verification confirmed that disabling automatic resume prevents playback on audio focus gain and clears a pending resume even if the policy is re-enabled before gain (#273). This verifies the service behavior, not the Settings UI.

Platform follow-up closed three verification entries: iOS lock reentrancy, updated import-error messages in the retained launcher, and regular-file collisions in the shared iOS preference path (#322/#1544/#1565). The latter two do not cover a runtime locale switch or theme UI interaction. Focused tests verified macOS bridge rejection after release (#408) and Android host release-worker termination (#231); the shared release/restore race remains unresolved.

On macOS, unsupported URI schemes no longer replace the loaded audio, and uppercase `FILE:` URIs are accepted (#410). Native-engine regressions also verified that a missing replacement leaves the previous voice playable and that invalid crossfade preparation preserves existing voices (#407/#411). The default output name still resolves through JNI after correcting ownership of the CoreAudio name (#1924).

Swipe-back thresholds passed the 2x-density Compose JVM regression (#418), and JVM playlist and Search tests passed with isolated dependency containers (#1663/#1729). Native touch acceptance remains separate.

Compose JVM probes verified that clearing artwork empties Coil's memory and disk caches off the UI thread, and that changing an artwork description alone reuses the loaded image request (#368/#370). Artwork with identical legacy cache keys now displays the correct cover in the JVM regression (#371). Native Settings interaction was not exercised.

iOS playlist document transfer (#1948) uses bulk byte copies for import and export. Kotlin and Swift simulator tests passed, including a 4 MiB round trip. The Xcode version synchronization task now runs with Gradle configuration cache. See [`progress.md`](progress.md) for verification scope.

iOS playlist export removes control characters from suggested filenames without changing playlist names or export contents (#1586). Simulator tests checked the filename passed to the document provider; the native picker was not opened.

Library and playback repairs (2026-11-18): [all eight implementation items](openspec/changes/repair-library-playback-review/tasks.md) have focused behavioral or CI evidence. Complete queue restore and position-only persistence use the existing SQLDelight database. The whole-history migration verifier remains blocked by a pre-existing `scan_session` column-order mismatch; affected-table migration checks and database JVM tests passed. See [`progress.md`](progress.md) for verification scope and remaining device acceptance.

Search artwork follow-up (2026-11-17): supplied embedded covers now render in Search rows with neutral fallback for missing or undecodable bytes. Search's 24 JVM tests, desktop compilation and strict OpenSpec validation pass in isolated `fix/search-result-artwork`; independent review found no blocking defects. A tag-retaining note-only negative control demonstrates the pixel regression catches the original behavior. The user authorized committing, main integration and worktree removal; the deferred Studio visual/device matrix is unchanged.

Engineering follow-through (2026-11-12): Shared-only App orchestration decomposition is integrated into local `main` at `f25a08d9` and independently reviewed with no blocking findings. Publication, operation, document, onboarding and theme responsibilities have focused internal hosts; Shared remains the sole composition/Back/process owner. Focused regressions, merged-main `./init.sh`, exact Shared inventory, architecture, quality and strict OpenSpec gates pass. The user authorized committing and merging this verified work while explicitly deferring native desktop screenshot/AX interaction acceptance, blocked by Orca's `permission_denied` response for the visible isolated JVM window. The change remains unarchived with only that smoke task open in [`shared-app-orchestration-decomposition`](openspec/changes/shared-app-orchestration-decomposition/tasks.md).

| Priority | Outcome | Status | Next evidence or change |
| --- | --- | --- | --- |
| P0 | iOS Files.app import | Completed: Files.app file/directory import, recursion, cancellation, duplicate handling, durable sandbox playback, default `Documents/RhythHaus` source, and scan-only handling of files already under that source. | Archived as [`2026-09-09-ios-files-import`](openspec/changes/archive/2026-09-09-ios-files-import/); no further Phase 1 work remains in this change. |
| P0 | Three-platform playback acceptance | User-confirmed accepted on 2026-11-09. The confirmation covers platform playback/system behavior; this record does not include per-scenario or per-device observations. | Keep detailed scenario evidence as release documentation if supplied; do not describe this user confirmation as independently reproduced by engineering. |
| P0 | Android notification denial | Completed implementation: Android 13+ denial now explains the non-blocking system-control degradation and offers re-request or app notification settings. | Complete Android 13+ in-app playback-under-denial and restored system-media-control acceptance, then archive `android-notification-permission-recovery`. |
| P0 | Playback failure recovery | Completed implementation: structured fail-closed platform errors, retry, non-wrapping skip, queue-only removal, generation-safe reconciliation, and error-only localized Now Playing actions. | Native macOS disposable-file recovery acceptance is automated. Android device and iOS runtime interaction remain release-evidence gaps because no safe controllable target was available; archived as [`2026-09-10-playback-failure-recovery`](openspec/changes/archive/2026-09-10-playback-failure-recovery/). |
| P1 | First-run onboarding | Completed: durable one-time Skip/Finish flow, platform-accurate EN/ZH guidance, canonical Back/navigation, compact scrolling, and Settings re-entry. | Archived as [`2026-09-12-first-run-onboarding`](openspec/changes/archive/2026-09-12-first-run-onboarding/); Android/iOS device presentation remains release evidence rather than an implementation blocker. |
| P1 | Favorites | Completed: durable track favorites, authoritative cross-surface state, Favorites browsing, accessible Library/Now Playing actions, and EN/ZH localization. | Archived as [`2026-09-23-favorites`](openspec/changes/archive/2026-09-23-favorites/); physical Android/iOS and system-media acceptance remains general release evidence, not a Favorites implementation blocker. |

### Remaining release evidence

These are user-operated or distribution gates, not claims of implementation failure. The separate three-platform playback acceptance remains user-confirmed as reported on 2026-11-09; no per-device/per-scenario evidence was supplied, so do not describe it as independently reproduced by engineering.

| Gate | Required evidence | Status / owner |
| --- | --- | --- |
| Android notification denial | On Android 13+, verify in-app playback remains available while notifications are denied, then restore permission and verify system media controls recover. | Pending user device acceptance; [`android-notification-permission-recovery` task 3.2](openspec/changes/android-notification-permission-recovery/tasks.md). |
| CarPlay | Exercise connect, browse, select, Now Playing, external controls, disconnect/reconnect, and loading/empty states on an interactive CarPlay display; authorize the managed entitlement/profile before device distribution. | Pending; [`carplay-audio-integration` task 4.2](openspec/changes/carplay-audio-integration/tasks.md) remains open. |
| Playback failure recovery | Exercise native failure/retry/recovery on Android and iOS. | Android device and iOS runtime evidence remains pending; macOS disposable-file recovery is automated ([archived change](openspec/changes/archive/2026-09-10-playback-failure-recovery/)). |
| Native system-picker interactions | Verify remaining system-picker interactions in adaptive and playlist flows, separately from the completed iOS Files.app import path. | Pending user-operated acceptance; the 2026-11-09 adaptive acceptance explicitly excluded physical system-picker interactions. |
| Desktop drag-and-drop | Verify Finder drop, restart, and playback on the native desktop surface. | Pending user-operated acceptance; implementation is recorded under [`desktop-drag-drop`](openspec/changes/archive/2026-10-08-desktop-drag-drop/). |
| Foreground and system-media transport | Verify play, pause, and seek through each platform's foreground controls and native system-media controls. | Scenario-level OpenSpec tasks remain open on Android 3.6, iOS 4.5, and macOS 5.9; broad three-platform acceptance is user-confirmed, but per-device observations are not recorded ([`play-music-all-platforms`](openspec/changes/play-music-all-platforms/tasks.md)). |
| Android media-button accessories | Verify wired and Bluetooth play/pause, lock-screen or notification next/previous, and unplug-mid-playback auto-pause. | Pending device matrix; [`android-media-button-controls` task 5.3](openspec/changes/android-media-button-controls/tasks.md) remains open. |
| Drill-down artwork slices | Verify Android and iOS show each clipped artwork slice as one full, uncropped square image plane. | Pending target-device visual acceptance; [`track-list-artwork-collapse` task 5.5](openspec/changes/track-list-artwork-collapse/tasks.md) remains open. |
| Playlist dialog visuals | Verify migrated dialogs and playlist controls at compact/wide sizes in light/dark appearance. | Pending visual acceptance; [`playlist-dialog-polish` task 4.2](openspec/changes/playlist-dialog-polish/tasks.md) remains open. |

### C platform-adaptive full visual redesign — accepted and archived

The implementation is integrated into local `main` as `3d9dfe09` (`feat(ui): complete platform-adaptive redesign`). The user confirmed acceptance of the listed adaptive layout/state, localization, text-scale, reduced-motion, transition/input, accessibility, appearance, and platform playback/system-behavior review items on 2026-11-09. This is user-reported acceptance; per-device and per-scenario observations were not supplied. The adaptive OpenSpec change is archived at [`2026-11-09-platform-adaptive-ui-redesign`](openspec/changes/archive/2026-11-09-platform-adaptive-ui-redesign/); its three new capability specs are synchronized under `openspec/specs/`.

Physical system-picker interactions were not included in the accepted checklist and remain unverified. Android notification-denial playback/system-control acceptance also remains a separate release check. The previously recorded automated evidence is in `progress.md`; the last recorded `./init.sh`, strict OpenSpec validation, quality checks, and affected JVM/iOS suites passed before this archival update. No new build or device run was performed for this status update.

### Studio UI redesign — implementation integrated; manual acceptance postponed

The 2026-10-26 integration review recorded three P2 findings. All three were subsequently resolved and independently reviewed in [`studio-ui-review-remediation`](openspec/changes/archive/2026-10-28-studio-ui-review-remediation/): Queue save lifetime, accessible row actions, and confirmation target sizing. The original Studio redesign remains open only for postponed manual/mixed acceptance tasks; do not reopen those resolved engineering findings.

User decision (2026-10-26): all manual verification and acceptance is postponed, including acceptance inferred from earlier limited runtime smoke. Historical observations remain narrow factual evidence, not acceptance or a pass. The full visual/interaction matrix, keyboard/screen-reader, reduced-motion, large-text, system-picker, audible playback, route-loss, and system-media acceptance remains unverified and in scope. Keep manual/mixed OpenSpec items open; postponement does not close acceptance or authorize archival.

Integration: the remaining 115-file redesign change is committed at `c03e7508` and merged locally into `main` alongside preserved main-checkout records in `99171d26`. The following paragraphs are historical task evidence, not instructions to resume work in the retiring worktree. Current focused Core UI/feature JVM suites, nine Shared presentation integration classes, desktop compilation, separate formatting/static-analysis/architecture gates and strict OpenSpec validation passed before merge. Full `./init.sh` remains non-green: configured Android NDK toolchain missing and the Shared playback-duration assertion failed; the run was cancelled before a successful summary or iOS stage. Earlier full Shared/Core Playback/iOS gaps remain unresolved. Existing Phase 1 release/device acceptance stays independent; completed Phase 2–4 capabilities are preserved.

The user approved the complete Studio design and eight-task plan on 2026-10-19; implementation continues in dependency order in `.worktrees/studio-ui-redesign`. Task 1 is complete and committed as `feat(ui): establish Studio design tokens`. Both review findings are repaired, and the independent post-fix review returned no findings. Fresh Core/feature JVM suites, desktop compile, and the focused Shared danger-dialog regression pass. Task 1's broad affected run timed out after 900s and recorded three Settings/report assertions; no full Shared-suite success was claimed. Real desktop smoke covered light/dark Settings and source-removal confirmation plus the playlist empty state. The same single `JMetal` source is visible before/after the picker interaction; scan-report counts changed but do not prove a new source. The full-player route was not opened live; changed controls pass the rendered-pixel regression. Task 2.1 implementation is now in place: the focused Shared navigation/shell/selection and NowPlaying JVM suites pass, and desktop Kotlin compilation passes. The broad Task 2 run timed out after 900s at `PlaybackSessionCoordinatorTest.terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress`; the same expected-1234/actual-0 failure is recorded on untouched `main`, and its production/test files are unchanged here. Independent review found no Task 2 code or standards defect, but 2.2 remains open for user-performed 800×600 no-track navigation, 360–390 interaction, query/scroll/selection resize, last-row clearance, and inactive-input acceptance. Orca permissions are granted, but the visible Java window currently exposes no accessibility window. No Task 2 checkpoint commit or archive is claimed. This work does not claim every screen's density or user-owned physical/listening/system-media acceptance.

Task 3.1 is implemented in the same worktree: `core/ui` now supplies the domain-neutral `HausSongRow`, while Library, Search, and Playlists keep their feature adapters and behavior owners. Search receives compact/expanded density from the persistent shell context rather than a public layout parameter; playlist row action targets use that same shell density. Focused Search, Shared shell, Playlist row, desktop compile, Detekt, architecture, whitespace, and strict OpenSpec checks pass. The full affected matrix reached the known baseline `PlaybackSessionCoordinatorTest.terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress` failure before timeout, so no full-suite pass is claimed. Task 3.2 visual/runtime acceptance remains open, as does Task 2.2: Orca can list the Java window but cannot read its accessibility surface.

Task 4.1 is implemented. Full Now Playing and Playlists JVM suites, focused Shared player/Back/queue-modal regressions, desktop compilation, formatting, Detekt, and architecture checks pass. The wide-dialog regression measures the visible HausDialog card separately from its full-window PaneTitle scrim and asserts the card exceeds the 280dp queue rail. The combined full matrix is not green: Shared reports the already-documented `PlaybackSessionCoordinatorTest.terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress` baseline failure, and the unchanged Core Playback module reports 14 `PlaybackControllerTest` failures; no full-suite success is claimed. An isolated 800×600 desktop smoke exercised controlled WAV playback, seek, queue display, and Queue → Player → Library Back. Fresh independent review found no actionable code findings. Task 4.2 remains open for user-performed lyrics/timer/queue-save/clear-confirmation and 1280×800/200%-text acceptance; Orca returned `permission_denied` for the visible window.

Task 5.1 is implemented: static/smart playlist presentation and progressive rule editing use the existing behavior owners; JSON backup remains distinct from single-playlist M3U/M3U8/PLS operations, with Shared retaining one document host. Focused Playlist and Shared host suites, desktop compilation, formatting, Detekt, and architecture checks pass. The full Shared run timed out after reporting the recorded playback-duration failure, so no full-suite pass is claimed. Task 5.2 remains open for real long-rule and document-picker interactions; the isolated desktop launch did not surface a RhythHaus window to Orca.

Task 6.1 is implemented: Settings now keeps Clear available for configured sources with zero indexed tracks, and its production-route regression covers current source/track counts and confirmation admission. The plan-selected Settings/About/Onboarding/Shared behavior suites and full Settings/Onboarding suites pass, as do separate formatting, Detekt, architecture, and desktop compilation checks. Task 6.2 remains open: the full Shared suite timed out at the recorded playback-duration baseline; the isolated desktop smoke exposed only the initial Settings state, so the five-group/About/OSL/onboarding and size/locale/font interaction matrix and fresh independent review remain unverified. No checkpoint commit is claimed.

Task 7.1's automated focus/input/motion implementation and independent review are recorded. Task 8.1 command execution is recorded: separate formatting, Detekt, architecture, strict OpenSpec, iOS framework linking, affected Core UI/feature JVM suites, desktop compilation, and nine Shared presentation integration classes pass. The full Shared rerun timed out after the known duration assertion and an unclassified CarPlay transport assertion; unchanged CarPlay/Core Playback files are not baseline proof for every failure. The earlier Core Playback-inclusive run remains non-green. `./init.sh` exited 1 at the missing configured Android NDK/TagLib helper build; standalone iOS simulator tests compiled/linked but timed out without a successful summary. Fresh whole-change review and eight-spec scenario mapping completed; its active-timer-status defect is fixed and independently re-reviewed without a blocker. The full player suite and native host rebuild pass after the fix. Real isolated iOS smoke exercised four-page English onboarding, scanning and player timer arm/return/replace/cancel, with primary-display visual/AX proof; the generated WAV failed playback, so audio is not accepted. Prior Chinese dark empty-library launch proof is preserved. Neither smoke is the full matrix. OpenSpec remains 9/17 complete. User-only keyboard/reader, size/locale/theme/font, picker, audio and physical/system-media acceptance is explicitly deferred, not passed. No final redesign checkpoint, commit or archive is claimed for this continuation.

### Studio UI review-remediation — implemented and archived

The Queue save-lifetime, accessible-row/action, responsive-density/target-size, and canonical API/resource-ownership findings are implemented and independently reviewed. On 2026-10-28, test-only playback fixture repairs removed the false terminal-completion setup and checkpoint-gating lock inversion; production playback is unchanged. With the pinned NDK now available, `./init.sh` passes, including Android assembly, desktop compilation, 535 Shared JVM tests and 340 iOS simulator tests. The integrated affected JVM suites and final formatting/Detekt also pass. Final independent spec/fixture review accepted the closure; all four canonical specs are synchronized, with strict named validation passing. Optional global strict-spec validation still reports existing long-description warnings. Detailed evidence is in `.superpowers/sdd/2026-10-26-studio-ui-review-remediation/task-5-1-report.md`. Original `studio-ui-redesign` GUI/device/audio acceptance remains user-owned, postponed, and open; desktop automation could not read the launched window.

Implementation committed as `dff74b35`; completed remediation archived under `openspec/changes/archive/2026-10-28-studio-ui-review-remediation/` and fast-forwarded to `main` at `35ef3c90` on 2026-10-28. No push was performed. The four deferred P3 refactors remain out of scope.

### UI audit remediation — code in place; runtime acceptance open

P0 row layout and reorder feedback, P1 shared controls and Search metadata, and P2 core layouts have targeted JVM coverage. P3 desktop pointer, shortcut and scrollbar wiring compiles; native keyboard, pointer and drag-and-drop acceptance remains open. See the [implementation plan](docs/superpowers/plans/2026-12-10-ui-audit-remediation.md) and [handoff](progress.md). Liquid Glass and in-app volume are not part of the approved implementation.

### iOS import decision and constraints

- Files.app permits multi-file and folder selection; RhythHaus copies supported audio into its managed sandbox and scans the existing `ios-app-local` source.
- Copying, duplicate handling, cancellation, and source mutation/scan handoff are covered by automated JVM and XCTest regressions.
- Real picker-to-playback acceptance and the default `Documents/RhythHaus` app-local source are complete.
- MusicKit and security-scoped bookmarks remain deferred; do not introduce external URL persistence in this change.

### Explicitly abandoned work

`adopt-miuix-navigation-runtime` is archived at [`openspec/changes/archive/2026-09-09-adopt-miuix-navigation-runtime/`](openspec/changes/archive/2026-09-09-adopt-miuix-navigation-runtime/). Do not revive its conditional tasks unless upstream exposes a compatible Back-delegation API and JVM-target-compatible presentation API.

The active [`replace-shared-back-with-miuix-nav`](openspec/changes/replace-shared-back-with-miuix-nav/proposal.md) proposal is superseded and must not be executed or synced. Its Miuix `NavDisplay` migration conflicts with the current Shared Back-arbitration contract and the documented runtime no-go; its 19 unchecked tasks are intentionally abandoned, not active backlog.

## Next product phases

### App-wide Studio experience

[App-wide refinement](openspec/changes/finish-app-wide-ui-experience/proposal.md) extends the six changes below to palette-aware hierarchy, settings, playlist and collection details, accessible status feedback, shared artwork transitions and gesture separation. Implemented; native end-to-end acceptance and earlier host blockers remain open in [progress](progress.md).

### Listening experience refinement — planned sequence

Extend the December UI remediation without reopening completed fixes or replacing release closure. [Design](docs/superpowers/specs/2026-12-23-listening-experience-design.md) · [Delivery plan](docs/superpowers/plans/2026-12-23-listening-experience.md).

1. [Core listening interactions](openspec/changes/refine-core-listening-interactions/proposal.md): compact player, transport availability and search position implemented. Focused JVM and shared iOS simulator checks passed. Android assembly, standalone library iOS test linking and native acceptance remain open; see [integration evidence](progress.md).
2. [Library controls and collection hierarchy](openspec/changes/simplify-library-visual-hierarchy/proposal.md): compact menus and responsive grids implemented; native acceptance pending.
3. [Expanded playback, queue and lyrics](openspec/changes/enhance-playback-presentation/proposal.md): implemented; native acceptance pending.
4. Grouped local search, discovery and first playback. Implemented; native acceptance pending.
5. [Desktop workspace](openspec/changes/enhance-desktop-music-workspace/proposal.md): implemented; native acceptance pending.
6. [Management, accessibility and motion](openspec/changes/complete-ui-interaction-quality/proposal.md): implemented; native acceptance pending.

Prepare later changes sequentially. Existing manual acceptance stays with its original change; no new query persistence, toolchain, Liquid Glass or volume decision is included.

| Phase | Goal | Ordered deliverables |
| --- | --- | --- |
| Phase 2 — daily use | Make the existing library and player efficient to use every day. | ~~Favorites; play history/recently played/recently added; sorting and filtering; sleep timer; save Queue as playlist; smart playlists~~. All implementations complete; pending manual acceptance remains release evidence. |
| Phase 3 — library management | Give users safe control over imported metadata and sources. | ~~App-local metadata overrides; M3U/PLS import/export; Android MediaStore source; explicit-scan change summaries; desktop drag-and-drop; source lifecycle recovery~~. Current platform import policy is preserved: desktop references, iOS sandbox copies, Android SAF/MediaStore access. Manual acceptance remains pending. |
| Phase 4 — advanced playback | Improve listening quality without adding network dependence. | ~~ReplayGain/normalization; crossfade; local and embedded lyrics; gapless playback~~ (implemented; user-owned device/listening acceptance remains pending). |

Sorting and filtering is integrated into `main`: Shared owns an ephemeral query, flat Library modes use deterministic sort/filter projections, artwork presence is read without loading image blobs, and accessible EN/ZH controls preserve visible selection and playback order. Android packaging is still blocked by the TagLib native toolchain, and the known full Shared JVM playback-selection timeout prevents claiming a green full-suite gate. Physical-platform acceptance remains a release check; no metadata writes or saved sort presets were added.

Sleep timer is integrated into `main` at `21af63ab`: process-local timed/current/N-track stop, reversible ten-second playback-only fade, localized compact/split controls, and controller-owned native remote commands. Canonical spec: `openspec/specs/sleep-timer/spec.md`; archived change: `openspec/changes/archive/2026-09-29-sleep-timer/`. Post-merge Core JVM tests and desktop compilation pass; OpenSpec validation passes (58/58). Earlier focused Android host regressions, Shared/Now Playing tests, iOS Kotlin compilation and Swift provider XCTest also pass; macOS tests exercise real temporary WAV playback and native gain. Full Android host execution timed out, Android APK assembly remains blocked by TagLib CMake, and no green full `./init.sh` is claimed. User-owned physical/listening/background/system-control acceptance remains pending.

Save Queue as playlist is integrated into `main` at `f9c2fcb4`: the Queue tab captures current plus upcoming occurrences in displayed order when naming opens, excludes the played prefix, preserves duplicates, and creates one atomic saved playlist. Concurrent confirmation is guarded and stale responses from dismissed dialogs cannot affect a new draft. Empty/unselected queues hide the action; playback remains untouched. The canonical `saved-playlists` specification has been updated and the change archived at `openspec/changes/archive/2026-09-29-save-queue-as-playlist/`. Post-merge focused tests and desktop compilation passed; OpenSpec validation passed 58/58. User-owned Android/iOS/macOS UI acceptance remains pending.

Smart playlists are integrated into `main`: persisted single rules for Favorites, Recently Played/Added (10/25/50), Artist, Artist+Album and static saved-playlist membership. Derived rows update from authoritative library inputs; saved-source order and duplicate occurrences are retained. Create/edit/delete and EN/ZH accessible details preserve playback, handle disappearing sources and guard stale modal outcomes. Static v1 JSON backup excludes smart rules and explains this at the export entry. Migration/repository, Playlist/Core JVM suites, focused Shared tests and desktop/Android/iOS Kotlin compilation pass, as do quality gates and independent final review. Desktop smoke observed the creation surface; isolated end-to-end UI automation was blocked by macOS AX window reads despite granted permissions. Full Shared baseline failures and Android native packaging limits remain; manual acceptance is user-owned and pending. Canonical spec: `openspec/specs/smart-playlists/spec.md`; archive: `openspec/changes/archive/2026-09-29-smart-playlists/`.

Phase 3 metadata overrides are integrated into `main` at `1de6262e`: app-local title/artist/album/track/disc corrections use a separate track-ID relationship; rescans retain raw tags; restore-one/all reveals current scanned values; and track deletion cascades corrections. Database, repository, Shared, playback, editor, focused JVM, quality, desktop, and iOS compilation gates passed. Final review repairs cover empty-detail recovery during editing, fresh raw-value projection, cancellation-safe persistence/publication, and stale/nonfatal native label refresh. Canonical spec: `openspec/specs/track-metadata-overrides/spec.md`; archive: `openspec/changes/archive/2026-09-30-track-metadata-overrides/`. Physical UI/listening acceptance remains user-owned.

Android MediaStore source is integrated into `main`: optional read-only indexed audio beside SAF, API-specific permission and permanent-denial recovery, explicit Add/Scan, stable content-URI identities, localized source labels, and removal-safe handling of transient unreadable rows. Android host and repository tests, focused Shared/Settings tests, Android app unit tests, Android/desktop/iOS Kotlin compilation, runtime scanner smoke, quality gates and independent reviews passed. Canonical requirements live in `openspec/specs/local-library-scanning/spec.md`; archive: `openspec/changes/archive/2026-10-03-android-mediastore/`. No Android device was connected; actual provider, permission, playback and restart acceptance remains user-owned. No full `./init.sh` or APK success is claimed.

Explicit-scan change summaries are integrated into `main`: completed scans persist added/modified/unchanged/missing counts and at most 100 paths per affected category, with source-local identity and known size/time comparison. Missing reporting never deletes media or user state. Failed/cancelled scans retain a separately identified completed summary, including after restart; full paths survive separator characters and Unicode. SQLDelight schema v7 migrates pre-summary v6 databases. Database/Library/Settings suites, focused Shared publication/UI tests, Android/desktop/iOS Kotlin compilation, a real temporary WAV scan smoke, quality gates and independent reviews passed. Archive: `openspec/changes/archive/2026-10-05-incremental-scan/`. Four pre-existing Settings route semantic failures and recorded Shared playback baselines prevent claiming full verification. User-owned compact/device/restart acceptance remains pending; no watcher or automatic refresh was added. Next implementation item: desktop drag-and-drop and remaining cross-platform import policy.

ReplayGain normalization is integrated into `main` at `017025ff`: default-Off persistent Track/Album modes, album-to-track fallback, attenuation-only finite gain and peak protection, and multiplication with sleep-timer attenuation. Android SAF/MediaStore descriptors and iOS/macOS native reads retain four nullable facts in schema v8. No media writes, loudness analysis, preamp or system-volume changes; positive tags do not amplify and untagged media is unchanged. Native WAV/MP3 path/FD tests, database reopen/migration, focused controller/Settings/Shared tests, native macOS volume coverage, platform compilation and independent quality/review gates passed. A real tagged-WAV scan/reopen smoke preserved media SHA-256. Archived at `openspec/changes/archive/2026-10-09-replaygain-normalization/`. Physical listening, Settings UI, background/system controls and system-volume acceptance remain user-owned pending evidence; existing Core baseline failures and Android packaging limits do not become passed checks.

## Capability baseline

RhythHaus already provides:

- Recursive local-library scanning: Android SAF, macOS folders, and the iOS app-local source.
- SQLDelight persistence for sources, tracks, scan sessions, and scan errors; cancellation, rescan, remove-missing, and access-loss recovery.
- WAV, AIFF, AU, MP3, M4A/AAC, FLAC, and OGG recognition; TagLib metadata and embedded artwork.
- Album, artist, song, and search browsing; queue, repeat, shuffle, session persistence, and saved/editable playlists with backup/restore.
- Android Media3, iOS AVAudioPlayer, and macOS native audio bridges with partial system-media integration.
- Chinese/English resources, themes, About/open-source pages, long-press selection, and compact/wide layouts.

## Prioritized product backlog

### P0 — release blockers and lifecycle gaps

| Gap | Product decision |
| --- | --- |
| Real playback-system acceptance | Treat device/system controls as release evidence. Compilation and unit tests do not prove Bluetooth/wired controls, lock-screen/notification surfaces, route loss, interruptions, or background continuation. |
| Android notification denial | Implemented; Android 13+ physical playback-under-denial and restored media-control acceptance remain open. |
| Source and file lifecycle | Source re-binding, lost-access recovery, and platform recovery selection are implemented and archived in [`source-lifecycle-recovery`](openspec/changes/archive/2026-10-14-source-lifecycle-recovery/). Keep only the narrower product question of per-track moved/renamed-file recovery open; do not re-plan source re-binding or revoked SAF-grant recovery as missing work. |

### P1 — library and workflow

| Area | First useful version |
| --- | --- |
| Favorites and history | Implemented: favorites, play count, last played, recently played, and recently added. |
| Sorting and filtering | Implemented: sort direction, added/modified date, play count, favorites, artwork, and source filters. |
| Metadata editing | Integrated: app-local display overrides without writing original media tags; manual acceptance pending. |
| Smart playlists | Integrated: Favorites, recent tracks/additions, artist, album, and static saved-playlist rules; user-owned manual acceptance pending. |
| Playlist interoperability | Integrated: M3U/M3U8/PLS import/export; the existing JSON backup remains a recovery format. User-owned device/file-picker acceptance remains pending. |
| Android media discovery | Integrated: optional indexed-audio source beside SAF, explicit permission/add/scan and recovery. User-owned device acceptance pending. |
| Incremental scanning | Integrated: persisted explicit added/modified/unchanged/missing summary and bounded paths; non-destructive missing reporting, no watcher. User-owned device/restart acceptance pending. |
| Import ergonomics | Desktop drag-and-drop integrated into main. Bounded folder/file admission, stable reference sources, modal gating, retry and partial-failure feedback. Desktop references media without copying; iOS keeps sandbox-copy import, Android keeps SAF/MediaStore access. Final UI close-review was interrupted without a verdict; native Finder drag/restart/playback acceptance remains user-owned and pending. |
| Sleep timer | Implemented: timed/current/N-track stop and reversible ten-second fade. Physical/listening/background/system-control acceptance remains user-owned and pending. |

### P1 — advanced player

| Area | First useful version |
| --- | --- |
| CarPlay | Integrated into `main` at `47f81234`: localized native browsing with pagination, exact-context selection, shared Now Playing/remote commands, and headless process initialization. Focused automated acceptance passed; OpenSpec 4.2 remains open for interactive CarPlay-display smoke. Apple capability/profile approval and physical vehicle/system-control acceptance remain user-owned and pending. Change remains active and unarchived. |
| Equalizer and effects | Blocked on a cross-platform DSP seam. Android's Media3 service can host optional session-bound platform effects; iOS and macOS currently use AVAudioPlayer, which has no attachable multiband EQ graph. Do not ship a shared EQ setting that silently no-ops or behaves differently by platform. A cross-platform implementation needs a supported PCM/DSP graph or a separately approved platform-capability contract; replacing both Apple audio backends would also have to preserve native session/remote controls, route and interruption handling, file-format support, ReplayGain/sleep gain composition, and dual-voice crossfade. |
| Normalization and transitions | ReplayGain is integrated; crossfade is implemented with persisted Off/3/5/8-second choices and genuine dual-player transitions on Android, iOS and macOS. Gapless is integrated into `main`; physical audible/device acceptance remains user-owned and pending. |
| Lyrics | Local `.lrc` and embedded lyrics only; remote lyrics requires a separate privacy/network decision. |
| Output and session settings | Output/session status, automatic-resume policy, cache clearing, and interruption preferences. |

Output and session settings are integrated: Settings reports only platform-verified active output names (or an explicit unavailable state), persists Follow system recommendation/Never interruption-resume policy, and clears only Coil artwork memory/disk caches. Android transient-focus resume is generation- and explicit-intent-fenced; iOS honors `shouldResume` only under policy; macOS keeps route-loss playback paused and queries the active Core Audio device without selecting outputs. Automated acceptance is complete; physical interruption, route, background, UI/accessibility and device acceptance remains user-owned.

Local and embedded lyrics are integrated into `main`: bounded same-stem `.lrc` sidecars take precedence over bounded TagLib `LYRICS` metadata, schema v10 persists the selected text, and Now Playing provides localized timed/plain presentation. User-owned visual/accessibility acceptance remains pending.

Gapless playback is integrated into `main`: persisted Off/On policy; two-second bounded successor-preload window; generation/run/occurrence-fenced promotion at the outgoing completion boundary; failure recovery; and composition with crossfade precedence, ReplayGain and track-count sleep timers. Android, iOS and macOS use the existing two-voice native seam. Focused controller/platform, preference/Settings, formatting, Detekt, architecture and OpenSpec checks passed. User-owned audible gaplessness, interruptions, background, route, system-control and device acceptance remains pending; no full repository suite or Android APK is claimed.

Architecture Refactor V2 (`ADR 0003`, `openspec/changes/architecture-refactor-v2`) is integrated into `main`: removed dead `:shared -> :taglib` wiring and narrowed `api(...)` edges; moved `PlaybackQueueContent` and `queue_*` resources/tests from `:feature:playlists:impl` to `:feature:nowplaying` (with `QueueOccurrence` in `:core:model` and `FeatureDismissal` / `LazyArtworkImage` in `:core:ui`); consolidated 6 preference stores and 5 owners into `:core:preferences` backed by a unified DataStore with one-time legacy file migration and `SerializedPreferenceOwner<T>`; eliminated duplicate Settings playback enums and decomposed `SettingsScreen`, `PlaylistScreens`, `LibraryRows`, `SqlDelightLibraryRepository`, `NowPlayingContent`, `LibraryRoutes`, and `LibraryAppShell`; extracted `PlaybackModels`, `PlatformPlaybackEngine`, `PlaybackInternalModels`, `PlaybackCheckpointTransport`, `PlaybackQueueEngine`, `PlaybackGainCalculator`, `PlaybackTransitions`, `PlaybackSleepTimer`, and `PlaybackSessionCoordinator` into `:core:playback`; consolidated platform path/context helpers into `:core:platform` and unified `commonMainImplementation`-only feature allow-list rules; added explicit `IOSPlatformBridges` / `startSharedIOSApp` bootstrap and deduplicated `IOSLibraryImport.kt` against Swift `LibraryImportPolicies.swift`. Pre-existing environment/baseline blockers remain recorded in `progress.md` (`:androidApp:assembleDebug` compileSdk 37.0 vs 37.2 AAR metadata, pre-existing `MusicProgressScrubberTest.kt:73` float precision failure, and intermittent `PlaybackControllerTest` hang).

### P2 — intentionally later

- Cloud or multi-device synchronization.
- Streaming services, accounts, social sharing, and recommendations.
- Windows/Linux packaging.
- Share/export/open-in capabilities beyond the current playlist backup flow.

## Release evidence rule

Automated tests and compilation are necessary but not sufficient for UI, picker, system-media, accessibility, or audible playback claims. **Verification ownership:** the user performs and reports manual device/UI/listening/system-control acceptance; the implementation owner runs automated tests, builds, and static checks. Until the user reports a scenario's result, record it as pending rather than passed. Manual ownership does not waive automated verification or silently close an OpenSpec acceptance task. Record manual evidence separately for:

- Android/iOS device behavior and macOS system controls.
- Files/folder selection, scanning, restart, and playable imported media.
- Compact/wide, light/dark, Chinese/English/CJK rendering, accessibility, long press/drag, predictive Back, and system panels.

## Historical delivery record

Completed implementation history, command output, review evidence, and superseded decisions are intentionally maintained in [`progress.md`](progress.md), commit history, and archived OpenSpec changes. Keeping that evidence out of the active roadmap prevents historical acceptance notes from obscuring current release priorities.
