package com.eterocell.rhythhaus.playback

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

public data class GaplessPreferenceState(
    public val selectedMode: GaplessPlaybackMode = GaplessPlaybackMode.Off,
    public val isBusy: Boolean = true,
    public val saveFailed: Boolean = false,
)

public class GaplessPreferenceOwner(
    private val store: GaplessPreferenceStore,
    private val applyMode: (GaplessPlaybackMode) -> Unit,
) {
    private val gate = Mutex()
    private val mutableState = MutableStateFlow(GaplessPreferenceState())
    private var restored = false
    public val state: StateFlow<GaplessPreferenceState> =
        mutableState.asStateFlow()

    public suspend fun restore() {
        var admitted = false
        try {
            gate.withLock {
                admitted = true
                withContext(NonCancellable) {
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

    public suspend fun select(mode: GaplessPlaybackMode) {
        gate.withLock {
            withContext(NonCancellable) {
                try {
                    restoreLocked()
                    mutableState.value =
                        mutableState.value.copy(
                            isBusy = true, saveFailed = false)
                    try {
                        store.setMode(mode)
                    } catch (failure: CancellationException) {
                        throw failure
                    } catch (_: Exception) {
                        mutableState.value =
                            mutableState.value.copy(saveFailed = true)
                        return@withContext
                    }
                    publish(mode)
                } finally {
                    mutableState.value = mutableState.value.copy(isBusy = false)
                }
            }
        }
        currentCoroutineContext().ensureActive()
    }

    private suspend fun restoreLocked() {
        if (restored) return
        val mode =
            try {
                // Mark the restore complete only on a successful read: a
                // transient store failure must not make the fallback permanent
                // for the whole process, dropping the persisted preference.
                store.readMode().also { restored = true }
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                GaplessPlaybackMode.Off
            }
        publish(mode)
    }

    private fun publish(mode: GaplessPlaybackMode) {
        // Commit the durably accepted value to state before the external
        // callback runs: the callback is caller-supplied and may throw, and a
        // throw must not leave state disagreeing with the store.
        mutableState.value =
            mutableState.value.copy(selectedMode = mode, saveFailed = false)
        applyMode(mode)
    }
}
