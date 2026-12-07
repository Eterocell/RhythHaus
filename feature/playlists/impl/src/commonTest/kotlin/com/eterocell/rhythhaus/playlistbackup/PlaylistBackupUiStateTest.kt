package com.eterocell.rhythhaus.playlistbackup

import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.library.InMemoryPlaylistRepository
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.PlaylistEntry
import com.eterocell.rhythhaus.library.PlaylistImportMutation
import com.eterocell.rhythhaus.library.PlaylistRepository
import com.eterocell.rhythhaus.library.PlaylistSummary
import com.eterocell.rhythhaus.library.SmartPlaylistRule
import com.eterocell.rhythhaus.library.SmartPlaylistSummary
import com.eterocell.rhythhaus.library.ui.PlaylistSnapshot
import com.eterocell.rhythhaus.library.ui.PlaylistStateAction
import com.eterocell.rhythhaus.library.ui.PlaylistStateOwner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

class PlaylistBackupUiStateTest {
    private fun preview(
        revision: Long = 1,
        restorable: Int = 1
    ): PlaylistBackupPreview =
        PlaylistImportPlan(
                revision,
                if (restorable > 0)
                    listOf(PlaylistImportPlaylist(0, "Restored", emptyList()))
                else emptyList(),
                emptyList(),
                PlaylistImportTotals(
                    restorable, 0, PlaylistImportCounts(restorable, 0, 0)),
                emptyList())
            .toPreview()

    @Test
    fun revisionChangeWhileConfirmationIsWaitingDoesNotImport() = runBlocking {
        val guard = RecordingStaleGuard { it.revision++ }
        val fixture = confirmationFixture(guard)

        val confirmation =
            fixture.controller.confirm(fixture.state, PlaylistSnapshot())

        assertEquals(0, guard.blockCalls)
        assertEquals(0, fixture.repository.importCalls)
        assertEquals(
            PlaylistBackupUiError.StalePreview, confirmation.state.error)
        assertEquals(PlaylistBackupOperation.Idle, confirmation.state.operation)
    }

    @Test
    fun revisionChangeWhileTransactionIsAttemptedDoesNotImport() = runBlocking {
        val guard = RecordingStaleGuard {
            it.transactionAttempts++
            it.revision++
        }
        val fixture = confirmationFixture(guard)

        val confirmation =
            fixture.controller.confirm(fixture.state, PlaylistSnapshot())

        assertEquals(1, guard.transactionAttempts)
        assertEquals(0, guard.blockCalls)
        assertEquals(0, fixture.repository.importCalls)
        assertEquals(
            PlaylistBackupUiError.StalePreview, confirmation.state.error)
        assertEquals(PlaylistBackupOperation.Idle, confirmation.state.operation)
    }

    @Test
    fun reducerKeepsClosedPreviewInspectable() {
        val state =
            reducePlaylistBackupUiState(
                PlaylistBackupUiState(),
                PlaylistBackupUiAction.PreviewReady(preview(restorable = 0)))
        assertFalse(state.preview!!.canConfirm)
    }

    @Test
    fun committedImportCannotBeRetriedAfterSnapshotReadFails() = runBlocking {
        verifyCommittedImportAfterReadFailure(
            IllegalStateException("read failed"))
    }

    @Test
    fun committedImportCannotBeRetriedAfterSnapshotReadIsCancelled() =
        runBlocking {
            verifyCommittedImportAfterReadFailure(
                CancellationException("cancelled"))
        }

