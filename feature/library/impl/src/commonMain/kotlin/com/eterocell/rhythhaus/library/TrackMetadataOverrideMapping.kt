package com.eterocell.rhythhaus.library

/** Validate a complete replacement before changing any persisted field. */
internal fun TrackMetadataOverride.normalizedForStorage():
    TrackMetadataOverride {
    val trackNumberValue = trackNumber
    val discNumberValue = discNumber
    require(trackNumberValue == null || trackNumberValue > 0) {
        "Track number must be positive"
    }
    require(discNumberValue == null || discNumberValue > 0) {
        "Disc number must be positive"
    }
    return copy(
        title = title?.trim()?.ifEmpty { null },
        artist = artist?.trim()?.ifEmpty { null },
        album = album?.trim()?.ifEmpty { null },
    )
}

/**
 * Applies display corrections without replacing scanned audio facts.
 *
 * Values are normalized on read as well so unnormalized persisted rows cannot
 * blank the effective metadata.
 */
internal fun TrackMetadataOverride.applyTo(track: LibraryTrack): LibraryTrack =
    track.copy(
        title = title?.trim()?.ifEmpty { null } ?: track.title,
        artist = artist?.trim()?.ifEmpty { null } ?: track.artist,
        album = album?.trim()?.ifEmpty { null } ?: track.album,
        trackNumber = trackNumber?.takeIf { it > 0 } ?: track.trackNumber,
        discNumber = discNumber?.takeIf { it > 0 } ?: track.discNumber,
    )
