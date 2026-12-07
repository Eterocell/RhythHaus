package com.eterocell.rhythhaus.playlistbackup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create

/** Copies playlist document bytes across the Swift and Kotlin boundary. */
@OptIn(ExperimentalForeignApi::class)
public object IOSPlaylistBackupDocumentBytes {
    /** Copies [bytes] into Foundation-owned storage. */
    public fun toData(bytes: ByteArray): NSData {
        if (bytes.isEmpty()) return NSData()
        return bytes.usePinned { pinned ->
            NSData.create(
                bytes = pinned.addressOf(0), length = bytes.size.toULong())
        }
    }

    /** Copies bounded document [data] into a new Kotlin byte array. */
    public fun fromData(data: NSData): ByteArray {
        val length = data.length
        require(length <= Int.MAX_VALUE.toULong())
        if (length == 0uL) return byteArrayOf()
        return requireNotNull(data.bytes).readBytes(length.toInt())
    }
}

/**
 * ABI-stable integer terminal statuses supplied by the iOS document provider.
 */
public object IOSPlaylistBackupDocumentStatus {
    const val SUCCESS = 0
    const val CANCELLED = 1
    const val TOO_LARGE = 2
    const val FAILURE = 3
    const val UNAVAILABLE = 4
}

/** ABI completion preserving nullable terminal bytes and messages. */
public interface IOSPlaylistBackupDocumentCompletion {
    fun complete(status: Int, bytes: ByteArray?, message: String?)
}

/**
 * ABI provider implemented by the iOS host to present save and open documents.
 */
public interface IOSPlaylistBackupDocumentProvider {
    fun saveDocument(
        fileName: String,
        bytes: ByteArray,
        completion: IOSPlaylistBackupDocumentCompletion
    )

    fun openDocument(
        maxBytes: Int,
        completion: IOSPlaylistBackupDocumentCompletion
    )
}

/** Native providers implementing this capability support non-JSON documents. */
public interface IOSFormattedPlaylistBackupDocumentProvider :
    IOSPlaylistBackupDocumentProvider {
    /** Saves a document using the requested extension and format. */
    fun saveDocumentWithFormat(
        fileName: String,
        bytes: ByteArray,
        format: String,
        completion: IOSPlaylistBackupDocumentCompletion,
    )

    /** Opens a document using the requested content types. */
    fun openDocumentWithFormats(
        maxBytes: Int,
        mimeTypes: List<String>,
        completion: IOSPlaylistBackupDocumentCompletion,
    )
}

/** ABI singleton retaining the current injected iOS document provider. */
public object IOSPlaylistBackupDocumentBridge {
    var provider: IOSPlaylistBackupDocumentProvider? = null
}

@Composable
actual fun rememberPlatformPlaylistBackupDocumentLauncher(
    onSaveResult: (PlaylistBackupDocumentSaveResult) -> Unit,
    onOpenResult: (PlaylistBackupDocumentOpenResult) -> Unit,
): PlaylistBackupDocumentLauncher {
    val currentSaveResult = rememberUpdatedState(onSaveResult)
    val currentOpenResult = rememberUpdatedState(onOpenResult)
    return remember {
        iosPlaylistBackupDocumentLauncher(
            onSaveResult = { currentSaveResult.value(it) },
            onOpenResult = { currentOpenResult.value(it) },
        )
    }
}

/**
 * Adapts the retained Shared iOS ABI provider to neutral feature launcher
 * results.
 */
