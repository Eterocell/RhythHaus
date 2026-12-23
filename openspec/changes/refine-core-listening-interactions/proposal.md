# Proposal

## Why

The dock leaves only 40 dp for metadata at 320 dp. Transport availability is distinct from overall shell interactivity, and a new search should not inherit the previous term's reading position. These interactions affect the same everyday journey without requiring a new navigation or playback model.

## What Changes

- Prioritize title and artist on constrained docks, retaining Queue in expanded playback.
- Reflect effective previous/next availability without changing traversal or recovery.
- Distinguish intentional search edits from restoration and refresh.

## Capabilities

### New Capabilities

- `player-transport-presentation`: responsive playback dock and availability across in-app player surfaces.
- `search-result-position`: user-edited search position and restoration.

### Modified Capabilities

None. Shell layout, destination eligibility, dismissal and failure recovery stay unchanged.

## Impact

Shared shell adapters, Now Playing and Search common UI, their JVM tests and existing playback contracts. No media engine, platform service, persistence, dependency or build changes. Later library, discovery and workspace changes are excluded.
