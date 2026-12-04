package com.eterocell.rhythhaus.playback

import com.eterocell.rhythhaus.ReplayGainMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Authoritative Settings projection, independent of an in-flight requested
 * mode.
 */
public data class ReplayGainPreferenceState(
    /** Last restored or successfully saved mode. */
    public val selectedMode: ReplayGainMode = ReplayGainMode.Off,
    /**
     * Excludes Settings input during startup restoration and an admitted write.
     */
    public val isBusy: Boolean = true,
    /** A recoverable save error; Settings owns its localized presentation. */
    public val saveFailed: Boolean = false,
)

/**
 * Shared's single owner of persisted normalization and controller publication.
 *
 * Call [restore] at startup, observe [state] for Settings, and route selections
 * through [select]. [applyMode] is the controller's non-suspending mode
 * callback. Initial restoration is cancellable. Once the write starts,
 * cancellation waits for persistence and publication to settle before propagating. Never
 * also collect the store into the controller, which would bypass this
 * accepted-state boundary.
 */
public class ReplayGainPreferenceOwner(
    private val store: ReplayGainPreferenceStore,
    private val applyMode: (ReplayGainMode) -> Unit,
) {
    private val gate = Mutex()
    private val mutableState = MutableStateFlow(ReplayGainPreferenceState())
    private var restored = false

    /** Accepted mode and recoverable UI status, never an optimistic request. */
    public val state: StateFlow<ReplayGainPreferenceState> =
        mutableState.asStateFlow()

    /**
     * Restores once; a late startup call cannot overwrite a newer selection.
     */
    public suspend fun restore() {
        var admitted = false
        try {
            gate.withLock {
                admitted = true
                try {
                    // A restore re-presents the accepted state, so a stale
                    // save failure from an earlier session is cleared.
                    restoreLocked()
                    mutableState.value =
                        mutableState.value.copy(saveFailed = false)
                } finally {
                    mutableState.value =
                        mutableState.value.copy(isBusy = false)
                }
            }
        } catch (failure: CancellationException) {
            // Cancelled while waiting for admission: the busy default must not
            // latch, or Settings input stays disabled forever.
            if (!admitted) {
                mutableState.value = mutableState.value.copy(isBusy = false)
            }
            throw failure
        }
        currentCoroutineContext().ensureActive()
    }

    /**
     * Saves serially, accepting and applying only a successful durable write.
     */
    public suspend fun select(mode: ReplayGainMode) {
        gate.withLock {
            try {
                restoreLocked()
                currentCoroutineContext().ensureActive()
                withContext(NonCancellable) {
                    mutableState.value =
                        mutableState.value.copy(
                            isBusy = true, saveFailed = false)
                    try {
                        store.setSelectedMode(mode)
                    } catch (failure: CancellationException) {
                        throw failure
                    } catch (_: Exception) {
                        mutableState.value =
                            mutableState.value.copy(saveFailed = true)
                        return@withContext
                    }
                    publishLocked(mode)
                }
            } finally {
                mutableState.value = mutableState.value.copy(isBusy = false)
            }
        }
        currentCoroutineContext().ensureActive()
    }

    private suspend fun restoreLocked() {
        if (restored) return
        val storedMode =
            try {
                store.selectedMode.first()
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                null
            }
        currentCoroutineContext().ensureActive()
        // A transient read failure must not make the fallback permanent.
        if (storedMode != null) restored = true
        publishLocked(storedMode ?: ReplayGainMode.Off)
    }

    private fun publishLocked(mode: ReplayGainMode) {
        // Commit the durably accepted value to state before the external
        // callback runs: the callback is caller-supplied and may throw, and a
        // throw must not leave state disagreeing with the store.
        mutableState.value =
            mutableState.value.copy(selectedMode = mode, saveFailed = false)
        applyMode(mode)
    }
}
