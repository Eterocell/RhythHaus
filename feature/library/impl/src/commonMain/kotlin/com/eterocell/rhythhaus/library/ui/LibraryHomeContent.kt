package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import com.eterocell.rhythhaus.ui.supportsHausDesktopPointer
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eterocell.rhythhaus.AlbumIdentity
import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.library.PlatformFolderPickerLauncher
import com.eterocell.rhythhaus.library.ScanProgress
import com.eterocell.rhythhaus.library.TrackPlayHistory
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.ui.HausVerticalScrollbar
import com.eterocell.rhythhaus.ui.LocalHausDesktopDensity
import com.eterocell.rhythhaus.ui.RhythHausBackdrop
import com.eterocell.rhythhaus.ui.recordRhythHausBackdrop
import com.eterocell.rhythhaus.ui.supportsHausDesktopPointer
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.library.generated.resources.Res
import rhythhaus.feature.library.generated.resources.favorites_empty
import rhythhaus.feature.library.generated.resources.filtered_empty
import rhythhaus.feature.library.generated.resources.recently_added_empty
import rhythhaus.feature.library.generated.resources.recently_played_empty
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

/**
 * Renders the library home using only raw feature inputs and callbacks. It owns
 * internal album/artist grouping, its lazy list state, and the recorded
 * backdrop; Shared owns browse state, selection, playback policy, navigation,
 * and scroll storage.
 *
 * @param tracks the authoritative display/playback track sequence.
 * @param browseMode the current library browse mode.
 * @param browseQuery the active ephemeral flat-Home sorting and filtering
 *   state.
 * @param playHistory immutable latest-play projections keyed by track ID.
 * @param createdAtByTrackId immutable creation-time projections keyed by track
 *   ID. Recently added requires an entry for every displayed track.
 * @param sourceOptions immutable configured source identities and display names
 *   available to the source filter.
 * @param sourceIdByTrackId immutable authoritative source IDs keyed by track
 *   ID.
 * @param modifiedAtByTrackId immutable file modification times keyed by track
 *   ID; tracks without a known time have a null value.
 * @param folderPickerLauncher launches the platform folder picker.
 * @param sourcePickerActionVisible whether the import source action is visible.
 * @param importMessage a transient import message, if any.
 * @param scanProgress the active scan progress, if any.
 * @param mutationsEnabled whether source mutations are currently allowed.
 * @param currentTrackId the current playback track ID, or null.
 * @param selectionModeActive whether songs currently select rather than play.
 * @param selectedTrackIds immutable selected IDs effective for the home page.
 * @param labels Shared-provided localized wording for route actions and
 *   artwork.
 * @param homeBackdrop the recorded root backdrop for liquid-glass chrome.
 * @param artworkLoader lazily resolves artwork bytes for a track ID.
 * @param onBrowseModeChange requests a browse-mode change.
 * @param onClearLibrary requests clearing the library.
 * @param onCancelScan requests cancellation of the active scan.
 * @param onOpenAlbum requests navigation to an album detail.
 * @param onOpenArtist requests navigation to an artist detail.
 * @param onPlayTrack requests playback of the ordered tracks at the selected
 *   occurrence.
 * @param onToggleSelection requests one toggle of the given track ID.
 * @param onStartSelection requests selection beginning with the given track ID.
 * @param onVisibleTrackIdsChanged receives the page's track IDs whenever the
 *   page track sequence changes.
 * @param onScrollPositionChanged receives first visible item index and pixel
 *   offset.
 * @param bottomContentPadding reserved trailing list space for Shared shell
 *   chrome.
 * @param favoriteTrackIds immutable authoritative favorite IDs.
 * @param artworkTrackIds immutable IDs whose persisted artwork is non-empty.
 * @param onSetTrackFavorite requests a desired favorite state for a track.
 * @param onBrowseSortChange requests a new flat-Home sort field.
 * @param onBrowseSortDirectionChange requests a new flat-Home sort direction.
 * @param onBrowseFavoriteOnlyChange requests favorite-only filter state.
 * @param onBrowseArtworkOnlyChange requests artwork-only filter state.
 * @param onBrowseSourceIdChange requests the source filter or all sources.
 * @param onSelectRange replaces selection with the requested visible track IDs.
 * @param onEditTrackMetadata requests editing app-local metadata for a track.
 */
