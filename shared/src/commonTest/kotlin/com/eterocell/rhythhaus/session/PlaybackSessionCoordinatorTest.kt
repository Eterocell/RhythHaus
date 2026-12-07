package com.eterocell.rhythhaus.session

import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.FakePlaybackEngine
import com.eterocell.rhythhaus.LoadedPlayback
import com.eterocell.rhythhaus.PlatformPlaybackEngine
import com.eterocell.rhythhaus.PlayableTrack
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.PlaybackStatus
import com.eterocell.rhythhaus.QueueMutationResult
import com.eterocell.rhythhaus.QueueOccurrence
import com.eterocell.rhythhaus.RepeatMode
import com.eterocell.rhythhaus.ShuffleMode
import com.eterocell.rhythhaus.library.LibraryTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

class PlaybackSessionCoordinatorTest {
    @Test
    fun releaseAbortsRestoreWithoutOverwritingDurableSession() = runBlocking {
        withTimeout(5_000) {
            val initial = snapshot("one", positionMillis = 500L)
            val store = RecordingStore(initial = initial)
            val engine = GatedSessionLoadEngine()
            val controller = PlaybackController(engine)
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            try {
                engine.blockLoad = true
                val restore = async {
                    coordinator.restoreOnce(playableTracks("one"))
                }
                engine.loadEntered.await()
                controller.release()
                engine.allowLoad.complete(Unit)
                restore.await()
                assertEquals(0, store.saveAttempts)
                assertEquals(initial, store.durableSnapshot)
                assertEquals(
                    PlaybackSessionPhase.NotRestored, coordinator.phase.value)
            } finally {
                engine.allowLoad.complete(Unit)
                controller.release()
                scope.cancel()
            }
        }
    }

    @Test
    fun releaseAbortsReconcileWithoutPersistingReplacementOrEnteringFailedSafe() =
        runBlocking {
            withTimeout(5_000) {
                val store =
                    RecordingStore(
                        initial =
                            PlaybackSessionSnapshot(
                                queueIds = listOf("one", "two"),
                                currentTrackId = "one"))
                val engine = GatedSessionLoadEngine()
                val controller = PlaybackController(engine)
                val scope = detachedScope(coroutineContext)
                val coordinator =
                    PlaybackSessionCoordinator(controller, store, scope)
                try {
                    coordinator.restoreOnce(playableTracks("one", "two"))
                    coordinator.flush()
                    val durable = store.durableSnapshot
                    val saveAttempts = store.saveAttempts
                    engine.blockLoad = true
                    val reconcile = async {
                        coordinator.reconcile(libraryTracks("two"))
                    }
                    engine.loadEntered.await()
                    controller.release()
                    engine.allowLoad.complete(Unit)
                    val result = reconcile.await()
                    assertEquals(saveAttempts, store.saveAttempts)
                    assertEquals(durable, store.durableSnapshot)
                    assertEquals(
                        PlaybackSessionReconcileResult.AbortedByRelease, result)
                    assertEquals(
                        PlaybackSessionPhase.Ready, coordinator.phase.value)
                } finally {
                    engine.allowLoad.complete(Unit)
                    controller.release()
                    scope.cancel()
                }
            }
        }

    @Test
    fun reconcileAppliedEstablishesRevisionWatermarkBeforeDelayedMutationCheckpoint() =
        runBlocking {
            val playbackController =
                PlaybackController(
                    engine = FakePlaybackEngine(),
                    shuffleOrderFactory = { ids, _ -> ids },
                )
            val gatedController =
                GatedCheckpointSessionController(playbackController)
            val store = RecordingStore()
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(gatedController, store, scope)
            coordinator.restoreOnce(emptyList())
            val tracks =
                playableTracks(
                    "current-track", "removed-track", "survivor-track")
            playbackController.setOccurrenceQueue(
                listOf(
                    QueueOccurrence("current-a", tracks[0]),
                    QueueOccurrence("removed-a", tracks[1]),
                    QueueOccurrence("survivor-a", tracks[2]),
                ),
                "current-a",
            )
            playbackController.setShuffleMode(ShuffleMode.On)
            coordinator.flush()
            store.saved.clear()
            gatedController.gateCheckpoints()

            assertEquals(
                QueueMutationResult.Applied,
                playbackController.removeUpcoming("removed-a"))
            gatedController.firstCheckpointCaptured.await()

            assertEquals(
                PlaybackSessionReconcileResult.Applied,
                coordinator.reconcile(libraryTracks("current-track")))
            assertEquals(
                listOf(SessionQueueEntry("current-a", "current-track")),
                store.saved.last().queue)

            gatedController.allowFirstCheckpoint.complete(Unit)
            gatedController.firstCheckpointForwarded.await()
            gatedController.newerCheckpointBlocked.await()
            coordinator.flush()

            assertEquals(
                listOf(SessionQueueEntry("current-a", "current-track")),
                store.saved.last().queue)
            scope.cancel()
        }

    @Test
    fun normalizedRestoreEstablishesRevisionWatermarkBeforeOlderCheckpoint() =
        runBlocking {
            val normalized = snapshot("normalized")
            val controller =
                RecordingSessionController(
                    normalizedRestoreSnapshot = normalized,
                    revisionedPublications = true,
                )
            val store = RecordingStore(initial = snapshot("persisted"))
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)

            coordinator.restoreOnce(playableTracks("persisted", "normalized"))
            assertEquals(normalized, store.saved.last())
            coordinator.accept(
                PlaybackCheckpoint.Immediate(snapshot("older"), revision = 0L))
            coordinator.flush()

