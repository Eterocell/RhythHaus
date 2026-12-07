package com.eterocell.rhythhaus.playlistbackup

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class PlatformPlaylistBackupDocumentsIosTest {
    @BeforeTest
    fun resetProvider() {
        IOSPlaylistBackupDocumentBridge.provider = null
    }

    @Test
    fun documentByteBridgeCopiesEmptyAndBinaryPayloads() {
        val bridge = IOSPlaylistBackupDocumentBytes
        assertContentEquals(
            byteArrayOf(), bridge.fromData(bridge.toData(byteArrayOf())))

        val expected =
            ByteArray(65_536) { index -> (index xor (index ushr 8)).toByte() }
        val source = expected.copyOf()
        val data = bridge.toData(source)
        source.fill(0)

        val firstRead = bridge.fromData(data)
        assertContentEquals(expected, firstRead)
        firstRead.fill(0)
        assertContentEquals(expected, bridge.fromData(data))
    }

    @Test
    fun jsonOnlyProviderRejectsInteroperabilityWithoutOpeningJson() {
        var saves = 0
        var opens = 0
        IOSPlaylistBackupDocumentBridge.provider =
            object : IOSPlaylistBackupDocumentProvider {
                override fun saveDocument(
                    fileName: String,
                    bytes: ByteArray,
                    completion: IOSPlaylistBackupDocumentCompletion
                ) {
                    saves++
                    completion.complete(
                        IOSPlaylistBackupDocumentStatus.SUCCESS, null, null)
                }

                override fun openDocument(
                    maxBytes: Int,
                    completion: IOSPlaylistBackupDocumentCompletion
                ) {
                    opens++
                    completion.complete(
                        IOSPlaylistBackupDocumentStatus.CANCELLED, null, null)
                }
            }
        var saved: PlaylistBackupDocumentSaveResult? = null
        var opened: PlaylistBackupDocumentOpenResult? = null
        val launcher =
            iosPlaylistBackupDocumentLauncher({ saved = it }, { opened = it })
        launcher.save("Mix", byteArrayOf(1), PlaylistDocumentFormat.Pls)
        launcher.open(PlaylistDocumentFormat.M3u)
        assertIs<PlaylistBackupDocumentSaveResult.Unavailable>(saved)
        assertIs<PlaylistBackupDocumentOpenResult.Unavailable>(opened)
        assertEquals(0, saves)
        assertEquals(0, opens)
        launcher.save("Mix", byteArrayOf(1))
        launcher.open()
        assertEquals(PlaylistBackupDocumentSaveResult.Success, saved)
        assertEquals(PlaylistBackupDocumentOpenResult.Cancelled, opened)
        assertEquals(1, saves)
        assertEquals(1, opens)
    }

    @AfterTest
    fun clearProvider() {
        IOSPlaylistBackupDocumentBridge.provider = null
    }

    @Test
    fun unavailableProviderProducesDistinctResults() {
        assertEquals(
            PlaylistBackupDocumentSaveResult.Unavailable(
                "iOS document provider is unavailable"),
            iosPlaylistBackupUnavailableSaveResult(),
        )
        assertEquals(
            PlaylistBackupDocumentOpenResult.Unavailable(
                "iOS document provider is unavailable"),
            iosPlaylistBackupUnavailableOpenResult(),
        )
    }

    @Test
    fun completionMapsSuccessCancellationFailureAndOversized() {
        assertEquals(
            PlaylistBackupDocumentSaveResult.Success,
            iosPlaylistBackupSaveResult(
                IOSPlaylistBackupDocumentStatus.SUCCESS, null),
        )
        assertEquals(
            PlaylistBackupDocumentSaveResult.Cancelled,
            iosPlaylistBackupSaveResult(
                IOSPlaylistBackupDocumentStatus.CANCELLED, null),
        )
        assertEquals(
            PlaylistBackupDocumentSaveResult.Failure("failed"),
            iosPlaylistBackupSaveResult(
                IOSPlaylistBackupDocumentStatus.FAILURE, "failed"),
        )
        assertEquals(
            PlaylistBackupDocumentSaveResult.Unavailable("unavailable"),
            iosPlaylistBackupSaveResult(
                IOSPlaylistBackupDocumentStatus.UNAVAILABLE, "unavailable"),
        )

        val bytes = byteArrayOf(1, 2, 3)
        val success =
            assertIs<PlaylistBackupDocumentOpenResult.Success>(
                iosPlaylistBackupOpenResult(
                    IOSPlaylistBackupDocumentStatus.SUCCESS, bytes, null),
            )
        assertContentEquals(
            byteArrayOf(1, 2, 3),
            success.bytes,
            "decoded bytes must be carried through unchanged",
        )
        assertEquals(
            PlaylistBackupDocumentOpenResult.Failure(
                "Document provider returned no bytes"),
            iosPlaylistBackupOpenResult(
                IOSPlaylistBackupDocumentStatus.SUCCESS, null, null),
        )
        assertEquals(
            PlaylistBackupDocumentOpenResult.Cancelled,
            iosPlaylistBackupOpenResult(
                IOSPlaylistBackupDocumentStatus.CANCELLED, null, null),
        )
        assertEquals(
            PlaylistBackupDocumentOpenResult.TooLarge(PlaylistBackupMaxBytes),
            iosPlaylistBackupOpenResult(
                IOSPlaylistBackupDocumentStatus.TOO_LARGE, null, null),
        )
        assertEquals(
            PlaylistBackupDocumentOpenResult.Failure("failed"),
            iosPlaylistBackupOpenResult(
                IOSPlaylistBackupDocumentStatus.FAILURE, null, "failed"),
        )
        assertEquals(
            PlaylistBackupDocumentOpenResult.Unavailable("unavailable"),
            iosPlaylistBackupOpenResult(
                IOSPlaylistBackupDocumentStatus.UNAVAILABLE,
                null,
                "unavailable"),
        )
    }

    @Test
    fun openRejectsProviderBytesOverTheLimit() {
        var bytes = ByteArray(PlaylistBackupMaxBytes)
        IOSPlaylistBackupDocumentBridge.provider =
            object : IOSPlaylistBackupDocumentProvider {
                override fun saveDocument(
                    fileName: String,
                    bytes: ByteArray,
                    completion: IOSPlaylistBackupDocumentCompletion,
                ) = error("Unexpected save")

                override fun openDocument(
                    maxBytes: Int,
                    completion: IOSPlaylistBackupDocumentCompletion,
                ) {
                    completion.complete(
                        IOSPlaylistBackupDocumentStatus.SUCCESS, bytes, null)
                }
            }
        var result: PlaylistBackupDocumentOpenResult? = null
        val launcher = iosPlaylistBackupDocumentLauncher({}, { result = it })

        launcher.open()
        assertSame(
            bytes,
            assertIs<PlaylistBackupDocumentOpenResult.Success>(result).bytes)
        bytes = ByteArray(PlaylistBackupMaxBytes + 1)
        launcher.open()
        assertEquals(
            PlaylistBackupDocumentOpenResult.TooLarge(PlaylistBackupMaxBytes),
            result)
    }

    @Test
    fun formattedSaveRemovesControlCharactersFromSuggestedFileName() {
        val provider = RecordingIosDocumentProvider()
        IOSPlaylistBackupDocumentBridge.provider = provider
        val launcher = iosPlaylistBackupDocumentLauncher({}, {})
        val bytes = byteArrayOf(1)

        launcher.save(
            "Night\n Mix\u0085.PLS", bytes, PlaylistDocumentFormat.Pls)
        assertEquals("Night Mix.PLS", provider.fileName)

        launcher.save("\t\u0007", bytes, PlaylistDocumentFormat.Pls)
        assertEquals("rhythhaus-playlists.pls", provider.fileName)
    }

    @Test
    fun formatAwareSavePassesSelectedExtensionWithoutJsonNormalization() {
        val provider = RecordingIosDocumentProvider()
        IOSPlaylistBackupDocumentBridge.provider = provider
        var saved: PlaylistBackupDocumentSaveResult? = null
        var opened: PlaylistBackupDocumentOpenResult? = null
        val launcher =
            iosPlaylistBackupDocumentLauncher({ saved = it }, { opened = it })

        launcher.save(
            suggestedFileName = "mix",
            bytes = byteArrayOf(1),
            format = PlaylistDocumentFormat.Pls,
        )

        assertEquals("mix.pls", provider.fileName)
        assertEquals(".pls", provider.format)
        assertContentEquals(byteArrayOf(1), provider.savedBytes)
        assertEquals(PlaylistBackupDocumentSaveResult.Success, saved)

        launcher.save("..", byteArrayOf(1), PlaylistDocumentFormat.Pls)
        assertEquals("rhythhaus-playlists.pls", provider.fileName)

        launcher.open(PlaylistDocumentFormat.Pls)
        assertEquals(PlaylistBackupDocumentOpenResult.Cancelled, opened)
        assertEquals(0, provider.jsonSaves)
        assertEquals(0, provider.jsonOpens)
        assertEquals(PlaylistBackupMaxBytes, provider.maxBytes)
        assertEquals(PlaylistDocumentFormat.Pls.mimeTypes, provider.mimeTypes)
    }
}

