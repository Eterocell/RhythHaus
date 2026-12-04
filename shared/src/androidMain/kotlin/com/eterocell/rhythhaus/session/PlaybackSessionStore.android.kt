package com.eterocell.rhythhaus.session

import com.eterocell.rhythhaus.library.LibraryDatabase
import com.eterocell.rhythhaus.library.LibraryDatabaseContext
import java.io.File
import kotlinx.coroutines.Dispatchers
import okio.Path.Companion.toOkioPath

private const val PlaybackSessionPreferenceFileName =
    "playback_session.preferences_pb"

actual fun createPlaybackSessionStore(
    database: LibraryDatabase
): PlaybackSessionStore =
    SqlDelightPlaybackSessionStore(
        database = database.database,
        legacySource =
            DataStorePlaybackSessionLegacySource(
                file = {
                    File(
                            LibraryDatabaseContext.applicationContext.filesDir,
                            PlaybackSessionPreferenceFileName,
                        )
                        .toOkioPath()
                },
                dispatcher = Dispatchers.IO,
            ),
    )
