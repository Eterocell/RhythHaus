package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import com.eterocell.rhythhaus.ui.HausStatus
import com.eterocell.rhythhaus.ui.HausStatusKind
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.PlaylistSummary
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausSpacing
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.ui.FeatureDismissal
import com.eterocell.rhythhaus.ui.FeatureDismissalDispatch
import com.eterocell.rhythhaus.ui.HausButton as Button
import com.eterocell.rhythhaus.ui.HausDialog
import com.eterocell.rhythhaus.ui.HausSongRow
import com.eterocell.rhythhaus.ui.HausVerticalScrollbar
import com.eterocell.rhythhaus.ui.LocalHausDesktopDensity
import com.eterocell.rhythhaus.ui.songArtistAlbumSubtitle
import com.eterocell.rhythhaus.ui.supportsHausDesktopPointer
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.playlists.generated.resources.*
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults

@Composable
internal fun AddToPlaylistPicker(
    playlists: List<PlaylistSummary>,
    state: AddToPlaylistPickerState,
    onStateChange: (AddToPlaylistPickerState) -> Unit,
    onDismiss: () -> Unit,
    onAppend: (PlaylistAppendRequest) -> Unit,
    onInlineCreate: (PlaylistInlineCreateRequest) -> Unit,
    notice: PlaylistModalNotice? = null,
    isPending: Boolean = false,
) {
    val currentPlaylists = rememberUpdatedState(playlists)
    val currentState = rememberUpdatedState(state)
    val currentOnStateChange = rememberUpdatedState(onStateChange)
    val currentOnDismiss = rememberUpdatedState(onDismiss)
    val currentOnAppend = rememberUpdatedState(onAppend)
    val currentOnInlineCreate = rememberUpdatedState(onInlineCreate)
    val currentNotice = rememberUpdatedState(notice)
    val currentIsPending = rememberUpdatedState(isPending)
    val title = stringResource(Res.string.playlist_add_to)
    HausDialog(
        title = title,
        onDismiss = { currentOnDismiss.value() },
        body = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(HausSpacing.md),
            ) {
                Text(
                    title,
                    color = HausColors.current.textPrimary,
                    style = HausTypography.section)
                ModalFailureNotice(currentNotice.value)
                Text(
                    stringResource(Res.string.playlist_choose_existing),
                    color = HausColors.current.textPrimary,
                    fontWeight = FontWeight.Bold)
                currentPlaylists.value.forEach { playlist ->
                    CompactAction(
                        text = playlist.name,
                        modifier =
                            Modifier.fillMaxWidth().semantics {
                                contentDescription = playlist.name
                            },
                        enabled = !currentIsPending.value,
                    ) {
                        currentOnStateChange.value(
                            currentState.value.copy(
                                selectedPlaylistId = playlist.id))
                    }
                }
                Text(
                    stringResource(Res.string.playlist_create_inline),
                    color = HausColors.current.textPrimary,
                    fontWeight = FontWeight.Bold)
                PlaylistTextField(
                    currentState.value.enteredName,
                    modifier = Modifier.testTag("playlist-picker-name-field"),
                    enabled = !currentIsPending.value) {
                        currentOnStateChange.value(
                            currentState.value.copy(enteredName = it))
                    }
            }
        },
        actions = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(HausSpacing.sm),
            ) {
                if (currentState.value.selectedPlaylistId != null) {
                    CompactAction(
                        title,
                        Modifier.fillMaxWidth()
                            .testTag("playlist-picker-append"),
                        enabled = !currentIsPending.value) {
                            currentState.value
                                .confirmedAppend()
                                ?.let(currentOnAppend.value)
                        }
                }
                CompactAction(
                    stringResource(Res.string.playlist_create),
                    Modifier.fillMaxWidth().testTag("playlist-picker-create"),
                    enabled = !currentIsPending.value) {
                        currentState.value
                            .confirmedInlineCreate()
                            ?.let(currentOnInlineCreate.value)
                    }
            }
        },
    )
}

