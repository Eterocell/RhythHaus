package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.library.PlatformFolderPickerLauncher
import com.eterocell.rhythhaus.theme.HausColorPalette
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.ui.ArtworkImageRole
import com.eterocell.rhythhaus.ui.HausButton as Button
import com.eterocell.rhythhaus.ui.HausControlIcon
import com.eterocell.rhythhaus.ui.HausControlSymbol
import com.eterocell.rhythhaus.ui.HausMenu
import com.eterocell.rhythhaus.ui.HausMenuItem
import com.eterocell.rhythhaus.ui.HausSongRow
import com.eterocell.rhythhaus.ui.hausActionTarget
import com.eterocell.rhythhaus.ui.hausClickable
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.library.generated.resources.Res
import rhythhaus.feature.library.generated.resources.album_accessibility_format
import rhythhaus.feature.library.generated.resources.album_track_count_format
import rhythhaus.feature.library.generated.resources.artist_accessibility_format
import rhythhaus.feature.library.generated.resources.artist_album_tracks_format
import rhythhaus.feature.library.generated.resources.artist_artwork
import rhythhaus.feature.library.generated.resources.import_card_description
import rhythhaus.feature.library.generated.resources.import_card_title
import rhythhaus.feature.library.generated.resources.import_card_title_with_tracks
import rhythhaus.feature.library.generated.resources.metadata_edit_action
import rhythhaus.feature.library.generated.resources.track_more_actions_format
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text

/** A track-row input gesture. */
public enum class TrackRowGesture {
    /** A single click. */
    Click,
    /** A long click. */
    LongClick
}

/** The activation a [TrackRow] resolves for one gesture. */
public enum class TrackRowActivation {
    /** Requests playback of the row's track. */
    Play,
    /** Requests toggling the row's selection. */
    ToggleSelection,
    /** Requests beginning selection with the row's track. */
    StartSelection
}

/**
 * Resolves the activation for a track-row gesture.
 *
 * @param selectionModeActive whether rows currently select rather than play.
 * @param gesture the row gesture being activated.
 */
public fun trackRowActivation(
    selectionModeActive: Boolean,
    gesture: TrackRowGesture,
): TrackRowActivation =
    when {
        selectionModeActive -> TrackRowActivation.ToggleSelection
        gesture == TrackRowGesture.LongClick ->
            TrackRowActivation.StartSelection
        else -> TrackRowActivation.Play
    }

internal fun trackRowMetadataColor(
    palette: HausColorPalette,
    isNowPlaying: Boolean,
    isSelected: Boolean,
): Color =
    if (isNowPlaying || isSelected) palette.textPrimary
    else palette.textSecondary

