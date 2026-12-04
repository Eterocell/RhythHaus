package com.eterocell.rhythhaus

import com.eterocell.rhythhaus.library.LibraryRepository
import com.eterocell.rhythhaus.library.LibrarySource
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.RemoveMissingTracksResult
import com.eterocell.rhythhaus.library.ScanError
import com.eterocell.rhythhaus.library.ScanSession
import com.eterocell.rhythhaus.library.TrackArtwork
import com.eterocell.rhythhaus.library.TrackPlayHistory
import com.eterocell.rhythhaus.library.TrackUpsertResult
import com.eterocell.rhythhaus.library.ui.PlaylistStateOwner
import com.eterocell.rhythhaus.session.PlaybackSessionReconcileResult
import com.eterocell.rhythhaus.session.PlaybackSessionReconciler
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking

class AppDispatcherJvmTest {
    @Test
    fun clearLibraryRunsRepositoryWorkOnProvidedDispatcher() = runBlocking {
        val repository = ThreadCapturingRepository()
        val executor = Executors.newSingleThreadExecutor()
        val ioDispatcher = executor.asCoroutineDispatcher()
        var clearedContent: LibraryContentState? = null

        try {
            val ioThread =
                executor.submit<Thread> { Thread.currentThread() }.get()
            clearLibraryInBackground(
                repository = repository,
                platformAccess = TestPlatformSourceAccess,
                reconciler =
                    PlaybackSessionReconciler {
                        PlaybackSessionReconcileResult.Applied
                    },
                ioDispatcher = ioDispatcher,
                playlistStateOwner =
                    PlaylistStateOwner(
                        TestPlaylistRepository(), Dispatchers.Default),
                publish =
                    testLibraryMutationPublication(
                        onContent = { content -> clearedContent = content }),
            )

            assertEquals(emptyList(), clearedContent?.tracks)
            assertEquals(emptyList(), clearedContent?.sources)
            assertSame(ioThread, repository.clearThread)
        } finally {
            ioDispatcher.close()
        }
    }
}

private object TestPlatformSourceAccess :
    com.eterocell.rhythhaus.library.PlatformSourceAccess {
    override fun scan(
        source: LibrarySource
    ): Sequence<com.eterocell.rhythhaus.library.impl.PlatformScanEvent> =
        emptySequence()
}

private fun testLibraryMutationPublication(
    onContent: suspend (LibraryContentState) -> Unit = {},
): suspend (LibraryMutationPublication) -> Unit = { publication ->
    publication.content?.let { onContent(it) }
}

private class TestPlaylistRepository :
    com.eterocell.rhythhaus.library.PlaylistRepository {
    override fun smartPlaylists() =
        emptyList<com.eterocell.rhythhaus.library.SmartPlaylistSummary>()

    override fun createSmartPlaylist(
        name: String,
        rule: com.eterocell.rhythhaus.library.SmartPlaylistRule,
    ): com.eterocell.rhythhaus.library.SmartPlaylistSummary =
        error("Not used by this test")

    override fun updateSmartPlaylist(
        id: String,
        name: String,
        rule: com.eterocell.rhythhaus.library.SmartPlaylistRule,
    ) = error("Not used by this test")

    override fun deleteSmartPlaylist(id: String) =
        error("Not used by this test")

    override fun playlists() =
        emptyList<com.eterocell.rhythhaus.library.PlaylistSummary>()

    override fun playlist(id: String) = null

    override fun entries(playlistId: String) =
        emptyList<com.eterocell.rhythhaus.library.PlaylistEntry>()

    override fun create(name: String) = error("Not used by this test")

    override fun createWithEntries(name: String, trackIds: List<String>) =
        error("Not used by this test")

    override fun importPlaylists(
        playlists: List<com.eterocell.rhythhaus.library.PlaylistImportMutation>
    ) = error("Not used by this test")

    override fun rename(id: String, name: String) =
        error("Not used by this test")

    override fun delete(id: String) = error("Not used by this test")

    override fun append(playlistId: String, trackIds: List<String>) =
        error("Not used by this test")

    override fun removeEntry(entryId: String) = error("Not used by this test")

    override fun reorder(playlistId: String, entryIds: List<String>) =
        error("Not used by this test")
}

private class ThreadCapturingRepository : LibraryRepository {
    var clearThread: Thread? = null
        private set

    override fun upsertSource(source: LibrarySource) = Unit

    override fun sources(): List<LibrarySource> = emptyList()

    override fun markTrackSeen(
        sourceId: String,
        sourceLocalKey: String,
        scanId: String
    ) = error("Not used by this test")

    override fun upsertTrack(track: LibraryTrack): TrackUpsertResult =
        TrackUpsertResult.Added

    override fun tracks(): List<LibraryTrack> = emptyList()

    override fun metadataForTrack(
        trackId: String
    ): com.eterocell.rhythhaus.library.TrackMetadataEditorData? = null

    override fun setTrackMetadataOverride(
        trackId: String,
        overrides: com.eterocell.rhythhaus.library.TrackMetadataOverride
    ): Boolean = error("Not used by this test")

    override fun favoriteTrackIds(): Set<String> = emptySet()

    override fun setTrackFavorite(trackId: String, favorite: Boolean): Boolean =
        false

    override fun playHistory(): Map<String, TrackPlayHistory> = emptyMap()

    override fun recordTrackPlayed(
        trackId: String,
        playedAtEpochMillis: Long,
    ): Boolean = false

    override fun tracksForSource(sourceId: String): List<LibraryTrack> =
        emptyList()

    override fun artworkForTrack(trackId: String): TrackArtwork? = null

    override fun artworkTrackIds(): Set<String> = emptySet()

    override fun insertScanSession(session: ScanSession) = Unit

    override fun updateScanSession(session: ScanSession) = Unit

    override fun insertScanError(error: ScanError) = Unit

    override fun scanErrors(scanId: String): List<ScanError> = emptyList()

    override fun removeMissingTracks(
        sourceId: String,
        requestedScanId: String,
    ): RemoveMissingTracksResult = RemoveMissingTracksResult.Removed(0)

    override fun latestTerminalScanSession(): ScanSession? = null

    override fun latestCompletedScanSession(): ScanSession? = null

    override fun removeSource(sourceId: String) = Unit

    override fun clearAll() {
        clearThread = Thread.currentThread()
    }
}
