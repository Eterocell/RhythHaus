package com.eterocell.rhythhaus.library.ui

import androidx.compose.runtime.Composable
import com.eterocell.rhythhaus.AlbumIdentity
import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.TrackAccent
import com.eterocell.rhythhaus.albumIdentity
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.TrackPlayHistory
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.library.generated.resources.Res
import rhythhaus.feature.library.generated.resources.favorite_add
import rhythhaus.feature.library.generated.resources.favorite_remove

/**
 * Selects internally grouped album, artist, or authoritative song rendering.
 */
public enum class BrowseMode {
    /** Grouped album browsing. */
    Albums,
    /** Grouped artist browsing. */
    Artists,
    /** Flat authoritative song list. */
    Songs,
    /** Flat authoritative favorite-track list. */
    Favorites,
    /** Flat tracks ordered by their latest recorded playback. */
    RecentlyPlayed,
    /** Flat tracks ordered by their library creation time. */
    RecentlyAdded,
}

/** Returns whether this mode renders one flat Home track sequence. */
internal fun BrowseMode.isFlatHomeBrowseMode(): Boolean =
    when (this) {
        BrowseMode.Albums,
        BrowseMode.Artists,
        -> false
        BrowseMode.Songs,
        BrowseMode.Favorites,
        BrowseMode.RecentlyPlayed,
        BrowseMode.RecentlyAdded,
        -> true
    }

/** Returns the authoritative tracks visible in the selected browse mode. */
internal fun visibleTracksForBrowseMode(
    tracks: List<Track>,
    browseMode: BrowseMode,
    favoriteTrackIds: Set<String>,
    playHistory: Map<String, TrackPlayHistory> = emptyMap(),
    createdAtByTrackId: Map<String, Long> = emptyMap(),
): List<Track> =
    when (browseMode) {
        BrowseMode.Favorites,
        BrowseMode.RecentlyPlayed,
        BrowseMode.RecentlyAdded,
        ->
            visibleTracksForBrowseQuery(
                tracks = tracks,
                browseMode = browseMode,
                favoriteTrackIds = favoriteTrackIds,
                playHistory = playHistory,
                createdAtByTrackId = createdAtByTrackId,
            )
        BrowseMode.Albums,
        BrowseMode.Artists,
        BrowseMode.Songs,
        -> tracks
    }

/**
 * Returns the album grid column count for the given available width.
 *
 * @param widthDp the available width in density-independent pixels.
 */
public fun albumGridColumnsForWidth(widthDp: Float): Int =
    albumGridColumnsForWidth(
        widthDp = widthDp,
        compact = widthDp < WIDE_LIBRARY_BREAKPOINT_DP,
    )

internal const val WIDE_LIBRARY_BREAKPOINT_DP = 720f

internal fun albumGridColumnsForWidth(
    widthDp: Float,
    compact: Boolean,
): Int {
    if (!widthDp.isFinite() || widthDp <= 0f) return 1
    val minimumCardWidthDp = if (compact) 128f else 160f
    val gapDp = albumGridGapDp(compact)
    return maxOf(1, ((widthDp + gapDp) / (minimumCardWidthDp + gapDp)).toInt())
}

internal fun albumGridGapDp(compact: Boolean): Float = if (compact) 16f else 20f

internal data class AlbumGroup(
    val album: String,
    val albumArtist: String,
    val tracks: List<Track>,
    val artist: String? = albumArtist,
)

internal data class ArtistGroup(
    val artist: String,
    val tracks: List<Track>,
    val albumCount: Int = tracks.map { it.albumIdentity }.distinct().size,
)

private val albumGroupOrder: Comparator<AlbumGroup> =
    compareBy<AlbumGroup> { it.album.lowercase() }
        .thenBy { it.albumArtist.lowercase() }
        .thenBy { it.album }
        .thenBy { it.albumArtist }

// ----- Repository-level grouping (LibraryTrack) -----

internal fun groupByAlbum(tracks: List<LibraryTrack>): List<AlbumGroup> =
    tracks
        .groupBy { AlbumIdentity.of(it.album, it.albumArtist, it.artist) }
        .map { (identity, trackList) ->
            AlbumGroup(
                album = identity.album,
                albumArtist = identity.albumArtist,
                tracks =
                    trackList
                        .sortedWith(
                            compareBy<LibraryTrack> { it.discNumber ?: 0 }
                                .thenBy { it.trackNumber ?: 0 }
                                .thenBy { it.title.lowercase() },
                        )
                        .map { it.toUiTrack() },
                artist = identity.albumArtist,
            )
        }
        .sortedWith(albumGroupOrder)

internal fun groupByArtist(tracks: List<LibraryTrack>): List<ArtistGroup> =
    tracks
        .groupBy { it.artist }
        .map { (artist, trackList) ->
            ArtistGroup(
                artist = artist,
                tracks =
                    trackList
                        .sortedWith(
                            compareBy<LibraryTrack> { it.discNumber ?: 0 }
                                .thenBy { it.trackNumber ?: 0 }
                                .thenBy { it.title.lowercase() },
                        )
                        .map { it.toUiTrack() },
            )
        }
        .sortedBy { it.artist.lowercase() }

// ----- UI-level grouping (Track) -----

