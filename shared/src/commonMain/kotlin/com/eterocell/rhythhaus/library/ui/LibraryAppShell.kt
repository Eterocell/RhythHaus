package com.eterocell.rhythhaus.library.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.eterocell.rhythhaus.LibrarySnapshot
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.library.LibrarySource
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.PlatformFolderPickerLauncher
import com.eterocell.rhythhaus.library.PlaylistRepository
import com.eterocell.rhythhaus.library.ScanError
import com.eterocell.rhythhaus.library.ScanProgress
import com.eterocell.rhythhaus.library.ScanSession
import com.eterocell.rhythhaus.library.TrackArtwork
import com.eterocell.rhythhaus.library.TrackMetadataEditorData
import com.eterocell.rhythhaus.library.TrackMetadataOverride
import com.eterocell.rhythhaus.library.TrackPlayHistory
import com.eterocell.rhythhaus.library.selectLibraryTrackForPlayback
import com.eterocell.rhythhaus.mediastore.MediaStoreAudioPermissionState
import com.eterocell.rhythhaus.notificationpermission.MediaNotificationPermissionState
import com.eterocell.rhythhaus.nowplaying.NowPlayingPanel
import com.eterocell.rhythhaus.nowplaying.PlaybackArtworkTransition
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupSettingsLabels
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupSettingsSection
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupUiAction
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupUiState
import com.eterocell.rhythhaus.playlistbackup.PlaylistDocumentFormat
import com.eterocell.rhythhaus.settings.SettingsAppearanceState
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.theme.RhythHausThemeMode
import com.eterocell.rhythhaus.toPlayableTrack
import com.eterocell.rhythhaus.ui.HausButton
import com.eterocell.rhythhaus.ui.HausWindowOverlayHost
import com.eterocell.rhythhaus.ui.LocalHausDesktopDensity
import com.eterocell.rhythhaus.ui.LocalHausWindowOverlayVisible
import com.eterocell.rhythhaus.ui.recordRhythHausBackdrop
import com.eterocell.rhythhaus.ui.rememberHausReducedMotion
import com.eterocell.rhythhaus.ui.rememberRhythHausBackdrop
import com.eterocell.rhythhaus.ui.songArtistAlbumSubtitle
import com.eterocell.rhythhaus.ui.supportsHausDesktopPointer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import rhythhaus.shared.generated.resources.Res
import rhythhaus.shared.generated.resources.add_music_folder
import rhythhaus.shared.generated.resources.album_art
import rhythhaus.shared.generated.resources.album_artwork
import rhythhaus.shared.generated.resources.cancel
import rhythhaus.shared.generated.resources.clear_library
import rhythhaus.shared.generated.resources.close
import rhythhaus.shared.generated.resources.desktop_drop_active
import rhythhaus.shared.generated.resources.desktop_drop_choose_folder
import rhythhaus.shared.generated.resources.desktop_drop_hint
import rhythhaus.shared.generated.resources.desktop_drop_title
import rhythhaus.shared.generated.resources.folder_picker_unavailable
import rhythhaus.shared.generated.resources.library
import rhythhaus.shared.generated.resources.now_playing_badge
import rhythhaus.shared.generated.resources.playlists
import rhythhaus.shared.generated.resources.search
import rhythhaus.shared.generated.resources.select_track_format
import rhythhaus.shared.generated.resources.settings
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

internal const val NowPlayingShellPlacementTestTag = "NowPlayingShellPlacement"

private data class MetadataEditorSession(
    val token: Long,
    val destination: LibraryDestinationId,
    val data: TrackMetadataEditorData?,
    val draft: TrackMetadataDraft,
    val saving: Boolean = false,
    val failed: Boolean = false,
)

internal const val SelectionShellPlacementTestTag = "SelectionShellPlacement"

/**
 * Shared composition-local artwork loader resolving artwork for a track ID. App
 * provides it once from the repository; the bottom bar and Now Playing adapters
 * consume it while feature leaves receive their own loader callback.
 */
internal val LocalTrackArtworkLoader =
    staticCompositionLocalOf<suspend (String) -> TrackArtwork?> { { null } }

/** Shared-owned localized wording for the feature library composables. */
@Composable
internal fun librarySharedLabels(): LibrarySharedLabels =
    LibrarySharedLabels(
        addMusicFolder = stringResource(Res.string.add_music_folder),
        folderPickerUnavailable =
            stringResource(Res.string.folder_picker_unavailable),
        clearLibrary = stringResource(Res.string.clear_library),
        cancel = stringResource(Res.string.cancel),
        albumArt = stringResource(Res.string.album_art),
        albumArtwork = stringResource(Res.string.album_artwork),
        nowPlayingBadge = stringResource(Res.string.now_playing_badge),
        selectTrack = { title ->
            stringResource(Res.string.select_track_format, title)
        },
        trackArtistAlbum = { artist, album ->
            songArtistAlbumSubtitle(artist, album)
        },
    )

private fun LazyListState.toLibraryScrollPosition(): LibraryScrollPosition =
    LibraryScrollPosition(
        firstVisibleItemIndex = firstVisibleItemIndex,
        firstVisibleItemScrollOffset = firstVisibleItemScrollOffset,
    )

/**
 * Applies a home browse-mode change, clearing flat-list selection through the
 * route-change reducer exactly when leaving a flat home surface for a grouped
 * browse mode.
 */
internal fun dispatchHomeBrowseModeChange(
    currentMode: BrowseMode,
    nextMode: BrowseMode,
    onTrackSelectionAction: (TrackSelectionAction) -> Unit,
    onBrowseModeChange: (BrowseMode) -> Unit,
) {
    val currentModeIsFlat = currentMode.isFlatHomeBrowseMode()
    val nextModeIsFlat = nextMode.isFlatHomeBrowseMode()
    if (currentModeIsFlat && !nextModeIsFlat) {
        onTrackSelectionAction(TrackSelectionAction.RouteChanged(null))
    }
    onBrowseModeChange(nextMode)
}

/**
 * The shell-owned callbacks for one rendered playlist detail navigation entry.
 */
internal class PlaylistDetailRouteOrchestrator(
    private val appState: LibraryAppState,
    private val clearSelection: () -> Unit,
    private val onPlaylistStateAction: (PlaylistStateAction) -> Unit,
) {
    fun recoverStalePlaylistDetail(
        entry: LibraryNavigationEntry,
        message: String
    ) {
        if (appState.navigation.currentEntry != entry) return
        clearSelection()
        appState.recoverStalePlaylistDetail(message) { recoverableMessage ->
            onPlaylistStateAction(
                PlaylistStateAction.ShowRecoverableMessage(recoverableMessage),
            )
        }
    }

    fun completeDisplayedPlaylistDeletion(
        entry: LibraryNavigationEntry,
        confirmedSnapshot: PlaylistSnapshot,
    ) {
        (entry.route as? LibraryRoute.PlaylistDetail)?.let { route ->
            appState.completeDisplayedPlaylistDeletion(
                confirmedSnapshot,
                route.playlistId,
                entry,
            )
        }
        (entry.route as? LibraryRoute.SmartPlaylistDetail)?.let { route ->
            appState.completeDisplayedSmartPlaylistDeletion(
                confirmedSnapshot,
                route.smartPlaylistId,
                entry,
            )
        }
    }

    fun displayedPlaylistDeleteCompletion(
        entry: LibraryNavigationEntry,
    ): (PlaylistSnapshot) -> Unit = { confirmedSnapshot ->
        completeDisplayedPlaylistDeletion(entry, confirmedSnapshot)
    }
}