            assertEquals(normalized, store.saved.last())
            scope.cancel()
        }

    @Test
    fun newerRepeatModeSurvivesDelayedMutationCheckpoint() = runBlocking {
        assertNewerSnapshotSurvivesDelayedMutation(
            applyNewerState = { controller, _, _ ->
                controller.setRepeatMode(RepeatMode.RepeatOne)
            },
            assertDurable = { snapshot ->
                assertEquals(RepeatMode.RepeatOne, snapshot.repeatMode)
            },
        )
    }

    @Test
    fun newerShuffleModeSurvivesDelayedMutationCheckpoint() = runBlocking {
        assertNewerSnapshotSurvivesDelayedMutation(
            applyNewerState = { controller, _, _ ->
                controller.setShuffleMode(ShuffleMode.Off)
            },
            assertDurable = { snapshot ->
                assertEquals(ShuffleMode.Off, snapshot.shuffleMode)
            },
        )
    }

    @Test
    fun newerSeekPositionSurvivesDelayedMutationCheckpoint() = runBlocking {
        assertNewerSnapshotSurvivesDelayedMutation(
            applyNewerState = { controller, _, _ -> controller.seekTo(700L) },
            assertDurable = { snapshot ->
                assertEquals(700L, snapshot.positionMillis)
            },
        )
    }

    @Test
    fun newerPlayingProgressSurvivesDelayedMutationCheckpoint() = runBlocking {
        assertNewerSnapshotSurvivesDelayedMutation(
            prepare = { controller, engine ->
                controller.state.first {
                    it.currentOccurrenceId == "current-a" &&
                        it.status == PlaybackStatus.Paused
                }
                engine.listener?.onPlaybackStatus(
                    engine.activeGenerationForTest(), PlaybackStatus.Playing)
                assertEquals(
                    PlaybackStatus.Playing, controller.state.value.status)
            },
            applyNewerState = { _, engine, _ ->
                engine.listener?.onPlaybackProgress(
                    engine.activeGenerationForTest(), 1_100L, 2_000L)
            },
            assertDurable = { snapshot ->
                assertEquals(1_100L, snapshot.positionMillis)
                assertEquals(
                    setOf("current-a", "upcoming-a-2"),
                    snapshot.queue.map { it.occurrenceId }.toSet(),
                )
            },
        )
    }

    @Test
    fun sixtySecondsOfProgressWritesPositionsWithoutQueueSnapshots() =
        runBlocking {
            val engine = FakePlaybackEngine()
            val controller = PlaybackController(engine)
            val store = RecordingStore()
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            coordinator.restoreOnce(emptyList())
            controller.setOccurrenceQueue(
                listOf(
                    QueueOccurrence(
                        "current-a", playableTracks("track-a").single())),
                "current-a",
            )
            withTimeout(5_000) {
                controller.state.first {
                    it.currentOccurrenceId == "current-a" &&
                        it.status == PlaybackStatus.Paused
                }
            }
            coordinator.flush()
            val structuralSaves = store.saveAttempts
            val generation = engine.activeGenerationForTest()
            engine.listener?.onPlaybackStatus(
                generation, PlaybackStatus.Playing)
            for (second in 1..60) {
                engine.listener?.onPlaybackProgress(
                    generation, second * 1_000L, 120_000L)
            }
            coordinator.flush()

            assertEquals(structuralSaves, store.saveAttempts)
            assertTrue(store.savedPositions.isNotEmpty())
            assertEquals(60_000L, store.savedPositions.last().second)
            assertEquals(60_000L, store.durableSnapshot.positionMillis)
            assertEquals("current-a", store.durableSnapshot.currentOccurrenceId)
            assertEquals(
                listOf("current-a"),
                store.durableSnapshot.queue.map { it.occurrenceId },
            )
            scope.cancel()
        }

    @Test
    fun coalescedStructuralCheckpointAndNewerPositionPersistBoth() =
        runBlocking {
            val controller =
                RecordingSessionController(
                    initialSnapshot = snapshot("struct", positionMillis = 0L))
            val store = RecordingStore()
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            coordinator.restoreOnce(playableTracks("struct"))
            val savesBeforeCheckpoints = store.saveAttempts

            coordinator.accept(
                PlaybackCheckpoint.Immediate(
                    occurrenceSnapshot("struct", 100L), revision = 2L))
            coordinator.accept(
                PlaybackCheckpoint.Position(
                    generation = 1L,
                    currentOccurrenceId = "struct",
                    positionMillis = 900L,
                    revision = 3L,
                ))
            coordinator.flush()

            assertEquals(savesBeforeCheckpoints + 1, store.saveAttempts)
            assertEquals(900L, store.durableSnapshot.positionMillis)
            assertEquals(listOf("struct" to 900L), store.savedPositions)
            assertTrue(
                store.events.indexOf("save:struct") <
                    store.events.indexOf("position:struct:900"))
            scope.cancel()
        }

    @Test
    fun delayedProgressCannotOverwriteReplacedQueueOrNewerPosition() =
        runBlocking {
            val controller =
                RecordingSessionController(
                    initialSnapshot = snapshot("old", positionMillis = 100L))
            val store =
                RecordingStore(initial = snapshot("old", positionMillis = 100L))
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            coordinator.restoreOnce(playableTracks("old", "new"))
            coordinator.accept(
                PlaybackCheckpoint.Immediate(
                    occurrenceSnapshot("new", 500L), revision = 4L))
            coordinator.accept(
                PlaybackCheckpoint.Position(
                    generation = 1L,
                    currentOccurrenceId = "new",
                    positionMillis = 400L,
                    revision = 3L,
                ))
            coordinator.accept(
                PlaybackCheckpoint.Position(
                    generation = 1L,
                    currentOccurrenceId = "old",
                    positionMillis = 900L,
                    revision = 5L,
                ))
            coordinator.flush()

            assertEquals("new", store.durableSnapshot.currentTrackId)
            assertEquals(500L, store.durableSnapshot.positionMillis)
            assertTrue(store.savedPositions.isEmpty())

            // A delayed position can also arrive after the structural save
            // was flushed; both the revision and current guards still apply.
            coordinator.accept(
                PlaybackCheckpoint.Position(
                    generation = 1L,
                    currentOccurrenceId = "new",
                    positionMillis = 300L,
                    revision = 3L,
                ))
            coordinator.accept(
                PlaybackCheckpoint.Position(
                    generation = 1L,
                    currentOccurrenceId = "old",
                    positionMillis = 900L,
                    revision = 5L,
                ))
            coordinator.flush()
            assertEquals(500L, store.durableSnapshot.positionMillis)
            assertTrue(store.savedPositions.isEmpty())
            scope.cancel()
        }

    @Test
    fun seekAndPausePersistFullSnapshotsWithoutPositionLaneWrites() =
        runBlocking {
            val engine = FakePlaybackEngine()
            val controller = PlaybackController(engine)
            val store = RecordingStore()
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            coordinator.restoreOnce(emptyList())
            controller.setOccurrenceQueue(
                listOf(
                    QueueOccurrence(
                        "current-a", playableTracks("track-a").single())),
                "current-a",
            )
            withTimeout(5_000) {
                controller.state.first {
                    it.currentOccurrenceId == "current-a" &&
                        it.status == PlaybackStatus.Paused
                }
            }
            val generation = engine.activeGenerationForTest()
            engine.listener?.onPlaybackStatus(
                generation, PlaybackStatus.Playing)
            engine.listener?.onPlaybackProgress(generation, 1_000L, 120_000L)
            coordinator.flush()
            assertEquals(1, store.savedPositions.size)

            val savesBeforeSeek = store.saveAttempts
            controller.seekTo(7_000L)
            coordinator.flush()
            assertEquals(savesBeforeSeek + 1, store.saveAttempts)
            assertEquals(7_000L, store.saved.last().positionMillis)

            val positionsBeforePause = store.savedPositions.size
            controller.pause()
            coordinator.flush()
            assertEquals(positionsBeforePause, store.savedPositions.size)
            assertEquals(7_000L, store.durableSnapshot.positionMillis)
            assertEquals(7_000L, store.saved.last().positionMillis)
            scope.cancel()
        }

    @Test
    fun queueReplacementAfterBlockedMutationKeepsItsShuffleOrder() =
        runBlocking {
            val mutationCommitted = CompletableDeferred<Unit>()
            val allowMutationShuffle = CompletableDeferred<Unit>()
            val engine = FakePlaybackEngine()
            val controller =
                PlaybackController(
                    engine = engine,
                    shuffleOrderFactory = { ids, currentId ->
                        when {
                            ids == listOf("current-a", "upcoming-a-2") -> {
                                mutationCommitted.complete(Unit)
                                runBlocking { allowMutationShuffle.await() }
                                ids
                            }

                            currentId == "current-b" ->
                                listOf(
                                    "current-b", "upcoming-b-2", "upcoming-b-1")

                            else -> ids
                        }
                    },
                )
            val tracks =
                playableTracks(
                    "current-a-track",
                    "upcoming-a-track",
                    "current-b-track",
                    "upcoming-b-1-track",
                    "upcoming-b-2-track")
            controller.setOccurrenceQueue(
                listOf(
                    QueueOccurrence("current-a", tracks[0]),
                    QueueOccurrence("upcoming-a-1", tracks[1]),
                    QueueOccurrence("upcoming-a-2", tracks[1]),
                ),
                "current-a",
            )
            controller.setShuffleMode(ShuffleMode.On)
            val mutation =
                async(Dispatchers.Default) {
                    controller.removeUpcoming("upcoming-a-1")
                }
            mutationCommitted.await()

            val replacementStarted = CompletableDeferred<Unit>()
            val replacement =
                async(Dispatchers.Default) {
                    replacementStarted.complete(Unit)
                    controller.setOccurrenceQueue(
                        listOf(
                            QueueOccurrence("current-b", tracks[2]),
                            QueueOccurrence("upcoming-b-1", tracks[3]),
                            QueueOccurrence("upcoming-b-2", tracks[4]),
                        ),
                        "current-b",
                    )
                }
            try {
                replacementStarted.await()
            } finally {
                allowMutationShuffle.complete(Unit)
            }
            assertEquals(QueueMutationResult.Applied, mutation.await())
            replacement.await()
            controller.skipToNext()

            assertEquals(
                "upcoming-b-2", controller.state.value.currentOccurrenceId)
        }

    @Test
    fun nullRevisionCannotRegressDurableStateAfterRevisedCheckpoint() =
        runBlocking {
            val controller = RecordingSessionController(blockRestore = true)
            val store = RecordingStore()
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            val restore = async { coordinator.restoreOnce(emptyList()) }
            controller.restoreStarted.await()
            coordinator.accept(
                PlaybackCheckpoint.Immediate(
                    snapshot("revised"), revision = 1L))
            coordinator.accept(
                PlaybackCheckpoint.Immediate(snapshot("legacy-null")))
            controller.allowRestore.complete(Unit)
            restore.await()
            coordinator.flush()

            assertEquals("revised", store.saved.last().currentTrackId)
            scope.cancel()
        }

    @Test
    fun delayedMutationCheckpointCannotRegressNewerReplacementSnapshot() =
        runBlocking {
            val controller =
                PlaybackController(
                    engine = FakePlaybackEngine(),
                    shuffleOrderFactory = { ids, _ -> ids },
                )
            val capturingController =
                CapturingCheckpointSessionController(controller)
            val store = RecordingStore()
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(capturingController, store, scope)
            try {
                coordinator.restoreOnce(emptyList())
                val tracks =
                    playableTracks(
                        "current-track", "upcoming-track", "replacement-track")
                controller.setOccurrenceQueue(
                    listOf(
                        QueueOccurrence("current-a", tracks[0]),
                        QueueOccurrence("upcoming-a-1", tracks[1]),
                        QueueOccurrence("upcoming-a-2", tracks[1]),
                    ),
                    selectedOccurrenceId = "current-a",
                )
                controller.setShuffleMode(ShuffleMode.On)
                withTimeout(5_000) { coordinator.flush() }
                store.saved.clear()

                capturingController.captureNextCheckpoint()
                assertEquals(
                    QueueMutationResult.Applied,
                    controller.removeUpcoming("upcoming-a-1"))
                val delayedCheckpoint =
                    withTimeout(5_000) { capturingController.captured.await() }
                val replacement = QueueOccurrence("replacement-b", tracks[2])
                controller.setOccurrenceQueue(
                    listOf(replacement), selectedOccurrenceId = replacement.id)
                withTimeout(5_000) { coordinator.flush() }
                coordinator.accept(delayedCheckpoint)
                withTimeout(5_000) { coordinator.flush() }

                val replacementSnapshot = controller.sessionSnapshot()
                val obsoleteMutationQueue =
                    listOf(
                        SessionQueueEntry("current-a", "current-track"),
                        SessionQueueEntry("upcoming-a-2", "upcoming-track"),
                    )
                assertEquals(replacementSnapshot, store.saved.last())
                assertFalse(
                    store.saved.any { it.queue == obsoleteMutationQueue })
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun acceptedUpcomingMutationPersistsCompleteOccurrenceSnapshotThroughCoordinator() =
        runBlocking {
            val controller = PlaybackController(FakePlaybackEngine())
            val store = RecordingStore()
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            coordinator.restoreOnce(emptyList())
            val tracks = playableTracks("current", "duplicate")
            controller.setOccurrenceQueue(
                listOf(
                    QueueOccurrence("entry-current", tracks[0]),
                    QueueOccurrence("entry-duplicate-1", tracks[1]),
                    QueueOccurrence("entry-duplicate-2", tracks[1]),
                ),
                selectedOccurrenceId = "entry-current",
            )
            coordinator.flush()
            store.saved.clear()

            assertEquals(
                QueueMutationResult.Applied,
                controller.removeUpcoming("entry-duplicate-1"))
            coordinator.flush()

            assertEquals(1, store.saved.size)
            assertEquals(
                listOf(
                    SessionQueueEntry("entry-current", "current"),
                    SessionQueueEntry("entry-duplicate-2", "duplicate"),
                ),
                store.saved.single().queue,
            )
            assertEquals(
                "entry-current", store.saved.single().currentOccurrenceId)
            scope.cancel()
        }

    @Test
    fun terminalCompletionFlushPersistsExactNonWholeSecondDurationWithoutProgress() =
        runBlocking {
            val engine = FakePlaybackEngine()
            val controller = PlaybackController(engine)
            val store = RecordingStore()
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            coordinator.restoreOnce(emptyList())
            val track =
                playableTracks("terminal")
                    .single()
                    .copy(durationMillis = 1_234L)
            controller.setQueue(listOf(track))
            withTimeout(5_000) {
                while (controller.state.value.status !=
                    PlaybackStatus.Paused) kotlinx.coroutines.yield()
            }
            controller.setRepeatMode(RepeatMode.StopAfterCurrent)
            controller.play()
            withTimeout(5_000) {
                while (controller.state.value.status !=
                    PlaybackStatus.Playing) kotlinx.coroutines.yield()
            }
            coordinator.flush()
            engine.listener?.onPlaybackProgress(
                engine.activeGenerationForTest(), 900L, 1_234L)
            coordinator.flush()
            assertEquals(900L, store.durableSnapshot.positionMillis)

            engine.complete()
            coordinator.flush()

            assertEquals(1_234L, store.saved.last().positionMillis)
            assertEquals(1_234L, store.durableSnapshot.positionMillis)
            assertEquals("terminal", store.saved.last().currentTrackId)
            scope.cancel()
        }

    @Test
    fun flushDuringFirstRestoreWaitsForCollectorReadinessThenCompletes() =
        runBlocking {
            val controller =
                RecordingSessionController(
                    blockRestore = true, failFenceWhenInactive = true)
            val store = RecordingStore()
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            val restore = async { coordinator.restoreOnce(emptyList()) }
            withTimeout(5_000) { controller.restoreStarted.await() }

            val flush =
                async(start = CoroutineStart.UNDISPATCHED) {
                    runCatching { coordinator.flush() }
                }
            assertFalse(flush.isCompleted)
            controller.allowRestore.complete(Unit)

            withTimeout(5_000) {
                restore.await()
                assertTrue(flush.await().isSuccess)
            }
            assertEquals(1, controller.collectionCount)
            scope.cancel()
        }

    @Test
    fun flushDuringThrowingReadWaitsForFailedSafeCollectorThenCompletes() =
        runBlocking {
            val controller =
                RecordingSessionController(failFenceWhenInactive = true)
            val store = RecordingStore(readFailure = BlockingReadFailure())
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            val restore = async { coordinator.restoreOnce(emptyList()) }
            withTimeout(5_000) { store.readStarted.await() }

            val flush =
                async(start = CoroutineStart.UNDISPATCHED) {
                    runCatching { coordinator.flush() }
                }
            assertFalse(flush.isCompleted)
            store.allowReadFailure.complete(Unit)

            withTimeout(5_000) {
                restore.await()
                assertTrue(flush.await().isSuccess)
            }
            assertEquals(
                PlaybackSessionPhase.FailedSafe, coordinator.phase.value)
            assertEquals(1, controller.collectionCount)
            scope.cancel()
        }

    @Test
    fun preRestoreReconcileSaveFailureStillStartsOneCollectorOnRestore() =
        runBlocking {
            val controller =
                RecordingSessionController(failFenceWhenInactive = true)
            val store = RecordingStore(failSaveNumber = 1)
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)

            assertEquals(
                PlaybackSessionReconcileResult.FailedSafeApplied,
                coordinator.reconcile(libraryTracks("pre-restore")),
            )
            assertEquals(
                PlaybackSessionPhase.FailedSafe, coordinator.phase.value)
            coordinator.restoreOnce(playableTracks("pre-restore"))
            coordinator.flush()

            assertEquals(1, controller.collectionCount)
            assertTrue(controller.commandsEnabled)
            assertEquals(1, store.saveAttempts)
            scope.cancel()
        }

    @Test
    fun cancellationWhileFlushWaitsForCollectorReadinessFailsWithoutHanging() =
        runBlocking {
            val controller =
                RecordingSessionController(
                    blockRestore = true, failFenceWhenInactive = true)
            val processJob = SupervisorJob()
            val scope =
                CoroutineScope(coroutineContext.minusKey(Job) + processJob)
            val coordinator =
                PlaybackSessionCoordinator(controller, RecordingStore(), scope)
            val restore = async {
                runCatching { coordinator.restoreOnce(emptyList()) }
            }
            withTimeout(5_000) { controller.restoreStarted.await() }
            val flush =
                async(start = CoroutineStart.UNDISPATCHED) {
                    runCatching { coordinator.flush() }
                }
            assertFalse(flush.isCompleted)

            processJob.cancel()

            withTimeout(5_000) {
                assertTrue(flush.await().isFailure)
                assertTrue(restore.await().isFailure)
            }
        }

    @Test
    fun flushWaitsForCollectorFenceBeforeEnqueueingItsBarrier() = runBlocking {
        val controller =
            RecordingSessionController(blockCheckpointCollection = true)
        val store = RecordingStore()
        val scope = detachedScope(coroutineContext)
        val coordinator = PlaybackSessionCoordinator(controller, store, scope)
        coordinator.restoreOnce(emptyList())

        controller.emit(snapshot("fenced"))
        controller.checkpointOffered.await()
        val flush = async { coordinator.flush() }

        controller.fenceRequested.await()
        assertFalse(flush.isCompleted)
        assertEquals(listOf(PlaybackSessionSnapshot()), store.saved)
        controller.allowCheckpointCollection.complete(Unit)
        flush.await()

        assertEquals(snapshot("fenced"), store.saved.last())
        scope.cancel()
    }

    @Test
    fun controlledCheckpointFenceOrderingIsStableAcrossRepeatedFlushes() =
        runBlocking {
            repeat(25) { index ->
                val controller =
                    RecordingSessionController(blockCheckpointCollection = true)
                val store = RecordingStore()
                val scope = detachedScope(coroutineContext)
                val coordinator =
                    PlaybackSessionCoordinator(controller, store, scope)
                coordinator.restoreOnce(emptyList())

                controller.emit(snapshot("fenced-$index"))
                controller.checkpointOffered.await()
                val flush = async { coordinator.flush() }
                controller.fenceRequested.await()
                assertFalse(flush.isCompleted)
                controller.allowCheckpointCollection.complete(Unit)
                flush.await()
                assertEquals("fenced-$index", store.saved.last().currentTrackId)
                scope.cancel()
            }
        }

    @Test
    fun processCancellationCompletesQueuedAndFutureCallersWithoutOrphanedAwait() =
        runBlocking {
            val controller = RecordingSessionController(blockRestore = true)
            val store = RecordingStore()
            val processJob = SupervisorJob()
            val scope =
                CoroutineScope(coroutineContext.minusKey(Job) + processJob)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            val restore = async {
                runCatching { coordinator.restoreOnce(emptyList()) }
            }
            controller.restoreStarted.await()
            val reconcile = async {
                runCatching { coordinator.reconcile(libraryTracks("queued")) }
            }
            val flush = async { runCatching { coordinator.flush() } }

            processJob.cancel()

            withTimeout(5_000) {
                assertTrue(restore.await().isFailure)
                assertTrue(reconcile.await().isFailure)
                assertTrue(flush.await().isFailure)
                assertFails { coordinator.restoreOnce(emptyList()) }
                assertFails { coordinator.reconcile(emptyList()) }
                assertFails { coordinator.flush() }
            }
            Unit
        }

    @Test
    fun checkpointCollectorFailureTerminatesCoordinatorAndRejectsFutureCommands() =
        runBlocking {
            val controller =
                RecordingSessionController(failCheckpointCollection = true)
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, RecordingStore(), scope)
            coordinator.restoreOnce(emptyList())
            controller.collectionFailed.await()

            withTimeout(5_000) {
                assertEquals(
                    "checkpoint collection failed",
                    runCatching { coordinator.flush() }
                        .exceptionOrNull()
                        ?.message,
                )
                assertEquals(
                    "checkpoint collection failed",
                    runCatching { coordinator.reconcile(emptyList()) }
                        .exceptionOrNull()
                        ?.message,
                )
                assertEquals(
                    "checkpoint collection failed",
                    runCatching { coordinator.restoreOnce(emptyList()) }
                        .exceptionOrNull()
                        ?.message,
                )
            }
            scope.cancel()
        }

    @Test
    fun throwingControllerRestoreAttemptsEmptyFallbackAndCompletesFailedSafeCallers() =
        runBlocking {
            val controller =
                RecordingSessionController(throwFirstRestore = true)
            val store = RecordingStore(initial = snapshot("persisted"))
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)

            withTimeout(5_000) {
                coordinator.restoreOnce(playableTracks("persisted"))
            }

            assertEquals(
                listOf(snapshot("persisted"), PlaybackSessionSnapshot()),
                controller.restoredSnapshots)
            assertEquals(PlaybackSessionSnapshot(), controller.snapshot)
            assertTrue(controller.commandsEnabled)
            assertEquals(
                PlaybackSessionPhase.FailedSafe, coordinator.phase.value)
            assertEquals(0, store.saveAttempts)
            assertEquals(
                PlaybackSessionReconcileResult.FailedSafeApplied,
                withTimeout(5_000) {
                    coordinator.reconcile(libraryTracks("future"))
                },
            )
            withTimeout(5_000) { coordinator.flush() }
            controller.emit(snapshot("ignored"))
            withTimeout(5_000) { coordinator.flush() }
            assertEquals(0, store.saveAttempts)
            scope.cancel()
        }

    @Test
    fun restoreDisablesCommandsBeforeReadAndRestoreThenSavesNormalizedStateBeforeCollecting() =
        runBlocking {
            val events = mutableListOf<String>()
            val persisted = snapshot("persisted", positionMillis = 900L)
            val normalized = snapshot("normalized", positionMillis = 400L)
            val controller =
                RecordingSessionController(
                    events = events,
                    initialSnapshot = normalized,
                    normalizedRestoreSnapshot = normalized,
                )
            val store = RecordingStore(initial = persisted, events = events)
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)

            coordinator.restoreOnce(playableTracks("persisted", "normalized"))

            assertEquals(
                listOf(
                    "commands:false",
                    "read",
                    "restore:persisted",
                    "save:normalized",
                    "collect",
                    "commands:true",
                ),
                events,
            )
            assertEquals(PlaybackSessionPhase.Ready, coordinator.phase.value)
            assertTrue(controller.commandsEnabled)
            scope.cancel()
        }

    @Test
    fun reconcileQueuedDuringRestoreRunsAfterRestoreBeforeCallerCompletes() =
        runBlocking {
            val events = mutableListOf<String>()
            val controller =
                RecordingSessionController(events = events, blockRestore = true)
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(
                    controller, RecordingStore(events = events), scope)
            val restore = async {
                coordinator.restoreOnce(playableTracks("one"))
            }
            controller.restoreStarted.await()

            val reconcile = async {
                coordinator.reconcile(libraryTracks("one"))
            }
            assertFalse(reconcile.isCompleted)
            controller.allowRestore.complete(Unit)

            restore.await()
            assertEquals(
                PlaybackSessionReconcileResult.Applied, reconcile.await())
            assertTrue(
                events.indexOf("restore:empty") <
                    events.indexOf("reconcile:one"))
            assertTrue(
                events.indexOf("commands:true") <
                    events.indexOf("reconcile:one"))
            scope.cancel()
        }

    @Test
    fun adjacentCheckpointsCollapseToNewestCompleteSnapshotOnly() =
        runBlocking {
            val controller = RecordingSessionController(blockRestore = true)
            val store = RecordingStore()
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            val restore = async { coordinator.restoreOnce(emptyList()) }
            controller.restoreStarted.await()

            coordinator.accept(PlaybackCheckpoint.Immediate(snapshot("one")))
            coordinator.accept(PlaybackCheckpoint.Immediate(snapshot("two")))
            coordinator.accept(PlaybackCheckpoint.Immediate(snapshot("three")))
            controller.allowRestore.complete(Unit)
            restore.await()
            coordinator.flush()

            assertEquals(
                listOf(PlaybackSessionSnapshot(), snapshot("three")),
                store.saved)
            scope.cancel()
        }

    @Test
    fun coalescedPositionsKeepNewestAndCrossFlushBarrierWithoutDroppingStructure() =
        runBlocking {
            val controller = RecordingSessionController()
            val store = RecordingStore(blockSaveNumber = 2)
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            coordinator.restoreOnce(emptyList())
            // Establish a durable current occurrence so positions persist.
            coordinator.accept(
                PlaybackCheckpoint.Immediate(
                    occurrenceSnapshot("entry-1", 0L), revision = 1L))
            withTimeout(5_000) { store.blockedSaveStarted.await() }
            coordinator.accept(
                PlaybackCheckpoint.Position(1L, "entry-1", 1_000L, 2L))
            coordinator.accept(
                PlaybackCheckpoint.Position(1L, "entry-1", 2_000L, 3L))
            coordinator.accept(
                PlaybackCheckpoint.Position(1L, "entry-1", 3_000L, 4L))
            store.allowBlockedSave.complete(Unit)
            coordinator.flush()
            store.events.clear()

            // All three positions were admitted while the structural save was
            // blocked.
            assertEquals(listOf("entry-1" to 3_000L), store.savedPositions)

            // A structural Immediate across the barrier is never dropped even
            // though it is surrounded by position samples.
            coordinator.accept(
                PlaybackCheckpoint.Immediate(
                    occurrenceSnapshot("entry-1", 0L), revision = 5L))
            coordinator.flush()
            assertTrue(store.events.contains("save:entry-1"))
            store.events.clear()

            // A second position run after the barrier keeps its own newest and
            // does not replay the pre-barrier samples.
            coordinator.accept(
                PlaybackCheckpoint.Position(1L, "entry-1", 4_000L, 6L))
            coordinator.accept(
                PlaybackCheckpoint.Position(1L, "entry-1", 5_000L, 7L))
            coordinator.flush()
            assertEquals(
                listOf("entry-1" to 3_000L, "entry-1" to 5_000L),
                store.savedPositions)
            scope.cancel()
        }

    @Test
    fun blockedStoreKeepsPositionsOnTheirOwnSideOfFlush() = runBlocking {
        val controller = RecordingSessionController()
        val store = RecordingStore(blockSaveNumber = 2)
        val scope = detachedScope(coroutineContext)
        val coordinator = PlaybackSessionCoordinator(controller, store, scope)
        try {
            coordinator.restoreOnce(emptyList())
            coordinator.accept(
                PlaybackCheckpoint.Immediate(
                    occurrenceSnapshot("entry", 0L), 1L))
            store.blockedSaveStarted.await()
            for (revision in 2L..100L) {
                coordinator.accept(
                    PlaybackCheckpoint.Immediate(
                        occurrenceSnapshot("entry", revision), revision))
            }
            coordinator.accept(
                PlaybackCheckpoint.Position(1L, "entry", 101L, 101L))
            val flush =
                async(start = CoroutineStart.UNDISPATCHED) {
                    coordinator.flush()
                }
            coordinator.accept(
                PlaybackCheckpoint.Position(1L, "entry", 102L, 102L))
            store.allowBlockedSave.complete(Unit)
            flush.await()
            coordinator.flush()
            assertEquals(
                listOf("entry" to 101L, "entry" to 102L), store.savedPositions)
            assertEquals(
                listOf(0L, 0L, 100L), store.saved.map { it.positionMillis })
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun restoreReconcileAndFlushAreStrictCheckpointBarriers() = runBlocking {
        val events = mutableListOf<String>()
        val controller = RecordingSessionController(events = events)
        val store = RecordingStore(events = events, blockSaveNumber = 2)
        val scope = detachedScope(coroutineContext)
        val coordinator = PlaybackSessionCoordinator(controller, store, scope)
        coordinator.restoreOnce(emptyList())
        store.saved.clear()
        events.clear()

        coordinator.accept(
            PlaybackCheckpoint.Immediate(snapshot("before-flush")))
        store.blockedSaveStarted.await()
        val flush = async { coordinator.flush() }
        coordinator.accept(
            PlaybackCheckpoint.Immediate(snapshot("after-flush")))
        assertFalse(flush.isCompleted)
        store.allowBlockedSave.complete(Unit)
        flush.await()
        assertEquals(
            listOf(snapshot("before-flush"), snapshot("after-flush")),
            store.saved)

        controller.snapshot = snapshot("reconciled")
        coordinator.accept(
            PlaybackCheckpoint.Immediate(snapshot("before-reconcile")))
        assertEquals(
            PlaybackSessionReconcileResult.Applied,
            coordinator.reconcile(libraryTracks("reconciled")))
        coordinator.accept(
            PlaybackCheckpoint.Immediate(snapshot("after-reconcile")))
        coordinator.flush()

        assertEquals(
            listOf(
                "before-flush",
                "after-flush",
                "before-reconcile",
                "reconciled",
                "after-reconcile"),
            store.saved.map { it.currentTrackId },
        )
        scope.cancel()
    }

    @Test
    fun flushWaitsForPriorSaveAndCompletesWhenDurable() = runBlocking {
        val controller = RecordingSessionController()
        val store = RecordingStore(blockSaveNumber = 2)
        val scope = detachedScope(coroutineContext)
        val coordinator = PlaybackSessionCoordinator(controller, store, scope)
        coordinator.restoreOnce(emptyList())

        coordinator.accept(PlaybackCheckpoint.Immediate(snapshot("one")))
        store.blockedSaveStarted.await()
        val flush = async { coordinator.flush() }
        assertFalse(flush.isCompleted)
        store.allowBlockedSave.complete(Unit)

        flush.await()
        assertEquals(snapshot("one"), store.saved.last())
        scope.cancel()
    }

    @Test
    fun saveFailureCompletesFlushAndFutureReconcileAndRestoreSafely() =
        runBlocking {
            val controller = RecordingSessionController()
            val store = RecordingStore(failSaveNumber = 2)
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            coordinator.restoreOnce(emptyList())

            coordinator.accept(PlaybackCheckpoint.Immediate(snapshot("fails")))
            coordinator.flush()

            assertEquals(
                PlaybackSessionPhase.FailedSafe, coordinator.phase.value)
            assertEquals(
                PlaybackSessionReconcileResult.FailedSafeApplied,
                coordinator.reconcile(libraryTracks("future")))
            coordinator.restoreOnce(playableTracks("future"))
            coordinator.flush()
            assertEquals(2, store.saveAttempts)
            assertEquals(1, store.readAttempts)
            assertTrue(controller.commandsEnabled)
            scope.cancel()
        }

    @Test
    fun replacementLoadFailureEntersFailedSafeWithoutOverwritingDurableSnapshot() =
        runBlocking {
            val durable = snapshot("missing")
            val controller =
                RecordingSessionController(
                    initialSnapshot = durable,
                    reconcileFailure =
                        IllegalStateException("replacement load failed"),
                )
            val store = RecordingStore(initial = durable)
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            coordinator.restoreOnce(playableTracks("missing", "survivor"))
            val savesBeforeFailure = store.saveAttempts
            val contentBeforeFailure = store.saved.toList()

            assertEquals(
                PlaybackSessionReconcileResult.FailedSafeApplied,
                coordinator.reconcile(libraryTracks("survivor")),
            )
            coordinator.flush()
            assertEquals(
                PlaybackSessionReconcileResult.FailedSafeApplied,
                coordinator.reconcile(libraryTracks("future")))
            coordinator.flush()

            assertEquals(
                PlaybackSessionPhase.FailedSafe, coordinator.phase.value)
            assertEquals(savesBeforeFailure, store.saveAttempts)
            assertEquals(contentBeforeFailure, store.saved)
            scope.cancel()
        }

    @Test
    fun throwingReadAppliesEmptyPausedBoundaryReenablesCommandsAndCompletesRestore() =
        runBlocking {
            val controller =
                RecordingSessionController(initialSnapshot = snapshot("old"))
            val store =
                RecordingStore(
                    readFailure = IllegalStateException("read failed"))
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)

            coordinator.restoreOnce(playableTracks("old"))

            assertEquals(
                listOf(PlaybackSessionSnapshot()), controller.restoredSnapshots)
            assertEquals(PlaybackSessionSnapshot(), controller.snapshot)
            assertTrue(controller.commandsEnabled)
            assertEquals(
                PlaybackSessionPhase.FailedSafe, coordinator.phase.value)
            assertEquals(0, store.saveAttempts)
            scope.cancel()
        }

    @Test
    fun restoreLoadFailureSavesControllerNormalizedEmptyPausedState() =
        runBlocking {
            val controller =
                RecordingSessionController(
                    initialSnapshot = snapshot("old"),
                    normalizeRestoreToEmpty = true,
                )
            val store = RecordingStore(initial = snapshot("old"))
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)

            coordinator.restoreOnce(playableTracks("old"))

            assertEquals(listOf(PlaybackSessionSnapshot()), store.saved)
            assertEquals(PlaybackSessionPhase.Ready, coordinator.phase.value)
            assertTrue(controller.commandsEnabled)
            scope.cancel()
        }

    @Test
    fun failedSafeIsProcessLifetimeAndFutureCheckpointsNeverPersist() =
        runBlocking {
            val controller = RecordingSessionController()
            val store = RecordingStore(failSaveNumber = 2)
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)
            coordinator.restoreOnce(emptyList())
            coordinator.accept(
                PlaybackCheckpoint.Immediate(snapshot("failure")))
            coordinator.flush()

            repeat(3) { index ->
                coordinator.accept(
                    PlaybackCheckpoint.Immediate(snapshot("ignored-$index")))
                coordinator.flush()
                assertEquals(
                    PlaybackSessionReconcileResult.FailedSafeApplied,
                    coordinator.reconcile(libraryTracks("memory-$index")),
                )
            }

            assertEquals(
                PlaybackSessionPhase.FailedSafe, coordinator.phase.value)
            assertEquals(2, store.saveAttempts)
            assertEquals("memory-2", controller.snapshot.currentTrackId)
            scope.cancel()
        }

    @Test
    fun repeatedRestoreDoesNotCreateDuplicateCheckpointCollectors() =
        runBlocking {
            val controller = RecordingSessionController()
            val store = RecordingStore()
            val scope = detachedScope(coroutineContext)
            val coordinator =
                PlaybackSessionCoordinator(controller, store, scope)

            coordinator.restoreOnce(emptyList())
            coordinator.restoreOnce(emptyList())
            controller.emit(snapshot("one"))
            coordinator.flush()

            assertEquals(1, controller.collectionCount)
            assertEquals(1, store.saved.count { it.currentTrackId == "one" })
            scope.cancel()
        }

    private suspend fun assertNewerSnapshotSurvivesDelayedMutation(
        prepare: suspend (PlaybackController, FakePlaybackEngine) -> Unit =
            { _, _ ->
            },
        applyNewerState:
            (
                PlaybackController,
                FakePlaybackEngine,
                PlaybackSessionCoordinator) -> Unit,
        assertDurable: (PlaybackSessionSnapshot) -> Unit,
    ) {
        val engine = FakePlaybackEngine()
        val controller =
            PlaybackController(
                engine = engine,
                shuffleOrderFactory = { ids, _ -> ids },
            )
        val capturingController =
            CapturingCheckpointSessionController(controller)
        val store = RecordingStore()
        val scope = detachedScope(kotlin.coroutines.coroutineContext)
        val coordinator =
            PlaybackSessionCoordinator(capturingController, store, scope)
        try {
            withTimeout(5_000) {
                coordinator.restoreOnce(emptyList())
                val tracks = playableTracks("current-track", "upcoming-track")
                controller.setOccurrenceQueue(
                    listOf(
                        QueueOccurrence("current-a", tracks[0]),
                        QueueOccurrence("upcoming-a-1", tracks[1]),
                        QueueOccurrence("upcoming-a-2", tracks[1]),
                    ),
                    "current-a",
                )
                controller.setShuffleMode(ShuffleMode.On)
                prepare(controller, engine)
                coordinator.flush()
                store.saved.clear()

                capturingController.captureNextCheckpoint()
                assertEquals(
                    QueueMutationResult.Applied,
                    controller.removeUpcoming("upcoming-a-1"))
                val delayedCheckpoint = capturingController.captured.await()
                applyNewerState(controller, engine, coordinator)
                coordinator.flush()
                coordinator.accept(delayedCheckpoint)
                coordinator.flush()

                assertDurable(store.durableSnapshot)
            }
        } finally {
            scope.cancel()
        }
    }
}

