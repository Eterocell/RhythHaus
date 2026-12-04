package com.eterocell.rhythhaus

actual fun createPlatformPlaybackEngine(): PlatformPlaybackEngine =
    AndroidPolicyEngine(createAndroidPlaybackEngine())

/**
 * Applies the persisted automatic-resume policy to the running playback
 * service.
 *
 * The policy must reach [RhythHausPlaybackService]'s process-wide companion
 * state because the policy can be applied before or after the service is
 * created. The delegate is typed as [CrossfadePlaybackEngine] so wrapping the
 * engine does not hide the richer capability used by the shared controller
 * (`PlaybackController`).
 */
private class AndroidPolicyEngine(
    private val delegate: CrossfadePlaybackEngine,
) : CrossfadePlaybackEngine by delegate, AutomaticResumePolicyTarget {
    override fun setAutomaticResumeAllowed(allowed: Boolean) {
        RhythHausPlaybackService.setAutomaticResumePolicyEnabled(allowed)
    }
}
