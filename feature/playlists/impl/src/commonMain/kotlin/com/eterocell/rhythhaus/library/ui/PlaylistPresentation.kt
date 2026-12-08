package com.eterocell.rhythhaus.library.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.PlayableTrack
import com.eterocell.rhythhaus.QueueOccurrence
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.PlaylistEntry
import com.eterocell.rhythhaus.ui.FeatureDismissal
import com.eterocell.rhythhaus.ui.FeatureDismissalDispatch
import rhythhaus.feature.playlists.generated.resources.*

/**
 * Shared-owned route identity supplied to a playlist feature presentation;
 * value equality uses [value].
 */
public typealias PlaylistFeatureDestination =
    com.eterocell.rhythhaus.ui.FeatureDestination

/**
 * Stable identity for one visible dismissal presentation; value equality uses
 * [value].
 */
public typealias PlaylistDismissalAppearance =
    com.eterocell.rhythhaus.ui.DismissalAppearance

/**
 * A foreground feature dismissal target with a Shared route and stable
 * presentation identity.
 */
public typealias PlaylistFeatureDismissal =
    com.eterocell.rhythhaus.ui.FeatureDismissal

/**
 * Result of asking Shared to dispatch a feature dismissal for the registered
 * target.
 */
public typealias PlaylistFeatureDismissalDispatch =
    com.eterocell.rhythhaus.ui.FeatureDismissalDispatch

/**
 * Registers one current feature dismissal with Shared and returns its
 * exact-registration disposer.
 */
public typealias PlaylistFeatureDismissalPublisher =
    com.eterocell.rhythhaus.ui.FeatureDismissalPublisher

/**
 * Allocates stable dismissal identities for one Shared-owned destination
 * lifetime.
 */
public typealias PlaylistFeatureAppearanceSource =
    com.eterocell.rhythhaus.ui.FeatureAppearanceSource

/**
 * Remembers the one appearance source Shared retains for an active
 * [destination].
 */
@Composable
public fun rememberPlaylistFeatureAppearanceSource(
    destination: PlaylistFeatureDestination,
): PlaylistFeatureAppearanceSource =
    com.eterocell.rhythhaus.ui.rememberFeatureAppearanceSource(destination)

@Composable
internal fun rememberFeatureAppearance(
    identity: String,
    source: PlaylistFeatureAppearanceSource,
): PlaylistDismissalAppearance =
    remember(identity, source) { source.next(identity) }

@Composable
internal fun PublishFeatureDismissal(
    destination: PlaylistFeatureDestination,
    publisher: PlaylistFeatureDismissalPublisher,
    dismissal: PlaylistFeatureDismissal?,
    onStarted: (PlaylistFeatureDismissal) -> Unit
) {
    com.eterocell.rhythhaus.ui.PublishFeatureDismissal(
        destination = destination,
        publisher = publisher,
        dismissal = dismissal,
        onStarted = onStarted,
    )
}

internal data class PlaylistNameDraft(
    val enteredText: String = "",
    val showFailure: Boolean = false,
) {
    fun confirmedName(): String? = enteredText.trim().takeIf(String::isNotEmpty)

    fun mutationFailed(): PlaylistNameDraft = copy(showFailure = true)
}

internal enum class PlaylistModalNotice {
    MutationFailed
}

internal enum class PlaylistMutationWorkflow {
    Create,
    Rename,
    Delete,
    PickerAppend,
    PickerInlineCreate,
    BrowserAppend,
    Remove,
    Reorder,
}

internal enum class PlaylistMutationDecision {
    CloseModal,
    RetainModalWithFailure,
    CloseConfirmationAndRoute,
    RetainConfirmationWithFailure,
    KeepRoute,
    ShowRouteFailure,
}

