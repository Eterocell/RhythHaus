package com.eterocell.rhythhaus.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.heading
import com.eterocell.rhythhaus.AlbumIdentity
import com.eterocell.rhythhaus.ui.hausClickable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.ui.ArtworkImage
import com.eterocell.rhythhaus.ui.ArtworkImageRole
import com.eterocell.rhythhaus.ui.HausControlIcon
import com.eterocell.rhythhaus.ui.HausControlSymbol
import com.eterocell.rhythhaus.ui.HausIconButton as IconButton
import com.eterocell.rhythhaus.ui.HausMenu
import com.eterocell.rhythhaus.ui.HausMenuItem
import com.eterocell.rhythhaus.ui.HausSongRow
import com.eterocell.rhythhaus.ui.HausVerticalScrollbar
import com.eterocell.rhythhaus.ui.LocalHausDesktopDensity
import com.eterocell.rhythhaus.ui.songArtistAlbumSubtitle
import com.eterocell.rhythhaus.ui.supportsHausDesktopPointer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.search.generated.resources.Res
import rhythhaus.feature.search.generated.resources.search_albums
import rhythhaus.feature.search.generated.resources.search_recent
import rhythhaus.feature.search.generated.resources.search_import
import rhythhaus.feature.search.generated.resources.search_artists
import rhythhaus.feature.search.generated.resources.search_tracks
import rhythhaus.feature.search.generated.resources.search_blank_query_guidance
import rhythhaus.feature.search.generated.resources.search_edit_metadata_action_format
import rhythhaus.feature.search.generated.resources.search_favorite_add
import rhythhaus.feature.search.generated.resources.search_favorite_remove
import rhythhaus.feature.search.generated.resources.search_more_actions_format
import rhythhaus.feature.search.generated.resources.search_no_tracks_match_format
import rhythhaus.feature.search.generated.resources.search_placeholder
import rhythhaus.feature.search.generated.resources.search_results_count_many
import rhythhaus.feature.search.generated.resources.search_results_count_one
import rhythhaus.feature.search.generated.resources.search_results_count_zero
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults

internal const val SearchResultCountTestTag = "search-result-count"
internal const val SearchNoMatchTestTag = "search-no-match"
internal const val SearchBlankQueryGuidanceTestTag =
    "search-blank-query-guidance"
internal const val SearchBottomSpacerTestTag = "search-bottom-spacer"
internal const val SearchArtworkSlotTestTag = "search-artwork-slot"
internal const val SearchNeutralArtworkTestTag = "search-neutral-artwork"
internal val SearchRenderedText =
    SemanticsPropertyKey<String>("SearchRenderedText")

/**
 * Shared-owned wording consumed by [SearchContent]. Value equality makes
 * unchanged labels stable across recomposition; callers provide
 * already-localized text.
 *
 * @property clear Label for the query-clear action.
 * @property nowPlaying Accessibility state for the current result.
 */
public data class SearchSharedLabels(
    /** Query-clear action label resolved by Shared. */
    public val clear: String,
    /** Current-result accessibility state resolved by Shared. */
    public val nowPlaying: String,
)

