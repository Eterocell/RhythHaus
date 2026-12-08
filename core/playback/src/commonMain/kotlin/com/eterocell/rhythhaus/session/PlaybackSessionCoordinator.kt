package com.eterocell.rhythhaus.session

import com.eterocell.rhythhaus.PlayableTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Lifecycle phase of playback session restoration and persistence. */
public enum class PlaybackSessionPhase {
    /** Session restore has not started yet. */
    NotRestored,
    /** Session restore is currently running. */
    Restoring,
    /** Session restore succeeded and checkpoints are being persisted. */
    Ready,
    /** Persistence failed; playback remains active without writing. */
    FailedSafe,
}

/**
 * Outcome of reconciling the active playback session against library tracks.
 */
public enum class PlaybackSessionReconcileResult {
    /** Reconciled session was applied and persisted. */
    Applied,
    /**
     * Reconciled session was applied while persistence is in fail-safe mode.
     */
    FailedSafeApplied,
    /** Reconciliation aborted because the playback controller was released. */
    AbortedByRelease,
}

/**
 * Serializes playback session restoration, library reconciliation, and ordered
 * checkpoint persistence on a single actor loop.
 */
public class PlaybackSessionCoordinator(
    private val controller: PlaybackSessionController,
    private val store: PlaybackSessionStore,
    private val processScope: CoroutineScope,
) {
    private val commands = Channel<Command>(Channel.UNLIMITED)
    // A checkpoint run retains at most its newest Immediate and Position.
    // Barriers seal the run under the same lock as accept(), preserving FIFO
    // order while bounding checkpoint payloads during slow persistence.
    private val checkpointAdmissionMutex = Mutex()
    private var openCheckpointRun: PendingCheckpointRun? = null
    private val _phase = MutableStateFlow(PlaybackSessionPhase.NotRestored)
    /** Current restoration/persistence lifecycle phase. */
    public val phase: StateFlow<PlaybackSessionPhase> = _phase.asStateFlow()
    private var durableSnapshot = PlaybackSessionSnapshot()
    private var checkpointCollectionStarted = false
    private var checkpointCollectorJob: Job? = null
    private val checkpointCollectorReady = CompletableDeferred<Unit>()
    private var highestPersistedSnapshotRevision: Long? = null
    private var highestPersistedPositionRevision: Long? = null
    private val actorJob: Job

    init {
        actorJob =
            processScope.launch(start = CoroutineStart.UNDISPATCHED) {
                runActor()
            }
    }

    /** Restores the persisted session once against [tracks]. */
    public suspend fun restoreOnce(tracks: List<PlayableTrack>) {
        val reply = CompletableDeferred<Unit>()
        enqueueBarrier(Command.Restore(tracks, reply))
        reply.await()
    }

    /** Reconciles the active session against the authoritative [tracks]. */
    public suspend fun reconcile(
        tracks: List<PlayableTrack>
    ): PlaybackSessionReconcileResult {
        val reply = CompletableDeferred<PlaybackSessionReconcileResult>()
        enqueueBarrier(Command.Reconcile(tracks, reply))
        return reply.await()
    }

    /** Enqueues a playback [checkpoint] for ordered persistence. */
    public suspend fun accept(checkpoint: PlaybackCheckpoint) {
        checkpointAdmissionMutex.withLock {
            val current = openCheckpointRun
            val run =
                if (current == null) {
                    val created = PendingCheckpointRun()
                    if (commands
                        .trySend(Command.CheckpointRun(created))
                        .isFailure) {
                        return@withLock
                    }
                    openCheckpointRun = created
                    created
                } else {
                    current
                }
            when (checkpoint) {
                is PlaybackCheckpoint.Immediate ->
                    run.immediate = newerImmediate(run.immediate, checkpoint)

                is PlaybackCheckpoint.Position ->
                    run.position = newerPosition(run.position, checkpoint)
            }
        }
    }

    /** Waits until all previously enqueued commands have settled. */
    public suspend fun flush() {
        checkpointCollectorReady.await()
        controller.awaitCheckpointFence()
        val reply = CompletableDeferred<Unit>()
        enqueueBarrier(Command.Flush(reply))
        reply.await()
    }

    private suspend fun enqueueBarrier(command: Command) {
        checkpointAdmissionMutex.withLock {
            openCheckpointRun = null
            val result = commands.trySend(command)
            if (result.isFailure) {
                throw result.exceptionOrNull()
                    ?: CancellationException(
                        "Playback session coordinator is not running")
            }
        }
    }

    private suspend fun runActor() {
        var pending: Command? = null
        var active: Command? = null
        var terminal: Throwable? = null
        try {
            while (true) {
                val command =
                    pending ?: commands.receiveCatching().getOrNull() ?: return
                active = command
                pending = null
                if (command.isCheckpointCommand()) {
                    var newestImmediate: PlaybackCheckpoint.Immediate? = null
                    var newestPosition: PlaybackCheckpoint.Position? = null
                    fun offer(checkpoint: PlaybackCheckpoint) {
                        when (checkpoint) {
                            is PlaybackCheckpoint.Immediate ->
                                newestImmediate =
                                    newerImmediate(newestImmediate, checkpoint)

                            is PlaybackCheckpoint.Position ->
                                newestPosition =
                                    newerPosition(newestPosition, checkpoint)
                        }
                    }
                    suspend fun offerCommand(candidate: Command) {
                        when (candidate) {
                            is Command.CheckpointRun -> {
                                val run = takeCheckpointRun(candidate.run)
                                run.immediate?.let(::offer)
                                run.position?.let(::offer)
                            }
                            else -> Unit
                        }
                    }
                    offerCommand(command)
                    while (true) {
                        val next = commands.tryReceive().getOrNull() ?: break
                        if (next.isCheckpointCommand()) {
                            offerCommand(next)
                        } else {
                            pending = next
                            break
                        }
                    }
                    // The structural lane is written first so a queue change
                    // that was captured before a newer position can never be
                    // dropped by coalescing the two together.
                    val immediate = newestImmediate
                    val immediateSaved =
                        immediate?.let {
                            persistSnapshot(
                                it.snapshot,
                                it.revision,
                                force = false,
                            )
                        } ?: false
                    val position = newestPosition
                    if (position != null) {
                        val immediateRevision = immediate?.revision
                        val coveredByImmediate =
                            immediateSaved &&
                                immediateRevision != null &&
                                immediateRevision >= position.revision
                        if (!coveredByImmediate) persistPosition(position)
                    }
                } else {
                    processBarrier(command)
                }
                active = null
            }
        } catch (cancelled: CancellationException) {
            terminal = cancelled
            throw cancelled
        } catch (throwable: Throwable) {
            terminal = throwable
            throw throwable
        } finally {
            withContext(NonCancellable) {
                terminate(
                    terminal
                        ?: CancellationException(
                            "Playback session coordinator stopped"),
                    active,
                    pending,
                )
            }
        }
    }

    private fun newerImmediate(
        first: PlaybackCheckpoint.Immediate?,
        second: PlaybackCheckpoint.Immediate,
    ): PlaybackCheckpoint.Immediate {
        if (first == null) return second
        val firstRevision = first.revision
        val secondRevision = second.revision
        return when {
            firstRevision == null && secondRevision == null -> second
            firstRevision == null -> second
            secondRevision == null -> first
            firstRevision > secondRevision -> first
            else -> second
        }
    }

    private fun newerPosition(
        first: PlaybackCheckpoint.Position?,
        second: PlaybackCheckpoint.Position,
    ): PlaybackCheckpoint.Position =
        if (first == null || second.revision >= first.revision) second
        else first

    /** Whether [this] command belongs to the coalescable checkpoint lane. */
    private fun Command.isCheckpointCommand(): Boolean =
        this is Command.CheckpointRun

    /** Seals a run when the actor reaches its marker. */
    private suspend fun takeCheckpointRun(
        run: PendingCheckpointRun
    ): CheckpointRunSnapshot = checkpointAdmissionMutex.withLock {
        if (openCheckpointRun === run) openCheckpointRun = null
        CheckpointRunSnapshot(run.immediate, run.position)
    }

    private class PendingCheckpointRun {
        var immediate: PlaybackCheckpoint.Immediate? = null
        var position: PlaybackCheckpoint.Position? = null
    }

    private data class CheckpointRunSnapshot(
        val immediate: PlaybackCheckpoint.Immediate?,
        val position: PlaybackCheckpoint.Position?,
    )

    private suspend fun processBarrier(command: Command) {
        when (command) {
            is Command.Restore -> restore(command)
            is Command.Reconcile -> reconcile(command)
            is Command.Flush -> command.reply.complete(Unit)
            is Command.CheckpointRun ->
                error("Checkpoint runs are handled before barriers")
        }
    }

    private suspend fun restore(command: Command.Restore) {
        if (_phase.value != PlaybackSessionPhase.FailedSafe)
            _phase.value = PlaybackSessionPhase.Restoring
        controller.setCommandsEnabled(false)
        var cancelled = false
        try {
            if (_phase.value == PlaybackSessionPhase.FailedSafe) return
            val persisted =
                try {
                    store.read()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Throwable) {
                    enterFailedSafe()
                    applyEmptyPaused(command.tracks)
                    return
                }
            val normalized =
                controller.restoreSession(persisted, command.tracks)
            persistRevisioned(normalized)
        } catch (_: PlaybackSessionReleasedException) {
            cancelled = true
        } catch (cancellation: CancellationException) {
            cancelled = true
            command.reply.completeExceptionally(cancellation)
            throw cancellation
        } catch (_: Throwable) {
            enterFailedSafe()
            applyEmptyPaused(command.tracks)
        } finally {
            // A cancelled restore leaves a half-applied snapshot: do not
            // report the session as ready, re-enable commands, or start the
            // checkpoint collector on it.
            if (cancelled) {
                if (_phase.value == PlaybackSessionPhase.Restoring)
                    _phase.value = PlaybackSessionPhase.NotRestored
                if (!command.reply.isCompleted) command.reply.complete(Unit)
            } else {
                startCheckpointCollection()
                controller.setCommandsEnabled(true)
                if (_phase.value != PlaybackSessionPhase.FailedSafe)
                    _phase.value = PlaybackSessionPhase.Ready
                if (!command.reply.isCompleted) command.reply.complete(Unit)
            }
        }
    }

    private suspend fun reconcile(command: Command.Reconcile) {
        try {
            val reconciled = controller.reconcileSession(command.tracks)
            val result =
                if (_phase.value == PlaybackSessionPhase.FailedSafe) {
                    PlaybackSessionReconcileResult.FailedSafeApplied
                } else if (persistRevisioned(reconciled)) {
                    PlaybackSessionReconcileResult.Applied
                } else {
                    PlaybackSessionReconcileResult.FailedSafeApplied
                }
            command.reply.complete(result)
        } catch (_: PlaybackSessionReleasedException) {
            command.reply.complete(
                PlaybackSessionReconcileResult.AbortedByRelease)
        } catch (cancelled: CancellationException) {
            command.reply.completeExceptionally(cancelled)
            throw cancelled
        } catch (_: Throwable) {
            enterFailedSafe()
            command.reply.complete(
                PlaybackSessionReconcileResult.FailedSafeApplied)
        }
    }

    private fun startCheckpointCollection() {
        if (checkpointCollectionStarted) return
        checkpointCollectionStarted = true
        checkpointCollectorJob =
            processScope.launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    controller.checkpoints.collect(::accept)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (throwable: Throwable) {
                    commands.close(throwable)
                    checkpointCollectorReady.completeExceptionally(throwable)
                    actorJob.cancel(
                        cancellation(
                            "Playback checkpoint collector failed", throwable))
                }
            }
        val collector = checkpointCollectorJob
        if (collector?.isActive == true) {
            checkpointCollectorReady.complete(Unit)
        } else if (!checkpointCollectorReady.isCompleted) {
            checkpointCollectorReady.completeExceptionally(
                CancellationException(
                    "Playback checkpoint collector did not start"),
            )
        }
    }

    private suspend fun persist(snapshot: PlaybackSessionSnapshot): Boolean {
        if (_phase.value == PlaybackSessionPhase.FailedSafe) return false
        return try {
            store.save(snapshot)
            durableSnapshot = snapshot
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            enterFailedSafe()
            false
        }
    }

    /**
     * Persists a complete snapshot and its queue.
     *
     * Checkpoints may be superseded by a newer full snapshot, while restore and
     * reconcile publications are authoritative and always persist. A position
     * that was already written for the same current occurrence is re-applied
     * after a delayed older snapshot so coalescing can preserve both the newest
     * structure and the newest position.
     */
    private suspend fun persistSnapshot(
        snapshot: PlaybackSessionSnapshot,
        revision: Long?,
        force: Boolean,
    ): Boolean {
        if (_phase.value == PlaybackSessionPhase.FailedSafe) return false
        val snapshotWatermark = highestPersistedSnapshotRevision
        if (!force) {
            if (revision == null) {
                if (snapshotWatermark != null) return false
            } else if (snapshotWatermark != null &&
                revision < snapshotWatermark) {
                return false
            }
        }
        val previousDurable = durableSnapshot
        val preservedOccurrenceId =
            previousDurable.currentOccurrenceId?.takeIf {
                it == snapshot.currentOccurrenceId
            }
        val positionWatermark = highestPersistedPositionRevision
        val preservesNewerPosition =
            positionWatermark != null &&
                (revision == null || positionWatermark > revision) &&
                preservedOccurrenceId != null
        val effectiveSnapshot =
            if (preservesNewerPosition) {
                snapshot.copy(positionMillis = previousDurable.positionMillis)
            } else snapshot
        if (!persist(effectiveSnapshot)) return false
        if (revision != null) {
            highestPersistedSnapshotRevision =
                maxOf(snapshotWatermark ?: revision, revision)
            if (!preservesNewerPosition) {
                highestPersistedPositionRevision =
                    maxOf(positionWatermark ?: revision, revision)
            }
        }
        return true
    }

    private suspend fun persistRevisioned(
        publication: RevisionedPlaybackSessionSnapshot
    ): Boolean =
        persistSnapshot(
            publication.snapshot, publication.revision, force = true)

    /**
     * Applies a position-only checkpoint without touching the queue.
     *
     * The revision guard rejects delayed progress that a newer full snapshot
     * already covers, and the durable current identity guard rejects progress
     * emitted for an occurrence that a structural save has replaced.
     */
    private suspend fun persistPosition(
        checkpoint: PlaybackCheckpoint.Position
    ): Boolean {
        if (_phase.value == PlaybackSessionPhase.FailedSafe) return false
        val watermark = highestPersistedPositionRevision
        if (watermark != null && checkpoint.revision <= watermark) return false
        if (durableSnapshot.currentOccurrenceId !=
            checkpoint.currentOccurrenceId) {
            return false
        }
        if (!writePosition(
            checkpoint.currentOccurrenceId,
            checkpoint.positionMillis,
        )) {
            return false
        }
        highestPersistedPositionRevision =
            maxOf(watermark ?: checkpoint.revision, checkpoint.revision)
        return true
    }

    /** Writes a position for an already validated current occurrence. */
    private suspend fun writePosition(
        currentOccurrenceId: String,
        positionMillis: Long,
    ): Boolean {
        val sanitizedPositionMillis = positionMillis.coerceAtLeast(0L)
        return try {
            store.savePosition(currentOccurrenceId, sanitizedPositionMillis)
            durableSnapshot =
                durableSnapshot.copy(positionMillis = sanitizedPositionMillis)
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            enterFailedSafe()
            false
        }
    }

    private suspend fun applyEmptyPaused(tracks: List<PlayableTrack>) {
        try {
            controller.restoreSession(PlaybackSessionSnapshot(), tracks)
        } catch (_: PlaybackSessionReleasedException) {
            // No fail-safe playback state is needed after terminal release.
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {}
    }

    private fun enterFailedSafe() {
        _phase.value = PlaybackSessionPhase.FailedSafe
    }

    private suspend fun terminate(
        failure: Throwable,
        active: Command?,
        pending: Command?
    ) {
        commands.close(failure)
        checkpointAdmissionMutex.withLock { openCheckpointRun = null }
        checkpointCollectorReady.completeExceptionally(failure)
        checkpointCollectorJob?.cancel(
            cancellation("Playback session coordinator stopped", failure))
        active?.completeExceptionally(failure)
        pending?.completeExceptionally(failure)
        while (true) {
            val queued = commands.tryReceive().getOrNull() ?: break
            queued.completeExceptionally(failure)
        }
    }

    private fun Command.completeExceptionally(failure: Throwable) {
        when (this) {
            is Command.Restore -> reply.completeExceptionally(failure)
            is Command.Reconcile -> reply.completeExceptionally(failure)
            is Command.Flush -> reply.completeExceptionally(failure)
            is Command.CheckpointRun -> Unit
        }
    }

    private sealed interface Command {
        data class CheckpointRun(val run: PendingCheckpointRun) : Command

        data class Restore(
            val tracks: List<PlayableTrack>,
            val reply: CompletableDeferred<Unit>
        ) : Command

        data class Reconcile(
            val tracks: List<PlayableTrack>,
            val reply: CompletableDeferred<PlaybackSessionReconcileResult>,
        ) : Command

        data class Flush(val reply: CompletableDeferred<Unit>) : Command
    }
}

private fun cancellation(
    message: String,
    cause: Throwable
): CancellationException = CancellationException(message, cause)

// Library extraction
