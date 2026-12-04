package com.eterocell.rhythhaus.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.eterocell.rhythhaus.library.impl.appLocalMusicFolderPath
import kotlinx.cinterop.ExperimentalForeignApi
import org.jetbrains.compose.resources.stringResource
import platform.Foundation.NSFileManager
import rhythhaus.shared.generated.resources.Res
import rhythhaus.shared.generated.resources.folder_picker_error_prepare

@Composable
actual fun rememberPlatformFolderPickerLauncher(
    onResult: (PlatformFolderPickResult) -> Unit,
    onRecoveryResult: (String, LibrarySource) -> Unit,
): PlatformFolderPickerLauncher {
    val currentOnResult = rememberUpdatedState(onResult)
    val currentOnRecoveryResult = rememberUpdatedState(onRecoveryResult)
    val message = stringResource(Res.string.folder_picker_error_prepare)
    val currentMessage = rememberUpdatedState(message)
    return remember {
        IosLibraryImportLauncher(
            { currentMessage.value },
            { currentOnResult.value(it) },
            { id, source -> currentOnRecoveryResult.value(id, source) },
        )
    }
}

/**
 * Non-Compose owner of the iOS import lifecycle, directly covered by iosTest.
 */
internal class IosLibraryImportLauncher(
    private val couldNotPrepareMessage: () -> String,
    private val onResult: (PlatformFolderPickResult) -> Unit,
    private val onRecoveryResult: (String, LibrarySource) -> Unit = { _, _ -> },
) : PlatformFolderPickerLauncher {
    private val importActive = mutableStateOf(false)

    override val isAvailable: Boolean
        get() = IOSLibraryImportBridge.provider != null

    // Files.app selections from outside this source are imported into this
    // managed source, so this action remains available after its first scan.
    override val supportsAdditionalSources: Boolean = true

    override val isImportActive: Boolean
        get() = importActive.value

    override fun launch() {
        if (!iosImportLaunchAllowed(importActive.value)) return
        val destinationPath = runCatching {
            ensureAppLocalMusicFolder()
        }
            .getOrElse {
                onResult(
                    PlatformFolderPickResult.Failure(couldNotPrepareMessage()))
                return
            }
        val provider = IOSLibraryImportBridge.provider
        if (provider == null) {
            onResult(
                PlatformFolderPickResult.Unavailable(couldNotPrepareMessage()))
            return
        }
        importActive.value = true
        val completion =
            object : IOSLibraryImportCompletion {
                override fun complete(
                    status: Int,
                    imported: Int,
                    duplicates: Int,
                    unsupported: Int,
                    failed: Int,
                    message: String?,
                ) {
                    importActive.value = false
                    onResult(
                        iosLibraryImportPickResult(
                            destinationFolderPath = destinationPath,
                            status = status,
                            imported = imported,
                            duplicates = duplicates,
                            unsupported = unsupported,
                            failed = failed,
                            message = message,
                        ),
                    )
                }
            }
        runCatching { provider.importAudio(destinationPath, completion) }
            .onFailure {
                importActive.value = false
                onResult(
                    PlatformFolderPickResult.Failure(couldNotPrepareMessage()))
            }
    }

    override fun launchForRecovery(sourceId: String) {
        if (!iosImportLaunchAllowed(importActive.value)) return
        importActive.value = true
        val source = runCatching {
            val path = ensureAppLocalMusicFolder()
            LibrarySource(
                id = "ios-app-local",
                platformKind = LibraryPlatformKind.IosAppLocal,
                displayName = "RhythHaus",
                handle = path,
                createdAtEpochMillis = 0L,
            )
        }
            .getOrElse {
                importActive.value = false
                onResult(
                    PlatformFolderPickResult.Failure(couldNotPrepareMessage()))
                return
            }
        importActive.value = false
        onRecoveryResult(sourceId, source)
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun ensureAppLocalMusicFolder(
    folder: String = appLocalMusicFolderPath()
): String {
    check(
        NSFileManager.defaultManager.createDirectoryAtPath(
            path = folder,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )) {
            "Could not create the app-local music directory: $folder"
        }
    return folder
}