/**
 * Renders Search over [libraryTracks]. Search owns its query, filtering, result
 * rendering, focus, count, and empty state. Shared owns route, selection,
 * scroll persistence, playback, and bottom-bar policy.
 *
 * @param libraryTracks Tracks searched in their supplied order.
 * @param currentTrackId Current playback track ID, or null when no track is
 *   current.
 * @param isPlaying Whether the current track is actively playing.
 * @param labels Shared-owned localized clear and Now Playing labels.
 * @param selectTrackLabel Composably resolves the localized long-press/content
 *   description for a title using Shared's structured
 *   `stringResource(select_track_format, title)` when Search composes a row; no
 *   generated resource handle crosses the boundary.
 * @param selectionModeActive Whether Search rows currently select rather than
 *   play.
 * @param selectedTrackIds Immutable selected IDs effective for the Search page.
 * @param onStartSelection Requests Search selection beginning with the given
 *   track ID.
 * @param onToggleSelection Requests one toggle of the given Search track ID.
 * @param onVisibleTrackIdsChanged Receives filtered IDs whenever their sequence
 *   changes.
 * @param onScrollPositionChanged Receives first visible item index and pixel
 *   offset.
 * @param onPlayTrack Requests playback of ordered filtered results at the
 *   selected result.
 * @param onDismiss Requests Shared completion after a result starts playback.
 * @param onEditTrackMetadata Requests app-local metadata editing by track ID,
 *   or null when editing is unavailable.
 * @param playingIndicator Composes Shared-owned current-playing indication in a
 *   playing row.
 * @param artworkLoader Loads persisted artwork bytes for a composed result's
 *   track ID. Rows request it lazily, so only visible results load, and every
 *   absent, failed, or cancelled load keeps the neutral decorative fallback.
 * @param bottomContentPadding Reserved trailing list space for Shared shell
 *   chrome.
 * @param modifier Modifier applied to the Search root.
 * @param initialFirstVisibleItemIndex First visible result-list item restored
 *   by Shared after the Search destination is re-composed.
 * @param initialFirstVisibleItemScrollOffset Pixel offset for that first
 *   visible item.
 * @param interactive Whether to request initial focus for the query field.
 *   Callers that restore the screen without user intent (e.g. after a
 *   configuration change) pass false to avoid stealing focus; results remain
 *   fully interactive either way.
 * @param favoriteTrackIds Authoritative favorite membership.
 * @param onSetTrackFavorite Requests the desired state when mutations are
 *   available.
 * @param durationLabel Formats a known duration supplied in milliseconds.
 */
