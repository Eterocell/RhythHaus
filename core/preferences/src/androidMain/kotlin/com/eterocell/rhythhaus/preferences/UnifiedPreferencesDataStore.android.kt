package com.eterocell.rhythhaus.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.eterocell.rhythhaus.platform.PlatformAndroidContext
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okio.Path.Companion.toOkioPath

private val androidUnifiedDataStore: DataStore<Preferences> by lazy {
    val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    val dir = PlatformAndroidContext.applicationContext.filesDir
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        migrations =
            listOf(
                LegacyPreferenceFilesMigration(
                    legacyFiles = {
                        LEGACY_PREFERENCE_FILE_NAMES.map {
                            File(dir, it).toOkioPath()
                        }
                    },
                    scope = scope,
                ),
            ),
        scope = scope,
        produceFile = { File(dir, UNIFIED_PREFERENCES_FILE_NAME).toOkioPath() },
    )
}

/** Returns the process-wide unified Android preferences DataStore. */
public actual fun unifiedPreferencesDataStore(): DataStore<Preferences> =
    androidUnifiedDataStore
