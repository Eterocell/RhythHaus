package com.eterocell.rhythhaus

import com.eterocell.rhythhaus.library.InMemoryLibraryRepository
import com.eterocell.rhythhaus.library.LibraryRepository
import com.eterocell.rhythhaus.library.LibrarySource
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.PlatformSourceAccess
import com.eterocell.rhythhaus.library.PlaylistEntry
import com.eterocell.rhythhaus.library.PlaylistImportMutation
import com.eterocell.rhythhaus.library.PlaylistRepository
import com.eterocell.rhythhaus.library.PlaylistSummary
import com.eterocell.rhythhaus.library.RemoveMissingTracksResult
import com.eterocell.rhythhaus.library.ScanChangeSummary
import com.eterocell.rhythhaus.library.ScanProgress
import com.eterocell.rhythhaus.library.ScanSession
import com.eterocell.rhythhaus.library.ScanStatus
import com.eterocell.rhythhaus.library.TrackArtwork
import com.eterocell.rhythhaus.library.TrackPlayHistory
import com.eterocell.rhythhaus.library.TrackUpsertResult
import com.eterocell.rhythhaus.library.impl.PlatformScanEvent
import com.eterocell.rhythhaus.library.toPlayableTrack
import com.eterocell.rhythhaus.library.ui.PlaylistSnapshot
import com.eterocell.rhythhaus.library.ui.PlaylistStateAction
import com.eterocell.rhythhaus.library.ui.PlaylistStateOwner
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupDocumentLauncher
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupDocumentOpenResult
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupDocumentSaveResult
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupOperation
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupRevisionGuard
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupRevisionGuardResult
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupUiState
import com.eterocell.rhythhaus.playlistbackup.createPlaylistBackupController
import com.eterocell.rhythhaus.session.PlaybackSessionReconcileResult
import com.eterocell.rhythhaus.session.PlaybackSessionReconciler
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield

class AppScanCancellationTest {
    @Test
    fun nativeProcessInitializesCatalogAndRecordsPlaybackWithoutComposition() =
        assertNativeProcessInitializes(
            playlistRepository = EmptyPlaylistRepository,
            expectPlaylistReadFailure = false,
        )

    @Test
    fun nativeProcessPublishesLibraryAfterPlaylistReadFailure() =
        assertNativeProcessInitializes(
            playlistRepository =
                object : PlaylistRepository by EmptyPlaylistRepository {
                    override fun playlists(): List<PlaylistSummary> =
                        error("playlist read unavailable")
                },
            expectPlaylistReadFailure = true,
        )

    private fun assertNativeProcessInitializes(
        playlistRepository: PlaylistRepository,
        expectPlaylistReadFailure: Boolean,
    ) = runBlocking {
        val repository =
            InMemoryLibraryRepository().apply {
                upsertSource(testSource())
                upsertTrack(testTrack("carplay"))
            }
        val scope =
            kotlinx.coroutines.CoroutineScope(
                kotlinx.coroutines.SupervisorJob() + Dispatchers.Default)
        val controller = PlaybackController(FakePlaybackEngine())
        var restoreCount = 0
        val lifecycle = PlaybackProcessLifecycle({ restoreCount++ }, scope)
        val facade =
            com.eterocell.rhythhaus.carplay.CarPlayFacade(
                repository, controller, scope) {
                    true
                }
        val publications = AuthoritativeLibraryPublicationOwner()
        try {
            val process =
                AppProcessState(
                    repository,
                    EmptyPlatformSourceAccess,
                    controller,
                    lifecycle,
                    PlaybackSessionReconciler {
                        PlaybackSessionReconcileResult.Applied
                    },
                    publications,
                    PlaylistStateOwner(playlistRepository, Dispatchers.Default),
                    facade,
                    scope,
                    loadCategoryLabels = {
                        com.eterocell.rhythhaus.carplay.CarPlayCategoryLabels(
                            "Songs", "Albums", "Artists", "Playlists")
                    },
                )
            val ready =
                CompletableDeferred<
                    com.eterocell.rhythhaus.carplay.CarPlaySnapshot>()
            val token = facade.observeSnapshots {
                // Catalog readiness and playlist availability are projected
                // from
                // separate flows; the first Ready snapshot may not reflect
                // both.
                if (it.libraryStatus ==
                    com.eterocell.rhythhaus.carplay.CarPlayLibraryStatus
                        .Ready &&
                    it.playlistsUnavailable == expectPlaylistReadFailure) {
                    ready.complete(it)
                }
            }
            val snapshot =
                try {
                    kotlinx.coroutines.withTimeout(5_000) { ready.await() }
                } finally {
                    facade.removeSnapshotObserver(token)
                }
            val entry = snapshot.categories.first().entries.single()
            val result =
                CompletableDeferred<
                    com.eterocell.rhythhaus.carplay.CarPlayCommandResult>()
            facade.selectEntry(entry.id, snapshot.revision, result::complete)
            assertEquals(
                com.eterocell.rhythhaus.carplay.CarPlayCommandResult.Applied,
                kotlinx.coroutines.withTimeout(5_000) { result.await() })
            kotlinx.coroutines.withTimeout(5_000) {
                publications.publications.first {
                    it?.content?.playHistory?.get("carplay")?.playCount == 1L
                }
            }
            val content =
                assertNotNull(
                    process.initial.value.content,
                    "Initial library content was not published",
                )
            lifecycle.restoreOnce(content.tracks.map { it.toPlayableTrack() })
            assertEquals(1, restoreCount)
            assertEquals(1L, repository.playHistory()["carplay"]?.playCount)
        } finally {
            scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        }
    }

