package com.eterocell.rhythhaus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlaybackQueueEngineTest {
    private fun track(id: String) =
        PlayableTrack(
            id = id,
            title = id,
            artist = "Artist",
            album = "Album",
            durationMillis = 60_000L,
            source = AudioSource.FilePath("/$id.mp3"),
        )

    private fun stateOf(
        ids: List<String>,
        currentId: String?,
        shuffleMode: ShuffleMode = ShuffleMode.Off,
        revision: Long = 1L,
    ) =
        PlaybackState(
            queue = ids.map { QueueOccurrence(it, track(it)) },
            currentOccurrenceId = currentId,
            shuffleMode = shuffleMode,
            checkpointRevision = revision,
        )

    @Test
    fun linearNextAndPreviousRespectWrapFlag() {
        val state = stateOf(listOf("a", "b", "c"), currentId = "c")
        val order = RevisionedShuffleOrder()

        assertNull(
            PlaybackQueueEngine.nextOccurrence(state, order, wrap = false))
        assertEquals(
            "a",
            PlaybackQueueEngine.nextOccurrence(state, order, wrap = true)?.id,
        )
        assertEquals(
            "b",
            PlaybackQueueEngine.previousOccurrence(state, order, wrap = false)
                ?.id,
        )
    }

    @Test
    fun shuffleOrderIsUsedOnlyWhenMatchingRevisionAndQueue() {
        val state =
            stateOf(
                listOf("a", "b", "c"),
                currentId = "a",
                shuffleMode = ShuffleMode.On,
                revision = 5L,
            )
        val matching =
            RevisionedShuffleOrder(
                revision = 5L,
                sourceQueueIds = listOf("a", "b", "c"),
                shuffleMode = ShuffleMode.On,
                occurrenceIds = listOf("a", "c", "b"),
            )
        val stale = matching.copy(revision = 6L)

        assertEquals(
            "c",
            PlaybackQueueEngine.nextOccurrence(state, matching, wrap = false)
                ?.id,
        )
        assertEquals(
            "b",
            PlaybackQueueEngine.nextOccurrence(state, stale, wrap = false)?.id,
        )
    }

    @Test
    fun upcomingOccurrencesAndReplacementPreservePlayedAndCurrent() {
        val state = stateOf(listOf("a", "b", "c", "d"), currentId = "b")
        assertEquals(
            listOf("c", "d"),
            PlaybackQueueEngine.upcomingOccurrences(state).map { it.id },
        )
        val replaced =
            PlaybackQueueEngine.withReplacedUpcoming(
                state,
                listOf(QueueOccurrence("d", track("d"))),
            )
        assertEquals(listOf("a", "b", "d"), replaced.map { it.id })
    }

    @Test
    fun gainCalculatorComposesReplayGainSleepAttenuationAndCrossfade() {
        val quiet = track("t1").copy(replayGainTrackGainDb = -6.0)
        val state =
            PlaybackState(
                queue = listOf(QueueOccurrence("o1", quiet)),
                currentOccurrenceId = "o1",
            )
        val normal =
            PlaybackGainCalculator.compute(
                state = state,
                replayGainMode = ReplayGainMode.Track,
                sleepAttenuation = 0.5f,
                outgoingTrack = null,
                incomingTrack = null,
                crossfadeFraction = null,
            )
        assertNull(normal.outgoingCrossfadeGain)
        assertEquals(
            replayGainFactor(quiet, ReplayGainMode.Track) * 0.5f,
            normal.primaryGain,
        )

        val crossfade =
            PlaybackGainCalculator.compute(
                state = state,
                replayGainMode = ReplayGainMode.Off,
                sleepAttenuation = 0.5f,
                outgoingTrack = quiet,
                incomingTrack = quiet,
                crossfadeFraction = 0.25f,
            )
        assertEquals(0.25f, crossfade.primaryGain)
        assertEquals(0.75f, crossfade.outgoingCrossfadeGain)
    }
}