internal fun iosPlaylistBackupDocumentLauncher(
    onSaveResult: (PlaylistBackupDocumentSaveResult) -> Unit,
    onOpenResult: (PlaylistBackupDocumentOpenResult) -> Unit,
): PlaylistBackupDocumentLauncher =
    object : PlaylistBackupDocumentLauncher {
        override val isAvailable: Boolean
            get() = IOSPlaylistBackupDocumentBridge.provider != null

        override fun save(suggestedFileName: String, bytes: ByteArray) {
            save(suggestedFileName, bytes, PlaylistDocumentFormat.RhythHausJson)
        }

        override fun save(
            suggestedFileName: String,
            bytes: ByteArray,
            format: PlaylistDocumentFormat,
        ) {
            val provider = IOSPlaylistBackupDocumentBridge.provider
            if (provider == null) {
                onSaveResult(iosPlaylistBackupUnavailableSaveResult())
                return
            }
            val completion =
                object : IOSPlaylistBackupDocumentCompletion {
                    override fun complete(
                        status: Int,
                        bytes: ByteArray?,
                        message: String?
                    ) {
                        onSaveResult(
                            iosPlaylistBackupSaveResult(status, message))
                    }
                }
            if (format == PlaylistDocumentFormat.RhythHausJson) {
                provider.saveDocument(
                    iosPlaylistBackupFileName(suggestedFileName, format),
                    bytes,
                    completion)
            } else if (provider is IOSFormattedPlaylistBackupDocumentProvider) {
                provider.saveDocumentWithFormat(
                    iosPlaylistBackupFileName(suggestedFileName, format),
                    bytes,
                    format.extension,
                    completion)
            } else {
                onSaveResult(iosPlaylistBackupUnavailableSaveResult())
            }
        }

        override fun open() {
            open(PlaylistDocumentFormat.RhythHausJson)
        }

        override fun open(format: PlaylistDocumentFormat) {
            val provider = IOSPlaylistBackupDocumentBridge.provider
            if (provider == null) {
                onOpenResult(iosPlaylistBackupUnavailableOpenResult())
                return
            }
            val completion =
                object : IOSPlaylistBackupDocumentCompletion {
                    override fun complete(
                        status: Int,
                        bytes: ByteArray?,
                        message: String?
                    ) {
                        onOpenResult(
                            iosPlaylistBackupOpenResult(status, bytes, message))
                    }
                }
            if (format == PlaylistDocumentFormat.RhythHausJson) {
                provider.openDocument(PlaylistBackupMaxBytes, completion)
            } else if (provider is IOSFormattedPlaylistBackupDocumentProvider) {
                provider.openDocumentWithFormats(
                    PlaylistBackupMaxBytes, format.mimeTypes, completion)
            } else {
                onOpenResult(iosPlaylistBackupUnavailableOpenResult())
            }
        }
    }

internal fun iosPlaylistBackupUnavailableSaveResult() =
    PlaylistBackupDocumentSaveResult.Unavailable(
        "iOS document provider is unavailable")

internal fun iosPlaylistBackupUnavailableOpenResult() =
    PlaylistBackupDocumentOpenResult.Unavailable(
        "iOS document provider is unavailable")

internal fun iosPlaylistBackupSaveResult(
    status: Int,
    message: String?
): PlaylistBackupDocumentSaveResult =
    when (status) {
        IOSPlaylistBackupDocumentStatus.SUCCESS ->
            PlaylistBackupDocumentSaveResult.Success

        IOSPlaylistBackupDocumentStatus.CANCELLED ->
            PlaylistBackupDocumentSaveResult.Cancelled

        IOSPlaylistBackupDocumentStatus.UNAVAILABLE ->
            PlaylistBackupDocumentSaveResult.Unavailable(
                message ?: "iOS document provider is unavailable",
            )

        else ->
            PlaylistBackupDocumentSaveResult.Failure(
                message ?: "Could not save playlist backup")
    }

internal fun iosPlaylistBackupOpenResult(
    status: Int,
    bytes: ByteArray?,
    message: String?,
): PlaylistBackupDocumentOpenResult =
    when (status) {
        IOSPlaylistBackupDocumentStatus.SUCCESS ->
            when {
                bytes == null ->
                    PlaylistBackupDocumentOpenResult.Failure(
                        message ?: "Document provider returned no bytes")
                bytes.size > PlaylistBackupMaxBytes ->
                    PlaylistBackupDocumentOpenResult.TooLarge(
                        PlaylistBackupMaxBytes)
                else -> PlaylistBackupDocumentOpenResult.Success(bytes)
            }

        IOSPlaylistBackupDocumentStatus.CANCELLED ->
            PlaylistBackupDocumentOpenResult.Cancelled

        IOSPlaylistBackupDocumentStatus.TOO_LARGE ->
            PlaylistBackupDocumentOpenResult.TooLarge(PlaylistBackupMaxBytes)

        IOSPlaylistBackupDocumentStatus.UNAVAILABLE ->
            PlaylistBackupDocumentOpenResult.Unavailable(
                message ?: "iOS document provider is unavailable",
            )

        else ->
            PlaylistBackupDocumentOpenResult.Failure(
                message ?: "Could not open playlist backup")
    }

internal fun iosPlaylistBackupFileName(
    suggestedFileName: String,
    format: PlaylistDocumentFormat = PlaylistDocumentFormat.RhythHausJson,
): String {
    val basename =
        suggestedFileName.substringAfterLast('/').substringAfterLast('\\')
    val safe =
        (if (basename.any(Char::isISOControl))
                basename.filterNot(Char::isISOControl)
            else basename)
            .trim()
            .takeUnless { it.isBlank() || it == "." || it == ".." }
            ?: "rhythhaus-playlists"
    val extension = format.extension
    return if (safe.endsWith(extension, ignoreCase = true)) safe
    else safe + extension
}