internal fun playlistMutationDecision(
    workflow: PlaylistMutationWorkflow,
    outcome: PlaylistStateAction,
): PlaylistMutationDecision =
    when (workflow) {
        PlaylistMutationWorkflow.Delete ->
            if (outcome is PlaylistStateAction.SnapshotConfirmed) {
                PlaylistMutationDecision.CloseConfirmationAndRoute
            } else {
                PlaylistMutationDecision.RetainConfirmationWithFailure
            }

        PlaylistMutationWorkflow.Remove,
        PlaylistMutationWorkflow.Reorder,
        ->
            if (outcome is PlaylistStateAction.SnapshotConfirmed) {
                PlaylistMutationDecision.KeepRoute
            } else {
                PlaylistMutationDecision.ShowRouteFailure
            }

        else ->
            if (outcome is PlaylistStateAction.SnapshotConfirmed) {
                PlaylistMutationDecision.CloseModal
            } else {
                PlaylistMutationDecision.RetainModalWithFailure
            }
    }

internal data class PlaylistNameModalPresentation(
    val enteredText: String,
    val notice: PlaylistModalNotice? = null,
) {
    val isVisible: Boolean = true
}

internal fun playlistNameModalPresentation(
    draft: PlaylistNameDraft,
    outcome: PlaylistStateAction? = null,
): PlaylistNameModalPresentation =
    PlaylistNameModalPresentation(
        enteredText = draft.enteredText,
        notice =
            if (outcome is PlaylistStateAction.MutationFailed)
                PlaylistModalNotice.MutationFailed
            else null,
    )

internal data class PlaylistPickerPresentation(
    val selectedPlaylistId: String?,
    val enteredName: String,
    val notice: PlaylistModalNotice?,
)

internal fun playlistPickerPresentation(
    state: PlaylistState
): PlaylistPickerPresentation? =
    state.picker?.let {
        PlaylistPickerPresentation(
            selectedPlaylistId = it.selectedPlaylistId,
            enteredName = it.enteredName,
            notice =
                if (state.mutationErrorMessage != null)
                    PlaylistModalNotice.MutationFailed
                else null,
        )
    }

internal data class PlaylistBrowserPresentation(
    val query: String,
    val selectedTrackIds: Set<String>,
    val notice: PlaylistModalNotice?,
)

internal fun playlistBrowserPresentation(
    state: PlaylistState
): PlaylistBrowserPresentation? =
    state.browser?.let {
        PlaylistBrowserPresentation(
            query = it.query,
            selectedTrackIds = it.selectedTrackIds,
            notice =
                if (state.mutationErrorMessage != null)
                    PlaylistModalNotice.MutationFailed
                else null,
        )
    }

internal enum class PlaylistRoutePresentationNotice {
    ReadFailed
}

internal data class PlaylistRoutePresentation(
    val showConfirmedContent: Boolean,
    val notice: PlaylistRoutePresentationNotice?,
    val showRetry: Boolean,
)

internal fun playlistRoutePresentation(
    state: PlaylistState
): PlaylistRoutePresentation =
    PlaylistRoutePresentation(
        showConfirmedContent = state.hasConfirmedSnapshot,
        notice =
            if (state.readErrorMessage != null)
                PlaylistRoutePresentationNotice.ReadFailed
            else null,
        showRetry = state.readErrorMessage != null,
    )

internal data class SearchAddToPlaylistPresentation(
    val trackId: String,
    val trackTitle: String,
    val action: PlaylistStateAction,
)

internal fun searchAddToPlaylistPresentation(
    trackId: String,
    trackTitle: String
) =
    SearchAddToPlaylistPresentation(
        trackId = trackId,
        trackTitle = trackTitle,
        action = openAddToPlaylistPickerAction(trackId),
    )

internal data class PlaylistDestructivePresentation(
    val entryId: String,
    val confirmedEntryId: String? = null,
) {
    fun confirm() = copy(confirmedEntryId = entryId)

    fun dismiss() = copy(confirmedEntryId = null)
}

