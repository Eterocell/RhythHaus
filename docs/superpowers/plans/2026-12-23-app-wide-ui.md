# App-wide UI implementation plan

**Goal:** Extend the listening refinements to the entire Studio shell, including management, details, discovery and host interaction. Existing palette choices and user data must survive.

**Architecture:** Use semantic Haus tokens instead of a replacement theme or parallel component kit. Primary actions use paired palette colors; restrained tonal layers distinguish grouped content from chrome. Keep a single state and navigation owner. Never add loading delays or pretend missing content is loading. Motion follows system scale, with direct reduced-motion endpoints. No new dependencies, storage, system permission requests or build migrations.

**Stack:** Kotlin Multiplatform, Compose, existing JVM Skiko and host checks. Execute sequentially via [OpenSpec tasks](../../../openspec/changes/finish-app-wide-ui-experience/tasks.md).

- [x] core/ui: align primary actions and tokens; run ThemePaletteContractTest, ThemeTest, HausClickableJvmTest and dialog tests.
- [x] Refine SettingsScreen, playlist hub/detail/editor, library detail headers and now playing roles. Verify affected settings, playlist, drill-down and player JVM tests at compact and wide sizes.
- [x] Render real pending, empty and failed states in shell, search and library; verify transitions, localization and semantics with shell, scan and search JVM tests.
- [x] Unify shell player continuity and control feedback; exercise interrupted, zero-scale and keyboard input.
- [x] Verify Android Back, iOS swipe and macOS pointer/keyboard behavior with gesture, shell and desktop checks.
- [x] Inspect rendered evidence, re-evaluate outstanding UI changes and document native blockers in progress.md.
