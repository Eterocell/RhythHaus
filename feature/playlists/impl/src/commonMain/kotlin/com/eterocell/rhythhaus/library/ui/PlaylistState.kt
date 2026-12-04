package com.eterocell.rhythhaus.library.ui

import com.eterocell.rhythhaus.PlayableTrack
import com.eterocell.rhythhaus.QueueOccurrence
import com.eterocell.rhythhaus.library.PlaylistEntry
import com.eterocell.rhythhaus.library.PlaylistImportMutation
import com.eterocell.rhythhaus.library.PlaylistRepository
import com.eterocell.rhythhaus.library.PlaylistSummary
import com.eterocell.rhythhaus.library.SmartPlaylistSummary
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Immutable confirmed playlist content; value equality covers playlists and
 * entries.
 */
public data class PlaylistSnapshot(
    val playlists: List<PlaylistSummary> = emptyList(),
    val entriesByPlaylistId: Map<String, List<PlaylistEntry>> = emptyMap(),
    val smartPlaylists: List<SmartPlaylistSummary> = emptyList(),
) {
    /** Returns one confirmed smart rule. */
    public fun smartPlaylist(id: String): SmartPlaylistSummary? =
        smartPlaylists.firstOrNull {
            it.id == id
        }

    /** Returns the confirmed playlist with [id], if present. */
    public fun playlist(id: String): PlaylistSummary? = playlists.firstOrNull {
        it.id == id
    }

    /** Returns confirmed entries for [id], or an empty list. */
    public fun entries(id: String): List<PlaylistEntry> =
        entriesByPlaylistId[id].orEmpty()
}

/** Immutable add-to-playlist picker draft with value equality. */
public data class PlaylistPickerState(
    val trackIds: List<String>,
    val selectedPlaylistId: String? = null,
    val enteredName: String = "",
) {
    init {
        require(trackIds.isNotEmpty() && trackIds.all(String::isNotBlank))
    }
}

/**
 * Immutable playlist-browser selection and filter state with value equality.
 */
public data class PlaylistBrowserState(
    val playlistId: String,
    val query: String = "",
    val visibleTrackIds: List<String> = emptyList(),
    val selectedTrackIds: Set<String> = emptySet(),
)

/**
 * Immutable playlist feature state; publication revisions reject stale
 * outcomes.
 */
public data class PlaylistState(
    val confirmedSnapshot: PlaylistSnapshot = PlaylistSnapshot(),
    val isLoading: Boolean = false,
    val readErrorMessage: String? = null,
    val mutationErrorMessage: String? = null,
    val recoverableMessage: String? = null,
    val picker: PlaylistPickerState? = null,
    val browser: PlaylistBrowserState? = null,
    val hasConfirmedSnapshot: Boolean = false,
    val publicationRevision: Long = 0L,
)

internal typealias PlaylistMutationLauncher =
    (
        mutation: PlaylistRepository.() -> Unit,
        onOutcome: (PlaylistStateAction) -> Unit,
    ) -> Unit

/**
 * Reducer input representing a playlist load, mutation, selection, or overlay
 * transition.
 */
public sealed interface PlaylistStateAction {
    data object LoadStarted : PlaylistStateAction

    data class SnapshotConfirmed(
        val snapshot: PlaylistSnapshot,
        val revision: Long = 0L,
    ) : PlaylistStateAction

    data class ReadFailed(
        val message: String,
        val revision: Long = 0L,
    ) : PlaylistStateAction

    data class MutationFailed(
        val message: String,
        val revision: Long = 0L,
    ) : PlaylistStateAction

    data class ShowRecoverableMessage(val message: String) : PlaylistStateAction

    data class OpenPicker(val picker: PlaylistPickerState) : PlaylistStateAction

    data object ClosePicker : PlaylistStateAction

    data class OpenBrowser(val browser: PlaylistBrowserState) :
        PlaylistStateAction

    data object CloseBrowser : PlaylistStateAction

    data object ClearMessages : PlaylistStateAction
}

