package com.eterocell.rhythhaus

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow

internal data class RevisionedShuffleOrder(
    internal val revision: Long = 0L,
    internal val sourceQueueIds: List<String> = emptyList(),
    internal val shuffleMode: ShuffleMode = ShuffleMode.Off,
    internal val occurrenceIds: List<String> = emptyList(),
)

internal data class SelectionRequest(
    val generation: Long,
    val occurrenceId: String,
    val playWhenLoaded: MutableStateFlow<Boolean>,
    val job: Job,
)

internal data class PlaybackStartedKey(
    val generation: Long,
    val occurrenceId: String,
)

/** Identifies one progress checkpoint within an active playback generation. */
internal data class ProgressCheckpointKey(
    val generation: Long,
    val currentOccurrenceId: String,
    val secondBucket: Long,
)

internal data class SleepTimerCompletionKey(
    val token: Long,
    val generation: Long,
    val occurrenceId: String,
    val playbackRunId: Long,
)

internal data class ArmedSleepTimer(
    val token: Long,
    val mode: SleepTimerMode,
    val deadlineMillis: Long? = null,
    var remainingTracks: Int? = null,
    val fadeEnabled: Boolean,
    var lastPublishedRemainingMillis: Long? = null,
    var consumedCompletionKey: SleepTimerCompletionKey? = null,
)

internal data class TimerStopClaim(
    val token: Long,
    val generation: Long,
)

internal data class PlaybackGainRequest(
    val version: Long,
    val generation: Long?,
    val gain: Float,
    val crossfadeToken: Long? = null,
    val outgoingGain: Float? = null,
)

internal data class CrossfadeAttemptKey(
    val generation: Long,
    val playbackRunId: Long,
    val successorId: String,
)

internal class CrossfadeTransition(
    val outgoing: QueueOccurrence,
    val outgoingGeneration: Long,
    var outgoingRunId: Long,
    val incoming: QueueOccurrence,
    val incomingGeneration: Long,
    val outgoingDurationMillis: Long,
    var outgoingPositionMillis: Long,
    var outgoingPositionUpdatedAtMillis: Long,
) {
    var incomingDurationMillis: Long? = null
    var incomingRunId: Long = 0L
    var incomingPositionMillis: Long = 0L
    var incomingPositionUpdatedAtMillis: Long = 0L
    var outgoingAdvancing: Boolean = true
    var incomingAdvancing: Boolean = false
    var prepared: Boolean = false
    var started: Boolean = false
    var promoted: Boolean = false
    var outgoingCompleted: Boolean = false
    var outgoingCompletionTimerToken: Long? = null
    var windowMillis: Long = 0L
    var preparationJob: Job? = null
    var tickJob: Job? = null
}

internal class GaplessTransition(
    val outgoing: QueueOccurrence,
    val outgoingGeneration: Long,
    val outgoingRunId: Long,
    val incoming: QueueOccurrence,
    val incomingGeneration: Long,
) {
    var incomingDurationMillis: Long? = null
    var preparationError: PlaybackError? = null
    var prepared: Boolean = false
    var preparationJob: Job? = null
    var started: Boolean = false
    var promoted: Boolean = false
    var incomingRunId: Long = 0L
    var outgoingCompleted: Boolean = false
}

internal const val gaplessLeadWindowMillis: Long = 2_000L

internal data class TimerStopRequest(
    val token: Long,
    val generation: Long,
    val positionAtTrackEnd: Boolean,
)

internal data class TimedTimerWakeup(
    val delayMillis: Long,
    val gainRequest: PlaybackGainRequest?,
    val stopRequest: TimerStopRequest?,
)

/**
 * Blocking mutual-exclusion lock for the selection-request ownership
 * transaction. Common controller code runs request replacement, generation
 * allocation, state claims and callback/settlement mutation inside [withLock];
 * each platform supplies a real blocking mutex (JVM monitor, Foundation
 * [platform.Foundation.NSLock]) because the common stdlib offers no portable
 * `synchronized` on every target.
 */
internal expect class OwnershipLock() {
    fun <T> withLock(block: () -> T): T
}

/**
 * Receives lifecycle and transport callbacks from a platform playback engine.
 */
