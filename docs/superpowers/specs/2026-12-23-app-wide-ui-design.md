# Studio app-wide refinement

Extend the listening refinements to the entire Studio shell, including management, details, discovery and host interaction. Existing palette choices and user data must survive.

Use semantic Haus tokens instead of a replacement theme or parallel component kit. Primary actions use paired palette colors; restrained tonal layers distinguish grouped content from chrome. Keep a single state and navigation owner. Never add loading delays or pretend missing content is loading. Motion follows system scale, with direct reduced-motion endpoints. No new dependencies, storage, system permission requests or build migrations.

The app SHALL use palette-aware action, text, shape and surface roles. A user changes palette or appearance, primary actions and supporting labels retain distinct contrast and touch targets.

Settings, playlists, collection details and listening surfaces SHALL separate headings, supporting metadata and actions. A long name or large font is used, content remains scrollable and actions reachable without changing playback.

Pending, empty and failed surfaces SHALL have distinguishable localized feedback. Loading ends without data, decorative placeholders disappear and an appropriate empty or recovery state is exposed.

The app SHALL preserve identity through transitions and provide press feedback. Motion is reduced or interrupted, the destination is immediately usable with no duplicate focus owner.

Platform interactions SHALL respect input capability and navigation ownership. A desktop pointer or platform back is used, appropriate affordances appear and the topmost surface handles dismissal first.
