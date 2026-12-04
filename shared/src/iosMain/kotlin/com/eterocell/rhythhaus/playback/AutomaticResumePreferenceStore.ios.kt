package com.eterocell.rhythhaus.playback

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import com.eterocell.rhythhaus.iosPreferencePath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private const val AutomaticResumePreferenceFileName =
    "automatic_resume.preferences_pb"

private val automaticResumePreferenceStore by lazy {
    DataStoreAutomaticResumePreferenceStore(
        PreferenceDataStoreFactory.createWithPath(
            corruptionHandler =
                ReplaceFileCorruptionHandler { emptyPreferences() },
            migrations = emptyList(),
            scope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
            produceFile = {
                iosPreferencePath(AutomaticResumePreferenceFileName)
            },
        ),
    )
}

public actual fun createAutomaticResumePreferenceStore():
    AutomaticResumePreferenceStore = automaticResumePreferenceStore
