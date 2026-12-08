package com.eterocell.rhythhaus

/**
 * Pure, lock-free queue ordering, traversal, and upcoming-slice helpers used by
 * [PlaybackController].
 */
internal object PlaybackQueueEngine {
    /**
     * Resolves the effective occurrence traversal order for [state], consulting
     * [shuffledOrder] only when it matches [state]'s queue and shuffle mode.
     */
    fun effectiveOrder(
        state: PlaybackState,
        shuffledOrder: RevisionedShuffleOrder,
    ): List<String> =
        when (state.shuffleMode) {
            ShuffleMode.Off -> state.queue.map { it.id }
            ShuffleMode.On ->
                shuffledOrder
                    .takeIf {
                        it.revision <= state.checkpointRevision &&
                            it.sourceQueueIds ==
                                state.queue.map { occurrence ->
                                    occurrence.id
                                } &&
                            it.shuffleMode == state.shuffleMode
                    }
                    ?.occurrenceIds
                    ?.ifEmpty { state.queue.map { it.id } }
                    ?: state.queue.map { it.id }
        }

    /**
     * Computes the next [RevisionedShuffleOrder] candidate for [state] using
     * [shuffleOrderFactory] when shuffle is enabled and the queue or mode
     * changed.
     */
    fun computeShuffleOrder(
        state: PlaybackState,
        previousOrder: RevisionedShuffleOrder,
        currentId: String?,
        shuffleOrderFactory: (List<String>, String?) -> List<String>,
    ): RevisionedShuffleOrder {
        val sourceQueueIds = state.queue.map { it.id }
        val occurrenceIds =
            if (previousOrder.sourceQueueIds == sourceQueueIds &&
                previousOrder.shuffleMode == state.shuffleMode) {
                previousOrder.occurrenceIds
            } else if (state.shuffleMode == ShuffleMode.On) {
                val generated =
                    shuffleOrderFactory(sourceQueueIds, currentId)
                        .filter { id -> id in sourceQueueIds }
                        .distinct()
                generated + sourceQueueIds.filterNot { it in generated }
            } else {
                emptyList()
            }
        return RevisionedShuffleOrder(
            revision = state.checkpointRevision,
            sourceQueueIds = sourceQueueIds,
            shuffleMode = state.shuffleMode,
            occurrenceIds = occurrenceIds,
        )
    }

    /** Returns the successor of [currentId] in [state]'s effective order. */
    fun nextOccurrence(
        state: PlaybackState,
        shuffledOrder: RevisionedShuffleOrder,
        wrap: Boolean,
        currentId: String? = state.currentOccurrenceId,
    ): QueueOccurrence? {
        val order = effectiveOrder(state, shuffledOrder)
        if (order.isEmpty()) return null
        val currentIndex = order.indexOf(currentId)
        if (currentIndex < 0) return null
        val nextId =
            order.getOrNull(currentIndex + 1)
                ?: if (wrap) order.firstOrNull() else null
        return state.queue.firstOrNull { it.id == nextId }
    }

    /** Returns the predecessor of [state.currentOccurrenceId] in order. */
    fun previousOccurrence(
        state: PlaybackState,
        shuffledOrder: RevisionedShuffleOrder,
        wrap: Boolean,
    ): QueueOccurrence? {
        val order = effectiveOrder(state, shuffledOrder)
        if (order.isEmpty()) return null
        val currentIndex = order.indexOf(state.currentOccurrenceId)
        if (currentIndex < 0) return null
        val previousId =
            order.getOrNull(currentIndex - 1)
                ?: if (wrap) order.lastOrNull() else null
        return state.queue.firstOrNull { it.id == previousId }
    }

    /** Returns every occurrence after [PlaybackState.currentOccurrenceId]. */
    fun upcomingOccurrences(state: PlaybackState): List<QueueOccurrence> {
        val currentIndex =
            state.queue.indexOfFirst { it.id == state.currentOccurrenceId }
        return if (currentIndex < 0) state.queue
        else state.queue.drop(currentIndex + 1)
    }

    /**
     * Rebuilds the full queue keeping played + current occurrences intact and
     * replacing the upcoming tail with [upcoming].
     */
    fun withReplacedUpcoming(
        state: PlaybackState,
        upcoming: List<QueueOccurrence>,
    ): List<QueueOccurrence> {
        val currentIndex =
            state.queue.indexOfFirst { it.id == state.currentOccurrenceId }
        val preserved =
            if (currentIndex < 0) emptyList()
            else state.queue.take(currentIndex + 1)
        return preserved + upcoming
    }

    /** Default randomized shuffle order pinning [currentId] at index 0. */
    fun defaultShuffleOrder(
        ids: List<String>,
        currentId: String?,
    ): List<String> {
        if (ids.size <= 1) return ids
        val shuffled = ids.shuffled()
        if (currentId == null || currentId !in shuffled) return shuffled
        return listOf(currentId) + shuffled.filterNot { it == currentId }
    }
}