private class GatedSessionLoadEngine(
    private val delegate: FakePlaybackEngine = FakePlaybackEngine(),
) : PlatformPlaybackEngine by delegate {
    var blockLoad = false
    val loadEntered = CompletableDeferred<Unit>()
    val allowLoad = CompletableDeferred<Unit>()

    override suspend fun loadPaused(
        track: PlayableTrack,
        generation: Long
    ): LoadedPlayback {
        if (!blockLoad) return delegate.loadPaused(track, generation)
        loadEntered.complete(Unit)
        allowLoad.await()
        return LoadedPlayback(generation, track.durationMillis)
    }
}

private class CapturingCheckpointSessionController(
    private val delegate: PlaybackSessionController,
) : PlaybackSessionController by delegate {
    private var captureNext = false
    val captured = CompletableDeferred<PlaybackCheckpoint>()

    override val checkpoints: Flow<PlaybackCheckpoint> = flow {
        delegate.checkpoints.collect { checkpoint ->
            if (captureNext) {
                captureNext = false
                captured.complete(checkpoint)
            } else {
                emit(checkpoint)
            }
        }
    }

    fun captureNextCheckpoint() {
        captureNext = true
    }
}

private class GatedCheckpointSessionController(
    private val delegate: PlaybackSessionController,
) : PlaybackSessionController {
    private var gated = false
    val firstCheckpointCaptured = CompletableDeferred<Unit>()
    val allowFirstCheckpoint = CompletableDeferred<Unit>()
    val firstCheckpointForwarded = CompletableDeferred<Unit>()
    val newerCheckpointBlocked = CompletableDeferred<Unit>()
    private val neverForwardNewerCheckpoint = CompletableDeferred<Unit>()

    override val checkpoints: Flow<PlaybackCheckpoint> = flow {
        delegate.checkpoints.collect { checkpoint ->
            if (!gated) {
                emit(checkpoint)
            } else if (!firstCheckpointCaptured.isCompleted) {
                firstCheckpointCaptured.complete(Unit)
                allowFirstCheckpoint.await()
                emit(checkpoint)
                firstCheckpointForwarded.complete(Unit)
            } else {
                newerCheckpointBlocked.complete(Unit)
                neverForwardNewerCheckpoint.await()
            }
        }
    }

    fun gateCheckpoints() {
        gated = true
    }

    override fun sessionSnapshot(): PlaybackSessionSnapshot =
        delegate.sessionSnapshot()

    override suspend fun restoreSession(
        snapshot: PlaybackSessionSnapshot,
        tracks: List<PlayableTrack>,
    ): RevisionedPlaybackSessionSnapshot =
        delegate.restoreSession(snapshot, tracks)

    override suspend fun reconcileSession(
        tracks: List<PlayableTrack>
    ): RevisionedPlaybackSessionSnapshot = delegate.reconcileSession(tracks)

    override suspend fun awaitCheckpointFence() {
        if (!gated) delegate.awaitCheckpointFence()
    }

    override fun setCommandsEnabled(enabled: Boolean) =
        delegate.setCommandsEnabled(enabled)
}

