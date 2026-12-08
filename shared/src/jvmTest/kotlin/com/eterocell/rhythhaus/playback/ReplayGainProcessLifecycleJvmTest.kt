package com.eterocell.rhythhaus.playback

import com.eterocell.rhythhaus.CrossfadeDuration
import com.eterocell.rhythhaus.FakePlaybackEngine
import com.eterocell.rhythhaus.PlatformPlaybackEngine
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.PlaybackProcessLifecycle
import com.eterocell.rhythhaus.RepeatMode
import com.eterocell.rhythhaus.ReplayGainMode
import com.eterocell.rhythhaus.di.rhythHausModule
import com.eterocell.rhythhaus.preferences.*
import com.eterocell.rhythhaus.session.PlaybackSessionSnapshot
import com.eterocell.rhythhaus.session.PlaybackSessionStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class ReplayGainProcessLifecycleJvmTest {
    @Test
    fun recreatedConsumerObservesAdmittedWriteThroughOneAuthority() =
        runBlocking {
            val preferences = DelayedPreferences()
            val scope = CoroutineScope(coroutineContext + SupervisorJob())
            val application =
                try {
                    koinApplication {
                        modules(
                            rhythHausModule(),
                            module {
                                single<CoroutineScope> { scope }
                                single<PlatformPlaybackEngine> {
                                    FakePlaybackEngine()
                                }
                                single<ReplayGainPreferenceStore> {
                                    preferences
                                }
                                single<CrossfadePreferenceStore> {
                                    InMemoryCrossfadePreferences()
                                }
                            },
                            isolatedLifecyclePreferenceModule())
                    }
                } catch (failure: Throwable) {
                    scope.cancel()
                    throw failure
                }
            var controller: PlaybackController? = null
            try {
                controller = application.koin.get()
                val first = application.koin.get<ReplayGainPreferenceOwner>()
                first.restore()
                val writing =
                    async(start = CoroutineStart.UNDISPATCHED) {
                        first.select(ReplayGainMode.Album)
                    }
                withTimeout(5_000) { preferences.writeStarted.await() }
                val recreated =
                    application.koin.get<ReplayGainPreferenceOwner>()
                val restoring =
                    async(start = CoroutineStart.UNDISPATCHED) {
                        recreated.restore()
                    }
                assertTrue(!restoring.isCompleted)
                preferences.allowWrite.complete(Unit)
                withTimeout(5_000) { writing.await() }
                withTimeout(5_000) { restoring.await() }
                assertEquals(
                    ReplayGainMode.Album, recreated.state.value.selectedMode)
                assertEquals(ReplayGainMode.Album, preferences.mode.value)
            } finally {
                preferences.allowWrite.complete(Unit)
                try {
                    controller?.release()
                } finally {
                    try {
                        scope.cancel()
                    } finally {
                        application.close()
                    }
                }
            }
        }

    @Test
    fun startupWaitsForNormalizationBeforeSessionAndTransportAdmission() =
        runBlocking {
            val preferences = DelayedPreferences(blockRead = true)
            val scope = CoroutineScope(coroutineContext + SupervisorJob())
            var sessionReads = 0
            val application =
                try {
                    koinApplication {
                        modules(
                            rhythHausModule(),
                            module {
                                single<CoroutineScope> { scope }
                                single<PlatformPlaybackEngine> {
                                    FakePlaybackEngine()
                                }
                                single<ReplayGainPreferenceStore> {
                                    preferences
                                }
                                single<CrossfadePreferenceStore> {
                                    InMemoryCrossfadePreferences()
                                }
                                single<PlaybackSessionStore> {
                                    object : PlaybackSessionStore {
                                        override suspend fun read():
                                            PlaybackSessionSnapshot {
                                            sessionReads++
                                            return PlaybackSessionSnapshot()
                                        }

                                        override suspend fun save(
                                            snapshot: PlaybackSessionSnapshot
                                        ) = Unit

                                        override suspend fun savePosition(
                                            currentOccurrenceId: String,
                                            positionMillis: Long,
                                        ) = Unit
                                    }
                                }
                            },
                            isolatedLifecyclePreferenceModule())
                    }
                } catch (failure: Throwable) {
                    scope.cancel()
                    throw failure
                }
            var ownedController: PlaybackController? = null
            try {
                val controller = application.koin.get<PlaybackController>()
                ownedController = controller
                val startup = async {
                    application.koin
                        .get<PlaybackProcessLifecycle>()
                        .restoreOnce(emptyList())
                }
                withTimeout(5_000) { preferences.readStarted.await() }
                assertEquals(0, sessionReads)
                controller.setRepeatMode(RepeatMode.RepeatOne)
                assertEquals(
                    RepeatMode.StopAfterQueue,
                    controller.state.value.repeatMode)
                preferences.allowRead.complete(Unit)
                withTimeout(5_000) { startup.await() }
                assertEquals(
                    ReplayGainMode.Track,
                    application.koin
                        .get<ReplayGainPreferenceOwner>()
                        .state
                        .value
                        .selectedMode)
                assertEquals(1, sessionReads)
                controller.setRepeatMode(RepeatMode.RepeatOne)
                assertEquals(
                    RepeatMode.RepeatOne, controller.state.value.repeatMode)
            } finally {
                preferences.allowRead.complete(Unit)
                try {
                    ownedController?.release()
                } finally {
                    try {
                        scope.cancel()
                    } finally {
                        application.close()
                    }
                }
            }
        }

    private class InMemoryCrossfadePreferences : CrossfadePreferenceStore {
        override val selectedDuration = MutableStateFlow(CrossfadeDuration.Off)

        override suspend fun readDuration(): CrossfadeDuration =
            selectedDuration.value

        override suspend fun setDuration(duration: CrossfadeDuration) {
            selectedDuration.value = duration
        }
    }

    private class DelayedPreferences(private val blockRead: Boolean = false) :
        ReplayGainPreferenceStore {
        val mode = MutableStateFlow(ReplayGainMode.Track)
        val readStarted = CompletableDeferred<Unit>()
        val allowRead = CompletableDeferred<Unit>()
        val writeStarted = CompletableDeferred<Unit>()
        val allowWrite = CompletableDeferred<Unit>()
        override val selectedMode: Flow<ReplayGainMode> = flow {
            if (blockRead) {
                readStarted.complete(Unit)
                allowRead.await()
            }
            emit(mode.value)
        }

        override suspend fun setSelectedMode(mode: ReplayGainMode) {
            writeStarted.complete(Unit)
            allowWrite.await()
            this.mode.value = mode
        }
    }
}