@Composable
public fun SearchContent(
    libraryTracks: List<LibraryTrack>,
    currentTrackId: String?,
    isPlaying: Boolean,
    labels: SearchSharedLabels,
    selectTrackLabel: @Composable (String) -> String,
    selectionModeActive: Boolean,
    selectedTrackIds: Set<String>,
    onStartSelection: (String) -> Unit,
    onToggleSelection: (String) -> Unit,
    onVisibleTrackIdsChanged: (List<String>) -> Unit,
    onScrollPositionChanged:
        (firstVisibleItemIndex: Int, firstVisibleItemScrollOffset: Int) -> Unit,
    onPlayTrack:
        (
            orderedResults: List<LibraryTrack>,
            selectedTrack: LibraryTrack) -> Unit,
    onDismiss: () -> Unit,
    playingIndicator: @Composable () -> Unit,
    artworkLoader: suspend (String) -> ByteArray?,
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
    initialFirstVisibleItemIndex: Int = 0,
    initialFirstVisibleItemScrollOffset: Int = 0,
    interactive: Boolean = true,
    onEditTrackMetadata: ((String) -> Unit)? = null,
    favoriteTrackIds: Set<String> = emptySet(),
    onSetTrackFavorite: ((String, Boolean) -> Unit)? = null,
    durationLabel: ((Long) -> String)? = null,
    onOpenArtist: ((String) -> Unit)? = null,
    onOpenAlbum: ((AlbumIdentity) -> Unit)? = null,
    recentTracks: List<LibraryTrack> = emptyList(),
    onImport: (() -> Unit)? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    var initialFocusRequested by remember { mutableStateOf(false) }
    val resultListState =
        rememberLazyListState(
            initialFirstVisibleItemIndex = initialFirstVisibleItemIndex,
            initialFirstVisibleItemScrollOffset =
                initialFirstVisibleItemScrollOffset,
        )
    fun editQuery(value: String) {
        if (!value.trim().equals(query.trim(), ignoreCase = true)) {
            resultListState.requestScrollToItem(0)
        }
        query = value
    }
    val filtered =
        if (query.isBlank()) recentTracks
        else remember(query, libraryTracks) { filterSearchTracks(libraryTracks, query) }
    val visibleTrackIds = remember(filtered) { filtered.map(LibraryTrack::id) }
    val trackKeys = remember(visibleTrackIds) {
        val occurrences = mutableMapOf<String, Int>()
        visibleTrackIds.map { id ->
            val ordinal = occurrences[id] ?: 0
            occurrences[id] = ordinal + 1
            "track:$ordinal:$id"
        }
    }
    val groups = remember(filtered, query) { matchingCollections(filtered, query) }
    val currentOnVisibleTrackIdsChanged by
        rememberUpdatedState(onVisibleTrackIdsChanged)
    val currentOnScrollPositionChanged by
        rememberUpdatedState(onScrollPositionChanged)
    LaunchedEffect(visibleTrackIds) {
        currentOnVisibleTrackIdsChanged(visibleTrackIds)
    }
    LaunchedEffect(interactive) {
        if (interactive && !initialFocusRequested) {
            focusRequester.requestFocus()
            initialFocusRequested = true
        }
    }
    LaunchedEffect(
        resultListState.firstVisibleItemIndex,
        resultListState.firstVisibleItemScrollOffset) {
            currentOnScrollPositionChanged(
                resultListState.firstVisibleItemIndex,
                resultListState.firstVisibleItemScrollOffset)
        }
    Box(modifier.fillMaxSize().background(HausColors.current.background)) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = HausColors.current.background) {
                Column(
                    Modifier.fillMaxSize().padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            Modifier.fillMaxWidth()
                                .border(
                                    1.dp,
                                    HausColors.current.textSecondary.copy(
                                        alpha = 0.3f),
                                    RoundedCornerShape(12.dp))) {
                                TextField(
                                    value = query,
                                    onValueChange = ::editQuery,
                                    modifier =
                                        Modifier.fillMaxWidth()
                                            .focusRequester(focusRequester),
                                    insideMargin = DpSize(16.dp, 14.dp),
                                    colors =
                                        TextFieldDefaults.textFieldColors(
                                            backgroundColor =
                                                HausColors.current.background,
                                            labelColor =
                                                HausColors.current
                                                    .textSecondary,
                                            borderColor = Color.Transparent),
                                    cornerRadius = 12.dp,
                                    label =
                                        stringResource(
                                            Res.string.search_placeholder),
                                    useLabelAsPlaceholder = true,
                                    singleLine = true,
                                    textStyle =
                                        TextStyle(
                                            color =
                                                HausColors.current.textPrimary,
                                            fontSize = 15.sp),
                                    cursorBrush =
                                        SolidColor(
                                            HausColors.current.primaryAction),
                                    trailingIcon =
                                        if (query.isNotEmpty()) {
                                            {
                                                IconButton(
                                                    onClick = {
                                                        editQuery("")
                                                    },
                                                    backgroundColor =
                                                        Color.Transparent,
                                                    minWidth = 48.dp,
                                                    minHeight = 48.dp) {
                                                        Text(
                                                            labels.clear,
                                                            color =
                                                                HausColors
                                                                    .current
                                                                    .primaryAction,
                                                            fontSize = 12.sp,
                                                            fontWeight =
                                                                FontWeight
                                                                    .Black)
                                                    }
                                            }
                                        } else null)
                            }
                        if (query.isBlank() && filtered.isEmpty() && libraryTracks.isEmpty() && onImport != null) {
                            SearchLink(stringResource(Res.string.search_import), "search-import", interactive, onImport)
                        } else if (query.isBlank() && filtered.isEmpty()) {
                            val guidance =
                                stringResource(
                                    Res.string.search_blank_query_guidance)
                            Text(
                                guidance,
                                color = HausColors.current.textSecondary,
                                fontSize = 15.sp,
                                modifier =
                                    Modifier.testTag(
                                            SearchBlankQueryGuidanceTestTag)
                                        .padding(top = 24.dp))
                        } else {
                            val resultCount =
                                if (query.isBlank()) stringResource(Res.string.search_recent)
                                else searchResultCountLabel(filtered.size)
                            Text(
                                resultCount,
                                color = HausColors.current.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier =
                                    Modifier.testTag(SearchResultCountTestTag)
                                        .semantics {
                                            this[SearchRenderedText] =
                                                resultCount
                                        })
                            if (filtered.isEmpty()) {
                                val noMatch =
                                    stringResource(
                                        Res.string
                                            .search_no_tracks_match_format,
                                        query)
                                Text(
                                    noMatch,
                                    color = HausColors.current.textSecondary,
                                    fontSize = 15.sp,
                                    modifier =
                                        Modifier.padding(top = 24.dp)
                                            .testTag(SearchNoMatchTestTag)
                                            .semantics {
                                                this[SearchRenderedText] =
                                                    noMatch
                                            })
                            } else
                                Box {
                                    LazyColumn(
                                        state = resultListState,
                                        verticalArrangement =
                                            Arrangement.spacedBy(4.dp)) {
                                            val allowDetails = interactive && !selectionModeActive
                                            val artists = onOpenArtist != null && groups.artists.isNotEmpty()
                                            val albums = onOpenAlbum != null && groups.albums.isNotEmpty()
                                            if (artists && onOpenArtist != null) {
                                                item("artists") { SearchHeading(stringResource(Res.string.search_artists)) }
                                                items(groups.artists, key = { "artist:$it" }) { artist ->
                                                    SearchLink(artist, "search-artist:$artist", allowDetails) { onOpenArtist(artist) }
                                                }
                                            }
                                            if (albums && onOpenAlbum != null) {
                                                item("albums") { SearchHeading(stringResource(Res.string.search_albums)) }
                                                items(groups.albums, key = { "album:${it.album.length}:${it.album}:${it.albumArtist}" }) { album ->
                                                    SearchLink("${album.album} · ${album.albumArtist}",
                                                        "search-album:${album.album}:${album.albumArtist}", allowDetails) { onOpenAlbum(album) }
                                                }
                                            }
                                            if (artists || albums) {
                                                item("tracks") { SearchHeading(stringResource(Res.string.search_tracks)) }
                                            }
                                            itemsIndexed(filtered, key = { index, _ -> trackKeys[index] }) { _, track ->
                                                    SearchResultRow(
                                                        track,
                                                        track.id ==
                                                            currentTrackId,
                                                        isPlaying,
                                                        labels.nowPlaying,
                                                        selectTrackLabel,
                                                        selectionModeActive,
                                                        track.id in
                                                            selectedTrackIds,
                                                        onPlay = {
                                                            onPlayTrack(
                                                                filtered, track)
                                                        },
                                                        onToggleSelection = {
                                                            onToggleSelection(
                                                                track.id)
                                                        },
                                                        onStartSelection = {
                                                            onStartSelection(
                                                                track.id)
                                                        },
                                                        onEditTrackMetadata =
                                                            onEditTrackMetadata,
                                                        playingIndicator =
                                                            playingIndicator,
                                                        artworkLoader =
                                                            artworkLoader,
                                                        favorite =
                                                            track.id in
                                                                favoriteTrackIds,
                                                        onSetFavorite =
                                                            onSetTrackFavorite,
                                                        durationLabel =
                                                            track.durationMillis
                                                                ?.let {
                                                                    durationLabel
                                                                        ?.invoke(
                                                                            it)
                                                                },
                                                    )
                                                }
                                            item {
                                                Spacer(
                                                    Modifier.height(
                                                            bottomContentPadding)
                                                        .testTag(
                                                            SearchBottomSpacerTestTag))
                                            }
                                        }
                                    if (supportsHausDesktopPointer &&
                                        LocalHausDesktopDensity.current) {
                                        HausVerticalScrollbar(
                                            resultListState,
                                            Modifier.align(Alignment.CenterEnd))
                                    }
                                }
                        }
                    }
            }
    }
}