private class RecordingSessionController(
    private val events: MutableList<String> = mutableListOf(),
    initialSnapshot: PlaybackSessionSnapshot = PlaybackSessionSnapshot(),
    private val blockRestore: Boolean = false,
    private val normalizeRestoreToEmpty: Boolean = false,
    private val normalizedRestoreSnapshot: PlaybackSessionSnapshot? = null,
    private val blockCheckpointCollection: Boolean = false,
    private val failCheckpointCollection: Boolean = false,
    private val throwFirstRestore: Boolean = false,
    private val failFenceWhenInactive: Boolean = false,
    private val reconcileFailure: Throwable? = null,
    private val revisionedPublications: Boolean = false,
) : PlaybackSessionController {
    private val checkpointChannel =
        Channel<PlaybackCheckpoint>(Channel.UNLIMITED)
    var collectionCount: Int = 0
        private set

    override val checkpoints: Flow<PlaybackCheckpoint> = flow {
        collectionCount++
        events += "collect"
        if (failCheckpointCollection) {
            collectionFailed.complete(Unit)
            error("checkpoint collection failed")
        }
        checkpointChannel.receiveAsFlow().collect {
            checkpointOffered.complete(Unit)
            if (blockCheckpointCollection) allowCheckpointCollection.await()
            emit(it)
            checkpointForwarded.complete(Unit)
        }
    }
    var snapshot: PlaybackSessionSnapshot = initialSnapshot
    var commandsEnabled: Boolean = true
        private set

    val restoreStarted = CompletableDeferred<Unit>()
    val allowRestore = CompletableDeferred<Unit>()
    val restoredSnapshots = mutableListOf<PlaybackSessionSnapshot>()
    val checkpointOffered = CompletableDeferred<Unit>()
    val allowCheckpointCollection = CompletableDeferred<Unit>()
    val fenceRequested = CompletableDeferred<Unit>()
    val checkpointForwarded = CompletableDeferred<Unit>()
    val collectionFailed = CompletableDeferred<Unit>()
    private var restoreAttempts = 0
    private var publicationRevision = 1L

    override fun sessionSnapshot(): PlaybackSessionSnapshot {
        events += "snapshot:${snapshot.currentTrackId ?: "empty"}"
        return snapshot
    }

    override suspend fun restoreSession(
        snapshot: PlaybackSessionSnapshot,
        tracks: List<PlayableTrack>,
    ): RevisionedPlaybackSessionSnapshot {
        events += "restore:${snapshot.currentTrackId ?: "empty"}"
        restoreStarted.complete(Unit)
        if (blockRestore) allowRestore.await()
        restoredSnapshots += snapshot
        restoreAttempts++
        if (throwFirstRestore && restoreAttempts == 1)
            throw IllegalStateException("restore failed")
        this.snapshot =
            when {
                normalizeRestoreToEmpty -> PlaybackSessionSnapshot()
                normalizedRestoreSnapshot != null -> normalizedRestoreSnapshot
                else -> snapshot
            }
        return RevisionedPlaybackSessionSnapshot(
            this.snapshot,
            if (revisionedPublications) publicationRevision++ else null,
        )
    }

    override suspend fun reconcileSession(
        tracks: List<PlayableTrack>
    ): RevisionedPlaybackSessionSnapshot {
        val current = tracks.firstOrNull()?.id
        events += "reconcile:${current ?: "empty"}"
        snapshot =
            PlaybackSessionSnapshot(
                queueIds = tracks.map { it.id },
                currentTrackId = current,
            )
        reconcileFailure?.let { throw it }
        return RevisionedPlaybackSessionSnapshot(
            snapshot,
            if (revisionedPublications) publicationRevision++ else null,
        )
    }

    override fun setCommandsEnabled(enabled: Boolean) {
        commandsEnabled = enabled
        events += "commands:$enabled"
    }

    override suspend fun awaitCheckpointFence() {
        if (failFenceWhenInactive && collectionCount == 0)
            error("collector inactive")
        fenceRequested.complete(Unit)
        if (checkpointOffered.isCompleted) checkpointForwarded.await()
    }

    fun emit(snapshot: PlaybackSessionSnapshot) {
        check(
            checkpointChannel
                .trySend(PlaybackCheckpoint.Immediate(snapshot))
                .isSuccess)
    }
}

