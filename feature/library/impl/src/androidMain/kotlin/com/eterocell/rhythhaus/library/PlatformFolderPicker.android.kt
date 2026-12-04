package com.eterocell.rhythhaus.library

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.documentfile.provider.DocumentFile
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.library.generated.resources.Res
import rhythhaus.feature.library.generated.resources.folder_picker_error_access

/**
 * Creates the Android SAF tree folder picker launcher.
 *
 * Called by the Shared platform actual; the Android platform owns this
 * implementation inside the library feature.
 *
 * Provider lookups run off the main thread so the activity-result callback does
 * not block the UI while a DocumentsProvider answers.
 *
 * @param onResult callback invoked with the folder-pick result.
 */
@Composable
public fun rememberAndroidPlatformFolderPickerLauncher(
    onResult: (PlatformFolderPickResult) -> Unit,
): PlatformFolderPickerLauncher {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val targetSourceIdState = remember { mutableStateOf<String?>(null) }
    val couldNotAccessMessage =
        stringResource(Res.string.folder_picker_error_access)
    val launcher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocumentTree()) { uri ->
                if (uri == null) {
                    onResult(PlatformFolderPickResult.Cancelled)
                    return@rememberLauncherForActivityResult
                }
                val recoverySourceId = targetSourceIdState.value
                scope.launch {
                    val result =
                        try {
                            val source =
                                withContext(Dispatchers.IO) {
                                    persistTreePermission(context, uri)
                                    uri.toAndroidSafSource(context)
                                }
                            PlatformFolderPickResult.Success(
                                source,
                                recoverySourceId = recoverySourceId,
                            )
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (throwable: Exception) {
                            PlatformFolderPickResult.Failure(
                                message = couldNotAccessMessage,
                                cause =
                                    throwable.message
                                        ?: throwable::class.simpleName,
                            )
                        }
                    onResult(result)
                }
            }

    return remember(launcher) {
        object : PlatformFolderPickerLauncher {
            override val isAvailable: Boolean = true
            override val supportsAdditionalSources: Boolean = true

            override fun launch() {
                targetSourceIdState.value = null
                launcher.launch(null)
            }

            override fun launchForRecovery(sourceId: String) {
                targetSourceIdState.value = sourceId
                launcher.launch(null)
            }
        }
    }
}

private fun persistTreePermission(context: Context, uri: Uri) {
    context.contentResolver.takePersistableUriPermission(
        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
}

private fun Uri.toAndroidSafSource(context: Context): LibrarySource {
    val stableUri = toString()
    val displayName =
        androidSafDisplayName(
            providerName = DocumentFile.fromTreeUri(context, this)?.name,
            lastPathSegment = lastPathSegment,
            stableUri = stableUri,
        )
    return LibrarySource(
        id = androidSafSourceId(stableUri),
        platformKind = LibraryPlatformKind.AndroidSafTree,
        displayName = displayName,
        handle = stableUri,
        createdAtEpochMillis = System.currentTimeMillis(),
    )
}

/**
 * Resolves the display name for a picked SAF tree.
 *
 * The provider's document name is authoritative; providers can report no name,
 * so the tree document id supplies a folder label and the stable URI is the
 * final non-blank fallback.
 */
internal fun androidSafDisplayName(
    providerName: String?,
    lastPathSegment: String?,
    stableUri: String,
): String {
    providerName
        ?.takeIf { it.isNotBlank() }
        ?.let {
            return it
        }
    val documentIdName =
        lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')
    return documentIdName?.takeIf { it.isNotBlank() } ?: stableUri
}
