package com.eterocell.rhythhaus

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

internal fun PlaybackController.gaplessPolicyEligibleLocked(
    state: PlaybackState
): Boolean =
    !released &&
        gaplessEnabled &&
        crossfadeEngine != null &&
        crossfadeDuration == CrossfadeDuration.Off &&
        activeSleepTimer?.mode != SleepTimerMode.Timed &&
        timerStopClaim == null &&
        state.status == PlaybackStatus.Playing &&
        state.repeatMode != RepeatMode.RepeatOne &&
        state.repeatMode != RepeatMode.StopAfterCurrent

internal fun PlaybackController.ownsGaplessLocked(
    transition: GaplessTransition
): Boolean {
    if (gaplessTransition !== transition) return false
    val state = _state.value
    if (!gaplessPolicyEligibleLocked(state) ||
        state.engineGeneration != transition.outgoingGeneration ||
        state.currentOccurrenceId != transition.outgoing.id)
        return false
    return nextTrackFrom(
            state,
            wrap = state.repeatMode == RepeatMode.RepeatPlaylist,
            currentId = transition.outgoing.id,
        )
        ?.id == transition.incoming.id
}

internal fun PlaybackController.cancelGaplessLocked() {
    val transition = gaplessTransition ?: return
    gaplessTransition = null
    transition.preparationJob?.cancel()
    launchNonFatalEngineAction {
        val native = nativeGaplessTransition
        if (native === transition) {
            nativeGaplessTransition = null
            if (!transition.promoted) crossfadeEngine?.cancelPreparedIncoming()
        }
    }
}

internal fun PlaybackController.considerGaplessLocked() {
    val state = _state.value
    if (state.status != PlaybackStatus.Playing) return
    if (state.durationMillis == null) return
    val remaining = state.durationMillis - state.positionMillis
    if (remaining > gaplessLeadWindowMillis || remaining <= 0L) return
    if (crossfadeDuration != CrossfadeDuration.Off) return
    val active = gaplessTransition
    if (active != null) {
        if (!ownsGaplessLocked(active)) cancelGaplessLocked()
        return
    }
    if (!gaplessPolicyEligibleLocked(state)) return
    val current = state.currentOccurrence ?: return
    val successor =
        nextTrackFrom(
            state,
            wrap = state.repeatMode == RepeatMode.RepeatPlaylist,
        ) ?: return
    if (successor.id == current.id) return
    val run =
        activePlaybackRunId?.takeIf {
            activePlaybackRunGeneration == state.engineGeneration
        } ?: return
    val transition =
        GaplessTransition(
            current, state.engineGeneration, run, successor, nextGeneration())
    gaplessTransition = transition
    transition.preparationJob =
        scope
            .launch(start = CoroutineStart.LAZY) {
                prepareGapless(transition)
            }
            .also { it.start() }
}

internal suspend fun PlaybackController.prepareGapless(
    transition: GaplessTransition
) {
    val capable = crossfadeEngine ?: return
    try {
        engineMutex.withLock {
            if (!selectionGate.withLock { ownsGaplessLocked(transition) })
                return@withLock
            nativeGaplessTransition = transition
            val loaded =
                capable.prepareIncoming(
                    transition.incoming.track.withLazyArtwork(),
                    transition.incomingGeneration,
                )
            check(loaded.generation == transition.incomingGeneration)
            selectionGate.withLock {
                if (ownsGaplessLocked(transition)) {
                    val duration =
                        loaded.durationMillis
                            ?: transition.incoming.track.durationMillis
                    if (duration == null) cancelGaplessLocked()
                    else {
                        transition.incomingDurationMillis = duration
                        transition.prepared = true
                    }
                }
            }
        }
    } catch (failure: Throwable) {
        if (failure is CancellationException) throw failure
        selectionGate.withLock {
            if (ownsGaplessLocked(transition)) {
                transition.preparationError =
                    (failure as? PlaybackFailureException)?.error
                        ?: PlaybackError(
                            "Playback failed",
                            failure.message ?: failure::class.simpleName)
                transition.prepared = false
            }
        }
    }
}