internal fun filterSearchTracks(
    libraryTracks: List<LibraryTrack>,
    query: String
): List<LibraryTrack> {
    // Surrounding whitespace is typing noise, not part of the term: an
    // untrimmed query would fail to match rows the user can plainly see.
    val term = query.trim()
    if (term.isEmpty()) return emptyList()
    return libraryTracks.filter { track ->
        track.title.contains(term, ignoreCase = true) ||
            track.artist.orEmpty().contains(term, ignoreCase = true) ||
            track.album.orEmpty().contains(term, ignoreCase = true)
    }
}

internal data class SearchCollections(val artists: List<String>, val albums: List<AlbumIdentity>)

internal fun matchingCollections(tracks: List<LibraryTrack>, query: String): SearchCollections {
    val term = query.trim()
    if (term.isEmpty()) return SearchCollections(emptyList(), emptyList())
    val artists = linkedSetOf<String>()
    val albums = linkedSetOf<AlbumIdentity>()
    for (track in tracks) {
        if (track.artist.contains(term, ignoreCase = true)) artists.add(track.artist)
        if (track.album.contains(term, ignoreCase = true)) {
            albums.add(AlbumIdentity.of(track.album, track.albumArtist, track.artist))
        }
    }
    return SearchCollections(artists.toList(), albums.toList())
}