@Composable
internal fun ImportAudioCard(
    folderPickerLauncher: PlatformFolderPickerLauncher,
    importMessage: String?,
    hasImportedTracks: Boolean,
    mutationsEnabled: Boolean,
    labels: LibrarySharedLabels,
    onClearLibrary: () -> Unit,
) {
    val pickerLabel =
        if (folderPickerLauncher.isAvailable) labels.addMusicFolder
        else labels.folderPickerUnavailable
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = HausShapes.group,
        colors = CardDefaults.defaultColors(color = HausColors.current.surface),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text =
                    if (hasImportedTracks)
                        stringResource(Res.string.import_card_title_with_tracks)
                    else stringResource(Res.string.import_card_title),
                color = HausColors.current.textPrimary,
                style = HausTypography.section,
            )
            Text(
                text =
                    importMessage
                        ?: stringResource(Res.string.import_card_description),
                color = HausColors.current.textSecondary,
                style = HausTypography.secondary,
            )
            Button(
                onClick = folderPickerLauncher::launch,
                enabled = folderPickerLauncher.isAvailable && mutationsEnabled,
                modifier =
                    Modifier.fillMaxWidth().height(48.dp).semantics {
                        contentDescription = pickerLabel
                    },
                cornerRadius = HausShapes.control,
                colors =
                    ButtonDefaults.buttonColors(
                        color = HausColors.current.textPrimary,
                        contentColor = HausColors.current.background,
                        disabledColor =
                            HausColors.current.textSecondary.copy(
                                alpha = 0.28f),
                        disabledContentColor = HausColors.current.textSecondary,
                    ),
            ) {
                Text(
                    pickerLabel,
                    style = HausTypography.secondary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (hasImportedTracks) {
                Button(
                    onClick = onClearLibrary,
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    cornerRadius = HausShapes.control,
                    insideMargin =
                        PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            color = HausColors.current.errorContainer,
                            contentColor = HausColors.current.error,
                        ),
                ) {
                    Text(
                        labels.clearLibrary,
                        style = HausTypography.secondary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/**
 * Renders a decorative current-playing mark. The row provides its accessible
 * playback state separately.
 */
@Composable
public fun EqualizerStrip() {
    val color = HausColors.current.primaryAction
    Canvas(
        modifier = Modifier.size(24.dp),
    ) {
        repeat(4) { index ->
            val heightFraction =
                when (index) {
                    0 -> 0.30f
                    1 -> 0.65f
                    2 -> 0.45f
                    else -> 0.55f
                }
            val x = size.width * (index + 1) / 5f
            drawLine(
                color = color,
                start = Offset(x, size.height * (0.8f - heightFraction)),
                end = Offset(x, size.height * 0.8f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
internal fun SectionLabel(title: String, subtitle: String?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            color = HausColors.current.textPrimary,
            style = HausTypography.section,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = HausColors.current.textSecondary,
                style = HausTypography.label,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Renders one track row with album artwork, duration, and selection or playback
 * activation.
 *
 * @param track the track to render.
 * @param isNowPlaying whether this row represents the current playback track.
 * @param selectionModeActive whether the row currently selects rather than
 *   plays.
 * @param isSelected whether this row is selected.
 * @param labels Localized labels and semantic descriptions for the row.
 * @param artworkLoader lazily resolves artwork bytes for a track ID.
 * @param onPlay requests playback of this row's track.
 * @param onToggleSelection requests toggling this row's selection.
 * @param onStartSelection requests beginning selection with this row.
 * @param favorite whether this track is currently favorited.
 * @param onSetFavorite requests the desired favorite state.
 * @param onEditMetadata requests editing app-local metadata for this track.
 */
@Composable
public fun TrackRow(
    track: Track,
    isNowPlaying: Boolean,
    selectionModeActive: Boolean,
    isSelected: Boolean,
    labels: LibrarySharedLabels,
    artworkLoader: suspend (String) -> ByteArray?,
    onPlay: () -> Unit,
    onToggleSelection: () -> Unit,
    onStartSelection: () -> Unit,
    favorite: Boolean,
    onSetFavorite: (Boolean) -> Unit,
    onEditMetadata: (() -> Unit)? = null,
) {
    val selectTrackContentDescription = labels.selectTrack(track.title)
    val actionTarget = hausActionTarget
    fun activate(gesture: TrackRowGesture) {
        when (trackRowActivation(selectionModeActive, gesture)) {
            TrackRowActivation.Play -> onPlay()
            TrackRowActivation.ToggleSelection -> onToggleSelection()
            TrackRowActivation.StartSelection -> onStartSelection()
        }
    }
    val favoriteDescription =
        if (favorite) labels.removeFavorite(track.title)
        else labels.addFavorite(track.title)
    HausSongRow(
        title = track.title,
        subtitle = labels.trackArtistAlbum(track.artist, track.album),
        selectionMode = selectionModeActive,
        selected = isSelected,
        playing = isNowPlaying,
        interactive = true,
        onActivate = { activate(TrackRowGesture.Click) },
        onSelect = { activate(TrackRowGesture.LongClick) },
        selectLabel = selectTrackContentDescription,
        playingLabel = labels.nowPlayingBadge,
        artwork = {
            AlbumMark(
                track = track,
                selected = isNowPlaying,
                labels = labels,
                artworkLoader = artworkLoader,
                modifier = Modifier.fillMaxSize(),
            )
        },
        indicator = {
            Text(
                text = labels.nowPlayingBadge,
                color = HausColors.current.primaryAction,
                style = HausTypography.label,
            )
        },
        trailing = {
            var menuOpen by remember(track.id, selectionModeActive) { mutableStateOf(false) }
            TrackMenu(track, selectionModeActive, selectTrackContentDescription,
                onStartSelection, onEditMetadata, menuOpen) { menuOpen = it }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (!selectionModeActive) {
                    Button(
                        onClick = { onSetFavorite(!favorite) },
                        modifier =
                            Modifier.size(actionTarget).semantics {
                                contentDescription = favoriteDescription
                                toggleableState =
                                    if (favorite) ToggleableState.On
                                    else ToggleableState.Off
                            },
                        cornerRadius = HausShapes.control,
                        insideMargin = PaddingValues(0.dp),
                        colors =
                            ButtonDefaults.buttonColors(
                                color = HausColors.current.surface,
                                contentColor = HausColors.current.textPrimary,
                            ),
                    ) {
                        HausControlIcon(
                            if (favorite) HausControlSymbol.Favorite
                            else HausControlSymbol.NotFavorite,
                            HausColors.current.textPrimary,
                        )
                    }
                }
                Text(
                    text = formatDuration(track.durationSeconds),
                    color = HausColors.current.textSecondary,
                    style = HausTypography.label,
                )
            }
        },
    )
}

@Composable
private fun TrackMenu(
    track: Track,
    selectionModeActive: Boolean,
    selectTrackContentDescription: String,
    onStartSelection: () -> Unit,
    onEditMetadata: (() -> Unit)?,
    moreActionsExpanded: Boolean,
    setExpanded: (Boolean) -> Unit,
) {
    val actionTarget = hausActionTarget
    if (!selectionModeActive || onEditMetadata != null) {
        val moreLabel =
            stringResource(
                Res.string.track_more_actions_format,
                track.title,
            )
        Box {
            Button(
                onClick = { setExpanded(true) },
                modifier =
                    Modifier.size(actionTarget)
                        .testTag("track-row-more-actions")
                        .semantics {
                            contentDescription = moreLabel
                        },
                cornerRadius = HausShapes.control,
                insideMargin = PaddingValues(0.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        color = HausColors.current.surface,
                        contentColor = HausColors.current.textPrimary,
                    ),
            ) {
                Icon(Icons.Outlined.MoreVert, contentDescription = null)
            }
            HausMenu(
                expanded = moreActionsExpanded,
                onDismissRequest = { setExpanded(false) },
            ) {
                if (!selectionModeActive) {
                    HausMenuItem(
                        text = {
                            Text(
                                selectTrackContentDescription,
                                color = HausColors.current.textPrimary,
                            )
                        },
                        onClick = {
                            setExpanded(false)
                            onStartSelection()
                        },
                        modifier = Modifier.testTag("track-row-select"),
                    )
                }
                onEditMetadata?.let { editMetadata ->
                    HausMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    Res.string.metadata_edit_action,
                                    track.title,
                                ),
                                color = HausColors.current.textPrimary,
                            )
                        },
                        onClick = {
                            setExpanded(false)
                            editMetadata()
                        },
                        modifier =
                            Modifier.testTag("track-row-edit-metadata"),
                    )
                }
            }
        }
    }
}

@Composable
internal fun TableHeader(
    query: LibraryBrowseQuery,
    mode: BrowseMode,
    sort: (LibrarySort) -> Unit,
    direction: (LibrarySortDirection) -> Unit,
) {
    val sorted = query.sortExplicit || mode !in listOf(BrowseMode.RecentlyPlayed, BrowseMode.RecentlyAdded)
    Row(Modifier.fillMaxWidth().padding(end = 160.dp)) {
        for (field in listOf(LibrarySort.Title, LibrarySort.Artist, LibrarySort.Album)) {
            val active = sorted && field == query.sort
            val ascending = query.direction == LibrarySortDirection.Ascending
            val order = stringResource(query.direction.labelResource())
            Text(
                stringResource(field.labelResource()) + if (!active) "" else if (ascending) " ↑" else " ↓",
                color = HausColors.current.textPrimary,
                style = HausTypography.label,
                modifier = Modifier.weight(if (field == LibrarySort.Title) 1.3f else 1f)
                    .heightIn(min = 44.dp).testTag("table-$field")
                    .semantics { if (active) stateDescription = order }
                    .hausClickable {
                        if (!active) sort(field)
                        else direction(if (ascending) LibrarySortDirection.Descending else LibrarySortDirection.Ascending)
                    }.padding(8.dp),
            )
        }
    }
}

@Composable
internal fun TableTrackRow(
    track: Track,
    labels: LibrarySharedLabels,
    playing: Boolean,
    selectedTrack: Boolean,
    selectionMode: Boolean,
    favorite: Boolean,
    requestFocus: Boolean,
    onFocused: () -> Unit,
    onMove: (Int, Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onExtend: () -> Unit,
    onToggle: () -> Unit,
    onPlay: () -> Unit,
    onFavorite: (Boolean) -> Unit,
    onEdit: (() -> Unit)?,
) {
    val focus = remember { FocusRequester() }
    var menuOpen by remember(selectionMode) { mutableStateOf(false) }
    val colors = HausColors.current
    val favoriteLabel = if (favorite) labels.removeFavorite(track.title) else labels.addFavorite(track.title)
    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            focus.requestFocus()
            onFocused()
        }
    }
    Row(Modifier.fillMaxWidth().background(if (selectedTrack) colors.raisedSurface else Color.Transparent),
        verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).heightIn(min = 44.dp).testTag("table-row-${track.id}")
            .focusRequester(focus)
            .semantics {
                selected = selectedTrack
                if (playing) stateDescription = labels.nowPlayingBadge
                role = Role.Button
            }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    event.key == Key.A && event.isMetaPressed -> onSelectAll()
                    event.key == Key.DirectionDown -> onMove(1, event.isShiftPressed)
                    event.key == Key.DirectionUp -> onMove(-1, event.isShiftPressed)
                    event.key == Key.Enter && event.isMetaPressed -> onToggle()
                    event.key == Key.Enter && event.isShiftPressed -> onExtend()
                    event.key == Key.Enter -> onPlay()
                    else -> return@onPreviewKeyEvent false
                }
                true
            }
            .pointerInput(onToggle, onExtend) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type != PointerEventType.Press || event.changes.any { it.isConsumed }) continue
                        val keys = event.keyboardModifiers
                        when {
                            event.buttons.isSecondaryPressed -> menuOpen = true
                            keys.isShiftPressed -> onExtend()
                            keys.isMetaPressed -> onToggle()
                            else -> continue
                        }
                        event.changes.forEach { it.consume() }
                        focus.requestFocus()
                    }
                }
            }
            .hausClickable(if (selectionMode) onToggle else onPlay),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for ((index, cell) in listOf(track.title, track.artist, track.album).withIndex()) {
                Text(cell, modifier = Modifier.weight(if (index == 0) 1.3f else 1f).padding(horizontal = 8.dp),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (index != 0) colors.textSecondary else if (playing) colors.primaryAction else colors.textPrimary,
                    style = HausTypography.label)
            }
        }
        Row(Modifier.width(160.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(formatDuration(track.durationSeconds), Modifier.weight(1f),
                color = colors.textSecondary, style = HausTypography.label)
            Box(Modifier.size(48.dp).semantics {
                contentDescription = favoriteLabel
                toggleableState = if (favorite) ToggleableState.On else ToggleableState.Off
            }.hausClickable { onFavorite(!favorite) }, contentAlignment = Alignment.Center) {
                HausControlIcon(if (favorite) HausControlSymbol.Favorite else HausControlSymbol.NotFavorite,
                    colors.textPrimary)
            }
            TrackMenu(track, selectionMode, labels.selectTrack(track.title), onToggle, onEdit, menuOpen) { menuOpen = it }
        }
    }
}

