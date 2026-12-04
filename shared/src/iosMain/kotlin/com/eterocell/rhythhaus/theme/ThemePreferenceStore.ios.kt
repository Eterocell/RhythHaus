package com.eterocell.rhythhaus.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import com.eterocell.rhythhaus.iosPreferencePath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private const val ThemePreferenceFileName = "theme.preferences_pb"

private val themeDataStore by lazy {
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler =
            ReplaceFileCorruptionHandler { emptyPreferences() },
        migrations = emptyList(),
        scope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
        produceFile = { iosPreferencePath(ThemePreferenceFileName) },
    )
}

actual fun createThemePreferenceStore(): ThemePreferenceStore =
    DataStoreThemePreferenceStore(themeDataStore)

@Composable actual fun systemPrefersDarkTheme(): Boolean = isSystemInDarkTheme()