@Composable
private fun SearchHeading(text: String) {
    Text(text, modifier = Modifier.padding(vertical = 8.dp).semantics { heading() },
        color = HausColors.current.textSecondary, fontWeight = FontWeight.Bold)
}

@Composable
private fun SearchLink(label: String, tag: String, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag)
        .then(if (enabled) Modifier.hausClickable(onClick) else Modifier),
        contentAlignment = Alignment.CenterStart) {
        Text(label, color = if (enabled) HausColors.current.primaryAction else HausColors.current.disabledContent)
    }
}

@Composable
private fun searchResultCountLabel(count: Int): String =
    when (count) {
        0 -> stringResource(Res.string.search_results_count_zero)
        1 -> stringResource(Res.string.search_results_count_one)
        else -> stringResource(Res.string.search_results_count_many, count)
    }

@Composable
internal fun SearchResultRow(
    track: LibraryTrack,
    isNowPlaying: Boolean,
    isPlaying: Boolean,
    nowPlayingLabel: String,
    selectTrackLabel: @Composable (String) -> String,
    selectionModeActive: Boolean,
    isSelected: Boolean,
    onPlay: () -> Unit,
    onToggleSelection: () -> Unit,
    onStartSelection: () -> Unit,
    onEditTrackMetadata: ((String) -> Unit)?,
    playingIndicator: @Composable () -> Unit,
    artworkLoader: suspend (String) -> ByteArray?,
    favorite: Boolean = false,
    onSetFavorite: ((String, Boolean) -> Unit)? = null,
    durationLabel: String? = null,
) {
    val selectionLabel = selectTrackLabel(track.title)
    var moreActionsExpanded by remember(track.id) { mutableStateOf(false) }
    val hasMoreActions = !selectionModeActive || onEditTrackMetadata != null
    HausSongRow(
        title = track.title,
        subtitle = songArtistAlbumSubtitle(track.artist, track.album),
        selectionMode = selectionModeActive,
        selected = isSelected,
        playing = isNowPlaying,
        interactive = true,
        onActivate = {
            if (selectionModeActive) onToggleSelection() else onPlay()
        },
        onSelect = onStartSelection,
        selectLabel = selectionLabel,
        playingLabel = nowPlayingLabel,
        artwork = { SearchResultArtwork(track, artworkLoader) },
        indicator = { if (isPlaying) playingIndicator() },
        trailing = {
            if (hasMoreActions) {
                val moreLabel =
                    stringResource(
                        Res.string.search_more_actions_format,
                        track.title,
                    )
                Box {
                    IconButton(
                        onClick = { moreActionsExpanded = true },
                        modifier =
                            Modifier.size(48.dp)
                                .testTag("search-result-more-actions")
                                .semantics {
                                    contentDescription = moreLabel
                                },
                        backgroundColor = Color.Transparent,
                        minHeight = 48.dp,
                        minWidth = 48.dp,
                    ) {
                        HausControlIcon(
                            HausControlSymbol.More,
                            HausColors.current.textSecondary)
                    }
                    HausMenu(
                        expanded = moreActionsExpanded,
                        onDismissRequest = { moreActionsExpanded = false },
                    ) {
                        if (!selectionModeActive) {
                            HausMenuItem(
                                text = { Text(selectionLabel) },
                                onClick = {
                                    moreActionsExpanded = false
                                    onStartSelection()
                                },
                                modifier =
                                    Modifier.testTag("search-result-select"),
                            )
                        }
                        onEditTrackMetadata?.let { editTrackMetadata ->
                            HausMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            Res.string
                                                .search_edit_metadata_action_format,
                                            track.title,
                                        ))
                                },
                                onClick = {
                                    moreActionsExpanded = false
                                    editTrackMetadata(track.id)
                                },
                                modifier =
                                    Modifier.testTag(
                                        "search-result-edit-metadata"),
                            )
                        }
                    }
                }
            }
            if (!selectionModeActive) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (onSetFavorite != null) {
                        val favoriteLabel =
                            stringResource(
                                if (favorite) Res.string.search_favorite_remove
                                else Res.string.search_favorite_add,
                                track.title,
                            )
                        IconButton(
                            onClick = { onSetFavorite(track.id, !favorite) },
                            minWidth = 48.dp,
                            minHeight = 48.dp,
                            backgroundColor = Color.Transparent,
                            modifier =
                                Modifier.testTag("search-favorite-${track.id}")
                                    .semantics {
                                        contentDescription = favoriteLabel
                                        toggleableState =
                                            if (favorite) ToggleableState.On
                                            else ToggleableState.Off
                                    },
                        ) {
                            HausControlIcon(
                                if (favorite) HausControlSymbol.Favorite
                                else HausControlSymbol.NotFavorite,
                                HausColors.current.textPrimary,
                            )
                        }
                    }
                    if (durationLabel != null) {
                        Text(
                            durationLabel,
                            color = HausColors.current.textSecondary,
                            style = HausTypography.label)
                    }
                }
            }
        },
    )
}

