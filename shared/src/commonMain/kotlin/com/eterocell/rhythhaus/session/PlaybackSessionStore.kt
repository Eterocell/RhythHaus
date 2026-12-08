package com.eterocell.rhythhaus.session

import com.eterocell.rhythhaus.library.LibraryDatabase

/**
 * Creates the playback session store backed by the shared [LibraryDatabase].
 *
 * The platform implementation also supplies the legacy Preferences source used
 * for the one-time import of sessions written before the database migration.
 */
expect fun createPlaybackSessionStore(
    database: LibraryDatabase
): PlaybackSessionStore
