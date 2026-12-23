package com.eterocell.rhythhaus.library.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.PlaybackState
import com.eterocell.rhythhaus.SleepTimerState
import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.PlaylistRepository
import com.eterocell.rhythhaus.nowplaying.NowPlayingBar
import com.eterocell.rhythhaus.nowplaying.NowPlayingBarLabels
import com.eterocell.rhythhaus.nowplaying.NowPlayingPanel
import com.eterocell.rhythhaus.nowplaying.NowPlayingScreen
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.ui.LocalHausWindowOverlayPublisher
import com.eterocell.rhythhaus.ui.LocalHausWindowOverlayVisible
import com.eterocell.rhythhaus.ui.VerticalSheetGestureDirection
import com.eterocell.rhythhaus.ui.verticalSheetGesture
import org.jetbrains.compose.resources.stringResource
import rhythhaus.shared.generated.resources.Res
import rhythhaus.shared.generated.resources.album_art
import rhythhaus.shared.generated.resources.next_track
import rhythhaus.shared.generated.resources.pause
import rhythhaus.shared.generated.resources.play
import rhythhaus.shared.generated.resources.queue
import rhythhaus.shared.generated.resources.track_artist_album_format
import top.yukonga.miuix.kmp.basic.Surface

@Composable
internal fun LibraryShellBottomBar(
    content: LibraryBottomBarContent,
    presentation: LibraryBottomBarPresentation,
    selectedTrack: Track?,
    playbackState: PlaybackState,
    artworkLoader: suspend (String) -> ByteArray?,
    onCancelSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    canSkipNext: Boolean,
    onOpenQueue: () -> Unit,
    onExpand: () -> Unit,
    expandProgress: Animatable<Float, AnimationVector1D>,
    isExpanded: Boolean,
    screenHeightPx: Float = 0f,
    minimumHeight: Dp,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    when (content) {
        is LibraryBottomBarContent.Selection ->
            TrackSelectionBar(
                selectedCount = content.selectedCount,
                onCancel = onCancelSelection,
                onSelectAll = onSelectAll,
                onAddToPlaylist = onAddToPlaylist,
                interactive = presentation.isInteractive,
                modifier = modifier.testTag(SelectionShellPlacementTestTag),
            )

        LibraryBottomBarContent.NowPlaying -> {
            val currentTrack =
                checkNotNull(selectedTrack) {
                    "The now-playing dock requires the current library track"
                }
            NowPlayingBar(
                modifier =
                    modifier
                        .focusRequester(focusRequester)
                        .heightIn(min = minimumHeight),
                track = currentTrack,
                playbackState = playbackState,
                labels =
                    NowPlayingBarLabels(
                        play = stringResource(Res.string.play),
                        pause = stringResource(Res.string.pause),
                        albumArt = stringResource(Res.string.album_art),
                        currentTrackArtistAlbum =
                            stringResource(
                                Res.string.track_artist_album_format,
                                currentTrack.artist,
                                currentTrack.album,
                            ),
                        nextTrack = stringResource(Res.string.next_track),
                        queue = stringResource(Res.string.queue),
                    ),
                artworkLoader = artworkLoader,
                onPlayPause = onPlayPause,
                onSkipNext = onSkipNext,
                canSkipNext = canSkipNext,
                onOpenQueue = onOpenQueue,
                onExpand = onExpand,
                expandProgress = expandProgress,
                isExpanded = isExpanded,
                interactive = presentation.isInteractive,
                screenHeightPx = screenHeightPx,
            )
        }

        LibraryBottomBarContent.Hidden -> Unit
    }
}

