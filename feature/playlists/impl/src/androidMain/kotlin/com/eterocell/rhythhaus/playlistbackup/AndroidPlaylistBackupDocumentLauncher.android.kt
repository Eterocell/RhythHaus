package com.eterocell.rhythhaus.playlistbackup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Remembers the Android document launcher and routes each platform terminal
 * callback to Shared.
 *
 * The returned launcher preserves Android's single active panel behavior and
 * applies the neutral 4 MiB open bound before delivering a feature result.
 */
@Composable
public fun rememberAndroidPlaylistBackupDocumentLauncher(
    onSaveResult: (PlaylistBackupDocumentSaveResult) -> Unit,
    onOpenResult: (PlaylistBackupDocumentOpenResult) -> Unit,
): PlaylistBackupDocumentLauncher {
    val context = LocalContext.current
    val currentSaveResult = rememberUpdatedState(onSaveResult)
    val currentOpenResult = rememberUpdatedState(onOpenResult)
    val scope = rememberCoroutineScope()
    // The launched operation's identity must survive activity recreation, so a
    // callback delivered to the rebuilt coordinator still matches the record it
    // owns. `settled` keeps a duplicate callback for an already-terminal
    // operation from being mistaken for a post-rotation delivery.
    val operationToken = rememberSaveable { mutableStateOf<Long?>(null) }
    val operationSettled = rememberSaveable { mutableStateOf(false) }
    val identity = remember {
        SaveableLauncherIdentity(operationToken, operationSettled)
    }
    val coordinator = remember {
        AndroidPlaylistBackupDocumentCoordinator(
            onSaveResult = { currentSaveResult.value(it) },
            onOpenResult = { currentOpenResult.value(it) },
            ioScope = scope,
            identity = identity,
        )
    }
    val jsonSaveLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument(
                androidPlaylistDocumentMimeType(
                    PlaylistDocumentFormat.RhythHausJson,
                ),
            ),
        ) { uri ->
            coordinator.completeSave(uri) { selected, _ ->
                context.contentResolver.openOutputStream(selected, "w")
            }
        }
    val m3uSaveLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument(
                androidPlaylistDocumentMimeType(PlaylistDocumentFormat.M3u),
            ),
        ) { uri ->
            coordinator.completeSave(uri) { selected, _ ->
                context.contentResolver.openOutputStream(selected, "w")
            }
        }
    val m3u8SaveLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument(
                androidPlaylistDocumentMimeType(PlaylistDocumentFormat.M3u8),
            ),
        ) { uri ->
            coordinator.completeSave(uri) { selected, _ ->
                context.contentResolver.openOutputStream(selected, "w")
            }
        }
    val plsSaveLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument(
                androidPlaylistDocumentMimeType(PlaylistDocumentFormat.Pls),
            ),
        ) { uri ->
            coordinator.completeSave(uri) { selected, _ ->
                context.contentResolver.openOutputStream(selected, "w")
            }
        }
    val openLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()) { uri ->
                coordinator.completeOpen(uri) { selected ->
                    context.contentResolver.openInputStream(selected)
                }
            }

    return remember(
        jsonSaveLauncher,
        m3uSaveLauncher,
        m3u8SaveLauncher,
        plsSaveLauncher,
        openLauncher,
    ) {
        object : PlaylistBackupDocumentLauncher {
            override val isAvailable: Boolean = true

            override fun save(suggestedFileName: String, bytes: ByteArray) {
                save(
                    suggestedFileName,
                    bytes,
                    PlaylistDocumentFormat.RhythHausJson,
                )
            }

            override fun save(
                suggestedFileName: String,
                bytes: ByteArray,
                format: PlaylistDocumentFormat,
            ) {
                coordinator.launchSave(bytes) {
                    val fileName =
                        playlistDocumentFileName(suggestedFileName, format)
                    when (format) {
                        PlaylistDocumentFormat.RhythHausJson ->
                            jsonSaveLauncher.launch(fileName)

                        PlaylistDocumentFormat.M3u ->
                            m3uSaveLauncher.launch(fileName)
                        PlaylistDocumentFormat.M3u8 ->
                            m3u8SaveLauncher.launch(fileName)
                        PlaylistDocumentFormat.Pls ->
                            plsSaveLauncher.launch(fileName)
                    }
                }
            }

            override fun open() {
                open(PlaylistDocumentFormat.RhythHausJson)
            }

            override fun open(format: PlaylistDocumentFormat) {
                coordinator.launchOpen {
                    openLauncher.launch(format.mimeTypes.toTypedArray())
                }
            }
        }
    }
}

