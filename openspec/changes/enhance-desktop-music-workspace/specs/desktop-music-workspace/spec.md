## ADDED Requirements

### Requirement: Inspect the playing queue
The desktop dock SHALL open one queue beside sufficiently wide content and retain its state on resize.

#### Scenario: Inspect the playing queue
- **WHEN** the user narrows and widens the window
- **THEN** the same queue remains interactive without restarting playback

### Requirement: Browse a music table
Desktop browsing SHALL support sortable metadata, context actions and scoped selection keys.

#### Scenario: Browse a music table
- **WHEN** a row receives a selection gesture
- **THEN** visible order determines the range without claiming editor input
