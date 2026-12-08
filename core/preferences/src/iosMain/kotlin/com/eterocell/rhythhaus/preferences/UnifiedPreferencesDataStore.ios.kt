package com.eterocell.rhythhaus.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.eterocell.rhythhaus.platform.iosPreferenceFilePath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okio.Path.Companion.toPath

private val iosUnifiedDataStore: DataStore<Preferences> by lazy {
    val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        migrations =
            listOf(
                LegacyPreferenceFilesMigration(
                    legacyFiles = {
                        LEGACY_PREFERENCE_FILE_NAMES.mapNotNull { name ->
                            runCatching { iosPreferenceFilePath(name).toPath() }
                                .getOrNull()
                        }
                    },
                    scope = scope,
                ),
            ),
        scope = scope,
        produceFile = {
            iosPreferenceFilePath(UNIFIED_PREFERENCES_FILE_NAME).toPath()
        },
    )
}

/** Returns the process-wide unified iOS preferences DataStore. */
public actual fun unifiedPreferencesDataStore(): DataStore<Preferences> =
    iosUnifiedDataStore
