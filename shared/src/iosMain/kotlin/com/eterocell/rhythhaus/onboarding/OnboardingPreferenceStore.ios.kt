package com.eterocell.rhythhaus.onboarding

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import com.eterocell.rhythhaus.iosPreferencePath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private const val OnboardingPreferenceFileName = "onboarding.preferences_pb"

private val onboardingDataStore by lazy {
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        migrations = emptyList(),
        scope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
        produceFile = { iosPreferencePath(OnboardingPreferenceFileName) },
    )
}

public actual fun createOnboardingPreferenceStore(): OnboardingPreferenceStore =
    DataStoreOnboardingPreferenceStore(onboardingDataStore)
