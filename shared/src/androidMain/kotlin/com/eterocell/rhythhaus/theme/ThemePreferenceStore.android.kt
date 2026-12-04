package com.eterocell.rhythhaus.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import com.eterocell.rhythhaus.library.LibraryDatabaseContext
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okio.Path.Companion.toOkioPath

private const val ThemePreferenceFileName = "theme.preferences_pb"

private val themeDataStore by lazy {
    val file =
        File(
            LibraryDatabaseContext.applicationContext.filesDir,
            ThemePreferenceFileName)
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler =
            ReplaceFileCorruptionHandler { emptyPreferences() },
        migrations = emptyList(),
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = { file.toOkioPath() },
    )
}

actual fun createThemePreferenceStore(): ThemePreferenceStore =
    DataStoreThemePreferenceStore(themeDataStore)

@Composable actual fun systemPrefersDarkTheme(): Boolean = isSystemInDarkTheme()
