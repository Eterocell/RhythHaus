package com.eterocell.rhythhaus

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.eterocell.rhythhaus.playback.DataStoreGaplessPreferenceStore
import com.eterocell.rhythhaus.playback.GaplessPlaybackMode
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID

class IOSPreferencePathTest {
    @Test
    fun existingApplicationSupportPathRemainsStable() {
        withApplicationSupport { root ->
            val first = iosPreferencePath("gapless.preferences_pb", root)
            assertEquals(root / "RhythHaus" / "gapless.preferences_pb", first)
            assertTrue(
                FileSystem.SYSTEM.metadata(root / "RhythHaus").isDirectory)
            assertEquals(
                first, iosPreferencePath("gapless.preferences_pb", root))
        }
    }

    @Test
    fun blockedDirectoryReportsItsPathAndGaplessReadUsesDefault() =
        runBlocking {
            withApplicationSupport { root ->
                val folder = root / "RhythHaus"
                FileSystem.SYSTEM.write(folder) { writeUtf8("regular file") }
                val job = SupervisorJob()
                val store =
                    DataStoreGaplessPreferenceStore(
                        PreferenceDataStoreFactory.createWithPath(
                            scope = CoroutineScope(Dispatchers.Default + job),
                            produceFile = {
                                iosPreferencePath(
                                    "gapless.preferences_pb", root)
                            },
                        ),
                    )
                try {
                    assertEquals(GaplessPlaybackMode.Off, store.readMode())
                    val failure =
                        assertFailsWith<IOException> {
                            store.setMode(GaplessPlaybackMode.On)
                        }
                    assertContains(failure.message.orEmpty(), folder.toString())
                    assertEquals(
                        GaplessPlaybackMode.Off, store.selectedMode.value)
                } finally {
                    job.cancelAndJoin()
                }
            }
        }

    private inline fun withApplicationSupport(block: (Path) -> Unit) {
        val root = NSTemporaryDirectory().toPath() / NSUUID().UUIDString
        FileSystem.SYSTEM.createDirectories(root)
        try {
            block(root)
        } finally {
            FileSystem.SYSTEM.deleteRecursively(root)
        }
    }
}
