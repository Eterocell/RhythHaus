package com.eterocell.rhythhaus.session

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import com.eterocell.rhythhaus.iosPreferencePath
import com.eterocell.rhythhaus.library.LibraryDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private const val PlaybackSessionPreferenceFileName =
    "playback_session.preferences_pb"

private val legacyPlaybackSessionDataStore by lazy {
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        migrations = emptyList(),
        scope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
        produceFile = { iosPreferencePath(PlaybackSessionPreferenceFileName) },
    )
}

actual fun createPlaybackSessionStore(
    database: LibraryDatabase
): PlaybackSessionStore =
    SqlDelightPlaybackSessionStore(
        database = database.database,
        legacySource =
            DataStorePlaybackSessionLegacySource(
                legacyPlaybackSessionDataStore),
    )
