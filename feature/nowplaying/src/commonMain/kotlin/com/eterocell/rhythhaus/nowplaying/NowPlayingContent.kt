package com.eterocell.rhythhaus.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Filter1
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.PlaybackState
import com.eterocell.rhythhaus.PlaybackStatus
import com.eterocell.rhythhaus.RepeatMode
import com.eterocell.rhythhaus.ShuffleMode
import com.eterocell.rhythhaus.SleepTimerState
import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.nowplaying.ui.MusicProgressScrubber
import com.eterocell.rhythhaus.parseLyrics
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausSpacing
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.ui.ArtworkImage
import com.eterocell.rhythhaus.ui.ArtworkImageRole
import com.eterocell.rhythhaus.ui.HausIconButton
import com.eterocell.rhythhaus.ui.hausClickable
import com.eterocell.rhythhaus.ui.leftEdgeSwipeBack
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.nowplaying.generated.resources.Res
import rhythhaus.feature.nowplaying.generated.resources.close_player
import rhythhaus.feature.nowplaying.generated.resources.favorite_action
import rhythhaus.feature.nowplaying.generated.resources.favorite_selected
import rhythhaus.feature.nowplaying.generated.resources.favorite_unselected
import rhythhaus.feature.nowplaying.generated.resources.lyrics_action
import rhythhaus.feature.nowplaying.generated.resources.next_track
import rhythhaus.feature.nowplaying.generated.resources.panel_queue_action
import rhythhaus.feature.nowplaying.generated.resources.panel_timer_action
import rhythhaus.feature.nowplaying.generated.resources.previous_track
import rhythhaus.feature.nowplaying.generated.resources.recovery_remove_from_queue
import rhythhaus.feature.nowplaying.generated.resources.recovery_retry
import rhythhaus.feature.nowplaying.generated.resources.recovery_skip
import rhythhaus.feature.nowplaying.generated.resources.shuffle_off
import rhythhaus.feature.nowplaying.generated.resources.shuffle_on
import rhythhaus.feature.nowplaying.generated.resources.sleep_timer_fade_off
import rhythhaus.feature.nowplaying.generated.resources.sleep_timer_fade_on
import rhythhaus.feature.nowplaying.generated.resources.sleep_timer_title
import rhythhaus.feature.nowplaying.generated.resources.track_number_format
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

internal const val NowPlayingPreviousTestTag = "NowPlayingPrevious"
internal const val NowPlayingPlayPauseTestTag = "NowPlayingPlayPause"
internal const val NowPlayingNextTestTag = "NowPlayingNext"
internal const val NowPlayingShuffleTestTag = "NowPlayingShuffle"
internal const val NowPlayingRepeatTestTag = "NowPlayingRepeat"
internal const val NowPlayingContentRootTestTag = "NowPlayingContentRoot"
internal const val NowPlayingArtworkPaneTestTag = "NowPlayingArtworkPane"
internal const val NowPlayingCompactLayoutTestTag = "NowPlayingCompactLayout"
internal const val NowPlayingSplitLayoutTestTag = "NowPlayingSplitLayout"
internal const val NowPlayingTrackNumberTestTag = "NowPlayingTrackNumber"
internal const val NowPlayingStatusTestTag = "NowPlayingStatus"
internal const val NowPlayingProgressTestTag = "NowPlayingProgress"
internal const val NowPlayingTitleTestTag = "NowPlayingTitle"
internal const val NowPlayingSubtitleTestTag = "NowPlayingSubtitle"
internal const val NowPlayingRetryFailureTestTag = "NowPlayingRetryFailure"
internal const val NowPlayingSkipFailureTestTag = "NowPlayingSkipFailure"
internal const val NowPlayingRemoveFailureTestTag = "NowPlayingRemoveFailure"
internal const val NowPlayingFavoriteTestTag = "NowPlayingFavorite"
internal const val NowPlayingLyricsButtonTestTag = "NowPlayingLyricsButton"
internal const val NowPlayingLyricsDialogTestTag = "NowPlayingLyricsDialog"
internal const val NowPlayingLyricsCloseTestTag = "NowPlayingLyricsClose"
internal const val NowPlayingLyricsListTestTag = "NowPlayingLyricsList"
internal const val NowPlayingLyricLineTestTag = "NowPlayingLyricLine"
internal const val NowPlayingTimerButtonTestTag = "NowPlayingTimerButton"
internal const val NowPlayingQueueButtonTestTag = "NowPlayingQueueButton"
internal const val NowPlayingPanelBackTestTag = "NowPlayingPanelBack"
internal const val NowPlayingTimerPanelTestTag = "NowPlayingTimerPanel"
internal const val NowPlayingQueuePanelTestTag = "NowPlayingQueuePanel"

