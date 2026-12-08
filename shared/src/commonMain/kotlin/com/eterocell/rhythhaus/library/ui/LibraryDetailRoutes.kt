package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.LibrarySnapshot
import com.eterocell.rhythhaus.LocalStartupLibraryReady
import com.eterocell.rhythhaus.MarkAppStartupDrawn
import com.eterocell.rhythhaus.PlayableTrack
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.PlaybackState
import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.PlaylistEntry
import com.eterocell.rhythhaus.library.PlaylistRepository
import com.eterocell.rhythhaus.library.PlaylistSummary
import com.eterocell.rhythhaus.library.TrackPlayHistory
import com.eterocell.rhythhaus.library.selectDynamicOccurrenceForPlayback
import com.eterocell.rhythhaus.library.selectLibraryTrackForPlayback
import com.eterocell.rhythhaus.library.selectOccurrenceForPlayback
import com.eterocell.rhythhaus.library.toPlayableTrack
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.ui.HausButton as Button
import org.jetbrains.compose.resources.stringResource
import rhythhaus.shared.generated.resources.Res
import rhythhaus.shared.generated.resources.playlist_changed
import rhythhaus.shared.generated.resources.playlist_load_failed
import rhythhaus.shared.generated.resources.playlist_loading
import rhythhaus.shared.generated.resources.playlist_mutation_failed
import rhythhaus.shared.generated.resources.playlist_retry
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text

internal fun playSearchTrack(
    playbackController: PlaybackController,
    orderedResults: List<LibraryTrack>,
    selectedTrack: LibraryTrack,
    onDismiss: () -> Unit,
) {
    selectLibraryTrackForPlayback(
        playbackController = playbackController,
        visibleQueue = orderedResults.map { it.toPlayableTrack() },
        selectedTrackId = selectedTrack.id,
    )
    onDismiss()
}

/**
 * Resolves the ordered album track sequence for a detail route, matching the
 * feature's internal grouping order (disc, track, lowercase title).
 */
private fun albumDetailTracks(
    tracks: List<Track>,
    album: String,
    albumArtist: String,
): List<Track> =
    tracks
        .filter {
            it.matchesAlbumRoute(album, albumArtist)
        }
        .sortedWith(
            compareBy<Track> { it.discNumber ?: 0 }
                .thenBy { it.trackNumber ?: 0 }
                .thenBy { it.title.lowercase() })

/**
 * Resolves the ordered artist track sequence for a detail route, matching the
 * feature's internal grouping order (disc, track, lowercase title).
 */
private fun artistDetailTracks(
    tracks: List<Track>,
    artist: String
): List<Track> =
    tracks
        .filter { it.artist == artist }
        .sortedWith(
            compareBy<Track> { it.discNumber ?: 0 }
                .thenBy { it.trackNumber ?: 0 }
                .thenBy { it.title.lowercase() })