    @Test
    fun admittedMutationRunsAndReturnsCoordinatorToIdleAfterSuccess() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}
            val orchestrator =
                AppLibraryOrchestrator(coordinator, publishError = {})
            var ran = false

            orchestrator.launch(LibraryOperationKind.Clear) {
                ran = true
            }

            assertTrue(ran)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
        }

    @Test
    fun failedMutationPublishesThrowableMessageAndReturnsCoordinatorToIdle() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}
            val errors = mutableListOf<String>()
            val orchestrator = AppLibraryOrchestrator(coordinator, errors::add)

            orchestrator.launch(LibraryOperationKind.Clear) {
                error("mutation failed")
            }

            assertEquals(listOf("mutation failed"), errors)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
        }

    @Test
    fun cancelledMutationRethrowsAndReturnsCoordinatorToIdle() = runBlocking {
        val coordinator = AppLibraryOperationCoordinator {}
        val errors = mutableListOf<String>()
        val orchestrator = AppLibraryOrchestrator(coordinator, errors::add)

        assertFailsWith<CancellationException> {
            orchestrator.launch(LibraryOperationKind.Clear) {
                throw CancellationException("cancelled")
            }
        }

        assertEquals(emptyList(), errors)
        assertEquals(LibraryOperationState.Idle, coordinator.state.value)
    }

    @Test
    fun admittedScanRunsThroughOrchestratorAndReturnsCoordinatorToIdle() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}
            val orchestrator =
                AppLibraryOrchestrator(coordinator, publishError = {})
            var ran = false

            orchestrator.launchScan {
                ran = true
            }

            assertTrue(ran)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
        }

    @Test
    fun scanOperationFailurePublishesThrowableMessageAndReturnsCoordinatorToIdle() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}
            val errors = mutableListOf<String>()
            val orchestrator = AppLibraryOrchestrator(coordinator, errors::add)

            orchestrator.launchScan {
                error("scan post-processing failed")
            }

            assertEquals(listOf("scan post-processing failed"), errors)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
        }

    @Test
    fun scanReadFailedPlaylistPublicationReachesOrchestratorErrorPath() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}
            val errors = mutableListOf<String>()
            val orchestrator = AppLibraryOrchestrator(coordinator, errors::add)

            orchestrator.launchScan { token ->
                publishScanContentAfterReconcile(
                    reconciler =
                        PlaybackSessionReconciler {
                            PlaybackSessionReconcileResult.Applied
                        },
                    playlistStateOwner =
                        PlaylistStateOwner(
                            FailingPlaylistRepository, Dispatchers.Default),
                    content = LibraryContentState(emptyList(), emptyList()),
                    session = testScanSession(ScanStatus.Completed),
                    ownerIsActive = { true },
                    publish = { publication ->
                        orchestrator.publishIfCurrent(token) {
                            publication.playlists
                                ?.requireSuccessfulPublication()
                        }
                    },
                )
            }

            assertEquals(listOf("playlist_load_failed"), errors)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
        }

    @Test
    fun mutationReadFailedPlaylistPublicationReachesOrchestratorErrorPath() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}
            val errors = mutableListOf<String>()
            val orchestrator = AppLibraryOrchestrator(coordinator, errors::add)

            orchestrator.launch(LibraryOperationKind.RemoveSource) { token ->
                orchestrator.publishIfCurrent(token) {
                    PlaylistStateAction.ReadFailed("playlist_load_failed")
                        .requireSuccessfulPublication()
                }
            }

            assertEquals(listOf("playlist_load_failed"), errors)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
        }

    @Test
    fun cancelledScanRethrowsWithoutPublishingErrorAndReturnsCoordinatorToIdle() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}
            val errors = mutableListOf<String>()
            val orchestrator = AppLibraryOrchestrator(coordinator, errors::add)

            assertFailsWith<CancellationException> {
                orchestrator.launchScan {
                    throw CancellationException("cancelled")
                }
            }

            assertEquals(emptyList(), errors)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
        }

    @Test
    fun activeMutationRejectsSecondMutationAndStaleTokenCannotPublishAfterReplacement() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}
            val orchestrator =
                AppLibraryOrchestrator(coordinator, publishError = {})
            val started = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            var firstToken: LibraryOperationToken? = null
            var secondRan = false

            coroutineScope {
                val first = async {
                    orchestrator.launch(LibraryOperationKind.Clear) { token ->
                        firstToken = token
                        started.complete(Unit)
                        release.await()
                    }
                }
                started.await()

                orchestrator.launch(LibraryOperationKind.RemoveSource) {
                    secondRan = true
                }
                assertEquals(false, secondRan)

                release.complete(Unit)
                first.await()
            }

            val replacement =
                coordinator.admitMutation(LibraryOperationKind.RemoveSource)
                    as LibraryOperationAdmission.Admitted
            var stalePublished = false

            assertEquals(
                null,
                orchestrator.publishIfCurrent(requireNotNull(firstToken)) {
                    stalePublished = true
                },
            )
            assertEquals(false, stalePublished)

            coordinator.complete(replacement.token)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
        }

    @Test
    fun repeatedScanAdmissionIsRejectedUntilCurrentOperationCompletes() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}

            val first = coordinator.admitScan()
            assertTrue(first is LibraryOperationAdmission.Admitted)
            assertEquals(
                LibraryOperationAdmission.Rejected, coordinator.admitScan())

            coordinator.complete(first.token)
            assertTrue(
                coordinator.admitScan() is LibraryOperationAdmission.Admitted)
        }

    @Test
    fun mutationCancellationRequestAndJoinCompleteBeforeMutationAdmission() =
        runBlocking {
            val events = mutableListOf<String>()
            val coordinator = AppLibraryOperationCoordinator {
                events += "cancel"
                yield()
                events += "joined"
            }
            val scan =
                coordinator.admitScan() as LibraryOperationAdmission.Admitted

            val mutation = coordinator.admitMutation(LibraryOperationKind.Clear)

            assertEquals(listOf("cancel", "joined"), events)
            assertTrue(mutation is LibraryOperationAdmission.Admitted)
            assertEquals(LibraryOperationKind.Clear, mutation.token.kind)
        }

    @Test
    fun mutationWriteWaitsForCancelledScanTerminalPersistenceBarrier() =
        runBlocking {
            val terminalPersistenceBarrier = CompletableDeferred<Unit>()
            val scanStarted = CompletableDeferred<Unit>()
            val cancellationJoinStarted = CompletableDeferred<Unit>()
            val repository = BarrierRecordingLibraryRepository()
            val coordinator = AppLibraryOperationCoordinator {
                cancellationJoinStarted.complete(Unit)
                terminalPersistenceBarrier.await()
            }
            val orchestrator =
                AppLibraryOrchestrator(coordinator, publishError = {})

            coroutineScope {
                val scan = async {
                    orchestrator.launchScan {
                        scanStarted.complete(Unit)
                        terminalPersistenceBarrier.await()
                    }
                }
                scanStarted.await()
                val mutation = async {
                    orchestrator.launch(LibraryOperationKind.RemoveSource) {
                        token ->
                        removeSourceInBackground(
                            sourceId = "source",
                            repository = repository,
                            platformAccess = EmptyPlatformSourceAccess,
                            reconciler =
                                PlaybackSessionReconciler {
                                    PlaybackSessionReconcileResult.Applied
                                },
                            ioDispatcher = Dispatchers.Default,
                            playlistStateOwner =
                                PlaylistStateOwner(
                                    EmptyPlaylistRepository,
                                    Dispatchers.Default),
                            publish = {
                                orchestrator.publishIfCurrent(token) { Unit }
                            },
                        )
                    }
                }

                cancellationJoinStarted.await()
                assertEquals(false, repository.removeStarted.isCompleted)
                terminalPersistenceBarrier.complete(Unit)
                scan.await()
                mutation.await()
            }

            assertEquals(1, repository.removeCalls)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
        }

    @Test
    fun mutationPreemptionLetsScannerPersistTerminalStateBeforeAdmission() =
        runBlocking {
            val scanSuspension = CompletableDeferred<Unit>()
            val scanStarted = CompletableDeferred<Unit>()
            val terminalPersistenceStarted = CompletableDeferred<Unit>()
            val allowTerminalPersistence = CompletableDeferred<Unit>()
            var terminalStatePersisted = false
            var scannerJob: kotlinx.coroutines.Job? = null
            val coordinator = AppLibraryOperationCoordinator {
                val job = checkNotNull(scannerJob)
                job.cancel()
                job.join()
            }

            coroutineScope {
                scannerJob = launch {
                    try {
                        scanStarted.complete(Unit)
                        scanSuspension.await()
                    } finally {
                        kotlinx.coroutines.withContext(
                            kotlinx.coroutines.NonCancellable) {
                                terminalPersistenceStarted.complete(Unit)
                                allowTerminalPersistence.await()
                                terminalStatePersisted = true
                            }
                    }
                }

                val scan = coordinator.admitScan()
                assertTrue(scan is LibraryOperationAdmission.Admitted)
                kotlinx.coroutines.withTimeout(5_000) { scanStarted.await() }

                val mutation = async {
                    coordinator.admitMutation(LibraryOperationKind.Clear)
                }
                try {
                    kotlinx.coroutines.withTimeout(5_000) {
                        terminalPersistenceStarted.await()
                    }
                    assertFalse(mutation.isCompleted)
                } finally {
                    allowTerminalPersistence.complete(Unit)
                }

                val admission =
                    kotlinx.coroutines.withTimeout(5_000) { mutation.await() }
                assertTrue(terminalStatePersisted)
                assertTrue(admission is LibraryOperationAdmission.Admitted)
                coordinator.complete(
                    (admission as LibraryOperationAdmission.Admitted).token,
                )
            }
        }

    @Test
    fun staleScanPublicationIsRejectedAfterMutationPreemptsScan() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}
            val scan =
                coordinator.admitScan() as LibraryOperationAdmission.Admitted
            val mutation =
                coordinator.admitMutation(LibraryOperationKind.RemoveSource)
                    as LibraryOperationAdmission.Admitted
            var published = false

            coordinator.publishIfCurrent(scan.token) { published = true }

            assertEquals(false, published)
            coordinator.complete(mutation.token)
        }

    @Test
    fun destructiveMutationsAreRejectedUntilTheCurrentMutationCompletes() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}
            val removeMissing =
                coordinator.admitMutation(
                    LibraryOperationKind.RemoveMissingTracks)
                    as LibraryOperationAdmission.Admitted

            assertEquals(
                LibraryOperationAdmission.Rejected,
                coordinator.admitMutation(LibraryOperationKind.RemoveSource),
            )
            assertEquals(
                LibraryOperationAdmission.Rejected,
                coordinator.admitMutation(LibraryOperationKind.Clear),
            )

            coordinator.complete(removeMissing.token)
            val next =
                coordinator.admitMutation(LibraryOperationKind.RemoveSource)
                    as LibraryOperationAdmission.Admitted
            coordinator.complete(next.token)
        }

    @Test
    fun queuedScanProgressCallbacksPreserveOrderForTerminalPublication() =
        runBlocking {
            val published = mutableListOf<ScanStatus>()
            val callbacks =
                OrderedScanProgressCallbacks(this) { progress ->
                    published += requireNotNull(progress.session).status
                }

            callbacks.offer(ScanProgress(testScanSession(ScanStatus.Scanning)))
            callbacks.offer(ScanProgress(testScanSession(ScanStatus.Completed)))
            callbacks.awaitPublished()

            assertEquals(
                listOf(ScanStatus.Scanning, ScanStatus.Completed), published)
        }

    @Test
    fun suspendingScanProgressPublicationsStaySerializedUntilCompletion() =
        runBlocking {
            val published = mutableListOf<ScanStatus>()
            var inFlight = 0
            var maxInFlight = 0
            val callbacks =
                OrderedScanProgressCallbacks(this) { progress ->
                    inFlight++
                    maxInFlight = maxOf(maxInFlight, inFlight)
                    // Main-thread publication suspends while the scan coroutine
                    // keeps offering progress, as in the real callback path.
                    yield()
                    published += requireNotNull(progress.session).status
                    inFlight--
                }

            callbacks.offer(ScanProgress(testScanSession(ScanStatus.Scanning)))
            callbacks.offer(ScanProgress(testScanSession(ScanStatus.Scanning)))
            callbacks.offer(ScanProgress(testScanSession(ScanStatus.Completed)))
            callbacks.awaitPublished()

            assertEquals(1, maxInFlight)
            assertEquals(
                listOf(
                    ScanStatus.Scanning,
                    ScanStatus.Scanning,
                    ScanStatus.Completed,
                ),
                published,
            )
        }

    @Test
    fun terminalScanRestorationRequiresAnExistingSource() {
        val source =
            com.eterocell.rhythhaus.library.LibrarySource(
                id = "source",
                platformKind =
                    com.eterocell.rhythhaus.library.LibraryPlatformKind
                        .JvmFolder,
                displayName = "Music",
                handle = "/music",
                createdAtEpochMillis = 1L,
            )
        val completed = testScanSession(ScanStatus.Completed)

        assertEquals(
            completed,
            restoredTerminalScanProgress(completed, listOf(source))?.session)
        assertEquals(null, restoredTerminalScanProgress(completed, emptyList()))
        assertEquals(
            null,
            restoredTerminalScanProgress(
                testScanSession(ScanStatus.Cancelling), listOf(source)),
        )
    }

    @Test
    fun restartRetainsCompletedSummarySeparatelyFromFailedTerminalReport() {
        val failed = testScanSession(ScanStatus.Failed).copy(id = "failed")
        val completed =
            testScanSession(ScanStatus.Completed)
                .copy(
                    id = "completed",
                    changeSummary = ScanChangeSummary(addedCount = 2),
                )

        val terminal =
            restoredTerminalScanState(
                failed,
                listOf(testSource()),
                errors = listOf(testScanError().copy(scanId = failed.id)),
            )
        val retainedSummary =
            restoredCompletedScanSession(completed, listOf(testSource()))

        assertEquals(failed, terminal.progress?.session)
        assertEquals("failed", terminal.progress?.session?.id)
        assertEquals(completed, retainedSummary)
        assertEquals(2, retainedSummary?.changeSummary?.addedCount)
        assertEquals(null, terminal.progress?.session?.changeSummary)
    }

    @Test
    fun authoritativeLibraryRevisionAdvancesExactlyOncePerAcceptedPublication() {
        val owner = AuthoritativeLibraryPublicationOwner()
        val first = LibraryContentState(emptyList(), listOf(testTrack("one")))
        val second = LibraryContentState(emptyList(), listOf(testTrack("two")))

        runBlocking {
            assertEquals(0, owner.revision)
            assertEquals(1, owner.publish(first).revision)
            assertEquals(1, owner.revision)
            assertEquals(2, owner.publish(second).revision)
            assertEquals(2, owner.revision)
        }
    }

    @Test
    fun authoritativePublicationCannotInterleaveBetweenRevisionCheckAndMutation() =
        runBlocking {
            val owner = AuthoritativeLibraryPublicationOwner()
            owner.publish(
                LibraryContentState(emptyList(), listOf(testTrack("one"))))
            val mutationStarted = CompletableDeferred<Unit>()
            val releaseMutation = CompletableDeferred<Unit>()
            var mutationCalls = 0

            coroutineScope {
                val mutation = async {
                    owner.withCurrentRevision(expectedRevision = 1) {
                        mutationCalls++
                        mutationStarted.complete(Unit)
                        releaseMutation.await()
                        "mutated"
                    }
                }
                mutationStarted.await()
                val publication = launch {
                    owner.publish(
                        LibraryContentState(
                            emptyList(), listOf(testTrack("two"))))
                }
                assertEquals(false, publication.isCompleted)
                releaseMutation.complete(Unit)
                assertEquals(
                    AuthoritativeRevisionResult.Current("mutated"),
                    mutation.await())
                publication.join()
            }

            assertEquals(1, mutationCalls)
            assertEquals(2, owner.revision)
            assertEquals(
                AuthoritativeRevisionResult.Stale,
                owner.withCurrentRevision(1) { error("must not mutate") })
        }

    @Test
    fun backupExportPublishesBusyBeforeSuspendedPreparation() = runBlocking {
        var state = PlaylistBackupUiState()
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val controller =
            createPlaylistBackupController(
                owner =
                    PlaylistStateOwner(
                        EmptyPlaylistRepository, Dispatchers.Default),
                dispatcher = Dispatchers.Default,
                launcher = RecordingPlaylistBackupDocumentLauncher(),
                revisionGuard =
                    object : PlaylistBackupRevisionGuard {
                        override suspend fun <T> withCurrentRevision(
                            expectedRevision: Long,
                            block: suspend () -> T,
                        ): PlaylistBackupRevisionGuardResult<T> =
                            PlaylistBackupRevisionGuardResult.Current(block())
                    },
            )
        val operation =
            async(start = CoroutineStart.UNDISPATCHED) {
                runPlaylistBackupOperation(
                    currentState = { state },
                    publishState = { state = it },
                    reduce = controller::reduce,
                    operation = PlaylistBackupOperation.Exporting,
                ) {
                    entered.complete(Unit)
                    release.await()
                    controller.beginExport(
                        state, PlaylistSnapshot(), emptyList(), 0L)
                }
            }
        entered.await()
        try {
            assertTrue(state.isBusy)
            assertEquals(PlaylistBackupOperation.Exporting, state.operation)
        } finally {
            release.complete(Unit)
        }
        assertEquals(
            PlaylistBackupOperation.Saving, operation.await().operation)
    }

    @Test
    fun backupOrchestrationPublishesIdleRetainedPreviewBeforeRethrowingCancellation() =
        runBlocking {
            val launcher = RecordingPlaylistBackupDocumentLauncher()
            val controller =
                createPlaylistBackupController(
                    owner =
                        PlaylistStateOwner(
                            EmptyPlaylistRepository, Dispatchers.Default),
                    dispatcher = Dispatchers.Default,
                    launcher = launcher,
                    revisionGuard =
                        object : PlaylistBackupRevisionGuard {
                            override suspend fun <T> withCurrentRevision(
                                expectedRevision: Long,
                                block: suspend () -> T,
                            ): PlaylistBackupRevisionGuardResult<T> =
                                PlaylistBackupRevisionGuardResult.Current(
                                    block())
                        },
                )
            val saving =
                controller.beginExport(
                    state = PlaylistBackupUiState(),
                    snapshot = PlaylistSnapshot(),
                    authoritativeTracks = emptyList(),
                    exportedAtEpochMillis = 0L,
                )
            val opening =
                controller.beginOpen(
                    controller.receiveSave(
                        saving,
                        PlaylistBackupDocumentSaveResult.Success,
                    ),
                )
            val preview =
                checkNotNull(
                    controller
                        .receiveOpen(
                            state = opening,
                            result =
                                PlaylistBackupDocumentOpenResult.Success(
                                    checkNotNull(launcher.savedBytes)),
                            destinationTracks = emptyList(),
                            existingPlaylistNames = emptyList(),
                            importedSuffix = " imported",
                            libraryRevision = 1L,
                        )
                        .preview,
                )
            val states =
                mutableListOf(
                    PlaylistBackupUiState(
                        operation = PlaylistBackupOperation.Importing,
                        preview = preview,
                    ),
                )

            val cancellation = CancellationException("gone")
            val thrown =
                assertFailsWith<CancellationException> {
                    runPlaylistBackupOperation(
                        currentState = { states.last() },
                        publishState = { state -> states.add(state) },
                        reduce = controller::reduce,
                    ) {
                        throw cancellation
                    }
                }

            assertSame(cancellation, thrown)
            assertEquals(PlaylistBackupOperation.Idle, states.last().operation)
            assertSame(preview, states.last().preview)
        }

    @Test
    fun requestScanCancellationMarksActiveScanAsCancellingImmediately() {
        val progress =
            ScanProgress(
                session =
                    ScanSession(
                        id = "scan-1",
                        sourceId = "source-1",
                        status = ScanStatus.Scanning,
                        startedAtEpochMillis = 1L,
                        filesVisited = 42,
                    ),
            )

        val result = progress.requestScanCancellation()

        assertEquals(ScanStatus.Cancelling, result?.session?.status)
        assertEquals(42, result?.session?.filesVisited)
    }

    @Test
    fun requestScanCancellationLeavesTerminalScanUntouched() {
        val progress =
            ScanProgress(
                session =
                    ScanSession(
                        id = "scan-1",
                        sourceId = "source-1",
                        status = ScanStatus.Completed,
                        startedAtEpochMillis = 1L,
                    ),
            )

        val result = progress.requestScanCancellation()

        assertSame(progress, result)
    }

    @Test
    fun initialLibraryAvailabilityRestoresBeforePublishing() = runBlocking {
        val events = mutableListOf<String>()
        val content =
            LibraryContentState(sources = emptyList(), tracks = emptyList())

        publishInitialLibraryContent(
            lifecycle = PlaybackSessionRestorer { events += "restore" },
            reconciler =
                PlaybackSessionReconciler {
                    events += "reconcile"
                    PlaybackSessionReconcileResult.Applied
                },
            content = content,
            updateState = { events += "publish" },
        )

        assertEquals(listOf("restore", "reconcile", "publish"), events)
    }

    @Test
    fun playbackMutationsStayDisabledUntilInitialRestoreCompletes() =
        runBlocking {
            val restoreStarted = kotlinx.coroutines.CompletableDeferred<Unit>()
            val allowRestore = kotlinx.coroutines.CompletableDeferred<Unit>()
            val publication = kotlinx.coroutines.CompletableDeferred<Unit>()

            coroutineScope {
                val job = async {
                    publishInitialLibraryContent(
                        lifecycle =
                            PlaybackSessionRestorer {
                                restoreStarted.complete(Unit)
                                allowRestore.await()
                            },
                        reconciler =
                            PlaybackSessionReconciler {
                                PlaybackSessionReconcileResult.Applied
                            },
                        content = LibraryContentState(emptyList(), emptyList()),
                        updateState = { publication.complete(Unit) },
                    )
                }

                restoreStarted.await()
                assertEquals(false, publication.isCompleted)
                allowRestore.complete(Unit)
                job.await()
                assertEquals(true, publication.isCompleted)
            }
        }

    @Test
    fun initialPublicationPolicyBlocksMutationsUntilTerminalOutcome() {
        val content = LibraryContentState(emptyList(), emptyList())
        val pending = InitialLibraryPublicationState()

        assertEquals(false, pending.isReady)
        assertEquals(false, pending.mutationsAllowed)
        assertEquals(null, pending.content)

        val succeeded = pending.complete(content)
        assertEquals(true, succeeded.isReady)
        assertEquals(true, succeeded.mutationsAllowed)
        assertSame(content, succeeded.content)
        assertEquals(null, succeeded.errorMessage)

        val failed =
            pending.failSafe(content, IllegalStateException("restore failed"))
        assertEquals(true, failed.isReady)
        assertEquals(true, failed.mutationsAllowed)
        assertSame(content, failed.content)
        assertEquals("restore failed", failed.errorMessage)
    }

    @Test
    fun restoreFailurePublishesAuthoritativeContentOnceAndReleasesGates() =
        runBlocking {
            val content =
                LibraryContentState(emptyList(), listOf(testTrack("one")))
            val states = mutableListOf<InitialLibraryPublicationState>()

            publishInitialLibraryContent(
                lifecycle =
                    PlaybackSessionRestorer {
                        throw IllegalStateException("restore failed")
                    },
                reconciler =
                    PlaybackSessionReconciler { error("must not reconcile") },
                content = content,
                updateState = states::add,
            )

            assertEquals(1, states.size)
            assertEquals(true, states.single().isReady)
            assertEquals(true, states.single().mutationsAllowed)
            assertSame(content, states.single().content)
            assertEquals("restore failed", states.single().errorMessage)
        }

    @Test
    fun reconcileFailureAfterRestorePublishesAuthoritativeContentOnceAndError() =
        runBlocking {
            val content =
                LibraryContentState(emptyList(), listOf(testTrack("one")))
            val states = mutableListOf<InitialLibraryPublicationState>()

            publishInitialLibraryContent(
                lifecycle = PlaybackSessionRestorer {},
                reconciler =
                    PlaybackSessionReconciler {
                        throw IllegalStateException("reconcile failed")
                    },
                content = content,
                updateState = states::add,
            )

            assertEquals(1, states.size)
            assertSame(content, states.single().content)
            assertEquals("reconcile failed", states.single().errorMessage)
        }

    @Test
    fun initialPublicationCancellationDoesNotPublishErrorState() = runBlocking {
        val states = mutableListOf<InitialLibraryPublicationState>()

        assertFailsWith<CancellationException> {
            publishInitialLibraryContent(
                lifecycle =
                    PlaybackSessionRestorer {
                        throw CancellationException("gone")
                    },
                reconciler =
                    PlaybackSessionReconciler {
                        PlaybackSessionReconcileResult.Applied
                    },
                content = LibraryContentState(emptyList(), emptyList()),
                updateState = states::add,
            )
        }

        assertEquals(emptyList(), states)
    }

    @Test
    fun scanReconcileFailureRethrowsForOrchestratorErrorConversion() =
        runBlocking {
            val content =
                LibraryContentState(emptyList(), listOf(testTrack("one")))
            val session = testScanSession(ScanStatus.Completed)
            val publications = mutableListOf<ScanPublicationState>()

            assertFailsWith<IllegalStateException> {
                publishScanContentAfterReconcile(
                    reconciler =
                        PlaybackSessionReconciler {
                            throw IllegalStateException("scan reconcile failed")
                        },
                    playlistStateOwner =
                        PlaylistStateOwner(
                            EmptyPlaylistRepository, Dispatchers.Default),
                    content = content,
                    session = session,
                    ownerIsActive = { true },
                    publish = publications::add,
                )
            }

            assertEquals(emptyList(), publications)
        }

    @Test
    fun scanCancellationAfterMutationCleansActiveProgressThenRethrows() =
        runBlocking {
            val content =
                LibraryContentState(emptyList(), listOf(testTrack("one")))
            val publications = mutableListOf<ScanPublicationState>()

            assertFailsWith<CancellationException> {
                publishScanContentAfterReconcile(
                    reconciler =
                        PlaybackSessionReconciler {
                            throw CancellationException("cancelled")
                        },
                    playlistStateOwner =
                        PlaylistStateOwner(
                            EmptyPlaylistRepository, Dispatchers.Default),
                    content = content,
                    session = testScanSession(ScanStatus.Scanning),
                    ownerIsActive = { true },
                    publish = publications::add,
                )
            }

            assertEquals(1, publications.size)
            assertSame(content, publications.single().content)
            assertEquals(
                ScanStatus.Cancelled,
                publications.single().progress.session?.status)
            assertEquals(false, publications.single().progress.isActive)
            assertEquals(null, publications.single().errorMessage)
        }

    @Test
    fun scanCancellationWithGoneOwnerDoesNotPublishCleanup() = runBlocking {
        val publications = mutableListOf<ScanPublicationState>()

        assertFailsWith<CancellationException> {
            publishScanContentAfterReconcile(
                reconciler =
                    PlaybackSessionReconciler {
                        throw CancellationException("cancelled")
                    },
                playlistStateOwner =
                    PlaylistStateOwner(
                        EmptyPlaylistRepository, Dispatchers.Default),
                content = LibraryContentState(emptyList(), emptyList()),
                session = testScanSession(ScanStatus.Scanning),
                ownerIsActive = { false },
                publish = publications::add,
            )
        }

        assertEquals(emptyList(), publications)
    }

    @Test
    fun scanCancellationPreservesOriginalCancellationWhenLoadingErrorsFails() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}
            val errors = mutableListOf<String>()
            val orchestrator = AppLibraryOrchestrator(coordinator, errors::add)
            val cancellation = CancellationException("original cancellation")
            val publications = mutableListOf<ScanPublicationState>()

            val thrown =
                assertFailsWith<CancellationException> {
                    orchestrator.launchScan { token ->
                        publishScanContentAfterReconcile(
                            reconciler =
                                PlaybackSessionReconciler {
                                    throw cancellation
                                },
                            playlistStateOwner =
                                PlaylistStateOwner(
                                    FailingPlaylistRepository,
                                    Dispatchers.Default),
                            content =
                                LibraryContentState(emptyList(), emptyList()),
                            session = testScanSession(ScanStatus.Scanning),
                            loadScanErrors = { error("error lookup failed") },
                            ownerIsActive = { true },
                            publish = { publication ->
                                publications += publication
                                orchestrator.publishIfCurrent(token) { Unit }
                            },
                        )
                    }
                }

            assertSame(cancellation, thrown)
            assertEquals(emptyList(), errors)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
            assertEquals(1, publications.size)
            assertEquals(emptyList(), publications.single().scanErrors)
            assertEquals(
                ScanStatus.Cancelled,
                publications.single().progress.session?.status)
        }

    @Test
    fun scanCancellationRetainsRecoveryPublicationFailure() = runBlocking {
        val cancellation = CancellationException("scan cancelled")
        val failure = IllegalStateException("recovery could not publish")
        val thrown =
            assertFailsWith<CancellationException> {
                publishScanContentAfterReconcile(
                    reconciler =
                        PlaybackSessionReconciler { throw cancellation },
                    playlistStateOwner =
                        PlaylistStateOwner(
                            EmptyPlaylistRepository, Dispatchers.Default),
                    content = LibraryContentState(emptyList(), emptyList()),
                    session = testScanSession(ScanStatus.Scanning),
                    ownerIsActive = { true },
                    publish = { throw failure },
                )
            }

        assertSame(cancellation, thrown)
        assertEquals(listOf(failure), thrown.suppressedExceptions)
    }

    @Test
    fun scanPublicationLoadsErrorsAsPartOfTerminalPublication() = runBlocking {
        val errors = listOf(testScanError())
        val publications = mutableListOf<ScanPublicationState>()

        publishScanContentAfterReconcile(
            reconciler =
                PlaybackSessionReconciler {
                    PlaybackSessionReconcileResult.Applied
                },
            playlistStateOwner =
                PlaylistStateOwner(
                    EmptyPlaylistRepository, Dispatchers.Default),
            content = LibraryContentState(emptyList(), emptyList()),
            session = testScanSession(ScanStatus.Completed),
            loadScanErrors = { errors },
            ownerIsActive = { true },
            publish = publications::add,
        )

        assertEquals(errors, publications.single().scanErrors)
    }

    @Test
    fun completedScanErrorLookupFailurePublishesOneConvertedErrorWithoutTerminalPublication() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator {}
            val errors = mutableListOf<String>()
            val publications = mutableListOf<ScanPublicationState>()
            val orchestrator = AppLibraryOrchestrator(coordinator, errors::add)

            orchestrator.launchScan { token ->
                publishScanContentAfterReconcile(
                    reconciler =
                        PlaybackSessionReconciler {
                            PlaybackSessionReconcileResult.Applied
                        },
                    playlistStateOwner =
                        PlaylistStateOwner(
                            EmptyPlaylistRepository, Dispatchers.Default),
                    content = LibraryContentState(emptyList(), emptyList()),
                    session = testScanSession(ScanStatus.Completed),
                    loadScanErrors = { error("scan error lookup failed") },
                    ownerIsActive = { true },
                    publish = { publication ->
                        publications += publication
                        orchestrator.publishIfCurrent(token) { Unit }
                    },
                )
            }

            assertEquals(listOf("scan error lookup failed"), errors)
            assertEquals(emptyList(), publications)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
        }

    @Test
    fun rejectedRemoveMissingTracksUsesDeterministicErrorMessage() {
        assertEquals(
            "Unable to remove missing tracks: StaleCompletedScan",
            removeMissingTracksRejectionMessage(
                com.eterocell.rhythhaus.library
                    .RemoveMissingTracksRejectionReason
                    .StaleCompletedScan,
            ),
        )
    }

    @Test
    fun removeMissingTracksCallbackBoundaryRetainsRejectedErrorsAndClearsAcceptedErrors() =
        runBlocking {
            val existingErrors = listOf(testScanError())
            var scanErrors = existingErrors
            val publish = { publication: LibraryMutationPublication ->
                scanErrors = resolveMutationScanErrors(scanErrors, publication)
            }

            val rejectedPublication =
                removeMissingTracksPublication(
                    result =
                        com.eterocell.rhythhaus.library
                            .RemoveMissingTracksResult
                            .Rejected(
                                com.eterocell.rhythhaus.library
                                    .RemoveMissingTracksRejectionReason
                                    .StaleCompletedScan,
                            ),
                    content =
                        LibraryContentState(
                            emptyList(), listOf(testTrack("existing"))),
                )

            assertEquals(null, rejectedPublication.content)
            assertEquals(null, rejectedPublication.playlists)
            assertEquals(
                "Unable to remove missing tracks: StaleCompletedScan",
                rejectedPublication.errorMessage,
            )
            publish(rejectedPublication)
            assertEquals(existingErrors, scanErrors)

            val acceptedPublication =
                removeMissingTracksPublication(
                    result =
                        com.eterocell.rhythhaus.library
                            .RemoveMissingTracksResult
                            .Removed(count = 1),
                    content = LibraryContentState(emptyList(), emptyList()),
                )
            publish(acceptedPublication)
            assertEquals(emptyList(), scanErrors)
        }

    @Test
    fun restoredTerminalScanStateLoadsErrorsFromTheRestoredSession() {
        val session = testScanSession(ScanStatus.Completed)
        val errors = listOf(testScanError())

        val restored =
            restoredTerminalScanState(session, listOf(testSource()), errors)

        assertEquals(session, restored.progress?.session)
        assertEquals(errors, restored.errors)
    }

    @Test
    fun restoredTerminalScanStateSuppressesErrorsWhenProgressCannotBeRestored() {
        val errors = listOf(testScanError())

        assertEquals(
            RestoredTerminalScanState(progress = null, errors = emptyList()),
            restoredTerminalScanState(
                session = testScanSession(ScanStatus.Completed),
                sources = emptyList(),
                errors = errors,
            ),
        )
        assertEquals(
            RestoredTerminalScanState(progress = null, errors = emptyList()),
            restoredTerminalScanState(
                session = testScanSession(ScanStatus.Scanning),
                sources = listOf(testSource()),
                errors = errors,
            ),
        )
        assertEquals(
            RestoredTerminalScanState(progress = null, errors = emptyList()),
            restoredTerminalScanState(
                session = testScanSession(ScanStatus.Cancelling),
                sources = listOf(testSource()),
                errors = errors,
            ),
        )
        // A missing session must not keep errors from an earlier scan on
        // screen just because both session ids are null.
        assertEquals(
            RestoredTerminalScanState(progress = null, errors = emptyList()),
            restoredTerminalScanState(
                session = null,
                sources = listOf(testSource()),
                errors = errors,
            ),
        )
    }

    @Test
    fun startupPublicationCarriesFavoriteIdsLoadedFromRepository() =
        runBlocking {
            val repository =
                InMemoryLibraryRepository().apply {
                    upsertSource(testSource())
                    upsertTrack(testTrack("favorite"))
                    setTrackFavorite("favorite", favorite = true)
                }
            val states = mutableListOf<InitialLibraryPublicationState>()

            publishInitialLibraryContent(
                lifecycle = PlaybackSessionRestorer {},
                reconciler =
                    PlaybackSessionReconciler {
                        PlaybackSessionReconcileResult.Applied
                    },
                content =
                    loadLibraryContent(repository, EmptyPlatformSourceAccess),
                updateState = states::add,
            )

            assertEquals(
                setOf("favorite"),
                states.single().content?.favoriteTrackIds,
            )
        }

    @Test
    fun startupContentCarriesHistoryAndCreatedTimeSnapshots() = runBlocking {
        val repository =
            InMemoryLibraryRepository().apply {
                upsertSource(testSource())
                upsertTrack(testTrack("history"))
                recordTrackPlayed("history", 100L)
            }

        val content = loadLibraryContent(repository, EmptyPlatformSourceAccess)
        repository.recordTrackPlayed("history", 200L)

        assertEquals(
            mapOf("history" to TrackPlayHistory("history", 1L, 100L)),
            content.playHistory,
        )
        assertEquals(mapOf("history" to 1L), content.createdAtByTrackId)
    }

    @Test
    fun scanPublicationCarriesFavoriteIdsLoadedFromRepository() = runBlocking {
        val repository =
            InMemoryLibraryRepository().apply {
                upsertSource(testSource())
                upsertTrack(testTrack("favorite"))
                setTrackFavorite("favorite", favorite = true)
            }
        val publications = mutableListOf<ScanPublicationState>()

        publishScanContentAfterReconcile(
            reconciler =
                PlaybackSessionReconciler {
                    PlaybackSessionReconcileResult.Applied
                },
            playlistStateOwner =
                PlaylistStateOwner(
                    EmptyPlaylistRepository, Dispatchers.Default),
            content = loadLibraryContent(repository, EmptyPlatformSourceAccess),
            session = testScanSession(ScanStatus.Completed),
            publish = publications::add,
            ownerIsActive = { true },
        )

        assertEquals(
            setOf("favorite"),
            publications.single().content.favoriteTrackIds,
        )
    }

    @Test
    fun favoriteMutationPublishesCurrentStateWithoutChangingPlaybackState() =
        runBlocking {
            val repository =
                InMemoryLibraryRepository().apply {
                    upsertSource(testSource())
                    upsertTrack(testTrack("favorite"))
                }
            val owner = AuthoritativeLibraryPublicationOwner()
            val initial =
                owner.publish(
                    loadLibraryContent(repository, EmptyPlatformSourceAccess))
            val orchestrator =
                AppLibraryOrchestrator(
                    coordinator = AppLibraryOperationCoordinator {},
                    publishError = {},
                )
            val controller = PlaybackController(FakePlaybackEngine())
            controller.setQueue(
                listOf(testTrack("favorite").toPlayableTrack()),
                selectedTrackId = "favorite",
            )
            controller.seekTo(42)
            controller.setRepeatMode(RepeatMode.RepeatPlaylist)
            controller.setShuffleMode(ShuffleMode.On)
            val playbackBefore = controller.state.value
            var published: AuthoritativeLibraryPublication? = null

            assertTrue(
                setTrackFavoriteAndPublish(
                    orchestrator = orchestrator,
                    publicationOwner = owner,
                    repository = repository,
                    platformAccess = EmptyPlatformSourceAccess,
                    trackId = "favorite",
                    favorite = true,
                    ioDispatcher = Dispatchers.Default,
                    publish = { _, publication -> published = publication },
                ),
            )

            assertEquals(
                setOf("favorite"),
                published?.content?.favoriteTrackIds,
            )
            assertEquals(playbackBefore, controller.state.value)
        }

    @Test
    fun scanPublicationReconcilesFavoritesWrittenWhileScanWasActive() =
        runBlocking {
            val repository =
                InMemoryLibraryRepository().apply {
                    upsertSource(testSource())
                    upsertTrack(testTrack("favorite"))
                }
            val owner = AuthoritativeLibraryPublicationOwner()
            owner.publish(
                loadLibraryContent(repository, EmptyPlatformSourceAccess))
            repository.setTrackFavorite("favorite", favorite = true)

            val publication =
                owner.publishWithFavoriteReconciliation(
                    content =
                        LibraryContentState(
                            emptyList(), listOf(testTrack("favorite"))),
                    favoriteTrackIds = { repository.favoriteTrackIds() },
                )

            assertEquals(
                setOf("favorite"), publication.content.favoriteTrackIds)
            assertEquals(
                repository.favoriteTrackIds(),
                publication.content.favoriteTrackIds)
        }

    @Test
    fun concurrentFavoriteWritesPublishBothIdsInRevisionOrder() = runBlocking {
        val repository =
            InMemoryLibraryRepository().apply {
                upsertSource(testSource())
                upsertTrack(testTrack("first"))
                upsertTrack(testTrack("second"))
            }
        val owner = AuthoritativeLibraryPublicationOwner()
        owner.publish(loadLibraryContent(repository, EmptyPlatformSourceAccess))
        val orchestrator =
            AppLibraryOrchestrator(
                AppLibraryOperationCoordinator {}, publishError = {})
        val publications = mutableListOf<AuthoritativeLibraryPublication>()

        coroutineScope {
            listOf("first", "second")
                .map { id ->
                    async {
                        setTrackFavoriteAndPublish(
                            orchestrator = orchestrator,
                            publicationOwner = owner,
                            repository = repository,
                            platformAccess = EmptyPlatformSourceAccess,
                            trackId = id,
                            favorite = true,
                            ioDispatcher = Dispatchers.Default,
                            publish = { _, publication ->
                                publications += publication
                            },
                        )
                    }
                }
                .forEach { it.await() }
        }

        assertEquals(setOf("first", "second"), repository.favoriteTrackIds())
        assertEquals(
            setOf("first", "second"),
            publications.last().content.favoriteTrackIds)
        assertEquals(3L, publications.last().revision)
    }

    @Test
    fun destructivePublicationCannotOverwriteFavoriteProjection() =
        runBlocking {
            val repository =
                InMemoryLibraryRepository().apply {
                    upsertSource(testSource())
                    upsertTrack(testTrack("favorite"))
                }
            val owner = AuthoritativeLibraryPublicationOwner()
            owner.publish(
                loadLibraryContent(repository, EmptyPlatformSourceAccess))
            repository.setTrackFavorite("favorite", favorite = true)

            val publication =
                owner.publishWithFavoriteReconciliation(
                    content = LibraryContentState(emptyList(), emptyList()),
                    favoriteTrackIds = { repository.favoriteTrackIds() },
                )

            assertEquals(
                setOf("favorite"), publication.content.favoriteTrackIds)
            assertEquals(
                repository.favoriteTrackIds(),
                publication.content.favoriteTrackIds)
        }

    @Test
    fun scanPublicationCannotOverwriteAcceptedHistory() = runBlocking {
        val repository =
            InMemoryLibraryRepository().apply {
                upsertSource(testSource())
                upsertTrack(testTrack("history"))
            }
        val owner = AuthoritativeLibraryPublicationOwner()
        owner.publish(loadLibraryContent(repository, EmptyPlatformSourceAccess))
        val scanContent =
            loadLibraryContent(repository, EmptyPlatformSourceAccess)
        val historyPublications =
            mutableListOf<AuthoritativeLibraryPublication>()

        recordPlaybackHistoryAndPublish(
            event = PlaybackStarted(1L, "history-occurrence", "history"),
            publicationOwner = owner,
            repository = repository,
            platformAccess = EmptyPlatformSourceAccess,
            playedAtEpochMillis = 100L,
            ioDispatcher = Dispatchers.Default,
            publish = historyPublications::add,
        )
        val scanPublication =
            owner.publishWithFavoriteReconciliation(
                content = scanContent,
                favoriteTrackIds = repository::favoriteTrackIds,
                playHistory = repository::playHistory,
                createdAtByTrackId = repository::currentCreatedAtByTrackId,
            )

        val expectedHistory =
            mapOf("history" to TrackPlayHistory("history", 1L, 100L))
        assertEquals(
            expectedHistory, historyPublications.single().content.playHistory)
        assertEquals(expectedHistory, scanPublication.content.playHistory)
        assertEquals(
            mapOf("history" to 1L),
            scanPublication.content.createdAtByTrackId,
        )
    }

    @Test
    fun destructivePublicationDropsHistoryForRemovedTracks() = runBlocking {
        val repository =
            InMemoryLibraryRepository().apply {
                upsertSource(testSource())
                upsertTrack(testTrack("history"))
                recordTrackPlayed("history", 100L)
            }
        val owner = AuthoritativeLibraryPublicationOwner()
        owner.publish(loadLibraryContent(repository, EmptyPlatformSourceAccess))

        repository.removeSource("source")
        val publication =
            owner.publishWithFavoriteReconciliation(
                content =
                    LibraryContentState(
                        sources = emptyList(),
                        tracks = emptyList(),
                    ),
                favoriteTrackIds = repository::favoriteTrackIds,
                playHistory = repository::playHistory,
                createdAtByTrackId = repository::currentCreatedAtByTrackId,
            )

        assertEquals(emptyList(), publication.content.tracks)
        assertEquals(emptyMap(), publication.content.playHistory)
        assertEquals(emptyMap(), publication.content.createdAtByTrackId)
    }

    @Test
    fun staleFavoritePublicationCannotOverwriteNewerLibraryState() =
        runBlocking {
            val owner = AuthoritativeLibraryPublicationOwner()
            val initial =
                LibraryContentState(
                    sources = emptyList(),
                    tracks = listOf(testTrack("initial")),
                    favoriteTrackIds = setOf("initial"),
                )
            val newer =
                LibraryContentState(
                    sources = emptyList(),
                    tracks = listOf(testTrack("newer")),
                    favoriteTrackIds = setOf("newer"),
                )
            val stale =
                LibraryContentState(
                    sources = emptyList(),
                    tracks = listOf(testTrack("stale")),
                    favoriteTrackIds = setOf("stale"),
                )
            var visible = initial
            val firstPublication = owner.publish(initial)
            val newerPublication = owner.publish(newer)
            visible = newerPublication.content

            when (val result =
                owner.publishIfCurrentRevision(
                    firstPublication.revision, stale)) {
                is AuthoritativeRevisionResult.Current ->
                    visible = result.value.content
                AuthoritativeRevisionResult.Stale -> Unit
            }

            assertEquals(newer, visible)
            assertEquals(newerPublication.revision, owner.revision)
        }

    @Test
    fun favoriteMutationResolvesCurrentRevisionAtExecution() = runBlocking {
        val repository =
            InMemoryLibraryRepository().apply {
                upsertSource(testSource())
                upsertTrack(testTrack("favorite"))
            }
        val owner = AuthoritativeLibraryPublicationOwner()
        val initial =
            owner.publish(
                loadLibraryContent(repository, EmptyPlatformSourceAccess))
        val newer =
            owner.publish(
                LibraryContentState(
                    sources = emptyList(),
                    tracks = listOf(testTrack("newer")),
                    favoriteTrackIds = setOf("newer"),
                ),
            )
        val orchestrator =
            AppLibraryOrchestrator(
                coordinator = AppLibraryOperationCoordinator {},
                publishError = {},
            )
        var publicationCalls = 0

        assertTrue(
            setTrackFavoriteAndPublish(
                orchestrator = orchestrator,
                publicationOwner = owner,
                repository = repository,
                platformAccess = EmptyPlatformSourceAccess,
                trackId = "favorite",
                favorite = true,
                ioDispatcher = Dispatchers.Default,
                publish = { _, _ -> publicationCalls++ },
            ),
        )

        assertEquals(setOf("favorite"), repository.favoriteTrackIds())
        assertEquals(newer.revision + 1, owner.revision)
        assertEquals(1, publicationCalls)
    }

    @Test
    fun cancellationAfterFavoriteWritePublishesAuthoritativeStateBeforeRethrow() =
        runBlocking {
            val backingRepository =
                InMemoryLibraryRepository().apply {
                    upsertSource(testSource())
                    upsertTrack(testTrack("favorite"))
                }
            val repository =
                CancellationAfterFavoriteWriteRepository(backingRepository)
            val owner = AuthoritativeLibraryPublicationOwner()
            val initial =
                owner.publish(
                    loadLibraryContent(repository, EmptyPlatformSourceAccess))
            val coordinator = AppLibraryOperationCoordinator {}
            val orchestrator =
                AppLibraryOrchestrator(coordinator, publishError = {})
            val cancellation =
                CancellationException("cancel after favorite write")
            val completionCause = CompletableDeferred<Throwable?>()
            var visible = initial.content

            coroutineScope {
                lateinit var mutation: kotlinx.coroutines.Deferred<Boolean>
                repository.cancelMutation = { mutation.cancel(cancellation) }
                mutation =
                    async(start = CoroutineStart.LAZY) {
                        setTrackFavoriteAndPublish(
                            orchestrator = orchestrator,
                            publicationOwner = owner,
                            repository = repository,
                            platformAccess = EmptyPlatformSourceAccess,
                            trackId = "favorite",
                            favorite = true,
                            ioDispatcher = Dispatchers.Default,
                            publish = { _, publication ->
                                visible = publication.content
                            },
                        )
                    }
                mutation.invokeOnCompletion(completionCause::complete)

                mutation.start()
                assertSame(
                    cancellation,
                    completionCause.await(),
                )
                assertFailsWith<CancellationException> { mutation.await() }
            }

            assertEquals(
                setOf("favorite"), backingRepository.favoriteTrackIds())
            assertEquals(
                setOf("favorite"),
                visible.favoriteTrackIds,
            )
            assertEquals(initial.revision + 1, owner.revision)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
        }

    @Test
    fun destructiveAdmissionSupersedesFavoritePublicationBlockedBeforeCommit() =
        runBlocking {
            val backing =
                InMemoryLibraryRepository().apply {
                    upsertSource(testSource())
                    upsertTrack(testTrack("favorite"))
                }
            val repository = BlockingFavoriteWriteRepository(backing)
            val owner = AuthoritativeLibraryPublicationOwner()
            owner.publish(
                loadLibraryContent(repository, EmptyPlatformSourceAccess))
            val orchestrator =
                AppLibraryOrchestrator(
                    coordinator = AppLibraryOperationCoordinator {},
                    publishError = {},
                )
            var favoritePublished = false

            coroutineScope {
                // The favorite blocks inside the (off-lock) mutation before its
                // revision is assigned, so the gate-checked publication has not
                // run yet.
                val favoriteMutation = async {
                    setTrackFavoriteAndPublish(
                        orchestrator = orchestrator,
                        publicationOwner = owner,
                        repository = repository,
                        platformAccess = EmptyPlatformSourceAccess,
                        trackId = "favorite",
                        favorite = true,
                        ioDispatcher = Dispatchers.Default,
                        publish = { _, _ -> favoritePublished = true },
                    )
                }

                repository.favoriteWriteStarted.await()
                var destructiveMutationRan = false
                val destructiveMutation = async {
                    // Report #1239: the destructive operation is admitted while
                    // the favorite is still in flight (favorites no longer hold
                    // `current`) and supersedes the favorite token.
                    orchestrator.launch(LibraryOperationKind.Clear) {
                        destructiveMutationRan = true
                    }
                }
                destructiveMutation.await()
                assertTrue(destructiveMutationRan)

                repository.releaseFavoriteWrite.complete(Unit)
                favoriteMutation.await()
            }

            // The favorite's stale projection is dropped instead of
            // resurrecting the library the Clear already removed.
            assertFalse(favoritePublished)
        }

    @Test
    fun destructiveAdmissionDuringFavoritePublishSuspensionRejectsStaleCommit() =
        runBlocking {
            val repository =
                InMemoryLibraryRepository().apply {
                    upsertSource(testSource())
                    upsertTrack(testTrack("favorite"))
                }
            val owner = AuthoritativeLibraryPublicationOwner()
            owner.publish(
                loadLibraryContent(repository, EmptyPlatformSourceAccess))
            val orchestrator =
                AppLibraryOrchestrator(
                    coordinator = AppLibraryOperationCoordinator {},
                    publishError = {},
                )
            val publishStarted = CompletableDeferred<Unit>()
            val resumePublish = CompletableDeferred<Unit>()
            var favoritePublished = false

            coroutineScope {
                val favoriteMutation = async {
                    setTrackFavoriteAndPublish(
                        orchestrator = orchestrator,
                        publicationOwner = owner,
                        repository = repository,
                        platformAccess = EmptyPlatformSourceAccess,
                        trackId = "favorite",
                        favorite = true,
                        ioDispatcher = Dispatchers.Default,
                        publish = { token, _ ->
                            publishStarted.complete(Unit)
                            resumePublish.await()
                            favoritePublished =
                                orchestrator.commitIfCurrent(token) {
                                    favoritePublished = true
                                }
                        },
                    )
                }

                publishStarted.await()
                assertTrue(orchestrator.launch(LibraryOperationKind.Clear) {})
                resumePublish.complete(Unit)
                favoriteMutation.await()
            }

            assertFalse(favoritePublished)
        }
}