private class RecordingStore(
    private val initial: PlaybackSessionSnapshot = PlaybackSessionSnapshot(),
    val events: MutableList<String> = mutableListOf(),
    private val readFailure: Throwable? = null,
    private val failSaveNumber: Int? = null,
    private val blockSaveNumber: Int? = null,
) : PlaybackSessionStore {
    val saved = mutableListOf<PlaybackSessionSnapshot>()
    val savedPositions = mutableListOf<Pair<String, Long>>()
    var durableSnapshot: PlaybackSessionSnapshot = initial
        private set

    var readAttempts: Int = 0
        private set

    var saveAttempts: Int = 0
        private set

    val blockedSaveStarted = CompletableDeferred<Unit>()
    val allowBlockedSave = CompletableDeferred<Unit>()
    val readStarted = CompletableDeferred<Unit>()
    val allowReadFailure = CompletableDeferred<Unit>()

    override suspend fun read(): PlaybackSessionSnapshot {
        readAttempts++
        events += "read"
        readFailure?.let {
            if (it is BlockingReadFailure) {
                readStarted.complete(Unit)
                allowReadFailure.await()
            }
            throw it
        }
        return initial
    }

    override suspend fun save(snapshot: PlaybackSessionSnapshot) {
        saveAttempts++
        events += "save:${snapshot.currentTrackId ?: "empty"}"
        if (blockSaveNumber == saveAttempts) {
            blockedSaveStarted.complete(Unit)
            allowBlockedSave.await()
        }
        if (failSaveNumber == saveAttempts)
            throw IllegalStateException("save failed")
        saved += snapshot
        durableSnapshot = snapshot
    }

    override suspend fun savePosition(
        currentOccurrenceId: String,
        positionMillis: Long,
    ) {
        val sanitized = positionMillis.coerceAtLeast(0L)
        events += "position:$currentOccurrenceId:$sanitized"
        savedPositions += currentOccurrenceId to sanitized
        if (durableSnapshot.currentOccurrenceId == currentOccurrenceId) {
            durableSnapshot = durableSnapshot.copy(positionMillis = sanitized)
        }
    }
}

