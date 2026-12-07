package com.eterocell.rhythhaus.playlistbackup

import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.PlaylistImportMutation
import com.eterocell.rhythhaus.library.ui.PlaylistImportOwnerResult
import com.eterocell.rhythhaus.library.ui.PlaylistReadFailedMessage
import com.eterocell.rhythhaus.library.ui.PlaylistSnapshot
import com.eterocell.rhythhaus.library.ui.PlaylistStateAction
import com.eterocell.rhythhaus.library.ui.PlaylistStateOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

/**
 * Current serialized backup operation; exactly one operation owns the
 * controller at a time.
 */
public enum class PlaylistBackupOperation {
    Idle,
    Exporting,
    Saving,
    Opening,
    Planning,
    Importing,
}

/**
 * User-visible backup failure category used to select the corresponding
 * localized error.
 */
public enum class PlaylistBackupUiError {
    Unavailable,
    ReadFailed,
    WriteFailed,
    Oversized,
    Malformed,
    InvalidData,
    Checksum,
    UnsupportedVersion,
    StalePreview,
    ExportMissingPlaylist,
    ExportMissingTrack,
    ExportMissingDuration,
    ExportInvalidDuration,
    ExportInvalidData,
    RepositoryFailed,
    ExportInvalidBackupData,
    ExportBackupLimitExceeded,
}

/**
 * Immutable source entry rendered in an import preview; value equality applies.
 */
public data class PlaylistBackupEntryView(
    val title: String,
    val artist: String,
    val album: String,
    val durationSeconds: Int
)

/**
 * Classifies an import-preview entry as unmatched or as having ambiguous
 * candidates.
 */
public enum class PlaylistBackupIssueKind {
    Unmatched,
    Ambiguous
}

/**
 * Immutable source issue rendered in an import preview; value equality applies.
 */
public data class PlaylistBackupIssue(
    val playlistIndex: Int,
    val entryIndex: Int,
    val kind: PlaylistBackupIssueKind,
    val entry: PlaylistBackupEntryView
)

/** Immutable preview counts; value equality applies. */
public data class PlaylistBackupCounts(
    val restorable: Int,
    val unmatched: Int,
    val ambiguous: Int
)

/** Immutable per-playlist preview report; value equality applies. */
public data class PlaylistBackupPlaylistReport(
    val sourcePlaylistIndex: Int,
    val sourceName: String,
    val counts: PlaylistBackupCounts
)

/** Immutable import preview; value equality applies. */
public data class PlaylistBackupPreview(
    val libraryRevision: Long,
    val reports: List<PlaylistBackupPlaylistReport>,
    val issues: List<PlaylistBackupIssue>,
    val totals: PlaylistBackupCounts,
    val canConfirm: Boolean
)

/** Immutable completed import outcome; value equality applies. */
public data class PlaylistBackupImportResult(
    val playlistsToCreate: Int,
    val playlistsSkipped: Int,
    val entries: PlaylistBackupCounts
)

internal fun PlaylistImportPlan.toPreview(): PlaylistBackupPreview =
    PlaylistBackupPreview(
        libraryRevision = libraryRevision,
        reports =
            reports.map {
                PlaylistBackupPlaylistReport(
                    it.sourcePlaylistIndex,
                    it.sourceName,
                    PlaylistBackupCounts(
                        it.counts.restorable,
                        it.counts.unmatched,
                        it.counts.ambiguous))
            },
        issues =
            issues.map {
                PlaylistBackupIssue(
                    it.playlistIndex,
                    it.entryIndex,
                    when (it.kind) {
                        PlaylistImportIssueKind.UNMATCHED ->
                            PlaylistBackupIssueKind.Unmatched
                        PlaylistImportIssueKind.AMBIGUOUS ->
                            PlaylistBackupIssueKind.Ambiguous
                    },
                    PlaylistBackupEntryView(
                        it.entry.title,
                        it.entry.artist,
                        it.entry.album,
                        it.entry.durationSeconds))
            },
        totals =
            PlaylistBackupCounts(
                totals.entries.restorable,
                totals.entries.unmatched,
                totals.entries.ambiguous),
        canConfirm = playlists.isNotEmpty(),
    )

