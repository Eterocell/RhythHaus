package com.eterocell.rhythhaus.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.util.Properties
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.library.generated.resources.Res
import rhythhaus.feature.library.generated.resources.folder_picker_error_select

/**
 * Creates the JVM native folder picker launcher.
 *
 * Called by the Shared platform actual; the JVM platform owns this
 * implementation inside the library feature.
 *
 * @param onResult callback invoked with the folder-pick result.
 */
@Composable
public fun rememberJvmPlatformFolderPickerLauncher(
    onResult: (PlatformFolderPickResult) -> Unit,
): PlatformFolderPickerLauncher {
    val couldNotSelectMessage =
        stringResource(Res.string.folder_picker_error_select)
    return remember(onResult, couldNotSelectMessage) {
        object : PlatformFolderPickerLauncher {
            override val isAvailable: Boolean = true
            override val supportsAdditionalSources: Boolean = true

            override fun launch() = launch(null)

            override fun launchForRecovery(sourceId: String) = launch(sourceId)

            private fun launch(recoverySourceId: String?) {
                val result =
                    runCatching {
                        when (val folder = openNativeFolderDialog()) {
                            null -> PlatformFolderPickResult.Cancelled
                            else ->
                                PlatformFolderPickResult.Success(
                                    folder.toJvmFolderSource(),
                                    recoverySourceId = recoverySourceId,
                                )
                        }
                    }
                        .getOrElse { throwable ->
                            PlatformFolderPickResult.Failure(
                                message = couldNotSelectMessage,
                                cause =
                                    throwable.message
                                        ?: throwable::class.simpleName,
                            )
                        }
                onResult(result)
            }
        }
    }
}

internal fun <T> withDirectoryFileDialogMode(
    properties: Properties = System.getProperties(),
    block: () -> T,
): T = withJvmFileDialogMode(directories = true, properties, block)

private fun openNativeFolderDialog(): File? =
    withDirectoryFileDialogMode {
        val dialog =
            FileDialog(null as Frame?, "Choose music folder", FileDialog.LOAD)
                .apply {
                    directory = System.getProperty("user.home")
                }
        try {
            dialog.isVisible = true
            val selected =
                dialog.files?.firstOrNull()
                    ?: dialog.file?.let { File(dialog.directory ?: "", it) }
            selected?.takeIf { it.isDirectory }
        } finally {
            dialog.dispose()
        }
    }

private fun File.toJvmFolderSource(): LibrarySource =
    canonicalPath.let { canonical ->
        LibrarySource(
            id = jvmFolderSourceId(canonical),
            platformKind = LibraryPlatformKind.JvmFolder,
            displayName = name.ifBlank { canonical },
            handle = canonical,
            createdAtEpochMillis = System.currentTimeMillis(),
        )
    }