@Composable
internal fun LibraryRouteContent(
    route: LibraryRoute,
    tracks: List<Track>,
    snapshot: LibrarySnapshot,
    libraryTracks: List<LibraryTrack>,
    playbackController: PlaybackController,
    playbackState: PlaybackState,
    playlistRepository: PlaylistRepository,
    playlistState: PlaylistState,
    onPlaylistStateAction: (PlaylistStateAction) -> Unit,
    onRefreshPlaylists: () -> Unit,
    onPlaylistMutation:
        (PlaylistRepository.() -> Unit, (PlaylistStateAction) -> Unit) -> Unit,
    onRecoverStalePlaylistDetail: (String) -> Unit,
    onDisplayedPlaylistDeleteConfirmed: (PlaylistSnapshot) -> Unit = {},
    selectedTrackId: String?,
    isNowPlayingBarVisible: Boolean,
    onBack: () -> Unit,
    destinationId: LibraryDestinationId? = null,
    playlistAppearanceSource: PlaylistFeatureAppearanceSource,
    registerBackSurface: (LibraryBackSurfacePort) -> () -> Unit = { {} },
    onOpenDetailRoute: (LibraryRoute) -> Unit,
    onTrackSelected: (String) -> Unit,
    onTrackClickFromTracks: (List<Track>, Track) -> Unit,
    onExpandNowPlaying: (Track) -> Unit,
    onScrollPositionChanged: (LibraryScrollPosition) -> Unit,
    artworkLoader: suspend (String) -> ByteArray?,
    homeContent: @Composable ((LibraryRoute) -> Unit) -> Unit,
    trackSelectionState: TrackSelectionState = TrackSelectionState(),
    onTrackSelectionAction: (TrackSelectionAction) -> Unit = {},
    bottomContentPadding: Dp = 0.dp,
    favoriteTrackIds: Set<String>,
    onSetTrackFavorite: (String, Boolean) -> Unit,
    documentActions: @Composable () -> Unit,
    playHistory: Map<String, TrackPlayHistory> = emptyMap(),
    onEditTrackMetadata: ((String) -> Unit)? = null,
    metadataEditorOpen: Boolean = false,
    safeContentPadding: PaddingValues = PaddingValues(),
) {
    val playlistDestinationId =
        destinationId ?: LibraryDestinationId(route, "unpresented")
    val playlistDestination =
        PlaylistFeatureDestination(playlistDestinationId.instanceToken)
    val playlistDismissalPublisher =
        featureDismissalPublisher(playlistDestinationId, registerBackSurface)
    val playableTracksById =
        remember(libraryTracks) {
            libraryTracks.associate { it.id to it.toPlayableTrack() }
        }
    val libraryReady =
        route == LibraryRoute.Home &&
            destinationId != null &&
            LocalStartupLibraryReady.current
    if (libraryReady) MarkAppStartupDrawn()
    val modifier = Modifier.fillMaxSize().padding(safeContentPadding)
    Box(
        if (libraryReady) modifier.testTag("rhythhaus-library-ready")
        else modifier) {
            when (route) {
                is LibraryRoute.AlbumDetail -> {
                    val albumTracks =
                        albumDetailTracks(
                            tracks,
                            route.album,
                            route.albumArtist,
                        )
                    if (albumTracks.isEmpty()) {
                        if (!metadataEditorOpen)
                            LaunchedEffect(route) { onBack() }
                        Box(modifier = Modifier.fillMaxSize())
                    } else {
                        DrillDownView(
                            title = route.album,
                            summary =
                                LibraryDetailSummary.Album(
                                    trackCount = albumTracks.size,
                                    artist =
                                        route.albumArtist.takeIf {
                                            it.isNotBlank()
                                        } ?: albumTracks.firstOrNull()?.artist,
                                ),
                            tracks = albumTracks,
                            representativeArtworkTrack =
                                albumTracks.firstOrNull(),
                            currentTrackId = playbackState.currentTrack?.id,
                            selectionPage =
                                LibrarySelectionPage.Album(
                                    route.album,
                                    route.albumArtist,
                                ),
                            selectionModeActive =
                                trackSelectionState.pageKey ==
                                    TrackSelectionPageKey.Album(
                                        route.album, route.albumArtist) &&
                                    trackSelectionState.selectedTrackIds
                                        .isNotEmpty(),
                            selectedTrackIds =
                                if (trackSelectionState.pageKey ==
                                    TrackSelectionPageKey.Album(
                                        route.album, route.albumArtist))
                                    trackSelectionState.selectedTrackIds
                                else emptySet(),
                            labels = librarySharedLabels(),
                            artworkLoader = artworkLoader,
                            onBack = onBack,
                            onPlayTrack = { orderedTracks, selectedTrack ->
                                onTrackSelected(selectedTrack.id)
                                onTrackClickFromTracks(
                                    orderedTracks, selectedTrack)
                            },
                            onToggleSelection = { trackId ->
                                onTrackSelectionAction(
                                    TrackSelectionAction.Toggle(
                                        TrackSelectionPageKey.Album(
                                            route.album, route.albumArtist),
                                        trackId,
                                    ),
                                )
                            },
                            onStartSelection = { trackId ->
                                onTrackSelectionAction(
                                    TrackSelectionAction.Start(
                                        TrackSelectionPageKey.Album(
                                            route.album, route.albumArtist),
                                        trackId,
                                    ),
                                )
                            },
                            onVisibleTrackIdsChanged = { ids ->
                                onTrackSelectionAction(
                                    TrackSelectionAction.ReconcileVisible(
                                        TrackSelectionPageKey.Album(
                                            route.album, route.albumArtist),
                                        ids))
                            },
                            onScrollPositionChanged = { index, offset ->
                                onScrollPositionChanged(
                                    LibraryScrollPosition(index, offset))
                            },
                            bottomContentPadding = bottomContentPadding,
                            favoriteTrackIds = favoriteTrackIds,
                            onSetTrackFavorite = onSetTrackFavorite,
                            onEditTrackMetadata = onEditTrackMetadata,
                        )
                    }
                }

                is LibraryRoute.ArtistDetail -> {
                    val artistTracks = artistDetailTracks(tracks, route.artist)
                    if (artistTracks.isEmpty()) {
                        if (!metadataEditorOpen)
                            LaunchedEffect(route) { onBack() }
                        Box(modifier = Modifier.fillMaxSize())
                    } else {
                        DrillDownView(
                            title = route.artist,
                            summary =
                                LibraryDetailSummary.Artist(
                                    albumCount =
                                        artistTracks
                                            .map { it.album }
                                            .distinct()
                                            .size,
                                    trackCount = artistTracks.size,
                                ),
                            tracks = artistTracks,
                            representativeArtworkTrack =
                                artistTracks.firstOrNull(),
                            currentTrackId = playbackState.currentTrack?.id,
                            selectionPage =
                                LibrarySelectionPage.Artist(route.artist),
                            selectionModeActive =
                                trackSelectionState.pageKey ==
                                    TrackSelectionPageKey.Artist(
                                        route.artist) &&
                                    trackSelectionState.selectedTrackIds
                                        .isNotEmpty(),
                            selectedTrackIds =
                                if (trackSelectionState.pageKey ==
                                    TrackSelectionPageKey.Artist(route.artist))
                                    trackSelectionState.selectedTrackIds
                                else emptySet(),
                            labels = librarySharedLabels(),
                            artworkLoader = artworkLoader,
                            onBack = onBack,
                            onPlayTrack = { orderedTracks, selectedTrack ->
                                onTrackSelected(selectedTrack.id)
                                onTrackClickFromTracks(
                                    orderedTracks, selectedTrack)
                            },
                            onToggleSelection = { trackId ->
                                onTrackSelectionAction(
                                    TrackSelectionAction.Toggle(
                                        TrackSelectionPageKey.Artist(
                                            route.artist),
                                        trackId,
                                    ),
                                )
                            },
                            onStartSelection = { trackId ->
                                onTrackSelectionAction(
                                    TrackSelectionAction.Start(
                                        TrackSelectionPageKey.Artist(
                                            route.artist),
                                        trackId,
                                    ),
                                )
                            },
                            onVisibleTrackIdsChanged = { ids ->
                                onTrackSelectionAction(
                                    TrackSelectionAction.ReconcileVisible(
                                        TrackSelectionPageKey.Artist(
                                            route.artist),
                                        ids,
                                    ),
                                )
                            },
                            onScrollPositionChanged = { index, offset ->
                                onScrollPositionChanged(
                                    LibraryScrollPosition(index, offset))
                            },
                            bottomContentPadding = bottomContentPadding,
                            favoriteTrackIds = favoriteTrackIds,
                            onSetTrackFavorite = onSetTrackFavorite,
                            onEditTrackMetadata = onEditTrackMetadata,
                        )
                    }
                }

                LibraryRoute.NowPlaying -> {
                    // Now Playing is shown as an overlay, not a navigation
                    // route
                }

                LibraryRoute.PlaylistHub -> {
                    PlaylistHubScreen(
                        state = playlistState,
                        libraryTracks = libraryTracks,
                        onOpenSmartPlaylist = {
                            onOpenDetailRoute(
                                LibraryRoute.SmartPlaylistDetail(it))
                        },
                        onCreateSmartPlaylist = { name, rule, onOutcome ->
                            onPlaylistMutation(
                                { createSmartPlaylist(name, rule) }, onOutcome)
                        },
                        destination = playlistDestination,
                        appearanceSource = playlistAppearanceSource,
                        dismissalPublisher = playlistDismissalPublisher,
                        loadingLabel =
                            stringResource(Res.string.playlist_loading),
                        loadFailedLabel =
                            stringResource(Res.string.playlist_load_failed),
                        retryLabel = stringResource(Res.string.playlist_retry),
                        mutationFailedLabel =
                            stringResource(Res.string.playlist_mutation_failed),
                        onRetry = onRefreshPlaylists,
                        onOpenPlaylist = {
                            onOpenDetailRoute(LibraryRoute.PlaylistDetail(it))
                        },
                        onCreate = { name, onSuccess ->
                            onPlaylistMutation({ create(name) }, onSuccess)
                        },
                        bottomContentPadding = bottomContentPadding,
                        documentActions = documentActions,
                    )
                }

                is LibraryRoute.SmartPlaylistDetail -> {
                    val smart =
                        playlistState.confirmedSnapshot.smartPlaylist(
                            route.smartPlaylistId)
                    if (!playlistState.hasConfirmedSnapshot) {
                        PlaylistRoutePlaceholder(
                            playlistState, onRefreshPlaylists)
                    } else if (smart == null) {
                        val message =
                            stringResource(Res.string.playlist_changed)
                        LaunchedEffect(
                            route, playlistState.publicationRevision) {
                                onRecoverStalePlaylistDetail(message)
                            }
                    } else {
                        SmartPlaylistDetailScreen(
                            playlist = smart,
                            projection =
                                projectSmartPlaylist(
                                    smart,
                                    libraryTracks,
                                    favoriteTrackIds,
                                    playHistory,
                                    playlistState.confirmedSnapshot),
                            playableTracksById = playableTracksById,
                            libraryTracks = libraryTracks,
                            state = playlistState,
                            destination = playlistDestination,
                            appearanceSource = playlistAppearanceSource,
                            dismissalPublisher = playlistDismissalPublisher,
                            mutationFailedLabel =
                                stringResource(
                                    Res.string.playlist_mutation_failed),
                            onRetry = onRefreshPlaylists,
                            onUpdate = { name, rule, onOutcome ->
                                onPlaylistMutation(
                                    {
                                        updateSmartPlaylist(
                                            smart.id, name, rule)
                                    },
                                    onOutcome)
                            },
                            onDelete = { onOutcome ->
                                onPlaylistMutation(
                                    { deleteSmartPlaylist(smart.id) },
                                    onOutcome)
                            },
                            onDeleteConfirmed =
                                onDisplayedPlaylistDeleteConfirmed,
                            onPlayEntry = { request ->
                                selectDynamicOccurrenceForPlayback(
                                    playbackController,
                                    request.occurrences,
                                    request.selectedOccurrenceId)
                            },
                            bottomContentPadding = bottomContentPadding,
                        )
                    }
                }
                is LibraryRoute.PlaylistDetail -> {
                    when (val resolution =
                        sharedPlaylistDetailResolution(
                            route.playlistId, playlistState)) {
                        SharedPlaylistDetailResolution.AwaitConfirmation ->
                            PlaylistRoutePlaceholder(
                                state = playlistState,
                                onRetry = onRefreshPlaylists,
                            )

                        is SharedPlaylistDetailResolution.Show ->
                            PlaylistDetailRouteContent(
                                playlist = resolution.playlist,
                                entries =
                                    playlistState.confirmedSnapshot.entries(
                                        resolution.playlist.id),
                                playableTracksById = playableTracksById,
                                artworkLoader = artworkLoader,
                                state = playlistState,
                                destination = playlistDestination,
                                appearanceSource = playlistAppearanceSource,
                                dismissalPublisher = playlistDismissalPublisher,
                                mutationFailedLabel =
                                    stringResource(
                                        Res.string.playlist_mutation_failed),
                                onRetry = onRefreshPlaylists,
                                onRename = { name, onSuccess ->
                                    onPlaylistMutation(
                                        {
                                            rename(resolution.playlist.id, name)
                                        },
                                        onSuccess)
                                },
                                onDeleteMutation = { onOutcome ->
                                    onPlaylistMutation(
                                        { delete(resolution.playlist.id) },
                                        { outcome ->
                                            onOutcome(outcome)
                                        },
                                    )
                                },
                                onDisplayedPlaylistDeleteConfirmed =
                                    onDisplayedPlaylistDeleteConfirmed,
                                onOpenBrowser = {
                                    onPlaylistStateAction(
                                        PlaylistStateAction.OpenBrowser(
                                            PlaylistBrowserState(
                                                playlistId =
                                                    resolution.playlist.id),
                                        ),
                                    )
                                },
                                onPlayEntry = { request ->
                                    selectOccurrenceForPlayback(
                                        playbackController,
                                        request.occurrences,
                                        request.selectedOccurrenceId,
                                    )
                                },
                                onRemoveEntry = { entryId ->
                                    onPlaylistMutation({
                                        removeEntry(entryId)
                                    }) {}
                                },
                                onReorder = { entryIds ->
                                    onPlaylistMutation({
                                        reorder(
                                            resolution.playlist.id, entryIds)
                                    }) {}
                                },
                                bottomContentPadding = bottomContentPadding,
                                onScrollPositionChanged =
                                    onScrollPositionChanged,
                            )

                        is SharedPlaylistDetailResolution.ReturnToHub ->
                            PlaylistDetailRouteResolutionEffect(
                                route = route,
                                state = playlistState,
                                onRecoverStalePlaylistDetail =
                                    onRecoverStalePlaylistDetail,
                            )
                    }
                }

                LibraryRoute.Home -> homeContent(onOpenDetailRoute)

                LibraryRoute.Settings,
                is LibraryRoute.SettingsAbout,
                is LibraryRoute.OpenSourceLibraries,
                LibraryRoute.Search,
                is LibraryRoute.Onboarding,
                -> error("$route must be rendered through LibraryRouteScreen")

                LibraryRoute.ClearLibraryDialog -> {
                    LaunchedEffect(route) { onBack() }
                    Box(modifier = Modifier.fillMaxSize())
                }
            }
        }
}

