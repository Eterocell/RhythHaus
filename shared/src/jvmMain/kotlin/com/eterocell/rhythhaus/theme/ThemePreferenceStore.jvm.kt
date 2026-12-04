package com.eterocell.rhythhaus.theme

import com.eterocell.rhythhaus.jvmAppDataFile
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okio.Path.Companion.toOkioPath

private const val ThemePreferenceFileName = "theme.preferences_pb"

private val themeDataStore by lazy {
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler =
            ReplaceFileCorruptionHandler { emptyPreferences() },
        migrations = emptyList(),
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = { defaultThemePreferenceFile().toOkioPath() },
    )
}

actual fun createThemePreferenceStore(): ThemePreferenceStore =
    DataStoreThemePreferenceStore(themeDataStore)

private fun defaultThemePreferenceFile(): File =
    jvmAppDataFile("Library/Application Support/RhythHaus/$ThemePreferenceFileName")

@Composable actual fun systemPrefersDarkTheme(): Boolean = isSystemInDarkTheme()
