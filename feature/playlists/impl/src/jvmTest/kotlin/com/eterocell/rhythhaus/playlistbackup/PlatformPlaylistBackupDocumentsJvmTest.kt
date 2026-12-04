package com.eterocell.rhythhaus.playlistbackup

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.eterocell.rhythhaus.library.withJvmFileDialogMode
import java.io.File
import java.io.InputStream
import java.util.Properties
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.coroutines.CancellationException

class PlatformPlaylistBackupDocumentsJvmTest {
    private val temporaryDirectories = mutableListOf<File>()

    private fun temporaryDirectory(): File =
        createTempDirectory().toFile().also(temporaryDirectories::add)

    @AfterTest
    fun removeTemporaryDirectories() {
        temporaryDirectories.forEach { it.deleteRecursively() }
    }

    @Test
    fun documentOperationsPropagateCancellation() {
        val cancelled = CancellationException("cancelled")
        assertSame(
            cancelled,
            assertFailsWith<CancellationException> {
                saveJvmPlaylistBackupDocument(
                    bytes = byteArrayOf(),
                    selectFile = { throw cancelled },
                    writeFile = { _, _ -> },
                )
            })
        assertSame(
            cancelled,
            assertFailsWith<CancellationException> {
                openJvmPlaylistBackupDocument(
                    selectFile = { File("playlist") },
                    readFile = { throw cancelled },
                )
            })
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun launcherIdentitySurvivesCallbackRecomposition() = runComposeUiTest {
        val callback =
            mutableStateOf<(PlaylistBackupDocumentSaveResult) -> Unit>({})
        var launcher: PlaylistBackupDocumentLauncher? = null
        setContent {
            launcher =
                rememberJvmPlaylistBackupDocumentLauncher(callback.value) {}
        }
        waitForIdle()
        val original = launcher
        runOnIdle { callback.value = {} }
        waitForIdle()
        assertSame(original, launcher)
    }

    @Test
    fun saveWritesCompletePayloadExactlyOnceAndAppendsExtension() {
        val selected = File(temporaryDirectory(), "backup")
        val payload = byteArrayOf(1, 2, 3, 4)
        var writes = 0
        var writtenFile: File? = null
        var writtenBytes: ByteArray? = null

        val result =
            saveJvmPlaylistBackupDocument(
                bytes = payload,
                selectFile = { selected },
                writeFile = { file, bytes ->
                    writes += 1
                    writtenFile = file
                    writtenBytes = bytes.copyOf()
                },
            )

        assertIs<PlaylistBackupDocumentSaveResult.Success>(result)
        assertEquals(1, writes)
        assertEquals("backup$PlaylistBackupFileExtension", writtenFile?.name)
        assertContentEquals(payload, writtenBytes)
    }

    @Test
    fun formatAwareSavePreservesSelectedExtensionAndOpenFilter() {
        val selected = File(temporaryDirectory(), "mix")
        var writtenFile: File? = null

        val result =
            saveJvmPlaylistBackupDocument(
                bytes = byteArrayOf(1),
                format = PlaylistDocumentFormat.Pls,
                selectFile = { selected },
                writeFile = { file, _ -> writtenFile = file },
            )

        assertIs<PlaylistBackupDocumentSaveResult.Success>(result)
        assertEquals("mix.pls", writtenFile?.name)
        val filter = playlistDocumentExtensionFilter(PlaylistDocumentFormat.Pls)
        assertEquals(true, filter.accept(selected.parentFile, "mix.pls"))
        assertEquals(false, filter.accept(selected.parentFile, "mix.m3u"))
    }

    @Test
    fun saveCancellationIsSilentAndDoesNotWrite() {
        var writes = 0
        val result =
            saveJvmPlaylistBackupDocument(byteArrayOf(1), { null }) { _, _ ->
                writes += 1
            }

        assertIs<PlaylistBackupDocumentSaveResult.Cancelled>(result)
        assertEquals(0, writes)
    }

    @Test
    fun saveSelectionExceptionIsFailure() {
        val result =
            saveJvmPlaylistBackupDocument(
                byteArrayOf(1), { error("panel failed") }) { _, _ ->
                }

        assertIs<PlaylistBackupDocumentSaveResult.Failure>(result)
    }

    @Test
    fun failedReplacementPreservesExistingBackupAndRemovesTemporaryFile() {
        val directory = temporaryDirectory()
        val destination = File(directory, "backup$PlaylistBackupFileExtension")
        destination.writeBytes(byteArrayOf(1, 2, 3))

        val result =
            saveJvmPlaylistBackupDocument(
                byteArrayOf(4, 5),
                { destination },
            ) { file, payload ->
                writeJvmPlaylistBackupAtomically(file, payload) { temporary, _
                    ->
                    temporary.writeBytes(byteArrayOf(4))
                    error("disk full")
                }
            }

        assertIs<PlaylistBackupDocumentSaveResult.Failure>(result)
        assertContentEquals(byteArrayOf(1, 2, 3), destination.readBytes())
        assertEquals(listOf(destination.name), directory.list()!!.toList())
    }

    @Test
    fun successfulReplacementWritesCompleteBackup() {
        val directory = temporaryDirectory()
        val destination = File(directory, "backup$PlaylistBackupFileExtension")
        destination.writeBytes(byteArrayOf(1))

        val result =
            saveJvmPlaylistBackupDocument(
                byteArrayOf(4, 5),
                { destination },
            ) { file, bytes ->
                writeJvmPlaylistBackupAtomically(file, bytes)
            }

        assertIs<PlaylistBackupDocumentSaveResult.Success>(result)
        assertContentEquals(byteArrayOf(4, 5), destination.readBytes())
        assertEquals(listOf(destination.name), directory.list()!!.toList())
    }

    @Test
    fun failedAtomicMovePreservesDestinationAndCleansUpTemporaryFile() {
        val directory = temporaryDirectory()
        val destination = File(directory, "backup$PlaylistBackupFileExtension")
        destination.mkdir()
        File(destination, "existing").writeText("keep")

        val result =
            saveJvmPlaylistBackupDocument(
                byteArrayOf(4, 5),
                { destination },
            ) { file, bytes ->
                writeJvmPlaylistBackupAtomically(file, bytes)
            }

        assertIs<PlaylistBackupDocumentSaveResult.Failure>(result)
        assertEquals("keep", File(destination, "existing").readText())
        assertEquals(listOf(destination.name), directory.list()!!.toList())
    }

    @Test
    fun openAcceptsExactLimitAndRejectsLimitPlusOne() {
        val selected = File("backup$PlaylistBackupFileExtension")
        val exact = ByteArray(PlaylistBackupMaxBytes) { (it % 251).toByte() }
        assertContentEquals(
            exact,
            assertIs<PlaylistBackupDocumentOpenResult.Success>(
                    openJvmPlaylistBackupDocument({ selected }) {
                        exact.copyOf()
                    },
                )
                .bytes,
        )

        val oversized =
            openJvmPlaylistBackupDocument({ selected }) {
                ByteArray(PlaylistBackupMaxBytes + 1)
            }
        assertEquals(
            PlaylistBackupDocumentOpenResult.TooLarge(PlaylistBackupMaxBytes),
            oversized)
    }

    @Test
    fun openCancellationAndReadExceptionAreDistinct() {
        assertIs<PlaylistBackupDocumentOpenResult.Cancelled>(
            openJvmPlaylistBackupDocument({ null }) { error("unused") })
        assertIs<PlaylistBackupDocumentOpenResult.Failure>(
            openJvmPlaylistBackupDocument({ File("backup") }) {
                error("read failed")
            },
        )
    }

    @Test
    fun temporaryAppleDirectoryPropertyIsRestored() {
        val key = "apple.awt.fileDialogForDirectories"
        val previous = System.getProperty(key)
        System.setProperty(key, "custom")
        try {
            withJvmDocumentDialogMode { assertNull(System.getProperty(key)) }
            assertEquals("custom", System.getProperty(key))
        } finally {
            if (previous == null) System.clearProperty(key)
            else System.setProperty(key, previous)
        }
    }

    @Test
    fun boundedReaderMakesProgressAfterZeroLengthRead() {
        val input = ZeroThenBytesInputStream(byteArrayOf(1, 2, 3))

        assertContentEquals(
            byteArrayOf(1, 2, 3), readJvmPlaylistBackupBounded(input))
    }

    @Test
    fun boundedReaderReadsExactLimitAndOnlyLimitPlusOneFromLargerStreams() {
        val exact = CountingInputStream(PlaylistBackupMaxBytes)
        assertEquals(
            PlaylistBackupMaxBytes, readJvmPlaylistBackupBounded(exact).size)
        assertEquals(PlaylistBackupMaxBytes, exact.bytesRead)

        val plusOne = CountingInputStream(PlaylistBackupMaxBytes + 1)
        assertEquals(
            PlaylistBackupMaxBytes + 1,
            readJvmPlaylistBackupBounded(plusOne).size)
        assertEquals(PlaylistBackupMaxBytes + 1, plusOne.bytesRead)

        val muchLarger = CountingInputStream(PlaylistBackupMaxBytes * 2)
        assertEquals(
            PlaylistBackupMaxBytes + 1,
            readJvmPlaylistBackupBounded(muchLarger).size)
        assertEquals(PlaylistBackupMaxBytes + 1, muchLarger.bytesRead)
    }

    @Test
    fun dialogModeRestoresOriginallyAbsentPropertyAfterThrowingBlock() {
        val properties = Properties()

        assertFailsWith<IllegalStateException> {
            withJvmDocumentDialogMode(properties) {
                assertNull(
                    properties.getProperty(
                        "apple.awt.fileDialogForDirectories"))
                error("dialog failed")
            }
        }

        assertNull(properties.getProperty("apple.awt.fileDialogForDirectories"))
    }

    @Test
    fun dialogModeRestoresExactExistingPropertyAfterThrowingBlock() {
        val properties =
            Properties().apply {
                setProperty("apple.awt.fileDialogForDirectories", "custom")
            }

        assertFailsWith<IllegalStateException> {
            withJvmDocumentDialogMode(properties) { error("dialog failed") }
        }

        assertEquals(
            "custom",
            properties.getProperty("apple.awt.fileDialogForDirectories"))
    }

    @Test
    fun folderAndDocumentDialogsCannotOverlapOrCorruptMode() {
        val properties =
            Properties().apply {
                setProperty("apple.awt.fileDialogForDirectories", "original")
            }
        val opened = CountDownLatch(1)
        val release = CountDownLatch(1)
        val folder = thread {
            withJvmFileDialogMode(true, properties) {
                opened.countDown()
                check(release.await(5, TimeUnit.SECONDS))
            }
        }
        try {
            check(opened.await(5, TimeUnit.SECONDS))
            val overlapping =
                assertFailsWith<IllegalStateException> {
                    withJvmDocumentDialogMode(properties) {}
                }
            assertEquals(
                "Another file dialog is already open", overlapping.message)
            assertEquals(
                "true",
                properties.getProperty("apple.awt.fileDialogForDirectories"))
        } finally {
            release.countDown()
            folder.join()
        }
        assertEquals(
            "original",
            properties.getProperty("apple.awt.fileDialogForDirectories"))
        withJvmDocumentDialogMode(properties) {
            assertNull(
                properties.getProperty("apple.awt.fileDialogForDirectories"))
            val nested =
                assertFailsWith<IllegalStateException> {
                    withJvmFileDialogMode(true, properties) {}
                }
            assertEquals("Another file dialog is already open", nested.message)
        }
        assertEquals(
            "original",
            properties.getProperty("apple.awt.fileDialogForDirectories"))
    }
}

private class CountingInputStream(private val size: Int) : InputStream() {
    var bytesRead = 0

    override fun read(target: ByteArray, offset: Int, length: Int): Int {
        if (bytesRead >= size) return -1
        val count = minOf(length, size - bytesRead)
        target.fill(1, offset, offset + count)
        bytesRead += count
        return count
    }

    override fun read(): Int =
        if (bytesRead >= size) -1 else 1.also { bytesRead += 1 }
}

private class ZeroThenBytesInputStream(private val bytes: ByteArray) :
    InputStream() {
    private var returnedZero = false
    private var index = 0

    override fun read(target: ByteArray, offset: Int, length: Int): Int {
        if (!returnedZero) {
            returnedZero = true
            return 0
        }
        if (index >= bytes.size) return -1
        val count = minOf(length, bytes.size - index)
        bytes.copyInto(target, offset, index, index + count)
        index += count
        return count
    }

    override fun read(): Int =
        if (index >= bytes.size) -1 else bytes[index++].toInt() and 0xff
}