@Composable
private fun AlbumMark(
    track: Track,
    selected: Boolean,
    labels: LibrarySharedLabels,
    artworkLoader: suspend (String) -> ByteArray?,
    modifier: Modifier = Modifier,
) {
    val albumArtContentDescription = labels.albumArt
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(HausShapes.artwork))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(track.accent.start), Color(track.accent.end)),
                    ),
                ),
        contentAlignment = Alignment.Center,
    ) {
        LazyTrackArtworkImage(
            trackId = track.id,
            eagerArtworkBytes = track.artworkBytes,
            contentDescription = albumArtContentDescription,
            role = ArtworkImageRole.Thumbnail,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            artworkLoader = artworkLoader,
        ) {
            Text(
                text = track.title.firstOrNull()?.uppercase() ?: "♪",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
            )
        }
        if (selected) {
            Box(
                modifier =
                    Modifier.size(18.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f)),
            )
        }
    }
}

@Composable
internal fun AlbumCard(
    album: AlbumGroup,
    labels: LibrarySharedLabels,
    artworkLoader: suspend (String) -> ByteArray?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val count = trackCountString(album.tracks.size)
    CollectionCard(
        title = album.album,
        subtitle = album.artist?.let {
            stringResource(Res.string.artist_album_tracks_format, it, count)
        } ?: count,
        description = stringResource(Res.string.album_accessibility_format, album.album),
        artworkDescription = labels.albumArtwork,
        artworkTrack = album.tracks.firstOrNull(),
        artworkLoader = artworkLoader,
        modifier = modifier,
        onClick = onClick,
    )
}

