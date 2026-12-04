package com.eterocell.rhythhaus.playlistbackup

import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.ui.PlaylistSnapshot

/** Result of exporting one static playlist to an interoperable document. */
public enum class PlaylistInteroperabilityExportFailureReason {
    /** The requested playlist is absent from the confirmed snapshot. */
    PlaylistMissing,
    /** An entry references a track absent from the supplied library tracks. */
    TrackMissing,
    /** A track has no duration value. */
    DurationMissing,
    /** A track duration is negative or outside the format's supported range. */
    InvalidDuration,
    /** The playlist cannot be encoded within the format's supported bounds. */
    InvalidData,
}

/** Result of exporting one static playlist to an interoperable document. */
public sealed interface PlaylistInteroperabilityExportResult {
    /** Encoded document bytes. */
    public data class Success(val bytes: ByteArray) :
        PlaylistInteroperabilityExportResult

    /** Export failed for [reason]. */
    public data class Failure(
        /** Specific export failure cause. */
        val reason: PlaylistInteroperabilityExportFailureReason,
        /** Affected track identity, if the cause belongs to one entry. */
        val trackId: String? = null,
    ) : PlaylistInteroperabilityExportResult
}

/** Export one static playlist; smart rules are intentionally not serialized. */
public fun exportPlaylistInteroperability(
    snapshot: PlaylistSnapshot,
    playlistId: String,
    tracks: List<LibraryTrack>,
    format: PlaylistInteroperabilityFormat,
): PlaylistInteroperabilityExportResult {
    val playlist =
        snapshot.playlist(playlistId)
            ?: return PlaylistInteroperabilityExportResult.Failure(
                PlaylistInteroperabilityExportFailureReason.PlaylistMissing)
    val byId = tracks.associateBy(LibraryTrack::id)
    val entries =
        snapshot.entries(playlistId).map { occurrence ->
            val track =
                byId[occurrence.trackId]
                    ?: return PlaylistInteroperabilityExportResult.Failure(
                        PlaylistInteroperabilityExportFailureReason
                            .TrackMissing,
                        occurrence.trackId)
            val durationMillis =
                track.durationMillis
                    ?: return PlaylistInteroperabilityExportResult.Failure(
                        PlaylistInteroperabilityExportFailureReason
                            .DurationMissing,
                        track.id)
            val durationSeconds = durationMillis / 1_000
            if (durationMillis < 0L ||
                durationSeconds !in
                    0L..PlaylistBackupLimits.MAX_DURATION_SECONDS.toLong()) {
                return PlaylistInteroperabilityExportResult.Failure(
                    PlaylistInteroperabilityExportFailureReason.InvalidDuration,
                    track.id)
            }
            PlaylistInteroperabilityEntry(
                title = track.title,
                artist = track.artist,
                album = track.album,
                durationSeconds = durationSeconds.toInt(),
                path = track.audioSource.interoperabilityPath(),
            )
        }
    return try {
        PlaylistInteroperabilityExportResult.Success(
            PlaylistInteroperabilityCodec.encode(
                PlaylistInteroperabilityDocument(
                    entries, format, playlist.name),
                format))
    } catch (_: IllegalArgumentException) {
        PlaylistInteroperabilityExportResult.Failure(
            PlaylistInteroperabilityExportFailureReason.InvalidData)
    }
}

internal fun planPlaylistInteroperabilityImport(
    document: PlaylistInteroperabilityDocument,
    destinationTracks: List<LibraryTrack>,
    existingPlaylistNames: List<String>,
    importedSuffix: String,
    libraryRevision: Long,
): PlaylistImportPlan =
    planPlaylistImport(
        playlists =
            listOf(
                PlaylistBackupPlaylist(
                    name = document.name,
                    entries =
                        document.entries.map { entry ->
                            PlaylistBackupEntry(
                                title = entry.title,
                                artist = entry.artist,
                                album = entry.album,
                                durationSeconds = entry.durationSeconds,
                            )
                        },
                ),
            ),
        destinationTracks = destinationTracks,
        existingPlaylistNames = existingPlaylistNames,
        importedSuffix = importedSuffix,
        libraryRevision = libraryRevision,
    )

private fun AudioSource.interoperabilityPath(): String =
    when (this) {
        is AudioSource.FilePath -> path
        is AudioSource.Uri -> value
        is AudioSource.FileDescriptor -> displayName
    }
