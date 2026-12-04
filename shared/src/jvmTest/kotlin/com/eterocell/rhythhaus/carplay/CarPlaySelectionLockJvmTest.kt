package com.eterocell.rhythhaus.carplay

import com.eterocell.rhythhaus.FakePlaybackEngine
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.library.InMemoryLibraryRepository
import com.eterocell.rhythhaus.library.LibraryPlatformKind
import com.eterocell.rhythhaus.library.LibraryRepository
import com.eterocell.rhythhaus.library.LibrarySource
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.ui.PlaylistSnapshot
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class CarPlaySelectionLockJvmTest {
    @Test
    fun selectionRepositoryReadDoesNotBlockCatalogPublication() = runBlocking {
        val delegate = InMemoryLibraryRepository()
        delegate.upsertSource(
            LibrarySource(
                id = "source",
                platformKind = LibraryPlatformKind.JvmFolder,
                displayName = "source",
                handle = "/source",
                createdAtEpochMillis = 1L,
            ),
        )
        delegate.upsertTrack(
            LibraryTrack(
                id = "track",
                sourceId = "source",
                sourceLocalKey = "track.mp3",
                audioSource =
                    com.eterocell.rhythhaus.AudioSource.FilePath(
                        "/source/track.mp3"),
                displayName = "track.mp3",
                title = "Track",
                artist = "Artist",
                album = "Album",
                durationMillis = 1_000L,
                sizeBytes = 1L,
                modifiedAtEpochMillis = null,
                lastSeenScanId = null,
                createdAtEpochMillis = 1L,
                updatedAtEpochMillis = 1L,
            ),
        )
        val readNextTracks = AtomicBoolean(false)
        val readEntered = CountDownLatch(1)
        val releaseRead = CountDownLatch(1)
        val repository =
            object : LibraryRepository by delegate {
                override fun tracks(): List<LibraryTrack> {
                    if (readNextTracks.compareAndSet(true, false)) {
                        readEntered.countDown()
                        check(releaseRead.await(5, TimeUnit.SECONDS)) {
                            "selection read was not released"
                        }
                    }
                    return delegate.tracks()
                }
            }
        val controller = PlaybackController(FakePlaybackEngine())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val facade =
            CarPlayFacade(
                repository,
                controller,
                scope,
                canDispatchPlaybackCommands = { true },
            )
        try {
            facade.publishCatalog(
                libraryRevision = 1L,
                isReady = true,
                tracks = delegate.tracks(),
                favoriteTrackIds = emptySet(),
                playHistory = emptyMap(),
                playlists = PlaylistSnapshot(),
                labels =
                    CarPlayCategoryLabels(
                        "Songs", "Albums", "Artists", "Playlists"),
            )
            var initialSnapshot: CarPlaySnapshot? = null
            facade.readSnapshot { initialSnapshot = it }
            val initial = requireNotNull(initialSnapshot)
            val entry =
                initial.categories
                    .single { it.id == CarPlayCategoryId.Songs }
                    .entries
                    .single()

            readNextTracks.set(true)
            val selection = CompletableDeferred<CarPlayCommandResult>()
            facade.selectEntry(entry.id, initial.revision, selection::complete)
            assertTrue(
                withContext(Dispatchers.IO) {
                    readEntered.await(5, TimeUnit.SECONDS)
                },
                "selection should reach the deliberately blocked repository read",
            )

            val publication = async {
                facade.publishCatalog(
                    libraryRevision = 2L,
                    isReady = true,
                    tracks = delegate.tracks(),
                    favoriteTrackIds = emptySet(),
                    playHistory = emptyMap(),
                    playlists = PlaylistSnapshot(),
                    labels =
                        CarPlayCategoryLabels(
                            "Songs", "Albums", "Artists", "Playlists"),
                )
            }
            try {
                withTimeout(5_000) { publication.await() }
            } finally {
                releaseRead.countDown()
            }

            assertEquals(
                CarPlayCommandResult.StaleSnapshot,
                withTimeout(5_000) { selection.await() },
            )
            assertNull(controller.state.value.currentTrack)
        } finally {
            releaseRead.countDown()
            scope.cancel()
        }
    }
}
