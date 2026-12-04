package com.eterocell.rhythhaus

import com.eterocell.rhythhaus.library.impl.appLocalMusicFolderPath

actual fun createPlatformPlaybackEngine(): PlatformPlaybackEngine =
    IOSPolicyEngine(
        createIOSPlaybackEngine(
            object : IOSRelativeFilePathResolver {
                override fun resolve(relativePath: String): String =
                    "${appLocalMusicFolderPath()}/$relativePath"
            },
        ))

/**
 * Applies the persisted interruption-resume policy to the concrete iOS engine.
 *
 * The delegate is typed as [IOSPlaybackEngine] and delegated through
 * [CrossfadePlaybackEngine] and [PlaybackOutputStatusProvider] so wrapping the
 * engine does not hide the capabilities the shared controller and the
 * output-status host rely on. Without this, `engine as?
 * CrossfadePlaybackEngine` and `engine as? PlaybackOutputStatusProvider` would
 * silently return null in the production graph, disabling crossfade, gapless,
 * and route status.
 */
private class IOSPolicyEngine(
    private val delegate: IOSPlaybackEngine,
) :
    CrossfadePlaybackEngine by delegate,
    PlaybackOutputStatusProvider by delegate,
    AutomaticResumePolicyTarget {
    override fun setAutomaticResumeAllowed(allowed: Boolean) {
        delegate.setAutomaticResumeAllowed(allowed)
    }
}