    @Test
    fun dismissalBeforeConfirmationClaimsGateAllowsFreshImport() = runBlocking {
        val repository = InMemoryPlaylistRepository()
        val launcher = RecordingLauncher()
        val controller =
            createPlaylistBackupController(
                PlaylistStateOwner(repository, Dispatchers.Unconfined),
                Dispatchers.Unconfined,
                launcher,
                SucceedingGuard())
        val state = openedRestorableState(controller, launcher)
        assertTrue(assertNotNull(state.preview).canConfirm)
        val importing =
            controller.reduce(
                state,
                PlaylistBackupUiAction.OperationStarted(
                    PlaylistBackupOperation.Importing))
        val dismissed =
            controller.reduce(importing, PlaylistBackupUiAction.DismissPreview)
        val confirmation = controller.confirm(dismissed, PlaylistSnapshot())

        assertEquals(emptyList(), repository.playlists())
        assertEquals(PlaylistBackupOperation.Idle, confirmation.state.operation)
        assertNull(confirmation.state.preview)
        assertNull(confirmation.playlistPublication)
        val opening = controller.beginOpen(confirmation.state)
        assertEquals(PlaylistBackupOperation.Opening, opening.operation)
    }

    private suspend fun verifyCommittedImportAfterReadFailure(
        failure: Exception,
    ) {
        val backing = InMemoryPlaylistRepository()
        val repository =
            object : PlaylistRepository by backing {
                var failRead = false

                override fun playlists(): List<PlaylistSummary> {
                    if (failRead) throw failure
                    return backing.playlists()
                }

                override fun importPlaylists(
                    playlists: List<PlaylistImportMutation>,
                ): List<PlaylistSummary> =
                    backing.importPlaylists(playlists).also {
                        failRead = true
                    }
            }
        val owner = PlaylistStateOwner(repository, Dispatchers.Unconfined)
        val launcher = RecordingLauncher()
        val controller =
            createPlaylistBackupController(
                owner, Dispatchers.Unconfined, launcher, SucceedingGuard())
        val state = openedRestorableState(controller, launcher)
        assertTrue(assertNotNull(state.preview).canConfirm)

        val lastConfirmed = PlaylistSnapshot()
        val readFailure =
            if (failure is CancellationException) {
                val importing =
                    state.copy(operation = PlaylistBackupOperation.Importing)
                assertSame(
                    failure,
                    assertFailsWith<CancellationException> {
                        controller.confirm(importing, lastConfirmed)
                    })
                val cancelled =
                    controller.reduce(
                        importing, PlaylistBackupUiAction.OperationCancelled)
                assertEquals(PlaylistBackupOperation.Idle, cancelled.operation)
                assertNull(cancelled.preview)
                null
            } else {
                val confirmation = controller.confirm(state, lastConfirmed)
                assertEquals(
                    PlaylistBackupOperation.Idle, confirmation.state.operation)
                assertNull(confirmation.state.preview)
                assertNull(confirmation.state.error)
                assertEquals(
                    1,
                    assertNotNull(confirmation.state.result).playlistsToCreate)
                assertNull(confirmation.confirmedSnapshot)
                assertIs<PlaylistStateAction.ReadFailed>(
                    confirmation.playlistPublication)
            }

        assertEquals("Restored", backing.playlists().single().name)
        controller.confirm(state, lastConfirmed)
        assertEquals(1, backing.playlists().size)

        repository.failRead = false
        val refreshed =
            assertIs<PlaylistStateAction.SnapshotConfirmed>(owner.refresh())
        if (readFailure != null) {
            assertTrue(refreshed.revision > readFailure.revision)
        }
        assertEquals(backing.playlists(), refreshed.snapshot.playlists)
    }

