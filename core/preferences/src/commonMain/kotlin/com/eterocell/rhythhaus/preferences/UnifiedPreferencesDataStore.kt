package com.eterocell.rhythhaus.preferences

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import okio.FileSystem
import okio.Path

/** Canonical unified preferences file name. */
public const val UNIFIED_PREFERENCES_FILE_NAME: String =
    "rhythhaus_preferences.preferences_pb"

/**
 * Legacy per-preference DataStore file names migrated once into
 * [UNIFIED_PREFERENCES_FILE_NAME].
 */
public val LEGACY_PREFERENCE_FILE_NAMES: List<String> =
    listOf(
        "theme.preferences_pb",
        "replaygain.preferences_pb",
        "crossfade.preferences_pb",
        "gapless.preferences_pb",
        "automatic_resume.preferences_pb",
        "onboarding.preferences_pb",
    )

private val LegacyMigrationCompletedKey =
    booleanPreferencesKey("unified_legacy_migration_v1")

/**
 * One-time migration that copies keys from legacy per-feature `.preferences_pb`
 * files into the unified DataStore without overwriting keys already present.
 */
internal class LegacyPreferenceFilesMigration(
    private val legacyFiles: () -> List<Path>,
    private val scope: CoroutineScope,
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
) : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        currentData[LegacyMigrationCompletedKey] != true

    override suspend fun migrate(currentData: Preferences): Preferences {
        val merged = mutablePreferencesOf()
        currentData.asMap().forEach { (key, value) ->
            putUntyped(merged, key, value)
        }
        for (legacyPath in legacyFiles()) {
            if (!fileSystem.exists(legacyPath)) continue
            val legacyPrefs =
                readLegacyPreferencesOrNull(legacyPath) ?: continue
            legacyPrefs.asMap().forEach { (key, value) ->
                if (key !in merged) {
                    putUntyped(merged, key, value)
                }
            }
        }
        merged[LegacyMigrationCompletedKey] = true
        return merged.toPreferences()
    }

    override suspend fun cleanUp() = Unit

    private suspend fun readLegacyPreferencesOrNull(path: Path): Preferences? =
        try {
            val legacyStore =
                PreferenceDataStoreFactory.createWithPath(
                    corruptionHandler =
                        ReplaceFileCorruptionHandler { emptyPreferences() },
                    migrations = emptyList(),
                    scope = scope,
                    produceFile = { path },
                )
            legacyStore.data.first()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
}

private fun putUntyped(
    target: androidx.datastore.preferences.core.MutablePreferences,
    key: Preferences.Key<*>,
    value: Any,
) {
    when (value) {
        is String -> target[stringPreferencesKey(key.name)] = value
        is Boolean -> target[booleanPreferencesKey(key.name)] = value
        is Int -> target[intPreferencesKey(key.name)] = value
    }
}

/** Creates or returns the process-wide unified preferences DataStore. */
public expect fun unifiedPreferencesDataStore(): DataStore<Preferences>