private object EmptyPlaylistRepository : PlaylistRepository {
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

    override fun playlists(): List<PlaylistSummary> = emptyList()

    override fun playlist(id: String): PlaylistSummary? = null

    override fun entries(playlistId: String): List<PlaylistEntry> = emptyList()

    override fun create(name: String): PlaylistSummary =
        error("Not used by this test")

    override fun createWithEntries(
        name: String,
        trackIds: List<String>
    ): PlaylistSummary = error("Not used by this test")

    override fun importPlaylists(
        playlists: List<PlaylistImportMutation>
    ): List<PlaylistSummary> = error("Not used by this test")

    override fun rename(id: String, name: String) =
        error("Not used by this test")

    override fun delete(id: String) = error("Not used by this test")

    override fun append(playlistId: String, trackIds: List<String>) =
        error("Not used by this test")

    override fun removeEntry(entryId: String) = error("Not used by this test")

    override fun reorder(playlistId: String, entryIds: List<String>) =
        error("Not used by this test")
}

private object FailingPlaylistRepository : PlaylistRepository {
    override fun smartPlaylists() = error("Not used by this test")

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

    override fun playlists(): List<PlaylistSummary> =
        error("playlist read failed")

    override fun playlist(id: String): PlaylistSummary? =
        error("Not used by this test")