/** Immutable shared-resolved labels used by [NowPlayingContent]. */
public data class NowPlayingScreenLabels(
    /** Localized play action. */
    public val play: String,
    /** Localized pause action. */
    public val pause: String,
    /** Localized artwork description. */
    public val albumArtwork: String,
    /** Localized current track subtitle. */
    public val currentTrackArtistAlbum: String,
)

private data class NowPlayingUiState(
    val durationMillis: Long,
    val positionMillis: Long,
    val statusText: String,
    val isPlaying: Boolean,
    val shuffleEnabled: Boolean,
    val repeatContentDescription: String,
    val shuffleContentDescription: String,
)

/**
 * Whether the error-only recovery section is active: the controller reports an
 * error with a structured cause for the current queue occurrence.
 */
private val PlaybackState.errorRecoveryVisible: Boolean
    get() =
        status == PlaybackStatus.Error &&
            error != null &&
            currentOccurrence != null

/**
 * Renders expanded Now Playing and sends the generic left-edge callback to
 * [onBack]. Shared may provide [controlsDismissGestureModifier], which is
 * applied only to the non-interactive artwork and leading spacer in Controls.
 *
 * @param controlsDismissGestureModifier Shared-owned dismissal gesture for the
 *   non-interactive Controls surface; defaults to no gesture.
 */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