    /**
     * Two confirmations issued from the same UI frame must import exactly once.
     * The losing confirmation returns the caller state without touching the
     * repository, so the winning import cannot be duplicated and its success
     * state cannot be clobbered by a stale busy snapshot.
     */
    @Test
    fun concurrentConfirmationsImportExactlyOnce() = runBlocking {
        val repository = CountingRepository()
        val launcher = RecordingLauncher()
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val controller =
            createPlaylistBackupController(
                PlaylistStateOwner(repository, Dispatchers.Default),
                Dispatchers.Default,
                launcher,
                SuspendingSucceedingGuard(started, release))
        val state =
            openedRestorableState(controller, launcher)
                .copy(operation = PlaylistBackupOperation.Importing)

        withTimeout(5_000) {
            val first = async { controller.confirm(state, PlaylistSnapshot()) }
            started.await()
            val second = controller.confirm(state, PlaylistSnapshot())
            val dismissed =
                controller.reduce(state, PlaylistBackupUiAction.DismissPreview)
            val afterDismissal =
                controller.confirm(dismissed, PlaylistSnapshot())
            assertEquals(0, repository.importCalls)
            assertNull(second.confirmedSnapshot)
            assertEquals(
                PlaylistBackupOperation.Importing,
                afterDismissal.state.operation)
            assertNull(afterDismissal.playlistPublication)

            release.complete(Unit)
            val firstResult = first.await()
            assertEquals(1, repository.importCalls)
            assertNotNull(firstResult.confirmedSnapshot)
            assertEquals(
                1, assertNotNull(firstResult.state.result).playlistsToCreate)
            Unit
        }
    }

    @Test
    fun repeatedOpensRetainOnlyTheLatestPlan() = runBlocking {
        val repository = CountingRepository()
        val launcher = RecordingLauncher()
        val controller =
            createPlaylistBackupController(
                PlaylistStateOwner(repository, Dispatchers.Default),
                Dispatchers.Default,
                launcher,
                SucceedingGuard())
        val firstState = openedState(controller, launcher)
        val secondState = openedState(controller, launcher)

        assertEquals(1, controller.previewPlanCountForTest)

        val confirmation = controller.confirm(secondState, PlaylistSnapshot())
        assertNotNull(confirmation.confirmedSnapshot)
        assertEquals(1, repository.importCalls)
        assertEquals(0, controller.previewPlanCountForTest)
    }

    /**
     * The single-flight claim must be released when a confirmation finds no
     * retained plan: otherwise a stale confirmation after a successful import
     * permanently blocks every later confirm.
     */
    @Test
    fun staleConfirmationReleasesSingleFlightForLaterConfirmations() =
        runBlocking {
            val repository = CountingRepository()
            val launcher = RecordingLauncher()
            val controller =
                createPlaylistBackupController(
                    PlaylistStateOwner(repository, Dispatchers.Default),
                    Dispatchers.Default,
                    launcher,
                    SucceedingGuard())
            val retained =
                PlaylistSnapshot(
                    playlists = listOf(PlaylistSummary("kept", "Kept", 1, 1)))
            val state = openedState(controller, launcher)

            assertNotNull(controller.confirm(state, retained).confirmedSnapshot)

            // Same preview, but its plan was consumed by the import above.
            val stale = controller.confirm(state, retained)
            assertEquals(PlaylistBackupOperation.Idle, stale.state.operation)
            assertEquals(
                PlaylistBackupUiError.RepositoryFailed, stale.state.error)
            assertEquals(retained, stale.confirmedSnapshot)
            assertEquals(1, repository.importCalls)

            val fresh = openedState(controller, launcher)
            assertNotNull(controller.confirm(fresh, retained).confirmedSnapshot)
            assertEquals(2, repository.importCalls)
        }

    /** A non-cancellation failure must settle the surface, not escape it. */
    @Test
    fun failingRevisionGuardSettlesAsRepositoryFailure() = runBlocking {
        val fixture = confirmationFixture(ThrowingGuard())

        val retained =
            PlaylistSnapshot(
                playlists = listOf(PlaylistSummary("kept", "Kept", 1, 1)))
        val confirmation = fixture.controller.confirm(fixture.state, retained)

        assertEquals(
            PlaylistBackupUiError.RepositoryFailed, confirmation.state.error)
        assertEquals(PlaylistBackupOperation.Idle, confirmation.state.operation)
        assertEquals(retained, confirmation.confirmedSnapshot)
    }