internal fun groupTracksByAlbum(tracks: List<Track>): List<AlbumGroup> =
    tracks
        .groupBy { it.albumIdentity }
        .map { (identity, trackList) ->
            AlbumGroup(
                album = identity.album,
                albumArtist = identity.albumArtist,
                tracks =
                    trackList.sortedWith(
                        compareBy<Track> { it.discNumber ?: 0 }
                            .thenBy { it.trackNumber ?: 0 }
                            .thenBy { it.title.lowercase() },
                    ),
                artist = identity.albumArtist,
            )
        }
        .sortedWith(albumGroupOrder)

internal fun groupTracksByArtist(tracks: List<Track>): List<ArtistGroup> =
    tracks
        .groupBy { it.artist }
        .map { (artist, trackList) ->
            ArtistGroup(
                artist = artist,
                tracks =
                    trackList.sortedWith(
                        compareBy<Track> { it.discNumber ?: 0 }
                            .thenBy { it.trackNumber ?: 0 }
                            .thenBy { it.title.lowercase() },
                    ),
            )
        }
        .sortedBy { it.artist.lowercase() }

/** Formats a duration in seconds as `m:ss`, clamping negatives to zero. */
internal fun formatDuration(totalSeconds: Int): String {
    val safeSeconds = kotlin.math.max(0, totalSeconds)
    val minutes = safeSeconds / 60
    val seconds = safeSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

/** Identifies the Shared-owned selection projection destination. */
public sealed interface LibrarySelectionPage {
    /** Shared songs-home selection page. */
    public data object HomeSongs : LibrarySelectionPage

    /** Exact album identity selection page. */
    public data class Album(
        /** The exact album name. */
        public val name: String,
        /** Effective album artist distinguishing same-title releases. */
        public val albumArtist: String = "",
    ) : LibrarySelectionPage

    /** Exact artist-name selection page. */
    public data class Artist(
        /** The exact artist name. */
        public val name: String,
    ) : LibrarySelectionPage
}

/**
 * Raw route data whose feature-owned rendering selects localized detail
 * wording.
 */
public sealed interface LibraryDetailSummary {
    /**
     * Album counts and optional raw artist; null resolves to feature unknown
     * artist.
     */
    public data class Album(
        /** The resolved track count. */
        public val trackCount: Int,
        /** The raw album artist, or null when unknown. */
        public val artist: String?,
    ) : LibraryDetailSummary

    /**
     * Artist counts passed unchanged to feature-owned localized subtitle
     * formatting.
     */
    public data class Artist(
        /** The distinct album count. */
        public val albumCount: Int,
        /** The resolved track count. */
        public val trackCount: Int,
    ) : LibraryDetailSummary
}

/**
 * Shared-owned localized wording consumed by [LibraryHomeContent] and
 * [DrillDownView]. Equality includes the function properties, so callers should
 * reuse their function instances when they need equal label values across
 * recompositions. Callers provide already-localized text and no generated
 * resource handle crosses the boundary.
 *
 * @property addMusicFolder Label for the add-music-folder action.
 * @property folderPickerUnavailable Label shown when the platform picker is
 *   unavailable.
 * @property clearLibrary Label for clearing the library.
 * @property cancel Label for cancelling an active scan.
 * @property albumArt Accessibility label for track-row album thumbnails.
 * @property albumArtwork Accessibility label for album/detail artwork.
 * @property nowPlayingBadge Badge label for the now-playing track.
 * @property selectTrack Composably resolves the localized long-press/content
 *   description for a track title.
 * @property trackArtistAlbum Composably resolves the nonblank artist-album
 *   subtitle for a track.
 */
public data class LibrarySharedLabels(
    /** Label for the add-music-folder action. */
    public val addMusicFolder: String,
    /** Label shown when the platform picker is unavailable. */
    public val folderPickerUnavailable: String,
    /** Label for clearing the library. */
    public val clearLibrary: String,
    /** Label for cancelling an active scan. */
    public val cancel: String,
    /** Accessibility label for track-row album thumbnails. */
    public val albumArt: String,
    /** Accessibility label for album/detail artwork. */
    public val albumArtwork: String,
    /** Badge label for the now-playing track. */
    public val nowPlayingBadge: String,
    /** Composably resolves the localized long-press/content description. */
    public val selectTrack: @Composable (String) -> String,
    /** Composably resolves the localized artist-album subtitle. */
    public val trackArtistAlbum: @Composable (String, String) -> String,
    /** Composably resolves the add-favorite action description. */
    public val addFavorite: @Composable (String) -> String = { title ->
        stringResource(Res.string.favorite_add, title)
    },
    /** Composably resolves the remove-favorite action description. */
    public val removeFavorite: @Composable (String) -> String = { title ->
        stringResource(Res.string.favorite_remove, title)
    },
)

// ----- Private helpers -----

internal fun LibraryTrack.toUiTrack(): Track =
    Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationSeconds =
            durationMillis
                ?.div(1_000L)
                ?.coerceIn(0L, Int.MAX_VALUE.toLong())
                ?.toInt()
                ?: 0,
        accent = TrackAccent(start = 0xFF111018, end = 0xFF776F66),
        source = audioSource,
        trackNumber = trackNumber,
        discNumber = discNumber,
        artworkBytes = artworkBytes,
        replayGainTrackGainDb = replayGainTrackGainDb,
        replayGainTrackPeak = replayGainTrackPeak,
        replayGainAlbumGainDb = replayGainAlbumGainDb,
        replayGainAlbumPeak = replayGainAlbumPeak,
        lyrics = lyrics,
        albumArtist = albumArtist,
    )
