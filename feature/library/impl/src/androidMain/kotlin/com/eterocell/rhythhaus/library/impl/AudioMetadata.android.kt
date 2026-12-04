package com.eterocell.rhythhaus.library.impl

import android.media.MediaMetadataRetriever
import android.net.Uri
import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.library.LibraryDatabaseContext
import kotlin.coroutines.cancellation.CancellationException

internal actual fun openPlatformAudioMetadataUri(
    source: AudioSource.Uri,
): AudioMetadataUriDescriptor? {
    val uri = Uri.parse(source.value)
    val descriptor =
        LibraryDatabaseContext.applicationContext.contentResolver
            .openFileDescriptor(uri, "r") ?: return null
    return AudioMetadataUriDescriptor(
        source =
            AudioSource.FileDescriptor(
                fd = descriptor.fd,
                displayName = uri.lastPathSegment ?: source.value,
            ),
        close = descriptor::close,
    )
}

internal actual fun readPlatformAudioMetadata(
    source: AudioSource
): AudioMetadata? =
    when (source) {
        is AudioSource.FileDescriptor ->
            readAndroidMediaMetadataFromFileDescriptor(source.fd)
        is AudioSource.Uri -> readAndroidMediaMetadataFromUri(source.value)
        is AudioSource.FilePath -> null
    }

private fun readAndroidMediaMetadataFromFileDescriptor(
    fd: Int
): AudioMetadata? = readAndroidMediaMetadata {
    setDataSource("/proc/self/fd/$fd")
}

private fun readAndroidMediaMetadataFromUri(uri: String): AudioMetadata? =
    readAndroidMediaMetadata {
        setDataSource(LibraryDatabaseContext.applicationContext, Uri.parse(uri))
    }

private fun readAndroidMediaMetadata(
    configure: MediaMetadataRetriever.() -> Unit
): AudioMetadata? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.configure()
        val metadata =
            AudioMetadata(
                title =
                    retriever
                        .extractMetadata(
                            MediaMetadataRetriever.METADATA_KEY_TITLE)
                        .normalizedOrNull(),
                artist =
                    retriever
                        .extractMetadata(
                            MediaMetadataRetriever.METADATA_KEY_ARTIST)
                        .normalizedOrNull(),
                album =
                    retriever
                        .extractMetadata(
                            MediaMetadataRetriever.METADATA_KEY_ALBUM)
                        .normalizedOrNull(),
                durationMillis =
                    retriever
                        .extractMetadata(
                            MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()
                        ?.takeIf { it > 0L },
                trackNumber =
                    retriever
                        .extractMetadata(
                            MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                        .firstPositiveNumberOrNull(),
                discNumber =
                    retriever
                        .extractMetadata(
                            MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
                        .firstPositiveNumberOrNull(),
                artworkBytes =
                    retriever.embeddedPicture?.takeIf {
                        it.isNotEmpty() && it.size <= MAX_ARTWORK_BYTES
                    },
            )
        metadata.takeIf { it.hasUsefulValues() }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

private fun AudioMetadata.hasUsefulValues(): Boolean =
    title != null ||
        artist != null ||
        album != null ||
        durationMillis != null ||
        trackNumber != null ||
        discNumber != null ||
        artworkBytes != null

private fun String?.normalizedOrNull(): String? =
    this?.trim()?.takeIf { it.isNotBlank() }

private fun String?.firstPositiveNumberOrNull(): Int? =
    this?.substringBefore('/')?.trim()?.toIntOrNull()?.takeIf { it > 0 }
