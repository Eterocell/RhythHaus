# Spec Delta

## Purpose

Associate search reading position with the effective user query without losing it on restoration or refresh.

## ADDED Requirements

### Requirement: Search reading position follows user intent

Search SHALL compare terms after trimming outer whitespace and ignoring case. A user edit to a different effective term SHALL reset the first visible result index and pixel offset to zero, including the saved route position.

#### Scenario: Replace a scrolled query
- **WHEN** a listener edits a scrolled query to a different term with multiple pages of matches
- **THEN** the first match is at the top with zero offset

#### Scenario: Clear or rapidly replace a query
- **WHEN** a listener clears, enters an unmatched term or quickly enters successive distinct terms
- **THEN** no previous scroll callback restores an old position and the latest matching term starts at the top

#### Scenario: Equivalent edit or restore
- **WHEN** only case or outer whitespace changes, unchanged results refresh, or the same live query is restored with a valid saved position
- **THEN** the prior result and pixel offset are retained rather than reset by composition
