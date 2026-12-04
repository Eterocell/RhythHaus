package com.eterocell.rhythhaus.playlistbackup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PlatformPlaylistBackupDocumentsAndroidTest {
    private val uri = "content://rhythhaus/backup"

    @BeforeTest
    fun resetPendingPayloadBeforeTest() {
        AndroidPlaylistBackupPendingPayload.clear()
    }

    @AfterTest
    fun clearPendingPayload() {
        AndroidPlaylistBackupPendingPayload.clear()
    }

    @Test
    fun selectedFormatUsesItsCreateDocumentMimeType() {
        assertEquals(
            PlaylistBackupMimeType,
            androidPlaylistDocumentMimeType(
                PlaylistDocumentFormat.RhythHausJson),
        )
        assertEquals(
            "audio/x-mpegurl",
            androidPlaylistDocumentMimeType(PlaylistDocumentFormat.M3u),
        )
        assertEquals(
            "application/vnd.apple.mpegurl",
            androidPlaylistDocumentMimeType(PlaylistDocumentFormat.M3u8),
        )
        assertEquals(
            "audio/x-scpls",
            androidPlaylistDocumentMimeType(PlaylistDocumentFormat.Pls),
        )
    }

    @Test
    fun saveWritesCompletePayloadExactlyOnce() {
        val payload = byteArrayOf(1, 2, 3, 4)
        val output = ByteArrayOutputStream()
        var opens = 0

        val result =
            saveAndroidPlaylistBackupDocument(uri, payload) {
                opens += 1
                output
            }

        assertIs<PlaylistBackupDocumentSaveResult.Success>(result)
        assertEquals(1, opens)
        assertContentEquals(payload, output.toByteArray())
    }

    @Test
    fun nullSaveSelectionIsCancellationAndNullStreamIsUnavailable() {
        assertIs<PlaylistBackupDocumentSaveResult.Cancelled>(
            saveAndroidPlaylistBackupDocument(null, byteArrayOf(1)) {
                error("unused")
            })
        assertIs<PlaylistBackupDocumentSaveResult.Unavailable>(
            saveAndroidPlaylistBackupDocument(uri, byteArrayOf(1)) { null })
    }

    @Test
    fun saveExceptionIsFailure() {
        assertIs<PlaylistBackupDocumentSaveResult.Failure>(
            saveAndroidPlaylistBackupDocument(uri, byteArrayOf(1)) {
                error("open failed")
            },
        )
    }

    @Test
    fun openAcceptsExactLimitAndRejectsLimitPlusOne() {
        val exact = ByteArray(PlaylistBackupMaxBytes)
        val success =
            openAndroidPlaylistBackupDocument(uri) {
                ByteArrayInputStream(exact)
            }
        assertContentEquals(
            exact,
            assertIs<PlaylistBackupDocumentOpenResult.Success>(success).bytes)

        val oversized =
            openAndroidPlaylistBackupDocument(uri) {
                ByteArrayInputStream(ByteArray(PlaylistBackupMaxBytes + 1))
            }
        assertEquals(
            PlaylistBackupDocumentOpenResult.TooLarge(PlaylistBackupMaxBytes),
            oversized)
    }

    @Test
    fun nullOpenSelectionUnavailableStreamAndExceptionAreDistinct() {
        assertIs<PlaylistBackupDocumentOpenResult.Cancelled>(
            openAndroidPlaylistBackupDocument(null) { error("unused") })
        assertIs<PlaylistBackupDocumentOpenResult.Unavailable>(
            openAndroidPlaylistBackupDocument(uri) { null })
        assertIs<PlaylistBackupDocumentOpenResult.Failure>(
            openAndroidPlaylistBackupDocument(uri) { error("open failed") })
    }

    @Test
    fun boundedReaderMakesProgressAfterZeroLengthRead() {
        val input = ZeroThenBytesInputStream(byteArrayOf(1, 2, 3))

        assertContentEquals(
            byteArrayOf(1, 2, 3), readAndroidPlaylistBackupBounded(input))
    }

    @Test
    fun saveThenOverlappingOpenUsesSaveChannelAndReleasesPayloadOnCancellation() {
        val saveResults = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val openResults = mutableListOf<PlaylistBackupDocumentOpenResult>()
        val coordinator =
            AndroidPlaylistBackupDocumentCoordinator(
                saveResults::add, onOpenResult = openResults::add)
        val payload = byteArrayOf(1, 2)

        coordinator.launchSave(payload) {}
        coordinator.launchOpen { error("overlapping open must not launch") }
        coordinator.completeSave<String>(null) { _, _ ->
            error("cancel must not write")
        }

        assertIs<PlaylistBackupDocumentOpenResult.Unavailable>(
            openResults.single())
        assertIs<PlaylistBackupDocumentSaveResult.Cancelled>(
            saveResults.single())
        assertEquals(false, coordinator.hasPendingSavePayload)
        assertEquals(false, coordinator.isActive)
    }

    @Test
    fun openThenOverlappingSaveUsesSaveChannelAndReleasesOnSuccess() {
        val saveResults = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val openResults = mutableListOf<PlaylistBackupDocumentOpenResult>()
        val coordinator =
            AndroidPlaylistBackupDocumentCoordinator(
                saveResults::add, onOpenResult = openResults::add)

        coordinator.launchOpen {}
        coordinator.launchSave(byteArrayOf(1)) {
            error("overlapping save must not launch")
        }
        coordinator.completeOpen("uri") { ByteArrayInputStream(byteArrayOf(4)) }

        assertIs<PlaylistBackupDocumentSaveResult.Unavailable>(
            saveResults.single())
        assertContentEquals(
            byteArrayOf(4),
            assertIs<PlaylistBackupDocumentOpenResult.Success>(
                    openResults.single())
                .bytes)
        assertEquals(false, coordinator.hasPendingSavePayload)
        assertEquals(false, coordinator.isActive)
    }

    @Test
    fun successfulSaveCallbackConsumesPayloadOnceAndReleasesGate() {
        val results = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val coordinator =
            AndroidPlaylistBackupDocumentCoordinator(results::add) {}
        val output = ByteArrayOutputStream()

        coordinator.launchSave(byteArrayOf(7, 8)) {}
        coordinator.completeSave("uri") { _, _ -> output }

        assertContentEquals(byteArrayOf(7, 8), output.toByteArray())
        assertIs<PlaylistBackupDocumentSaveResult.Success>(results.single())
        assertEquals(false, coordinator.hasPendingSavePayload)
        assertEquals(false, coordinator.isActive)
    }

    @Test
    fun synchronousLaunchExceptionsClearPayloadReleaseGateAndUseCorrectChannel() {
        val saveResults = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val openResults = mutableListOf<PlaylistBackupDocumentOpenResult>()
        val coordinator =
            AndroidPlaylistBackupDocumentCoordinator(
                saveResults::add, onOpenResult = openResults::add)

        coordinator.launchSave(byteArrayOf(1)) { error("save launch") }
        assertIs<PlaylistBackupDocumentSaveResult.Failure>(saveResults.single())
        assertEquals(false, coordinator.hasPendingSavePayload)
        assertEquals(false, coordinator.isActive)

        coordinator.launchOpen { error("open launch") }
        assertIs<PlaylistBackupDocumentOpenResult.Failure>(openResults.single())
        assertEquals(false, coordinator.isActive)
    }

    /**
     * The save payload must survive activity recreation: the document panel
     * result is delivered to a NEW coordinator after the composition is
     * rebuilt, so the pending bytes cannot live in the old coordinator's
     * instance state.
     */
    @Test
    fun recreatedCoordinatorCompletesPendingSaveFromProcessScopedPayload() {
        val saveResults = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val openResults = mutableListOf<PlaylistBackupDocumentOpenResult>()
        val payload = byteArrayOf(9, 8, 7)
        AndroidPlaylistBackupDocumentCoordinator(
                saveResults::add, onOpenResult = openResults::add)
            .launchSave(payload) {}

        val recreated =
            AndroidPlaylistBackupDocumentCoordinator(
                saveResults::add, onOpenResult = openResults::add)
        recreated.completeSave(uri) { selected, bytes ->
            assertEquals(uri, selected)
            assertContentEquals(payload, bytes)
            ByteArrayOutputStream().apply { write(bytes) }
        }

        assertIs<PlaylistBackupDocumentSaveResult.Success>(saveResults.single())
        assertEquals(false, recreated.hasPendingSavePayload)
    }

    /**
     * A late callback for a save that a newer save replaced must not consume
     * the newer payload (a fresh coordinator after activity recreation holds no
     * token of its own, so only the token check can tell them apart).
     */
    @Test
    fun staleSaveCallbackCannotConsumeNewerPayload() {
        val firstResults = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val first =
            AndroidPlaylistBackupDocumentCoordinator(firstResults::add) {}
        first.launchSave(byteArrayOf(1, 1)) {}

        val secondResults = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val second =
            AndroidPlaylistBackupDocumentCoordinator(secondResults::add) {}
        second.launchSave(byteArrayOf(2, 2)) {}

        first.completeSave("uri") { _, _ ->
            error("stale callback must not write")
        }

        assertTrue(firstResults.isEmpty())
        assertEquals(true, second.hasPendingSavePayload)

        second.completeSave("uri") { _, bytes ->
            ByteArrayOutputStream().apply { write(bytes) }
        }
        assertIs<PlaylistBackupDocumentSaveResult.Success>(
            secondResults.single())
    }

    /** A second save must not overwrite the payload of the save in flight. */
    @Test
    fun overlappingSaveIsRejectedWithoutReplacingPendingPayload() {
        val results = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val coordinator =
            AndroidPlaylistBackupDocumentCoordinator(results::add) {}

        coordinator.launchSave(byteArrayOf(1, 2)) {}
        coordinator.launchSave(byteArrayOf(9, 9)) {
            error("overlapping save must not launch")
        }

        assertIs<PlaylistBackupDocumentSaveResult.Unavailable>(results.single())

        val output = ByteArrayOutputStream()
        coordinator.completeSave("uri") { _, _ -> output }
        assertContentEquals(byteArrayOf(1, 2), output.toByteArray())
    }

    /** A throwing stream write must surface as a failure, never as success. */
    @Test
    fun saveWriteFailureIsFailure() {
        val results = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val coordinator =
            AndroidPlaylistBackupDocumentCoordinator(results::add) {}
        coordinator.launchSave(byteArrayOf(1)) {}

        coordinator.completeSave("uri") { _, _ ->
            object : java.io.OutputStream() {
                override fun write(b: Int) = error("disk full")
            }
        }

        assertIs<PlaylistBackupDocumentSaveResult.Failure>(results.single())
        assertEquals(false, coordinator.isActive)
    }

    /**
     * A duplicate callback delivered to coordinator A after A already completed
     * its own save must not consume the payload of a newer save started by
     * coordinator B (regression for the A-completed/B-pending/A-callback case).
     */
    @Test
    fun completedSaveDuplicateCallbackCannotConsumeNewerCoordinatorsPayload() {
        val aResults = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val a = AndroidPlaylistBackupDocumentCoordinator(aResults::add) {}
        val bResults = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val b = AndroidPlaylistBackupDocumentCoordinator(bResults::add) {}

        // A completes its own save (cancelled selection still settles A).
        a.launchSave(byteArrayOf(1, 1)) {}
        a.completeSave<String>(null) { _, _ -> error("cancel must not write") }
        assertIs<PlaylistBackupDocumentSaveResult.Cancelled>(aResults.single())

        // B starts a newer save with a distinct payload.
        b.launchSave(byteArrayOf(2, 2)) {}

        // A duplicate callback to A must be ignored, not consume B's payload.
        a.completeSave("uri") { _, _ -> error("duplicate must not write") }
        assertEquals(1, aResults.size)
        assertEquals(true, b.hasPendingSavePayload)

        val output = ByteArrayOutputStream()
        b.completeSave("uri") { _, bytes ->
            output
        }
        assertContentEquals(byteArrayOf(2, 2), output.toByteArray())
        assertIs<PlaylistBackupDocumentSaveResult.Success>(bResults.single())
    }

    /**
     * A stale open callback must not release or consume an in-flight save: the
     * process record carries its operation kind, so a mismatched callback is a
     * no-op and leaves the save's gate and payload untouched.
     */
    @Test
    fun staleOpenCallbackCannotReleaseInFlightSave() {
        val saveResults = mutableListOf<PlaylistBackupDocumentSaveResult>()
        val openResults = mutableListOf<PlaylistBackupDocumentOpenResult>()
        val saving =
            AndroidPlaylistBackupDocumentCoordinator(
                saveResults::add, onOpenResult = openResults::add)
        saving.launchSave(byteArrayOf(3, 3)) {}

        // A stale coordinator (no token of its own) delivers an open callback.
        val staleOpenResults = mutableListOf<PlaylistBackupDocumentOpenResult>()
        AndroidPlaylistBackupDocumentCoordinator(
                { _ -> }, onOpenResult = staleOpenResults::add)
            .completeOpen("uri") { ByteArrayInputStream(byteArrayOf(4)) }

        assertTrue(staleOpenResults.isEmpty())
        assertEquals(true, saving.hasPendingSavePayload)
        assertEquals(true, saving.isActive)

        val output = ByteArrayOutputStream()
        saving.completeSave("uri") { _, bytes ->
            output
        }
        assertContentEquals(byteArrayOf(3, 3), output.toByteArray())
        assertIs<PlaylistBackupDocumentSaveResult.Success>(saveResults.single())
    }

    /**
     * A legitimate open callback after activity recreation must complete from
     * the process-owned record even though the recreated coordinator's own gate
     * is inactive (regression for the rotation-drops-open case).
     */
    @Test
    fun recreatedCoordinatorCompletesPendingOpenFromProcessRecord() {
        val openResults = mutableListOf<PlaylistBackupDocumentOpenResult>()
        // The identity survives recreation, mirroring rememberSaveable state.
        val identity = InMemoryLauncherIdentity()
        AndroidPlaylistBackupDocumentCoordinator(
                { _ -> }, onOpenResult = { _ -> }, identity = identity)
            .launchOpen {}

        val rotated =
            AndroidPlaylistBackupDocumentCoordinator(
                { _ -> }, onOpenResult = openResults::add, identity = identity)
        rotated.completeOpen("uri") {
            ByteArrayInputStream(byteArrayOf(5))
        }

        assertContentEquals(
            byteArrayOf(5),
            assertIs<PlaylistBackupDocumentOpenResult.Success>(
                    openResults.single())
                .bytes)
        assertEquals(false, rotated.hasPendingSavePayload)
    }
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
