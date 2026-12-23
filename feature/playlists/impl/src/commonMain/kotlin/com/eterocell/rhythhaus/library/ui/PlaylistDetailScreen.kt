package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eterocell.rhythhaus.PlayableTrack
import com.eterocell.rhythhaus.library.PlaylistEntry
import com.eterocell.rhythhaus.library.PlaylistSummary
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausSpacing
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.ui.FeatureDismissal
import com.eterocell.rhythhaus.ui.HausControlIcon
import com.eterocell.rhythhaus.ui.HausControlSymbol
import com.eterocell.rhythhaus.ui.HausIconButton as IconButton
import com.eterocell.rhythhaus.ui.HausSongRow
import com.eterocell.rhythhaus.ui.LocalHausDesktopDensity
import com.eterocell.rhythhaus.ui.songArtistAlbumSubtitle
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.playlists.generated.resources.*
import top.yukonga.miuix.kmp.basic.Text

/** Renders one playlist detail route while Shared controls navigation. */
@Composable
public fun PlaylistDetailScreen(
    playlist: PlaylistSummary,
    entries: List<PlaylistEntry>,
    playableTracksById: Map<String, PlayableTrack>,
    artworkLoader: suspend (String) -> ByteArray? = { null },
    state: PlaylistState,
    destination: PlaylistFeatureDestination,
    appearanceSource: PlaylistFeatureAppearanceSource,
    dismissalPublisher: PlaylistFeatureDismissalPublisher,
    mutationFailedLabel: String,
    onRetry: () -> Unit,
    onRename: (String, (PlaylistStateAction) -> Unit) -> Unit,
    onDelete: ((PlaylistStateAction) -> Unit) -> Unit,
    onDeleteConfirmed: (PlaylistSnapshot) -> Unit,
    onOpenBrowser: () -> Unit,
    onPlayEntry: (SavedPlaylistPlaybackRequest) -> Unit,
    onRemoveEntry: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    bottomContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
    listState: LazyListState = rememberLazyListState(),
    onScrollPositionChanged: (Int, Int) -> Unit = { _, _ -> },
    initialEditMode: Boolean = false,
) {
    val desktopDensity = LocalHausDesktopDensity.current
    val tracksById = playableTracksById
    val model =
        playlistDetailModel(playlist.id, playlist.name, entries, tracksById)
    var renameDraft by remember { mutableStateOf<PlaylistNameDraft?>(null) }
    var renameOutcome by remember { mutableStateOf<PlaylistStateAction?>(null) }
    var renamePending by remember {
        mutableStateOf<PlaylistDismissalAppearance?>(null)
    }
    var deleteConfirmation by remember { mutableStateOf(false) }
    var deleteOutcome by remember { mutableStateOf<PlaylistStateAction?>(null) }
    var deletePending by remember {
        mutableStateOf<PlaylistDismissalAppearance?>(null)
    }
    var removeConfirmation by remember {
        mutableStateOf<PlaylistDetailRow?>(null)
    }
    var destructivePresentation by remember {
        mutableStateOf<PlaylistDestructivePresentation?>(null)
    }
    var editMode by
        remember(playlist.id) {
            mutableStateOf(initialEditMode)
        }
    val rowCenters = remember { mutableStateMapOf<Int, Float>() }
    // One id list and index map per confirmed entry list; the lazy rows only
    // read them, so a drag no longer rebuilds an O(n) list per row per frame.
    val entryIds = remember(entries) { entries.map(PlaylistEntry::id) }
    val entryIndices =
        remember(entryIds) {
            entryIds.withIndex().associate { (index, id) -> id to index }
        }
    val routePresentation = playlistRoutePresentation(state)
    val modalDismiss: (() -> Unit)? =
        when {
            renameDraft != null -> ({
                    renameDraft = null
                    renameOutcome = null
                    renamePending = null
                })

            deleteConfirmation -> ({
                    deleteConfirmation = false
                    deleteOutcome = null
                    deletePending = null
                })

            removeConfirmation != null -> ({
                    destructivePresentation = destructivePresentation?.dismiss()
                    removeConfirmation = null
                })

            else -> null
        }
    val editAppearance =
        if (editMode) rememberFeatureAppearance("edit", appearanceSource)
        else null
    val renameAppearance = renameDraft?.let {
        rememberFeatureAppearance("rename", appearanceSource)
    }
    val deleteAppearance =
        if (deleteConfirmation)
            rememberFeatureAppearance("delete", appearanceSource)
        else null
    val removeAppearance = removeConfirmation?.let {
        rememberFeatureAppearance("remove", appearanceSource)
    }
    val modalAppearance =
        when {
            renameDraft != null -> renameAppearance
            deleteConfirmation -> deleteAppearance
            removeConfirmation != null -> removeAppearance
            else -> null
        }
    PublishFeatureDismissal(
        destination,
        dismissalPublisher,
        when {
            modalDismiss != null ->
                FeatureDismissal.Modal(
                    destination, checkNotNull(modalAppearance))
            editMode ->
                FeatureDismissal.Edit(destination, checkNotNull(editAppearance))
            else -> null
        },
    ) { dismissal ->
        when (dismissal.appearance) {
            modalAppearance -> modalDismiss?.invoke()
            editAppearance -> editMode = false
            else -> Unit
        }
    }
    LaunchedEffect(
        listState.firstVisibleItemIndex,
        listState.firstVisibleItemScrollOffset) {
            onScrollPositionChanged(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
            )
        }
    PlaylistScreenFrame(
        listState = listState,
        beforeList = {
            if (editMode) {
                val exitEditing =
                    stringResource(Res.string.playlist_exit_editing)
                CompactAction(
                    exitEditing, Modifier.fillMaxWidth()) {
                        editMode = false
                    }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HausSpacing.sm)) {
                        CompactAction(
                            stringResource(Res.string.playlist_add_tracks),
                            Modifier.weight(1f),
                            onClick = onOpenBrowser)
                        CompactAction(
                            stringResource(Res.string.playlist_rename),
                            Modifier.weight(1f)) {
                                renameDraft = PlaylistNameDraft(playlist.name)
                                renamePending = null
                            }
                        CompactAction(
                            stringResource(Res.string.playlist_delete),
                            Modifier.weight(1f), destructive = true) {
                                deleteConfirmation = true
                                deleteOutcome = null
                                deletePending = null
                            }
                    }
            }
        },
    ) {
        item(key = "playlist-count") {
            Text(playlistTrackTotal(model.rows.size), color = HausColors.current.textSecondary, style = HausTypography.secondary)
        }
        if (model.rows.isEmpty())
            item(key = "empty") {
                EmptyPlaylistMessage(
                    stringResource(Res.string.playlist_empty_detail))
            }
        items(model.rows, key = { it.entry.id }) { row ->
            val rowIndex = entryIndices[row.entry.id] ?: 0
            PlaylistEntryRow(
                row = row,
                artworkLoader = artworkLoader,
                desktopDensity = desktopDensity,
                rowIndex = rowIndex,
                entryIds = entryIds,
                rowCenters = rowCenters,
                availability = playlistMoveAvailability(entryIds, row.entry.id),
                mode =
                    if (editMode) PlaylistDetailRowMode.Edit
                    else PlaylistDetailRowMode.Default,
                onClick = {
                    if (!editMode)
                        savedPlaylistPlaybackRequest(
                                entries, tracksById, row.entry.id)
                            ?.let(onPlayEntry)
                },
                onLongClick = { editMode = true },
                onMove = { offset ->
                    onReorder(
                        movedPlaylistEntryIds(entryIds, row.entry.id, offset))
                },
                onDragOrder = onReorder,
                onRemove = {
                    removeConfirmation = row
                    destructivePresentation =
                        playlistDestructivePresentation(row.entry.id)
                },
            )
        }
        if (routePresentation.notice ==
            PlaylistRoutePresentationNotice.ReadFailed) {
            item(key = "retained-read-error") { ReadFailureNotice(onRetry) }
        }
        item(key = "notice") { PlaylistNotice(state, mutationFailedLabel) }
        item(key = "spacer") {
            Spacer(
                Modifier.height(bottomContentPadding)
                    .testTag("playlist-bottom-clearance"))
        }
    }
    renameDraft?.let { draft ->
        val modalPresentation =
            playlistNameModalPresentation(draft, renameOutcome)
        val isPending = renamePending == renameAppearance
        PlaylistNameDialog(
            title = stringResource(Res.string.playlist_rename),
            draft = draft,
            notice = modalPresentation.notice,
            isPending = isPending,
            onDraftChange = {
                if (!isPending) {
                    renameDraft = PlaylistNameDraft(it)
                    renameOutcome = null
                }
            },
            onDismiss = {
                renameDraft = null
                renameOutcome = null
                renamePending = null
            },
            onConfirm = {
                if (renamePending == null) {
                    val name = draft.confirmedName()
                    if (name == null) {
                        renameDraft = draft.mutationFailed()
                    } else {
                        val appearance = renameAppearance
                        if (appearance != null) {
                            renamePending = appearance
                            onRename(name) { outcome ->
                                if (renamePending == appearance) {
                                    renamePending = null
                                    renameOutcome = outcome
                                    if (playlistMutationDecision(
                                        PlaylistMutationWorkflow.Rename,
                                        outcome) ==
                                        PlaylistMutationDecision.CloseModal) {
                                        renameDraft = null
                                    }
                                }
                            }
                        }
                    }
                }
            },
        )
    }
    if (deleteConfirmation) {
        ConfirmationDialog(
            title = stringResource(Res.string.playlist_delete),
            message =
                stringResource(
                    Res.string.playlist_delete_confirmation_format,
                    playlist.name),
            notice =
                if (deleteOutcome is PlaylistStateAction.MutationFailed)
                    PlaylistModalNotice.MutationFailed
                else null,
            isPending = deletePending == deleteAppearance,
            onDismiss = {
                deleteConfirmation = false
                deleteOutcome = null
                deletePending = null
            },
            onConfirm = {
                if (deletePending == null) {
                    val appearance = deleteAppearance
                    if (appearance != null) {
                        deletePending = appearance
                        onDelete { outcome ->
                            if (deletePending == appearance) {
                                deletePending = null
                                deleteOutcome = outcome
                                if (playlistMutationDecision(
                                    PlaylistMutationWorkflow.Delete, outcome) ==
                                    PlaylistMutationDecision
                                        .CloseConfirmationAndRoute) {
                                    deleteConfirmation = false
                                    deleteOutcome = null
                                    onDeleteConfirmed(
                                        (outcome
                                                as
                                                PlaylistStateAction.SnapshotConfirmed)
                                            .snapshot)
                                }
                            }
                        }
                    }
                }
            },
        )
    }
    removeConfirmation?.let { row ->
        ConfirmationDialog(
            title =
                stringResource(
                    Res.string.playlist_remove_track_format, row.track.title),
            message =
                stringResource(
                    Res.string.playlist_remove_track_format, row.track.title),
            onDismiss = {
                if (removeConfirmation == row) {
                    destructivePresentation = destructivePresentation?.dismiss()
                    removeConfirmation = null
                }
            },
            onConfirm = {
                if (removeConfirmation == row &&
                    destructivePresentation?.confirmedEntryId == null) {
                    destructivePresentation = destructivePresentation?.confirm()
                    removeConfirmation = null
                    destructivePresentation
                        ?.confirmedEntryId
                        ?.let(onRemoveEntry)
                }
            },
        )
    }
}

