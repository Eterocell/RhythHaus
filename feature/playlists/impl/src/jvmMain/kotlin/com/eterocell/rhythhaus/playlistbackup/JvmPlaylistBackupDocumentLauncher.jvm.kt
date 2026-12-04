package com.eterocell.rhythhaus.playlistbackup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.eterocell.rhythhaus.library.withJvmFileDialogMode
import java.awt.FileDialog
import java.awt.Frame
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FilenameFilter
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties
import kotlinx.coroutines.CancellationException

/**
 * Remembers the JVM file-dialog launcher and routes each terminal outcome to
 * Shared.
 *
 * The returned launcher normalizes the selected backup filename and applies the
 * neutral 4 MiB open bound before delivering a feature result.
 */
@Composable
public fun rememberJvmPlaylistBackupDocumentLauncher(
    onSaveResult: (PlaylistBackupDocumentSaveResult) -> Unit,
    onOpenResult: (PlaylistBackupDocumentOpenResult) -> Unit,
): PlaylistBackupDocumentLauncher {
    val currentSaveResult = rememberUpdatedState(onSaveResult)
    val currentOpenResult = rememberUpdatedState(onOpenResult)
    return remember {
        object : PlaylistBackupDocumentLauncher {
            override val isAvailable: Boolean = true

            override fun save(suggestedFileName: String, bytes: ByteArray) {
                save(
                    suggestedFileName,
                    bytes,
                    PlaylistDocumentFormat.RhythHausJson,
                )
            }

            override fun save(
                suggestedFileName: String,
                bytes: ByteArray,
                format: PlaylistDocumentFormat,
            ) {
                val result =
                    saveJvmPlaylistBackupDocument(
                        bytes = bytes,
                        format = format,
                        selectFile = {
                            openJvmPlaylistBackupDialog(
                                FileDialog.SAVE,
                                playlistDocumentFileName(
                                    suggestedFileName, format),
                                format,
                            )
                        },
                        writeFile = { file, payload ->
                            writeJvmPlaylistBackupAtomically(file, payload)
                        },
                    )
                currentSaveResult.value(result)
            }

            override fun open() {
                open(PlaylistDocumentFormat.RhythHausJson)
            }

            override fun open(format: PlaylistDocumentFormat) {
                val result =
                    openJvmPlaylistBackupDocument(
                        selectFile = {
                            openJvmPlaylistBackupDialog(
                                FileDialog.LOAD, null, format)
                        },
                        readFile = { file ->
                            file
                                .inputStream()
                                .use(::readJvmPlaylistBackupBounded)
                        },
                    )
                currentOpenResult.value(result)
            }
        }
    }
}

internal fun writeJvmPlaylistBackupAtomically(
    destination: File,
    bytes: ByteArray,
    writeTemporary: (File, ByteArray) -> Unit = { file, payload ->
        file.outputStream().use { it.write(payload) }
    },
) {
    val target = destination.toPath().toAbsolutePath()
    val temporary =
        Files.createTempFile(target.parent, ".playlist-backup-", ".tmp")
    try {
        writeTemporary(temporary.toFile(), bytes)
        Files.move(
            temporary,
            target,
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING,
        )
    } finally {
        Files.deleteIfExists(temporary)
    }
}

internal fun saveJvmPlaylistBackupDocument(
    bytes: ByteArray,
    format: PlaylistDocumentFormat,
    selectFile: () -> File?,
    writeFile: (File, ByteArray) -> Unit,
): PlaylistBackupDocumentSaveResult =
    try {
        val selected =
            selectFile() ?: return PlaylistBackupDocumentSaveResult.Cancelled
        val destination =
            File(
                selected.parentFile,
                playlistDocumentFileName(selected.name, format))
        writeFile(destination, bytes)
        PlaylistBackupDocumentSaveResult.Success
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (exception: Exception) {
        PlaylistBackupDocumentSaveResult.Failure(
            exception.message ?: "Could not save playlist backup")
    }

internal fun saveJvmPlaylistBackupDocument(
    bytes: ByteArray,
    selectFile: () -> File?,
    writeFile: (File, ByteArray) -> Unit,
): PlaylistBackupDocumentSaveResult =
    saveJvmPlaylistBackupDocument(
        bytes = bytes,
        format = PlaylistDocumentFormat.RhythHausJson,
        selectFile = selectFile,
        writeFile = writeFile,
    )

internal fun openJvmPlaylistBackupDocument(
    selectFile: () -> File?,
    readFile: (File) -> ByteArray,
): PlaylistBackupDocumentOpenResult =
    try {
        val selected =
            selectFile() ?: return PlaylistBackupDocumentOpenResult.Cancelled
        val bytes = readFile(selected)
        if (bytes.size > PlaylistBackupMaxBytes) {
            PlaylistBackupDocumentOpenResult.TooLarge(PlaylistBackupMaxBytes)
        } else {
            PlaylistBackupDocumentOpenResult.Success(bytes)
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (exception: Exception) {
        PlaylistBackupDocumentOpenResult.Failure(
            exception.message ?: "Could not open playlist backup")
    }

internal fun <T> withJvmDocumentDialogMode(
    properties: Properties = System.getProperties(),
    block: () -> T,
): T = withJvmFileDialogMode(directories = false, properties, block)

private fun openJvmPlaylistBackupDialog(
    mode: Int,
    suggestedFileName: String?,
    format: PlaylistDocumentFormat,
): File? = withJvmDocumentDialogMode {
    val dialog =
        FileDialog(
            null as Frame?,
            if (mode == FileDialog.SAVE) "Export playlist backup"
            else "Import playlist backup",
            mode)
    try {
        dialog.directory = System.getProperty("user.home")
        dialog.file = suggestedFileName
        dialog.filenameFilter = playlistDocumentExtensionFilter(format)
        dialog.isVisible = true
        dialog.files.firstOrNull()
            ?: dialog.file?.let { File(dialog.directory ?: "", it) }
    } finally {
        dialog.dispose()
    }
}

internal fun playlistDocumentExtensionFilter(
    format: PlaylistDocumentFormat,
): FilenameFilter = FilenameFilter { _, name ->
    name.endsWith(format.extension, ignoreCase = true)
}

internal fun readJvmPlaylistBackupBounded(input: InputStream): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var remaining = PlaylistBackupMaxBytes + 1
    while (remaining > 0) {
        val count = input.read(buffer, 0, minOf(buffer.size, remaining))
        if (count < 0) break
        if (count == 0) {
            val byte = input.read()
            if (byte < 0) break
            output.write(byte)
            remaining -= 1
            continue
        }
        output.write(buffer, 0, count)
        remaining -= count
    }
    return output.toByteArray()
}
