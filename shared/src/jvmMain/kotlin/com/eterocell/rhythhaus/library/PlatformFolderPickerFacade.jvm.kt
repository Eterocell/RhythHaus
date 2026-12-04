package com.eterocell.rhythhaus.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState

/**
 * Creates the JVM native folder picker launcher.
 *
 * @param onResult callback invoked with the folder-pick result.
 */
@Composable
actual fun rememberPlatformFolderPickerLauncher(
    onResult: (PlatformFolderPickResult) -> Unit,
    onRecoveryResult: (String, LibrarySource) -> Unit,
): PlatformFolderPickerLauncher {
    val currentOnResult = rememberUpdatedState(onResult)
    val currentOnRecoveryResult = rememberUpdatedState(onRecoveryResult)
    return rememberJvmPlatformFolderPickerLauncher { result ->
        val success = result as? PlatformFolderPickResult.Success
        val recoverySourceId = success?.recoverySourceId
        if (success != null && !recoverySourceId.isNullOrBlank()) {
            currentOnRecoveryResult.value(recoverySourceId, success.source)
        } else {
            currentOnResult.value(result)
        }
    }
}
