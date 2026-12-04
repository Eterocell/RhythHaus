package com.eterocell.rhythhaus.taglib

import com.eterocell.rhythhaus.taglib.cinterop.rh_taglib_free_result
import com.eterocell.rhythhaus.taglib.cinterop.rh_taglib_read_path
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.toKString
import kotlinx.cinterop.useContents

@OptIn(ExperimentalForeignApi::class)
actual fun createTagLibReader(): TagLibReader = IosNativeTagLibReader()

@OptIn(ExperimentalForeignApi::class)
private class IosNativeTagLibReader : TagLibReader {
    override fun readPath(path: String): TagReadResult {
        // The native call must sit inside the try: any failure after the C side
        // allocated its strings has to reach the finally that frees the result.
        var pending:
            CValue<com.eterocell.rhythhaus.taglib.cinterop.RhTagLibResult>? =
            null
        return try {
            val result = rh_taglib_read_path(path)
            pending = result
            val status = result.useContents { status }
            when (status) {
                STATUS_FOUND ->
                    TagReadResult.Found(
                        result.useContents {
                            TagMetadata(
                                title = metadata.title?.toKString(),
                                artist = metadata.artist?.toKString(),
                                album = metadata.album?.toKString(),
                                albumArtist =
                                    metadata.album_artist?.toKString(),
                                genre = metadata.genre?.toKString(),
                                comment = metadata.comment?.toKString(),
                                lyrics = metadata.lyrics?.toKString(),
                                year = metadata.year.positiveOrNull(),
                                trackNumber = metadata.track.positiveOrNull(),
                                trackTotal =
                                    metadata.track_total.positiveOrNull(),
                                discNumber =
                                    metadata.disc_number.positiveOrNull(),
                                discTotal =
                                    metadata.disc_total.positiveOrNull(),
                                durationMillis =
                                    metadata.duration_seconds
                                        .positiveOrNull()
                                        ?.times(1_000L),
                                bitrate = metadata.bitrate.positiveOrNull(),
                                sampleRate =
                                    metadata.sample_rate.positiveOrNull(),
                                channels = metadata.channels.positiveOrNull(),
                                artwork = iosArtwork(metadata),
                                replayGainTrackGain =
                                    metadata.replay_gain_track_gain
                                        ?.toKString(),
                                replayGainTrackPeak =
                                    metadata.replay_gain_track_peak
                                        ?.toKString(),
                                replayGainAlbumGain =
                                    metadata.replay_gain_album_gain
                                        ?.toKString(),
                                replayGainAlbumPeak =
                                    metadata.replay_gain_album_peak
                                        ?.toKString(),
                            )
                        },
                    )

                STATUS_UNSUPPORTED ->
                    TagReadResult.Unsupported(
                        result.useContents { error_message?.toKString() }
                            ?: "Native TagLib reader does not support this path",
                    )

                STATUS_FAILED ->
                    TagReadResult.Failed(
                        result.useContents { error_message?.toKString() }
                            ?: "Native TagLib reader failed",
                    )

                else ->
                    TagReadResult.Failed(
                        "Native TagLib reader returned unknown status: $status")
            }
        } finally {
            pending?.let { rh_taglib_free_result(it) }
        }
    }

    // iOS still exposes no property-map bridge; document the gap rather than
    // implying an empty result means "this file has no properties".
    override fun readProperties(path: String): Map<String, String> = emptyMap()
}

@OptIn(ExperimentalForeignApi::class)
private fun iosArtwork(
    metadata: com.eterocell.rhythhaus.taglib.cinterop.RhTagLibMetadata
): EmbeddedArtwork? {
    // The native bridge only reports a positive size when the buffer was
    // actually allocated, so this pair is consistent by construction.
    val size = metadata.artwork_size
    if (size <= 0) return null
    val data = metadata.artwork_data ?: return null
    val bytes =
        try {
            data.readBytes(size)
        } catch (_: Exception) {
            return null
        }
    if (bytes.isEmpty()) return null
    val mimeType = metadata.artwork_mime_type?.toKString()
    return EmbeddedArtwork(mimeType, bytes)
}

private fun Int.positiveOrNull(): Int? = takeIf { it > 0 }

private const val STATUS_FOUND = 0
private const val STATUS_UNSUPPORTED = 1
private const val STATUS_FAILED = 2
