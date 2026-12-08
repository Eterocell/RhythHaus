package com.eterocell.rhythhaus

import com.eterocell.rhythhaus.session.PlaybackCheckpoint
import com.eterocell.rhythhaus.session.PlaybackSessionSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private sealed interface CheckpointEnvelope {
    data class Checkpoint(val value: PlaybackCheckpoint) : CheckpointEnvelope

    data class Fence(val reply: CompletableDeferred<Unit>) : CheckpointEnvelope

    /**
     * Signals that a conflated progress sample is pending in
     * [PlaybackCheckpointTransport]. The newest sample is emitted when the
     * collector reaches this marker, so contiguous progress does not occupy one
     * channel slot per sample while fences and structural checkpoints stay
     * strictly ordered around it.
     */
    data object PositionSlot : CheckpointEnvelope
}

/**
 * Single-consumer ordered transport for playback session checkpoints, with
 * latest-position conflation and explicit fence barriers.
 */
internal class PlaybackCheckpointTransport {
    private val channel = Channel<CheckpointEnvelope>(Channel.UNLIMITED)
    private val mutex = Mutex()
    private var collectorActive = false
    private var transportFailure: Throwable? = null
    private val pendingPosition =
        MutableStateFlow<PlaybackCheckpoint.Position?>(null)

    val checkpoints: Flow<PlaybackCheckpoint> = flow {
        mutex.withLock {
            check(!collectorActive)
            transportFailure?.let { throw it }
            collectorActive = true
        }
        try {
            for (envelope in channel) {
                when (envelope) {
                    is CheckpointEnvelope.Checkpoint -> emit(envelope.value)
                    is CheckpointEnvelope.Fence -> envelope.reply.complete(Unit)
                    CheckpointEnvelope.PositionSlot ->
                        drainPendingPosition()?.let { emit(it) }
                }
            }
        } finally {
            val failure =
                CancellationException("Playback checkpoint collector stopped")
            mutex.withLock {
                collectorActive = false
                transportFailure = failure
                channel.close(failure)
                pendingPosition.value = null
                while (true) {
                    val queued = channel.tryReceive().getOrNull() ?: break
                    if (queued is CheckpointEnvelope.Fence) {
                        queued.reply.completeExceptionally(failure)
                    }
                }
            }
        }
    }

    suspend fun awaitFence() {
        val reply = CompletableDeferred<Unit>()
        mutex.withLock {
            transportFailure?.let { throw it }
            check(collectorActive) {
                "Playback checkpoint collector is not active"
            }
            drainPendingPosition()?.let { pending ->
                channel.trySend(CheckpointEnvelope.Checkpoint(pending))
            }
            check(channel.trySend(CheckpointEnvelope.Fence(reply)).isSuccess)
        }
        reply.await()
    }

    fun emitImmediate(
        snapshot: PlaybackSessionSnapshot,
        revision: Long? = null,
    ) {
        drainPendingPosition()?.let { pending ->
            channel.trySend(CheckpointEnvelope.Checkpoint(pending))
        }
        check(
            channel
                .trySend(
                    CheckpointEnvelope.Checkpoint(
                        PlaybackCheckpoint.Immediate(snapshot, revision),
                    ),
                )
                .isSuccess,
        ) {
            "Playback checkpoint transport is closed"
        }
    }

    fun emitPosition(position: PlaybackCheckpoint.Position) {
        while (true) {
            val previous = pendingPosition.value
            if (!pendingPosition.compareAndSet(previous, position)) {
                continue
            }
            if (previous == null) {
                channel.trySend(CheckpointEnvelope.PositionSlot)
            }
            return
        }
    }

    fun close() {
        channel.close()
    }

    private fun drainPendingPosition(): PlaybackCheckpoint.Position? {
        while (true) {
            val previous = pendingPosition.value ?: return null
            if (pendingPosition.compareAndSet(previous, null)) {
                return previous
            }
        }
    }
}