    /**
     * An in-flight import must own the document-operation gate so an export or
     * open cannot start while the import is suspended in the revision guard,
     * and the gate must be released once the import settles.
     */
    @Test
    fun importClaimsDocumentGateSoExportCannotOverlap() = runBlocking {
        val repository = CountingRepository()
        val launcher = RecordingLauncher()
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val controller =
            createPlaylistBackupController(
                PlaylistStateOwner(repository, Dispatchers.Default),
                Dispatchers.Default,
                launcher,
                SuspendingSucceedingGuard(started, release))
        val state = openedState(controller, launcher)

        val importing = async { controller.confirm(state, PlaylistSnapshot()) }
        started.await()

        // Import holds the gate: the export is refused (state returned
        // untouched) rather than starting a second document operation.
        val overlap =
            controller.beginExport(
                PlaylistBackupUiState(), PlaylistSnapshot(), emptyList(), 0)
        assertEquals(PlaylistBackupOperation.Idle, overlap.operation)

        release.complete(Unit)
        val confirmation = importing.await()
        assertNotNull(confirmation.confirmedSnapshot)
        assertEquals(1, repository.importCalls)

        // After settlement the gate is free and export proceeds.
        val afterImport =
            controller.beginExport(
                PlaylistBackupUiState(), PlaylistSnapshot(), emptyList(), 0)
        assertEquals(PlaylistBackupOperation.Saving, afterImport.operation)
    }

    private suspend fun openedRestorableState(
        controller: PlaylistBackupController,
        launcher: RecordingLauncher,
    ): PlaylistBackupUiState {
        val source = PlaylistSummary("exported", "Restored", 0, 0)
        val track =
            LibraryTrack(
                id = "track",
                sourceId = "source",
                sourceLocalKey = "track.mp3",
                audioSource = AudioSource.FilePath("/track.mp3"),
                displayName = "track.mp3",
                title = "Track",
                artist = "Artist",
                album = "Album",
                durationMillis = 30_000,
                sizeBytes = null,
                modifiedAtEpochMillis = null,
                lastSeenScanId = null,
                createdAtEpochMillis = 0,
                updatedAtEpochMillis = 0,
            )
        return openedState(
            controller,
            launcher,
            PlaylistSnapshot(
                playlists = listOf(source),
                entriesByPlaylistId =
                    mapOf(
                        source.id to
                            listOf(
                                PlaylistEntry(
                                    "entry", source.id, track.id, 0, 0))),
            ),
            tracks = listOf(track),
        )
    }

    private suspend fun openedState(
        controller: PlaylistBackupController,
        launcher: RecordingLauncher,
        snapshot: PlaylistSnapshot = PlaylistSnapshot(),
        tracks: List<LibraryTrack> = emptyList(),
    ): PlaylistBackupUiState {
        val saving =
            controller.beginExport(PlaylistBackupUiState(), snapshot, tracks, 0)
        val opening =
            controller.beginOpen(
                controller.receiveSave(
                    saving, PlaylistBackupDocumentSaveResult.Success))
        return controller.receiveOpen(
            opening,
            PlaylistBackupDocumentOpenResult.Success(
                checkNotNull(launcher.bytes)),
            tracks,
            emptyList(),
            " imported",
            1,
        )
    }

    private suspend fun confirmationFixture(
        guard: PlaylistBackupRevisionGuard
    ): ConfirmationFixture {
        val repository = CountingRepository()
        val launcher = RecordingLauncher()
        val controller =
            createPlaylistBackupController(
                PlaylistStateOwner(repository, Dispatchers.Default),
                Dispatchers.Default,
                launcher,
                guard)
        val saving =
            controller.beginExport(
                PlaylistBackupUiState(), PlaylistSnapshot(), emptyList(), 0)
        val opening =
            controller.beginOpen(
                controller.receiveSave(
                    saving, PlaylistBackupDocumentSaveResult.Success))
        val state =
            controller.receiveOpen(
                opening,
                PlaylistBackupDocumentOpenResult.Success(
                    checkNotNull(launcher.bytes)),
                emptyList(),
                emptyList(),
                " imported",
                1,
            )
        return ConfirmationFixture(controller, state, repository)
    }

