## Context

Extend the listening refinements to the entire Studio shell, including management, details, discovery and host interaction. Existing palette choices and user data must survive.

## Decisions

Use semantic Haus tokens instead of a replacement theme or parallel component kit. Primary actions use paired palette colors; restrained tonal layers distinguish grouped content from chrome. Keep a single state and navigation owner. Never add loading delays or pretend missing content is loading. Motion follows system scale, with direct reduced-motion endpoints. No new dependencies, storage, system permission requests or build migrations.

## Verification

Use the focused checks and native evidence matrix in [the approved plan](../../../docs/superpowers/plans/2026-12-23-app-wide-ui.md).