/** Immutable backup surface state; value equality applies. */
public data class PlaylistBackupUiState(
    val operation: PlaylistBackupOperation = PlaylistBackupOperation.Idle,
    val preview: PlaylistBackupPreview? = null,
    val result: PlaylistBackupImportResult? = null,
    val error: PlaylistBackupUiError? = null,
) {
    /** Whether a serialized document or import operation is active. */
    public val isBusy: Boolean
        get() = operation != PlaylistBackupOperation.Idle
}

/** Reducer action for the public backup surface. */
public sealed interface PlaylistBackupUiAction {
    /**
     * Starts [operation] and clears a prior error; value equality uses
     * [operation].
     */
    public data class OperationStarted(val operation: PlaylistBackupOperation) :
        PlaylistBackupUiAction

    /** Settles a platform panel cancellation. */
    public data object PanelCancelled : PlaylistBackupUiAction

    /** Settles a document operation without a result. */
    public data object OperationCancelled : PlaylistBackupUiAction

    /**
     * Publishes an import [preview]; value equality uses the immutable preview.
     */
    public data class PreviewReady(val preview: PlaylistBackupPreview) :
        PlaylistBackupUiAction

    /** Dismisses the active import preview. */
    public data object DismissPreview : PlaylistBackupUiAction

    /** Dismisses the completed import result. */
    public data object DismissResult : PlaylistBackupUiAction

    /**
     * Publishes the committed import [result]; value equality uses the
     * immutable result.
     */
    public data class ImportSucceeded(val result: PlaylistBackupImportResult) :
        PlaylistBackupUiAction

    /**
     * Settles the operation with [error]; value equality uses the failure
     * category.
     */
    public data class Failed(val error: PlaylistBackupUiError) :
        PlaylistBackupUiAction

    /** Clears the current recoverable error. */
    public data object ClearError : PlaylistBackupUiAction
}

internal fun reducePlaylistBackupUiState(
    state: PlaylistBackupUiState,
    action: PlaylistBackupUiAction,
): PlaylistBackupUiState =
    when (action) {
        is PlaylistBackupUiAction.OperationStarted ->
            state.copy(operation = action.operation, error = null)

        PlaylistBackupUiAction.PanelCancelled ->
            state.copy(operation = PlaylistBackupOperation.Idle, error = null)

        PlaylistBackupUiAction.OperationCancelled ->
            state.copy(operation = PlaylistBackupOperation.Idle, error = null)

        is PlaylistBackupUiAction.PreviewReady ->
            state.copy(
                operation = PlaylistBackupOperation.Idle,
                preview = action.preview,
                result = null,
                error = null,
            )

        PlaylistBackupUiAction.DismissPreview ->
            state.copy(preview = null, error = null)

        PlaylistBackupUiAction.DismissResult ->
            state.copy(result = null, error = null)

        is PlaylistBackupUiAction.ImportSucceeded ->
            state.copy(
                operation = PlaylistBackupOperation.Idle,
                preview = null,
                result = action.result,
                error = null,
            )

        is PlaylistBackupUiAction.Failed ->
            state.copy(
                operation = PlaylistBackupOperation.Idle, error = action.error)

        PlaylistBackupUiAction.ClearError -> state.copy(error = null)
    }

internal sealed interface PlaylistBackupExportPreparation {
    data class Ready(val bytes: ByteArray) : PlaylistBackupExportPreparation

    data class Failed(val error: PlaylistBackupUiError) :
        PlaylistBackupExportPreparation
}

