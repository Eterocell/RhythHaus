## ADDED Requirements

### Requirement: Responsive query controls
Flat library modes SHALL show a visible result count and combine direction with Sort and source with Filters on compact surfaces, preserving individual removal and clear-all behavior.

#### Scenario: Source disconnects
- **WHEN** a selected source disappears
- **THEN** the filter remains active and removable rather than playing unrelated tracks

### Requirement: Collection hierarchy
Album and artist groups SHALL use responsive square artwork tiles and open details without starting track playback.

#### Scenario: Missing artwork
- **WHEN** a collection has no artwork
- **THEN** its named fallback retains the artwork slot and the same detail action