/** The actual stale-route recovery seam used by [LibraryRouteContent]. */
@Composable
internal fun PlaylistDetailRouteResolutionEffect(
    route: LibraryRoute.PlaylistDetail,
    state: PlaylistState,
    onRecoverStalePlaylistDetail: (String) -> Unit,
) {
    val resolution = sharedPlaylistDetailResolution(route.playlistId, state)
    if (resolution is SharedPlaylistDetailResolution.ReturnToHub) {
        LaunchedEffect(route, state.publicationRevision) {
            onRecoverStalePlaylistDetail(resolution.message)
        }
    }
}

/**
 * Production seam for the displayed playlist-detail route. A confirmed deletion
 * is routed only through [onDisplayedPlaylistDeleteConfirmed]; stale-detail
 * recovery remains a separate route resolution path in [LibraryRouteContent].
 */
@Composable
internal fun PlaylistDetailRouteContent(
    playlist: PlaylistSummary,
    entries: List<PlaylistEntry>,
    playableTracksById: Map<String, PlayableTrack>,
    artworkLoader: suspend (String) -> ByteArray?,
    state: PlaylistState,
    destination: PlaylistFeatureDestination,
    appearanceSource: PlaylistFeatureAppearanceSource,
    dismissalPublisher: PlaylistFeatureDismissalPublisher,
    mutationFailedLabel: String,
    onRetry: () -> Unit,
    onRename: (String, (PlaylistStateAction) -> Unit) -> Unit,
    onDeleteMutation: ((PlaylistStateAction) -> Unit) -> Unit,
    onDisplayedPlaylistDeleteConfirmed: (PlaylistSnapshot) -> Unit,
    onOpenBrowser: () -> Unit,
    onPlayEntry: (SavedPlaylistPlaybackRequest) -> Unit,
    onRemoveEntry: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    bottomContentPadding: Dp = 0.dp,
    onScrollPositionChanged: (LibraryScrollPosition) -> Unit = {},
) {
    PlaylistDetailScreen(
        playlist = playlist,
        entries = entries,
        playableTracksById = playableTracksById,
        artworkLoader = artworkLoader,
        state = state,
        destination = destination,
        appearanceSource = appearanceSource,
        dismissalPublisher = dismissalPublisher,
        mutationFailedLabel = mutationFailedLabel,
        onRetry = onRetry,
        onRename = onRename,
        onDelete = onDeleteMutation,
        onDeleteConfirmed = onDisplayedPlaylistDeleteConfirmed,
        onOpenBrowser = onOpenBrowser,
        onPlayEntry = onPlayEntry,
        onRemoveEntry = onRemoveEntry,
        onReorder = onReorder,
        bottomContentPadding = bottomContentPadding,
        onScrollPositionChanged = { index, offset ->
            onScrollPositionChanged(LibraryScrollPosition(index, offset))
        },
    )
}