@Composable
internal fun NowPlayingExpandOverlay(
    track: Track?,
    playbackState: PlaybackState,
    playbackController: PlaybackController,
    sleepTimerState: SleepTimerState,
    onArmSleepTimer: (minutes: Int, fadeEnabled: Boolean) -> Unit,
    onArmSleepTimerAfterCompletions: (count: Int, fadeEnabled: Boolean) -> Unit,
    onCancelSleepTimer: () -> Unit,
    currentLibraryTrack: LibraryTrack?,
    appState: LibraryAppState,
    playlistRepository: PlaylistRepository,
    onPlaylistMutation:
        (PlaylistRepository.() -> Unit, (PlaylistStateAction) -> Unit) -> Unit,
    playlistDestination: PlaylistFeatureDestination,
    playlistAppearanceSource: PlaylistFeatureAppearanceSource,
    artworkLoader: suspend (String) -> ByteArray?,
    isVisible: Boolean,
    expandProgress: Animatable<Float, AnimationVector1D>,
    screenHeightPx: Float,
    safeBounds: AppShellSafeBounds,
    onBack: () -> Unit,
    favoriteTrackIds: Set<String> = emptySet(),
    onSetTrackFavorite: (trackId: String, favorite: Boolean) -> Unit = { _, _ ->
    },
    modifier: Modifier = Modifier,
) {
    val gestureScope = rememberCoroutineScope()
    val panelPresentation = rememberNowPlayingPanelPresentation(appState)
    val queueDismissalPublisher =
        remember(appState, appState.activeDestinationId) {
            featureDismissalPublisher(
                appState.activeDestinationId,
                appState::registerBackSurface,
            )
        }
    if (expandProgress.value > 0.001f && track != null) {
        val fraction = expandProgress.value
        val playerFocusRequester = remember { FocusRequester() }
        val windowOverlayVisible = LocalHausWindowOverlayVisible.current
        val controlsDismissGestureModifier =
            Modifier.verticalSheetGesture(
                expandProgress = expandProgress,
                isActive =
                    isVisible &&
                        !windowOverlayVisible &&
                        panelPresentation.panel == NowPlayingPanel.Controls,
                scope = gestureScope,
                direction = VerticalSheetGestureDirection.Downward,
                onTerminal = nowPlayingSwipeCollapseAction(appState),
                referenceHeight = screenHeightPx.takeIf { it > 0f },
                preferDownwardDragOverScroll = true,
            )
        val playerInteractive = isVisible
        LaunchedEffect(isVisible) {
            if (isVisible && !windowOverlayVisible) {
                playerFocusRequester.requestFocus()
            }
        }
        Box(
            Modifier.fillMaxSize()
                .testTag("NowPlayingFocusTarget")
                .focusRequester(playerFocusRequester)
                .focusRestorer()
                .focusGroup()
                .focusProperties { canFocus = playerInteractive }
                .focusable(),
        ) {
            val cornerRadius =
                HausShapes.overlay * (1f - fraction).coerceAtLeast(0f)
            Surface(
                modifier =
                    Modifier.fillMaxWidth()
                        .fillMaxHeight(fraction)
                        .align(Alignment.BottomCenter),
                shape =
                    RoundedCornerShape(
                        topStart = cornerRadius,
                        topEnd = cornerRadius,
                        bottomStart = 0.dp,
                        bottomEnd = 0.dp,
                    ),
                color = HausColors.current.background,
            ) {
                DestinationInteractionBoundary(
                    interactive = playerInteractive,
                    clearFocusWhenInactive = !windowOverlayVisible,
                ) {
                    NowPlayingSafeFrame(safeBounds) {
                        NowPlayingScreen(
                            track = track,
                            playbackState = playbackState,
                            playbackController = playbackController,
                            currentLibraryTrack = currentLibraryTrack,
                            onBack = onBack,
                            sleepTimerState = sleepTimerState,
                            onArmSleepTimer = onArmSleepTimer,
                            onArmSleepTimerAfterCompletions =
                                onArmSleepTimerAfterCompletions,
                            onCancelSleepTimer = onCancelSleepTimer,
                            activePanel = panelPresentation.panel,
                            onPanelChange = panelPresentation.onPanelChange,
                            controlsDismissGestureModifier =
                                controlsDismissGestureModifier,
                            queueContent = {
                                com.eterocell.rhythhaus.nowplaying
                                    .PlaybackQueueContent(
                                        playbackState = playbackState,
                                        destination = playlistDestination,
                                        appearanceSource =
                                            playlistAppearanceSource,
                                        dismissalPublisher =
                                            queueDismissalPublisher,
                                        windowOverlayPublisher =
                                            LocalHausWindowOverlayPublisher
                                                .current,
                                        onClose = {
                                            panelPresentation.onPanelChange(
                                                NowPlayingPanel.Controls,
                                            )
                                        },
                                        onSaveQueueAsPlaylist = {
                                            name,
                                            trackIds,
                                            onOutcome ->
                                            onPlaylistMutation(
                                                {
                                                    playlistRepository
                                                        .createWithEntries(
                                                            name,
                                                            trackIds,
                                                        )
                                                },
                                                { action ->
                                                    onOutcome(
                                                        if (action
                                                            is
                                                            PlaylistStateAction.SnapshotConfirmed) {
                                                            com.eterocell
                                                                .rhythhaus
                                                                .nowplaying
                                                                .QueueSaveOutcome
                                                                .Confirmed
                                                        } else {
                                                            com.eterocell
                                                                .rhythhaus
                                                                .nowplaying
                                                                .QueueSaveOutcome
                                                                .Failed
                                                        },
                                                    )
                                                },
                                            )
                                        },
                                        onReorderUpcoming =
                                            playbackController::reorderUpcoming,
                                        onRemoveUpcoming =
                                            playbackController::removeUpcoming,
                                        onClearUpcoming =
                                            playbackController::clearUpcoming,
                                        artworkLoader = artworkLoader,
                                    )
                            },
                            favoriteTrackIds = favoriteTrackIds,
                            onSetTrackFavorite = onSetTrackFavorite,
                        )
                    }
                }
            }
        }
    }
}

