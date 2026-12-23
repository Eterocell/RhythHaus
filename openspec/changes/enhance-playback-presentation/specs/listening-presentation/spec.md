## ADDED Requirements

### Requirement: Compact controls
Compact seek, transport, utility, recovery, timer and queue actions SHALL have at least 48 dp in both axes and remain reachable as artwork shrinks.

#### Scenario: Short window
- **WHEN** the user opens a failed track at large type
- **THEN** recovery, seek and transport remain reachable without shrinking targets

### Requirement: Queue disclosure
Compact rows SHALL offer drag and accessible menu actions by occurrence, preserving desktop alternatives.

#### Scenario: Duplicate song
- **WHEN** a user moves the second occurrence
- **THEN** only the chosen occurrence moves and playback remains unchanged

### Requirement: Lyric following
Timed lyrics SHALL follow the active line near center until manual browsing, with a localized return action and immediate reduced-motion positioning.

#### Scenario: Reading ahead
- **WHEN** the user scrolls manually and playback seeks
- **THEN** highlighting continues without forced scrolling until resume, reopening or occurrence change