@Composable
private fun PlaylistRoutePlaceholder(
    state: PlaylistState,
    onRetry: () -> Unit,
) {
    val retryLabel = stringResource(Res.string.playlist_retry)
    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        when {
            state.isLoading ->
                Text(
                    text = stringResource(Res.string.playlist_loading),
                    color = HausColors.current.textSecondary,
                )

            state.readErrorMessage != null -> {
                Text(
                    text = stringResource(Res.string.playlist_load_failed),
                    color = HausColors.current.textSecondary,
                )
                Button(
                    onClick = onRetry,
                    modifier =
                        Modifier.fillMaxWidth()
                            .padding(top = 12.dp)
                            .height(48.dp)
                            .semantics { contentDescription = retryLabel },
                    cornerRadius = 16.dp,
                    colors =
                        ButtonDefaults.buttonColors(
                            color = HausColors.current.textPrimary,
                            contentColor = HausColors.current.background,
                        ),
                ) {
                    Text(retryLabel)
                }
            }
        }
        when (sharedPlaylistRouteNotice(state)) {
            SharedPlaylistRouteNotice.PlaylistChanged ->
                Text(
                    text = stringResource(Res.string.playlist_changed),
                    color = HausColors.current.textSecondary,
                    modifier = Modifier.padding(top = 12.dp),
                )

            SharedPlaylistRouteNotice.MutationFailed ->
                Text(
                    text = stringResource(Res.string.playlist_mutation_failed),
                    color = HausColors.current.textSecondary,
                    modifier = Modifier.padding(top = 12.dp),
                )

            null -> Unit
        }
    }
}