internal suspend fun preparePlaylistBackupExport(
    snapshot: PlaylistSnapshot,
    authoritativeTracks: List<LibraryTrack>,
    exportedAtEpochMillis: Long,
    dispatcher: CoroutineDispatcher,
    validate: (ByteArray) -> PlaylistBackupDecodeResult =
        PlaylistBackupCodec::decode,
): PlaylistBackupExportPreparation =
    withContext(dispatcher) {
        when (val exported =
            exportPlaylistBackup(
                snapshot, authoritativeTracks, exportedAtEpochMillis)) {
            is PlaylistBackupExportResult.Failure ->
                PlaylistBackupExportPreparation.Failed(
                    when (exported.error) {
                        PlaylistBackupExportError.MISSING_TRACK ->
                            PlaylistBackupUiError.ExportMissingTrack
                        PlaylistBackupExportError.MISSING_DURATION ->
                            PlaylistBackupUiError.ExportMissingDuration
                        PlaylistBackupExportError.INVALID_DURATION ->
                            PlaylistBackupUiError.ExportInvalidDuration
                        PlaylistBackupExportError.INVALID_DATA ->
                            PlaylistBackupUiError.ExportInvalidBackupData
                        PlaylistBackupExportError.LIMIT_EXCEEDED ->
                            PlaylistBackupUiError.ExportBackupLimitExceeded
                    },
                )

            is PlaylistBackupExportResult.Success ->
                when (val decoded = validate(exported.bytes)) {
                    is PlaylistBackupDecodeResult.Success ->
                        PlaylistBackupExportPreparation.Ready(exported.bytes)
                    is PlaylistBackupDecodeResult.Invalid ->
                        PlaylistBackupExportPreparation.Failed(
                            playlistBackupUiError(decoded.error))
                }
        }
    }

internal sealed interface PlaylistBackupImportPreparation {
    data class Ready(val plan: PlaylistImportPlan) :
        PlaylistBackupImportPreparation

    data class Failed(val error: PlaylistBackupUiError) :
        PlaylistBackupImportPreparation
}

internal suspend fun preparePlaylistBackupImport(
    bytes: ByteArray,
    destinationTracks: List<LibraryTrack>,
    existingPlaylistNames: List<String>,
    importedSuffix: String,
    libraryRevision: Long,
    dispatcher: CoroutineDispatcher,
): PlaylistBackupImportPreparation =
    withContext(dispatcher) {
        when (val decoded = PlaylistBackupCodec.decode(bytes)) {
            is PlaylistBackupDecodeResult.Invalid ->
                PlaylistBackupImportPreparation.Failed(
                    playlistBackupUiError(decoded.error))

            is PlaylistBackupDecodeResult.Success ->
                PlaylistBackupImportPreparation.Ready(
                    planPlaylistImport(
                        document = decoded.document,
                        destinationTracks = destinationTracks,
                        existingPlaylistNames = existingPlaylistNames,
                        importedSuffix = importedSuffix,
                        libraryRevision = libraryRevision,
                    ),
                )
        }
    }

internal fun playlistBackupUiError(
    error: PlaylistBackupValidationError
): PlaylistBackupUiError =
    when (error) {
        PlaylistBackupValidationError.INPUT_TOO_LARGE ->
            PlaylistBackupUiError.Oversized

        PlaylistBackupValidationError.INVALID_CHECKSUM ->
            PlaylistBackupUiError.Checksum

        PlaylistBackupValidationError.UNSUPPORTED_FORMAT,
        PlaylistBackupValidationError.UNSUPPORTED_VERSION,
        -> PlaylistBackupUiError.UnsupportedVersion

        PlaylistBackupValidationError.PLAYLIST_LIMIT_EXCEEDED,
        PlaylistBackupValidationError.PLAYLIST_ENTRY_LIMIT_EXCEEDED,
        PlaylistBackupValidationError.TOTAL_ENTRY_LIMIT_EXCEEDED,
        PlaylistBackupValidationError.STRING_LIMIT_EXCEEDED,
        PlaylistBackupValidationError.BLANK_PLAYLIST_NAME,
        PlaylistBackupValidationError.INVALID_DURATION,
        -> PlaylistBackupUiError.InvalidData

        else -> PlaylistBackupUiError.Malformed
    }