public fun NowPlayingContent(
    track: Track,
    playbackState: PlaybackState,
    playbackController: PlaybackController,
    labels: NowPlayingScreenLabels,
    artworkLoader: suspend (String) -> ByteArray?,
    onBack: () -> Unit,
    sleepTimerState: SleepTimerState,
    onArmSleepTimer: (minutes: Int, fadeEnabled: Boolean) -> Unit,
    onArmSleepTimerAfterCompletions: (count: Int, fadeEnabled: Boolean) -> Unit,
    onCancelSleepTimer: () -> Unit,
    activePanel: NowPlayingPanel,
    onPanelChange: (NowPlayingPanel) -> Unit,
    queueContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    controlsDismissGestureModifier: Modifier = Modifier,
    favoriteTrackIds: Set<String> = emptySet(),
    onSetTrackFavorite: (String, Boolean) -> Unit = { _, _ -> },
    isCurrentTrackAvailableInLibrary: Boolean = false,
): Unit {
    val guardedOnSetTrackFavorite: (String, Boolean) -> Unit = { id, value ->
        if (playbackController.state.value.currentTrack?.id == id) {
            onSetTrackFavorite(id, value)
        }
    }
    val brush =
        Brush.linearGradient(
            listOf(Color(track.accent.start), Color(track.accent.end)))
    val durationMillis =
        (playbackState.durationMillis ?: track.durationSeconds * 1_000L)
            .coerceAtLeast(0L)
    val uiState =
        NowPlayingUiState(
            durationMillis = durationMillis,
            positionMillis =
                playbackState.positionMillis.coerceIn(0L, durationMillis),
            statusText =
                playbackState.error?.message
                    ?: statusLabel(playbackState.status),
            isPlaying = playbackState.isPlaying,
            shuffleEnabled = playbackState.shuffleMode == ShuffleMode.On,
            repeatContentDescription = repeatLabel(playbackState.repeatMode),
            shuffleContentDescription =
                if (playbackState.shuffleMode == ShuffleMode.On)
                    stringResource(Res.string.shuffle_on)
                else stringResource(Res.string.shuffle_off),
        )
    val lyrics =
        remember(track.lyrics) {
            track.lyrics?.let(::parseLyrics).orEmpty()
        }
    val lyricsText = track.lyrics
    LaunchedEffect(track.id, activePanel, lyricsText) {
        if (activePanel == NowPlayingPanel.Lyrics &&
            lyricsText.isNullOrBlank()) {
            onPanelChange(NowPlayingPanel.Controls)
        }
    }
    val visiblePanel =
        if (activePanel == NowPlayingPanel.Lyrics &&
            lyricsText.isNullOrBlank()) {
            NowPlayingPanel.Controls
        } else {
            activePanel
        }
    Surface(
        modifier =
            modifier
                .fillMaxSize()
                .testTag(NowPlayingContentRootTestTag)
                .leftEdgeSwipeBack(onBack),
        color = HausColors.current.background) {
            Column(Modifier.fillMaxSize()) {
                if (visiblePanel == NowPlayingPanel.Controls) {
                    Row(Modifier.fillMaxWidth()) {
                        HausIconButton(
                            onClick = onBack,
                            modifier =
                                Modifier.size(48.dp).testTag("NowPlayingClose"),
                            backgroundColor = Color.Transparent,
                            minWidth = 48.dp,
                            minHeight = 48.dp,
                        ) {
                            Icon(
                                Icons.Filled.KeyboardArrowDown,
                                stringResource(Res.string.close_player),
                                tint = HausColors.current.textPrimary,
                            )
                        }
                        Spacer(
                            Modifier.weight(1f)
                                .height(48.dp)
                                .then(controlsDismissGestureModifier))
                    }
                }
                BoxWithConstraints(
                    Modifier.fillMaxSize().focusRestorer().focusGroup(),
                ) {
                    val layoutMode =
                        nowPlayingAdaptiveLayoutModeFor(
                            maxWidth.value, maxHeight.value)
                    val queueSidebarVisible =
                        visiblePanel == NowPlayingPanel.Queue &&
                            layoutMode == NowPlayingAdaptiveLayoutMode.Split &&
                            nowPlayingQueueSidebarFor(maxWidth.value)
                    if ((visiblePanel == NowPlayingPanel.Controls &&
                        layoutMode == NowPlayingAdaptiveLayoutMode.Split) ||
                        queueSidebarVisible) {
                        val queueSidebar: (@Composable () -> Unit)? =
                            if (queueSidebarVisible) {
                                {
                                    Box(Modifier.fillMaxSize()) {
                                        queueContent()
                                    }
                                }
                            } else {
                                null
                            }
                        WideNowPlayingLayout(
                            track,
                            playbackState,
                            playbackController,
                            labels,
                            artworkLoader,
                            uiState,
                            brush,
                            favoriteTrackIds,
                            guardedOnSetTrackFavorite,
                            isCurrentTrackAvailableInLibrary,
                            sleepTimerState,
                            onOpenLyrics = {
                                onPanelChange(NowPlayingPanel.Lyrics)
                            },
                            onOpenTimer = {
                                onPanelChange(NowPlayingPanel.Timer)
                            },
                            onOpenQueue = {
                                onPanelChange(NowPlayingPanel.Queue)
                            },
                            queueContent = queueSidebar,
                            controlsDismissGestureModifier =
                                controlsDismissGestureModifier,
                        )
                    } else {
                        when (visiblePanel) {
                            NowPlayingPanel.Controls ->
                                CompactNowPlayingLayout(
                                    track,
                                    playbackState,
                                    playbackController,
                                    labels,
                                    artworkLoader,
                                    uiState,
                                    brush,
                                    favoriteTrackIds,
                                    guardedOnSetTrackFavorite,
                                    isCurrentTrackAvailableInLibrary,
                                    sleepTimerState,
                                    onOpenLyrics = {
                                        onPanelChange(NowPlayingPanel.Lyrics)
                                    },
                                    onOpenTimer = {
                                        onPanelChange(NowPlayingPanel.Timer)
                                    },
                                    onOpenQueue = {
                                        onPanelChange(NowPlayingPanel.Queue)
                                    },
                                    artworkMaximumSide =
                                        nowPlayingCompactArtworkSideFor(
                                                maxWidth.value,
                                                maxHeight.value,
                                                LocalDensity.current.fontScale,
                                            )
                                            .dp,
                                    controlsDismissGestureModifier =
                                        controlsDismissGestureModifier,
                                )
                            NowPlayingPanel.Lyrics ->
                                androidx.compose.runtime.key(track.id, playbackState.currentOccurrenceId) {
                                    LyricsPanel(
                                        lines = lyrics,
                                        rawLyrics = checkNotNull(lyricsText),
                                        positionMillis = uiState.positionMillis,
                                        onDismiss = {
                                            onPanelChange(NowPlayingPanel.Controls)
                                        },
                                    )
                                }
                            NowPlayingPanel.Timer ->
                                PlayerSubpanel(
                                    title =
                                        stringResource(
                                            Res.string.sleep_timer_title),
                                    onBack = {
                                        onPanelChange(NowPlayingPanel.Controls)
                                    },
                                    modifier =
                                        Modifier.testTag(
                                            NowPlayingTimerPanelTestTag),
                                ) {
                                    SleepTimerPanel(
                                        sleepTimerState = sleepTimerState,
                                        onArmSleepTimer = onArmSleepTimer,
                                        onArmSleepTimerAfterCompletions =
                                            onArmSleepTimerAfterCompletions,
                                        onCancelSleepTimer = onCancelSleepTimer,
                                    )
                                }
                            NowPlayingPanel.Queue ->
                                Box(
                                    Modifier.fillMaxSize()
                                        .testTag(NowPlayingQueuePanelTestTag)) {
                                        queueContent()
                                    }
                        }
                    }
                }
            }
        }
}