@Composable
internal fun PlaylistEntryRow(
    row: PlaylistDetailRow,
    artworkLoader: suspend (String) -> ByteArray?,
    desktopDensity: Boolean,
    rowIndex: Int,
    entryIds: List<String>,
    rowCenters: MutableMap<Int, Float>,
    availability: PlaylistMoveAvailability,
    mode: PlaylistDetailRowMode,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMove: (Int) -> Unit,
    onDragOrder: (List<String>) -> Unit,
    onRemove: () -> Unit,
) {
    val moveUp =
        stringResource(Res.string.playlist_move_up_format, row.track.title)
    val moveDown =
        stringResource(Res.string.playlist_move_down_format, row.track.title)
    val drag = stringResource(Res.string.playlist_drag_format, row.track.title)
    val remove =
        stringResource(Res.string.playlist_remove_track_format, row.track.title)
    val entryState = stringResource(Res.string.playlist_entry_state)
    val duration =
        playlistFormatDuration(
            ((row.track.durationMillis ?: 0L) / 1_000L).toInt())
    val displayArtist = row.track.artist.takeIf { it.isNotBlank() }
    val displayAlbum = row.track.album?.takeIf { it.isNotBlank() }
    val rowSubtitle = songArtistAlbumSubtitle(displayArtist, displayAlbum)
    val rowDescription =
        when {
            displayArtist != null && displayAlbum != null ->
                "${row.track.title}, $displayArtist, $displayAlbum, $duration"
            displayArtist != null ->
                "${row.track.title}, $displayArtist, $duration"
            displayAlbum != null ->
                "${row.track.title}, $displayAlbum, $duration"
            else -> "${row.track.title}, $duration"
        }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val layoutPolicy =
            playlistDetailRowLayoutPolicy(
                maxWidth,
                mode == PlaylistDetailRowMode.Edit,
                desktopDensity,
            )
        val editing = mode == PlaylistDetailRowMode.Edit
        Column(
            Modifier.fillMaxWidth()
                .onGloballyPositioned { coordinates ->
                    rowCenters[rowIndex] =
                        coordinates.positionInRoot().y +
                            coordinates.size.height / 2f
                }
                .testTag("playlist-entry-metadata-${row.entry.id}")
                .semantics { stateDescription = entryState },
        ) {
            HausSongRow(
                title = row.track.title,
                subtitle = rowSubtitle,
                selectionMode = false,
                selected = false,
                playing = false,
                interactive = true,
                onActivate = onClick,
                onSelect = onLongClick,
                selectLabel = rowDescription,
                rowContentDescription = rowDescription,
                playingLabel = null,
                artwork = {
                    PlaylistRowArtwork(
                        trackId = row.track.id,
                        title = row.track.title,
                        artworkBytes = row.track.artworkBytes,
                        artworkLoader = artworkLoader,
                    )
                },
                indicator = {},
                trailing = {
                    Text(
                        duration,
                        color = HausColors.current.textSecondary,
                        style = HausTypography.label)
                    if (editing &&
                        layoutPolicy.actionPlacement ==
                            PlaylistDetailActionPlacement.Inline)
                        PlaylistEntryMutationActions(
                            availability,
                            moveUp,
                            moveDown,
                            remove,
                            onMove,
                            onRemove,
                            targetSize = layoutPolicy.minimumInteractiveTarget)
                    if (editing)
                        PlaylistEntryDragHandle(
                            row,
                            rowIndex,
                            entryIds,
                            rowCenters,
                            drag,
                            onDragOrder,
                            targetSize = layoutPolicy.minimumInteractiveTarget)
                },
            )
            if (editing &&
                layoutPolicy.actionPlacement ==
                    PlaylistDetailActionPlacement.SecondaryRow) {
                Row(
                    Modifier.fillMaxWidth()
                        .testTag("playlist-entry-action-rail-${row.entry.id}"),
                    horizontalArrangement = Arrangement.End) {
                        PlaylistEntryMutationActions(
                            availability,
                            moveUp,
                            moveDown,
                            remove,
                            onMove,
                            onRemove,
                            targetSize = layoutPolicy.minimumInteractiveTarget)
                    }
            }
        }
    }
}