internal fun PlaybackController.crossfadePolicyEligibleLocked(
    state: PlaybackState
): Boolean =
    !released &&
        crossfadeEngine != null &&
        crossfadeDuration != CrossfadeDuration.Off &&
        activeSleepTimer == null &&
        timerStopClaim == null &&
        state.repeatMode != RepeatMode.RepeatOne &&
        state.repeatMode != RepeatMode.StopAfterCurrent &&
        state.queue.size > 1

internal fun PlaybackController.ownsCrossfadeLocked(
    transition: CrossfadeTransition
): Boolean {
    if (crossfadeTransition !== transition) return false
    val state = _state.value
    if (!crossfadePolicyEligibleLocked(state)) return false
    val expectedGeneration =
        if (transition.promoted) transition.incomingGeneration
        else transition.outgoingGeneration
    val expectedOccurrence =
        if (transition.promoted) transition.incoming.id
        else transition.outgoing.id
    if (!ownsSelection(state, expectedGeneration, expectedOccurrence))
        return false
    val outgoing =
        state.queue.firstOrNull { it.id == transition.outgoing.id }
            ?: return false
    val incoming =
        state.queue.firstOrNull { it.id == transition.incoming.id }
            ?: return false
    if (outgoing.track.source != transition.outgoing.track.source ||
        incoming.track.source != transition.incoming.track.source)
        return false
    return nextTrackFrom(
            state,
            wrap = state.repeatMode == RepeatMode.RepeatPlaylist,
            currentId = transition.outgoing.id,
        )
        ?.id == incoming.id
}

internal fun PlaybackController.cancelCrossfadeLocked(
    settleDeferredCompletion: Boolean = true
) {
    val transition = crossfadeTransition ?: return
    crossfadeTransition = null
    transition.preparationJob?.cancel()
    transition.tickJob?.cancel()
    desiredCrossfadeToken = null
    desiredOutgoingCrossfadeGain = null
    playbackGainVersion++
    // Cleanup is bound to the native transaction slot, not today's engine
    // generation. A queued cleanup can therefore never retire a winner.
    launchNonFatalEngineAction {
        cleanupCrossfadeWhileEngineLocked()
        if (settleDeferredCompletion &&
            !transition.promoted &&
            transition.outgoingCompleted) {
            settlePlaybackCompletion(
                transition.outgoingGeneration,
                transition.outgoingRunId,
                transition.outgoingCompletionTimerToken,
                deferredOutgoingOccurrenceId = transition.outgoing.id,
            )
        }
    }
}

internal fun PlaybackController.cancelCrossfade() {
    selectionGate.withLock {
        // Explicit transport supersedes natural traversal; it must not
        // replay a completion after seek, restart, or manual selection.
        cancelCrossfadeLocked(settleDeferredCompletion = false)
    }
}

internal fun PlaybackController.revalidateCrossfadeLocked() {
    val transition = crossfadeTransition ?: return
    if (!ownsCrossfadeLocked(transition)) cancelCrossfadeLocked()
}

internal fun PlaybackController.considerCrossfadeLocked() {
    revalidateCrossfadeLocked()
    val state = _state.value
    val active = crossfadeTransition
    if (active != null) {
        if (state.status == PlaybackStatus.Playing &&
            (active.prepared || active.promoted)) {
            // Progress can jump straight to the start boundary while the
            // monotonic wakeup is pending (including deterministic tests).
            if (!active.started) {
                active.tickJob?.cancel()
                active.tickJob = null
            }
            startCrossfadeTicksLocked(active)
        } else if (state.status != PlaybackStatus.Playing) {
            active.tickJob?.cancel()
            active.tickJob = null
        }
        return
    }
    if (!crossfadePolicyEligibleLocked(state) ||
        state.status != PlaybackStatus.Playing)
        return
    val current = state.currentOccurrence ?: return
    val duration = state.durationMillis?.takeIf { it > 0L } ?: return
    val remaining = duration - state.positionMillis
    if (remaining < 250L || remaining > crossfadeDuration.millis + 2_000L)
        return
    val successor =
        nextTrackFrom(
            state, wrap = state.repeatMode == RepeatMode.RepeatPlaylist)
            ?: return
    if (successor.id == current.id) return
    val incomingDuration = successor.track.durationMillis ?: return
    if (effectiveCrossfadeWindowMillis(
        crossfadeDuration.millis, duration, incomingDuration, remaining) ==
        null)
        return
    val run =
        activePlaybackRunId?.takeIf {
            activePlaybackRunGeneration == state.engineGeneration
        } ?: return
    val key = CrossfadeAttemptKey(state.engineGeneration, run, successor.id)
    if (lastCrossfadeAttempt == key) return
    lastCrossfadeAttempt = key
    val transition =
        CrossfadeTransition(
            current,
            state.engineGeneration,
            run,
            successor,
            nextGeneration(),
            duration,
            state.positionMillis,
            crossfadeRuntime.nowMillis(),
        )
    crossfadeTransition = transition
    transition.preparationJob =
        scope
            .launch(start = CoroutineStart.LAZY) {
                prepareCrossfade(transition)
            }
            .also { it.start() }
}

