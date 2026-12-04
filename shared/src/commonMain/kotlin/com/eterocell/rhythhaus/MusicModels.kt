package com.eterocell.rhythhaus

import com.eterocell.rhythhaus.library.LibraryTrack

fun formatDuration(totalSeconds: Int): String {
    val safeSeconds = kotlin.math.max(0, totalSeconds)
    val minutes = safeSeconds / 60
    val seconds = safeSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

private val TrackAccentHues =
    listOf(
        0xFF111018L to 0xFF776F66L,
        0xFF1A1422L to 0xFF794A4AL,
        0xFF14202AL to 0xFF4B6B7AL,
        0xFF1A1E1AL to 0xFF5C784CL,
        0xFF201A16L to 0xFF7A6448L,
        0xFF161A24L to 0xFF4B5C7AL,
        0xFF1A1420L to 0xFF6E4B7AL,
    )

fun accentForIndex(index: Int): TrackAccent {
    // A negative index must still select an accent instead of throwing.
    val hue = TrackAccentHues[index.mod(TrackAccentHues.size)]
    val (start, end) = hue
    return TrackAccent(start = start, end = end)
}

fun librarySnapshot(tracks: List<LibraryTrack>): LibrarySnapshot {
    val uiTracks = tracks.mapIndexed { index, track ->
        Track(
            id = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            durationSeconds = ((track.durationMillis ?: 0L) / 1_000L).toInt(),
            accent = accentForIndex(index),
            source = track.audioSource,
            trackNumber = track.trackNumber,
            discNumber = track.discNumber,
            artworkBytes = track.artworkBytes,
            replayGainTrackGainDb = track.replayGainTrackGainDb,
            replayGainTrackPeak = track.replayGainTrackPeak,
            replayGainAlbumGainDb = track.replayGainAlbumGainDb,
            replayGainAlbumPeak = track.replayGainAlbumPeak,
            lyrics = track.lyrics,
            albumArtist = track.albumArtist,
        )
    }
    return LibrarySnapshot(
        title = "RhythHaus",
        subtitle = "",
        tracks = uiTracks,
        nowPlayingTrackId = null,
    )
}

fun Track.toPlayableTrack(): PlayableTrack =
    PlayableTrack(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMillis = durationSeconds.takeIf { it > 0 }?.times(1_000L),
        source = source,
        artworkBytes = artworkBytes,
        lyrics = lyrics,
        replayGainTrackGainDb = replayGainTrackGainDb,
        replayGainTrackPeak = replayGainTrackPeak,
        replayGainAlbumGainDb = replayGainAlbumGainDb,
        replayGainAlbumPeak = replayGainAlbumPeak,
        albumArtist = albumArtist,
    )