/** Reduces [action] while retaining newer confirmed publication revisions. */
public fun reducePlaylistState(
    state: PlaylistState,
    action: PlaylistStateAction
): PlaylistState =
    when (action) {
        PlaylistStateAction.LoadStarted ->
            state.copy(isLoading = true, readErrorMessage = null)

        is PlaylistStateAction.SnapshotConfirmed ->
            if (action.revision < state.publicationRevision) {
                state
            } else {
                state.copy(
                    confirmedSnapshot = action.snapshot,
                    isLoading = false,
                    readErrorMessage = null,
                    mutationErrorMessage = null,
                    recoverableMessage = null,
                    hasConfirmedSnapshot = true,
                    publicationRevision = action.revision,
                )
            }

        is PlaylistStateAction.ReadFailed ->
            if (action.revision < state.publicationRevision) {
                state
            } else {
                state.copy(
                    isLoading = false,
                    readErrorMessage = action.message,
                    publicationRevision = action.revision,
                )
            }

        is PlaylistStateAction.MutationFailed ->
            if (action.revision < state.publicationRevision) {
                state
            } else {
                state.copy(
                    mutationErrorMessage = action.message,
                    publicationRevision = action.revision,
                )
            }

        is PlaylistStateAction.ShowRecoverableMessage ->
            state.copy(recoverableMessage = action.message)

        is PlaylistStateAction.OpenPicker ->
            state.copy(
                picker = action.picker,
                mutationErrorMessage = null,
            )

        PlaylistStateAction.ClosePicker -> state.copy(picker = null)

        is PlaylistStateAction.OpenBrowser ->
            state.copy(
                browser = action.browser,
                mutationErrorMessage = null,
            )

        PlaylistStateAction.CloseBrowser -> state.copy(browser = null)

        PlaylistStateAction.ClearMessages ->
            state.copy(
                readErrorMessage = null,
                mutationErrorMessage = null,
                recoverableMessage = null,
            )
    }

internal enum class PlaylistRouteNotice {
    PlaylistChanged,
    MutationFailed,
}

internal fun playlistRouteNotice(state: PlaylistState): PlaylistRouteNotice? =
    when {
        state.recoverableMessage != null -> PlaylistRouteNotice.PlaylistChanged
        state.mutationErrorMessage != null -> PlaylistRouteNotice.MutationFailed
        else -> null
    }

internal sealed interface PlaylistDetailResolution {
    data object AwaitConfirmation : PlaylistDetailResolution

    data class Show(val playlist: PlaylistSummary) : PlaylistDetailResolution

    data class ReturnToHub(val message: String) : PlaylistDetailResolution
}

internal fun playlistDetailResolution(
    playlistId: String,
    state: PlaylistState,
): PlaylistDetailResolution {
    val resolvedPlaylist = state.confirmedSnapshot.playlist(playlistId)
    return when {
        resolvedPlaylist != null ->
            PlaylistDetailResolution.Show(resolvedPlaylist)
        state.isLoading || !state.hasConfirmedSnapshot ->
            PlaylistDetailResolution.AwaitConfirmation
        else -> PlaylistDetailResolution.ReturnToHub(PlaylistChangedMessage)
    }
}

internal fun loadPlaylistSnapshot(
    repository: PlaylistRepository,
    smartPlaylists: List<SmartPlaylistSummary> = repository.smartPlaylists(),
): PlaylistSnapshot {
    val playlists = repository.playlists()
    return PlaylistSnapshot(
        playlists = playlists,
        smartPlaylists = smartPlaylists,
        entriesByPlaylistId =
            playlists.associate { it.id to repository.entries(it.id) },
    )
}

internal fun mutatePlaylistAndRefresh(
    repository: PlaylistRepository,
    mutation: PlaylistRepository.() -> Unit,
): PlaylistSnapshot {
    // Decode before committing so the projection reports the rules that were
    // authoritative when the mutation ran, and re-reading them afterwards does
    // not silently drop a rule the mutation itself changed.
    val smartPlaylists = repository.smartPlaylists()
    repository.mutation()
    return loadPlaylistSnapshot(repository, smartPlaylists)
}