    override fun entries(playlistId: String): List<PlaylistEntry> =
        error("Not used by this test")

    override fun create(name: String): PlaylistSummary =
        error("Not used by this test")

    override fun createWithEntries(
        name: String,
        trackIds: List<String>
    ): PlaylistSummary = error("Not used by this test")

    override fun importPlaylists(
        playlists: List<PlaylistImportMutation>
    ): List<PlaylistSummary> = error("Not used by this test")

    override fun rename(id: String, name: String) =
        error("Not used by this test")

    override fun delete(id: String) = error("Not used by this test")

    override fun append(playlistId: String, trackIds: List<String>) =
        error("Not used by this test")

    override fun removeEntry(entryId: String) = error("Not used by this test")

    override fun reorder(playlistId: String, entryIds: List<String>) =
        error("Not used by this test")
}

private class CancellationAfterFavoriteWriteRepository(
    private val delegate: LibraryRepository,
) : LibraryRepository by delegate {
    var cancelMutation: () -> Unit = {
        error("Cancellation callback was not configured")
    }

    override fun setTrackFavorite(trackId: String, favorite: Boolean): Boolean =
        delegate.setTrackFavorite(trackId, favorite).also { accepted ->
            if (accepted) cancelMutation()
        }
}

/**
 * Blocks the favorite repository write until released so a test can admit a
 * destructive operation while the favorite mutation is still in flight, before
 * its revision-guarded publication is assigned.
 */