/**
 * Confirmation settlement and its authoritative publication snapshot.
 *
 * Value equality covers the feature state, optional confirmed snapshot, and
 * optional revision.
 */
public data class PlaylistBackupImportConfirmation(
    val state: PlaylistBackupUiState,
    val confirmedSnapshot: PlaylistSnapshot?,
    val playlistPublicationRevision: Long? = null,
) {
    /** Publishes the refreshed snapshot or enables a read-only retry. */
    public val playlistPublication: PlaylistStateAction?
        get() {
            val revision = playlistPublicationRevision ?: return null
            val snapshot = confirmedSnapshot
            return if (snapshot == null) {
                PlaylistStateAction.ReadFailed(
                    PlaylistReadFailedMessage, revision)
            } else {
                PlaylistStateAction.SnapshotConfirmed(snapshot, revision)
            }
        }
}

/**
 * Atomically validates that an import preview still belongs to the
 * authoritative library revision.
 *
 * [withCurrentRevision] invokes its block only for the expected revision,
 * returns one terminal [PlaylistBackupRevisionGuardResult], and rethrows
 * cancellation unchanged.
 */
public interface PlaylistBackupRevisionGuard {
    /**
     * Runs [block] only while [expectedRevision] is authoritative, rethrowing
     * cancellation unchanged.
     */
    public suspend fun <T> withCurrentRevision(
        expectedRevision: Long,
        block: suspend () -> T,
    ): PlaylistBackupRevisionGuardResult<T>
}

/** Terminal result of one revision-guarded operation. */
public sealed interface PlaylistBackupRevisionGuardResult<out T> {
    /**
     * The block ran while its expected revision was current; [value] uses value
     * equality.
     */
    public data class Current<T>(val value: T) :
        PlaylistBackupRevisionGuardResult<T>

    /** The expected revision was rejected before the block could run. */
    public data object Stale : PlaylistBackupRevisionGuardResult<Nothing>
}

/**
 * Serializes document presentation and settles each terminal platform callback
 * once.
 *
 * All public transitions reduce feature state. It rejects stale results,
 * preserves the operation gate through panel presentation, performs imports
 * transactionally through [revisionGuard], and rethrows [CancellationException]
 * unchanged.
 */