@Composable
private fun NowPlayingArtworkPane(
    track: Track,
    labels: NowPlayingScreenLabels,
    artworkLoader: suspend (String) -> ByteArray?,
    brush: Brush,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.playbackCover(track.id, hero = true).testTag(NowPlayingArtworkPaneTestTag),
        cornerRadius = HausShapes.overlay,
        colors =
            CardDefaults.defaultColors(
                color = HausColors.current.textPrimary)) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(1f).background(brush),
                contentAlignment = Alignment.Center) {
                    val artwork =
                        rememberNowPlayingArtwork(
                            track.id, track.artworkBytes, artworkLoader)
                    ArtworkImage(
                        artwork,
                        labels.albumArtwork,
                        ArtworkImageRole.Hero,
                        Modifier.fillMaxSize(),
                        ContentScale.Crop) {
                            Text(
                                track.title.take(3).uppercase(),
                                color = Color.White.copy(alpha = 0.48f),
                                maxLines = 1,
                fontSize = with(androidx.compose.ui.platform.LocalDensity.current) { 48.dp.toSp() },
                                fontWeight = FontWeight.Black)
                        }
                }
        }
}

@Composable
private fun NowPlayingControlsPane(
    track: Track,
    playbackState: PlaybackState,
    playbackController: PlaybackController,
    labels: NowPlayingScreenLabels,
    uiState: NowPlayingUiState,
    modifier: Modifier = Modifier,
    favoriteTrackIds: Set<String>,
    onSetTrackFavorite: (String, Boolean) -> Unit,
    isCurrentTrackAvailableInLibrary: Boolean,
    sleepTimerState: SleepTimerState,
    onOpenLyrics: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenQueue: () -> Unit,
) {
    val timerSummary =
        sleepTimerActiveSummary(
            sleepTimerState,
            stringResource(Res.string.sleep_timer_fade_on),
            stringResource(Res.string.sleep_timer_fade_off),
        )
    Column(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                track.title,
                modifier = Modifier.testTag(NowPlayingTitleTestTag),
                color = HausColors.current.textPrimary,
                style = HausTypography.pageTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis)
            Text(
                labels.currentTrackArtistAlbum,
                modifier = Modifier.testTag(NowPlayingSubtitleTestTag),
                color = HausColors.current.textSecondary,
                style = HausTypography.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            track.trackNumber?.let {
                Text(
                    stringResource(Res.string.track_number_format, it),
                    modifier = Modifier.testTag(NowPlayingTrackNumberTestTag),
                    color = HausColors.current.textSecondary,
                    style = HausTypography.secondary,
                    fontWeight = FontWeight.Medium)
            }
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HausSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(HausSpacing.sm),
            ) {
                if (!track.lyrics.isNullOrBlank()) {
                    PanelActionButton(
                        label = stringResource(Res.string.lyrics_action),
                        onClick = onOpenLyrics,
                        modifier =
                            Modifier.testTag(NowPlayingLyricsButtonTestTag),
                    )
                }
                PanelActionButton(
                    label = stringResource(Res.string.panel_timer_action),
                    onClick = onOpenTimer,
                    modifier =
                        Modifier.testTag(NowPlayingTimerButtonTestTag)
                            .semantics {
                                timerSummary?.let { stateDescription = it }
                            },
                )
                PanelActionButton(
                    label = stringResource(Res.string.panel_queue_action),
                    onClick = onOpenQueue,
                    modifier = Modifier.testTag(NowPlayingQueueButtonTestTag),
                )
                if (isCurrentTrackAvailableInLibrary) {
                    val checked = track.id in favoriteTrackIds
                    val actionLabel = stringResource(Res.string.favorite_action)
                    val stateLabel =
                        if (checked)
                            stringResource(Res.string.favorite_selected)
                        else stringResource(Res.string.favorite_unselected)
                    Box(
                        Modifier.size(48.dp)
                            .testTag(NowPlayingFavoriteTestTag)
                            .semantics {
                                contentDescription = actionLabel
                                stateDescription = stateLabel
                                toggleableState =
                                    if (checked) ToggleableState.On
                                    else ToggleableState.Off
                            }
                            .hausClickable {
                                onSetTrackFavorite(track.id, !checked)
                            },
                        contentAlignment = Alignment.Center) {
                            Icon(
                                if (checked) Icons.Filled.Favorite
                                else Icons.Filled.FavoriteBorder,
                                null,
                                tint = HausColors.current.primaryAction,
                                modifier = Modifier.size(26.dp))
                        }
                }
            }
            timerSummary?.let { summary ->
                Text(
                    summary,
                    color = HausColors.current.textSecondary,
                    style = HausTypography.secondary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            uiState.statusText,
            modifier = Modifier.testTag(NowPlayingStatusTestTag),
            color = HausColors.current.textSecondary,
            style = HausTypography.label,
            fontWeight = FontWeight.Bold,
            maxLines = 1)
        if (playbackState.errorRecoveryVisible) {
            val failureError = playbackState.error!!
            Spacer(Modifier.height(10.dp))
            Text(
                recoveryFailureSummary(failureError.kind),
                color = HausColors.current.error,
                style = HausTypography.label,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            val scope = rememberCoroutineScope()
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HausSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(HausSpacing.sm)) {
                    RecoveryActionButton(
                        stringResource(Res.string.recovery_retry),
                        playbackController::retryFailedTrack,
                        primary = true,
                        modifier =
                            Modifier.testTag(NowPlayingRetryFailureTestTag),
                    )
                    RecoveryActionButton(
                        stringResource(Res.string.recovery_skip),
                        playbackController::skipFailedTrack,
                        modifier =
                            Modifier.testTag(NowPlayingSkipFailureTestTag),
                    )
                    RecoveryActionButton(
                        stringResource(Res.string.recovery_remove_from_queue),
                        {
                            scope.launch {
                                playbackController.removeFailedTrack()
                            }
                        },
                        destructive = true,
                        modifier =
                            Modifier.testTag(NowPlayingRemoveFailureTestTag),
                    )
                }
        }
        Spacer(Modifier.height(12.dp))
        MusicProgressScrubber(
            uiState.positionMillis,
            uiState.durationMillis,
            playbackController::seekTo,
            Modifier.fillMaxWidth().testTag(NowPlayingProgressTestTag))
        Spacer(Modifier.height(18.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
                PlaybackModeButton(
                    uiState.shuffleEnabled,
                    uiState.shuffleContentDescription,
                    playbackController::toggleShuffleMode,
                    Modifier.testTag(NowPlayingShuffleTestTag)) {
                        Icon(
                            Icons.Filled.Shuffle,
                            null,
                            tint =
                                if (uiState.shuffleEnabled)
                                    HausColors.current.onPrimaryAction
                                else HausColors.current.textPrimary,
                            modifier = Modifier.size(22.dp))
                    }
                Spacer(Modifier.width(12.dp))
                val repeatSelected =
                    playbackState.repeatMode == RepeatMode.RepeatPlaylist ||
                        playbackState.repeatMode == RepeatMode.RepeatOne
                PlaybackModeButton(
                    repeatSelected,
                    uiState.repeatContentDescription,
                    playbackController::cycleRepeatMode,
                    Modifier.testTag(NowPlayingRepeatTestTag)) {
                        val icon =
                            when (playbackState.repeatMode) {
                                RepeatMode.RepeatOne -> Icons.Filled.RepeatOne
                                RepeatMode.StopAfterCurrent ->
                                    Icons.Filled.Filter1
                                else -> Icons.Filled.Repeat
                            }
                        Icon(
                            icon,
                            null,
                            tint =
                                if (repeatSelected)
                                    HausColors.current.onPrimaryAction
                                else HausColors.current.textPrimary,
                            modifier = Modifier.size(22.dp))
                    }
            }
        Spacer(Modifier.height(14.dp))
        val (canGoBack, canGoForward) = remember(
            playbackController,
            playbackState.queue,
            playbackState.currentOccurrenceId,
            playbackState.repeatMode,
            playbackState.shuffleMode,
        ) {
            playbackController.canSkipToPrevious(playbackState) to
                playbackController.canSkipToNext(playbackState)
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically) {
                TransportButton(
                    48.dp,
                    RoundedCornerShape(HausShapes.group),
                    HausColors.current.surface,
                    Icons.Filled.SkipPrevious,
                    stringResource(Res.string.previous_track),
                    playbackController::skipToPrevious,
                    enabled = canGoBack,
                    testTag = NowPlayingPreviousTestTag)
                TransportButton(
                    64.dp,
                    CircleShape,
                    HausColors.current.primaryAction,
                    if (uiState.isPlaying) Icons.Filled.Pause
                    else Icons.Filled.PlayArrow,
                    if (uiState.isPlaying) labels.pause else labels.play,
                    playbackController::togglePlayPause,
                    HausColors.current.onPrimaryAction,
                    34.dp,
                    focusColor = HausColors.current.onPrimaryAction,
                    outerColor = HausColors.current.essentialBoundary,
                    testTag = NowPlayingPlayPauseTestTag)
                TransportButton(
                    48.dp,
                    RoundedCornerShape(HausShapes.group),
                    HausColors.current.surface,
                    Icons.Filled.SkipNext,
                    stringResource(Res.string.next_track),
                    playbackController::skipToNext,
                    enabled = canGoForward,
                    testTag = NowPlayingNextTestTag)
            }
    }
}

@Composable
private fun CompactNowPlayingLayout(
    track: Track,
    playbackState: PlaybackState,
    playbackController: PlaybackController,
    labels: NowPlayingScreenLabels,
    artworkLoader: suspend (String) -> ByteArray?,
    uiState: NowPlayingUiState,
    brush: Brush,
    favoriteTrackIds: Set<String>,
    onSetTrackFavorite: (String, Boolean) -> Unit,
    isCurrentTrackAvailableInLibrary: Boolean,
    sleepTimerState: SleepTimerState,
    onOpenLyrics: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenQueue: () -> Unit,
    artworkMaximumSide: androidx.compose.ui.unit.Dp,
    controlsDismissGestureModifier: Modifier,
) {
    Column(
        Modifier.testTag(NowPlayingCompactLayoutTestTag)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)) {
            Spacer(
                Modifier.fillMaxWidth()
                    .height(18.dp)
                    .then(controlsDismissGestureModifier),
            )
            NowPlayingArtworkPane(
                track,
                labels,
                artworkLoader,
                brush,
                Modifier.widthIn(max = artworkMaximumSide)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .then(controlsDismissGestureModifier),
            )
            Spacer(Modifier.height(18.dp))
            NowPlayingControlsPane(
                track,
                playbackState,
                playbackController,
                labels,
                uiState,
                Modifier.fillMaxWidth(),
                favoriteTrackIds,
                onSetTrackFavorite,
                isCurrentTrackAvailableInLibrary,
                sleepTimerState,
                onOpenLyrics,
                onOpenTimer,
                onOpenQueue,
            )
        }
}