@Composable
internal fun PlaylistTrackBrowser(
    playlistName: String,
    libraryTracks: List<LibraryTrack>,
    state: PlaylistTrackBrowserState,
    onStateChange: (PlaylistTrackBrowserState) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (PlaylistAppendRequest) -> Unit,
    notice: PlaylistModalNotice? = null,
    isPending: Boolean = false,
) {
    val visibleIds =
        remember(state.query, libraryTracks) {
            filteredPlaylistTrackIds(libraryTracks, state.query)
        }
    val visible =
        remember(visibleIds, libraryTracks) {
            val byId = libraryTracks.associateBy(LibraryTrack::id)
            visibleIds.mapNotNull(byId::get)
        }
    val visibleState =
        state.copy(visibleTrackIds = visible.map(LibraryTrack::id))
    val currentVisibleState = rememberUpdatedState(visibleState)
    val currentOnStateChange = rememberUpdatedState(onStateChange)
    val currentOnDismiss = rememberUpdatedState(onDismiss)
    val currentOnConfirm = rememberUpdatedState(onConfirm)
    val currentNotice = rememberUpdatedState(notice)
    val currentIsPending = rememberUpdatedState(isPending)
    HausDialog(
        title = playlistName,
        onDismiss = { currentOnDismiss.value() },
        body = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(HausSpacing.md),
            ) {
                Text(
                    playlistName,
                    color = HausColors.current.textPrimary,
                    style = HausTypography.section)
                ModalFailureNotice(currentNotice.value)
                PlaylistTextField(
                    currentVisibleState.value.query,
                    stringResource(Res.string.playlist_track_browser_search),
                    Modifier.testTag("playlist-browser-search"),
                    enabled = !currentIsPending.value) {
                        currentOnStateChange.value(
                            currentVisibleState.value.copy(query = it))
                    }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(visible, key = { it.id }) { track ->
                            val selected =
                                track.id in
                                    currentVisibleState.value.selectedTrackIds
                            val artist = track.artist.takeIf { it.isNotBlank() }
                            val album = track.album.takeIf { it.isNotBlank() }
                            val description =
                                when {
                                    artist != null && album != null ->
                                        "${track.title}, $artist, $album"
                                    artist != null -> "${track.title}, $artist"
                                    album != null -> "${track.title}, $album"
                                    else -> track.title
                                }
                            val toggle = {
                                currentOnStateChange.value(
                                    currentVisibleState.value.toggle(track.id))
                            }
                            HausSongRow(
                                title = track.title,
                                subtitle =
                                    songArtistAlbumSubtitle(artist, album),
                                selectionMode = true,
                                selected = selected,
                                playing = false,
                                interactive = !currentIsPending.value,
                                onActivate = toggle,
                                onSelect = toggle,
                                selectLabel = description,
                                rowContentDescription = description,
                                playingLabel = null,
                                artwork = {
                                    PlaylistRowArtwork(
                                        track.id,
                                        track.title,
                                        track.artworkBytes,
                                        { null })
                                },
                                indicator = {},
                                trailing = {},
                            )
                        }
                    }
            }
        },
        actions = {
            CompactAction(
                stringResource(Res.string.playlist_confirm_add),
                Modifier.fillMaxWidth().testTag("playlist-browser-confirm"),
                enabled = !currentIsPending.value) {
                    currentVisibleState.value
                        .confirmedAppend()
                        ?.let(currentOnConfirm.value)
                }
        },
    )
}

/**
 * Feature-owned playlist picker route; Shared supplies navigation and mutation
 * callbacks. [onConfirmed] runs only when the current appearance's mutation is
 * confirmed by a snapshot.
 */