internal fun playlistDestructivePresentation(entryId: String) =
    PlaylistDestructivePresentation(entryId)

internal class PlaylistDragPresentation(
    private val entryIds: List<String>,
    private val draggedEntryId: String,
) {
    private var targetIndex = entryIds.indexOf(draggedEntryId)
    private var consumed = false

    fun target(index: Int): PlaylistDragPresentation = apply {
        targetIndex = index.coerceIn(entryIds.indices)
    }

    fun finalOrder(): List<String> {
        if (consumed) return entryIds
        consumed = true
        val sourceIndex = entryIds.indexOf(draggedEntryId)
        if (sourceIndex < 0 || sourceIndex == targetIndex) return entryIds
        return entryIds.toMutableList().apply {
            add(targetIndex, removeAt(sourceIndex))
        }
    }
}

internal fun playlistDragTargetIndex(
    pointerY: Float,
    rowCentersByIndex: Map<Int, Float>,
    fallbackIndex: Int,
    rowCount: Int? = null,
): Int =
    (rowCentersByIndex
            .minByOrNull { (_, centerY) -> kotlin.math.abs(centerY - pointerY) }
            ?.key ?: fallbackIndex)
        .let { target ->
            rowCount?.let { target.coerceIn(0, (it - 1).coerceAtLeast(0)) }
                ?: target
        }

internal data class PlaylistMoveAvailability(
    val canMoveUp: Boolean,
    val canMoveDown: Boolean
)

internal enum class PlaylistDetailRowMode {
    Default,
    Edit
}

internal enum class PlaylistDetailRowAction {
    MoveUp,
    MoveDown,
    Remove
}

internal fun playlistDetailRowActions(
    mode: PlaylistDetailRowMode,
    availability: PlaylistMoveAvailability,
): Set<PlaylistDetailRowAction> =
    if (mode == PlaylistDetailRowMode.Default) {
        emptySet()
    } else {
        buildSet {
            if (availability.canMoveUp) add(PlaylistDetailRowAction.MoveUp)
            if (availability.canMoveDown) add(PlaylistDetailRowAction.MoveDown)
            add(PlaylistDetailRowAction.Remove)
        }
    }

internal fun playlistMoveAvailability(
    ids: List<String>,
    entryId: String
): PlaylistMoveAvailability {
    val index = ids.indexOf(entryId)
    return PlaylistMoveAvailability(
        index > 0, index >= 0 && index < ids.lastIndex)
}

internal fun movedPlaylistEntryIds(
    ids: List<String>,
    entryId: String,
    offset: Int
): List<String> {
    val from = ids.indexOf(entryId)
    val to = from + offset
    if (from < 0 || to !in ids.indices || from == to) return ids
    return ids.toMutableList().apply { add(to, removeAt(from)) }
}

/**
 * Immutable playback request from a saved playlist occurrence; value equality
 * covers both fields.
 */
public data class SavedPlaylistPlaybackRequest(
    val occurrences: List<QueueOccurrence>,
    val selectedOccurrenceId: String,
)

internal fun savedPlaylistPlaybackRequest(
    visibleEntries: List<PlaylistEntry>,
    tracksById: Map<String, PlayableTrack>,
    selectedEntryId: String,
): SavedPlaylistPlaybackRequest? {
    val occurrences = savedPlaylistOccurrences(visibleEntries, tracksById)
    if (occurrences.none { it.id == selectedEntryId }) return null
    return SavedPlaylistPlaybackRequest(occurrences, selectedEntryId)
}

internal data class PlaylistAppendRequest(
    val playlistId: String,
    val trackIds: List<String>
) {
    init {
        require(trackIds.isNotEmpty() && trackIds.all(String::isNotBlank))
    }
}

internal data class PlaylistInlineCreateRequest(
    val name: String,
    val trackIds: List<String>
) {
    init {
        require(trackIds.isNotEmpty() && trackIds.all(String::isNotBlank))
    }
}