private fun playlistFormatDuration(totalSeconds: Int): String {
    val safeSeconds = maxOf(0, totalSeconds)
    return "${safeSeconds / 60}:${(safeSeconds % 60).toString().padStart(2, '0')}"
}

@Composable
private fun PlaylistEntryDragHandle(
    row: PlaylistDetailRow,
    rowIndex: Int,
    entryIds: List<String>,
    rowCenters: MutableMap<Int, Float>,
    drag: String,
    onDragOrder: (List<String>) -> Unit,
    targetSize: androidx.compose.ui.unit.Dp,
) {
    Text(
        "≡",
        modifier =
            Modifier.size(targetSize)
                // Coordinates are read inside the gesture: adding them to the
                // keys restarted the pointer coroutine on every layout pass
                // and discarded the accumulated drag.
                .pointerInput(row.entry.id, entryIds) {
                    var pointerY = rowCenters[rowIndex] ?: 0f
                    var dragPresentation =
                        PlaylistDragPresentation(entryIds, row.entry.id)
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            pointerY = rowCenters[rowIndex] ?: 0f
                            dragPresentation =
                                PlaylistDragPresentation(entryIds, row.entry.id)
                        },
                        onDragEnd = {
                            dragPresentation
                                .finalOrder()
                                .takeIf { it != entryIds }
                                ?.let(onDragOrder)
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            pointerY += amount.y
                            dragPresentation.target(
                                playlistDragTargetIndex(
                                    pointerY, rowCenters, rowIndex))
                        })
                }
                .semantics { contentDescription = drag },
        color = HausColors.current.textSecondary,
        fontSize = 24.sp,
    )
}