/**
 * Loads artwork for one composed result row. Lazy list disposal cancels the
 * effect, and the state is remembered per track ID, so a scrolled-away or
 * replaced row can never publish bytes for a different row.
 */
@Composable
private fun SearchResultArtwork(
    track: LibraryTrack,
    artworkLoader: suspend (String) -> ByteArray?,
) {
    val currentLoader by rememberUpdatedState(artworkLoader)
    var artworkBytes by
        remember(track.id, track.artworkBytes) {
            mutableStateOf(track.artworkBytes)
        }
    LaunchedEffect(track.id, track.artworkBytes) {
        if (artworkBytes == null) {
            artworkBytes =
                withContext(Dispatchers.Default) {
                    loadSearchArtwork(track.id, currentLoader)
                }
        }
    }
    ArtworkImage(
        artworkBytes = artworkBytes,
        // Empty description keeps the thumbnail decorative so the row's title
        // and actions stay the accessible surface.
        contentDescription = "",
        role = ArtworkImageRole.Thumbnail,
        modifier = Modifier.fillMaxSize().testTag(SearchArtworkSlotTestTag),
        contentScale = ContentScale.Crop,
        fallback = { SearchNeutralArtwork() },
    )
}

/**
 * Resolves one row's persisted artwork, treating a loader or decode failure as
 * absent artwork while letting cancellation propagate to the owning row.
 */
internal suspend fun loadSearchArtwork(
    trackId: String,
    artworkLoader: suspend (String) -> ByteArray?,
): ByteArray? =
    try {
        artworkLoader(trackId)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        null
    }

@Composable
private fun SearchNeutralArtwork() {
    Text(
        text = "♪",
        color = HausColors.current.textSecondary,
        fontSize = 18.sp,
        modifier =
            Modifier.clearAndSetSemantics {
                testTag = SearchNeutralArtworkTestTag
            },
    )
}
