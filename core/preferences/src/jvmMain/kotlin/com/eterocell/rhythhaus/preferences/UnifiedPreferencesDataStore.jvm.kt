package com.eterocell.rhythhaus.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.eterocell.rhythhaus.platform.jvmAppDataFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okio.Path.Companion.toOkioPath

private const val JvmPreferencesDir = "Library/Application Support/RhythHaus"

private val jvmUnifiedDataStore: DataStore<Preferences> by lazy {
    val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        migrations =
            listOf(
                LegacyPreferenceFilesMigration(
                    legacyFiles = {
                        LEGACY_PREFERENCE_FILE_NAMES.map {
                            jvmAppDataFile("$JvmPreferencesDir/$it")
                                .toOkioPath()
                        }
                    },
                    scope = scope,
                ),
            ),
        scope = scope,
        produceFile = {
            jvmAppDataFile("$JvmPreferencesDir/$UNIFIED_PREFERENCES_FILE_NAME")
                .toOkioPath()
        },
    )
}

/** Returns the process-wide unified JVM preferences DataStore. */
public actual fun unifiedPreferencesDataStore(): DataStore<Preferences> =
    jvmUnifiedDataStore
