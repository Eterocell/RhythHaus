package com.eterocell.rhythhaus

import kotlin.test.Test
import kotlin.test.assertIs

class PlatformPlaybackEngineFactoryIosTest {
    @Test
    fun productionFactoryPreservesPlaybackCapabilities() {
        val engine = createPlatformPlaybackEngine()
        try {
            assertIs<CrossfadePlaybackEngine>(engine)
            assertIs<PlaybackOutputStatusProvider>(engine)
            assertIs<AutomaticResumePolicyTarget>(engine)
        } finally {
            engine.release()
        }
    }
}
