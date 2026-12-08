package com.eterocell.rhythhaus

/**
 * Computed gain pair for the active voice and optional retiring crossfade
 * voice.
 */
internal data class ComputedPlaybackGain(
    val primaryGain: Float,
    val outgoingCrossfadeGain: Float?,
)

/**
 * Pure gain calculation combining ReplayGain normalization, sleep-timer
 * attenuation, and active crossfade overlap ramps.
 */
internal object PlaybackGainCalculator {
    fun compute(
        state: PlaybackState,
        replayGainMode: ReplayGainMode,
        sleepAttenuation: Float,
        outgoingTrack: PlayableTrack?,
        incomingTrack: PlayableTrack?,
        crossfadeFraction: Float?,
    ): ComputedPlaybackGain {
        if (crossfadeFraction == null) {
            return ComputedPlaybackGain(
                primaryGain =
                    replayGainFactor(state.currentTrack, replayGainMode) *
                        sleepAttenuation,
                outgoingCrossfadeGain = null,
            )
        }
        val clamped = crossfadeFraction.coerceIn(0f, 1f)
        return ComputedPlaybackGain(
            primaryGain =
                replayGainFactor(incomingTrack, replayGainMode) * clamped,
            outgoingCrossfadeGain =
                replayGainFactor(outgoingTrack, replayGainMode) *
                    (1f - clamped),
        )
    }
}
