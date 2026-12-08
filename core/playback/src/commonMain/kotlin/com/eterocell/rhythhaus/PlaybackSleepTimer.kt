package com.eterocell.rhythhaus

import kotlin.math.max
import kotlinx.coroutines.cancel
import kotlinx.coroutines.sync.withLock

internal fun PlaybackController.nextSleepTimerTokenLocked(): Long =
    ++nextSleepTimerToken

internal fun PlaybackController.saturatedDeadline(
    now: Long,
    duration: Long
): Long =
    if (Long.MAX_VALUE - now < duration) Long.MAX_VALUE else now + duration

internal fun ArmedSleepTimer.toState(remaining: Long? = null): SleepTimerState =
    SleepTimerState(
        mode = mode,
        remainingMillis = remaining,
        remainingTracks = remainingTracks,
        fadeEnabled = fadeEnabled,
    )

internal fun PlaybackController.setSleepAttenuationLocked(
    gain: Float,
    generation: Long,
    force: Boolean = false,
): PlaybackGainRequest? {
    if (released || _state.value.engineGeneration != generation) return null
    sleepAttenuation = gain
    return recomputeDesiredPlaybackGainLocked(generation, force)
}

internal fun PlaybackController.resetSleepAttenuationForStop(generation: Long) =
    selectionGate.withLock {
        resetSleepAttenuationForStopLocked(generation)
    }

internal fun PlaybackController.resetSleepAttenuationForStopLocked(
    generation: Long
) {
    if (_state.value.engineGeneration != generation) return
    sleepAttenuation = 1f
    desiredPlaybackGain =
        replayGainFactor(_state.value.currentTrack, replayGainMode)
    desiredPlaybackGainGeneration = generation
    // Invalidate queued fade writes, retaining policy for the next resume.
    playbackGainVersion++
}

/** Called only after the native engine has stopped or cleared its media. */
internal fun PlaybackController.resetStoppedPlaybackGainWhileEngineLocked(
    generation: Long,
    force: Boolean = false,
) {
    val version =
        selectionGate.withLock {
            playbackGainVersion.takeIf {
                !released &&
                    _state.value.engineGeneration == generation &&
                    (force || playbackGainMayBeAttenuated)
            }
        } ?: return
    engine.setPlaybackGain(1f)
    selectionGate.withLock {
        if (_state.value.engineGeneration == generation &&
            playbackGainVersion == version)
            playbackGainMayBeAttenuated = false
    }
}

internal fun PlaybackController.cancelSleepTimerAndRestoreGain() {
    val reset = selectionGate.withLock {
        if (activeSleepTimer == null && sleepAttenuation == 1f)
            return@withLock null
        activeSleepTimer = null
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerState.value = SleepTimerState()
        setSleepAttenuationLocked(
            1f, _state.value.engineGeneration, force = true)
    }
    reset?.let(::launchPlaybackGain)
}

internal fun PlaybackController.runTimerStop(request: TimerStopRequest) {
    launchEngineAction(request.generation) {
        finishClaimedTimerStopWhileEngineLocked(
            request.generation, request.token)
    }
}

internal fun PlaybackController.finishClaimedTimerStopWhileEngineLocked(
    generation: Long,
    token: Long? = null,
) {
    val claim =
        selectionGate.withLock {
            timerStopClaim?.takeIf {
                it.generation == generation &&
                    (token == null || it.token == token) &&
                    _state.value.engineGeneration == generation &&
                    _state.value.status == PlaybackStatus.Stopped
            }
        } ?: return
    try {
        engine.stop()
        resetStoppedPlaybackGainWhileEngineLocked(generation, force = true)
    } finally {
        // Clear the claim even when the native stop throws; otherwise
        // beginPlaybackRun keeps rejecting every play attempt while
        // status == Stopped, wedging playback with no recovery path.
        selectionGate.withLock {
            if (timerStopClaim == claim) {
                timerStopClaim = null
            }
        }
    }
}

internal fun PlaybackController.cancelTimerForEmptyQueue(generation: Long) {
    selectionGate.withLock {
        val current = _state.value
        if (current.engineGeneration != generation ||
            current.queue.isNotEmpty())
            return@withLock null
        if (activeSleepTimer == null &&
            desiredPlaybackGain == 1f &&
            !playbackGainMayBeAttenuated)
            return@withLock null
        activeSleepTimer = null
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        timerStopClaim = null
        _sleepTimerState.value = SleepTimerState()
        sleepAttenuation = 1f
        desiredPlaybackGain = 1f
        desiredPlaybackGainGeneration = generation
        playbackGainVersion++
    }
}

internal fun PlaybackController.selectionSleepAttenuationLocked(): Float {
    val remaining =
        activeSleepTimer
            ?.takeIf { it.mode == SleepTimerMode.Timed && it.fadeEnabled }
            ?.deadlineMillis
            ?.minus(sleepTimerRuntime.nowMillis())
    return if (remaining != null &&
        remaining in 1 until sleepTimerFadeWindowMillis)
        remaining.toFloat() / sleepTimerFadeWindowMillis
    else 1f
}

