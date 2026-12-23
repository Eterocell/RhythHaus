## ADDED Requirements

### Requirement: Studio hierarchy
The app SHALL use palette-aware action, text, shape and surface roles.

#### Scenario: Studio hierarchy
- **WHEN** a user changes palette or appearance
- **THEN** primary actions and supporting labels retain distinct contrast and touch targets

### Requirement: Page composition
Settings, playlists, collection details and listening surfaces SHALL separate headings, supporting metadata and actions.

#### Scenario: Page composition
- **WHEN** a long name or large font is used
- **THEN** content remains scrollable and actions reachable without changing playback

### Requirement: Feedback states
Pending, empty and failed surfaces SHALL have distinguishable localized feedback.

#### Scenario: Feedback states
- **WHEN** loading ends without data
- **THEN** decorative placeholders disappear and an appropriate empty or recovery state is exposed

### Requirement: Continuous navigation
The app SHALL preserve identity through transitions and provide press feedback.

#### Scenario: Continuous navigation
- **WHEN** motion is reduced or interrupted
- **THEN** the destination is immediately usable with no duplicate focus owner

### Requirement: Host behavior
Platform interactions SHALL respect input capability and navigation ownership.

#### Scenario: Host behavior
- **WHEN** a desktop pointer or platform Back is used
- **THEN** appropriate affordances appear and the topmost surface handles dismissal first