@Composable
public fun LibraryHomeContent(
    tracks: List<Track>,
    browseMode: BrowseMode,
    playHistory: Map<String, TrackPlayHistory>,
    createdAtByTrackId: Map<String, Long>,
    folderPickerLauncher: PlatformFolderPickerLauncher,
    sourcePickerActionVisible: Boolean,
    importMessage: String?,
    scanProgress: ScanProgress?,
    mutationsEnabled: Boolean,
    currentTrackId: String?,
    selectionModeActive: Boolean,
    selectedTrackIds: Set<String>,
    labels: LibrarySharedLabels,
    homeBackdrop: RhythHausBackdrop?,
    artworkLoader: suspend (String) -> ByteArray?,
    onBrowseModeChange: (BrowseMode) -> Unit,
    onClearLibrary: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenAlbum: (AlbumIdentity) -> Unit,
    onOpenArtist: (String) -> Unit,
    onPlayTrack: (orderedTracks: List<Track>, selectedTrack: Track) -> Unit,
    onToggleSelection: (trackId: String) -> Unit,
    onStartSelection: (trackId: String) -> Unit,
    onVisibleTrackIdsChanged: (List<String>) -> Unit,
    onScrollPositionChanged:
        (firstVisibleItemIndex: Int, firstVisibleItemScrollOffset: Int) -> Unit,
    bottomContentPadding: Dp,
    favoriteTrackIds: Set<String>,
    artworkTrackIds: Set<String>,
    onSetTrackFavorite: (String, Boolean) -> Unit,
    browseQuery: LibraryBrowseQuery,
    sourceOptions: List<LibraryBrowseSourceOption>,
    sourceIdByTrackId: Map<String, String?>,
    modifiedAtByTrackId: Map<String, Long?>,
    onBrowseSortChange: (LibrarySort) -> Unit,
    onBrowseSortDirectionChange: (LibrarySortDirection) -> Unit,
    onBrowseFavoriteOnlyChange: (Boolean) -> Unit,
    onBrowseArtworkOnlyChange: (Boolean) -> Unit,
    onBrowseSourceIdChange: (String?) -> Unit,
    onEditTrackMetadata: ((String) -> Unit)? = null,
    onSelectRange: (List<String>) -> Unit,
) {
    // Keep projection at the presentation boundary so grouping, ordering, and
    // playback consume the same visible queue.
    val latestScrollPositionChanged by
        rememberUpdatedState(onScrollPositionChanged)
    val latestVisibleTrackIdsChanged by
        rememberUpdatedState(onVisibleTrackIdsChanged)
    val visibleTracks =
        remember(
            tracks,
            browseMode,
            browseQuery,
            favoriteTrackIds,
            artworkTrackIds,
            playHistory,
            createdAtByTrackId,
            sourceIdByTrackId,
            modifiedAtByTrackId,
        ) {
            visibleTracksForBrowseQuery(
                tracks = tracks,
                browseMode = browseMode,
                query = browseQuery,
                favoriteTrackIds = favoriteTrackIds,
                artworkTrackIds = artworkTrackIds,
                sourceIdByTrackId = sourceIdByTrackId,
                playHistory = playHistory,
                createdAtByTrackId = createdAtByTrackId,
                modifiedAtByTrackId = modifiedAtByTrackId,
            )
        }
    val albums =
        if (browseMode == BrowseMode.Albums) {
            remember(visibleTracks) { groupTracksByAlbum(visibleTracks) }
        } else emptyList()
    val artists =
        if (browseMode == BrowseMode.Artists) {
            remember(visibleTracks) { groupTracksByArtist(visibleTracks) }
        } else emptyList()
    val hasActiveFilter =
        browseQuery.favoriteOnly ||
            browseQuery.artworkOnly ||
            browseQuery.sourceId != null
    val emptyBrowseMessage =
        if (tracks.isNotEmpty() && visibleTracks.isEmpty() && hasActiveFilter) {
            stringResource(Res.string.filtered_empty)
        } else if (visibleTracks.isEmpty()) {
            when (browseMode) {
                BrowseMode.Favorites ->
                    stringResource(Res.string.favorites_empty)
                BrowseMode.RecentlyPlayed ->
                    stringResource(Res.string.recently_played_empty)
                BrowseMode.RecentlyAdded ->
                    stringResource(Res.string.recently_added_empty)
                else -> null
            }
        } else {
            null
        }
    val homeListState = rememberLazyListState()
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxWidth.value < WIDE_LIBRARY_BREAKPOINT_DP
        val columns = if (maxWidth < 240.dp * LocalDensity.current.fontScale) 1
                else albumGridColumnsForWidth(maxWidth.value, compact)
                    val table = supportsHausDesktopPointer && !compact &&
                        maxWidth >= 720.dp * LocalDensity.current.fontScale
                    var anchorId by remember(browseMode, visibleTracks) { mutableStateOf<String?>(null) }
                    var focusId by remember(table, visibleTracks) { mutableStateOf<String?>(null) }
        if (albums.isNotEmpty() || artists.isNotEmpty()) {
            // A row's first collection can move inside another row after resize,
            // so LazyColumn's normal first-key restoration is not sufficient.
            val anchor = remember(columns, browseMode) {
                homeListState.layoutInfo.visibleItemsInfo.firstOrNull()
                    ?.takeIf { it.contentType == "collection-row" }
            }
            LaunchedEffect(columns, browseMode) {
                if (anchor == null) return@LaunchedEffect
                val index = if (browseMode == BrowseMode.Albums) {
                    albums.indexOfFirst { it.collectionKey() == anchor.key }
                } else {
                    artists.indexOfFirst { it.collectionKey() == anchor.key }
                }
                if (index >= 0) {
                    // Nonempty grouped lists start with the count and mode picker.
                    homeListState.scrollToItem(2 + index / columns, -anchor.offset)
                }
            }
        }
        Box(
            modifier =
                Modifier.fillMaxSize().recordRhythHausBackdrop(homeBackdrop),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = HausColors.current.background) {
                    Box {
                        LazyColumn(
                            state = homeListState,
                            modifier =
                                Modifier.fillMaxSize().semantics {
                                    if (browseMode == BrowseMode.Songs) {
                                        testTag = "rhythhaus-library-songs-list"
                                    }
                                },
                            verticalArrangement =
                                Arrangement.spacedBy(
                                    if (browseMode.isFlatHomeBrowseMode()) 4.dp
                                    else 18.dp,
                                ),
                        ) {
                            item {
                                Text(
                                    text = trackCountString(visibleTracks.size),
                                    color = HausColors.current.textSecondary,
                                    style = HausTypography.secondary,
                                    modifier =
                                        Modifier.fillMaxWidth().semantics {
                                            testTag = "library-track-count"
                                        },
                                )
                            }
                            if (tracks.isEmpty() &&
                                visibleTracks.isEmpty() &&
                                browseMode.showsLibraryActionsWhenEmpty() &&
                                sourcePickerActionVisible) {
                                item {
                                    ImportAudioCard(
                                        folderPickerLauncher =
                                            folderPickerLauncher,
                                        importMessage = importMessage,
                                        hasImportedTracks = false,
                                        mutationsEnabled = mutationsEnabled,
                                        labels = labels,
                                        onClearLibrary = onClearLibrary,
                                    )
                                }
                            }
                            val activeScanProgress = scanProgress?.takeIf {
                                it.isActive
                            }
                            if (tracks.isEmpty() &&
                                browseMode.showsLibraryActionsWhenEmpty() &&
                                activeScanProgress != null) {
                                val ss = activeScanProgress.session
                                if (ss != null) {
                                    item {
                                        ScanningCard(
                                            foldersVisited = ss.foldersVisited,
                                            filesVisited = ss.filesVisited,
                                            tracksAdded = ss.tracksAdded,
                                            latestItem =
                                                activeScanProgress.latestItem,
                                            labels = labels,
                                            onCancel = onCancelScan,
                                        )
                                    }
                                }
                            }
                            item {
                                BrowseModePicker(
                                    browseMode = browseMode,
                                    compact = compact,
                                    onModeChange = onBrowseModeChange,
                                )
                            }
                            if (browseMode.isFlatHomeBrowseMode()) {
                                item {
                                    LibraryBrowseControls(
                                        query = browseQuery,
                                        showHeading = false,
                                        browseMode = browseMode,
                                        sourceOptions = sourceOptions,
                                        onSortChange = onBrowseSortChange,
                                        onSortDirectionChange =
                                            onBrowseSortDirectionChange,
                                        onFavoriteOnlyChange =
                                            onBrowseFavoriteOnlyChange,
                                        onArtworkOnlyChange =
                                            onBrowseArtworkOnlyChange,
                                        onSourceIdChange =
                                            onBrowseSourceIdChange,
                                    )
                                }
                            }
                            if (emptyBrowseMessage != null) {
                                item {
                                    Text(
                                        text = emptyBrowseMessage,
                                        color =
                                            HausColors.current.textSecondary,
                                        fontSize = 15.sp,
                                        modifier =
                                            Modifier.fillMaxWidth()
                                                .padding(vertical = 24.dp),
                                    )
                                }
                            }
                            when (browseMode) {
                                BrowseMode.Albums -> collectionRows(
                                    albums, columns, compact,
                                    key = AlbumGroup::collectionKey,
                                ) { album, slot ->
                                    AlbumCard(album, labels, artworkLoader, slot) {
                                        onOpenAlbum(AlbumIdentity(album.album, album.albumArtist))
                                    }
                                }
                                BrowseMode.Artists -> collectionRows(
                                    artists, columns, compact,
                                    key = ArtistGroup::collectionKey,
                                ) { artist, slot ->
                                    ArtistCard(artist, artworkLoader, slot) { onOpenArtist(artist.artist) }
                                }

                                BrowseMode.Songs,
                                BrowseMode.Favorites,
                                BrowseMode.RecentlyPlayed,
                                BrowseMode.RecentlyAdded,
                                -> {
                                    if (table && visibleTracks.isNotEmpty()) {
                                        item(key = "table-header") {
                                            TableHeader(browseQuery, browseMode, onBrowseSortChange,
                                                onBrowseSortDirectionChange)
                                        }
                                    }
                                    itemsIndexed(visibleTracks, key = { _, track -> track.id }) { index, track ->
                                        if (table) {
                                            fun select(start: Int, end: Int) {
                                                val ids = visibleTracks.subList(minOf(start, end), maxOf(start, end) + 1)
                                                    .map { it.id }
                                                onSelectRange(ids)
                                            }
                                            fun extend(target: Int) {
                                                val anchor = anchorId ?: track.id.also { anchorId = it }
                                                select(visibleTracks.indexOfFirst { it.id == anchor }
                                                    .takeIf { it >= 0 } ?: index, target)
                                            }
                                            TableTrackRow(
                                                track, labels, track.id == currentTrackId,
                                                track.id in selectedTrackIds, selectionModeActive,
                                                track.id in favoriteTrackIds,
                                                requestFocus = focusId == track.id,
                                                onFocused = { focusId = null },
                                                onMove = { delta, shift ->
                                                    val target = (index + delta).coerceIn(visibleTracks.indices)
                                                    if (shift) extend(target) else anchorId = visibleTracks[target].id
                                                    focusId = visibleTracks[target].id
                                                    val info = homeListState.layoutInfo
                                                    val position = info.totalItemsCount - visibleTracks.size + target
                                                    if (info.visibleItemsInfo.none { it.index == position }) {
                                                        homeListState.requestScrollToItem(position)
                                                    }
                                                },
                                                onSelectAll = { select(0, visibleTracks.lastIndex) },
                                                onExtend = { extend(index) },
                                                onToggle = { anchorId = track.id; onToggleSelection(track.id) },
                                                onPlay = { anchorId = track.id; onPlayTrack(visibleTracks, track) },
                                                onFavorite = { onSetTrackFavorite(track.id, it) },
                                                onEdit = onEditTrackMetadata?.let { edit -> { edit(track.id) } },
                                            )
                                        } else TrackRow(
                                            track = track,
                                            isNowPlaying =
                                                track.id == currentTrackId,
                                            selectionModeActive =
                                                selectionModeActive,
                                            isSelected =
                                                track.id in selectedTrackIds,
                                            labels = labels,
                                            artworkLoader = artworkLoader,
                                            onPlay = {
                                                onPlayTrack(
                                                    visibleTracks, track)
                                            },
                                            onToggleSelection = {
                                                onToggleSelection(track.id)
                                            },
                                            onStartSelection = {
                                                onStartSelection(track.id)
                                            },
                                            favorite =
                                                track.id in favoriteTrackIds,
                                            onSetFavorite = { favorite ->
                                                onSetTrackFavorite(
                                                    track.id, favorite)
                                            },
                                            onEditMetadata =
                                                onEditTrackMetadata?.let { edit
                                                    ->
                                                    { edit(track.id) }
                                                },
                                        )
                                    }
                                }
                            }
                            item {
                                Spacer(Modifier.height(bottomContentPadding))
                            }
                        }
                        if (supportsHausDesktopPointer &&
                            LocalHausDesktopDensity.current &&
                            browseMode.isFlatHomeBrowseMode()) {
                            HausVerticalScrollbar(
                                homeListState,
                                Modifier.align(Alignment.CenterEnd))
                        }
                    }
                }
        }
    }
    LaunchedEffect(homeListState) {
        snapshotFlow {
            homeListState.firstVisibleItemIndex to
                homeListState.firstVisibleItemScrollOffset
        }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                latestScrollPositionChanged(index, offset)
            }
    }
    LaunchedEffect(visibleTracks) {
        latestVisibleTrackIdsChanged(visibleTracks.map { it.id })
    }
}

private fun AlbumGroup.collectionKey() = "album:$album\u0000$albumArtist"

private fun ArtistGroup.collectionKey() = "artist:$artist"

private fun <T : Any> LazyListScope.collectionRows(
    groups: List<T>,
    columns: Int,
    compact: Boolean,
    key: (T) -> String,
    card: @Composable (T, Modifier) -> Unit,
) {
    items(
        count = (groups.size + columns - 1) / columns,
        key = { key(groups[it * columns]) },
        contentType = { "collection-row" },
    ) { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(albumGridGapDp(compact).dp),
        ) {
            repeat(columns) { column ->
                val group = groups.getOrNull(row * columns + column)
                if (group == null) Spacer(Modifier.weight(1f))
                else card(group, Modifier.weight(1f))
            }
        }
    }
}

private fun BrowseMode.showsLibraryActionsWhenEmpty(): Boolean =
    this != BrowseMode.Favorites &&
        this != BrowseMode.RecentlyPlayed &&
        this != BrowseMode.RecentlyAdded