@Composable
public fun AddToPlaylistPickerOverlay(
    playlists: List<PlaylistSummary>,
    state: PlaylistPickerState,
    destination: PlaylistFeatureDestination,
    appearanceSource: PlaylistFeatureAppearanceSource,
    dismissalPublisher: PlaylistFeatureDismissalPublisher,
    onStateChange: (PlaylistPickerState) -> Unit,
    onDismiss: () -> Unit,
    onConfirmed: () -> Unit,
    onAppend: (String, List<String>, (PlaylistStateAction) -> Unit) -> Unit,
    onInlineCreate:
        (String, List<String>, (PlaylistStateAction) -> Unit) -> Unit,
) {
    val appearance = rememberFeatureAppearance("picker", appearanceSource)
    var failureNotice by remember { mutableStateOf<PlaylistModalNotice?>(null) }
    var pendingAppearance by remember {
        mutableStateOf<PlaylistDismissalAppearance?>(null)
    }
    val dismissAndReset = {
        pendingAppearance = null
        failureNotice = null
        onDismiss()
    }
    PublishFeatureDismissal(
        destination,
        dismissalPublisher,
        FeatureDismissal.Modal(destination, appearance),
    ) {
        dismissAndReset()
        FeatureDismissalDispatch.Started
    }
    AddToPlaylistPicker(
        playlists = playlists,
        state =
            AddToPlaylistPickerState(
                state.trackIds, state.selectedPlaylistId, state.enteredName),
        onStateChange = { next ->
            if (pendingAppearance == null) {
                onStateChange(
                    PlaylistPickerState(
                        next.trackIds,
                        next.selectedPlaylistId,
                        next.enteredName))
            }
        },
        onDismiss = dismissAndReset,
        onAppend = { request ->
            if (pendingAppearance == null) {
                failureNotice = null
                pendingAppearance = appearance
                onAppend(request.playlistId, request.trackIds) { outcome ->
                    if (pendingAppearance == appearance) {
                        pendingAppearance = null
                        if (outcome is PlaylistStateAction.SnapshotConfirmed)
                            onConfirmed()
                        else failureNotice = PlaylistModalNotice.MutationFailed
                    }
                }
            }
        },
        onInlineCreate = { request ->
            if (pendingAppearance == null) {
                failureNotice = null
                pendingAppearance = appearance
                onInlineCreate(request.name, request.trackIds) { outcome ->
                    if (pendingAppearance == appearance) {
                        pendingAppearance = null
                        if (outcome is PlaylistStateAction.SnapshotConfirmed)
                            onConfirmed()
                        else failureNotice = PlaylistModalNotice.MutationFailed
                    }
                }
            }
        },
        notice = failureNotice,
        isPending = pendingAppearance != null,
    )
}

/**
 * Feature-owned track browser route; Shared supplies navigation and mutation
 * callbacks. [onConfirmed] runs only when the current appearance's mutation is
 * confirmed by a snapshot.
 */
@Composable
public fun PlaylistTrackBrowserOverlay(
    playlistName: String,
    libraryTracks: List<LibraryTrack>,
    state: PlaylistBrowserState,
    destination: PlaylistFeatureDestination,
    appearanceSource: PlaylistFeatureAppearanceSource,
    dismissalPublisher: PlaylistFeatureDismissalPublisher,
    onStateChange: (PlaylistBrowserState) -> Unit,
    onDismiss: () -> Unit,
    onConfirmed: () -> Unit,
    onConfirm: (String, List<String>, (PlaylistStateAction) -> Unit) -> Unit,
) {
    val appearance = rememberFeatureAppearance("browser", appearanceSource)
    var failureNotice by remember { mutableStateOf<PlaylistModalNotice?>(null) }
    var pendingAppearance by remember {
        mutableStateOf<PlaylistDismissalAppearance?>(null)
    }
    val dismissAndReset = {
        pendingAppearance = null
        failureNotice = null
        onDismiss()
    }
    PublishFeatureDismissal(
        destination,
        dismissalPublisher,
        FeatureDismissal.Modal(destination, appearance),
    ) {
        dismissAndReset()
        FeatureDismissalDispatch.Started
    }
    PlaylistTrackBrowser(
        playlistName = playlistName,
        libraryTracks = libraryTracks,
        state =
            PlaylistTrackBrowserState(
                state.playlistId,
                state.query,
                state.visibleTrackIds,
                state.selectedTrackIds),
        onStateChange = { next ->
            if (pendingAppearance == null) {
                onStateChange(
                    PlaylistBrowserState(
                        next.playlistId,
                        next.query,
                        next.visibleTrackIds,
                        next.selectedTrackIds))
            }
        },
        onDismiss = dismissAndReset,
        onConfirm = { request ->
            if (pendingAppearance == null) {
                failureNotice = null
                pendingAppearance = appearance
                onConfirm(request.playlistId, request.trackIds) { outcome ->
                    if (pendingAppearance == appearance) {
                        pendingAppearance = null
                        if (outcome is PlaylistStateAction.SnapshotConfirmed)
                            onConfirmed()
                        else failureNotice = PlaylistModalNotice.MutationFailed
                    }
                }
            }
        },
        notice = failureNotice,
        isPending = pendingAppearance != null,
    )
}

