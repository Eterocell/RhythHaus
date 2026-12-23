# Spec Delta

## Purpose

Keep current music identifiable and transport actions predictable on compact and expanded in-app playback surfaces.

## ADDED Requirements

### Requirement: Dock adapts to its own width

The interactive dock SHALL retain artwork, title, artist, progress, Next, Play/Pause and tap/swipe expansion. It SHALL use at least 48 dp by 48 dp action targets and SHALL NOT obscure metadata with actions.

#### Scenario: Narrow allocation
- **WHEN** the allocated dock width before its own padding is below 400 dp
- **THEN** it omits the album and direct Queue shortcut, and Queue remains accessible by expanding the player and choosing Queue

#### Scenario: Wider allocation
- **WHEN** the allocated width reaches 400 dp or more
- **THEN** the dock presents the artist/album line and a direct Queue action independent of expansion

#### Scenario: Focused shortcut disappears
- **WHEN** a resize removes a focused Queue shortcut
- **THEN** focus moves to the dock expansion target without opening a panel or changing playback

#### Scenario: Shell suppresses input
- **WHEN** the dock is unmeasured, stale or otherwise noninteractive
- **THEN** it exposes no actionable controls and dispatches no tap, key or swipe callbacks

### Requirement: Transport follows effective traversal

Every rendered in-app Previous or Next transport control on an interactive player SHALL reflect the playback controller's availability for the displayed snapshot and retain its position when disabled. This excludes failure recovery actions.

#### Scenario: No effective successor or predecessor
- **WHEN** the controller reports the corresponding direction unavailable
- **THEN** the control is visibly and semantically disabled and activation neither skips nor expands the player

#### Scenario: Traversal changes
- **WHEN** repeat, shuffle or queue edits make a direction available, including between duplicate track occurrences
- **THEN** the corresponding control enables and a single activation dispatches exactly one command in that direction