private enum class SharedPlaylistRouteNotice {
    PlaylistChanged,
    MutationFailed
}

private fun sharedPlaylistRouteNotice(
    state: PlaylistState
): SharedPlaylistRouteNotice? =
    when {
        state.recoverableMessage != null ->
            SharedPlaylistRouteNotice.PlaylistChanged
        state.mutationErrorMessage != null ->
            SharedPlaylistRouteNotice.MutationFailed
        else -> null
    }

private sealed interface SharedPlaylistDetailResolution {
    data object AwaitConfirmation : SharedPlaylistDetailResolution

    data class Show(val playlist: PlaylistSummary) :
        SharedPlaylistDetailResolution

    data class ReturnToHub(val message: String) : SharedPlaylistDetailResolution
}

private fun sharedPlaylistDetailResolution(
    playlistId: String,
    state: PlaylistState,
): SharedPlaylistDetailResolution {
    val playlist = state.confirmedSnapshot.playlist(playlistId)
    return when {
        playlist != null -> SharedPlaylistDetailResolution.Show(playlist)
        state.isLoading || !state.hasConfirmedSnapshot ->
            SharedPlaylistDetailResolution.AwaitConfirmation
        else -> SharedPlaylistDetailResolution.ReturnToHub("playlist_changed")
    }
}