private class BlockingReadFailure : IllegalStateException("read failed")

private fun occurrenceSnapshot(id: String, position: Long) =
    PlaybackSessionSnapshot(
        queue = listOf(SessionQueueEntry(id, id)),
        currentOccurrenceId = id,
        positionMillis = position,
    )

private fun snapshot(id: String, positionMillis: Long = 0L) =
    PlaybackSessionSnapshot(
        queueIds = listOf(id),
        currentTrackId = id,
        positionMillis = positionMillis,
    )

private fun playableTracks(vararg ids: String): List<PlayableTrack> =
    ids.map { id ->
        PlayableTrack(
            id = id,
            title = id,
            artist = "Artist",
            album = "Album",
            durationMillis = 1_000L,
            source = AudioSource.FilePath("/$id.mp3"),
        )
    }

private fun libraryTracks(vararg ids: String): List<LibraryTrack> =
    ids.map { id ->
        LibraryTrack(
            id = id,
            sourceId = "source",
            sourceLocalKey = "$id.mp3",
            audioSource = AudioSource.FilePath("/$id.mp3"),
            displayName = "$id.mp3",
            title = id,
            artist = "Artist",
            album = "Album",
            durationMillis = 1_000L,
            sizeBytes = null,
            modifiedAtEpochMillis = null,
            lastSeenScanId = null,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L,
        )
    }

private fun detachedScope(
    context: kotlin.coroutines.CoroutineContext
): CoroutineScope = CoroutineScope(context.minusKey(Job) + SupervisorJob())
