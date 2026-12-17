package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
            if (!selectionModeActive || onEditMetadata != null) {
                var moreActionsExpanded by
                    remember(track.id, selectionModeActive) {
                        mutableStateOf(false)
                    }
                val moreLabel =
                    stringResource(
                        Res.string.track_more_actions_format,
                        track.title,
                    )
                Box {
                    Button(
                        onClick = { moreActionsExpanded = true },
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
                        onDismissRequest = { moreActionsExpanded = false },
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
                                    moreActionsExpanded = false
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
                                    moreActionsExpanded = false
                                    editMetadata()
                                },
                                modifier =
                                    Modifier.testTag("track-row-edit-metadata"),
                            )
                        }
                    }
                }
            }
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
    val albumContentDescription =
        stringResource(Res.string.album_accessibility_format, album.album)
    Card(
        modifier =
            modifier
                .clip(RoundedCornerShape(HausShapes.group))
                .hausClickable(onClick = onClick)
                .semantics { contentDescription = albumContentDescription },
        cornerRadius = HausShapes.group,
        colors = CardDefaults.defaultColors(color = HausColors.current.surface),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val albumArtworkTrack =
                remember(album.tracks) { album.tracks.firstOrNull() }
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .aspectRatio(1f)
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
                    trackId = albumArtworkTrack?.id,
                    eagerArtworkBytes = albumArtworkTrack?.artworkBytes,
                    contentDescription = labels.albumArtwork,
                    role = ArtworkImageRole.Card,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    artworkLoader = artworkLoader,
                ) {
                    Text(
                        text = album.album.take(2).uppercase(),
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
            Text(
                text = album.album,
                color = HausColors.current.textPrimary,
                style = HausTypography.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    if (album.artist != null)
                        stringResource(
                            Res.string.artist_album_tracks_format,
                            album.artist,
                            trackCountString(album.tracks.size))
                    else trackCountString(album.tracks.size),
                color = HausColors.current.textSecondary,
                style = HausTypography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun ArtistRow(
    artist: ArtistGroup,
    labels: LibrarySharedLabels,
    artworkLoader: suspend (String) -> ByteArray?,
    onClick: () -> Unit,
) {
    val artistContentDescription =
        stringResource(Res.string.artist_accessibility_format, artist.artist)
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(HausShapes.group))
                .background(HausColors.current.surface.copy(alpha = 0.54f))
                .border(
                    1.dp,
                    HausColors.current.divider,
                    RoundedCornerShape(HausShapes.group),
                )
                .hausClickable(onClick = onClick)
                .semantics { contentDescription = artistContentDescription }
                .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val artistArtworkTrack =
            remember(artist.tracks) { artist.tracks.firstOrNull() }
        Box(
            modifier =
                Modifier.size(54.dp)
                    .clip(CircleShape)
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
                trackId = artistArtworkTrack?.id,
                eagerArtworkBytes = artistArtworkTrack?.artworkBytes,
                contentDescription = stringResource(Res.string.artist_artwork),
                role = ArtworkImageRole.Card,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                artworkLoader = artworkLoader,
            ) {
                Text(
                    text = artist.artist.firstOrNull()?.uppercase() ?: "♪",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = artist.artist,
                    color = HausColors.current.textPrimary,
                    style = HausTypography.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        stringResource(
                            Res.string.album_track_count_format,
                            albumCountString(artist.albumCount),
                            trackCountString(artist.tracks.size)),
                    color = HausColors.current.textSecondary,
                    style = HausTypography.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
    }
}
