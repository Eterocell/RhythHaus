# Design

## Context

First change in the [six-change design](../../../docs/superpowers/specs/2026-12-23-listening-experience-design.md). See [tasks 1A–C](../../../docs/superpowers/plans/2026-12-23-listening-experience.md) for affected files, checks and handoff.

## Goals / Non-Goals

Protect compact metadata, align transport affordances with controller truth and scope search offsets to a term. Do not redesign navigation, change playback order, implement grouped results or revisit December acceptance.

## Decisions

1. Use the actual dock allocation before its own padding. Three actions consume 280 dp with artwork, gaps and margins. Reserving 120 dp for metadata yields a 400 dp threshold. Removing one 48 dp button and one 10 dp gap recovers 58 dp without shrinking controls. A global shell breakpoint would hide Queue on many widths that can accommodate it.
2. Keep the existing expanded Queue entry. Send artist independently from the localized artist/album string. Preserve the shell's noninteractive and unmeasured gates. Restore focus to expansion if the focused Queue shortcut disappears.
3. Use controller availability for the rendered snapshot rather than list indices, which are unreliable under shuffle, repeat and duplicates. Distinguish disabled actions from a suppressed dock. Prevent disabled nested taps from bubbling into the expansion action.
4. Route explicit typing and clearing through a single edit path. Compare trimmed terms ignoring case like the matcher. Reset both visible and route-saved coordinates, not only the current list. Do not key an unconditional launch effect on query: initialization can overwrite restoration. Reproduce the suspected stale position before selecting a fix.

## Risks / Trade-offs

Queue costs one more tap below 400 dp; verify its expanded entry at short heights and large text. Check focus across resize, disabled input propagation and stale scroll reports after rapid edits. Use the same truth on both playback surfaces, not new stored flags. Revert each slice independently if it regresses; no data rollback required.
