package com.eterocell.rhythhaus

import androidx.media3.common.Player
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RhythHausTransportBridgeTest {

    @AfterTest
    fun tearDown() {
        RhythHausTransportBridge.onSkipToNext = null
        RhythHausTransportBridge.onSkipToPrevious = null
        RhythHausTransportBridge.onPlay = null
        RhythHausTransportBridge.onPause = null
        RhythHausTransportBridge.onStop = null
        RhythHausTransportBridge.onSeek = null
        RhythHausTransportBridge.onExplicitTransport = null
        RhythHausTransportBridge.setTransportEnabled(true)
    }

    @Test
    fun skipToNextInvokesRegisteredHandler() {
        var calls = 0
        RhythHausTransportBridge.onSkipToNext = { calls++ }

        RhythHausTransportBridge.skipToNext()

        assertEquals(1, calls)
    }

    @Test
    fun skipToPreviousInvokesRegisteredHandler() {
        var calls = 0
        RhythHausTransportBridge.onSkipToPrevious = { calls++ }

        RhythHausTransportBridge.skipToPrevious()

        assertEquals(1, calls)
    }

    @Test
    fun skipIsNoOpWhenNoHandlerRegistered() {
        // No handler set; must not throw.
        RhythHausTransportBridge.skipToNext()
        RhythHausTransportBridge.skipToPrevious()
        assertTrue(true)
    }

    @Test
    fun engineListenerSetterWiresBridgeToListenerSkipCallbacks() {
        // Setting the engine's listener must route hardware/system skip
        // transport (delivered to the
        // service and surfaced via the bridge) into that listener, so the
        // shared controller's queue
        // navigation runs. This verifies the wiring without needing a live
        // MediaController/service.
        var nextCalls = 0
        var prevCalls = 0
        val listener =
            object : PlaybackEngineListener {
                override fun onPlaybackStatus(
                    generation: Long,
                    status: PlaybackStatus
                ) = Unit

                override fun onPlaybackProgress(
                    generation: Long,
                    positionMillis: Long,
                    durationMillis: Long?
                ) = Unit

                override fun onPlaybackCompleted(
                    generation: Long,
                    playbackRunId: Long
                ) = Unit

                override fun onPlaybackError(
                    generation: Long,
                    error: PlaybackError
                ) = Unit

                override fun onSkipToNext(generation: Long) {
                    nextCalls++
                }

                override fun onSkipToPrevious(generation: Long) {
                    prevCalls++
                }

                override fun onPlayRequested(generation: Long) = Unit

                override fun onPauseRequested(generation: Long) = Unit

                override fun onStopRequested(generation: Long) = Unit

                override fun onSeekRequested(
                    generation: Long,
                    positionMillis: Long
                ) = Unit
            }

        val engine = createAndroidPlaybackEngine()
        engine.listener = listener

        RhythHausTransportBridge.skipToNext()
        RhythHausTransportBridge.skipToPrevious()

        assertEquals(1, nextCalls)
        assertEquals(1, prevCalls)

        engine.release()
    }

    @Test
    fun serviceBridgeRejectsPlayAndSeekWhenTransportDisabled() {
        val bridge = ServiceTransportRouter()
        val actions = mutableListOf<String>()
        RhythHausTransportBridge.onPlay = { actions += "controller-play" }
        RhythHausTransportBridge.onSeek = { actions += "controller-seek:$it" }
        RhythHausTransportBridge.setTransportEnabled(false)

        assertFalse(bridge.play(false) { actions += "native-play" })
        assertFalse(
            bridge.seekTo(2_000L, false) { actions += "native-seek:$it" })
        assertFalse(
            sessionPlayerCommandAllowed(false, Player.COMMAND_PLAY_PAUSE))
        assertFalse(
            sessionPlayerCommandAllowed(
                false, Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM))
        assertEquals(emptyList(), actions)
    }

    @Test
    fun serviceBridgePreservesEnabledPlaySeekAndSkipPaths() {
        val actions = mutableListOf<String>()
        val bridge = ServiceTransportRouter()
        RhythHausTransportBridge.setTransportEnabled(true)
        RhythHausTransportBridge.onPlay = { actions += "play" }
        RhythHausTransportBridge.onPause = { actions += "pause" }
        RhythHausTransportBridge.onStop = { actions += "stop" }
        RhythHausTransportBridge.onSeek = { actions += "seek:$it" }

        assertTrue(
            bridge.play(false) {
                error("External play reached the native player")
            })
        assertTrue(
            bridge.pause(false) {
                error("External pause reached the native player")
            })
        assertTrue(
            bridge.stop(false) {
                error("External stop reached the native player")
            })
        assertTrue(
            bridge.seekTo(2_000L, false) {
                error("External seek reached the native player")
            })
        assertTrue(
            bridge.seekTo(4, 3_000L, false) { _, _ ->
                error("External indexed seek reached the native player")
            })
        assertTrue(bridge.next { actions += "next" })
        assertTrue(bridge.previous { actions += "previous" })
        assertTrue(
            bridge.isCommandAvailable(
                Player.COMMAND_PLAY_PAUSE, delegateAvailable = true))
        assertEquals(
            listOf(
                "play",
                "pause",
                "stop",
                "seek:2000",
                "seek:3000",
                "next",
                "previous"),
            actions,
        )
    }

    @Test
    fun externalSessionPlayAndSeekRequestControllerButInternalEngineActionsReachPlayer() {
        val actions = mutableListOf<String>()
        val router = ServiceTransportRouter()
        RhythHausTransportBridge.onPlay = { actions += "controller-play" }
        RhythHausTransportBridge.onSeek = { actions += "controller-seek:$it" }

        router.play(internalController = false) { actions += "native-play" }
        router.seekTo(1_000L, internalController = false) {
            actions += "native-seek:$it"
        }
        assertEquals(listOf("controller-play", "controller-seek:1000"), actions)

        router.play(internalController = true) { actions += "native-play" }
        router.seekTo(200L, internalController = true) {
            actions += "native-seek:$it"
        }
        assertEquals(
            listOf(
                "controller-play",
                "controller-seek:1000",
                "native-play",
                "native-seek:200"),
            actions)
    }

    @Test
    fun internalExplicitTransportInvalidatesPendingSystemResume() {
        val actions = mutableListOf<String>()
        val router = ServiceTransportRouter()
        RhythHausTransportBridge.onExplicitTransport = { actions += "explicit" }

        router.pause(internalController = true) { actions += "pause" }
        router.play(internalController = true) { actions += "play" }
        router.stop(internalController = true) { actions += "stop" }
        router.seekTo(250L, internalController = true) { actions += "seek:$it" }
        router.seekTo(2, 500L, internalController = true) { index, position ->
            actions += "indexed-seek:$index:$position"
        }

        assertEquals(
            listOf(
                "explicit",
                "pause",
                "explicit",
                "play",
                "explicit",
                "stop",
                "explicit",
                "seek:250",
                "explicit",
                "indexed-seek:2:500"),
            actions,
        )
    }

    @Test
    fun disabledUserTransportDoesNotBlockControllerOwnedTimerStop() {
        val bridge = ServiceTransportRouter()
        val nativeActions = mutableListOf<String>()
        RhythHausTransportBridge.setTransportEnabled(false)

        assertTrue(
            bridge.pause(internalController = true) {
                nativeActions += "pause"
            })
        assertTrue(
            bridge.seekTo(0L, internalController = true) {
                nativeActions += "seek:$it"
            })
        assertTrue(
            bridge.stop(internalController = true) { nativeActions += "stop" })
        assertEquals(listOf("pause", "seek:0", "stop"), nativeActions)

        assertFalse(
            bridge.play(internalController = false) { nativeActions += "play" })
        assertEquals(listOf("pause", "seek:0", "stop"), nativeActions)
    }

    @Test
    fun mediaSessionKeepsInternalPauseAndSeekAvailableWhileRejectingExternalRequests() {
        val bridge = ServiceTransportRouter()
        RhythHausTransportBridge.setTransportEnabled(false)
        assertTrue(bridge.isCommandAvailable(Player.COMMAND_PLAY_PAUSE, true))
        assertTrue(
            bridge.isCommandAvailable(
                Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM, true))
        assertTrue(sessionPlayerCommandAllowed(true, Player.COMMAND_PLAY_PAUSE))
        assertTrue(
            sessionPlayerCommandAllowed(
                true, Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM))
        assertFalse(
            sessionPlayerCommandAllowed(false, Player.COMMAND_PLAY_PAUSE))
        assertFalse(
            sessionPlayerCommandAllowed(
                false, Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM))
    }

    @Test
    fun productionRouterRejectsEveryGatedOperationWhenDisabled() {
        val actions = mutableListOf<String>()
        val bridge = ServiceTransportRouter()
        RhythHausTransportBridge.setTransportEnabled(false)
        RhythHausTransportBridge.onPlay = { actions += "play" }
        RhythHausTransportBridge.onPause = { actions += "pause" }
        RhythHausTransportBridge.onStop = { actions += "stop" }
        RhythHausTransportBridge.onSeek = { actions += "seek:$it" }

        assertFalse(bridge.play(false) { actions += "native-play" })
        assertFalse(bridge.pause(false) { actions += "native-pause" })
        assertFalse(bridge.stop(false) { actions += "native-stop" })
        assertFalse(
            bridge.seekTo(2_000L, false) { actions += "native-seek:$it" })
        assertFalse(
            bridge.seekTo(4, 3_000L, false) { index, position ->
                actions += "native-seek:$index:$position"
            })
        assertFalse(bridge.next { actions += "next" })
        assertFalse(bridge.previous { actions += "previous" })
        assertTrue(
            bridge.isCommandAvailable(
                Player.COMMAND_PLAY_PAUSE, delegateAvailable = true))
        assertTrue(
            bridge.isCommandAvailable(
                Player.COMMAND_SEEK_TO_NEXT, delegateAvailable = true))
        assertEquals(emptyList(), actions)
    }

    @Test
    fun mediaSessionAdmitsSourceAndGainMutationsOnlyThroughEngineProtocol() {
        listOf(
                Player.COMMAND_SET_MEDIA_ITEM,
                Player.COMMAND_CHANGE_MEDIA_ITEMS,
                Player.COMMAND_PREPARE,
                Player.COMMAND_SET_VOLUME,
                Player.COMMAND_SET_REPEAT_MODE,
                Player.COMMAND_SET_SHUFFLE_MODE,
            )
            .forEach { command ->
                assertFalse(sessionPlayerCommandAllowed(false, command))
                assertFalse(sessionPlayerCommandAllowed(true, command))
            }
    }
}
