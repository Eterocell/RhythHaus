package com.eterocell.rhythhaus

import com.eterocell.rhythhaus.library.uuid4
import com.eterocell.rhythhaus.session.PlaybackCheckpoint
import com.eterocell.rhythhaus.session.PlaybackSessionController
import com.eterocell.rhythhaus.session.PlaybackSessionReleasedException
import com.eterocell.rhythhaus.session.PlaybackSessionSnapshot
import com.eterocell.rhythhaus.session.RevisionedPlaybackSessionSnapshot
import com.eterocell.rhythhaus.session.SessionQueueEntry
import kotlin.math.max
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Coordinates queue state with one explicitly supplied playback engine. */
public class PlaybackController
internal constructor(
    internal val engine: PlatformPlaybackEngine,
    private val shuffleOrderFactory: (List<String>, String?) -> List<String>,
    private val artworkLoader: (String) -> ByteArray?,
    internal val sleepTimerRuntime: SleepTimerRuntime,
    private val artworkLoaderDispatcher: CoroutineDispatcher =
        artworkIoDispatcher,
) : PlaybackEngineListener, PlaybackSessionController {
    /** Creates a controller with process-monotonic sleep-timer time. */
    public constructor(
        engine: PlatformPlaybackEngine,
        shuffleOrderFactory: (List<String>, String?) -> List<String> =
            PlaybackQueueEngine::defaultShuffleOrder,
        artworkLoader: (String) -> ByteArray? = { null },
    ) : this(
        engine,
        shuffleOrderFactory,
        artworkLoader,
        MonotonicSleepTimerRuntime,
    )

    internal val scope =
        CoroutineScope(SupervisorJob() + playbackEngineDispatcher)
    internal val engineMutex = Mutex()
    private val sessionOperationMutex = Mutex()
    // Serializes the selection-request ownership transaction: request-slot
    // installation, generation allocation, the state Loading claim, and the
    // job/autoplay ownership handoff, plus callback and settlement state
    // mutation, happen atomically so a displaced request can never cancel or
    // overwrite a winner. Leaf lock: never acquired while engineMutex or
    // sessionOperationMutex is held, and engine calls always happen outside
    // this critical section.
    internal val selectionGate = OwnershipLock()
    // These fields are mutated from the controller dispatcher, the session
    // coordinator actor, and platform engine callback threads. StateFlow
    // provides both atomic updates and cross-thread visibility; a plain field
    // would let a stale engine callback pass the active-generation guard.
    internal val selectionRequest = MutableStateFlow<SelectionRequest?>(null)
    private val activeGeneration = MutableStateFlow(0L)
    private val shuffledOrder = MutableStateFlow(RevisionedShuffleOrder())
    private val commandsEnabled = MutableStateFlow(true)
    private val nextCheckpointRevision = MutableStateFlow(0L)
    private val lastProgressCheckpointKey =
        MutableStateFlow<ProgressCheckpointKey?>(null)
    private val occurrenceNamespace: String = uuid4()
    private val nextOccurrenceNumber = MutableStateFlow(0L)
    internal val _state = MutableStateFlow(PlaybackState())
    /** Publishes immutable playback state to observers. */
    public val state: StateFlow<PlaybackState> = _state.asStateFlow()
    internal val _sleepTimerState = MutableStateFlow(SleepTimerState())
    /** Publishes the process-local authoritative sleep timer projection. */
    public val sleepTimerState: StateFlow<SleepTimerState> =
        _sleepTimerState.asStateFlow()

    // Timer ownership lives under selectionGate with generation claims. The
    // timer itself never holds that gate while invoking a platform engine.
    internal var nextSleepTimerToken: Long = 0L
    internal var activeSleepTimer: ArmedSleepTimer? = null
    internal var sleepTimerJob: Job? = null
    internal var timerStopClaim: TimerStopClaim? = null
    internal var replayGainMode: ReplayGainMode = ReplayGainMode.Off
    internal var sleepAttenuation: Float = 1f
    internal var desiredPlaybackGain: Float = 1f
    internal var desiredOutgoingCrossfadeGain: Float? = null
    internal var desiredCrossfadeToken: Long? = null
    internal var desiredPlaybackGainGeneration: Long? = null
    internal var playbackGainVersion: Long = 0L
    internal var playbackGainMayBeAttenuated: Boolean = false
    internal var released: Boolean = false
    internal var nextPlaybackRunId = 0L
    internal var activePlaybackRunId: Long? = null
    internal var activePlaybackRunGeneration: Long? = null
    internal val crossfadeEngine = engine as? CrossfadePlaybackEngine
    internal val crossfadeRuntime = CrossfadeRuntime(sleepTimerRuntime)
    internal var crossfadeDuration: CrossfadeDuration = CrossfadeDuration.Off
    internal var gaplessEnabled: Boolean = false
    internal var gaplessTransition: GaplessTransition? = null
    internal var nativeGaplessTransition: GaplessTransition? = null
    // Transaction fields are gate-owned; the native slot is engine-mutex-owned.
    internal var crossfadeTransition: CrossfadeTransition? = null
    internal var nativeCrossfadeTransition: CrossfadeTransition? = null
    internal var lastCrossfadeAttempt: CrossfadeAttemptKey? = null
    private var lastDeferredCompletionGeneration: Long? = null
    private var lastDeferredCompletionRunId: Long? = null

    // Unlimited buffering preserves events while keeping platform callbacks
    // non-blocking.
    private val playbackStartedChannel =
        Channel<PlaybackStarted>(Channel.UNLIMITED)
    private var lastPlaybackStartedKey: PlaybackStartedKey? = null
    /**
     * Emits each generation and queue occurrence that reaches actual playback
     * once.
     */
    public val playbackStarted: Flow<PlaybackStarted> =
        playbackStartedChannel.receiveAsFlow()

    private val checkpointTransport = PlaybackCheckpointTransport()

    /** Emits ordered persistence checkpoints to the session owner. */
    public override val checkpoints: Flow<PlaybackCheckpoint> =
        checkpointTransport.checkpoints

    init {
        engine.listener = this
    }

    /** Arms a monotonic elapsed-time sleep timer for positive [minutes]. */
    public fun armSleepTimer(minutes: Int, fadeEnabled: Boolean) {
        require(minutes > 0) { "Sleep-timer minutes must be positive" }
        if (!commandsEnabled.value) return
        val durationMillis = minutes.toLong() * 60_000L
        var job: Job? = null
        var gainRequest: PlaybackGainRequest? = null
        selectionGate.withLock {
            if (released) return@withLock
            cancelCrossfadeLocked()
            sleepTimerJob?.cancel()
            val timer =
                ArmedSleepTimer(
                    token = nextSleepTimerTokenLocked(),
                    mode = SleepTimerMode.Timed,
                    deadlineMillis =
                        saturatedDeadline(
                            sleepTimerRuntime.nowMillis(), durationMillis),
                    fadeEnabled = fadeEnabled,
                    lastPublishedRemainingMillis = durationMillis,
                )
            activeSleepTimer = timer
            _sleepTimerState.value = timer.toState(durationMillis)
            gainRequest =
                setSleepAttenuationLocked(
                    gain = 1f,
                    generation = _state.value.engineGeneration,
                    force = true,
                )
            job =
                scope.launch(start = CoroutineStart.LAZY) {
                    runTimedSleepTimer(timer.token)
                }
            sleepTimerJob = job
        }
        gainRequest?.let(::launchPlaybackGain)
        job?.start()
    }

    /** Arms a natural-completion sleep timer for positive [count]. */
    public fun armSleepTimerAfterCompletions(count: Int, fadeEnabled: Boolean) {
        require(count > 0) { "Sleep-timer completion count must be positive" }
        if (!commandsEnabled.value) return
        var gainRequest: PlaybackGainRequest? = null
        selectionGate.withLock {
            if (released) return@withLock
            cancelCrossfadeLocked()
            sleepTimerJob?.cancel()
            sleepTimerJob = null
            val timer =
                ArmedSleepTimer(
                    token = nextSleepTimerTokenLocked(),
                    mode = SleepTimerMode.TrackCount,
                    remainingTracks = count,
                    fadeEnabled = fadeEnabled,
                )
            activeSleepTimer = timer
            _sleepTimerState.value = timer.toState()
            gainRequest =
                setSleepAttenuationLocked(
                    gain = 1f,
                    generation = _state.value.engineGeneration,
                    force = true,
                )
        }
        gainRequest?.let(::launchPlaybackGain)
    }

    /** Cancels the active sleep timer without changing playback selection. */
    public fun cancelSleepTimer() {
        if (!commandsEnabled.value) return
        cancelSleepTimerAndRestoreGain()
    }

    /** Changes normalization without changing transport or sleep ownership. */
    public fun setReplayGainMode(mode: ReplayGainMode) {
        val request = selectionGate.withLock {
            if (released || replayGainMode == mode) return@withLock null
            replayGainMode = mode
            recomputeDesiredPlaybackGainLocked(_state.value.engineGeneration)
        }
        request?.let(::launchPlaybackGain)
    }

    /** Selects process-local overlap policy without changing the selection. */
    public fun setCrossfadeDuration(duration: CrossfadeDuration) {
        selectionGate.withLock {
            if (released || crossfadeDuration == duration) return@withLock
            crossfadeDuration = duration
            if (duration != CrossfadeDuration.Off) cancelGaplessLocked()
            revalidateCrossfadeLocked()
            considerCrossfadeLocked()
        }
    }

    /**
     * Selects process-local gapless queue policy without changing selection.
     */
    public fun setGaplessEnabled(enabled: Boolean) {
        selectionGate.withLock {
            if (released || gaplessEnabled == enabled) return@withLock
            gaplessEnabled = enabled
            if (!enabled) cancelGaplessLocked()
            revalidateCrossfadeLocked()
            considerCrossfadeLocked()
        }
    }

    internal fun recomputeDesiredPlaybackGainLocked(
        generation: Long,
        force: Boolean = false,
    ): PlaybackGainRequest? {
        if (released || _state.value.engineGeneration != generation) return null
        val state = _state.value
        val transition = crossfadeTransition?.takeIf {
            it.started && ownsCrossfadeLocked(it)
        }
        val crossfadeFraction =
            if (transition == null) {
                null
            } else if (transition.promoted) {
                (incomingPositionLocked(transition).toDouble() /
                        transition.windowMillis)
                    .toFloat()
                    .coerceIn(0f, 1f)
            } else {
                0f
            }
        val computedGain =
            PlaybackGainCalculator.compute(
                state = state,
                replayGainMode = replayGainMode,
                sleepAttenuation = sleepAttenuation,
                outgoingTrack =
                    transition?.let {
                        state.queue
                            .firstOrNull { occ -> occ.id == it.outgoing.id }
                            ?.track
                    },
                incomingTrack =
                    transition?.let {
                        state.queue
                            .firstOrNull { occ -> occ.id == it.incoming.id }
                            ?.track
                    },
                crossfadeFraction = crossfadeFraction,
            )
        val gain = computedGain.primaryGain
        val outgoingGain = computedGain.outgoingCrossfadeGain
        val crossfadeToken = transition?.incomingGeneration
        if (!force &&
            desiredPlaybackGain == gain &&
            desiredPlaybackGainGeneration == generation &&
            desiredOutgoingCrossfadeGain == outgoingGain &&
            desiredCrossfadeToken == crossfadeToken)
            return null
        desiredPlaybackGain = gain
        desiredOutgoingCrossfadeGain = outgoingGain
        desiredCrossfadeToken = crossfadeToken
        if (gain != 1f) playbackGainMayBeAttenuated = true
        desiredPlaybackGainGeneration = generation
        val version = ++playbackGainVersion
        if (!force &&
            gain == 1f &&
            activeSleepTimer == null &&
            transition == null &&
            !playbackGainMayBeAttenuated)
            return null
        return PlaybackGainRequest(
            version, generation, gain, crossfadeToken, outgoingGain)
    }

    internal fun applyPlaybackGainWhileEngineLocked(
        request: PlaybackGainRequest
    ) {
        val current = selectionGate.withLock {
            !released &&
                request.version == playbackGainVersion &&
                request.generation == _state.value.engineGeneration &&
                (request.crossfadeToken == null ||
                    crossfadeTransition?.incomingGeneration ==
                        request.crossfadeToken &&
                        nativeCrossfadeTransition === crossfadeTransition)
        }
        if (current) {
            if (request.outgoingGain != null) {
                crossfadeEngine?.setCrossfadeGains(
                    request.outgoingGain, request.gain)
            } else engine.setPlaybackGain(request.gain)
            selectionGate.withLock {
                if (request.version == playbackGainVersion)
                    playbackGainMayBeAttenuated =
                        request.gain != 1f || request.outgoingGain != null
            }
        }
    }

    internal fun launchPlaybackGain(request: PlaybackGainRequest) {
        launchEngineAction(
            request.generation ?: _state.value.engineGeneration) {
                applyPlaybackGainWhileEngineLocked(request)
            }
    }

    private fun applyCurrentPlaybackGainBeforePlay(generation: Long) {
        val request = selectionGate.withLock {
            if (released ||
                _state.value.engineGeneration != generation ||
                timerStopClaim?.generation == generation)
                return@withLock null
            // Elapsed-time fades must be current before resuming; completion
            // fades instead retain their frozen paused attenuation.
            val updated =
                if (activeSleepTimer?.mode == SleepTimerMode.Timed)
                    setSleepAttenuationLocked(
                        selectionSleepAttenuationLocked(), generation)
                else
                    recomputeDesiredPlaybackGainLocked(
                        generation,
                        force = crossfadeTransition?.promoted == true)
            updated
                ?: if (activeSleepTimer != null ||
                    desiredPlaybackGain != 1f ||
                    playbackGainMayBeAttenuated)
                    PlaybackGainRequest(
                        playbackGainVersion, generation, desiredPlaybackGain)
                else null
        }
        request?.let(::applyPlaybackGainWhileEngineLocked)
    }

    internal fun beginPlaybackRun(generation: Long): Long? =
        selectionGate.withLock {
            if (_state.value.engineGeneration != generation ||
                _state.value.status == PlaybackStatus.Stopped &&
                    timerStopClaim != null)
                return@withLock null
            activePlaybackRunGeneration = generation
            (++nextPlaybackRunId).also {
                activePlaybackRunId = it
                crossfadeTransition
                    ?.takeIf { transition ->
                        transition.promoted &&
                            transition.incomingGeneration == generation
                    }
                    ?.incomingRunId = it
                crossfadeTransition
                    ?.takeIf { transition ->
                        !transition.promoted &&
                            transition.outgoingGeneration == generation
                    }
                    ?.outgoingRunId = it
            }
        }

    private fun invalidatePlaybackRun(generation: Long) {
        selectionGate.withLock {
            if (activePlaybackRunGeneration == generation)
                activePlaybackRunId = null
        }
    }

    /** Replaces the queue and selects the first matching [selectedTrackId]. */
    public fun setQueue(
        tracks: List<PlayableTrack>,
        selectedTrackId: String? = tracks.firstOrNull()?.id
    ) {
        val occurrences = tracks.map { track ->
            QueueOccurrence(freshOccurrenceId(), track)
        }
        val selectedOccurrenceId =
            occurrences.firstOrNull { it.track.id == selectedTrackId }?.id
        setOccurrenceQueue(occurrences, selectedOccurrenceId)
    }

    /** Replaces occurrences and begins loading the selected occurrence. */
    public fun setOccurrenceQueue(
        occurrences: List<QueueOccurrence>,
        selectedOccurrenceId: String? = occurrences.firstOrNull()?.id,
        autoPlay: Boolean = false,
    ) {
        if (!commandsEnabled.value) return
        require(occurrences.map { it.id }.distinct().size == occurrences.size)
        val selected =
            occurrences.firstOrNull { it.id == selectedOccurrenceId }
                ?: occurrences.firstOrNull()
        if (selected == null) {
            cancelSelectionRequest()
            val generation = nextGeneration()
            resetProgressCheckpointKey()
            val published =
                selectionGate.withLock {
                    if (released || !commandsEnabled.value) return@withLock null
                    cancelGaplessLocked()
                    cancelCrossfadeLocked()
                    val cleared = publishState { previous ->
                        PlaybackState(
                            queue = occurrences,
                            repeatMode = previous.repeatMode,
                            shuffleMode = previous.shuffleMode,
                            engineGeneration = generation,
                        )
                    }
                    activeSleepTimer = null
                    sleepTimerJob?.cancel()
                    sleepTimerJob = null
                    timerStopClaim = null
                    _sleepTimerState.value = SleepTimerState()
                    sleepAttenuation = 1f
                    desiredPlaybackGain = 1f
                    desiredPlaybackGainGeneration = generation
                    playbackGainVersion++
                    cleared
                } ?: return
            emitImmediateCheckpoint(
                published.toSessionSnapshot(), published.checkpointRevision)
            launchEngineAction(generation) {
                if (_state.value.engineGeneration == generation) {
                    engine.clear(generation)
                    resetStoppedPlaybackGainWhileEngineLocked(generation)
                }
            }
        } else {
            if (loadSelected(
                selected,
                autoPlay = autoPlay,
                replacementQueue = occurrences,
            )) {
                emitImmediateCheckpoint()
            }
        }
    }

    /**
     * Updates indexed display metadata and ReplayGain facts, preserving
     * transport ownership and the current sleep attenuation.
     */
    public fun refreshTrackMetadata(tracks: List<PlayableTrack>) {
        val metadataById = tracks.associateBy { it.id }
        var loaded: Pair<Long, PlayableTrack>? = null
        var gainRequest: PlaybackGainRequest? = null
        selectionGate.withLock {
            if (released) return@withLock
            while (true) {
                val previous = _state.value
                val updatedQueue =
                    previous.queue.map { occurrence ->
                        val latest =
                            metadataById[occurrence.track.id]
                                ?: return@map occurrence
                        val original = occurrence.track
                        if (original.title == latest.title &&
                            original.artist == latest.artist &&
                            original.album == latest.album &&
                            original.albumArtist == latest.albumArtist &&
                            original.replayGainTrackGainDb ==
                                latest.replayGainTrackGainDb &&
                            original.replayGainTrackPeak ==
                                latest.replayGainTrackPeak &&
                            original.replayGainAlbumGainDb ==
                                latest.replayGainAlbumGainDb &&
                            original.replayGainAlbumPeak ==
                                latest.replayGainAlbumPeak)
                            occurrence
                        else
                            occurrence.copy(
                                track =
                                    original.copy(
                                        title = latest.title,
                                        artist = latest.artist,
                                        album = latest.album,
                                        albumArtist = latest.albumArtist,
                                        replayGainTrackGainDb =
                                            latest.replayGainTrackGainDb,
                                        replayGainTrackPeak =
                                            latest.replayGainTrackPeak,
                                        replayGainAlbumGainDb =
                                            latest.replayGainAlbumGainDb,
                                        replayGainAlbumPeak =
                                            latest.replayGainAlbumPeak,
                                    ))
                    }
                // Session persistence stores IDs, not metadata: no checkpoint.
                val updated =
                    if (updatedQueue == previous.queue) previous
                    else previous.copy(queue = updatedQueue)
                if (updated !== previous &&
                    !_state.compareAndSet(previous, updated))
                    continue
                updated.currentTrack
                    ?.takeIf { metadataById.containsKey(it.id) }
                    ?.let { current ->
                        // Reconciliation may already have published these
                        // facts.
                        // Recompute policy and refresh the native label
                        // regardless.
                        gainRequest =
                            recomputeDesiredPlaybackGainLocked(
                                updated.engineGeneration)
                        if (updated.status != PlaybackStatus.Loading &&
                            updated.status != PlaybackStatus.Idle) {
                            loaded = updated.engineGeneration to current
                        }
                    }
                break
            }
        }
        gainRequest?.let(::launchPlaybackGain)
        loaded?.let { (generation, current) ->
            launchNonFatalEngineAction {
                val stillCurrent = selectionGate.withLock {
                    _state.value.engineGeneration == generation &&
                        _state.value.currentTrack == current
                }
                if (stillCurrent) {
                    try {
                        engine.refreshLoadedMetadata(current, generation)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failure: Throwable) {
                        // A system-label update must not turn healthy audio
                        // into playback Error.
                        playbackLog.e { failure.stackTraceToString() }
                    }
                }
            }
        }
    }

    /**
     * Refreshes the loaded native label even when queue reconciliation already
     * applied it.
     */
    public fun refreshCurrentTrackMetadata(tracks: List<PlayableTrack>) {
        val metadataById = tracks.associateBy { it.id }
        val snapshot = _state.value
        val current =
            snapshot.currentTrack?.let { metadataById[it.id] } ?: return
        val gainRequest = selectionGate.withLock {
            recomputeDesiredPlaybackGainLocked(snapshot.engineGeneration)
        }
        gainRequest?.let(::launchPlaybackGain)
        if (snapshot.status == PlaybackStatus.Loading ||
            snapshot.status == PlaybackStatus.Idle)
            return
        launchNonFatalEngineAction {
            val stillCurrent = selectionGate.withLock {
                val liveTrack = _state.value.currentTrack
                _state.value.engineGeneration == snapshot.engineGeneration &&
                    liveTrack?.id == current.id &&
                    liveTrack.title == current.title &&
                    liveTrack.artist == current.artist &&
                    liveTrack.album == current.album
            }
            if (stillCurrent) {
                engine.refreshLoadedMetadata(current, snapshot.engineGeneration)
            }
        }
    }

    /** Selects the first queue occurrence for [trackId]. */
    public fun selectTrack(trackId: String, autoPlay: Boolean = false) {
        val occurrenceId =
            _state.value.queue.firstOrNull { it.track.id == trackId }?.id
                ?: return
        selectOccurrence(occurrenceId, autoPlay)
    }

    /** Loads [occurrenceId] and optionally starts playback when ready. */
    public fun selectOccurrence(
        occurrenceId: String,
        autoPlay: Boolean = false
    ) {
        if (!commandsEnabled.value) return
        val occurrence = occurrenceById(occurrenceId) ?: return
        resetProgressCheckpointKey()
        if (loadSelected(occurrence, autoPlay)) {
            emitImmediateCheckpoint()
        }
    }

    /** Changes the completion behavior and persists the updated session. */
    public fun setRepeatMode(mode: RepeatMode) {
        if (!commandsEnabled.value) return
        val previous = _state.value.repeatMode
        if (previous == mode) return
        val published =
            selectionGate.withLock {
                if (released) return@withLock null
                publishState { it.copy(repeatMode = mode) }
                    .also {
                        cancelGaplessLocked()
                        revalidateCrossfadeLocked()
                        considerCrossfadeLocked()
                        if (crossfadeTransition == null) considerGaplessLocked()
                    }
            } ?: return
        emitImmediateCheckpoint(
            published.toSessionSnapshot(), published.checkpointRevision)
        playbackLog.d { "RepeatMode changed: $previous -> $mode" }
    }

    /** Advances to the next supported repeat mode. */
    public fun cycleRepeatMode() {
        if (!commandsEnabled.value) return
        val previous = _state.value.repeatMode
        val next =
            when (previous) {
                RepeatMode.StopAfterQueue -> RepeatMode.RepeatPlaylist
                RepeatMode.RepeatPlaylist -> RepeatMode.RepeatOne
                RepeatMode.RepeatOne -> RepeatMode.StopAfterCurrent
                RepeatMode.StopAfterCurrent -> RepeatMode.StopAfterQueue
            }
        playbackLog.d { "Cycle repeat mode: $previous -> $next" }
        setRepeatMode(next)
    }

    /** Changes queue traversal behavior and persists the updated session. */
    public fun setShuffleMode(mode: ShuffleMode) {
        if (!commandsEnabled.value) return
        val previous = _state.value.shuffleMode
        if (previous == mode) return
        val published =
            selectionGate.withLock {
                if (released) return@withLock null
                publishState { it.copy(shuffleMode = mode) }
                    .also {
                        cancelGaplessLocked()
                        publishRuntimeShuffleOrder(it)
                        revalidateCrossfadeLocked()
                        considerCrossfadeLocked()
                        if (crossfadeTransition == null) considerGaplessLocked()
                    }
            } ?: return
        playbackLog.d { "ShuffleMode changed: $previous -> $mode" }
        playbackLog.d {
            "Shuffle mode applied, effective order: ${effectiveOrder(published)}"
        }
        emitImmediateCheckpoint(
            published.toSessionSnapshot(), published.checkpointRevision)
    }

    /** Switches between ordered and shuffled queue traversal. */
    public fun toggleShuffleMode() {
        if (!commandsEnabled.value) return
        val previous = _state.value.shuffleMode
        val next =
            when (previous) {
                ShuffleMode.Off -> ShuffleMode.On
                ShuffleMode.On -> ShuffleMode.Off
            }
        playbackLog.d { "Toggle shuffle: $previous -> $next" }
        setShuffleMode(next)
    }

    /** Starts selected media, or requests playback after an active load. */
    public fun play() {
        playOwner()
    }

    /** Admits play only while [expectedSelectionGeneration] owns playback. */
    public fun play(expectedSelectionGeneration: Long): Boolean =
        playOwner(expectedSelectionGeneration)

    private fun playOwner(externalGeneration: Long? = null): Boolean {
        var loadFrom: PlaybackState? = null
        val admitted = selectionGate.withLock {
            val owner =
                transportOwnerLocked(externalGeneration)
                    ?: return@withLock false
            if (owner.currentOccurrence == null) return@withLock false
            val generation = owner.engineGeneration
            when (owner.status) {
                PlaybackStatus.Loading ->
                    setPendingAutoplayLocked(true, generation)
                PlaybackStatus.Idle,
                PlaybackStatus.Error -> loadFrom = owner
                else ->
                    launchEngineAction(generation) {
                        finishClaimedTimerStopWhileEngineLocked(generation)
                        applyCurrentPlaybackGainBeforePlay(generation)
                        beginPlaybackRun(generation)?.let { runId ->
                            engine.play(runId)
                            selectionGate.withLock { considerGaplessLocked() }
                        }
                    }
            }
            true
        }
        val captured = loadFrom ?: return admitted
        return loadSelectedFrom(
            captured,
            requireNotNull(captured.currentOccurrence),
            autoPlay = true)
    }

    /** Pauses media and emits a persistence checkpoint. */
    public fun pause() {
        pauseOwner()
    }

    /** Admits pause only while [expectedSelectionGeneration] owns playback. */
    public fun pause(expectedSelectionGeneration: Long): Boolean =
        pauseOwner(expectedSelectionGeneration)

    private fun pauseOwner(externalGeneration: Long? = null): Boolean =
        selectionGate.withLock {
            val owner =
                transportOwnerLocked(externalGeneration)
                    ?: return@withLock false
            if (crossfadeTransition?.let { it.started && !it.promoted } == true)
                cancelCrossfadeLocked(settleDeferredCompletion = false)
            cancelGaplessLocked()
            setPendingAutoplayLocked(false, owner.engineGeneration)
            launchEngineAction(owner.engineGeneration) { engine.pause() }
            emitImmediateCheckpoint(
                owner.toSessionSnapshot(), owner.checkpointRevision)
            true
        }

    /** Stops media and emits a persistence checkpoint. */
    public fun stop() {
        stopOwner()
    }

    private fun stopOwner(externalGeneration: Long? = null) {
        selectionGate.withLock {
            val owner =
                transportOwnerLocked(externalGeneration) ?: return@withLock
            val generation = owner.engineGeneration
            cancelCrossfadeLocked(settleDeferredCompletion = false)
            setPendingAutoplayLocked(false, generation)
            resetProgressCheckpointKey()
            if (activePlaybackRunGeneration == generation)
                activePlaybackRunId = null
            resetSleepAttenuationForStopLocked(generation)
            launchEngineAction(generation) {
                engine.stop()
                resetStoppedPlaybackGainWhileEngineLocked(generation)
            }
            emitImmediateCheckpoint(
                owner.toSessionSnapshot(), owner.checkpointRevision)
        }
    }

    /** Clamps and applies a new playback position. */
    public fun seekTo(positionMillis: Long) {
        seekOwner(positionMillis)
    }

    /** Admits seek only while [expectedSelectionGeneration] owns playback. */
    public fun seekTo(
        positionMillis: Long,
        expectedSelectionGeneration: Long
    ): Boolean = seekOwner(positionMillis, expectedSelectionGeneration)

    private fun seekOwner(
        positionMillis: Long,
        externalGeneration: Long? = null
    ): Boolean {
        var published: PlaybackState? = null
        selectionGate.withLock {
            val owner =
                transportOwnerLocked(externalGeneration) ?: return@withLock
            cancelCrossfadeLocked(settleDeferredCompletion = false)
            val safePosition =
                owner.durationMillis?.let { positionMillis.coerceIn(0L, it) }
                    ?: max(0L, positionMillis)
            val updated = publishState {
                it.copy(positionMillis = safePosition, error = null)
            }
            published = updated
            resetProgressCheckpointKey()
            launchEngineAction(updated.engineGeneration) {
                engine.seekTo(safePosition)
            }
            emitImmediateCheckpoint(
                updated.toSessionSnapshot(), updated.checkpointRevision)
        }
        published?.let {
            refreshCompletionFadeForProgress(it.engineGeneration)
        }
        return published != null
    }

    /** Pauses active playback or starts the selected occurrence. */
    public fun togglePlayPause() {
        if (!commandsEnabled.value) return
        if (_state.value.isPlaying) pause() else play()
    }

    /** Restarts the selected occurrence from position zero. */
    public fun restartCurrentTrack() {
        if (!commandsEnabled.value) return
        val published =
            selectionGate.withLock {
                if (released || _state.value.currentOccurrence == null)
                    return@withLock null
                cancelCrossfadeLocked(settleDeferredCompletion = false)
                publishState { it.copy(positionMillis = 0L, error = null) }
            } ?: return
        val current = checkNotNull(published.currentOccurrence)
        invalidatePlaybackRun(published.engineGeneration)
        resetProgressCheckpointKey()
        val gainReset =
            resetPlaybackGainForTrackRestart(published.engineGeneration)
        when (published.status) {
            // Restarting an idle or errored occurrence reloads it through the
            // selection transaction. A concurrent replacement that claims
            // before this admission aborts it, and no stale pre-replacement
            // checkpoint is emitted; when admission succeeds the claimed
            // Loading state is the intended restart checkpoint.
            PlaybackStatus.Idle,
            PlaybackStatus.Error,
            ->
                if (loadSelected(current, autoPlay = true)) {
                    emitImmediateCheckpoint()
                }

            PlaybackStatus.Loading ->
                // Request autoplay on the loading request only while it still
                // owns the reset state; a superseded reset emits nothing.
                if (setPendingAutoplay(true, published.engineGeneration) &&
                    emitPublishedIfStillCurrent(published)) {
                    // The reset checkpoint was emitted under the ownership
                    // lock only while the reset state is still current.
                }

            else ->
                launchEngineAction(published.engineGeneration) {
                        finishClaimedTimerStopWhileEngineLocked(
                            published.engineGeneration)
                        engine.seekTo(0L)
                        gainReset?.let(::applyPlaybackGainWhileEngineLocked)
                        applyCurrentPlaybackGainBeforePlay(
                            published.engineGeneration)
                        beginPlaybackRun(published.engineGeneration)
                            ?.let(engine::play)
                    }
                    .let {
                        emitPublishedIfStillCurrent(published)
                    }
        }
    }

    /**
     * Emits the captured [published] checkpoint only while that state is still
     * current, atomically under the ownership lock, so a superseded restart
     * reset can never append a stale checkpoint after a replacement.
     */
    private fun emitPublishedIfStillCurrent(published: PlaybackState): Boolean =
        selectionGate.withLock {
            val current = _state.value
            val stillCurrent =
                current.checkpointRevision == published.checkpointRevision &&
                    current.engineGeneration == published.engineGeneration &&
                    current.currentOccurrenceId == published.currentOccurrenceId
            if (stillCurrent) {
                emitImmediateCheckpoint(
                    published.toSessionSnapshot(),
                    published.checkpointRevision,
                )
            }
            stillCurrent
        }

    /**
     * Emits an immediate checkpoint of the current state only while it still
     * carries [generation], atomically under the ownership lock.
     */
    private fun emitCheckpointIfOwner(generation: Long) {
        selectionGate.withLock {
            val current = _state.value
            if (current.engineGeneration == generation) {
                emitImmediateCheckpoint(
                    current.toSessionSnapshot(),
                    current.checkpointRevision,
                )
            }
        }
    }

    /** Whether the current effective traversal has a next occurrence. */
    public fun canSkipToNext(state: PlaybackState = this.state.value): Boolean =
        nextTrackFrom(state, state.repeatMode == RepeatMode.RepeatPlaylist) !=
            null

    /** Whether the current effective traversal has a previous occurrence. */
    public fun canSkipToPrevious(
        state: PlaybackState = this.state.value
    ): Boolean =
        previousTrackFrom(
            state, state.repeatMode == RepeatMode.RepeatPlaylist) != null

    /** Loads the next occurrence, wrapping only for playlist repeat. */
    public fun skipToNext() {
        skipOwner(_state.value.engineGeneration, previous = false)
    }

    /** Admits next only while [expectedSelectionGeneration] owns playback. */
    public fun skipToNext(expectedSelectionGeneration: Long): Boolean =
        skipOwner(expectedSelectionGeneration, previous = false)

    /** Loads the previous occurrence, wrapping only for playlist repeat. */
    public fun skipToPrevious() {
        skipOwner(_state.value.engineGeneration, previous = true)
    }

    /**
     * Admits previous only while [expectedSelectionGeneration] owns playback.
     */
    public fun skipToPrevious(expectedSelectionGeneration: Long): Boolean =
        skipOwner(expectedSelectionGeneration, previous = true)

    /**
     * Reloads the failed current occurrence with autoplay, clearing the
     * reported error once the reload begins.
     */
    public fun retryFailedTrack() {
        val captured =
            _state.value.takeIf {
                commandsEnabled.value &&
                    it.status == PlaybackStatus.Error &&
                    it.error != null
            } ?: return
        val occurrence = captured.currentOccurrence ?: return
        if (loadSelectedFrom(captured, occurrence, autoPlay = true)) {
            emitImmediateCheckpoint()
        }
    }

    /**
     * Loads the effective successor of the failed current occurrence without
     * repeat wrapping, leaving the failure visible at the effective end.
     */
    public fun skipFailedTrack() {
        val captured =
            _state.value.takeIf {
                commandsEnabled.value &&
                    it.status == PlaybackStatus.Error &&
                    it.error != null
            } ?: return
        nextTrackFrom(captured, wrap = false)?.let {
            if (loadSelectedFrom(captured, it, autoPlay = true)) {
                emitImmediateCheckpoint()
            }
        }
    }

    /** Moves an upcoming occurrence to [targetUpcomingIndex]. */
    public suspend fun reorderUpcoming(
        occurrenceId: String,
        targetUpcomingIndex: Int
    ): QueueMutationResult = sessionOperationMutex.withLock {
        while (true) {
            if (!commandsEnabled.value)
                return@withLock QueueMutationResult.Rejected(
                    QueueMutationRejection.CommandsDisabled)
            val currentState = _state.value
            if (occurrenceId == currentState.currentOccurrenceId) {
                return@withLock QueueMutationResult.Rejected(
                    QueueMutationRejection.CurrentOccurrence)
            }
            val upcoming = currentState.upcomingOccurrences()
            val sourceIndex = upcoming.indexOfFirst { it.id == occurrenceId }
            if (sourceIndex < 0) {
                return@withLock QueueMutationResult.Rejected(
                    QueueMutationRejection.StaleOccurrence)
            }
            if (targetUpcomingIndex !in upcoming.indices) {
                return@withLock QueueMutationResult.Rejected(
                    QueueMutationRejection.InvalidTargetIndex)
            }
            val reordered =
                upcoming.toMutableList().apply {
                    add(targetUpcomingIndex, removeAt(sourceIndex))
                }
            if (applyUpcomingQueueMutation(currentState, reordered)) {
                return@withLock QueueMutationResult.Applied
            }
        }
        error("Unreachable queue mutation loop")
    }

    /** Removes an upcoming occurrence when it is still present. */
    public suspend fun removeUpcoming(
        occurrenceId: String
    ): QueueMutationResult = sessionOperationMutex.withLock {
        while (true) {
            if (!commandsEnabled.value)
                return@withLock QueueMutationResult.Rejected(
                    QueueMutationRejection.CommandsDisabled)
            val currentState = _state.value
            if (occurrenceId == currentState.currentOccurrenceId) {
                return@withLock QueueMutationResult.Rejected(
                    QueueMutationRejection.CurrentOccurrence)
            }
            val upcoming = currentState.upcomingOccurrences()
            val sourceIndex = upcoming.indexOfFirst {
                it.id == occurrenceId
            }
            if (sourceIndex < 0) {
                return@withLock QueueMutationResult.Rejected(
                    QueueMutationRejection.StaleOccurrence)
            }
            val updated =
                upcoming.toMutableList().apply { removeAt(sourceIndex) }
            if (applyUpcomingQueueMutation(currentState, updated)) {
                return@withLock QueueMutationResult.Applied
            }
        }
        error("Unreachable queue mutation loop")
    }

    /** Removes every occurrence after the selected occurrence. */
    public suspend fun clearUpcoming(): QueueMutationResult =
        sessionOperationMutex.withLock {
            while (true) {
                if (!commandsEnabled.value)
                    return@withLock QueueMutationResult.Rejected(
                        QueueMutationRejection.CommandsDisabled)
                if (applyUpcomingQueueMutation(_state.value, emptyList())) {
                    return@withLock QueueMutationResult.Applied
                }
            }
            error("Unreachable queue mutation loop")
        }

    /**
     * Removes exactly the failed current occurrence and autoplays its
     * pre-removal effective successor. When no successor remains, clears the
     * engine and publishes an idle queue that retains every other occurrence.
     *
     * Rejected as [QueueMutationRejection.CommandsDisabled] while commands are
     * disabled, or [QueueMutationRejection.StaleOccurrence] when the state has
     * no enabled failed current occurrence.
     */
    public suspend fun removeFailedTrack(): QueueMutationResult =
        sessionOperationMutex.withLock {
            while (true) {
                if (!commandsEnabled.value)
                    return@withLock QueueMutationResult.Rejected(
                        QueueMutationRejection.CommandsDisabled)
                val previous = _state.value
                val current = previous.currentOccurrence
                if (previous.status != PlaybackStatus.Error ||
                    previous.error == null ||
                    current == null) {
                    return@withLock QueueMutationResult.Rejected(
                        QueueMutationRejection.StaleOccurrence)
                }
                val successor = nextTrack(wrap = false)
                val remaining = previous.queue.filterNot { it.id == current.id }
                if (successor != null) {
                    // The prune publishes an engine token no live request owns
                    // so late callbacks from the failed load (still carrying
                    // the error generation) can never mutate the pruned state
                    // before the successor's claim publishes its own token.
                    val published =
                        previous.copy(
                            currentOccurrenceId = null,
                            queue = remaining,
                            positionMillis = 0L,
                            durationMillis = null,
                            error = null,
                            errorGeneration = null,
                            engineGeneration = nextGeneration(),
                            checkpointRevision = reserveCheckpointRevision(),
                        )
                    val committed = selectionGate.withLock {
                        !released && _state.compareAndSet(previous, published)
                    }
                    if (!committed) continue
                    publishRuntimeShuffleOrder(published, successor.id)
                    emitImmediateCheckpoint(
                        published.toSessionSnapshot(),
                        published.checkpointRevision,
                    )
                    loadSelected(successor, autoPlay = true)
                    return@withLock QueueMutationResult.Applied
                }
                // No successor: clear the engine and publish an idle queue
                // retaining every other occurrence. The idle transition
                // claims the exact failed-load generation: it is CAS-published
                // only from a state still carrying that token, so an aborted
                // retry's unused generation allocation can never block the
                // cleanup, and a replacement that already claimed the session
                // supersedes the removal instead of being cleared.
                val recorded =
                    previous.errorGeneration ?: previous.engineGeneration
                // The idle token is claimed from the allocation counter so it
                // can never equal a concurrent replacement's later token.
                val cleanupGeneration = nextGeneration()
                val idle =
                    previous.copy(
                        currentOccurrenceId = null,
                        queue = remaining,
                        status = PlaybackStatus.Idle,
                        positionMillis = 0L,
                        durationMillis = null,
                        error = null,
                        errorGeneration = null,
                        engineGeneration = cleanupGeneration,
                        checkpointRevision = reserveCheckpointRevision(),
                    )
                val committed = selectionGate.withLock {
                    !released && _state.compareAndSet(previous, idle)
                }
                if (!committed) continue
                if (remaining.isEmpty())
                    cancelTimerForEmptyQueue(cleanupGeneration)
                else resetSleepAttenuationForStop(cleanupGeneration)
                selectionGate.withLock {
                    val failedRequest = selectionRequest.value
                    if (failedRequest?.generation == recorded) {
                        failedRequest.job.cancel()
                        if (selectionRequest.value === failedRequest) {
                            selectionRequest.value = null
                        }
                    }
                }
                setPendingAutoplay(false, recorded)
                resetProgressCheckpointKey()
                publishRuntimeShuffleOrder(idle)
                emitImmediateCheckpoint(
                    idle.toSessionSnapshot(), idle.checkpointRevision)
                engineMutex.withLock {
                    cleanupCrossfadeWhileEngineLocked()
                    if (_state.value.engineGeneration == cleanupGeneration) {
                        engine.clear(cleanupGeneration)
                        resetStoppedPlaybackGainWhileEngineLocked(
                            cleanupGeneration)
                    }
                }
                return@withLock QueueMutationResult.Applied
            }
            error("Unreachable queue mutation loop")
        }

    /** Releases controller resources and stops checkpoint delivery. */
    public fun release() {
        val firstRelease = selectionGate.withLock {
            if (released) return@withLock false
            released = true
            commandsEnabled.value = false
            val terminalGeneration = nextGeneration()
            publishState {
                it.copy(
                    engineGeneration = terminalGeneration,
                    status = PlaybackStatus.Stopped,
                    error = null,
                    errorGeneration = null,
                )
            }
            activePlaybackRunGeneration = null
            activePlaybackRunId = null
            cancelGaplessLocked()
            cancelCrossfadeLocked(settleDeferredCompletion = false)
            activeSleepTimer = null
            sleepTimerJob?.cancel()
            sleepTimerJob = null
            timerStopClaim = null
            _sleepTimerState.value = SleepTimerState()
            sleepAttenuation = 1f
            desiredPlaybackGain = 1f
            playbackGainVersion++
            true
        }
        if (!firstRelease) return
        scope.cancel()
        try {
            try {
                engine.listener = null
            } finally {
                engine.release()
            }
        } finally {
            playbackStartedChannel.close()
            checkpointTransport.close()
        }
    }

    /** Enables or disables externally issued playback commands. */
    public override fun setCommandsEnabled(enabled: Boolean) {
        val admitted = selectionGate.withLock {
            if (released) return@withLock false
            commandsEnabled.value = enabled
            true
        }
        if (!admitted) return
        engine.setUserTransportEnabled(enabled)
    }

    /** Returns the current queue and transport state for persistence. */
    public override fun sessionSnapshot(): PlaybackSessionSnapshot =
        _state.value.toSessionSnapshot()

    /** Waits until all previously emitted checkpoints are observed. */
    public override suspend fun awaitCheckpointFence() {
        checkpointTransport.awaitFence()
    }

    /**
     * Restores persisted session state using the currently available [tracks].
     */
    public override suspend fun restoreSession(
        snapshot: PlaybackSessionSnapshot,
        tracks: List<PlayableTrack>,
    ): RevisionedPlaybackSessionSnapshot = sessionOperationMutex.withLock {
        selectionGate.withLock { ensureSessionActiveLocked() }
        cancelSelectionRequest()
        resetProgressCheckpointKey()
        val tracksById = tracks.distinctBy { it.id }.associateBy { it.id }
        val reconciledQueue =
            snapshot.queue.mapNotNull { entry ->
                tracksById[entry.trackId]?.let {
                    QueueOccurrence(entry.occurrenceId, it)
                }
            }
        val restoredCurrent =
            snapshot.currentOccurrenceId?.let { currentId ->
                reconciledQueue.firstOrNull { it.id == currentId }
            } ?: reconciledQueue.firstOrNull()
        val restoredPosition =
            if (restoredCurrent?.id == snapshot.currentOccurrenceId)
                snapshot.positionMillis.coerceAtLeast(0L)
            else 0L
        val base = _state.value
        val generation = nextGeneration()
        val claimed =
            selectionGate.withLock {
                claimPausedSessionState(
                    base,
                    reconciledQueue,
                    restoredCurrent,
                    snapshot.repeatMode,
                    snapshot.shuffleMode,
                    generation,
                )
            } ?: return@withLock revisionedSessionSnapshot()
        publishRuntimeShuffleOrder(claimed)
        if (restoredCurrent == null) {
            cancelTimerForEmptyQueue(generation)
            engineMutex.withLock {
                cleanupCrossfadeWhileEngineLocked()
                if (_state.value.engineGeneration == generation) {
                    engine.clear(generation)
                    resetStoppedPlaybackGainWhileEngineLocked(generation)
                }
            }
            return@withLock completeSessionOperation(generation = generation)
        }
        try {
            engineMutex.withLock {
                cleanupCrossfadeWhileEngineLocked()
                if (!ownsSelection(generation, restoredCurrent.id))
                    return@withLock
                val track = restoredCurrent.track.withLazyArtwork()
                if (!ownsSelection(generation, restoredCurrent.id))
                    return@withLock
                val loaded = engine.loadPaused(track, generation)
                if (!ownsSelection(generation, restoredCurrent.id))
                    return@withLock
                check(loaded.generation == generation)
                applyCurrentPlaybackGainBeforePlay(generation)
                val clamped =
                    loaded.durationMillis?.let {
                        restoredPosition.coerceIn(0L, it)
                    } ?: restoredPosition
                if (!ownsSelection(generation, restoredCurrent.id))
                    return@withLock
                engine.seekTo(clamped)
                if (ownsSelection(generation, restoredCurrent.id))
                    engine.pause()
                mutateIfOwner(generation, advanceRevision = true) { state ->
                    state.copy(
                        status = PlaybackStatus.Paused,
                        positionMillis = clamped,
                        durationMillis =
                            loaded.durationMillis
                                ?: restoredCurrent.track.durationMillis,
                        error = null,
                    )
                }
            }
        } catch (throwable: Throwable) {
            checkSessionLoadFailure(throwable)
            playbackLog.e { throwable.stackTraceToString() }
            // Claim the empty paused fail-safe only while this restore still
            // owns the session token; a concurrent winner must never be
            // cleared or clobbered by the failed restore.
            val fallback = selectionGate.withLock {
                val current = _state.value
                if (current.engineGeneration != generation) {
                    return@withLock null
                }
                claimPausedSessionState(
                    current,
                    emptyList(),
                    null,
                    snapshot.repeatMode,
                    snapshot.shuffleMode,
                    nextGeneration(),
                )
            }
            if (fallback == null) {
                return@withLock revisionedSessionSnapshot()
            }
            cancelTimerForEmptyQueue(fallback.engineGeneration)
            publishRuntimeShuffleOrder(fallback)
            engineMutex.withLock {
                cleanupCrossfadeWhileEngineLocked()
                if (_state.value.engineGeneration ==
                    fallback.engineGeneration) {
                    engine.clear(fallback.engineGeneration)
                    resetStoppedPlaybackGainWhileEngineLocked(
                        fallback.engineGeneration)
                }
            }
            return@withLock selectionGate.withLock {
                ensureSessionActiveLocked()
                if (emitImmediateCheckpointIfOwner(fallback))
                    fallback.toRevisionedSessionSnapshot()
                else _state.value.toRevisionedSessionSnapshot()
            }
        }
        completeSessionOperation(generation = generation)
    }

    /**
     * Removes unavailable tracks and reconciles the active persisted session.
     */
    public override suspend fun reconcileSession(
        tracks: List<PlayableTrack>,
    ): RevisionedPlaybackSessionSnapshot = sessionOperationMutex.withLock {
        selectionGate.withLock { ensureSessionActiveLocked() }
        cancelSelectionRequest()
        resetProgressCheckpointKey()
        val tracksById = tracks.distinctBy { it.id }.associateBy { it.id }
        while (true) {
            val previous = selectionGate.withLock {
                ensureSessionActiveLocked()
                _state.value
            }
            val reconciledQueue =
                previous.queue.mapNotNull { occurrence ->
                    tracksById[occurrence.track.id]?.let {
                        occurrence.copy(track = it)
                    }
                }
            val current =
                previous.currentOccurrenceId?.let { currentId ->
                    reconciledQueue.firstOrNull { it.id == currentId }
                }
            if (current != null) {
                // A surviving Error remains attached to the failed engine
                // session. Clearing it here would remove the recovery UI and
                // invent a generation that no platform load owns.
                if (previous.status == PlaybackStatus.Error) {
                    val published =
                        previous.copy(
                            currentOccurrenceId = current.id,
                            queue = reconciledQueue,
                            checkpointRevision = reserveCheckpointRevision(),
                        )
                    var gainRequest: PlaybackGainRequest? = null
                    val committed = selectionGate.withLock {
                        ensureSessionActiveLocked()
                        if (!_state.compareAndSet(previous, published)) false
                        else {
                            publishRuntimeShuffleOrder(published)
                            revalidateCrossfadeLocked()
                            gainRequest =
                                recomputeDesiredPlaybackGainLocked(
                                    published.engineGeneration)
                            true
                        }
                    }
                    if (!committed) continue
                    gainRequest?.let(::launchPlaybackGain)
                    return@withLock completeSessionOperation(
                        published = published)
                }
                // Loading and Buffering need a real engine rebind. Claim a
                // fresh token before loading so non-cancellable callbacks from
                // displaced session cannot settle or autoplay this state.
                if (previous.status == PlaybackStatus.Loading ||
                    previous.status == PlaybackStatus.Buffering) {
                    if (!loadSelectedFrom(
                        previous,
                        current,
                        autoPlay = false,
                        replacementQueue = reconciledQueue,
                    ))
                        continue
                    return@withLock completeSessionOperation()
                }
                val published =
                    previous.copy(
                        currentOccurrenceId = current.id,
                        queue = reconciledQueue,
                        status = previous.status,
                        error = previous.error,
                        errorGeneration = previous.errorGeneration,
                        engineGeneration = previous.engineGeneration,
                        checkpointRevision = reserveCheckpointRevision(),
                    )
                var gainRequest: PlaybackGainRequest? = null
                val committed = selectionGate.withLock {
                    ensureSessionActiveLocked()
                    if (!_state.compareAndSet(previous, published)) false
                    else {
                        publishRuntimeShuffleOrder(published)
                        revalidateCrossfadeLocked()
                        considerCrossfadeLocked()
                        gainRequest =
                            recomputeDesiredPlaybackGainLocked(
                                published.engineGeneration)
                        true
                    }
                }
                if (!committed) continue
                gainRequest?.let(::launchPlaybackGain)
                return@withLock completeSessionOperation(published = published)
            }
            val replacement = reconciledQueue.firstOrNull()
            if (replacement == null) {
                // No available occurrence survives: clear the engine and
                // publish an empty paused session from the captured state.
                val generation = nextGeneration()
                val cleared =
                    selectionGate.withLock {
                        claimPausedSessionState(
                            previous,
                            emptyList(),
                            null,
                            previous.repeatMode,
                            previous.shuffleMode,
                            generation,
                        )
                    } ?: continue
                cancelTimerForEmptyQueue(generation)
                publishRuntimeShuffleOrder(cleared)
                engineMutex.withLock {
                    cleanupCrossfadeWhileEngineLocked()
                    if (_state.value.engineGeneration == generation) {
                        engine.clear(generation)
                        resetStoppedPlaybackGainWhileEngineLocked(generation)
                    }
                }
                return@withLock completeSessionOperation(
                    generation = generation)
            }
            // A survivor replaces the missing current: claim it paused with a
            // fresh token, then load it; the settle is CAS-gated on that token
            // so a concurrent replacement can never be overwritten or cleared.
            val generation = nextGeneration()
            val claimed =
                selectionGate.withLock {
                    claimPausedSessionState(
                        previous,
                        reconciledQueue,
                        replacement,
                        previous.repeatMode,
                        previous.shuffleMode,
                        generation,
                    )
                } ?: return@withLock revisionedSessionSnapshot()
            publishRuntimeShuffleOrder(claimed, replacement.id)
            try {
                engineMutex.withLock {
                    cleanupCrossfadeWhileEngineLocked()
                    if (!ownsSelection(generation, replacement.id))
                        return@withLock
                    val track = replacement.track.withLazyArtwork()
                    if (!ownsSelection(generation, replacement.id))
                        return@withLock
                    val loaded = engine.loadPaused(track, generation)
                    if (!ownsSelection(generation, replacement.id))
                        return@withLock
                    check(loaded.generation == generation)
                    applyCurrentPlaybackGainBeforePlay(generation)
                    if (!ownsSelection(generation, replacement.id))
                        return@withLock
                    engine.seekTo(0L)
                    if (ownsSelection(generation, replacement.id))
                        engine.pause()
                    mutateIfOwner(generation, advanceRevision = true) { state ->
                        state.copy(
                            status = PlaybackStatus.Paused,
                            positionMillis = 0L,
                            durationMillis =
                                loaded.durationMillis
                                    ?: replacement.track.durationMillis,
                            error = null,
                        )
                    }
                }
            } catch (throwable: Throwable) {
                checkSessionLoadFailure(throwable)
                playbackLog.e { throwable.stackTraceToString() }
                // Publish the empty paused fail-safe only while this reconcile
                // still owns the session token; a concurrent winner must never
                // be cleared or clobbered before the failure propagates.
                val failSafe = selectionGate.withLock {
                    val current = _state.value
                    if (current.engineGeneration != generation) {
                        return@withLock null
                    }
                    claimPausedSessionState(
                        current,
                        emptyList(),
                        null,
                        previous.repeatMode,
                        previous.shuffleMode,
                        nextGeneration(),
                    )
                }
                if (failSafe != null) {
                    cancelTimerForEmptyQueue(failSafe.engineGeneration)
                    publishRuntimeShuffleOrder(failSafe)
                    engineMutex.withLock {
                        cleanupCrossfadeWhileEngineLocked()
                        if (_state.value.engineGeneration ==
                            failSafe.engineGeneration) {
                            engine.clear(failSafe.engineGeneration)
                            resetStoppedPlaybackGainWhileEngineLocked(
                                failSafe.engineGeneration)
                        }
                    }
                }
                selectionGate.withLock {
                    ensureSessionActiveLocked()
                    if (failSafe != null)
                        emitImmediateCheckpointIfOwner(failSafe)
                    throw throwable
                }
            }
            return@withLock completeSessionOperation(generation = generation)
        }
        error("Unreachable reconcile loop")
    }

    /**
     * Begins loading [occurrence] (autoplaying when [autoPlay] is set) and
     * returns true when the selection was admitted. The whole ownership
     * transfer is one critical section under [selectionGate]: request-slot
     * replacement (capturing the displaced request), generation allocation, the
     * Loading state claim that publishes the engine-generation token from the
     * exact captured state, and the job/autoplay ownership handoff. A claim
     * that loses restores the displaced request and cancels only its own lazy
     * Job; a claim that wins cancels the captured displaced request (never a
     * reread) and starts only its own Job. Engine calls happen on the lazy Job
     * outside this lock, so engine re-entrant callbacks can never deadlock the
     * ownership transaction.
     */
    private fun loadSelected(
        occurrence: QueueOccurrence,
        autoPlay: Boolean,
        replacementQueue: List<QueueOccurrence>? = null,
        from: PlaybackState? = null,
        requireCommandsEnabled: Boolean = false,
        requiredPlaybackRunId: Long? = null,
    ): Boolean = selectionGate.withLock {
        if (released) return@withLock false
        if (requireCommandsEnabled && !commandsEnabled.value) {
            return@withLock false
        }
        if (requiredPlaybackRunId != null &&
            (from == null ||
                activePlaybackRunGeneration != from.engineGeneration ||
                activePlaybackRunId != requiredPlaybackRunId))
            return@withLock false
        val displaced = selectionRequest.value
        val generation = nextGeneration()
        val intent = MutableStateFlow(autoPlay)
        // Lazy: nothing runs until the claim wins and starts the Job.
        val job =
            scope.launch(start = CoroutineStart.LAZY) {
                settleLoad(occurrence, generation, intent)
            }
        val request =
            SelectionRequest(
                generation,
                occurrence.id,
                intent,
                job,
            )
        // Request replacement precedes the state claim so a concurrent
        // transaction can always cancel the request it displaces.
        selectionRequest.value = request
        val claimed =
            if (from == null) {
                claimLoading(occurrence, replacementQueue, generation)
            } else {
                claimLoadingFrom(
                    from,
                    occurrence,
                    generation,
                    replacementQueue,
                )
            }
        if (claimed == null) {
            // The claim lost (the occurrence left the queue or the captured
            // prior state moved). Restore the displaced request and cancel
            // only this transaction's own lazy Job.
            selectionRequest.value = displaced
            request.job.cancel()
            return@withLock false
        }
        cancelCrossfadeLocked()
        cancelGaplessLocked()
        resetProgressCheckpointKey()
        publishRuntimeShuffleOrder(claimed, occurrence.id)
        timerStopClaim = null
        setSleepAttenuationLocked(selectionSleepAttenuationLocked(), generation)
            ?.let(::launchPlaybackGain)
        // Ownership transferred: supersede the captured displaced request.
        displaced?.job?.cancel()
        request.job.start()
        true
    }

    /**
     * Selects [occurrence] from the exact captured [PlaybackState]: the claim
     * publishes only when that captured state is still current, so callers that
     * derived a decision from it never commit against a newer state.
     */
    private fun loadSelectedFrom(
        captured: PlaybackState,
        occurrence: QueueOccurrence,
        autoPlay: Boolean,
        replacementQueue: List<QueueOccurrence>? = null,
        requiredPlaybackRunId: Long? = null,
    ): Boolean =
        loadSelected(
            occurrence,
            autoPlay,
            replacementQueue = replacementQueue,
            from = captured,
            requiredPlaybackRunId = requiredPlaybackRunId,
        )

    private fun claimLoadingFrom(
        from: PlaybackState,
        occurrence: QueueOccurrence,
        generation: Long,
        replacementQueue: List<QueueOccurrence>? = null,
    ): PlaybackState? {
        if (from.queue.none { it.id == occurrence.id }) return null
        val updated =
            (if (replacementQueue == null) from
                else from.copy(queue = replacementQueue))
                .copy(
                    currentOccurrenceId = occurrence.id,
                    status = PlaybackStatus.Loading,
                    positionMillis = 0L,
                    durationMillis = occurrence.track.durationMillis,
                    error = null,
                    engineGeneration = generation,
                    checkpointRevision = reserveCheckpointRevision(),
                )
        return if (_state.compareAndSet(from, updated)) updated else null
    }

    /**
     * CAS-publishes the Loading transition for [occurrence] from the exact
     * captured state under [selectionGate], returning the published state or
     * null when the state the transition would originate from no longer
     * contains the occurrence. Retries against benign concurrent writers that
     * are not selection claims (engine callbacks and transport publishes).
     */
    private fun claimLoading(
        occurrence: QueueOccurrence,
        replacementQueue: List<QueueOccurrence>?,
        generation: Long,
    ): PlaybackState? {
        while (true) {
            val previous = _state.value
            if (replacementQueue == null &&
                previous.queue.none { it.id == occurrence.id })
                return null
            val updated =
                (if (replacementQueue == null) previous
                    else previous.copy(queue = replacementQueue))
                    .copy(
                        currentOccurrenceId = occurrence.id,
                        status = PlaybackStatus.Loading,
                        positionMillis = 0L,
                        durationMillis = occurrence.track.durationMillis,
                        error = null,
                        engineGeneration = generation,
                        checkpointRevision = reserveCheckpointRevision(),
                    )
            if (_state.compareAndSet(previous, updated)) return updated
        }
    }

    private suspend fun settleLoad(
        occurrence: QueueOccurrence,
        generation: Long,
        intent: MutableStateFlow<Boolean>,
    ) {
        val trackWithArtwork = occurrence.track.withLazyArtwork()
        runEngineAction(generation) {
            if (!ownsSelection(generation, occurrence.id))
                return@runEngineAction
            val loaded = engine.loadPaused(trackWithArtwork, generation)
            check(loaded.generation == generation)
            // Settle only while this request still owns the state token.
            selectionGate.withLock {
                var settled: PlaybackState? = null
                while (settled == null) {
                    val state = _state.value
                    if (state.engineGeneration != generation ||
                        timerStopClaim?.generation == generation &&
                            state.status == PlaybackStatus.Stopped)
                        return@withLock null
                    val updated =
                        state.copy(
                            status = PlaybackStatus.Paused,
                            durationMillis =
                                loaded.durationMillis ?: state.durationMillis,
                        )
                    if (_state.compareAndSet(state, updated)) settled = updated
                }
                settled
            } ?: return@runEngineAction
            var shouldPlay = false
            selectionGate.withLock {
                val state = _state.value
                if (ownsSelection(state, generation, occurrence.id) &&
                    intent.value) {
                    intent.value = false
                    shouldPlay = true
                }
            }
            // Autoplay after load: engine dispatch happens outside the
            // ownership lock; the decision above was captured atomically.
            if (shouldPlay) {
                val stillPlayable = selectionGate.withLock {
                    ownsSelection(_state.value, generation, occurrence.id) &&
                        _state.value.status != PlaybackStatus.Stopped &&
                        timerStopClaim?.generation != generation
                }
                if (stillPlayable) {
                    applyCurrentPlaybackGainBeforePlay(generation)
                    beginPlaybackRun(generation)?.let { runId ->
                        engine.play(runId)
                        selectionGate.withLock { considerGaplessLocked() }
                    }
                }
            } else applyCurrentPlaybackGainBeforePlay(generation)
        }
    }

    /**
     * Applies [transform] under the ownership lock while the state still
     * carries [generation], returning the applied state or null when a newer
     * request superseded it. Called from engine callbacks and load settlement
     * while the caller may hold the engine mutex; the ownership lock is a leaf
     * lock, so this ordering can never deadlock a selection transaction.
     */
    private fun mutateIfOwner(
        generation: Long,
        advanceRevision: Boolean = false,
        transform: (PlaybackState) -> PlaybackState,
    ): PlaybackState? = selectionGate.withLock {
        while (true) {
            val previous = _state.value
            if (previous.engineGeneration != generation) {
                return@withLock null
            }
            val updated =
                if (advanceRevision) {
                    transform(previous)
                        .copy(checkpointRevision = reserveCheckpointRevision())
                } else {
                    transform(previous)
                }
            if (_state.compareAndSet(previous, updated)) {
                return@withLock updated
            }
        }
        error("Unreachable ownership mutation")
    }

    internal fun ownsSelection(
        generation: Long,
        occurrenceId: String,
    ): Boolean = ownsSelection(_state.value, generation, occurrenceId)

    internal fun ownsSelection(
        state: PlaybackState,
        generation: Long,
        occurrenceId: String,
    ): Boolean =
        state.engineGeneration == generation &&
            state.currentOccurrenceId == occurrenceId

    internal fun nextGeneration(): Long {
        while (true) {
            val previous = activeGeneration.value
            val next = previous + 1L
            if (activeGeneration.compareAndSet(previous, next)) return next
        }
    }

    /**
     * Claims [queue]/[current] and the repeat/shuffle modes as a paused session
     * state carrying [generation], CAS-published from the exact captured
     * [base]. Returns null when a concurrent transition superseded [base], in
     * which case the caller must not apply any engine effect. The caller holds
     * selectionGate so the gain owner changes with the session token.
     */
    private fun claimPausedSessionState(
        base: PlaybackState,
        queue: List<QueueOccurrence>,
        current: QueueOccurrence?,
        repeatMode: RepeatMode,
        shuffleMode: ShuffleMode,
        generation: Long,
    ): PlaybackState? {
        ensureSessionActiveLocked()
        val updated =
            base.copy(
                currentOccurrenceId = current?.id,
                queue = queue,
                status = PlaybackStatus.Paused,
                positionMillis = 0L,
                durationMillis = current?.track?.durationMillis,
                repeatMode = repeatMode,
                shuffleMode = shuffleMode,
                error = null,
                errorGeneration = null,
                engineGeneration = generation,
                checkpointRevision = reserveCheckpointRevision(),
            )
        if (!_state.compareAndSet(base, updated)) return null
        cancelCrossfadeLocked()
        timerStopClaim = null
        if (current != null) {
            setSleepAttenuationLocked(
                    selectionSleepAttenuationLocked(), generation)
                ?.let(::launchPlaybackGain)
        } else {
            // Fence prior gain writes, but restore native unity only after
            // the caller clears the displaced media under the engine mutex.
            sleepAttenuation = 1f
            desiredPlaybackGain = 1f
            desiredPlaybackGainGeneration = generation
            playbackGainVersion++
        }
        return updated
    }

    private fun publishRuntimeShuffleOrder(
        state: PlaybackState,
        currentId: String? = state.currentOccurrenceId
    ) {
        val candidate =
            PlaybackQueueEngine.computeShuffleOrder(
                state = state,
                previousOrder = shuffledOrder.value,
                currentId = currentId,
                shuffleOrderFactory = shuffleOrderFactory,
            )
        while (true) {
            val previous = shuffledOrder.value
            if (previous.revision > candidate.revision) return
            if (shuffledOrder.compareAndSet(previous, candidate)) return
        }
    }

    private fun PlaybackState.upcomingOccurrences(): List<QueueOccurrence> =
        PlaybackQueueEngine.upcomingOccurrences(this)

    private fun applyUpcomingQueueMutation(
        previous: PlaybackState,
        upcoming: List<QueueOccurrence>,
    ): Boolean = selectionGate.withLock {
        if (released) return@withLock false
        val updated =
            previous.copy(
                queue =
                    PlaybackQueueEngine.withReplacedUpcoming(
                        previous, upcoming),
                checkpointRevision = reserveCheckpointRevision(),
            )
        if (!_state.compareAndSet(previous, updated)) return@withLock false
        publishRuntimeShuffleOrder(updated)
        revalidateCrossfadeLocked()
        considerCrossfadeLocked()
        emitImmediateCheckpoint(
            updated.toSessionSnapshot(), updated.checkpointRevision)
        true
    }

    private fun publishState(
        transform: (PlaybackState) -> PlaybackState
    ): PlaybackState {
        while (true) {
            val previous = _state.value
            val updated =
                transform(previous)
                    .copy(checkpointRevision = reserveCheckpointRevision())
            if (_state.compareAndSet(previous, updated)) return updated
        }
    }

    internal fun reserveCheckpointRevision(): Long {
        while (true) {
            val previous = nextCheckpointRevision.value
            val next = previous + 1L
            if (nextCheckpointRevision.compareAndSet(previous, next))
                return next
        }
    }

    internal fun PlaybackState.toSessionSnapshot(): PlaybackSessionSnapshot =
        PlaybackSessionSnapshot(
            queue = queue.map { SessionQueueEntry(it.id, it.track.id) },
            currentOccurrenceId = currentOccurrenceId,
            positionMillis = positionMillis.coerceAtLeast(0L),
            repeatMode = repeatMode,
            shuffleMode = shuffleMode,
        )

    private fun ensureSessionActiveLocked() {
        if (released) throw PlaybackSessionReleasedException()
    }

    private suspend fun checkSessionLoadFailure(failure: Throwable) {
        currentCoroutineContext().ensureActive()
        selectionGate.withLock { ensureSessionActiveLocked() }
        if (failure is CancellationException) throw failure
    }

    private fun revisionedSessionSnapshot(): RevisionedPlaybackSessionSnapshot =
        selectionGate.withLock {
            ensureSessionActiveLocked()
            _state.value.toRevisionedSessionSnapshot()
        }

    private fun completeSessionOperation(
        generation: Long? = null,
        published: PlaybackState? = null,
    ): RevisionedPlaybackSessionSnapshot = selectionGate.withLock {
        ensureSessionActiveLocked()
        val state = published ?: _state.value
        val result = state.toRevisionedSessionSnapshot()
        if (generation == null || state.engineGeneration == generation)
            emitImmediateCheckpoint(result.snapshot, result.revision)
        result
    }

    private fun PlaybackState.toRevisionedSessionSnapshot():
        RevisionedPlaybackSessionSnapshot =
        RevisionedPlaybackSessionSnapshot(
            toSessionSnapshot(), checkpointRevision)

    internal fun emitImmediateCheckpoint(revision: Long? = null) {
        val current = _state.value
        emitImmediateCheckpoint(
            current.toSessionSnapshot(), revision ?: current.checkpointRevision)
    }

    /**
     * Emits [state]'s checkpoint only while that exact state remains current.
     */
    private fun emitImmediateCheckpointIfOwner(state: PlaybackState): Boolean =
        selectionGate.withLock {
            if (_state.value !== state) return@withLock false
            emitImmediateCheckpoint(
                state.toSessionSnapshot(), state.checkpointRevision)
            true
        }

    internal fun emitImmediateCheckpoint(
        snapshot: PlaybackSessionSnapshot,
        revision: Long? = null
    ) {
        selectionGate.withLock {
            if (released) return@withLock
            checkpointTransport.emitImmediate(snapshot, revision)
        }
    }

    private fun emitPositionCheckpoint(position: PlaybackCheckpoint.Position) {
        checkpointTransport.emitPosition(position)
    }

    internal fun resetProgressCheckpointKey() {
        lastProgressCheckpointKey.value = null
    }

    private fun cancelSelectionRequest() {
        selectionGate.withLock {
            selectionRequest.value?.let { request ->
                // Clear the request-owned autoplay intent (the per-request
                // equivalent of the old shared playWhenLoaded=false) so a
                // cancelled load that slips past cancellation can never start
                // playback against a superseding session state.
                request.playWhenLoaded.value = false
                request.job.cancel()
            }
            selectionRequest.value = null
        }
    }

    private fun setPendingAutoplay(
        enabled: Boolean,
        generation: Long? = null,
    ): Boolean = selectionGate.withLock {
        setPendingAutoplayLocked(enabled, generation)
    }

    private fun setPendingAutoplayLocked(
        enabled: Boolean,
        generation: Long? = null,
    ): Boolean {
        val request =
            when {
                generation == null -> selectionRequest.value
                else ->
                    selectionRequest.value?.takeIf {
                        it.generation == generation
                    }
            } ?: return false
        val state = _state.value
        val owned =
            state.status == PlaybackStatus.Loading &&
                ownsSelection(state, request.generation, request.occurrenceId)
        if (owned) {
            request.playWhenLoaded.value = enabled
        }
        return owned
    }

    internal suspend fun PlayableTrack.withLazyArtwork(): PlayableTrack {
        if (artworkBytes != null) return this
        val loadedArtwork =
            withContext(artworkLoaderDispatcher) { artworkLoader(id) }
                ?: return this
        return copy(artworkBytes = loadedArtwork)
    }

    internal fun launchEngineAction(
        errorGeneration: Long,
        action: suspend () -> Unit,
    ) {
        scope.launch {
            runEngineAction(errorGeneration, action)
        }
    }

    internal fun launchNonFatalEngineAction(action: suspend () -> Unit) {
        scope.launch {
            try {
                engineMutex.withLock {
                    cleanupCrossfadeWhileEngineLocked()
                    action()
                }
            } catch (throwable: Throwable) {
                if (throwable is CancellationException) throw throwable
                playbackLog.e { throwable.stackTraceToString() }
            }
        }
    }

    private suspend fun runEngineAction(
        errorGeneration: Long,
        action: suspend () -> Unit,
    ) {
        try {
            engineMutex.withLock {
                cleanupCrossfadeWhileEngineLocked()
                val current = selectionGate.withLock {
                    !released &&
                        _state.value.engineGeneration == errorGeneration
                }
                if (current) action()
            }
        } catch (throwable: Throwable) {
            if (throwable is CancellationException) throw throwable
            playbackLog.e { throwable.stackTraceToString() }
            val failure =
                (throwable as? PlaybackFailureException)?.error
                    ?: PlaybackError(
                        message = "Playback failed",
                        cause =
                            throwable.message ?: throwable::class.simpleName,
                    )
            onPlaybackError(
                errorGeneration,
                failure,
            )
        }
    }

    private fun effectiveOrder(
        state: PlaybackState = _state.value
    ): List<String> =
        PlaybackQueueEngine.effectiveOrder(state, shuffledOrder.value)

    private fun occurrenceById(occurrenceId: String?): QueueOccurrence? =
        _state.value.queue.firstOrNull { it.id == occurrenceId }

    private fun currentEffectiveIndex(
        order: List<String> = effectiveOrder()
    ): Int = order.indexOf(_state.value.currentOccurrenceId)

    private fun nextTrack(wrap: Boolean): QueueOccurrence? =
        PlaybackQueueEngine.nextOccurrence(
            _state.value, shuffledOrder.value, wrap)

    /** Successor of the current occurrence within [state]'s effective order. */
    internal fun nextTrackFrom(
        state: PlaybackState,
        wrap: Boolean,
        currentId: String? = state.currentOccurrenceId,
    ): QueueOccurrence? =
        PlaybackQueueEngine.nextOccurrence(
            state, shuffledOrder.value, wrap, currentId)

    /** Predecessor of the current occurrence within [state]'s order. */
    private fun previousTrackFrom(
        state: PlaybackState,
        wrap: Boolean,
    ): QueueOccurrence? =
        PlaybackQueueEngine.previousOccurrence(state, shuffledOrder.value, wrap)

    /**
     * Returns the current occurrence only while recovery commands are enabled
     * and the latest state reports an error with a structured cause.
     */
    private fun failedCurrentOccurrence(): QueueOccurrence? =
        _state.value
            .takeIf {
                commandsEnabled.value &&
                    it.status == PlaybackStatus.Error &&
                    it.error != null
            }
            ?.currentOccurrence

    /**
     * Publishes the terminal Stopped state and its checkpoint as one critical
     * section under the ownership lock, so a replacement claiming right after
     * the mutation can never receive a stale Stopped checkpoint out of order.
     */
    private fun stopAtCurrentTrackEnd(
        captured: PlaybackState,
        playbackRunId: Long,
    ): Boolean = selectionGate.withLock {
        val generation = captured.engineGeneration
        var published: PlaybackState? = null
        while (published == null) {
            val state = _state.value
            if (state != captured ||
                activePlaybackRunGeneration != generation ||
                activePlaybackRunId != playbackRunId)
                return@withLock false
            val candidate =
                state.copy(
                    status = PlaybackStatus.Stopped,
                    positionMillis =
                        state.durationMillis ?: max(0L, state.positionMillis),
                    error = null,
                    checkpointRevision = reserveCheckpointRevision(),
                )
            if (_state.compareAndSet(state, candidate)) {
                published = candidate
            }
        }
        resetProgressCheckpointKey()
        emitImmediateCheckpoint(
            published.toSessionSnapshot(),
            published.checkpointRevision,
        )
        sleepAttenuation = 1f
        desiredPlaybackGain =
            replayGainFactor(published.currentTrack, replayGainMode)
        desiredPlaybackGainGeneration = generation
        playbackGainVersion++
        true
    }

    /** Applies a status callback only while [generation] owns the state. */
    public override fun onPlaybackStatus(
        generation: Long,
        status: PlaybackStatus
    ) {
        var statusGeneration = generation
        var gainRequest: PlaybackGainRequest? = null
        var metadataRefresh: PlayableTrack? = null
        selectionGate.withLock {
            if (released) return@withLock
            val gapless = gaplessTransition
            if (gapless != null &&
                gapless.started &&
                generation == gapless.incomingGeneration) {
                if (!ownsGaplessLocked(gapless)) {
                    cancelGaplessLocked()
                    return@withLock
                }
                if (status != PlaybackStatus.Playing) return@withLock
                val state = _state.value
                val promoted =
                    state.copy(
                        currentOccurrenceId = gapless.incoming.id,
                        engineGeneration = gapless.incomingGeneration,
                        status = PlaybackStatus.Playing,
                        positionMillis = 0L,
                        durationMillis = gapless.incomingDurationMillis,
                        error = null,
                        errorGeneration = null,
                        checkpointRevision = reserveCheckpointRevision(),
                    )
                if (!_state.compareAndSet(state, promoted)) return@withLock
                gapless.promoted = true
                gaplessTransition = null
                nativeGaplessTransition = null
                activePlaybackRunGeneration = gapless.incomingGeneration
                activePlaybackRunId = gapless.incomingRunId
                lastProgressCheckpointKey.value = null
                emitPlaybackStartedIfNew(promoted)
                emitImmediateCheckpoint(
                    promoted.toSessionSnapshot(), promoted.checkpointRevision)
                gainRequest =
                    recomputeDesiredPlaybackGainLocked(
                        gapless.incomingGeneration, force = true)
                metadataRefresh = promoted.currentTrack
                launchNonFatalEngineAction { crossfadeEngine?.finishGapless() }
                return@withLock
            }
            var transition = crossfadeTransition
            if (transition != null &&
                transition.started &&
                !transition.promoted &&
                generation == transition.incomingGeneration &&
                status == PlaybackStatus.Paused &&
                ownsCrossfadeLocked(transition)) {
                // Native transport already targets incoming after start, but
                // unconfirmed playback still belongs to outgoing authority.
                statusGeneration = transition.outgoingGeneration
                cancelCrossfadeLocked(settleDeferredCompletion = false)
                transition = null
            }
            if (transition != null &&
                transition.started &&
                generation == transition.incomingGeneration &&
                !transition.promoted) {
                if (!ownsCrossfadeLocked(transition)) {
                    cancelCrossfadeLocked()
                    return@withLock
                }
                if (status != PlaybackStatus.Playing) return@withLock
                val state = _state.value
                val promoted =
                    state.copy(
                        currentOccurrenceId = transition.incoming.id,
                        engineGeneration = transition.incomingGeneration,
                        status = PlaybackStatus.Playing,
                        positionMillis = transition.incomingPositionMillis,
                        durationMillis = transition.incomingDurationMillis,
                        error = null,
                        errorGeneration = null,
                        checkpointRevision = reserveCheckpointRevision(),
                    )
                if (!_state.compareAndSet(state, promoted)) return@withLock
                transition.promoted = true
                transition.incomingPositionUpdatedAtMillis =
                    crossfadeRuntime.nowMillis()
                transition.incomingAdvancing = true
                activePlaybackRunGeneration = transition.incomingGeneration
                activePlaybackRunId = transition.incomingRunId
                selectionRequest.value
                    ?.takeIf {
                        it.generation == transition.outgoingGeneration
                    }
                    ?.let { selectionRequest.value = null }
                lastProgressCheckpointKey.value =
                    ProgressCheckpointKey(
                        generation,
                        transition.incoming.id,
                        transition.incomingPositionMillis / 1_000L,
                    )
                emitPlaybackStartedIfNew(promoted)
                emitImmediateCheckpoint(
                    promoted.toSessionSnapshot(), promoted.checkpointRevision)
                gainRequest =
                    recomputeDesiredPlaybackGainLocked(generation, force = true)
                metadataRefresh = promoted.currentTrack
                if (transition.outgoingCompleted) cancelCrossfadeLocked()
                else startCrossfadeTicksLocked(transition)
                return@withLock
            }
            if (timerStopClaim?.generation == statusGeneration &&
                _state.value.status == PlaybackStatus.Stopped)
                return@withLock
            var published: PlaybackState? = null
            while (published == null) {
                val state = _state.value
                if (state.engineGeneration != statusGeneration) return@withLock
                if (state.status == PlaybackStatus.Error &&
                    status != PlaybackStatus.Error)
                    return@withLock
                val updated = state.copy(status = status, error = null)
                if (_state.compareAndSet(state, updated)) {
                    published = updated
                }
            }
            if (transition != null &&
                transition.started &&
                !transition.promoted &&
                statusGeneration == transition.outgoingGeneration &&
                status == PlaybackStatus.Paused) {
                // An async native start may be canceled by the pause. Keeping
                // started=true would prevent both a retry and normal
                // completion.
                cancelCrossfadeLocked(settleDeferredCompletion = false)
                transition = null
            }
            if (transition != null) {
                val now = crossfadeRuntime.nowMillis()
                if (transition.promoted &&
                    statusGeneration == transition.incomingGeneration) {
                    transition.incomingPositionMillis =
                        incomingPositionLocked(transition)
                    transition.incomingPositionUpdatedAtMillis = now
                    transition.incomingAdvancing =
                        status == PlaybackStatus.Playing
                }
                if (!transition.promoted &&
                    statusGeneration == transition.outgoingGeneration ||
                    transition.promoted &&
                        statusGeneration == transition.incomingGeneration) {
                    transition.outgoingPositionMillis =
                        transition.outgoingDurationMillis -
                            outgoingRemainingLocked(transition)
                    transition.outgoingPositionUpdatedAtMillis = now
                    transition.outgoingAdvancing =
                        status == PlaybackStatus.Playing
                }
            }
            emitPlaybackStartedIfNew(checkNotNull(published))
            gainRequest =
                updateCompletionFadeLocked(checkNotNull(published))
                    ?: recomputeDesiredPlaybackGainLocked(statusGeneration)
            if (status == PlaybackStatus.Stopped ||
                status == PlaybackStatus.Error) {
                cancelCrossfadeLocked()
            } else {
                considerCrossfadeLocked()
                if (crossfadeTransition == null) considerGaplessLocked()
            }
            if (statusGeneration == _state.value.engineGeneration &&
                status == PlaybackStatus.Paused) {
                val gapless = gaplessTransition
                if (gapless != null &&
                    generation == gapless.outgoingGeneration &&
                    _state.value.currentOccurrenceId == gapless.outgoing.id) {
                    cancelGaplessLocked()
                }
            }
            if (status == PlaybackStatus.Paused ||
                status == PlaybackStatus.Playing) {
                metadataRefresh = published.currentTrack
            }
        }
        gainRequest?.let(::launchPlaybackGain)
        metadataRefresh?.let { track ->
            launchNonFatalEngineAction {
                val stillCurrent = selectionGate.withLock {
                    val state = _state.value
                    state.engineGeneration == statusGeneration &&
                        state.currentTrack == track
                }
                if (stillCurrent)
                    engine.refreshLoadedMetadata(track, statusGeneration)
            }
        }
    }

    /**
     * Buffers a new actual-playing event after its state claim is committed.
     */
    private fun emitPlaybackStartedIfNew(state: PlaybackState) {
        if (state.status != PlaybackStatus.Playing) return
        val occurrence = state.currentOccurrence ?: return
        val key = PlaybackStartedKey(state.engineGeneration, occurrence.id)
        if (lastPlaybackStartedKey == key) return
        if (playbackStartedChannel
            .trySend(
                PlaybackStarted(
                    key.generation, key.occurrenceId, occurrence.track.id),
            )
            .isSuccess) {
            lastPlaybackStartedKey = key
        }
    }

    /**
     * Applies progress while [generation] owns the state and emits at most one
     * checkpoint per playback second. The apply, the per-second key dedupe and
     * the emission are one critical section under the ownership lock, so a
     * stale or duplicate progress callback can neither mutate a replacement's
     * state nor append a checkpoint after the replacement claimed.
     */
    public override fun onPlaybackProgress(
        generation: Long,
        positionMillis: Long,
        durationMillis: Long?
    ) {
        var gainRequest: PlaybackGainRequest? = null
        selectionGate.withLock {
            if (released) return@withLock
            val transition = crossfadeTransition
            if (transition != null) {
                if (generation == transition.incomingGeneration) {
                    transition.incomingPositionMillis = max(0L, positionMillis)
                    transition.incomingPositionUpdatedAtMillis =
                        crossfadeRuntime.nowMillis()
                    transition.incomingDurationMillis =
                        durationMillis ?: transition.incomingDurationMillis
                    if (!transition.promoted) return@withLock
                } else if (generation == transition.outgoingGeneration) {
                    transition.outgoingPositionMillis = max(0L, positionMillis)
                    transition.outgoingPositionUpdatedAtMillis =
                        crossfadeRuntime.nowMillis()
                    if (transition.promoted) return@withLock
                }
            }
            if (timerStopClaim?.generation == generation &&
                _state.value.status == PlaybackStatus.Stopped)
                return@withLock
            var applied: PlaybackState? = null
            while (applied == null) {
                val state = _state.value
                if (state.engineGeneration != generation) return@withLock
                val candidate =
                    state.copy(
                        positionMillis = max(0L, positionMillis),
                        durationMillis = durationMillis ?: state.durationMillis,
                        checkpointRevision = reserveCheckpointRevision(),
                    )
                if (_state.compareAndSet(state, candidate)) {
                    applied = candidate
                }
            }
            val settled = checkNotNull(applied)
            gainRequest =
                updateCompletionFadeLocked(settled)
                    ?: recomputeDesiredPlaybackGainLocked(generation)
            if (transition?.promoted == true &&
                transition.incomingPositionMillis >= transition.windowMillis) {
                cancelCrossfadeLocked()
            } else {
                considerCrossfadeLocked()
                if (crossfadeTransition == null) considerGaplessLocked()
            }
            val currentId = settled.currentOccurrenceId ?: return@withLock
            if (settled.status != PlaybackStatus.Playing) return@withLock
            val key =
                ProgressCheckpointKey(
                    generation, currentId, max(0L, positionMillis) / 1_000L)
            if (lastProgressCheckpointKey.value == key) return@withLock
            lastProgressCheckpointKey.value = key
            emitPositionCheckpoint(
                PlaybackCheckpoint.Position(
                    generation = key.generation,
                    currentOccurrenceId = key.currentOccurrenceId,
                    positionMillis = max(0L, settled.positionMillis),
                    revision = settled.checkpointRevision,
                ),
            )
        }
        gainRequest?.let(::launchPlaybackGain)
    }

    /**
     * Advances or stops the queue according to the selected repeat mode. Every
     * decision derives from a state that still carries [generation] and is
     * committed from that exact captured state, so a stale completion can
     * neither advance a replacement's queue nor stop its session.
     */
    public override fun onPlaybackCompleted(
        generation: Long,
        playbackRunId: Long
    ) {
        var completionTimerToken: Long? = null
        var gaplessTimerStop: TimerStopRequest? = null
        val consumedByCrossfade = selectionGate.withLock {
            if (released) return@withLock true
            // Cancellation removes the transition before native rollback can
            // run. Duplicate receipts in that gap still belong to the original
            // deferred event, never to a newly armed completion timer.
            if (lastDeferredCompletionGeneration == generation &&
                lastDeferredCompletionRunId == playbackRunId)
                return@withLock true
            val gapless = gaplessTransition
            if (gapless != null &&
                generation == gapless.outgoingGeneration &&
                playbackRunId == gapless.outgoingRunId) {
                if (gapless.outgoingCompleted) return@withLock true
                if (!ownsGaplessLocked(gapless) || !gapless.prepared) {
                    val preparationError = gapless.preparationError
                    if (preparationError == null) cancelGaplessLocked()
                    else {
                        val current = _state.value
                        val timer = activeSleepTimer
                        var timerStop: TimerStopRequest? = null
                        if (timer?.mode == SleepTimerMode.TrackCount &&
                            current.status == PlaybackStatus.Playing &&
                            current.currentOccurrenceId ==
                                gapless.outgoing.id) {
                            val key =
                                SleepTimerCompletionKey(
                                    timer.token,
                                    generation,
                                    gapless.outgoing.id,
                                    playbackRunId,
                                )
                            if (timer.consumedCompletionKey != key) {
                                timer.consumedCompletionKey = key
                                val remaining =
                                    checkNotNull(timer.remainingTracks) - 1
                                timer.remainingTracks = remaining
                                if (remaining == 0) {
                                    timerStop =
                                        claimTimerStopLocked(
                                            timer, current, atTrackEnd = true)
                                } else {
                                    _sleepTimerState.value = timer.toState()
                                    setSleepAttenuationLocked(
                                        1f, generation, force = true)
                                }
                            }
                        }
                        if (timerStop != null) {
                            gaplessTransition = null
                            gapless.preparationJob?.cancel()
                            gaplessTimerStop = timerStop
                            return@withLock true
                        }
                        gaplessTransition = null
                        nativeGaplessTransition = null
                        gapless.preparationJob?.cancel()
                        activePlaybackRunGeneration = null
                        activePlaybackRunId = null
                        val failed =
                            _state.value.copy(
                                currentOccurrenceId = gapless.incoming.id,
                                engineGeneration = gapless.incomingGeneration,
                                status = PlaybackStatus.Error,
                                positionMillis = 0L,
                                durationMillis =
                                    gapless.incoming.track.durationMillis,
                                error = preparationError,
                                errorGeneration = gapless.incomingGeneration,
                                checkpointRevision =
                                    reserveCheckpointRevision(),
                            )
                        _state.value = failed
                        emitImmediateCheckpoint(
                            failed.toSessionSnapshot(),
                            failed.checkpointRevision)
                        return@withLock true
                    }
                } else if (!gapless.started) {
                    val current = _state.value
                    val timer = activeSleepTimer
                    if (timer?.mode == SleepTimerMode.TrackCount &&
                        current.status == PlaybackStatus.Playing &&
                        current.currentOccurrenceId == gapless.outgoing.id) {
                        val key =
                            SleepTimerCompletionKey(
                                timer.token,
                                generation,
                                gapless.outgoing.id,
                                playbackRunId,
                            )
                        if (timer.consumedCompletionKey != key) {
                            timer.consumedCompletionKey = key
                            val remaining =
                                checkNotNull(timer.remainingTracks) - 1
                            timer.remainingTracks = remaining
                            if (remaining == 0) {
                                gaplessTimerStop =
                                    claimTimerStopLocked(
                                        timer, current, atTrackEnd = true)
                                cancelGaplessLocked()
                            } else {
                                _sleepTimerState.value = timer.toState()
                                setSleepAttenuationLocked(
                                    1f, generation, force = true)
                            }
                        }
                    }
                    if (gaplessTimerStop != null) return@withLock true
                    gapless.started = true
                    gapless.outgoingCompleted = true
                    gapless.incomingRunId = ++nextPlaybackRunId
                    launchNonFatalEngineAction {
                        val admitted = selectionGate.withLock {
                            nativeGaplessTransition = gapless
                            gaplessTransition === gapless && gapless.prepared
                        }
                        if (admitted) {
                            val gains =
                                selectionGate.withLock {
                                    _state.value
                                        .takeIf {
                                            gaplessTransition === gapless &&
                                                it.engineGeneration ==
                                                    gapless
                                                        .outgoingGeneration &&
                                                it.currentOccurrenceId ==
                                                    gapless.outgoing.id
                                        }
                                        ?.let {
                                            val attenuation = sleepAttenuation
                                            replayGainFactor(
                                                gapless.outgoing.track,
                                                replayGainMode) * attenuation to
                                                replayGainFactor(
                                                    gapless.incoming.track,
                                                    replayGainMode) *
                                                    attenuation
                                        }
                                } ?: return@launchNonFatalEngineAction
                            try {
                                crossfadeEngine?.setCrossfadeGains(
                                    gains.first.coerceIn(0f, 1f),
                                    gains.second.coerceIn(0f, 1f))
                                crossfadeEngine?.startIncomingGapless(
                                    gapless.incomingRunId,
                                    gapless.incomingGeneration,
                                )
                            } catch (failure: Throwable) {
                                if (failure is CancellationException)
                                    throw failure
                                selectionGate.withLock {
                                    failGaplessPromotionLocked(
                                        gapless,
                                        (failure as? PlaybackFailureException)
                                            ?.error
                                            ?: PlaybackError(
                                                "Playback failed",
                                                failure.message),
                                    )
                                }
                            }
                        }
                    }
                    return@withLock true
                }
            }
            completionTimerToken = activeSleepTimer?.token
            val transition = crossfadeTransition ?: return@withLock false
            if (generation == transition.outgoingGeneration &&
                playbackRunId == transition.outgoingRunId) {
                if (transition.promoted) {
                    cancelCrossfadeLocked()
                    return@withLock true
                }
                if (transition.started) {
                    lastDeferredCompletionGeneration = generation
                    lastDeferredCompletionRunId = playbackRunId
                    transition.outgoingCompleted = true
                    transition.outgoingCompletionTimerToken =
                        completionTimerToken
                    return@withLock true
                }
                // Preparation did not start in time; ordinary outgoing
                // completion still owns traversal and any completion timer.
                cancelCrossfadeLocked()
            } else if (generation == transition.incomingGeneration) {
                if (!transition.promoted) return@withLock true
                if (playbackRunId == transition.incomingRunId)
                    cancelCrossfadeLocked()
            }
            false
        }
        if (gaplessTimerStop != null) {
            runTimerStop(checkNotNull(gaplessTimerStop))
            return
        }
        if (consumedByCrossfade) return
        settlePlaybackCompletion(
            generation, playbackRunId, completionTimerToken)
    }

    internal fun settlePlaybackCompletion(
        generation: Long,
        playbackRunId: Long,
        completionTimerToken: Long?,
        deferredOutgoingOccurrenceId: String? = null,
    ) {
        var admittedCompletion: SleepTimerCompletionKey? = null
        while (true) {
            val state = _state.value
            if (state.engineGeneration != generation ||
                state.status == PlaybackStatus.Stopped)
                return
            var timerStop: TimerStopRequest? = null
            var gainReset: PlaybackGainRequest? = null
            val admitted = selectionGate.withLock {
                if (released) return@withLock false
                val current = _state.value
                if (current.engineGeneration != generation ||
                    current.status == PlaybackStatus.Stopped ||
                    current.currentOccurrenceId != state.currentOccurrenceId)
                    return@withLock false
                if (activePlaybackRunGeneration != generation ||
                    activePlaybackRunId != playbackRunId)
                    return@withLock false
                if (deferredOutgoingOccurrenceId != null &&
                    (current.currentOccurrenceId !=
                        deferredOutgoingOccurrenceId ||
                        current.status != PlaybackStatus.Playing))
                    return@withLock false
                val timer = activeSleepTimer
                // A completion received before a timer was armed cannot be
                // charged to that new timer during deferred rollback.
                if (timer?.mode != SleepTimerMode.TrackCount ||
                    timer.token != completionTimerToken)
                    return@withLock true
                if (current.status != PlaybackStatus.Playing)
                    return@withLock false
                val occurrenceId =
                    current.currentOccurrenceId ?: return@withLock true
                val key =
                    SleepTimerCompletionKey(
                        timer.token, generation, occurrenceId, playbackRunId)
                if (timer.consumedCompletionKey == key) {
                    return@withLock admittedCompletion == key
                }
                if (admittedCompletion != null) return@withLock false
                admittedCompletion = key
                timer.consumedCompletionKey = key
                val remaining = checkNotNull(timer.remainingTracks) - 1
                timer.remainingTracks = remaining
                if (remaining == 0) {
                    timerStop =
                        claimTimerStopLocked(timer, current, atTrackEnd = true)
                } else {
                    _sleepTimerState.value = timer.toState()
                    gainReset =
                        setSleepAttenuationLocked(1f, generation, force = true)
                }
                true
            }
            if (!admitted) return
            if (timerStop != null) {
                runTimerStop(checkNotNull(timerStop))
                return
            }
            gainReset?.let(::launchPlaybackGain)
            val committed =
                when (state.repeatMode) {
                    RepeatMode.RepeatOne -> {
                        val current = state.currentOccurrence
                        if (current == null) {
                            stopAtCurrentTrackEnd(state, playbackRunId)
                        } else if (loadSelectedFrom(
                            state,
                            current,
                            autoPlay = true,
                            requiredPlaybackRunId = playbackRunId)) {
                            emitImmediateCheckpoint()
                            true
                        } else {
                            false
                        }
                    }

                    RepeatMode.RepeatPlaylist -> {
                        val next = nextTrackFrom(state, wrap = true)
                        if (next == null) {
                            stopAtCurrentTrackEnd(state, playbackRunId)
                        } else if (loadSelectedFrom(
                            state,
                            next,
                            autoPlay = true,
                            requiredPlaybackRunId = playbackRunId)) {
                            emitImmediateCheckpoint()
                            true
                        } else {
                            false
                        }
                    }

                    RepeatMode.StopAfterCurrent ->
                        stopAtCurrentTrackEnd(state, playbackRunId)

                    RepeatMode.StopAfterQueue -> {
                        val next = nextTrackFrom(state, wrap = false)
                        if (next == null) {
                            stopAtCurrentTrackEnd(state, playbackRunId)
                        } else if (loadSelectedFrom(
                            state,
                            next,
                            autoPlay = true,
                            requiredPlaybackRunId = playbackRunId)) {
                            emitImmediateCheckpoint()
                            true
                        } else {
                            false
                        }
                    }
                }
            if (committed) return
            // The claim or stop lost to a benign concurrent writer; re-derive
            // from the latest state. A superseding claim exits at the top.
        }
    }

    /** Publishes an engine error only while [generation] owns the state. */
    public override fun onPlaybackError(
        generation: Long,
        error: PlaybackError
    ) {
        selectionGate.withLock {
            if (released) return@withLock
            val gapless = gaplessTransition
            if (gapless != null &&
                generation == gapless.incomingGeneration &&
                gapless.started &&
                !gapless.promoted) {
                failGaplessPromotionLocked(gapless, error)
                return@withLock
            }
            val transition = crossfadeTransition
            if (transition != null &&
                generation == transition.incomingGeneration &&
                !transition.promoted) {
                cancelCrossfadeLocked()
                return@withLock
            }
            if (transition != null &&
                (generation == transition.incomingGeneration ||
                    generation == transition.outgoingGeneration)) {
                cancelCrossfadeLocked()
            }
            if (timerStopClaim?.generation == generation &&
                _state.value.status == PlaybackStatus.Stopped)
                return@withLock
            if (activePlaybackRunGeneration == generation)
                activePlaybackRunId = null
            _state.update { state ->
                if (state.engineGeneration == generation) {
                    state.copy(
                        status = PlaybackStatus.Error,
                        error = error,
                        errorGeneration = generation,
                    )
                } else {
                    state
                }
            }
        }
    }

    private fun failGaplessPromotionLocked(
        transition: GaplessTransition,
        error: PlaybackError,
    ) {
        if (gaplessTransition !== transition ||
            !_state.value.let {
                it.engineGeneration == transition.outgoingGeneration &&
                    it.currentOccurrenceId == transition.outgoing.id
            })
            return
        gaplessTransition = null
        nativeGaplessTransition = null
        transition.promoted = true
        activePlaybackRunGeneration = null
        activePlaybackRunId = null
        val previous = _state.value
        val published =
            previous.copy(
                currentOccurrenceId = transition.incoming.id,
                engineGeneration = transition.incomingGeneration,
                status = PlaybackStatus.Error,
                positionMillis = 0L,
                durationMillis = transition.incomingDurationMillis,
                error = error,
                errorGeneration = transition.incomingGeneration,
                checkpointRevision = reserveCheckpointRevision(),
            )
        _state.value = published
        resetProgressCheckpointKey()
        emitImmediateCheckpoint(
            published.toSessionSnapshot(), published.checkpointRevision)
        launchNonFatalEngineAction { crossfadeEngine?.cancelPreparedIncoming() }
    }

    /**
     * Handles an engine request to advance the active queue. The skip derives
     * from a state that still carries [generation] and is committed from that
     * exact captured state, so a stale transport request can never advance a
     * replacement's queue.
     */
    public override fun onSkipToNext(generation: Long) {
        skipOwner(generation, previous = false)
    }

    /** Handles an engine request to return to the previous occurrence. */
    public override fun onSkipToPrevious(generation: Long) {
        skipOwner(generation, previous = true)
    }

    /** Routes external Play through controller-owned playback-run admission. */
    public override fun onPlayRequested(generation: Long) {
        playOwner(generation)
    }

    /** Routes external Pause through the canonical transport command. */
    public override fun onPauseRequested(generation: Long) {
        pauseOwner(generation)
    }

    /** Routes external Stop through the canonical transport command. */
    public override fun onStopRequested(generation: Long) {
        stopOwner(generation)
    }

    /** Routes external seek through the controller's bounded position. */
    public override fun onSeekRequested(
        generation: Long,
        positionMillis: Long
    ) {
        seekOwner(positionMillis, generation)
    }

    private fun transportOwnerLocked(generation: Long? = null): PlaybackState? {
        if (released || !commandsEnabled.value) return null
        val state = _state.value
        if (generation == null || state.engineGeneration == generation)
            return state
        val transition = crossfadeTransition ?: return null
        if (transition.started &&
            !transition.promoted &&
            generation == transition.incomingGeneration &&
            activePlaybackRunGeneration == transition.outgoingGeneration &&
            activePlaybackRunId == transition.outgoingRunId &&
            ownsCrossfadeLocked(transition))
            return state
        return null
    }

    private fun skipOwner(generation: Long, previous: Boolean): Boolean {
        val ownedGeneration =
            selectionGate.withLock {
                val owner =
                    transportOwnerLocked(generation) ?: return@withLock null
                cancelCrossfadeLocked(settleDeferredCompletion = false)
                owner.engineGeneration
            } ?: return false
        while (true) {
            if (!commandsEnabled.value) return false
            val state = _state.value
            if (state.engineGeneration != ownedGeneration) return false
            val wrap = state.repeatMode == RepeatMode.RepeatPlaylist
            val target =
                if (previous) {
                    previousTrackFrom(state, wrap)
                } else {
                    nextTrackFrom(state, wrap)
                }
            if (target == null) return false
            if (loadSelected(
                target,
                autoPlay = true,
                from = state,
                requireCommandsEnabled = true,
            )) {
                emitImmediateCheckpoint()
                return true
            }
            // The claim lost to a benign writer; re-derive from the latest
            // state. A superseding claim exits at the top of the loop.
        }
    }

    private fun freshOccurrenceId(): String {
        while (true) {
            val previous = nextOccurrenceNumber.value
            val next = previous + 1L
            if (nextOccurrenceNumber.compareAndSet(previous, next)) {
                return "queue-$occurrenceNamespace-$next"
            }
        }
    }
}
