package com.eterocell.rhythhaus

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Receives lifecycle and transport callbacks from a platform playback engine.
 */
public interface PlaybackEngineListener {
    /** Reports a lifecycle [status] for the specified load [generation]. */
    public fun onPlaybackStatus(generation: Long, status: PlaybackStatus)

    /**
     * Reports position and optional duration for the specified load
     * [generation].
     */
    public fun onPlaybackProgress(
        generation: Long,
        positionMillis: Long,
        durationMillis: Long?
    )

    /** Reports natural completion of the media and playback run. */
    public fun onPlaybackCompleted(generation: Long, playbackRunId: Long)

    /** Reports a playback [error] associated with [generation]. */
    public fun onPlaybackError(generation: Long, error: PlaybackError)

    /** Requests navigation to the next occurrence for [generation]. */
    public fun onSkipToNext(generation: Long)

    /** Requests navigation to the previous occurrence for [generation]. */
    public fun onSkipToPrevious(generation: Long)

    /**
     * Requests a controller-owned playback run for an external Play command.
     */
    public fun onPlayRequested(generation: Long)

    /** Requests controller-owned Pause for an external transport. */
    public fun onPauseRequested(generation: Long)

    /** Requests controller-owned Stop for an external transport. */
    public fun onStopRequested(generation: Long)

    /** Requests controller-owned seeking for an external transport. */
    public fun onSeekRequested(generation: Long, positionMillis: Long)
}

/** Captures the generation and duration produced by a paused load. */
public data class LoadedPlayback(
    /** Generation that owns the loaded media. */
    public val generation: Long,
    /** Duration reported by the engine, when known. */
    public val durationMillis: Long?,
)

/** Platform-specific engine controlled by [PlaybackController]. */
public interface PlatformPlaybackEngine {
    /** Listener that receives engine lifecycle and transport callbacks. */
    public var listener: PlaybackEngineListener?

    /**
     * Loads [track] without starting it and associates it with [generation].
     */
    public suspend fun loadPaused(
        track: PlayableTrack,
        generation: Long
    ): LoadedPlayback

    /** Clears media and invalidates callbacks from [generation]. */
    public fun clear(generation: Long)

    /** Enables or disables user-initiated transport controls. */
    public fun setUserTransportEnabled(enabled: Boolean)

    /**
     * Applies app playback gain without changing device or system volume.
     *
     * Implementations MUST reject a non-finite value or a value outside the
     * inclusive range from `0f` through `1f`.
     */
    public fun setPlaybackGain(gain: Float)

    /** Starts the currently loaded media for [playbackRunId]. */
    public fun play(playbackRunId: Long)

    /**
     * Refreshes an existing media label without changing its audio or position.
     */
    public fun refreshLoadedMetadata(
        track: PlayableTrack,
        generation: Long
    ): Boolean = false

    /** Pauses the currently loaded media. */
    public fun pause()

    /** Stops the currently loaded media. */
    public fun stop()

    /** Moves the current media position to [positionMillis]. */
    public fun seekTo(positionMillis: Long)

    /** Releases engine resources and stops future callbacks. */
    public fun release()
}

internal expect val playbackEngineDispatcher: CoroutineDispatcher
internal expect val artworkIoDispatcher: CoroutineDispatcher

/** In-memory engine for tests and compatibility callers. */
public class FakePlaybackEngine : PlatformPlaybackEngine {
    /** Listener notified by this in-memory engine. */
    public override var listener: PlaybackEngineListener? = null
    private var loaded: PlayableTrack? = null
    private var positionMillis: Long = 0L
    private var durationMillis: Long? = null
    private var generation: Long = 0L
    /** App-local gain applied to this fake player. */
    public var playbackGain: Float = 1f
        private set

    /** Whether [release] has been invoked. */
    public var released: Boolean = false
        private set

    private var playbackRunId: Long = 0L

    /** Records a paused load and reports its initial engine state. */
    public override suspend fun loadPaused(
        track: PlayableTrack,
        generation: Long
    ): LoadedPlayback {
        this.generation = generation
        loaded = track
        positionMillis = 0L
        durationMillis = track.durationMillis
        listener?.onPlaybackProgress(generation, positionMillis, durationMillis)
        listener?.onPlaybackStatus(generation, PlaybackStatus.Paused)
        return LoadedPlayback(generation, durationMillis)
    }

    /** Clears the loaded track for [generation]. */
    public override fun clear(generation: Long) {
        this.generation = generation
        loaded = null
        positionMillis = 0L
        durationMillis = null
    }

    /** Ignores user-transport availability in the in-memory engine. */
    public override fun setUserTransportEnabled(enabled: Boolean): Unit = Unit

    /** Applies gain to the in-memory player without changing system volume. */
    public override fun setPlaybackGain(gain: Float) {
        require(gain.isFinite() && gain in 0f..1f)
        playbackGain = gain
    }

    /** Reports that the loaded media is playing. */
    public override fun play(playbackRunId: Long) {
        requireNotNull(loaded) { "No track loaded" }
        this.playbackRunId = playbackRunId
        listener?.onPlaybackStatus(generation, PlaybackStatus.Playing)
    }

    /** Reports that the loaded media is paused. */
    public override fun pause() {
        listener?.onPlaybackStatus(generation, PlaybackStatus.Paused)
    }

    /** Resets position and reports that the loaded media stopped. */
    public override fun stop() {
        positionMillis = 0L
        listener?.onPlaybackProgress(generation, positionMillis, durationMillis)
        listener?.onPlaybackStatus(generation, PlaybackStatus.Stopped)
    }

    /** Updates position and reports it to the listener. */
    public override fun seekTo(positionMillis: Long) {
        this.positionMillis = positionMillis
        listener?.onPlaybackProgress(generation, positionMillis, durationMillis)
    }

    /** Reports a synthetic playback failure to the listener. */
    public fun fail(message: String) {
        listener?.onPlaybackError(generation, PlaybackError(message))
    }

    /** Reports synthetic completion to the listener. */
    public fun complete() {
        listener?.onPlaybackCompleted(generation, playbackRunId)
    }

    /** Returns the generation currently owned by this fake engine. */
    public fun activeGenerationForTest(): Long = generation

    /** Marks this engine released and clears its loaded media. */
    public override fun release() {
        released = true
        loaded = null
        playbackGain = 1f
    }
}