/**
 * Claims the stop and its checkpoint before a delayed native load can autoplay.
 */
internal fun PlaybackController.claimTimerStopLocked(
    timer: ArmedSleepTimer,
    state: PlaybackState,
    atTrackEnd: Boolean,
): TimerStopRequest {
    activeSleepTimer = null
    sleepTimerJob = null
    _sleepTimerState.value = SleepTimerState()
    selectionRequest.value?.playWhenLoaded?.value = false
    val generation = state.engineGeneration
    val stopped =
        state.copy(
            status = PlaybackStatus.Stopped,
            positionMillis =
                if (atTrackEnd)
                    state.durationMillis ?: max(0L, state.positionMillis)
                else 0L,
            error = null,
            checkpointRevision = reserveCheckpointRevision(),
        )
    _state.value = stopped
    timerStopClaim = TimerStopClaim(timer.token, generation)
    resetProgressCheckpointKey()
    emitImmediateCheckpoint(
        stopped.toSessionSnapshot(), stopped.checkpointRevision)
    sleepAttenuation = 1f
    desiredPlaybackGain = replayGainFactor(stopped.currentTrack, replayGainMode)
    desiredPlaybackGainGeneration = generation
    playbackGainVersion++
    return TimerStopRequest(timer.token, generation, atTrackEnd)
}

internal suspend fun PlaybackController.runTimedSleepTimer(token: Long) {
    while (true) {
        val wake =
            selectionGate.withLock {
                val timer =
                    activeSleepTimer?.takeIf {
                        it.token == token && it.mode == SleepTimerMode.Timed
                    } ?: return@withLock null
                val remaining =
                    (checkNotNull(timer.deadlineMillis) -
                            sleepTimerRuntime.nowMillis())
                        .coerceAtLeast(0L)
                if (remaining == 0L) {
                    TimedTimerWakeup(
                        0L,
                        null,
                        claimTimerStopLocked(
                            timer, _state.value, atTrackEnd = false))
                } else {
                    if (timer.lastPublishedRemainingMillis != remaining) {
                        timer.lastPublishedRemainingMillis = remaining
                        _sleepTimerState.value = timer.toState(remaining)
                    }
                    val state = _state.value
                    val targetGain =
                        if (timer.fadeEnabled &&
                            state.status == PlaybackStatus.Playing &&
                            remaining < sleepTimerFadeWindowMillis)
                            remaining.toFloat() / sleepTimerFadeWindowMillis
                        else 1f
                    val gain =
                        setSleepAttenuationLocked(
                            targetGain, state.engineGeneration)
                    val interval =
                        if (timer.fadeEnabled &&
                            remaining <= sleepTimerFadeWindowMillis)
                            sleepTimerFadeUpdateMillis
                        else sleepTimerStateUpdateMillis
                    TimedTimerWakeup(minOf(remaining, interval), gain, null)
                }
            } ?: return
        wake.gainRequest?.let(::launchPlaybackGain)
        wake.stopRequest?.let {
            runTimerStop(it)
            return
        }
        sleepTimerRuntime.delay(wake.delayMillis)
    }
}

internal fun PlaybackController.updateCompletionFadeLocked(
    state: PlaybackState,
    allowPausedSeek: Boolean = false,
): PlaybackGainRequest? {
    if (state.status == PlaybackStatus.Paused && !allowPausedSeek) return null
    val timer =
        activeSleepTimer?.takeIf {
            it.mode == SleepTimerMode.TrackCount &&
                it.remainingTracks == 1 &&
                it.fadeEnabled
        } ?: return null
    val duration = state.durationMillis ?: return null
    val remaining = (duration - state.positionMillis).coerceAtLeast(0L)
    val gain =
        if ((state.status == PlaybackStatus.Playing ||
            state.status == PlaybackStatus.Paused) &&
            remaining < sleepTimerFadeWindowMillis)
            remaining.toFloat() / sleepTimerFadeWindowMillis
        else 1f
    return setSleepAttenuationLocked(gain, state.engineGeneration)
}

internal fun PlaybackController.refreshCompletionFadeForProgress(
    generation: Long
) {
    val request = selectionGate.withLock {
        _state.value
            .takeIf { it.engineGeneration == generation }
            ?.let { updateCompletionFadeLocked(it, allowPausedSeek = true) }
    }
    request?.let(::launchPlaybackGain)
}

internal fun PlaybackController.resetPlaybackGainForTrackRestart(
    generation: Long,
): PlaybackGainRequest? = selectionGate.withLock {
    if (activeSleepTimer?.mode != SleepTimerMode.TrackCount ||
        sleepAttenuation == 1f)
        null
    else setSleepAttenuationLocked(1f, generation, force = true)
}