internal fun androidPlaylistDocumentMimeType(
    format: PlaylistDocumentFormat,
): String =
    when (format) {
        PlaylistDocumentFormat.RhythHausJson -> PlaylistBackupMimeType
        PlaylistDocumentFormat.M3u -> "audio/x-mpegurl"
        PlaylistDocumentFormat.M3u8 -> "application/vnd.apple.mpegurl"
        PlaylistDocumentFormat.Pls -> "audio/x-scpls"
    }

/**
 * Identity of the document operation a launcher launched.
 *
 * [token] identifies the process-owned record the launcher owns and [settled]
 * records that its terminal callback was already handled, so a duplicate
 * delivery is not mistaken for a post-rotation callback of a newer record. The
 * Android launcher backs this with `rememberSaveable` state so it survives
 * activity recreation; tests use [InMemoryLauncherIdentity].
 */
internal interface AndroidPlaylistBackupLauncherIdentity {
    var token: Long?
    var settled: Boolean
}

internal class InMemoryLauncherIdentity :
    AndroidPlaylistBackupLauncherIdentity {
    override var token: Long? = null
    override var settled: Boolean = false
}

/** Compose-backed identity over saveable state holders. */
internal class SaveableLauncherIdentity(
    private val tokenState: androidx.compose.runtime.MutableState<Long?>,
    private val settledState: androidx.compose.runtime.MutableState<Boolean>,
) : AndroidPlaylistBackupLauncherIdentity {
    override var token: Long?
        get() = tokenState.value
        set(value) {
            tokenState.value = value
        }

    override var settled: Boolean
        get() = settledState.value
        set(value) {
            settledState.value = value
        }
}

