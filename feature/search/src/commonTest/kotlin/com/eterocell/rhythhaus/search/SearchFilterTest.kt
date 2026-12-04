package com.eterocell.rhythhaus.search

import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.library.LibraryTrack
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchFilterTest {
    @Test
    fun midFieldAndNoMatchQueries() {
        // A match in the middle of a field guards against a switch from
        // contains to startsWith.
        assertEquals(
            listOf("one"),
            filterSearchTracks(listOf(track("one", title = "Alpha")), "pha")
                .map(LibraryTrack::id),
        )
        // A non-blank query with no match must be an empty result, not the
        // whole library.
        assertEquals(
            emptyList(),
            filterSearchTracks(listOf(track("one", title = "Alpha")), "zzz"),
        )
    }

    @Test
    fun blankAndWhitespaceQueriesHaveNoResults() {
        assertEquals(emptyList(), filterSearchTracks(listOf(track()), ""))
        assertEquals(emptyList(), filterSearchTracks(listOf(track()), "  "))
    }

    @Test
    fun caseInsensitiveTitleArtistAndAlbumFilteringPreservesInputOrder() =
        assertEquals(
            listOf("title", "artist", "album"),
            filterSearchTracks(
                    listOf(
                        track("title", title = "Alpha"),
                        track("artist", artist = "ALPHA"),
                        track("album", album = "alpha"),
                    ),
                    "aLpHa",
                )
                .map(LibraryTrack::id),
        )

    @Test
    fun duplicateIdsAndEmptyMetadataArePreserved() =
        assertEquals(
            listOf("match", "MATCH"),
            filterSearchTracks(
                    listOf(
                        track("same", title = "match", artist = "", album = ""),
                        track("same", title = "MATCH", artist = "", album = ""),
                    ),
                    "match",
                )
                // Titles differ (id/artist/album do not), so this also proves
                // the entries were neither duplicated nor reordered.
                .map(LibraryTrack::title),
        )

    private fun track(
        id: String = "one",
        title: String = "title",
        artist: String = "artist",
        album: String = "album",
    ) =
        LibraryTrack(
            id,
            "source",
            id,
            AudioSource.FilePath(id),
            id,
            title,
            artist,
            album,
            1,
            null,
            null,
            "scan",
            1,
            1,
        )
}