/**
 * Serializes repository reads and mutations, rethrowing cancellation unchanged.
 */
public class PlaylistStateOwner(
    private val repository: PlaylistRepository,
    private val dispatcher: CoroutineDispatcher,
) {
    private val mutex = Mutex()
    private var publicationRevision = 0L
    /** Latest successful process-owned playlist projection. */
    private val snapshotState:
        kotlinx.coroutines.flow.MutableStateFlow<PlaylistSnapshot?> =
        kotlinx.coroutines.flow.MutableStateFlow(null)
    /** Observes the last successfully loaded or mutated playlist snapshot. */
    public val snapshots: kotlinx.coroutines.flow.StateFlow<PlaylistSnapshot?>
        get() = snapshotState

    /** Reads a snapshot and returns its revisioned public action. */
    public suspend fun refresh(
        failureMessage: String = PlaylistReadFailedMessage,
    ): PlaylistStateAction = mutex.withLock {
        val revision = ++publicationRevision
        try {
            val snapshot =
                withContext(dispatcher) { loadPlaylistSnapshot(repository) }
            snapshotState.value = snapshot
            PlaylistStateAction.SnapshotConfirmed(snapshot, revision)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            PlaylistStateAction.ReadFailed(failureMessage, revision)
        }
    }

    /**
     * Serializes [mutation], refreshes the snapshot, and returns its public
     * action.
     */
    public suspend fun mutate(
        failureMessage: String = PlaylistMutationFailedMessage,
        mutation: PlaylistRepository.() -> Unit,
    ): PlaylistStateAction = mutex.withLock {
        val revision = ++publicationRevision
        try {
            val snapshot =
                withContext(dispatcher) {
                    mutatePlaylistAndRefresh(repository, mutation)
                }
            snapshotState.value = snapshot
            PlaylistStateAction.SnapshotConfirmed(snapshot, revision)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            PlaylistStateAction.MutationFailed(failureMessage, revision)
        }
    }

    internal suspend fun importPlaylists(
        playlists: List<PlaylistImportMutation>,
        onCommitted: () -> Unit,
    ): PlaylistImportOwnerResult = mutex.withLock {
        val revision = ++publicationRevision
        withContext(dispatcher) {
            val smartPlaylists =
                try {
                    // Decode before committing; an invalid smart rule must not
                    // leave hidden static imports behind.
                    repository.smartPlaylists().also {
                        repository.importPlaylists(playlists)
                    }
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    return@withContext PlaylistImportOwnerResult.Failure(
                        failure)
                }
            onCommitted()
            val snapshot =
                try {
                    loadPlaylistSnapshot(repository, smartPlaylists)
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
            if (snapshot != null) snapshotState.value = snapshot
            PlaylistImportOwnerResult.Committed(snapshot, revision)
        }
    }
}

internal sealed interface PlaylistImportOwnerResult {
    data class Committed(
        val snapshot: PlaylistSnapshot?,
        val revision: Long,
    ) : PlaylistImportOwnerResult

    data class Failure(val cause: Throwable) : PlaylistImportOwnerResult
}

internal fun savedPlaylistOccurrences(
    visibleEntries: List<PlaylistEntry>,
    tracksById: Map<String, PlayableTrack>,
): List<QueueOccurrence> = visibleEntries.mapNotNull { entry ->
    tracksById[entry.trackId]?.let { track ->
        QueueOccurrence(id = entry.id, track = track)
    }
}

internal fun savedPlaylistRowKeys(
    visibleEntries: List<PlaylistEntry>
): List<String> = visibleEntries.map(PlaylistEntry::id)

internal const val PlaylistChangedMessage = "playlist_changed"
internal const val PlaylistReadFailedMessage = "playlist_load_failed"
internal const val PlaylistMutationFailedMessage = "playlist_mutation_failed"