internal class AndroidPlaylistBackupDocumentCoordinator(
    private val onSaveResult: (PlaylistBackupDocumentSaveResult) -> Unit,
    private val ioScope: CoroutineScope? = null,
    private val identity: AndroidPlaylistBackupLauncherIdentity =
        InMemoryLauncherIdentity(),
    private val onOpenResult: (PlaylistBackupDocumentOpenResult) -> Unit,
) {
    private val operationGate = PlaylistBackupDocumentOperationGate()

    val isActive: Boolean
        get() = operationGate.isActive

    val hasPendingSavePayload: Boolean
        get() = AndroidPlaylistBackupPendingPayload.bytes != null

    fun launchSave(bytes: ByteArray, launch: () -> Unit) {
        if (!operationGate.tryStart()) {
            onSaveResult(
                PlaylistBackupDocumentSaveResult.Unavailable(
                    "Another document operation is active"))
            return
        }
        identity.token = AndroidPlaylistBackupPendingPayload.store(bytes)
        identity.settled = false
        try {
            launch()
        } catch (exception: Exception) {
            AndroidPlaylistBackupPendingPayload.consume(
                identity.token, AndroidPlaylistBackupOperationKind.Save)
            identity.token = null
            identity.settled = true
            operationGate.finish()
            onSaveResult(
                PlaylistBackupDocumentSaveResult.Failure(
                    exception.message
                        ?: "Could not present save document panel"))
        }
    }

    fun launchOpen(launch: () -> Unit) {
        if (!operationGate.tryStart()) {
            onOpenResult(
                PlaylistBackupDocumentOpenResult.Unavailable(
                    "Another document operation is active"))
            return
        }
        identity.token = AndroidPlaylistBackupPendingPayload.storeOpen()
        identity.settled = false
        try {
            launch()
        } catch (exception: Exception) {
            AndroidPlaylistBackupPendingPayload.consume(
                identity.token, AndroidPlaylistBackupOperationKind.Open)
            identity.token = null
            identity.settled = true
            operationGate.finish()
            onOpenResult(
                PlaylistBackupDocumentOpenResult.Failure(
                    exception.message
                        ?: "Could not present open document panel"))
        }
    }

    fun <T> completeSave(uri: T?, openOutput: (T, ByteArray) -> OutputStream?) {
        if (!claimTerminalCallback(AndroidPlaylistBackupOperationKind.Save)) {
            return
        }
        val bytes =
            AndroidPlaylistBackupPendingPayload.consume(
                identity.token, AndroidPlaylistBackupOperationKind.Save)
        identity.token = null
        identity.settled = true
        if (operationGate.isActive) operationGate.finish()
        if (bytes == null) {
            onSaveResult(
                PlaylistBackupDocumentSaveResult.Failure(
                    "No playlist backup payload was pending"))
            return
        }
        // Activity-result callbacks arrive on the main thread; a 4 MiB write
        // through a remote document provider must not block it.
        ioScope?.launch {
            val result =
                withContext(Dispatchers.IO) {
                    saveAndroidPlaylistBackupDocument(uri, bytes) { selected ->
                        openOutput(selected, bytes)
                    }
                }
            onSaveResult(result)
        }
            ?: onSaveResult(
                saveAndroidPlaylistBackupDocument(uri, bytes) { selected ->
                    openOutput(selected, bytes)
                })
    }

    fun <T> completeOpen(uri: T?, openInput: (T) -> InputStream?) {
        if (!claimTerminalCallback(AndroidPlaylistBackupOperationKind.Open)) {
            return
        }
        AndroidPlaylistBackupPendingPayload.consume(
            identity.token, AndroidPlaylistBackupOperationKind.Open)
        identity.token = null
        identity.settled = true
        if (operationGate.isActive) operationGate.finish()
        ioScope?.launch {
            val result =
                withContext(Dispatchers.IO) {
                    openAndroidPlaylistBackupDocument(uri, openInput)
                }
            onOpenResult(result)
        } ?: onOpenResult(openAndroidPlaylistBackupDocument(uri, openInput))
    }

    /**
     * Decides whether a terminal platform callback belongs to this launcher.
     *
     * Three cases must be told apart:
     * - this launcher already settled its operation, so the delivery is a
     *   duplicate and must not touch a newer operation's record;
     * - this launcher owns a record (token set), so the record must match that
     *   token *and* this callback's operation kind — a stale open callback may
     *   never release or consume a save;
     * - no token is known (the launcher was recreated, or the record outlived
     *   it), so the process-owned record decides: only a record of the same
     *   kind is a legitimate post-recreation delivery.
     */
    private fun claimTerminalCallback(
        kind: AndroidPlaylistBackupOperationKind,
    ): Boolean {
        if (identity.settled) return false
        val ownedToken = identity.token
        if (ownedToken != null) {
            return AndroidPlaylistBackupPendingPayload.matches(ownedToken, kind)
        }
        return AndroidPlaylistBackupPendingPayload.matches(kind)
    }
}

/**
 * Kind of document operation a process-owned record belongs to.
 *
 * A save and an open must never settle each other: the record carries its kind
 * so a stale open callback cannot release or consume an in-flight save.
 */
internal enum class AndroidPlaylistBackupOperationKind {
    Save,
    Open,
}

/**
 * Process-scoped holder for the single in-flight Android document operation.
 *
 * The coordinator is remembered per composition, so an activity recreation
 * (rotation, theme change) would drop its instance field and the pending
 * operation would complete as a failure. The record has no composition
 * dependency and only one document operation can be in flight at a time (the
 * operation gate), so a process singleton is the correct survival boundary;
 * process death loses the record exactly as it would lose the pending panel.
 *
 * Every terminal callback compare-and-consumes the record by [token] *and*
 * [AndroidPlaylistBackupOperationKind], so a duplicate callback for an
 * already-completed save can never consume a newer save's bytes, and an open
 * callback can never touch a save.
 */
internal object AndroidPlaylistBackupPendingPayload {
    private class Record(
        val token: Long,
        val kind: AndroidPlaylistBackupOperationKind,
        val bytes: ByteArray?,
    )