public class PlaylistBackupController
internal constructor(
    private val owner: PlaylistStateOwner,
    private val dispatcher: CoroutineDispatcher,
    private val launcher: PlaylistBackupDocumentLauncher,
    private val revisionGuard: PlaylistBackupRevisionGuard,
) {
    private val gate = PlaylistBackupDocumentOperationGate()
    private var openFormat = PlaylistDocumentFormat.RhythHausJson
    /**
     * The single retained import plan. Only the latest preview is reachable
     * through [PlaylistBackupUiState.preview], so retaining every plan would
     * leak the full track lists of superseded imports for the controller
     * lifetime. A new open replaces the slot, and a committed import clears it
     * before attempting to refresh the playlist snapshot.
     */
    private var previewPlan: Pair<PlaylistBackupPreview, PlaylistImportPlan>? =
        null

    /** Test seam: number of retained import plans (0 or 1). */
    internal val previewPlanCountForTest: Int
        get() = if (previewPlan == null) 0 else 1

    /**
     * Single-flight claim for imports. Two confirmations can arrive from the
     * same UI frame (the app-level busy check is a TOCTOU snapshot); exactly
     * one may run the guarded import, the other returns the caller state
     * unchanged.
     */
    private val importInFlight = MutableStateFlow(false)

    /**
     * Prepares and validates export bytes before requesting save, rejecting
     * overlap and rethrowing cancellation.
     */
    public suspend fun beginExport(
        state: PlaylistBackupUiState,
        snapshot: PlaylistSnapshot,
        authoritativeTracks: List<LibraryTrack>,
        exportedAtEpochMillis: Long,
        format: PlaylistDocumentFormat = PlaylistDocumentFormat.RhythHausJson,
        playlistId: String? = null,
        canReadTrack: (AudioSource) -> Boolean = { false },
    ): PlaylistBackupUiState {
        if (!gate.tryStart()) return state
        val exporting =
            reduce(
                state,
                PlaylistBackupUiAction.OperationStarted(
                    PlaylistBackupOperation.Exporting))
        return try {
            when (val preparation =
                if (format == PlaylistDocumentFormat.RhythHausJson) {
                    preparePlaylistBackupExport(
                        snapshot,
                        authoritativeTracks,
                        exportedAtEpochMillis,
                        dispatcher)
                } else {
                    withContext(dispatcher) {
                        val byId = authoritativeTracks.associateBy { it.id }
                        if (playlistId == null ||
                            snapshot.playlist(playlistId) == null) {
                            PlaylistBackupExportPreparation.Failed(
                                PlaylistBackupUiError.ExportMissingPlaylist)
                        } else if (snapshot.entries(playlistId).any { occurrence
                            ->
                            val track = byId[occurrence.trackId]
                            track == null || !canReadTrack(track.audioSource)
                        }) {
                            PlaylistBackupExportPreparation.Failed(
                                PlaylistBackupUiError.ExportMissingTrack)
                        } else {
                            when (val result =
                                exportPlaylistInteroperability(
                                    snapshot,
                                    playlistId,
                                    authoritativeTracks,
                                    format.interoperabilityFormat())) {
                                is PlaylistInteroperabilityExportResult.Success ->
                                    PlaylistBackupExportPreparation.Ready(
                                        result.bytes)
                                is PlaylistInteroperabilityExportResult.Failure ->
                                    PlaylistBackupExportPreparation.Failed(
                                        when (result.reason) {
                                            PlaylistInteroperabilityExportFailureReason
                                                .PlaylistMissing ->
                                                PlaylistBackupUiError
                                                    .ExportMissingPlaylist
                                            PlaylistInteroperabilityExportFailureReason
                                                .TrackMissing ->
                                                PlaylistBackupUiError
                                                    .ExportMissingTrack
                                            PlaylistInteroperabilityExportFailureReason
                                                .DurationMissing ->
                                                PlaylistBackupUiError
                                                    .ExportMissingDuration
                                            PlaylistInteroperabilityExportFailureReason
                                                .InvalidDuration ->
                                                PlaylistBackupUiError
                                                    .ExportInvalidDuration
                                            PlaylistInteroperabilityExportFailureReason
                                                .InvalidData ->
                                                PlaylistBackupUiError
                                                    .ExportInvalidData
                                        })
                            }
                        }
                    }
                }) {
                is PlaylistBackupExportPreparation.Failed ->
                    settle(
                        exporting,
                        PlaylistBackupUiAction.Failed(preparation.error))
                is PlaylistBackupExportPreparation.Ready -> {
                    if (!launcher.isAvailable)
                        return settle(
                            exporting,
                            PlaylistBackupUiAction.Failed(
                                PlaylistBackupUiError.Unavailable))
                    val saving =
                        reduce(
                            exporting,
                            PlaylistBackupUiAction.OperationStarted(
                                PlaylistBackupOperation.Saving))
                    launcher.save(
                        playlistId?.let { snapshot.playlist(it)?.name }
                            ?: "rhythhaus-playlists",
                        preparation.bytes,
                        format,
                    )
                    saving
                }
            }
        } catch (cancelled: CancellationException) {
            gate.finish()
            throw cancelled
        } catch (_: Exception) {
            settle(
                exporting,
                PlaylistBackupUiAction.Failed(
                    PlaylistBackupUiError.WriteFailed))
        }
    }

    /**
     * Requests open when no other document operation is active, otherwise
     * retaining [state].
     */
    public fun beginOpen(
        state: PlaylistBackupUiState,
        format: PlaylistDocumentFormat = PlaylistDocumentFormat.RhythHausJson,
    ): PlaylistBackupUiState {
        if (!gate.tryStart()) return state
        openFormat = format
        val opening =
            reduce(
                state,
                PlaylistBackupUiAction.OperationStarted(
                    PlaylistBackupOperation.Opening))
        return try {
            if (!launcher.isAvailable)
                settle(
                    opening,
                    PlaylistBackupUiAction.Failed(
                        PlaylistBackupUiError.Unavailable))
            else {
                launcher.open(format)
                opening
            }
        } catch (cancelled: CancellationException) {
            gate.finish()
            throw cancelled
        } catch (_: Exception) {
            settle(
                opening,
                PlaylistBackupUiAction.Failed(PlaylistBackupUiError.ReadFailed))
        }
    }

    /**
     * Settles one save result, ignoring duplicate or stale terminal delivery.
     */
    public fun receiveSave(
        state: PlaylistBackupUiState,
        result: PlaylistBackupDocumentSaveResult
    ): PlaylistBackupUiState {
        if (!gate.isActive || state.operation != PlaylistBackupOperation.Saving)
            return state
        return settle(
            state,
            when (result) {
                PlaylistBackupDocumentSaveResult.Success ->
                    PlaylistBackupUiAction.OperationCancelled
                PlaylistBackupDocumentSaveResult.Cancelled ->
                    PlaylistBackupUiAction.PanelCancelled
                is PlaylistBackupDocumentSaveResult.Unavailable ->
                    PlaylistBackupUiAction.Failed(
                        PlaylistBackupUiError.Unavailable)
                is PlaylistBackupDocumentSaveResult.Failure ->
                    PlaylistBackupUiAction.Failed(
                        PlaylistBackupUiError.WriteFailed)
            })
    }

    /**
     * Uses every open input to decode and plan a selected document before
     * exposing a confirmation preview.
     */
    public suspend fun receiveOpen(
        state: PlaylistBackupUiState,
        result: PlaylistBackupDocumentOpenResult,
        destinationTracks: List<LibraryTrack>,
        existingPlaylistNames: List<String>,
        importedSuffix: String,
        libraryRevision: Long
    ): PlaylistBackupUiState {
        if (!gate.isActive ||
            state.operation != PlaylistBackupOperation.Opening)
            return state
        return try {
            when (result) {
                PlaylistBackupDocumentOpenResult.Cancelled ->
                    settle(state, PlaylistBackupUiAction.PanelCancelled)
                is PlaylistBackupDocumentOpenResult.Unavailable ->
                    settle(
                        state,
                        PlaylistBackupUiAction.Failed(
                            PlaylistBackupUiError.Unavailable))
                is PlaylistBackupDocumentOpenResult.TooLarge ->
                    settle(
                        state,
                        PlaylistBackupUiAction.Failed(
                            PlaylistBackupUiError.Oversized))
                is PlaylistBackupDocumentOpenResult.Failure ->
                    settle(
                        state,
                        PlaylistBackupUiAction.Failed(
                            PlaylistBackupUiError.ReadFailed))
                is PlaylistBackupDocumentOpenResult.Success -> {
                    val planning =
                        reduce(
                            state,
                            PlaylistBackupUiAction.OperationStarted(
                                PlaylistBackupOperation.Planning))
                    when (val preparation =
                        if (openFormat ==
                            PlaylistDocumentFormat.RhythHausJson) {
                            preparePlaylistBackupImport(
                                result.bytes,
                                destinationTracks,
                                existingPlaylistNames,
                                importedSuffix,
                                libraryRevision,
                                dispatcher)
                        } else {
                            withContext(dispatcher) {
                                when (val decoded =
                                    PlaylistInteroperabilityCodec.decode(
                                        result.bytes,
                                        openFormat.interoperabilityFormat())) {
                                    is PlaylistInteroperabilityDecodeResult.Success ->
                                        PlaylistBackupImportPreparation.Ready(
                                            planPlaylistInteroperabilityImport(
                                                decoded.document,
                                                destinationTracks,
                                                existingPlaylistNames,
                                                importedSuffix,
                                                libraryRevision))
                                    is PlaylistInteroperabilityDecodeResult.Invalid ->
                                        PlaylistBackupImportPreparation.Failed(
                                            when (decoded.error) {
                                                PlaylistInteroperabilityValidationError
                                                    .INPUT_TOO_LARGE ->
                                                    PlaylistBackupUiError
                                                        .Oversized
                                                PlaylistInteroperabilityValidationError
                                                    .MALFORMED_UTF8,
                                                PlaylistInteroperabilityValidationError
                                                    .MALFORMED_M3U,
                                                PlaylistInteroperabilityValidationError
                                                    .MALFORMED_PLS ->
                                                    PlaylistBackupUiError
                                                        .Malformed
                                                PlaylistInteroperabilityValidationError
                                                    .UNSUPPORTED_VERSION ->
                                                    PlaylistBackupUiError
                                                        .UnsupportedVersion
                                                else ->
                                                    PlaylistBackupUiError
                                                        .InvalidData
                                            })
                                }
                            }
                        }) {
                        is PlaylistBackupImportPreparation.Failed ->
                            settle(
                                planning,
                                PlaylistBackupUiAction.Failed(
                                    preparation.error))
                        is PlaylistBackupImportPreparation.Ready -> {
                            val preview = preparation.plan.toPreview()
                            previewPlan = preview to preparation.plan
                            settle(
                                planning,
                                PlaylistBackupUiAction.PreviewReady(preview))
                        }
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            settle(
                state,
                PlaylistBackupUiAction.Failed(PlaylistBackupUiError.ReadFailed))
        } finally {
            // Every terminal path settles the gate; releasing it here also
            // covers Errors thrown while planning so one failed decode cannot
            // leave document operations permanently blocked.
            gate.finish()
        }
    }

    /**
     * Imports transactionally only through the revision guard and rethrows
     * cancellation unchanged.
     */
    public suspend fun confirm(
        state: PlaylistBackupUiState,
        lastConfirmedSnapshot: PlaylistSnapshot
    ): PlaylistBackupImportConfirmation {
        if (state.preview == null &&
            state.operation != PlaylistBackupOperation.Importing) {
            return PlaylistBackupImportConfirmation(
                state, lastConfirmedSnapshot)
        }
        // An import must own the same document-operation gate that export/open
        // use. Without it, a confirm suspended in the revision guard lets
        // beginExport/beginOpen start concurrently (their gate.tryStart()
        // succeeds) and overlap the import. Claim before the import and
        // release in finally so every terminal path frees the gate.
        if (!gate.tryStart()) {
            return PlaylistBackupImportConfirmation(state, null)
        }
        if (!importInFlight.compareAndSet(false, true)) {
            // A concurrent confirm is already importing; do not double-import
            // and do not let a stale busy snapshot replace its success state.
            // The returned confirmation carries no confirmed snapshot: only a
            // committed import may report one.
            gate.finish()
            return PlaylistBackupImportConfirmation(state, null)
        }
        return try {
            // A dismissal can clear the preview after the host marks it busy.
            // Only the gate owner may settle that abandoned confirmation.
            val preview =
                state.preview
                    ?: return PlaylistBackupImportConfirmation(
                        reduce(
                            state, PlaylistBackupUiAction.OperationCancelled),
                        null,
                    )
            val plan = previewPlan?.takeIf { it.first === preview }?.second
            if (plan == null) {
                // A newer open replaced the retained plan, or this preview was
                // already imported. Settle the stale confirmation without
                // keeping the single-flight claim that later confirms need.
                PlaylistBackupImportConfirmation(
                    state.copy(
                        operation = PlaylistBackupOperation.Idle,
                        preview = null,
                        error = PlaylistBackupUiError.RepositoryFailed),
                    lastConfirmedSnapshot,
                )
            } else {
                when (val guarded =
                    revisionGuard.withCurrentRevision(preview.libraryRevision) {
                        owner.importPlaylists(
                            plan.playlists.map {
                                PlaylistImportMutation(it.name, it.trackIds)
                            },
                            onCommitted = { previewPlan = null },
                        )
                    }) {
                    PlaylistBackupRevisionGuardResult.Stale ->
                        PlaylistBackupImportConfirmation(
                            state.copy(
                                operation = PlaylistBackupOperation.Idle,
                                error = PlaylistBackupUiError.StalePreview),
                            lastConfirmedSnapshot)
                    is PlaylistBackupRevisionGuardResult.Current ->
                        when (val imported = guarded.value) {
                            is PlaylistImportOwnerResult.Committed ->
                                PlaylistBackupImportConfirmation(
                                    reduce(
                                        state,
                                        PlaylistBackupUiAction.ImportSucceeded(
                                            plan.importResult())),
                                    imported.snapshot,
                                    imported.revision)

                            is PlaylistImportOwnerResult.Failure ->
                                PlaylistBackupImportConfirmation(
                                    state.copy(
                                        operation =
                                            PlaylistBackupOperation.Idle,
                                        error =
                                            PlaylistBackupUiError
                                                .RepositoryFailed),
                                    lastConfirmedSnapshot)
                        }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A guard or repository failure must settle the surface instead of
            // escaping with the preview still blocking the UI.
            PlaylistBackupImportConfirmation(
                state.copy(
                    operation = PlaylistBackupOperation.Idle,
                    error = PlaylistBackupUiError.RepositoryFailed),
                lastConfirmedSnapshot,
            )
        } finally {
            importInFlight.value = false
            gate.finish()
        }
    }

    /** Applies a public controller transition through the feature reducer. */
    public fun reduce(
        state: PlaylistBackupUiState,
        action: PlaylistBackupUiAction
    ): PlaylistBackupUiState {
        val settled =
            if (action == PlaylistBackupUiAction.OperationCancelled &&
                state.operation == PlaylistBackupOperation.Importing &&
                previewPlan?.first !== state.preview) {
                state.copy(preview = null)
            } else {
                state
            }
        return reducePlaylistBackupUiState(settled, action)
    }

    private fun settle(
        state: PlaylistBackupUiState,
        action: PlaylistBackupUiAction
    ): PlaylistBackupUiState {
        gate.finish()
        return reduce(state, action)
    }
}

private fun PlaylistDocumentFormat.interoperabilityFormat():
    PlaylistInteroperabilityFormat =
    when (this) {
        PlaylistDocumentFormat.M3u -> PlaylistInteroperabilityFormat.M3U
        PlaylistDocumentFormat.M3u8 -> PlaylistInteroperabilityFormat.M3U8
        PlaylistDocumentFormat.Pls -> PlaylistInteroperabilityFormat.PLS
        PlaylistDocumentFormat.RhythHausJson ->
            error("JSON uses its recovery codec")
    }

internal fun PlaylistImportPlan.importResult(): PlaylistBackupImportResult =
    PlaylistBackupImportResult(
        playlistsToCreate = totals.playlistsToCreate,
        playlistsSkipped = totals.playlistsSkipped,
        entries =
            PlaylistBackupCounts(
                totals.entries.restorable,
                totals.entries.unmatched,
                totals.entries.ambiguous),
    )
