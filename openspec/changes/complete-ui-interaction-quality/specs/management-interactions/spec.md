## ADDED Requirements

### Requirement: Clarify management actions
Management surfaces SHALL distinguish editable and smart lists and retain drafts after failed writes.

#### Scenario: Clarify management actions
- **WHEN** a save fails or a write is unavailable
- **THEN** the reason is visible and cancellation is available without losing unrelated changes

### Requirement: Respect accessible transitions
Interactive surfaces SHALL keep focus on visible controls and respect reduced motion.

#### Scenario: Respect accessible transitions
- **WHEN** a focused item disappears or a modal closes
- **THEN** focus returns to a reachable survivor without invoking it