internal fun PlaybackController.cleanupCrossfadeWhileEngineLocked() {
    val native = nativeCrossfadeTransition ?: return
    val retained = selectionGate.withLock {
        !released && ownsCrossfadeLocked(native)
    }
    if (retained) return
    nativeCrossfadeTransition = null
    val isReleased = selectionGate.withLock { released }
    if (isReleased) return // release already disposed both native voices.
    if (native.promoted) crossfadeEngine?.finishCrossfade()
    else crossfadeEngine?.cancelPreparedIncoming()
    val generation =
        if (native.promoted) native.incomingGeneration
        else native.outgoingGeneration
    val gain = selectionGate.withLock {
        recomputeDesiredPlaybackGainLocked(generation, force = true)
    }
    gain?.let(::applyPlaybackGainWhileEngineLocked)
}

internal suspend fun PlaybackController.prepareCrossfade(
    transition: CrossfadeTransition
) {
    val capable = crossfadeEngine ?: return
    try {
        engineMutex.withLock {
            cleanupCrossfadeWhileEngineLocked()
            if (!selectionGate.withLock { ownsCrossfadeLocked(transition) })
                return@withLock
            nativeCrossfadeTransition = transition
            try {
                val loaded =
                    capable.prepareIncoming(
                        transition.incoming.track.withLazyArtwork(),
                        transition.incomingGeneration,
                    )
                check(loaded.generation == transition.incomingGeneration)
                val ready = selectionGate.withLock {
                    if (!ownsCrossfadeLocked(transition)) return@withLock false
                    transition.incomingDurationMillis =
                        loaded.durationMillis
                            ?: transition.incoming.track.durationMillis
                    transition.prepared = true
                    if (crossfadeWindowLocked(transition) == null) {
                        cancelCrossfadeLocked()
                        return@withLock false
                    }
                    true
                }
                if (ready) {
                    startPreparedCrossfadeWhileEngineLocked(transition)
                    selectionGate.withLock {
                        if (ownsCrossfadeLocked(transition) &&
                            _state.value.status == PlaybackStatus.Playing)
                            startCrossfadeTicksLocked(transition)
                    }
                }
            } finally {
                // Includes non-cancellable late preparation and cancelled
                // cooperative preparation, before another load gets the
                // mutex.
                cleanupCrossfadeWhileEngineLocked()
            }
        }
    } catch (failure: Throwable) {
        if (failure is CancellationException) {
            selectionGate.withLock {
                if (crossfadeTransition === transition) cancelCrossfadeLocked()
            }
            throw failure
        }
        playbackLog.e { failure.stackTraceToString() }
        onPlaybackError(
            transition.incomingGeneration,
            (failure as? PlaybackFailureException)?.error
                ?: PlaybackError("Playback failed", failure.message),
        )
        launchNonFatalEngineAction { cleanupCrossfadeWhileEngineLocked() }
    }
}

internal fun PlaybackController.outgoingRemainingLocked(
    transition: CrossfadeTransition
): Long {
    val elapsed =
        if (transition.outgoingAdvancing)
            (crossfadeRuntime.nowMillis() -
                    transition.outgoingPositionUpdatedAtMillis)
                .coerceAtLeast(0L)
        else 0L
    return transition.outgoingDurationMillis -
        transition.outgoingPositionMillis -
        elapsed
}

