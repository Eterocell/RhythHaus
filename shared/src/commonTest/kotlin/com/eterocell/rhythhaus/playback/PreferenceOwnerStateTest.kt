package com.eterocell.rhythhaus.playback

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking

private class FailingFirstReadStore : GaplessPreferenceStore {
    var reads = 0
        private set
    override val selectedMode: StateFlow<GaplessPlaybackMode> =
        MutableStateFlow(GaplessPlaybackMode.On)

    override suspend fun readMode(): GaplessPlaybackMode {
        reads += 1
        if (reads == 1) throw IllegalStateException("transient read failure")
        return GaplessPlaybackMode.On
    }

    override suspend fun setMode(mode: GaplessPlaybackMode) = Unit
}

private class OffStore : GaplessPreferenceStore {
    override val selectedMode: StateFlow<GaplessPlaybackMode> =
        MutableStateFlow(GaplessPlaybackMode.Off)

    override suspend fun readMode(): GaplessPlaybackMode =
        GaplessPlaybackMode.Off

    override suspend fun setMode(mode: GaplessPlaybackMode) = Unit
}

class PreferenceOwnerStateTest {
    @Test
    fun failedReadLeavesTheRestoreRetryableInsteadOfPinningTheFallback() =
        runBlocking {
            val store = FailingFirstReadStore()
            val applied = mutableListOf<GaplessPlaybackMode>()
            val owner =
                GaplessPreferenceOwner(store = store, applyMode = applied::add)

            owner.restore()
            assertEquals(
                GaplessPlaybackMode.Off, owner.state.value.selectedMode)
            assertFalse(owner.state.value.isBusy)

            // A later restore must read again, otherwise the persisted On is
            // dropped for the lifetime of the process.
            owner.restore()
            assertEquals(
                GaplessPlaybackMode.On, owner.state.value.selectedMode)
            assertEquals(2, store.reads)
        }

    @Test
    fun stateReflectsTheAcceptedModeWhenTheApplyCallbackThrows() =
        runBlocking {
            val owner =
                GaplessPreferenceOwner(
                    store = OffStore(),
                    applyMode = {
                        if (it == GaplessPlaybackMode.On) {
                            throw IllegalStateException("engine rejected")
                        }
                    },
                )

            assertFailsWith<IllegalStateException> {
                owner.select(GaplessPlaybackMode.On)
            }

            assertEquals(
                GaplessPlaybackMode.On, owner.state.value.selectedMode)
            assertFalse(owner.state.value.isBusy)
        }
}