private class RecordingIosDocumentProvider :
    IOSFormattedPlaylistBackupDocumentProvider {
    var fileName: String? = null
    var format: String? = null
    var savedBytes: ByteArray? = null
    var maxBytes: Int? = null
    var mimeTypes: List<String>? = null
    var jsonSaves = 0
    var jsonOpens = 0

    override fun saveDocument(
        fileName: String,
        bytes: ByteArray,
        completion: IOSPlaylistBackupDocumentCompletion,
    ) {
        jsonSaves++
        completion.complete(IOSPlaylistBackupDocumentStatus.FAILURE, null, null)
    }

    override fun openDocument(
        maxBytes: Int,
        completion: IOSPlaylistBackupDocumentCompletion,
    ) {
        jsonOpens++
        completion.complete(IOSPlaylistBackupDocumentStatus.FAILURE, null, null)
    }

    override fun saveDocumentWithFormat(
        fileName: String,
        bytes: ByteArray,
        format: String,
        completion: IOSPlaylistBackupDocumentCompletion,
    ) {
        this.fileName = fileName
        this.format = format
        this.savedBytes = bytes.copyOf()
        completion.complete(IOSPlaylistBackupDocumentStatus.SUCCESS, null, null)
    }

    override fun openDocumentWithFormats(
        maxBytes: Int,
        mimeTypes: List<String>,
        completion: IOSPlaylistBackupDocumentCompletion,
    ) {
        this.maxBytes = maxBytes
        this.mimeTypes = mimeTypes
        completion.complete(
            IOSPlaylistBackupDocumentStatus.CANCELLED, null, null)
    }
}