private class BlockingFavoriteWriteRepository(
    private val delegate: LibraryRepository,
) : LibraryRepository by delegate {
    val favoriteWriteStarted = CompletableDeferred<Unit>()
    val releaseFavoriteWrite = CompletableDeferred<Unit>()

    override fun setTrackFavorite(trackId: String, favorite: Boolean): Boolean {
        favoriteWriteStarted.complete(Unit)
        kotlinx.coroutines.runBlocking { releaseFavoriteWrite.await() }
        return delegate.setTrackFavorite(trackId, favorite)
    }
}

private class BarrierRecordingLibraryRepository : LibraryRepository {
    private var sources = listOf(testSource())
    val removeStarted = CompletableDeferred<Unit>()
    var removeCalls = 0
        private set

    override fun upsertSource(source: LibrarySource) = Unit

    override fun sources(): List<LibrarySource> = sources

    override fun markTrackSeen(
        sourceId: String,
        sourceLocalKey: String,
        scanId: String
    ) = error("Not used by this test")

    override fun upsertTrack(track: LibraryTrack): TrackUpsertResult =
        error("Not used by this test")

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

    override fun insertScanError(
        error: com.eterocell.rhythhaus.library.ScanError
    ) = Unit

    override fun scanErrors(
        scanId: String
    ): List<com.eterocell.rhythhaus.library.ScanError> = emptyList()