internal fun PlaybackController.crossfadeWindowLocked(
    transition: CrossfadeTransition
): Long? {
    val incomingDuration = transition.incomingDurationMillis ?: return null
    return effectiveCrossfadeWindowMillis(
        crossfadeDuration.millis,
        transition.outgoingDurationMillis,
        incomingDuration,
        outgoingRemainingLocked(transition),
    )
}

internal fun PlaybackController.incomingPositionLocked(
    transition: CrossfadeTransition
): Long {
    val elapsed =
        if (transition.incomingAdvancing)
            (crossfadeRuntime.nowMillis() -
                    transition.incomingPositionUpdatedAtMillis)
                .coerceAtLeast(0L)
        else 0L
    return transition.incomingPositionMillis + elapsed
}

internal fun PlaybackController.startPreparedCrossfadeWhileEngineLocked(
    transition: CrossfadeTransition
) {
    val admitted = selectionGate.withLock {
        if (!ownsCrossfadeLocked(transition) ||
            !transition.prepared ||
            transition.started ||
            _state.value.status != PlaybackStatus.Playing)
            return@withLock false
        val incomingDuration =
            transition.incomingDurationMillis ?: return@withLock false
        val fullWindow =
            effectiveCrossfadeWindowMillis(
                crossfadeDuration.millis,
                transition.outgoingDurationMillis,
                incomingDuration,
                transition.outgoingDurationMillis,
            ) ?: return@withLock false
        val remaining = outgoingRemainingLocked(transition)
        if (remaining > fullWindow) return@withLock false
        val window = crossfadeWindowLocked(transition)
        if (window == null) {
            cancelCrossfadeLocked()
            return@withLock false
        }
        transition.windowMillis = window
        transition.incomingRunId = ++nextPlaybackRunId
        transition.started = true
        true
    }
    if (!admitted) return
    val outgoingGain = selectionGate.withLock {
        replayGainFactor(
            _state.value.queue
                .firstOrNull { it.id == transition.outgoing.id }
                ?.track,
            replayGainMode,
        )
    }
    // Both values are written before native play, even when normalization
    // is Off; a staged voice must never start at unity.
    crossfadeEngine?.setCrossfadeGains(outgoingGain, 0f)
    crossfadeEngine?.startIncoming(
        transition.incomingRunId,
        transition.incomingGeneration,
    )
}

internal fun PlaybackController.startCrossfadeTicksLocked(
    transition: CrossfadeTransition
) {
    if (transition.tickJob?.isActive == true) return
    transition.tickJob =
        scope
            .launch(start = CoroutineStart.LAZY) {
                runCrossfadeTicks(transition)
            }
            .also { it.start() }
}

internal suspend fun PlaybackController.runCrossfadeTicks(
    transition: CrossfadeTransition
) {
    try {
        while (true) {
            engineMutex.withLock {
                cleanupCrossfadeWhileEngineLocked()
                val active = selectionGate.withLock {
                    ownsCrossfadeLocked(transition) &&
                        _state.value.status == PlaybackStatus.Playing
                }
                if (!active) return
                startPreparedCrossfadeWhileEngineLocked(transition)
                val gain = selectionGate.withLock {
                    if (!ownsCrossfadeLocked(transition) ||
                        !transition.promoted)
                        return@withLock null
                    if (incomingPositionLocked(transition) >=
                        transition.windowMillis) {
                        cancelCrossfadeLocked()
                        null
                    } else
                        recomputeDesiredPlaybackGainLocked(
                            transition.incomingGeneration)
                }
                cleanupCrossfadeWhileEngineLocked()
                gain?.let(::applyPlaybackGainWhileEngineLocked)
            }
            crossfadeRuntime.delay(50L)
        }
    } catch (failure: Throwable) {
        if (failure is CancellationException) throw failure
        onPlaybackError(
            transition.incomingGeneration,
            (failure as? PlaybackFailureException)?.error
                ?: PlaybackError("Playback failed", failure.message),
        )
        launchNonFatalEngineAction { cleanupCrossfadeWhileEngineLocked() }
        playbackLog.e { failure.stackTraceToString() }
    }
}