    private data class ConfirmationFixture(
        val controller: PlaylistBackupController,
        val state: PlaylistBackupUiState,
        val repository: CountingRepository,
    )

    private class RecordingStaleGuard(
        private val reviseBeforeTransaction: (RecordingStaleGuard) -> Unit,
    ) : PlaylistBackupRevisionGuard {
        var revision = 1L
        var transactionAttempts = 0
        var blockCalls = 0
        var expectedRevision: Long? = null

        override suspend fun <T> withCurrentRevision(
            expectedRevision: Long,
            block: suspend () -> T,
        ): PlaylistBackupRevisionGuardResult<T> {
            this.expectedRevision = expectedRevision
            reviseBeforeTransaction(this)
            if (revision != expectedRevision) {
                return PlaylistBackupRevisionGuardResult.Stale
            }
            blockCalls++
            return PlaylistBackupRevisionGuardResult.Current(block())
        }
    }

    private class ThrowingGuard : PlaylistBackupRevisionGuard {
        override suspend fun <T> withCurrentRevision(
            expectedRevision: Long,
            block: suspend () -> T,
        ): PlaylistBackupRevisionGuardResult<T> = error("revision guard failed")
    }

    private class SucceedingGuard : PlaylistBackupRevisionGuard {
        override suspend fun <T> withCurrentRevision(
            expectedRevision: Long,
            block: suspend () -> T,
        ): PlaylistBackupRevisionGuardResult<T> =
            PlaylistBackupRevisionGuardResult.Current(block())
    }

    private class SuspendingSucceedingGuard(
        private val started: CompletableDeferred<Unit>,
        private val release: CompletableDeferred<Unit>,
    ) : PlaylistBackupRevisionGuard {
        override suspend fun <T> withCurrentRevision(
            expectedRevision: Long,
            block: suspend () -> T,
        ): PlaylistBackupRevisionGuardResult<T> {
            started.complete(Unit)
            release.await()
            return PlaylistBackupRevisionGuardResult.Current(block())
        }
    }

    private class CountingRepository : PlaylistRepository {
        private val importCallCount = MutableStateFlow(0)
        val importCalls: Int
            get() = importCallCount.value

        override fun smartPlaylists(): List<SmartPlaylistSummary> = emptyList()

        override fun createSmartPlaylist(
            name: String,
            rule: SmartPlaylistRule,
        ): SmartPlaylistSummary = error("Not used by this test")

        override fun updateSmartPlaylist(
            id: String,
            name: String,
            rule: SmartPlaylistRule
        ) = error("Not used by this test")

        override fun deleteSmartPlaylist(id: String) =
            error("Not used by this test")

        override fun playlists(): List<PlaylistSummary> = emptyList()

        override fun playlist(id: String): PlaylistSummary? = null

        override fun entries(playlistId: String): List<PlaylistEntry> =
            emptyList()

        override fun create(name: String): PlaylistSummary = error("unused")

        override fun createWithEntries(
            name: String,
            trackIds: List<String>
        ): PlaylistSummary = error("unused")

        override fun importPlaylists(
            playlists: List<PlaylistImportMutation>
        ): List<PlaylistSummary> {
            importCallCount.update { it + 1 }
            return emptyList()
        }

        override fun rename(id: String, name: String) = error("unused")

        override fun delete(id: String) = error("unused")

        override fun append(playlistId: String, trackIds: List<String>) =
            error("unused")

        override fun removeEntry(entryId: String) = error("unused")

        override fun reorder(playlistId: String, entryIds: List<String>) =
            error("unused")
    }

    private class RecordingLauncher : PlaylistBackupDocumentLauncher {
        override val isAvailable = true
        var bytes: ByteArray? = null

        override fun save(suggestedFileName: String, bytes: ByteArray) {
            this.bytes = bytes
        }

        override fun open() = Unit
    }
}