    override fun removeMissingTracks(
        sourceId: String,
        requestedScanId: String,
    ): RemoveMissingTracksResult = RemoveMissingTracksResult.Removed(0)

    override fun latestTerminalScanSession(): ScanSession? = null

    override fun latestCompletedScanSession(): ScanSession? = null

    override fun removeSource(sourceId: String) {
        removeCalls++
        removeStarted.complete(Unit)
        sources = sources.filterNot { it.id == sourceId }
    }

    override fun clearAll() = Unit
}

private object EmptyPlatformSourceAccess : PlatformSourceAccess {
    override fun scan(source: LibrarySource): Sequence<PlatformScanEvent> =
        emptySequence()
}

private class RecordingPlaylistBackupDocumentLauncher :
    PlaylistBackupDocumentLauncher {
    override val isAvailable: Boolean = true
    var savedBytes: ByteArray? = null

    override fun save(suggestedFileName: String, bytes: ByteArray) {
        savedBytes = bytes
    }

    override fun open() = Unit
}

private fun testScanSession(status: ScanStatus) =
    ScanSession(
        id = "scan",
        sourceId = "source",
        status = status,
        startedAtEpochMillis = 1L,
    )

private fun testSource() =
    com.eterocell.rhythhaus.library.LibrarySource(
        id = "source",
        platformKind =
            com.eterocell.rhythhaus.library.LibraryPlatformKind.JvmFolder,
        displayName = "Music",
        handle = "/music",
        createdAtEpochMillis = 1L,
    )

private fun testTrack(id: String) =
    LibraryTrack(
        id = id,
        sourceId = "source",
        sourceLocalKey = "$id.mp3",
        audioSource = AudioSource.FilePath("/$id.mp3"),
        displayName = "$id.mp3",
        title = id,
        artist = "Artist",
        album = "Album",
        durationMillis = null,
        sizeBytes = null,
        modifiedAtEpochMillis = null,
        lastSeenScanId = null,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 1L,
    )

private fun LibraryRepository.currentCreatedAtByTrackId(): Map<String, Long> =
    tracks().associate { track -> track.id to track.createdAtEpochMillis }

private fun testScanError() =
    com.eterocell.rhythhaus.library.ScanError(
        id = "error",
        scanId = "scan",
        sourceLocalKey = "missing.mp3",
        displayPath = "/missing.mp3",
        reason = "missing",
        recoverable = true,
        createdAtEpochMillis = 1L,
    )
