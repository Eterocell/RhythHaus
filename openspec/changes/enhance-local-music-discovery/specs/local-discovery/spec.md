## ADDED Requirements

### Requirement: Group matching collections
Search SHALL preserve distinct album identities and track order.

#### Scenario: Group matching collections
- **WHEN** a user returns from a collection
- **THEN** the query and result anchor are restored without playback

### Requirement: Surface local recent music
Blank search SHALL exclude inaccessible history and offer import for an empty library.

#### Scenario: Surface local recent music
- **WHEN** a recent track loses access
- **THEN** it is no longer offered for playback

### Requirement: Shorten first playback
Onboarding SHALL retain Skip, Back, retry and platform guidance without automatic access requests.

#### Scenario: Shorten first playback
- **WHEN** an import is cancelled or denied
- **THEN** existing songs remain available without autoplay
