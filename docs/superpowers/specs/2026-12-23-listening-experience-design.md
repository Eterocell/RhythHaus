# RhythHaus listening experience — coordinated refinement

Direction selected 2026-12-23: full scope, sequential delivery, no additional approval prompts for this planning work. [Implementation plan](../plans/2026-12-23-listening-experience.md). This extends the [December remediation design](2026-12-10-ui-audit-remediation-design.md); it does not certify any native experience.

## Intent and approaches

Make the most common journey — find music, start playback, keep browsing — work on a narrow phone and in a resizable desktop window. A user should always be able to identify the current track, tell which actions will work, and return to the collection they left.

Isolated polish is cheaper but cannot address grouped search or the desktop workspace. Replacing the shell would put existing Back, input, and playback behavior at risk. Use coordinated refinement: six sequential changes with independent acceptance, reusing Haus primitives and the existing player. Only the first change is proposed now. The rest are planned scope, not active changes.

## Invariants

- Android, iOS and macOS only. Keep the Home-rooted stack, compact below 720 dp, rail at 720–999 dp and expanded from 1000 dp. Use available content bounds for individual controls, never width alone to infer pointer capability.
- `:shared` owns navigation, safe areas, input arbitration and cross-feature routing. `:core:ui` owns reusable semantics and visuals. Features render authoritative state; no second queue, favorites store or search index. Preserve the iOS export, media sessions, storage and permission boundaries.
- Use English and Simplified Chinese resources, light/dark/system themes and default, 130% and 200% text. Keep compact actions at least 48 dp in both dimensions; measure effective targets, not glyphs. Never shrink touch areas to achieve desktop density. Provide visible focus and non-color state cues.
- No new dependencies, toolchains, cloud services, recommendations, playback-engine changes, app volume control or Liquid Glass decision. No persistent query log. No schema changes planned; any later storage change requires its own migration and verification.

## 1. Core listening interactions

Use a local width budget rather than the shell category. The current dock consumes 280 dp before metadata: 32 outer + 24 inner + 40 artwork + 144 actions + 40 gaps. Reserve at least 120 dp for metadata before showing a direct Queue button. At 400 dp and above retain all three controls. Below 400 dp keep Next and Play/Pause, title and artist; omit album and reach Queue through expanded Now Playing. This leaves 98 dp at 320 dp. Treat these as layout budgets, not proof of rendered fit. Preserve tap, swipe, progress, stable focus and disabled shell states. Never auto-expand on resize.

Present Previous/Next availability from the controller for the same snapshot on both player surfaces. Keep unavailable controls in place and announced as disabled; activation must not fall through to expansion. Repeat playlist, repeat one, shuffle and duplicates use controller truth. Do not change recovery Skip or platform transport behavior.

Search starts a new result set at index and offset zero only when a user changes the effective term (trimmed, case-insensitive). Clearing also clears saved coordinates. Preserve position on equivalent edits, unchanged refresh, restoration and returning to a still-live destination. An older search must never overwrite a newer position. Confirm the suspected defect before changing code.

## 2. Library and visual hierarchy

Compact toolbar: result count, Sort (field and direction), Filters (favorites, artwork and source). Active filters remain individually removable with Clear all. Retain the unavailable-source state and distinguish no matches from no music. Wider presentations can expose separate controls when they fit. Keep modes, queue order, selection and scroll ownership intact.

Use existing Haus type and spacing roles before adding any. Prioritize title over artist, then duration and contextual actions. Preserve visible playing/paused, selected and unavailable distinctions. Give album and artist collections adaptive grids with stable square artwork, meaningful fallbacks and distinct play-collection versus play-track actions. Keep headers, empty states and safe insets consistent across all six browse modes. Do not redo the December row-density work.

## 3. Expanded playback, queue and lyrics

Use available height as well as width: artwork yields space before title, seeking, transport or recovery. Reserve artwork bounds during loading. Keep favorite, shuffle, repeat, timer, lyrics and Queue discoverable. Retain seek semantics and distinct retry, skip and remove actions.

On compact queue rows, keep a drag handle and an accessible menu for move up/down and remove; retain keyboard and screen-reader alternatives. Preserve occurrence identity, disabled boundaries, confirmations and save-as-playlist. Never mutate by track ID alone.

Timed lyrics start following near the viewport center, clamped at either end. Manual scroll by touch, wheel or keyboard suspends following, including across seeks, while highlighting continues. A localized return action resumes at the current time. New track or reopening starts following again. Keep line metrics stable; use emphasis without reflow. Plain, empty and unavailable lyrics never show a follow action. Reduced motion uses immediate positioning.

## 4. Discovery and first playback

Keep track matching across title, artist and album. Group matching artists and albums by existing library identities, not display name, and show tracks in current search order. Hide empty groups. Collection entries navigate to existing details; only track rows participate in selection and track playback. Restore query and anchor after detail Back. Preserve the existing track-play dismissal and queue policy.

For blank queries use available local recent playback, not persisted search terms. Without history show concise guidance; with no library route to import. No matches offers Clear. Never expose stale or inaccessible history as playable.

Shorten onboarding to the essentials without changing completion or replay policy. Keep Skip, Back, retry and platform-specific guidance. Ask for access only from the import action. Distinguish denied access, cancelled picker, disconnected source, scanning, partial failure, zero tracks and success. Preserve existing tracks on failure. Make discovered songs playable without an extra tutorial or forced autoplay.

## 5. Desktop workspace

Reuse the existing expanded-player queue sidebar where applicable. Add an optional browsing inspector sharing the same queue, not a second interactive copy. Show it only when the main region and inspector both fit. On narrowing use the existing queue surface if open; return focus to the invoker on dismissal. Preserve position, selection and playback through resize.

On pointer-capable macOS present title, artist, album and duration in a dense table when space permits. Sort only by supported fields and use existing order rules. Collapse to rows before clipping actions. Add context menus, Command-toggle and Shift-range selection, scoped Command-A, arrows and Return. Editing, scrubbers, active dialogs and consumed events win over global shortcuts. Reuse Space, Command-F, Command-comma, Escape, drop feedback, hover and scrollbars rather than installing a second dispatcher.

## 6. Management and cross-feature quality

Align playlist hub, manual/smart detail, editing and selection surfaces. Keep counts visible, distinguish destructive actions and preserve confirmation ownership, duplicate order and backup semantics. Group metadata fields and distinguish validation, unsupported writes, save failures and cancellation. Keep draft protection and constrained Settings/About widths; clarify source, appearance and playback groups.

Use existing motion preferences for interruption-safe transitions, including player expansion, overlay dismissal and selection. Restore focus to a surviving semantic target or its logical neighbor. Exclude decorative artwork from redundant announcements. Check high contrast, keyboard-only use, VoiceOver and TalkBack. Measure representative scrolling, progress updates and artwork churn before changing performance-sensitive code; report measurements separately from subjective impressions.

## Completion boundary

Automated regressions, native smoke and manual acceptance are separate evidence. The implementation owner records checks and limitations; the user owns manual visual, input, listening, device and system-control acceptance. Pending manual evidence is not a pass and need not block the next planned change unless it exposes a defect. No stage closes an earlier change by implication.