@Composable
private fun WideNowPlayingLayout(
    track: Track,
    playbackState: PlaybackState,
    playbackController: PlaybackController,
    labels: NowPlayingScreenLabels,
    artworkLoader: suspend (String) -> ByteArray?,
    uiState: NowPlayingUiState,
    brush: Brush,
    favoriteTrackIds: Set<String>,
    onSetTrackFavorite: (String, Boolean) -> Unit,
    isCurrentTrackAvailableInLibrary: Boolean,
    sleepTimerState: SleepTimerState,
    onOpenLyrics: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenQueue: () -> Unit,
    queueContent: (@Composable () -> Unit)? = null,
    controlsDismissGestureModifier: Modifier,
) {
    Row(
        Modifier.testTag(NowPlayingSplitLayoutTestTag)
            .fillMaxSize()
            .padding(24.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.fillMaxHeight().weight(1f).widthIn(min = 320.dp),
                contentAlignment = Alignment.Center) {
                    NowPlayingArtworkPane(
                        track,
                        labels,
                        artworkLoader,
                        brush,
                        Modifier.aspectRatio(1f)
                            .then(controlsDismissGestureModifier))
                }
            Box(
                Modifier.fillMaxHeight().weight(1f).widthIn(min = 320.dp),
                contentAlignment = Alignment.Center) {
                    // The timer setup panel may exceed a 600×400 dp split
                    // viewport even without an error recovery section.
                    val controlsModifier =
                        Modifier.fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    NowPlayingControlsPane(
                        track,
                        playbackState,
                        playbackController,
                        labels,
                        uiState,
                        controlsModifier,
                        favoriteTrackIds,
                        onSetTrackFavorite,
                        isCurrentTrackAvailableInLibrary,
                        sleepTimerState,
                        onOpenLyrics,
                        onOpenTimer,
                        onOpenQueue,
                    )
                }
            queueContent?.let { content ->
                Box(
                    Modifier.width(280.dp)
                        .fillMaxHeight()
                        .testTag(NowPlayingQueuePanelTestTag)) {
                        content()
                    }
            }
        }
}