@Composable
private fun PlaylistEntryMutationActions(
    availability: PlaylistMoveAvailability,
    moveUp: String,
    moveDown: String,
    remove: String,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
    targetSize: androidx.compose.ui.unit.Dp,
) {
    IconButton(
        onClick = { onMove(-1) },
        enabled = availability.canMoveUp,
        minWidth = targetSize,
        minHeight = targetSize,
        backgroundColor = Color.Transparent,
        modifier =
            Modifier.semantics {
                contentDescription = moveUp
                if (!availability.canMoveUp) disabled()
            },
    ) {
        HausControlIcon(
            symbol = HausControlSymbol.Up,
            color =
                if (availability.canMoveUp) HausColors.current.textPrimary
                else HausColors.current.disabledContent,
        )
    }
    IconButton(
        onClick = { onMove(1) },
        enabled = availability.canMoveDown,
        minWidth = targetSize,
        minHeight = targetSize,
        backgroundColor = Color.Transparent,
        modifier =
            Modifier.semantics {
                contentDescription = moveDown
                if (!availability.canMoveDown) disabled()
            },
    ) {
        HausControlIcon(
            symbol = HausControlSymbol.Down,
            color =
                if (availability.canMoveDown) HausColors.current.textPrimary
                else HausColors.current.disabledContent,
        )
    }
    IconButton(
        onClick = onRemove,
        minWidth = targetSize,
        minHeight = targetSize,
        backgroundColor = Color.Transparent,
        modifier = Modifier.semantics { contentDescription = remove }) {
            HausControlIcon(HausControlSymbol.Remove, HausColors.current.error)
        }
}