@Composable
@OptIn(ExperimentalComposeUiApi::class, ExperimentalAnimationApi::class)
fun LibraryHomeScreen(
    snapshot: LibrarySnapshot,
    libraryTracks: List<LibraryTrack>,
    playbackController: PlaybackController,
    playlistRepository: PlaylistRepository,
    playlistState: PlaylistState,
    playlistBackupState: PlaylistBackupUiState,
    backupDocumentAvailable: Boolean,
    onPlaylistStateAction: (PlaylistStateAction) -> Unit,
    onRefreshPlaylists: () -> Unit,
    onPlaylistMutation:
        (PlaylistRepository.() -> Unit, (PlaylistStateAction) -> Unit) -> Unit,
    onExportPlaylists: () -> Unit,
    onOpenPlaylistBackup: () -> Unit,
    onExportPlaylistFormat: (String, PlaylistDocumentFormat) -> Unit,
    onOpenPlaylistFormat: (PlaylistDocumentFormat) -> Unit,
    onConfirmPlaylistBackup: () -> Unit,
    onPlaylistBackupAction: (PlaylistBackupUiAction) -> Unit,
    sources: List<LibrarySource>,
    folderPickerLauncher: PlatformFolderPickerLauncher,
    sourcePickerActionVisible: Boolean,
    importMessage: String?,
    scanProgress: ScanProgress?,
    latestCompletedScanSession: ScanSession?,
    scanErrors: List<ScanError>,
    scanJob: Job?,
    coordinatorMutationsEnabled: Boolean,
    settingsAppearance: SettingsAppearanceState,
    onThemeModeSelected: (RhythHausThemeMode) -> Unit,
    onPaletteSelected: (HausPaletteId) -> Unit,
    onDynamicColorSelected: (Boolean) -> Unit,
    onRetryAppearanceSave: () -> Unit,
    replayGainState:
        com.eterocell.rhythhaus.preferences.ReplayGainPreferenceState,
    onReplayGainModeSelected: (com.eterocell.rhythhaus.ReplayGainMode) -> Unit,
    crossfadeState:
        com.eterocell.rhythhaus.preferences.CrossfadePreferenceState,
    onCrossfadeDurationSelected:
        (com.eterocell.rhythhaus.CrossfadeDuration) -> Unit,
    gaplessState: com.eterocell.rhythhaus.preferences.GaplessPreferenceState =
        com.eterocell.rhythhaus.preferences.GaplessPreferenceState(
            isBusy = false),
    onGaplessModeSelected:
        (com.eterocell.rhythhaus.GaplessPlaybackMode) -> Unit =
        {},
    automaticResumeState:
        com.eterocell.rhythhaus.preferences.AutomaticResumePreferenceState =
        com.eterocell.rhythhaus.preferences.AutomaticResumePreferenceState(
            isBusy = false),
    onAutomaticResumePolicySelected:
        (com.eterocell.rhythhaus.preferences.AutomaticResumePolicy) -> Unit =
        {},
    outputStatus: com.eterocell.rhythhaus.PlaybackOutputStatus =
        com.eterocell.rhythhaus.PlaybackOutputStatus.Unavailable,
    onClearLibrary: () -> Unit,
    onRescanSource: (LibrarySource) -> Unit,
    onRecoverSource: (LibrarySource) -> Unit = {
        folderPickerLauncher.launchForRecovery(it.id)
    },
    onRemoveSource: (LibrarySource) -> Unit,
    onRemoveMissingTracks: (LibrarySource, ScanSession) -> Unit,
    onCancelScan: () -> Unit,
    sourceIdByTrackId: Map<String, String>,
    modifiedAtByTrackId: Map<String, Long?>,
    mediaNotificationPermission: MediaNotificationPermissionState =
        MediaNotificationPermissionState.Unavailable,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    mediaStorePermission: MediaStoreAudioPermissionState =
        MediaStoreAudioPermissionState.Unavailable,
    onRequestMediaStoreAudio: () -> Unit = {},
    onOpenMediaStoreSettings: () -> Unit = {},
    onAddMediaStoreAudio: () -> Unit = {},
    initialOnboarding: OnboardingLaunchMode? = null,
    onboardingSaving: Boolean = false,
    onboardingCompletionError: String? = null,
    onCompleteOnboarding: () -> Unit = {},
    favoriteTrackIds: Set<String> = emptySet(),
    artworkTrackIds: Set<String> = emptySet(),
    playHistory: Map<String, TrackPlayHistory> = emptyMap(),
    createdAtByTrackId: Map<String, Long> = emptyMap(),
    onSetTrackFavorite: (trackId: String, favorite: Boolean) -> Unit = { _, _ ->
    },
    onLoadTrackMetadata: (suspend (String) -> TrackMetadataEditorData?)? = null,
    onSetTrackMetadataOverride:
        (suspend (String, TrackMetadataOverride) -> Boolean)? =
        null,
    desktopDropTarget: DesktopDropTargetPresentation =
        DesktopDropTargetPresentation.Disabled,
    onDesktopDropAvailabilityChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val playbackState by playbackController.state.collectAsState()
    val sleepTimerState by playbackController.sleepTimerState.collectAsState()
    val appState =
        rememberLibraryAppState(
            snapshot = snapshot,
            initialOnboarding = initialOnboarding,
        )
    val routeStateHolder = rememberSaveableStateHolder()
    val activeDestinationTokens =
        remember(appState.navigation.entries) {
            appState.navigation.entries
                .map { it.destinationId.instanceToken }
                .toSet()
        }
    var retainedDestinationTokens by remember {
        mutableStateOf(activeDestinationTokens)
    }
    LaunchedEffect(routeStateHolder, activeDestinationTokens) {
        (retainedDestinationTokens - activeDestinationTokens).forEach {
            routeStateHolder.removeState(it)
        }
        retainedDestinationTokens = activeDestinationTokens
    }
    val sourceOptions =
        remember(sources) {
            sources.map { source ->
                LibraryBrowseSourceOption(
                    id = source.id,
                    displayName = source.displayName,
                )
            }
        }
    val settingsDestinationToken =
        appState.navigation.entries
            .lastOrNull { it.route == LibraryRoute.Settings }
            ?.destinationId
            ?.instanceToken
    val settingsListState =
        rememberSaveable(
            settingsDestinationToken,
            saver = LazyListState.Saver,
        ) {
            LazyListState()
        }
    val searchDestinationToken =
        appState.navigation.entries
            .lastOrNull { it.route == LibraryRoute.Search }
            ?.destinationId
            ?.instanceToken
    var searchFirstVisibleItemIndex by
        rememberSaveable(searchDestinationToken) { mutableStateOf(0) }
    var searchFirstVisibleItemScrollOffset by
        rememberSaveable(searchDestinationToken) { mutableStateOf(0) }
    var settingsExclusiveModal by
        remember(settingsDestinationToken) { mutableStateOf(false) }
    var desktopDropSurfaceHeight by remember { mutableFloatStateOf(0f) }
    var settingsReportVisible by
        remember(settingsDestinationToken, scanProgress?.session?.id) {
            mutableStateOf(false)
        }
    val activePlaylistDestination =
        remember(appState.activeDestinationId) {
            PlaylistFeatureDestination(
                appState.activeDestinationId.instanceToken)
        }
    val activePlaylistAppearanceSource =
        rememberPlaylistFeatureAppearanceSource(activePlaylistDestination)
    LaunchedEffect(playbackState.currentTrack?.id) {
        appState.syncSelectedTrackWithPlayback(playbackState.currentTrack?.id)
    }
    val selectedTrack =
        playbackState.currentTrack?.id?.let { currentTrackId ->
            snapshot.tracks.firstOrNull { it.id == currentTrackId }
        }
    val reducedMotion = rememberHausReducedMotion()
    val expandProgress = remember { Animatable(0f) }
    val nowPlayingDockFocusRequester = remember { FocusRequester() }
    var playerWasOpened by remember { mutableStateOf(false) }
    var screenHeightPx by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(appState.showNowPlaying, reducedMotion) {
        val target = if (appState.showNowPlaying) 1f else 0f
        if (reducedMotion) expandProgress.snapTo(target)
        else expandProgress.animateTo(target, tween(200))
    }
    LaunchedEffect(appState.showNowPlaying) {
        if (appState.showNowPlaying) {
            playerWasOpened = true
        } else if (playerWasOpened) {
            snapshotFlow { expandProgress.value }.first { it <= 0.001f }
            withFrameNanos {}
            if (selectedTrack != null) {
                nowPlayingDockFocusRequester.requestFocus()
            }
            playerWasOpened = false
        }
    }
    val detailTracks =
        remember(snapshot.tracks) {
            snapshot.tracks.sortedWith(
                compareBy<Track> { it.discNumber ?: 0 }
                    .thenBy { it.trackNumber ?: 0 }
                    .thenBy { it.title.lowercase() },
            )
        }
    var trackSelectionState by remember {
        mutableStateOf(TrackSelectionState())
    }
    var homeVisibleTrackIds by remember {
        mutableStateOf(emptyList<String>())
    }
    var searchVisibleTrackIds by remember {
        mutableStateOf(emptyList<String>())
    }
    val bottomBarContent =
        libraryBottomBarContent(
            route = appState.navigation.current,
            selectionState = trackSelectionState,
            isNowPlayingVisible = appState.isNowPlayingBarVisible,
            hasSelectedTrack = selectedTrack != null,
            browseMode = appState.browseMode,
        )
    val density = LocalDensity.current
    val artworkLoader = LocalTrackArtworkLoader.current
    // One identity-stable adapter: feature artwork state reloads when this
    // lambda's identity changes, so it must change only with the provider.
    val artworkBytesLoader: suspend (String) -> ByteArray? =
        remember(artworkLoader) {
            { trackId: String -> artworkLoader(trackId)?.bytes }
        }
    fun dispatchTrackSelection(action: TrackSelectionAction) {
        if (action is TrackSelectionAction.ReconcileVisible) {
            when (action.pageKey) {
                TrackSelectionPageKey.HomeSongs ->
                    homeVisibleTrackIds = action.visibleTrackIds

                TrackSelectionPageKey.Search ->
                    searchVisibleTrackIds = action.visibleTrackIds

                else -> Unit
            }
        }
        trackSelectionState = reduceTrackSelection(trackSelectionState, action)
    }
    fun clearSelection() {
        dispatchTrackSelection(TrackSelectionAction.RouteChanged(null))
    }
    val editScope = rememberCoroutineScope()
    var metadataEditor by remember {
        mutableStateOf<MetadataEditorSession?>(null)
    }
    var metadataEditRequest by remember { mutableStateOf(0L) }
    LaunchedEffect(appState.activeDestinationId) {
        metadataEditRequest++
        metadataEditor = null
    }
    fun requestMetadataEdit(trackId: String) {
        val load = onLoadTrackMetadata ?: return
        if (onSetTrackMetadataOverride == null) return
        val destination = appState.activeDestinationId
        val request = ++metadataEditRequest
        editScope.launch {
            val data =
                try {
                    load(trackId)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Throwable) {
                    null
                }
            if (request == metadataEditRequest &&
                destination == appState.activeDestinationId) {
                metadataEditor =
                    MetadataEditorSession(
                        token = request,
                        destination = destination,
                        data = data,
                        draft =
                            data?.let(TrackMetadataDraft::from)
                                ?: TrackMetadataDraft(),
                        failed = data == null,
                    )
            }
        }
    }
    val editAction: ((String) -> Unit)? =
        if (onLoadTrackMetadata != null && onSetTrackMetadataOverride != null)
            ::requestMetadataEdit
        else null
    val playlistDetailRouteOrchestrator =
        PlaylistDetailRouteOrchestrator(
            appState = appState,
            clearSelection = ::clearSelection,
            onPlaylistStateAction = onPlaylistStateAction,
        )
    var nextSelectionAppearanceToken by remember { mutableStateOf(0L) }
    val selectionPort =
        trackSelectionState.pageKey
            ?.takeIf {
                trackSelectionState.selectedTrackIds.isNotEmpty() &&
                    it ==
                        trackSelectionPageKeyFor(
                            appState.navigation.current, appState.browseMode)
            }
            ?.let { pageKey ->
                val token =
                    remember(appState.activeDestinationId, pageKey) {
                        "selection-${++nextSelectionAppearanceToken}"
                    }
                LibraryBackSelectionPort(
                    destinationId = appState.activeDestinationId,
                    target =
                        LibraryBackTarget.PageSelection(
                            LibraryBackTargetId(
                                appState.activeDestinationId, token),
                            pageKey,
                        ),
                    cancel = {
                        dispatchTrackSelection(TrackSelectionAction.Cancel)
                    },
                )
            }
    fun pushRoute(route: LibraryRoute) {
        if (route == appState.navigation.current) return
        metadataEditor = null
        metadataEditRequest++
        clearSelection()
        appState.pushRoute(route)
    }
    fun pageTrackIds(pageKey: TrackSelectionPageKey): List<String> =
        when (pageKey) {
            TrackSelectionPageKey.HomeSongs -> homeVisibleTrackIds
            is TrackSelectionPageKey.Album ->
                detailTracks
                    .filter {
                        it.matchesAlbumRoute(pageKey.album, pageKey.albumArtist)
                    }
                    .map(Track::id)
            is TrackSelectionPageKey.Artist ->
                detailTracks
                    .filter { it.artist == pageKey.artist }
                    .map(Track::id)
            TrackSelectionPageKey.Search -> searchVisibleTrackIds
        }
    fun openSelectedTracksPicker() {
        val pageKey = trackSelectionState.pageKey ?: return
        val visibleTrackIds = pageTrackIds(pageKey)
        val orderedIds =
            orderedSelectedTrackIds(
                trackSelectionState, pageKey, visibleTrackIds)
        if (orderedIds.isNotEmpty())
            onPlaylistStateAction(
                PlaylistStateAction.OpenPicker(PlaylistPickerState(orderedIds)))
    }
    fun selectAllOnCurrentPage() {
        val pageKey = trackSelectionState.pageKey ?: return
        val trackIds = pageTrackIds(pageKey)
        if (trackIds.isNotEmpty()) {
            dispatchTrackSelection(
                TrackSelectionAction.SelectAll(pageKey, trackIds))
        }
    }
    SideEffect {
        appState.publishSelectionPort(selectionPort)
        appState.reconcileBackSession(selectionPort)
    }
    val activeEditor = metadataEditor
    val desktopModalFree =
        appState.navigation.current !is LibraryRoute.Onboarding &&
            !settingsExclusiveModal &&
            metadataEditor == null &&
            !appState.hasExclusiveFeatureSurface &&
            !appState.showNowPlaying
    val desktopDropBannerVisible =
        desktopDropTarget.isAvailable &&
            desktopModalFree &&
            snapshot.tracks.isEmpty()
    val desktopDropStatusVisible =
        desktopDropTarget.isAvailable &&
            desktopModalFree &&
            !desktopDropBannerVisible &&
            (desktopDropTarget.isActive || desktopDropTarget.feedback != null)
    val desktopDropSurfaceVisible =
        desktopDropBannerVisible || desktopDropStatusVisible
    // Only treat a surface as foreground when it actually renders: a stale
    // flag whose overlay draws nothing must not swallow input for the shell.
    val nowPlayingVisible = appState.showNowPlaying && selectedTrack != null
    val playlistBrowserVisible =
        playlistState.browser?.let { browser ->
            playlistState.confirmedSnapshot.playlist(browser.playlistId) != null
        } == true
    val foregroundLayerVisible =
        nowPlayingVisible ||
            settingsExclusiveModal ||
            metadataEditor != null ||
            appState.hasExclusiveFeatureSurface ||
            playlistState.picker != null ||
            playlistBrowserVisible
    val appShellInteractive =
        !foregroundLayerVisible && expandProgress.value <= 0.001f
    val latestDropAvailability =
        androidx.compose.runtime.rememberUpdatedState(
            onDesktopDropAvailabilityChanged)
    SideEffect {
        latestDropAvailability.value(
            desktopDropTarget.isAvailable && desktopModalFree)
    }
    DisposableEffect(Unit) { onDispose { latestDropAvailability.value(false) } }
    fun currentDetailIsEmpty(): Boolean {
        val route = appState.navigation.current
        return when (route) {
            is LibraryRoute.AlbumDetail ->
                snapshot.tracks.none {
                    it.matchesAlbumRoute(route.album, route.albumArtist)
                }
            is LibraryRoute.ArtistDetail ->
                snapshot.tracks.none { it.artist == route.artist }
            else -> false
        }
    }
    LaunchedEffect(
        metadataEditor, appState.navigation.current, snapshot.tracks) {
            if (metadataEditor == null && currentDetailIsEmpty()) {
                appState.popRoute()
            }
        }
    LaunchedEffect(activeEditor?.token, libraryTracks) {
        val editor = metadataEditor ?: return@LaunchedEffect
        val load = onLoadTrackMetadata ?: return@LaunchedEffect
        val trackId = editor.data?.scannedTrack?.id ?: return@LaunchedEffect
        val refreshed = load(trackId) ?: return@LaunchedEffect
        metadataEditor
            ?.takeIf { it.token == editor.token }
            ?.let { liveEditor ->
                metadataEditor = liveEditor.copy(data = refreshed)
            }
    }
    DisposableEffect(activeEditor?.token, appState.activeDestinationId) {
        val editor = activeEditor
        val dispose =
            if (editor != null &&
                editor.destination == appState.activeDestinationId) {
                val target =
                    LibraryBackTarget.FeatureModal(
                        LibraryBackTargetId(
                            editor.destination, "metadata-${editor.token}"),
                    )
                appState.registerBackSurface(
                    LibraryBackSurfacePort(editor.destination, target) {
                        requested ->
                        if (requested == target &&
                            metadataEditor?.token == editor.token) {
                            metadataEditor = null
                            LibraryBackFeatureRequestResult.Started
                        } else LibraryBackFeatureRequestResult.Rejected
                    },
                )
            } else ({})
        onDispose { dispose() }
    }
    val requestLibraryBack: () -> Unit = {
        performLibraryBack(
            appState,
            selectionPort,
            {},
        )
    }
    val navigationEventDispatcher =
        checkNotNull(LocalNavigationEventDispatcherOwner.current) {
                "LibraryHomeScreen requires a NavigationEventDispatcher owner"
            }
            .navigationEventDispatcher
    val navigationEventBackHandler =
        rememberLibraryNavigationEventBackHandler(
            dispatcher = navigationEventDispatcher,
            beginBack = { appState.beginBack(selectionPort) },
            enabled = appState.canBeginBack(selectionPort),
        )
    val predictiveBackProgress = navigationEventBackHandler.predictiveProgress
    val predictiveBackOffset = remember { Animatable(0f) }
    LaunchedEffect(predictiveBackProgress, reducedMotion) {
        if (reducedMotion) {
            predictiveBackOffset.snapTo(0f)
        } else if (predictiveBackProgress > 0f) {
            predictiveBackOffset.snapTo(40 * predictiveBackProgress.coerceAtMost(1f))
        } else {
            predictiveBackOffset.animateTo(0f, tween(150))
        }
    }

    val previousEntry = navigationEventBackHandler.routePreview()?.incomingEntry

    fun selectTrackFromTracks(tracks: List<Track>, track: Track) {
        selectLibraryTrackForPlayback(
            playbackController = playbackController,
            visibleQueue = tracks.map { it.toPlayableTrack() },
            selectedTrackId = track.id,
        )
    }

    fun expandNowPlaying(
        track: Track,
        initialPanel: NowPlayingPanel = NowPlayingPanel.Controls,
    ) {
        appState.setSelectedTrackId(track.id)
        appState.showNowPlaying(
            initialPanel = initialPanel,
            trackId = track.id,
            destinationId = appState.activeDestinationId,
        )
    }

    @Composable
    fun RouteScreen(
        route: LibraryRoute,
        bottomContentPadding: Dp,
        backupHostActive: Boolean,
        interactive: Boolean,
        safeContentPadding: PaddingValues = PaddingValues(),
    ) {
        LibraryRouteScreen(
            route = route,
            snapshot = snapshot,
            libraryTracks = libraryTracks,
            playbackController = playbackController,
            playbackState = playbackState,
            playlistRepository = playlistRepository,
            playlistState = playlistState,
            playlistBackupState = playlistBackupState,
            backupDocumentAvailable = backupDocumentAvailable,
            backupHostActive = backupHostActive,
            interactive = interactive,
            destinationId = appState.activeDestinationId,
            playlistAppearanceSource = activePlaylistAppearanceSource,
            registerBackSurface = appState::registerBackSurface,
            onPlaylistStateAction = onPlaylistStateAction,
            onRefreshPlaylists = onRefreshPlaylists,
            onPlaylistMutation = onPlaylistMutation,
            onExportPlaylists = onExportPlaylists,
            onOpenPlaylistBackup = onOpenPlaylistBackup,
            onExportPlaylistFormat = onExportPlaylistFormat,
            onOpenPlaylistFormat = onOpenPlaylistFormat,
            onConfirmPlaylistBackup = onConfirmPlaylistBackup,
            onPlaylistBackupAction = onPlaylistBackupAction,
            sources = sources,
            folderPickerLauncher = folderPickerLauncher,
            sourcePickerActionVisible = sourcePickerActionVisible,
            importMessage = importMessage,
            scanProgress = scanProgress,
            latestCompletedScanSession = latestCompletedScanSession,
            scanErrors = scanErrors,
            scanJob = scanJob,
            mutationsEnabled = coordinatorMutationsEnabled,
            settingsAppearance = settingsAppearance,
            onThemeModeSelected = onThemeModeSelected,
            onPaletteSelected = onPaletteSelected,
            onDynamicColorSelected = onDynamicColorSelected,
            onRetryAppearanceSave = onRetryAppearanceSave,
            replayGainState = replayGainState,
            onReplayGainModeSelected = onReplayGainModeSelected,
            crossfadeState = crossfadeState,
            onCrossfadeDurationSelected = onCrossfadeDurationSelected,
            gaplessState = gaplessState,
            onGaplessModeSelected = onGaplessModeSelected,
            automaticResumeState = automaticResumeState,
            onAutomaticResumePolicySelected = onAutomaticResumePolicySelected,
            outputStatus = outputStatus,
            onClearLibrary = onClearLibrary,
            onRescanSource = onRescanSource,
            onRecoverSource = onRecoverSource,
            onRemoveMissingTracks = onRemoveMissingTracks,
            onRemoveSource = onRemoveSource,
            onCancelScan = onCancelScan,
            mediaNotificationPermission = mediaNotificationPermission,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onOpenNotificationSettings = onOpenNotificationSettings,
            mediaStorePermission = mediaStorePermission,
            onRequestMediaStoreAudio = onRequestMediaStoreAudio,
            onOpenMediaStoreSettings = onOpenMediaStoreSettings,
            onAddMediaStoreAudio = onAddMediaStoreAudio,
            settingsListState = settingsListState,
            searchFirstVisibleItemIndex = searchFirstVisibleItemIndex,
            searchFirstVisibleItemScrollOffset =
                searchFirstVisibleItemScrollOffset,
            settingsReportVisible = settingsReportVisible,
            onSettingsReportVisibleChanged = {
                settingsReportVisible = it
            },
            onSettingsExclusiveModalChanged = { settingsExclusiveModal = it },
            onboardingSaving = onboardingSaving,
            onboardingCompletionError = onboardingCompletionError,
            onCompleteOnboarding = onCompleteOnboarding,
            onReplaceTop = appState::replaceTopRoute,
            onRejectInvalidOnboarding = appState::popRoute,
            onCloseOnboarding = appState::popRoute,
            pushRoute = ::pushRoute,
            onShowSettingsAbout = { title ->
                pushRoute(LibraryRoute.SettingsAbout(title))
            },
            onShowOpenSourceLibraries = { title ->
                pushRoute(LibraryRoute.OpenSourceLibraries(title))
            },
            onDismiss = requestLibraryBack,
            onScrollPositionChanged = { scrollPosition ->
                appState.updateNowPlayingBarVisibilityForScroll(scrollPosition)
                if (route == LibraryRoute.Search) {
                    searchFirstVisibleItemIndex =
                        scrollPosition.firstVisibleItemIndex
                    searchFirstVisibleItemScrollOffset =
                        scrollPosition.firstVisibleItemScrollOffset
                }
            },
            trackSelectionState = trackSelectionState,
            onTrackSelectionAction = ::dispatchTrackSelection,
            bottomContentPadding = bottomContentPadding,
            onEditTrackMetadata = editAction,
            searchFavoriteTrackIds = favoriteTrackIds,
            searchHistory = playHistory,
            onSetSearchTrackFavorite =
                onSetTrackFavorite.takeIf { coordinatorMutationsEnabled },
            safeContentPadding = safeContentPadding,
        )
    }

    @Composable
    fun RouteContent(
        entry: LibraryNavigationEntry,
        bottomContentPadding: Dp,
        onOpenDetailRoute: (LibraryRoute) -> Unit = ::pushRoute,
        safeContentPadding: PaddingValues = PaddingValues(),
    ) {
        val route = entry.route
        LibraryRouteContent(
            route = route,
            tracks = snapshot.tracks,
            snapshot = snapshot,
            libraryTracks = libraryTracks,
            playbackController = playbackController,
            playbackState = playbackState,
            playlistRepository = playlistRepository,
            playlistState = playlistState,
            onPlaylistStateAction = onPlaylistStateAction,
            onRefreshPlaylists = onRefreshPlaylists,
            onPlaylistMutation = onPlaylistMutation,
            onRecoverStalePlaylistDetail = { message ->
                playlistDetailRouteOrchestrator.recoverStalePlaylistDetail(
                    entry, message)
            },
            onDisplayedPlaylistDeleteConfirmed =
                playlistDetailRouteOrchestrator
                    .displayedPlaylistDeleteCompletion(entry),
            selectedTrackId = appState.selectedTrackId,
            isNowPlayingBarVisible = appState.isNowPlayingBarVisible,
            onBack = requestLibraryBack,
            destinationId =
                entry.destinationId.takeIf {
                    entry == appState.navigation.currentEntry
                },
            playlistAppearanceSource = activePlaylistAppearanceSource,
            registerBackSurface = appState::registerBackSurface,
            onOpenDetailRoute = onOpenDetailRoute,
            onTrackSelected = appState::setSelectedTrackId,
            onTrackClickFromTracks = ::selectTrackFromTracks,
            onExpandNowPlaying = ::expandNowPlaying,
            onScrollPositionChanged =
                appState::updateNowPlayingBarVisibilityForScroll,
            artworkLoader = artworkBytesLoader,
            trackSelectionState = trackSelectionState,
            onTrackSelectionAction = ::dispatchTrackSelection,
            bottomContentPadding = bottomContentPadding,
            favoriteTrackIds = favoriteTrackIds,
            playHistory = playHistory,
            onSetTrackFavorite = onSetTrackFavorite,
            onEditTrackMetadata = editAction,
            metadataEditorOpen = metadataEditor != null,
            safeContentPadding = safeContentPadding,
            documentActions = {
                if (route == LibraryRoute.PlaylistHub &&
                    playlistState.hasConfirmedSnapshot) {
                    PlaylistBackupSettingsSection(
                        state = playlistBackupState,
                        launcherAvailable =
                            backupDocumentAvailable &&
                                entry == appState.navigation.currentEntry,
                        labels =
                            PlaylistBackupSettingsLabels(
                                cancel = stringResource(Res.string.cancel),
                                close = stringResource(Res.string.close),
                            ),
                        onExport = onExportPlaylists,
                        onOpen = onOpenPlaylistBackup,
                        onAction = onPlaylistBackupAction,
                        staticPlaylists =
                            playlistState.confirmedSnapshot.playlists,
                        onExportPlaylistFormat = onExportPlaylistFormat,
                        onOpenPlaylistFormat = onOpenPlaylistFormat,
                    )
                }
            },
            homeContent = { onOpenDetailRoute ->
                LibraryHomeContent(
                    tracks = snapshot.tracks,
                    browseMode = appState.browseMode,
                    folderPickerLauncher = folderPickerLauncher,
                    sourcePickerActionVisible = sourcePickerActionVisible,
                    importMessage = importMessage,
                    scanProgress = scanProgress,
                    mutationsEnabled = coordinatorMutationsEnabled,
                    currentTrackId = playbackState.currentTrack?.id,
                    selectionModeActive =
                        trackSelectionState.pageKey ==
                            TrackSelectionPageKey.HomeSongs &&
                            trackSelectionState.selectedTrackIds.isNotEmpty(),
                    selectedTrackIds =
                        if (trackSelectionState.pageKey ==
                            TrackSelectionPageKey.HomeSongs)
                            trackSelectionState.selectedTrackIds
                        else emptySet(),
                    favoriteTrackIds = favoriteTrackIds,
                    artworkTrackIds = artworkTrackIds,
                    playHistory = playHistory,
                    createdAtByTrackId = createdAtByTrackId,
                    browseQuery = appState.browseQuery,
                    sourceOptions = sourceOptions,
                    sourceIdByTrackId = sourceIdByTrackId,
                    modifiedAtByTrackId = modifiedAtByTrackId,
                    onSetTrackFavorite = onSetTrackFavorite,
                    onEditTrackMetadata = editAction,
                    onBrowseSortChange = appState::setBrowseSort,
                    onBrowseSortDirectionChange =
                        appState::setBrowseSortDirection,
                    onBrowseFavoriteOnlyChange =
                        appState::setBrowseFavoriteOnly,
                    onBrowseArtworkOnlyChange = appState::setBrowseArtworkOnly,
                    onBrowseSourceIdChange = appState::setBrowseSourceId,
                    labels = librarySharedLabels(),
                    homeBackdrop = rememberRhythHausBackdrop(),
                    artworkLoader = artworkBytesLoader,
                    onBrowseModeChange = { next ->
                        dispatchHomeBrowseModeChange(
                            appState.browseMode,
                            next,
                            ::dispatchTrackSelection,
                            appState::setBrowseMode,
                        )
                    },
                    onClearLibrary = onClearLibrary,
                    onCancelScan = onCancelScan,
                    onOpenAlbum = { album ->
                        onOpenDetailRoute(
                            LibraryRoute.AlbumDetail(
                                album.album,
                                album.albumArtist,
                            ))
                    },
                    onOpenArtist = { artist ->
                        onOpenDetailRoute(LibraryRoute.ArtistDetail(artist))
                    },
                    onPlayTrack = { orderedTracks, selectedTrack ->
                        appState.setSelectedTrackId(selectedTrack.id)
                        selectTrackFromTracks(orderedTracks, selectedTrack)
                    },
                    onToggleSelection = { id ->
                        dispatchTrackSelection(
                            TrackSelectionAction.Toggle(
                                TrackSelectionPageKey.HomeSongs, id))
                    },
                    onSelectRange = { ids ->
                        dispatchTrackSelection(
                            TrackSelectionAction.SelectAll(TrackSelectionPageKey.HomeSongs, ids))
                    },
                    onStartSelection = { id ->
                        dispatchTrackSelection(
                            TrackSelectionAction.Start(
                                TrackSelectionPageKey.HomeSongs, id))
                    },
                    onVisibleTrackIdsChanged = { ids ->
                        dispatchTrackSelection(
                            TrackSelectionAction.ReconcileVisible(
                                TrackSelectionPageKey.HomeSongs, ids))
                    },
                    onScrollPositionChanged = { index, offset ->
                        appState.updateNowPlayingBarVisibilityForScroll(
                            LibraryScrollPosition(index, offset))
                    },
                    bottomContentPadding = bottomContentPadding,
                )
            },
        )
    }

    @Composable
    fun DestinationContent(
        entry: LibraryNavigationEntry,
        content: @Composable () -> Unit,
    ) {
        val token = entry.destinationId.instanceToken
        routeStateHolder.SaveableStateProvider(token, content)
    }

    @Composable
    fun RenderEntry(
        entry: LibraryNavigationEntry,
        bottomContentPadding: Dp,
        safeContentPadding: PaddingValues = PaddingValues(),
    ) {
        val interactive = entry == appState.navigation.currentEntry
        val routeInteractive =
            interactive &&
                appShellInteractive &&
                !LocalHausWindowOverlayVisible.current
        DestinationInteractionBoundary(interactive) {
            DestinationContent(entry) {
                when (entry.route) {
                    LibraryRoute.Settings,
                    LibraryRoute.Search,
                    is LibraryRoute.SettingsAbout,
                    is LibraryRoute.OpenSourceLibraries,
                    is LibraryRoute.Onboarding,
                    ->
                        RouteScreen(
                            entry.route,
                            bottomContentPadding,
                            backupHostActive = interactive,
                            interactive = routeInteractive,
                            safeContentPadding = safeContentPadding,
                        )

                    LibraryRoute.PlaylistHub -> {
                        RouteContent(
                            entry,
                            bottomContentPadding,
                            safeContentPadding = safeContentPadding,
                        )
                        RouteScreen(
                            entry.route,
                            bottomContentPadding,
                            backupHostActive = interactive,
                            interactive = routeInteractive,
                            safeContentPadding = safeContentPadding,
                        )
                    }

                    else ->
                        RouteContent(
                            entry,
                            bottomContentPadding,
                            safeContentPadding = safeContentPadding,
                        )
                }
            }
        }
    }

    @Composable
    fun ShellContent() {
        BoxWithConstraints(
            modifier =
                Modifier.fillMaxSize()
                    .background(HausColors.current.background)
                    .onSizeChanged { screenHeightPx = it.height.toFloat() },
        ) {
            val rootBackdrop = rememberRhythHausBackdrop()
            val currentRoute = appState.navigation.current
            val rawWindowWidthDp = maxWidth.value
            val rawWindowHeightDp = maxHeight.value
            val safeBounds =
                rememberAppShellWindowBounds(
                    widthDp = rawWindowWidthDp,
                    heightDp = rawWindowHeightDp,
                )
            val routeHeader =
                when (val route = currentRoute) {
                    LibraryRoute.Home ->
                        AppShellRouteHeader(
                            title = stringResource(Res.string.library),
                            onBack = null,
                            actions = emptyList(),
                        )
                    LibraryRoute.Search ->
                        AppShellRouteHeader(
                            title = stringResource(Res.string.search),
                            onBack = { requestLibraryBack() },
                            actions = emptyList(),
                        )
                    is LibraryRoute.AlbumDetail ->
                        AppShellRouteHeader(
                            title = route.album,
                            onBack = { requestLibraryBack() },
                            actions = emptyList(),
                        )
                    is LibraryRoute.ArtistDetail ->
                        AppShellRouteHeader(
                            title = route.artist,
                            onBack = { requestLibraryBack() },
                            actions = emptyList(),
                        )
                    LibraryRoute.PlaylistHub ->
                        AppShellRouteHeader(
                            title = stringResource(Res.string.playlists),
                            onBack = null,
                            actions = emptyList(),
                        )
                    is LibraryRoute.PlaylistDetail ->
                        AppShellRouteHeader(
                            title =
                                playlistState.confirmedSnapshot
                                    .playlist(route.playlistId)
                                    ?.name
                                    ?: stringResource(Res.string.playlists),
                            onBack = { requestLibraryBack() },
                            actions = emptyList(),
                        )
                    is LibraryRoute.SmartPlaylistDetail ->
                        AppShellRouteHeader(
                            title =
                                playlistState.confirmedSnapshot
                                    .smartPlaylist(route.smartPlaylistId)
                                    ?.name
                                    ?: stringResource(Res.string.playlists),
                            onBack = { requestLibraryBack() },
                            actions = emptyList(),
                        )
                    LibraryRoute.Settings ->
                        AppShellRouteHeader(
                            title = stringResource(Res.string.settings),
                            onBack = { requestLibraryBack() },
                            actions = emptyList(),
                        )
                    is LibraryRoute.SettingsAbout ->
                        AppShellRouteHeader(
                            title = route.title,
                            onBack = { requestLibraryBack() },
                            actions = emptyList(),
                        )
                    is LibraryRoute.OpenSourceLibraries ->
                        AppShellRouteHeader(
                            title = route.title,
                            onBack = { requestLibraryBack() },
                            actions = emptyList(),
                        )
                    else -> null
                }
            val safeContentPadding =
                remember(routeHeader == null, safeBounds.topInset) {
                    PaddingValues(
                        top =
                            if (routeHeader == null) safeBounds.topInset
                            else 0.dp,
                    )
                }
            var inspectQueue by remember { mutableStateOf(false) }
            val inspectorOpen = inspectQueue && selectedTrack != null && !appState.showNowPlaying &&
                currentRoute !is LibraryRoute.Onboarding
            val canInspect = supportsHausDesktopPointer && safeBounds.widthDp >= 1000f
            val beside = inspectorOpen && canInspect
            val inspectorWidth = if (beside) 336.dp else 0.dp
            val windowWidthDp = safeBounds.widthDp - inspectorWidth.value
            val queueFocus = remember { FocusRequester() }
            var restoreQueueFocus by remember { mutableStateOf(false) }
            fun closeInspector() {
                inspectQueue = false
                restoreQueueFocus = true
            }
            LaunchedEffect(restoreQueueFocus, appShellInteractive) {
                if (restoreQueueFocus && appShellInteractive) {
                    withFrameNanos {}
                    if (bottomBarContent == LibraryBottomBarContent.NowPlaying) {
                        if (windowWidthDp >= 400f) queueFocus.requestFocus()
                        else nowPlayingDockFocusRequester.requestFocus()
                    }
                    restoreQueueFocus = false
                }
            }
            LaunchedEffect(inspectorOpen) {
                if (!inspectorOpen) inspectQueue = false
            }
            val modalQueue = inspectorOpen && !beside
            DisposableEffect(modalQueue, appState.activeDestinationId) {
                val destination = appState.activeDestinationId
                val dispose = if (modalQueue) {
                    val target = LibraryBackTarget.FeatureModal(LibraryBackTargetId(destination, "queue-inspector"))
                    appState.registerBackSurface(LibraryBackSurfacePort(destination, target) { requested ->
                        if (requested == target) {
                            closeInspector()
                            LibraryBackFeatureRequestResult.Started
                        } else LibraryBackFeatureRequestResult.Rejected
                    })
                } else ({})
                onDispose { dispose() }
            }
            val windowHeightDp = safeBounds.heightDp
            val desktopDensity =
                appNavigationLayoutFor(windowWidthDp) !=
                    AppNavigationLayout.Bottom
            val hasSelectedDetail =
                currentRoute is LibraryRoute.AlbumDetail ||
                    currentRoute is LibraryRoute.ArtistDetail
            val adaptiveLayoutMode =
                libraryAdaptiveLayoutModeFor(
                    widthDp = windowWidthDp,
                    heightDp = windowHeightDp,
                    hasDetail = hasSelectedDetail,
                )
            val detailPaneWidths =
                remember(windowWidthDp) {
                    libraryDetailPaneWidthsFor(
                        libraryMainContentWidthDp(windowWidthDp))
                }
            fun openDetailRoute(route: LibraryRoute) {
                clearSelection()
                appState.openDetailRoute(
                    route = route,
                    adaptiveLayoutMode =
                        libraryAdaptiveLayoutModeFor(
                            widthDp = windowWidthDp,
                            heightDp = windowHeightDp,
                            hasDetail =
                                route is LibraryRoute.AlbumDetail ||
                                    route is LibraryRoute.ArtistDetail,
                        ),
                )
            }

            val overlayVisible = LocalHausWindowOverlayVisible.current
            val windowKeys = LocalDesktopWindowKeys.current
            val desktopShortcuts: ((androidx.compose.ui.input.key.KeyEvent) -> Boolean)? =
                if (supportsHausDesktopPointer &&
                    !modalQueue &&
                    appShellInteractive &&
                    !overlayVisible &&
                    trackSelectionState.selectedTrackIds.isEmpty() &&
                    currentRoute != LibraryRoute.Search &&
                    currentRoute !is LibraryRoute.Onboarding) {
                    handle@{ event ->
                        if (event.type != KeyEventType.KeyUp ||
                            event.isAltPressed ||
                            event.isCtrlPressed ||
                            event.isShiftPressed) {
                            return@handle false
                        }
                        when {
                            event.isMetaPressed && event.key == Key.F -> {
                                pushRoute(LibraryRoute.Search)
                                true
                            }
                            event.isMetaPressed &&
                                event.key == Key.Comma &&
                                currentRoute != LibraryRoute.Settings -> {
                                pushRoute(LibraryRoute.Settings)
                                true
                            }
                            !event.isMetaPressed &&
                                event.key == Key.Spacebar &&
                                playbackState.currentTrack != null &&
                                (currentRoute == LibraryRoute.Home ||
                                    currentRoute is LibraryRoute.AlbumDetail ||
                                    currentRoute is
                                        LibraryRoute.ArtistDetail) -> {
                                playbackController.togglePlayPause()
                                true
                            }
                            else -> false
                        }
                    }
                } else null
            if (windowKeys != null) {
                val latest by androidx.compose.runtime.rememberUpdatedState(desktopShortcuts)
                DisposableEffect(windowKeys) {
                    windowKeys.handler = { event -> latest?.invoke(event) ?: false }
                    onDispose { windowKeys.handler = null }
                }
            }
            Box(
                Modifier.fillMaxSize()
                    .then(if (windowKeys == null && desktopShortcuts != null) Modifier.onKeyEvent(desktopShortcuts) else Modifier)
                    .padding(
                        top =
                            if (desktopDropSurfaceVisible)
                                with(density) {
                                    desktopDropSurfaceHeight.toDp()
                                }
                            else 0.dp)) {
                    Box(Modifier.fillMaxSize().padding(end = inspectorWidth)) {
                    ForegroundInteractionBoundary(
                        interactive = appShellInteractive && !modalQueue,
                        restoreFocusWhenInteractive = !playerWasOpened,
                    ) {
                        AppShellLayout(
                            safeBounds = safeBounds.copy(widthDp = windowWidthDp),
                            routeHeader = routeHeader,
                            navigationVisible =
                                desktopModalFree &&
                                    currentRoute != LibraryRoute.NowPlaying &&
                                    !(appNavigationLayoutFor(windowWidthDp) ==
                                        AppNavigationLayout.Bottom &&
                                        currentRoute.isToolRoute()),
                            selectedDestination =
                                primaryDestinationFor(currentRoute),
                            activeBrowseMode =
                                appState.browseMode.takeIf {
                                    currentRoute == LibraryRoute.Home
                                },
                            onNavigate = { destination ->
                                when (destination) {
                                    LibraryPrimaryDestination.Library ->
                                        pushRoute(LibraryRoute.Home)
                                    LibraryPrimaryDestination.Search ->
                                        pushRoute(LibraryRoute.Search)
                                    LibraryPrimaryDestination.Playlists ->
                                        pushRoute(LibraryRoute.PlaylistHub)
                                }
                            },
                            onBrowseModeChange = { mode ->
                                if (appState.navigation.current !=
                                    LibraryRoute.Home) {
                                    clearSelection()
                                    appState.popToRoot()
                                }
                                dispatchHomeBrowseModeChange(
                                    appState.browseMode,
                                    mode,
                                    ::dispatchTrackSelection,
                                    appState::setBrowseMode,
                                )
                            },
                            onSettings = { pushRoute(LibraryRoute.Settings) },
                            showSettingsAction =
                                primaryDestinationFor(currentRoute) != null,
                            bottomBarContent = bottomBarContent,
                            content = {
                                val routeBottomContentPadding = 0.dp
                                when {
                                    currentRoute is LibraryRoute.Onboarding ->
                                        RenderEntry(
                                            appState.navigation.currentEntry,
                                            routeBottomContentPadding,
                                            safeContentPadding,
                                        )

                                    adaptiveLayoutMode ==
                                        LibraryAdaptiveLayoutMode
                                            .ListDetail -> {
                                        val homeEntry =
                                            appState.navigation.entries.first()
                                        Row(
                                            Modifier.fillMaxSize()
                                                .recordRhythHausBackdrop(
                                                    rootBackdrop)) {
                                                Box(
                                                    Modifier.fillMaxHeight()
                                                        .width(
                                                            detailPaneWidths
                                                                .browsingWidthDp
                                                                .dp)
                                                        .testTag(
                                                            AppShellHomePaneTestTag)) {
                                                        DestinationInteractionBoundary(
                                                            interactive = true,
                                                        ) {
                                                            DestinationContent(
                                                                homeEntry) {
                                                                    RouteContent(
                                                                        homeEntry,
                                                                        routeBottomContentPadding,
                                                                        ::
                                                                            openDetailRoute,
                                                                        safeContentPadding,
                                                                    )
                                                                }
                                                        }
                                                    }
                                                Spacer(
                                                    Modifier.fillMaxHeight()
                                                        .width(
                                                            detailPaneWidths
                                                                .gapWidthDp
                                                                .dp))
                                                Box(
                                                    Modifier.fillMaxHeight()
                                                        .width(
                                                            detailPaneWidths
                                                                .detailWidthDp
                                                                .dp)
                                                        .testTag(
                                                            AppShellDetailPaneTestTag)) {
                                                        RenderEntry(
                                                            appState.navigation
                                                                .currentEntry,
                                                            routeBottomContentPadding,
                                                            safeContentPadding,
                                                        )
                                                    }
                                            }
                                    }

                                    else -> {
                                        if (predictiveBackProgress > 0f &&
                                            previousEntry != null) {
                                            RenderEntry(
                                                previousEntry,
                                                routeBottomContentPadding,
                                                safeContentPadding,
                                            )
                                        }
                                        AnimatedContent(
                                            targetState =
                                                appState.navigation
                                                    .currentEntry,
                                            transitionSpec = {
                                                routeContentTransform(
                                                    appState
                                                        .lastNavigationTransition,
                                                    reducedMotion,
                                                )
                                            },
                                            label = "LibraryRouteTransition",
                                            modifier =
                                                Modifier.fillMaxSize()
                                                    .recordRhythHausBackdrop(
                                                        rootBackdrop)
                                                    .offset(
                                                        x =
                                                            predictiveBackOffset
                                                                .value
                                                                .dp),
                                        ) { currentEntry ->
                                            RenderEntry(
                                                currentEntry,
                                                routeBottomContentPadding,
                                                safeContentPadding,
                                            )
                                        }
                                    }
                                }
                            },
                            bottomBar = { presentation, minimumHeight ->
                                LibraryShellBottomBar(
                                    content = bottomBarContent,
                                    presentation = presentation,
                                    selectedTrack = selectedTrack,
                                    playbackState = playbackState,
                                    artworkLoader = artworkBytesLoader,
                                    onCancelSelection = {
                                        dispatchTrackSelection(
                                            TrackSelectionAction.Cancel)
                                    },
                                    onSelectAll = ::selectAllOnCurrentPage,
                                    onAddToPlaylist =
                                        ::openSelectedTracksPicker,
                                    onPlayPause =
                                        playbackController::togglePlayPause,
                                    onSkipNext = playbackController::skipToNext,
                                    canSkipNext =
                                        bottomBarContent == LibraryBottomBarContent.NowPlaying &&
                                            remember(
                                                playbackController,
                                                playbackState.queue,
                                                playbackState.currentOccurrenceId,
                                                playbackState.repeatMode,
                                                playbackState.shuffleMode,
                                            ) { playbackController.canSkipToNext(playbackState) },
                                    queueFocusRequester = queueFocus,
                                    onOpenQueue = {
                                        if (inspectorOpen) closeInspector()
                                        else if (canInspect) {
                                            inspectQueue = true
                                        } else selectedTrack?.let {
                                            expandNowPlaying(
                                                it, NowPlayingPanel.Queue)
                                        }
                                    },
                                    onExpand = {
                                        selectedTrack?.let {
                                            expandNowPlaying(it)
                                        }
                                    },
                                    expandProgress = expandProgress,
                                    isExpanded = appState.showNowPlaying,
                                    screenHeightPx = screenHeightPx,
                                    minimumHeight = minimumHeight,
                                    focusRequester =
                                        nowPlayingDockFocusRequester,
                                    modifier = Modifier,
                                )
                            },
                        )
                    }
                    }
                    if (inspectorOpen) {
                        Box(Modifier.align(Alignment.CenterEnd)
                            .then(if (beside) Modifier.width(inspectorWidth).fillMaxHeight() else Modifier.fillMaxSize())
                            .background(HausColors.current.background)
                            .padding(top = safeBounds.topInset, end = safeBounds.rightInset,
                                bottom = maxOf(safeBounds.bottomInset, safeBounds.imeBottomInset))
                            .testTag("DesktopQueueInspector")) {
                            CompositionLocalProvider(LocalHausDesktopDensity provides beside) {
                                ShellQueue(playbackState, playbackController, appState,
                                    playlistRepository, onPlaylistMutation, activePlaylistDestination,
                                    activePlaylistAppearanceSource, artworkBytesLoader, ::closeInspector)
                            }
                        }
                    }
                }
            if (desktopDropSurfaceVisible) {
                val title = stringResource(Res.string.desktop_drop_title)
                val hint =
                    stringResource(
                        if (desktopDropTarget.isActive)
                            Res.string.desktop_drop_active
                        else Res.string.desktop_drop_hint)
                val choose =
                    stringResource(Res.string.desktop_drop_choose_folder)
                val feedback = desktopDropTarget.feedback
                val dropShape = RoundedCornerShape(HausShapes.group)
                val statusDescription =
                    feedback?.let {
                        if (desktopDropTarget.isActive) "$hint $it" else it
                    } ?: hint.takeIf { desktopDropTarget.isActive }
                Surface(
                    modifier =
                        Modifier.align(Alignment.TopCenter)
                            .onSizeChanged {
                                desktopDropSurfaceHeight = it.height.toFloat()
                            }
                            .padding(8.dp)
                            .border(
                                1.dp,
                                if (desktopDropTarget.isActive)
                                    HausColors.current.primaryAction
                                else HausColors.current.divider,
                                dropShape),
                    shape = dropShape,
                    color = HausColors.current.raisedSurface,
                ) {
                    Column(
                        modifier =
                            Modifier.padding(12.dp).semantics {
                                if (desktopDropBannerVisible) {
                                    contentDescription = "$title $hint"
                                    stateDescription = hint
                                } else {
                                    // An inactive, feedback-free target has
                                    // no status to announce; degrading to
                                    // "no label" beats crashing on an
                                    // invariant the UI cannot enforce.
                                    statusDescription?.let { status ->
                                        contentDescription = status
                                        stateDescription = status
                                    }
                                }
                            }) {
                            if (desktopDropBannerVisible) {
                                Text(
                                    title,
                                    color = HausColors.current.textPrimary,
                                    style = HausTypography.title)
                                Text(
                                    hint,
                                    color = HausColors.current.textSecondary,
                                    style = HausTypography.secondary)
                            }
                            if (!desktopDropBannerVisible &&
                                desktopDropTarget.isActive) {
                                Text(
                                    hint,
                                    modifier =
                                        Modifier.semantics {
                                            liveRegion = LiveRegionMode.Polite
                                        })
                            }
                            feedback?.let { message ->
                                Text(
                                    message,
                                    Modifier.semantics {
                                        liveRegion = LiveRegionMode.Polite
                                    })
                            }
                            if (desktopDropBannerVisible) {
                                HausButton(
                                    onClick = folderPickerLauncher::launch,
                                    enabled =
                                        coordinatorMutationsEnabled &&
                                            folderPickerLauncher.isAvailable,
                                    modifier =
                                        Modifier.semantics {
                                            contentDescription = choose
                                        },
                                ) {
                                    Text(choose)
                                }
                            }
                        }
                }
            }

            // Now Playing expand overlay (outside AnimatedContent)
            CompositionLocalProvider(
                LocalHausDesktopDensity provides desktopDensity,
            ) {
                NowPlayingExpandOverlay(
                    track = selectedTrack,
                    playbackState = playbackState,
                    playbackController = playbackController,
                    sleepTimerState = sleepTimerState,
                    onArmSleepTimer = playbackController::armSleepTimer,
                    onArmSleepTimerAfterCompletions =
                        playbackController::armSleepTimerAfterCompletions,
                    onCancelSleepTimer = playbackController::cancelSleepTimer,
                    currentLibraryTrack =
                        libraryTracks.firstOrNull {
                            it.id == selectedTrack?.id
                        },
                    appState = appState,
                    playlistRepository = playlistRepository,
                    onPlaylistMutation = onPlaylistMutation,
                    playlistDestination = activePlaylistDestination,
                    playlistAppearanceSource = activePlaylistAppearanceSource,
                    artworkLoader = artworkBytesLoader,
                    isVisible = appState.showNowPlaying,
                    expandProgress = expandProgress,
                    screenHeightPx = screenHeightPx,
                    safeBounds = safeBounds,
                    onBack = requestLibraryBack,
                    favoriteTrackIds = favoriteTrackIds,
                    onSetTrackFavorite = onSetTrackFavorite,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            playlistState.picker?.let { picker ->
                AddToPlaylistPickerOverlay(
                    playlists = playlistState.confirmedSnapshot.playlists,
                    state = picker,
                    destination = activePlaylistDestination,
                    appearanceSource = activePlaylistAppearanceSource,
                    dismissalPublisher =
                        featureDismissalPublisher(
                            appState.activeDestinationId,
                            appState::registerBackSurface),
                    onStateChange = { updated ->
                        onPlaylistStateAction(
                            PlaylistStateAction.OpenPicker(
                                PlaylistPickerState(
                                    trackIds = updated.trackIds,
                                    selectedPlaylistId =
                                        updated.selectedPlaylistId,
                                    enteredName = updated.enteredName,
                                ),
                            ),
                        )
                    },
                    onDismiss = {
                        onPlaylistStateAction(PlaylistStateAction.ClosePicker)
                    },
                    onConfirmed = {
                        onPlaylistStateAction(PlaylistStateAction.ClosePicker)
                        dispatchTrackSelection(TrackSelectionAction.Cancel)
                    },
                    onAppend = { playlistId, trackIds, onOutcome ->
                        onPlaylistMutation(
                            { append(playlistId, trackIds) },
                            onOutcome,
                        )
                    },
                    onInlineCreate = { name, trackIds, onOutcome ->
                        onPlaylistMutation(
                            {
                                createWithEntries(name, trackIds)
                            },
                            onOutcome,
                        )
                    },
                )
            }

            playlistState.browser?.let { browser ->
                val playlist =
                    playlistState.confirmedSnapshot.playlist(browser.playlistId)
                if (playlist != null) {
                    PlaylistTrackBrowserOverlay(
                        playlistName = playlist.name,
                        libraryTracks = libraryTracks,
                        state = browser,
                        destination = activePlaylistDestination,
                        appearanceSource = activePlaylistAppearanceSource,
                        dismissalPublisher =
                            featureDismissalPublisher(
                                appState.activeDestinationId,
                                appState::registerBackSurface),
                        onStateChange = { updated ->
                            onPlaylistStateAction(
                                PlaylistStateAction.OpenBrowser(
                                    PlaylistBrowserState(
                                        playlistId = updated.playlistId,
                                        query = updated.query,
                                        visibleTrackIds =
                                            updated.visibleTrackIds,
                                        selectedTrackIds =
                                            updated.selectedTrackIds,
                                    ),
                                ),
                            )
                        },
                        onDismiss = {
                            onPlaylistStateAction(
                                PlaylistStateAction.CloseBrowser)
                        },
                        onConfirmed = {
                            onPlaylistStateAction(
                                PlaylistStateAction.CloseBrowser)
                        },
                        onConfirm = { playlistId, trackIds, onOutcome ->
                            onPlaylistMutation(
                                { append(playlistId, trackIds) },
                                onOutcome,
                            )
                        },
                    )
                }
            }
            metadataEditor?.let { session ->
                TrackMetadataEditDialog(
                    data = session.data,
                    draft = session.draft,
                    saving = session.saving,
                    failed = session.failed,
                    onDraft = { next ->
                        if (metadataEditor?.token == session.token &&
                            !session.saving) {
                            metadataEditor =
                                session.copy(draft = next, failed = false)
                        }
                    },
                    onDismiss = {
                        if (metadataEditor?.token == session.token) {
                            metadataEditRequest++
                            metadataEditor = null
                        }
                    },
                    onSave = { correction ->
                        val save = onSetTrackMetadataOverride
                        val trackId = session.data?.scannedTrack?.id
                        if (save != null &&
                            trackId != null &&
                            metadataEditor?.token == session.token &&
                            !session.saving) {
                            metadataEditor =
                                session.copy(saving = true, failed = false)
                            editScope.launch {
                                val succeeded =
                                    try {
                                        save(trackId, correction)
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Throwable) {
                                        false
                                    }
                                if (metadataEditor?.token == session.token) {
                                    metadataEditor =
                                        if (succeeded) null
                                        else
                                            session.copy(
                                                saving = false, failed = true)
                                }
                            }
                        }
                    },
                )
            }
        }
    }

    HausWindowOverlayHost(modifier = modifier.fillMaxSize()) {
        PlaybackArtworkTransition(appState.showNowPlaying, reducedMotion) { ShellContent() }
    }
}
