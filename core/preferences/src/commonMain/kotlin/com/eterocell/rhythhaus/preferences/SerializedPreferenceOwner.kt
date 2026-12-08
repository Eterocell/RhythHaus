package com.eterocell.rhythhaus.preferences

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Authoritative projection of a serialized persisted preference, independent of
 * any unaccepted in-flight selection request.
 */
public data class SerializedPreferenceState<T>(
    /** Last restored or durably saved preference value. */
    public val selected: T,
    /**
     * Excludes UI input while startup restoration or an admitted write runs.
     */
    public val isBusy: Boolean = true,
    /**
     * Indicates a recoverable persistence failure on the last write attempt.
     */
    public val saveFailed: Boolean = false,
)

/**
 * Single serialized owner for a durable preference value and its runtime
 * consumer callback.
 *
 * Call [restore] at startup, observe [state] in UI, and route mutations through
 * [select]. Once a write is admitted, cancellation waits for persistence and
 * publication to settle before propagating.
 */
public class SerializedPreferenceOwner<T>(
    private val defaultValue: T,
    private val readValue: suspend () -> T,
    private val writeValue: suspend (T) -> Unit,
    private val applyValue: (T) -> Unit,
    private val nonCancellableRestore: Boolean = true,
    private val onStateChanged: (SerializedPreferenceState<T>) -> Unit = {},
) {
    private val gate = Mutex()
    private val mutableState =
        MutableStateFlow(SerializedPreferenceState(selected = defaultValue))
    private var restored = false

    /** Accepted value and recoverable status, never an optimistic request. */
    public val state: StateFlow<SerializedPreferenceState<T>> =
        mutableState.asStateFlow()

    private fun updateState(
        transform:
            (SerializedPreferenceState<T>) -> SerializedPreferenceState<T>,
    ) {
        val next = transform(mutableState.value)
        mutableState.value = next
        onStateChanged(next)
    }

    /**
     * Restores once; a late startup call cannot overwrite a newer selection.
     */
    public suspend fun restore() {
        var admitted = false
        try {
            gate.withLock {
                admitted = true
                if (nonCancellableRestore) {
                    withContext(NonCancellable) {
                        restoreAdmittedLocked()
                    }
                } else {
                    restoreAdmittedLocked()
                }
            }
        } catch (failure: CancellationException) {
            if (!admitted) {
                updateState { it.copy(isBusy = false) }
            }
            throw failure
        }
        currentCoroutineContext().ensureActive()
    }

    /**
     * Saves serially, accepting and applying only a successful durable write.
     */
    public suspend fun select(value: T) {
        gate.withLock {
            if (nonCancellableRestore) {
                withContext(NonCancellable) {
                    try {
                        restoreLocked()
                        persistAndPublishLocked(value)
                    } finally {
                        updateState { it.copy(isBusy = false) }
                    }
                }
            } else {
                try {
                    restoreLocked()
                    currentCoroutineContext().ensureActive()
                    withContext(NonCancellable) {
                        persistAndPublishLocked(value)
                    }
                } finally {
                    updateState { it.copy(isBusy = false) }
                }
            }
        }
        currentCoroutineContext().ensureActive()
    }

    private suspend fun restoreAdmittedLocked() {
        try {
            restoreLocked()
            updateState { it.copy(saveFailed = false) }
        } finally {
            updateState { it.copy(isBusy = false) }
        }
    }

    private suspend fun persistAndPublishLocked(value: T) {
        updateState { it.copy(isBusy = true, saveFailed = false) }
        try {
            writeValue(value)
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            updateState { it.copy(saveFailed = true) }
            return
        }
        publishLocked(value)
    }

    private suspend fun restoreLocked() {
        if (restored) return
        val loaded =
            try {
                readValue().also { restored = true }
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                null
            }
        if (!nonCancellableRestore) {
            currentCoroutineContext().ensureActive()
        }
        publishLocked(loaded ?: defaultValue)
    }

    private fun publishLocked(value: T) {
        // Commit the durably accepted value to state before the external
        // callback runs so a throwing callback cannot leave state disagreeing
        // with the store.
        updateState { it.copy(selected = value, saveFailed = false) }
        applyValue(value)
    }
}