internal fun openAddToPlaylistPickerAction(
    trackId: String
): PlaylistStateAction =
    PlaylistStateAction.OpenPicker(
        PlaylistPickerState(trackIds = listOf(trackId)))

internal fun openAddToPlaylistPickerAction(
    trackIds: List<String>
): PlaylistStateAction =
    PlaylistStateAction.OpenPicker(PlaylistPickerState(trackIds = trackIds))

internal fun filteredPlaylistTrackIds(
    tracks: List<LibraryTrack>,
    query: String
): List<String> =
    tracks
        .filter { track ->
            query.isBlank() ||
                listOf(
                        track.title,
                        track.artist.orEmpty(),
                        track.album.orEmpty())
                    .any {
                        it.contains(query, ignoreCase = true)
                    }
        }
        .map(LibraryTrack::id)

internal data class AddToPlaylistPickerState(
    val trackIds: List<String>,
    val selectedPlaylistId: String? = null,
    val enteredName: String = "",
) {
    init {
        require(trackIds.isNotEmpty() && trackIds.all(String::isNotBlank))
    }

    fun confirmedAppend(): PlaylistAppendRequest? = selectedPlaylistId?.let {
        PlaylistAppendRequest(it, trackIds)
    }

    fun confirmedInlineCreate(): PlaylistInlineCreateRequest? =
        enteredName.trim().takeIf(String::isNotEmpty)?.let {
            PlaylistInlineCreateRequest(it, trackIds)
        }
}

internal data class PlaylistTrackBrowserState(
    val playlistId: String,
    val query: String = "",
    val visibleTrackIds: List<String> = emptyList(),
    val selectedTrackIds: Set<String> = emptySet(),
) {
    fun toggle(trackId: String): PlaylistTrackBrowserState =
        copy(
            selectedTrackIds =
                if (trackId in selectedTrackIds) selectedTrackIds - trackId
                else selectedTrackIds + trackId,
        )

    fun confirmedTrackIds(): List<String> =
        visibleTrackIds.filter(selectedTrackIds::contains)

    fun confirmedAppend(): PlaylistAppendRequest? {
        val trackIds = confirmedTrackIds()
        return trackIds.takeIf(List<String>::isNotEmpty)?.let {
            PlaylistAppendRequest(playlistId, it)
        }
    }
}

internal data class PlaylistDetailRow(
    val entry: PlaylistEntry,
    val track: PlayableTrack
)

internal data class PlaylistDetailModel(
    val playlistId: String,
    val playlistName: String,
    val rows: List<PlaylistDetailRow>
)

internal fun playlistDetailModel(
    playlistId: String,
    playlistName: String,
    entries: List<PlaylistEntry>,
    tracksById: Map<String, PlayableTrack>,
): PlaylistDetailModel =
    PlaylistDetailModel(
        playlistId,
        playlistName,
        entries.mapNotNull { entry ->
            tracksById[entry.trackId]?.let { PlaylistDetailRow(entry, it) }
        },
    )

internal enum class PlaylistDetailActionPlacement {
    Inline,
    SecondaryRow
}

internal data class PlaylistDetailRowLayoutPolicy(
    val actionPlacement: PlaylistDetailActionPlacement,
    val minimumInteractiveTarget: androidx.compose.ui.unit.Dp = 44.dp,
)

internal fun playlistDetailRowLayoutPolicy(
    availableWidth: androidx.compose.ui.unit.Dp,
    isEditable: Boolean,
    desktopDensity: Boolean,
): PlaylistDetailRowLayoutPolicy =
    PlaylistDetailRowLayoutPolicy(
        actionPlacement =
            if (isEditable && availableWidth < 520.dp) {
                PlaylistDetailActionPlacement.SecondaryRow
            } else {
                PlaylistDetailActionPlacement.Inline
            },
        minimumInteractiveTarget = if (desktopDensity) 44.dp else 48.dp,
    )