@Composable
internal fun PlaylistScreenFrame(
    beforeList: (@Composable () -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = HausColors.current.background) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement =
                    Arrangement.spacedBy(
                        PlaylistScreenLayoutPolicy.itemSpacing),
            ) {
                if (beforeList != null) {
                    Box(
                        Modifier.fillMaxWidth()
                            .testTag("playlist-action-header")) {
                            beforeList()
                        }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        verticalArrangement =
                            Arrangement.spacedBy(
                                PlaylistScreenLayoutPolicy.itemSpacing),
                        modifier =
                            Modifier.fillMaxSize()
                                .fillMaxWidth()
                                .testTag("playlist-list-viewport"),
                        content = content,
                    )
                    if (supportsHausDesktopPointer &&
                        LocalHausDesktopDensity.current) {
                        HausVerticalScrollbar(
                            listState, Modifier.align(Alignment.CenterEnd))
                    }
                }
            }
        }
}

@Composable
internal fun CompactAction(
    text: String,
    modifier: Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier =
            modifier.heightIn(min = com.eterocell.rhythhaus.ui.hausActionTarget).semantics {
                contentDescription = text
            },
        cornerRadius = HausShapes.control,
        insideMargin = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        colors =
            ButtonDefaults.buttonColors(
                color = HausColors.current.surface,
                contentColor = if (destructive) HausColors.current.error else HausColors.current.textPrimary,
            ),
    ) {
        Text(
            text = text,
            modifier = Modifier.semantics { contentDescription = text },
            style = HausTypography.label,
            fontWeight = FontWeight.Bold,
            lineHeight = 20.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun EmptyPlaylistMessage(text: String) {
    HausStatus(text, HausStatusKind.Empty)
}

@Composable
internal fun PlaylistNotice(state: PlaylistState, mutationFailedLabel: String) {
    if (state.mutationErrorMessage != null)
        Text(
            mutationFailedLabel,
            color = HausColors.current.error,
            style = HausTypography.secondary)
}

@Composable
internal fun PlaylistNameDialog(
    title: String,
    draft: PlaylistNameDraft,
    notice: PlaylistModalNotice?,
    onDraftChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmLabel: String = title,
    isPending: Boolean = false,
) {
    HausDialog(
        title = title,
        onDismiss = onDismiss,
        body = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(HausSpacing.md),
            ) {
                Text(
                    title,
                    color = HausColors.current.textPrimary,
                    style = HausTypography.section)
                PlaylistTextField(
                    draft.enteredText,
                    modifier = Modifier.testTag("playlist-name-field"),
                    enabled = !isPending) {
                        onDraftChange(it)
                    }
                if (draft.showFailure)
                    Text(
                        stringResource(Res.string.playlist_create_name),
                        color = HausColors.current.error,
                        style = HausTypography.label)
                ModalFailureNotice(notice)
            }
        },
        actions = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HausSpacing.sm),
            ) {
                CompactAction(
                    stringResource(Res.string.playlist_cancel),
                    Modifier.weight(1f),
                    onClick = onDismiss)
                CompactAction(
                    confirmLabel,
                    Modifier.weight(1f).testTag("playlist-name-confirm"),
                    enabled = !isPending,
                    onClick = onConfirm)
            }
        },
    )
}

