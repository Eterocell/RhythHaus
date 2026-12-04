package com.eterocell.rhythhaus.playlistbackup

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class IOSPlaylistBackupAbiFacadeTest {
    private var previousProvider: IOSPlaylistBackupDocumentProvider? = null

    @BeforeTest
    fun isolateProvider() {
        previousProvider = IOSPlaylistBackupDocumentBridge.provider
        IOSPlaylistBackupDocumentBridge.provider = null
    }

    @AfterTest
    fun clearProvider() {
        IOSPlaylistBackupDocumentBridge.provider = previousProvider
    }

    @Test
    fun statusesAndNullabilityMapToInjectedLauncher() {
        val provider = RecordingProvider()
        IOSPlaylistBackupDocumentBridge.provider = provider
        val saveResults = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val openResults = mutableListOf<PlaylistBackupDocumentOpenResult>()
        val launcher =
            iosPlaylistBackupDocumentLauncher(
                onSaveResult = saveResults::add,
                onOpenResult = openResults::add,
            )

        assertEquals(
            "application/vnd.rhythhaus.playlists+json", PlaylistBackupMimeType)
        assertEquals(4 * 1024 * 1024, PlaylistBackupMaxBytes)
        assertEquals(0, IOSPlaylistBackupDocumentStatus.SUCCESS)
        assertEquals(1, IOSPlaylistBackupDocumentStatus.CANCELLED)
        assertEquals(2, IOSPlaylistBackupDocumentStatus.TOO_LARGE)
        assertEquals(3, IOSPlaylistBackupDocumentStatus.FAILURE)
        assertEquals(4, IOSPlaylistBackupDocumentStatus.UNAVAILABLE)
        assertEquals(provider, IOSPlaylistBackupDocumentBridge.provider)
        assertTrue(launcher.isAvailable)

        provider.saveStatus = IOSPlaylistBackupDocumentStatus.SUCCESS
        launcher.save("backup", byteArrayOf(1))
        provider.saveStatus = IOSPlaylistBackupDocumentStatus.CANCELLED
        launcher.save("backup", byteArrayOf(1))
        provider.saveStatus = IOSPlaylistBackupDocumentStatus.FAILURE
        provider.message = "save failed"
        launcher.save("backup", byteArrayOf(1))
        provider.saveStatus = IOSPlaylistBackupDocumentStatus.UNAVAILABLE
        provider.message = null
        launcher.save("backup", byteArrayOf(1))

        assertEquals(
            List(4) { "backup.rhythhaus-playlists.json" },
            provider.fileNames,
            "the launcher must normalize the extension before the provider sees it",
        )
        assertTrue(
            provider.payloads.all { it.contentEquals(byteArrayOf(1)) },
            "the original payload must reach the provider unchanged",
        )

        assertEquals(
            listOf(
                PlaylistBackupDocumentSaveResult.Success,
                PlaylistBackupDocumentSaveResult.Cancelled,
                PlaylistBackupDocumentSaveResult.Failure("save failed"),
                PlaylistBackupDocumentSaveResult.Unavailable(
                    "iOS document provider is unavailable"),
            ),
            saveResults,
        )

        provider.saveStatus = 99
        provider.message = null
        launcher.save("backup", byteArrayOf(1))
        provider.message = "unexpected status"
        launcher.save("backup", byteArrayOf(1))
        assertEquals(
            PlaylistBackupDocumentSaveResult.Failure(
                "Could not save playlist backup"),
            saveResults[saveResults.lastIndex - 1],
        )
        assertEquals(
            PlaylistBackupDocumentSaveResult.Failure("unexpected status"),
            saveResults.last(),
        )

        provider.openStatus = IOSPlaylistBackupDocumentStatus.SUCCESS
        provider.bytes = byteArrayOf(3, 4)
        provider.message = "ignored"
        launcher.open()
        provider.bytes = null
        provider.message = null
        launcher.open()
        provider.openStatus = IOSPlaylistBackupDocumentStatus.CANCELLED
        launcher.open()
        provider.openStatus = IOSPlaylistBackupDocumentStatus.TOO_LARGE
        launcher.open()
        provider.openStatus = IOSPlaylistBackupDocumentStatus.FAILURE
        provider.message = "open failed"
        launcher.open()
        provider.openStatus = IOSPlaylistBackupDocumentStatus.UNAVAILABLE
        provider.message = null
        launcher.open()

        assertContentEquals(
            byteArrayOf(3, 4),
            assertIs<PlaylistBackupDocumentOpenResult.Success>(openResults[0])
                .bytes,
        )
        assertEquals(
            PlaylistBackupDocumentOpenResult.Failure(
                "Document provider returned no bytes"),
            openResults[1],
        )
        assertEquals(PlaylistBackupDocumentOpenResult.Cancelled, openResults[2])
        assertEquals(
            PlaylistBackupDocumentOpenResult.TooLarge(PlaylistBackupMaxBytes),
            openResults[3])
        assertEquals(
            PlaylistBackupDocumentOpenResult.Failure("open failed"),
            openResults[4])
        assertEquals(
            PlaylistBackupDocumentOpenResult.Unavailable(
                "iOS document provider is unavailable"),
            openResults[5],
        )
        provider.openStatus = 99
        provider.message = null
        launcher.open()
        provider.message = "unexpected status"
        launcher.open()
        assertEquals(
            PlaylistBackupDocumentOpenResult.Failure(
                "Could not open playlist backup"),
            openResults[openResults.lastIndex - 1],
        )
        assertEquals(
            PlaylistBackupDocumentOpenResult.Failure("unexpected status"),
            openResults.last(),
        )
        assertEquals(PlaylistBackupMaxBytes, provider.maxBytes)

        IOSPlaylistBackupDocumentBridge.provider = null
        assertFalse(launcher.isAvailable)
        launcher.save("backup", byteArrayOf(1))
        launcher.open()
        assertEquals(
            PlaylistBackupDocumentSaveResult.Unavailable(
                "iOS document provider is unavailable"),
            saveResults.last())
        assertEquals(
            PlaylistBackupDocumentOpenResult.Unavailable(
                "iOS document provider is unavailable"),
            openResults.last())
    }
}

private class RecordingProvider : IOSPlaylistBackupDocumentProvider {
    var maxBytes: Int? = null
    var saveStatus = IOSPlaylistBackupDocumentStatus.SUCCESS
    var openStatus = IOSPlaylistBackupDocumentStatus.SUCCESS
    var bytes: ByteArray? = null
    var message: String? = null
    val fileNames = mutableListOf<String>()
    val payloads = mutableListOf<ByteArray>()

    override fun saveDocument(
        fileName: String,
        bytes: ByteArray,
        completion: IOSPlaylistBackupDocumentCompletion
    ) {
        fileNames += fileName
        payloads += bytes.copyOf()
        completion.complete(saveStatus, null, message)
    }

    override fun openDocument(
        maxBytes: Int,
        completion: IOSPlaylistBackupDocumentCompletion
    ) {
        this.maxBytes = maxBytes
        completion.complete(openStatus, bytes, message)
    }
}
