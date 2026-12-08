package com.eterocell.rhythhaus

/** Represents the current lifecycle state of a playback request. */
public enum class PlaybackStatus {
    /** No media is selected for playback. */
    Idle,
    /** The selected media is being prepared by the engine. */
    Loading,
    /** The engine is waiting for playable media data. */
    Buffering,
    /** Media is advancing at the current playback position. */
    Playing,
    /** Media is loaded but not advancing. */
    Paused,
    /** Playback was stopped and its position reset. */
    Stopped,
    /** The most recent engine operation failed. */
    Error,
}

/** Selects how playback advances when a track completes. */
public enum class RepeatMode {
    /** Restarts the selected occurrence after it completes. */
    RepeatOne,
    /** Continues from the first occurrence after the queue ends. */
    RepeatPlaylist,
    /** Stops when the selected occurrence completes. */
    StopAfterCurrent,
    /** Continues through upcoming occurrences, then stops. */
    StopAfterQueue,
}

/** Selects whether queue traversal preserves insertion order. */
public enum class ShuffleMode {
    /** Traverses occurrences in their queue order. */
    Off,
    /** Traverses occurrences using the generated shuffled order. */
    On,
}

/** Classifies a playback failure so callers can offer recovery actions. */
public enum class PlaybackFailureKind {
    /** The underlying media file can no longer be located. */
    MissingFile,
    /** Access to the media file was lost after it was located. */
    AccessLost,
    /** The media format is not supported by the active engine. */
    UnsupportedFormat,
    /** The decoder failed while preparing or decoding the media. */
    DecoderFailure,
    /** The failure does not map to a specific recoverable category. */
    Unknown,
}

/** Describes an error reported while loading or playing audio. */
public data class PlaybackError(
    /** User-visible summary of the playback failure. */
    public val message: String,
    /** Optional underlying failure detail. */
    public val cause: String? = null,
    /** Failure category that gates recovery actions. */
    public val kind: PlaybackFailureKind = PlaybackFailureKind.Unknown,
)

/**
 * Thrown by engines to carry a structured [PlaybackError] to the controller.
 */
public class PlaybackFailureException(
    /** Structured failure transported across the engine boundary. */
    public val error: PlaybackError,
) : IllegalStateException(error.message)

/** Result of a queue mutation. */
public sealed interface QueueMutationResult {
    /** Indicates that the mutation was applied. */
    public data object Applied : QueueMutationResult

    /** Indicates that the mutation was rejected. */
    public data class Rejected(
        /** Rejection reason. */
        public val reason: QueueMutationRejection,
    ) : QueueMutationResult
}

/** Explains why a requested queue mutation could not be applied. */
public enum class QueueMutationRejection {
    /** The selected occurrence cannot be moved or removed. */
    CurrentOccurrence,
    /** The requested occurrence is no longer in the upcoming queue. */
    StaleOccurrence,
    /** The requested destination is outside the upcoming queue. */
    InvalidTargetIndex,
    /** Session coordination has temporarily disabled mutations. */
    CommandsDisabled,
}

/** Immutable state published by [PlaybackController]. */
public data class PlaybackState(
    /** Identifier of the selected queue occurrence, when any. */
    public val currentOccurrenceId: String? = null,
    /** Ordered queue including duplicate track occurrences. */
    public val queue: List<QueueOccurrence> = emptyList(),
    /** Lifecycle state reported by the platform engine. */
    public val status: PlaybackStatus = PlaybackStatus.Idle,
    /** Current playback position in milliseconds. */
    public val positionMillis: Long = 0L,
    /** Known media duration in milliseconds, when available. */
    public val durationMillis: Long? = null,
    /** Completion behavior selected for the active queue. */
    public val repeatMode: RepeatMode = RepeatMode.StopAfterQueue,
    /** Queue traversal behavior selected for the active queue. */
    public val shuffleMode: ShuffleMode = ShuffleMode.Off,
    /** Most recent playback error, cleared after a successful state change. */
    public val error: PlaybackError? = null,
    internal val checkpointRevision: Long = 0L,
    /**
     * Generation that produced the current [error], recorded atomically with
     * its publication so queue-only recovery can bind engine cleanup to the
     * exact failed load instead of a concurrently advanced active generation.
     */
    internal val errorGeneration: Long? = null,
    /** Generation token owned by the current engine selection. */
    internal val engineGeneration: Long = 0L,
) {
    /**
     * Identity of the current engine selection; stable across progress updates.
     */
    public val selectionGeneration: Long
        get() = engineGeneration

    /** Selected queue occurrence, when its identifier resolves in [queue]. */
    public val currentOccurrence: QueueOccurrence?
        get() = queue.firstOrNull { it.id == currentOccurrenceId }

    /** Track for [currentOccurrence], when one is selected. */
    public val currentTrack: PlayableTrack?
        get() = currentOccurrence?.track

    /** Whether the selected state can accept a play request. */
    public val canPlay: Boolean =
        currentTrack != null &&
            status != PlaybackStatus.Loading &&
            status != PlaybackStatus.Buffering
    /** Whether the engine has reported active playback. */
    public val isPlaying: Boolean = status == PlaybackStatus.Playing
    /** Normalized progress from zero to one when a duration is known. */
    public val progressFraction: Float
        get() {
            val duration = durationMillis ?: return 0f
            if (duration <= 0L) return 0f
            return (positionMillis.coerceIn(0L, duration).toFloat() /
                    duration.toFloat())
                .coerceIn(0f, 1f)
        }
}

/** Records an occurrence whose generation reached actual playback. */
public data class PlaybackStarted(
    /** Generation that owns the playing occurrence. */
    public val generation: Long,
    /** Queue occurrence that reached actual playback. */
    public val occurrenceId: String,
    /** Track assigned to [occurrenceId]. */
    public val trackId: String,
)
