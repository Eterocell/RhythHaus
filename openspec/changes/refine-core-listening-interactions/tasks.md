# Tasks

Use the [implementation plan](../../../docs/superpowers/plans/2026-12-23-listening-experience.md) in order. Only mark observed outcomes complete.

## 1. Compact dock

- [x] 1.1 Cover 320/360/399/400/430 dp, independent actions, stale presentation, resize focus and expanded Queue access in the 1A tests.
- [x] 1.2 Implement the allocated-width policy and separate artist label, migrate callers and pass the 1A player and shell filters. The existing Track already carries the artist.

## 2. Transport availability

- [x] 2.1 Trace availability from the displayed state; reproduce boundary, singleton, repeat, shuffle and duplicate behavior with the 1B regression cases.
- [x] 2.2 Bind both players to controller capabilities. Verify disabled semantics and blocked pointer/key fall-through, enabled single dispatch and unchanged recovery using the 1B filters.

## 3. Search reading position

- [x] 3.1 Trace local and saved offsets using the 1C edit/restore scenarios and record any confirmed cause before changing behavior. The retained LazyListState emitted (20,0) after replacing Song with Artist.
- [x] 3.2 Implement only the missing edit semantics; verify rapid replacement, clearing, equivalent terms, refresh and restoration with the 1C filters.

## 4. Acceptance

- [ ] 4.1 Run strict validation and affected target checks. Record automated results, native smoke and unavailable targets separately in `progress.md`.
- [ ] 4.2 Record user-owned EN/ZH, theme, large-text, keyboard, touch and playback acceptance for the changed surfaces. Do not substitute JVM tests for observed manual outcomes.
