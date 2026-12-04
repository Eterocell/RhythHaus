package com.eterocell.rhythhaus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import platform.MediaPlayer.MPMediaItemPropertyArtwork
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate

class IOSNowPlayingInfoTest {

    @Test
    fun iosPlaybackEngineWorkDoesNotRunOnMainDispatcher() {
        assertNotEquals(
            Dispatchers.Main,
            playbackEngineDispatcher,
            "iOS playback load/configuration work should avoid Main because AVAudioSession.setCategory, setActive, and AVAudioPlayer.prepareToPlay can block the UI thread.",
        )
    }

    @OptIn(ExperimentalForeignApi::class)
    @Test
    fun nowPlayingDictionaryPreservesArtworkAndExplicitPausedRate() {
        val track =
            PlayableTrack(
                id = "track-artwork",
                title = "Artwork Track",
                artist = "Rhyth Haus",
                album = "Control Center",
                durationMillis = 120_000L,
                source = AudioSource.FilePath("/tmp/artwork-track.wav"),
            )
        val artworkSentinel = Any()

        val nowPlayingInfo =
            buildIOSNowPlayingDictionary(
                track = track,
                positionMillis = 5_000L,
                durationMillis = 120_000L,
                playbackRate = 0.0,
                existingArtwork = artworkSentinel,
            )

        assertEquals(
            artworkSentinel, nowPlayingInfo[MPMediaItemPropertyArtwork])
        assertEquals(0.0, nowPlayingInfo[MPNowPlayingInfoPropertyPlaybackRate])
    }
}