@Composable
internal fun ArtistCard(
    artist: ArtistGroup,
    artworkLoader: suspend (String) -> ByteArray?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    CollectionCard(
        title = artist.artist,
        subtitle = stringResource(
            Res.string.album_track_count_format,
            albumCountString(artist.albumCount),
            trackCountString(artist.tracks.size)),
        description = stringResource(Res.string.artist_accessibility_format, artist.artist),
        artworkDescription = stringResource(Res.string.artist_artwork),
        artworkTrack = artist.tracks.firstOrNull(),
        artworkLoader = artworkLoader,
        modifier = modifier,
        onClick = onClick,
    )
}

@Composable
private fun CollectionCard(
    title: String,
    subtitle: String,
    description: String,
    artworkDescription: String,
    artworkTrack: Track?,
    artworkLoader: suspend (String) -> ByteArray?,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Card(
        modifier =
            modifier
                .clip(RoundedCornerShape(HausShapes.group))
                .hausClickable(onClick = onClick)
                .semantics { contentDescription = description },
        cornerRadius = HausShapes.group,
        colors = CardDefaults.defaultColors(color = HausColors.current.surface),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {

            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .aspectRatio(1f)
                        .clearAndSetSemantics {}
                        .clip(RoundedCornerShape(HausShapes.artwork))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    HausColors.current.textPrimary,
                                    HausColors.current.primaryAction),
                            ),
                        ),
                contentAlignment = Alignment.Center,
            ) {
                LazyTrackArtworkImage(
                    trackId = artworkTrack?.id,
                    eagerArtworkBytes = artworkTrack?.artworkBytes,
                    contentDescription = artworkDescription,
                    role = ArtworkImageRole.Card,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    artworkLoader = artworkLoader,
                ) {
                    Text(
                        text = title.take(2).uppercase().ifBlank { "♪" },
                        color = HausColors.current.onPrimaryAction,
                        // Decorative monogram: scale like an image, not the title below it.
                        fontSize = with(androidx.compose.ui.platform.LocalDensity.current) { 36.dp.toSp() },
                        maxLines = 1,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
            Text(
                text = title,
                color = HausColors.current.textPrimary,
                style = HausTypography.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = HausColors.current.textSecondary,
                style = HausTypography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
