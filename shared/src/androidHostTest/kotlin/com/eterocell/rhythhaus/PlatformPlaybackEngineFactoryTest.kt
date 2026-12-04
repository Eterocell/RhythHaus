package com.eterocell.rhythhaus

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Guards the Android production factory against decorator capability loss:
 * wrapping the engine must not hide [CrossfadePlaybackEngine] (used by
 * `PlaybackController` for crossfade/gapless) or [AutomaticResumePolicyTarget].
 */
class PlatformPlaybackEngineFactoryTest {
    @Test
    fun productionFactoryPreservesCrossfadeAndPolicyCapabilities() {
        val engine: PlatformPlaybackEngine = createPlatformPlaybackEngine()
        try {
            assertTrue(
                engine is CrossfadePlaybackEngine,
                "Android production factory dropped CrossfadePlaybackEngine")
            assertTrue(
                engine is AutomaticResumePolicyTarget,
                "Android production factory dropped AutomaticResumePolicyTarget")
        } finally {
            engine.release()
        }
    }
}