    @Volatile private var record: Record? = null

    private val nextToken = java.util.concurrent.atomic.AtomicLong()

    /** Save bytes of the in-flight save, if the record is a save. */
    val bytes: ByteArray?
        get() =
            record
                ?.takeIf {
                    it.kind == AndroidPlaylistBackupOperationKind.Save
                }
                ?.bytes

    /** Stores a defensive copy and returns the token identifying this save. */
    @Synchronized
    fun store(payload: ByteArray): Long {
        val assigned = nextToken.incrementAndGet()
        record =
            Record(
                assigned,
                AndroidPlaylistBackupOperationKind.Save,
                payload.copyOf())
        return assigned
    }

    /** Claims the process record for an open and returns its token. */
    @Synchronized
    fun storeOpen(): Long {
        val assigned = nextToken.incrementAndGet()
        record = Record(assigned, AndroidPlaylistBackupOperationKind.Open, null)
        return assigned
    }

    @Synchronized
    fun matches(
        expectedToken: Long,
        kind: AndroidPlaylistBackupOperationKind,
    ): Boolean {
        val pending = record ?: return false
        return pending.token == expectedToken && pending.kind == kind
    }

    /**
     * Matches any record of [kind]. Used by a recreated launcher that holds no
     * token of its own: only a same-kind record is a legitimate delivery.
     */
    @Synchronized
    fun matches(kind: AndroidPlaylistBackupOperationKind): Boolean =
        record?.kind == kind

    /**
     * Compare-and-consumes the record and returns the save bytes, if any.
     *
     * The record is only cleared when [token] (when known) and [kind] both
     * match, so a mismatched callback leaves a newer operation untouched.
     */
    @Synchronized
    fun consume(
        token: Long?,
        kind: AndroidPlaylistBackupOperationKind,
    ): ByteArray? {
        val pending = record ?: return null
        if (pending.kind != kind) return null
        if (token != null && pending.token != token) return null
        record = null
        return pending.bytes
    }

    @Synchronized
    fun clear() {
        record = null
    }
}

internal fun <T> saveAndroidPlaylistBackupDocument(
    uri: T?,
    bytes: ByteArray,
    openOutput: (T) -> OutputStream?,
): PlaylistBackupDocumentSaveResult {
    if (uri == null) return PlaylistBackupDocumentSaveResult.Cancelled
    return try {
        val output =
            openOutput(uri)
                ?: return PlaylistBackupDocumentSaveResult.Unavailable(
                    "Selected document cannot be written")
        output.use { it.write(bytes) }
        PlaylistBackupDocumentSaveResult.Success
    } catch (exception: Exception) {
        PlaylistBackupDocumentSaveResult.Failure(
            exception.message ?: "Could not save playlist backup")
    }
}

internal fun <T> openAndroidPlaylistBackupDocument(
    uri: T?,
    openInput: (T) -> InputStream?,
): PlaylistBackupDocumentOpenResult {
    if (uri == null) return PlaylistBackupDocumentOpenResult.Cancelled
    return try {
        val input =
            openInput(uri)
                ?: return PlaylistBackupDocumentOpenResult.Unavailable(
                    "Selected document cannot be read")
        val bytes = input.use(::readAndroidPlaylistBackupBounded)
        if (bytes.size > PlaylistBackupMaxBytes) {
            PlaylistBackupDocumentOpenResult.TooLarge(PlaylistBackupMaxBytes)
        } else {
            PlaylistBackupDocumentOpenResult.Success(bytes)
        }
    } catch (exception: Exception) {
        PlaylistBackupDocumentOpenResult.Failure(
            exception.message ?: "Could not open playlist backup")
    }
}

internal fun readAndroidPlaylistBackupBounded(input: InputStream): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var remaining = PlaylistBackupMaxBytes + 1
    while (remaining > 0) {
        val count = input.read(buffer, 0, minOf(buffer.size, remaining))
        if (count < 0) break
        if (count == 0) {
            val byte = input.read()
            if (byte < 0) break
            output.write(byte)
            remaining -= 1
            continue
        }
        output.write(buffer, 0, count)
        remaining -= count
    }
    return output.toByteArray()
}