@Composable
internal fun PlaylistCreateTypeDialog(
    onStatic: () -> Unit,
    onSmart: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title = stringResource(Res.string.playlist_create)
    val cancel = stringResource(Res.string.playlist_cancel)
    HausDialog(
        title = title,
        onDismiss = onDismiss,
        dismissLabel = cancel,
        body = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(HausSpacing.md),
            ) {
                Text(
                    stringResource(Res.string.playlist_create_type_prompt),
                    modifier = Modifier.testTag("playlist-create-type-prompt"),
                    color = HausColors.current.textSecondary,
                    style = HausTypography.secondary,
                )
                CompactAction(
                    stringResource(Res.string.playlist_type_static),
                    Modifier.fillMaxWidth(),
                    onClick = onStatic,
                )
                CompactAction(
                    stringResource(Res.string.playlist_type_smart),
                    Modifier.fillMaxWidth(),
                    onClick = onSmart,
                )
            }
        },
        actions = {
            CompactAction(cancel, Modifier.fillMaxWidth(), onClick = onDismiss)
        },
    )
}

@Composable
private fun ModalFailureNotice(notice: PlaylistModalNotice?) {
    if (notice == PlaylistModalNotice.MutationFailed) {
        Text(
            stringResource(Res.string.playlist_modal_mutation_failed),
            color = HausColors.current.error,
            style = HausTypography.secondary)
    }
}

@Composable
internal fun ReadFailureNotice(onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(HausSpacing.sm)) {
        Text(
            stringResource(Res.string.playlist_retained_load_failed),
            color = HausColors.current.textSecondary,
            style = HausTypography.secondary)
        CompactAction(
            stringResource(Res.string.playlist_retained_retry),
            Modifier.fillMaxWidth(),
            onClick = onRetry)
    }
}

@Composable
internal fun ConfirmationDialog(
    title: String,
    message: String,
    notice: PlaylistModalNotice? = null,
    isPending: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    HausDialog(
        title = title,
        onDismiss = onDismiss,
        body = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(HausSpacing.md),
            ) {
                Text(
                    title,
                    color = HausColors.current.textPrimary,
                    style = HausTypography.section)
                Text(
                    message,
                    color = HausColors.current.textSecondary,
                    style = HausTypography.secondary)
                ModalFailureNotice(notice)
            }
        },
        actions = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HausSpacing.sm),
            ) {
                CompactAction(
                    stringResource(Res.string.playlist_cancel),
                    Modifier.weight(1f),
                    onClick = onDismiss)
                CompactAction(
                    title,
                    Modifier.weight(1f).testTag("playlist-confirm"),
                    enabled = !isPending,
                    onClick = onConfirm)
            }
        },
    )
}

@Composable
private fun PlaylistTextField(
    value: String,
    label: String = stringResource(Res.string.playlist_create_name),
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChange: (String) -> Unit
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = label,
        useLabelAsPlaceholder = true,
        enabled = enabled,
        singleLine = true,
        insideMargin = DpSize(14.dp, 12.dp),
        cornerRadius = HausShapes.control,
        textStyle =
            HausTypography.body.copy(color = HausColors.current.textPrimary),
        cursorBrush = SolidColor(HausColors.current.primaryAction),
        colors =
            TextFieldDefaults.textFieldColors(
                backgroundColor = HausColors.current.background,
                borderColor = HausColors.current.divider,
                labelColor = HausColors.current.textSecondary))
}

// Library extraction
