package com.eterocell.rhythhaus.playback

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import com.eterocell.rhythhaus.iosPreferencePath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private const val CrossfadePreferenceFileName = "crossfade.preferences_pb"

private val crossfadePreferenceStore by lazy {
    val dataStore =
        PreferenceDataStoreFactory.createWithPath(
            corruptionHandler =
                ReplaceFileCorruptionHandler { emptyPreferences() },
            migrations = emptyList(),
            scope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
            produceFile = { iosPreferencePath(CrossfadePreferenceFileName) },
        )
    DataStoreCrossfadePreferenceStore(dataStore)
}

public actual fun createCrossfadePreferenceStore(): CrossfadePreferenceStore =
    crossfadePreferenceStore