internal fun nowPlayingSwipeCollapseAction(
    appState: LibraryAppState,
): () -> Unit = appState::hideNowPlaying

private const val NavigationAnimationMillis = 200
private const val NavigationSlideDistancePx = 90

@Composable
internal fun DestinationInteractionBoundary(
    interactive: Boolean,
    clearFocusWhenInactive: Boolean = true,
    content: @Composable () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    LaunchedEffect(interactive, clearFocusWhenInactive) {
        if (!interactive && clearFocusWhenInactive) {
            focusManager.clearFocus(force = true)
        }
    }
    Box(
        Modifier.fillMaxSize()
            .then(
                if (interactive) Modifier
                else
                    Modifier.focusProperties { canFocus = false }
                        .clearAndSetSemantics {},
            )
            .then(
                if (interactive) Modifier
                else
                    Modifier.pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                    .changes
                                    .forEach { it.consume() }
                            }
                        }
                    },
            ),
    ) {
        content()
    }
}

@Composable
internal fun ForegroundInteractionBoundary(
    interactive: Boolean,
    restoreFocusWhenInteractive: Boolean = true,
    content: @Composable () -> Unit,
) {
    val backgroundFocusRequester = remember { FocusRequester() }
    var wasInactive by remember { mutableStateOf(false) }
    LaunchedEffect(interactive, restoreFocusWhenInteractive) {
        if (wasInactive && interactive && restoreFocusWhenInteractive) {
            withFrameNanos {}
            backgroundFocusRequester.requestFocus()
        }
        wasInactive = !interactive
    }
    Box(
        Modifier.fillMaxSize()
            .focusRequester(backgroundFocusRequester)
            .focusRestorer()
            .focusGroup()
            .then(
                if (interactive) Modifier
                else
                    Modifier.focusProperties { canFocus = false }
                        .clearAndSetSemantics {},
            )
            .then(
                if (interactive) Modifier
                else
                    Modifier.pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                    .changes
                                    .forEach { it.consume() }
                            }
                        }
                    },
            ),
    ) {
        content()
    }
}

internal fun routeContentTransform(
    transition: LibraryNavigationTransition,
    reducedMotion: Boolean,
): ContentTransform =
    when (transition) {
        LibraryNavigationTransition.Push ->
            routeSlideContentTransform(
                forward = true,
                reducedMotion = reducedMotion,
            )

        LibraryNavigationTransition.Pop,
        LibraryNavigationTransition.Root,
        ->
            routeSlideContentTransform(
                forward = false,
                reducedMotion = reducedMotion,
            )

        LibraryNavigationTransition.Replace ->
            routeFadeContentTransform(reducedMotion)

        LibraryNavigationTransition.None ->
            routeFadeContentTransform(reducedMotion)
    }

private fun routeSlideContentTransform(
    forward: Boolean,
    reducedMotion: Boolean,
): ContentTransform {
    val direction = if (forward) 1 else -1
    val fadeAnimationSpec: FiniteAnimationSpec<Float> =
        if (reducedMotion) snap() else tween(NavigationAnimationMillis)
    val slideAnimationSpec: FiniteAnimationSpec<IntOffset> =
        if (reducedMotion) snap() else tween(NavigationAnimationMillis)
    return (fadeIn(animationSpec = fadeAnimationSpec) +
            slideInHorizontally(
                animationSpec = slideAnimationSpec,
                initialOffsetX = { NavigationSlideDistancePx * direction },
            ))
        .togetherWith(
            fadeOut(animationSpec = fadeAnimationSpec) +
                slideOutHorizontally(
                    animationSpec = slideAnimationSpec,
                    targetOffsetX = { -NavigationSlideDistancePx * direction },
                ),
        )
}

private fun routeFadeContentTransform(
    reducedMotion: Boolean
): ContentTransform {
    val animationSpec: FiniteAnimationSpec<Float> =
        if (reducedMotion) snap() else tween(NavigationAnimationMillis)
    return fadeIn(
            animationSpec = animationSpec,
        )
        .togetherWith(
            fadeOut(animationSpec = animationSpec),
        )
}
