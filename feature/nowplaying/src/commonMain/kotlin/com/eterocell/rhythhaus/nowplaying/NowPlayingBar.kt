package com.eterocell.rhythhaus.nowplaying

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eterocell.rhythhaus.PlaybackState
import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausSpacing
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.ui.ArtworkImage
import com.eterocell.rhythhaus.ui.ArtworkImageRole
import com.eterocell.rhythhaus.ui.VerticalSheetGestureDirection
import com.eterocell.rhythhaus.ui.hausClickable
import com.eterocell.rhythhaus.ui.verticalSheetGesture
import top.yukonga.miuix.kmp.basic.Text

internal const val NowPlayingBarRootTestTag = "NowPlayingBarRoot"
internal const val NowPlayingBarPlayPauseTestTag = "NowPlayingBarPlayPause"
internal const val NowPlayingBarNextTestTag = "NowPlayingBarNext"
internal const val NowPlayingBarQueueTestTag = "NowPlayingBarQueue"

private val dockMargin = HausSpacing.lg

internal fun showDockQueue(availableWidth: Dp): Boolean = availableWidth >= 400.dp

/** Immutable shared-resolved labels used by [NowPlayingBar]. */
public data class NowPlayingBarLabels(
    /** Localized play action. */
    public val play: String,
    /** Localized pause action. */
    public val pause: String,
    /** Localized album-art description. */
    public val albumArt: String,
    /** Localized current track subtitle. */
    public val currentTrackArtistAlbum: String,
    /** Localized skip-to-next action. */
    public val nextTrack: String,
    /** Localized queue action. */
    public val queue: String,
)

/** Renders a playback-only mini-player for the current track. */
@Composable
public fun NowPlayingBar(
    track: Track,
    playbackState: PlaybackState,
    labels: NowPlayingBarLabels,
    artworkLoader: suspend (String) -> ByteArray?,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    canSkipNext: Boolean,
    onOpenQueue: () -> Unit,
    onExpand: () -> Unit,
    expandProgress: Animatable<Float, AnimationVector1D>,
    isExpanded: Boolean,
    interactive: Boolean = true,
    screenHeightPx: Float = 0f,
    queueFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
): Unit {
    val barShape: Shape = RoundedCornerShape(HausShapes.overlay)
    val expansionFocus = remember { FocusRequester() }
    val queueFocused = remember { mutableStateOf(false) }
    val barModifier =
        modifier
            .fillMaxWidth()
            .testTag(NowPlayingBarRootTestTag)
            .padding(start = dockMargin, end = dockMargin, bottom = HausSpacing.md)
            .focusRequester(expansionFocus)
            .clip(barShape)
            .background(HausColors.current.surface)
            .then(
                if (interactive) Modifier.hausClickable(onExpand) else Modifier)
            .then(
                if (interactive)
                    upwardOnlyExpansionGesture(
                        expandProgress, !isExpanded, onExpand, screenHeightPx)
                else Modifier)

    BoxWithConstraints(barModifier) {
        val showQueue = showDockQueue(maxWidth + dockMargin * 2)
        if (!showQueue && interactive && queueFocused.value) {
            LaunchedEffect(expansionFocus) {
                expansionFocus.requestFocus()
                queueFocused.value = false
            }
        }
        Column {
            Box(
                Modifier.fillMaxWidth()
                    .height(3.dp)
                    .background(HausColors.current.divider)) {
                    Box(
                        Modifier.fillMaxWidth(playbackState.progressFraction)
                            .fillMaxHeight()
                            .background(HausColors.current.primaryAction))
                }
            Row(
                Modifier.fillMaxWidth()
                    .padding(horizontal = HausSpacing.md, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Artwork(track, labels.albumArt, artworkLoader)
                    Column(Modifier.weight(1f)) {
                        Text(
                            track.title,
                            color = HausColors.current.textPrimary,
                            style = HausTypography.secondary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        Text(
                            if (showQueue) labels.currentTrackArtistAlbum else track.artist,
                            color = HausColors.current.textSecondary,
                            style = HausTypography.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                    MiniPlayerActionButton(
                        label = labels.nextTrack,
                        icon = Icons.Filled.SkipNext,
                        testTag = NowPlayingBarNextTestTag,
                        enabled = canSkipNext,
                        interactive = interactive,
                        onClick = onSkipNext,
                    )
                    if (showQueue) {
                        MiniPlayerActionButton(
                            label = labels.queue,
                            icon = Icons.AutoMirrored.Filled.QueueMusic,
                            testTag = NowPlayingBarQueueTestTag,
                            interactive = interactive,
                            onClick = onOpenQueue,
                            modifier = (queueFocusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
                            .onFocusChanged { queueFocused.value = it.isFocused },
                        )
                    }
                    Box(
                        Modifier.size(48.dp)
                            .testTag(NowPlayingBarPlayPauseTestTag)
                            .clip(RoundedCornerShape(HausShapes.control))
                            .background(HausColors.current.primaryAction)
                            .then(
                                if (interactive)
                                    Modifier.hausClickable(
                                        onClick = onPlayPause,
                                        focusColor =
                                            HausColors.current.onPrimaryAction,
                                        outerColor =
                                            HausColors.current
                                                .essentialBoundary,
                                    )
                                else Modifier),
                        contentAlignment = Alignment.Center) {
                            val playing = playbackState.isPlaying
                            Icon(
                                if (playing) Icons.Filled.Pause
                                else Icons.Filled.PlayArrow,
                                if (playing) labels.pause else labels.play,
                                tint = HausColors.current.onPrimaryAction,
                                modifier = Modifier.size(20.dp))
                        }
                }
        }
    }
}

@Composable
private fun MiniPlayerActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    interactive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier.size(48.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(HausShapes.control))
            .then(
                when {
                    !interactive -> Modifier
                    enabled -> Modifier.hausClickable(onClick)
                    // Consume taps here rather than expanding the parent dock.
                    else -> Modifier.clickable(enabled = false) { if (enabled) onClick() }
                })
            .semantics {
                contentDescription = label
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (enabled) HausColors.current.textPrimary else HausColors.current.disabledContent,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun Artwork(
    track: Track,
    contentDescription: String,
    artworkLoader: suspend (String) -> ByteArray?,
) {
    Box(
        Modifier.size(40.dp)
            .playbackCover(track.id, hero = false)
            .clip(RoundedCornerShape(HausShapes.artwork))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(track.accent.start), Color(track.accent.end)))),
        contentAlignment = Alignment.Center) {
            val artwork =
                rememberNowPlayingArtwork(
                    track.id, track.artworkBytes, artworkLoader)
            ArtworkImage(
                artwork,
                contentDescription,
                ArtworkImageRole.Thumbnail,
                Modifier.fillMaxSize(),
                ContentScale.Crop) {
                    Text(
                        track.title.firstOrNull()?.uppercase() ?: "♪",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp)
                }
        }
}

@Composable
private fun upwardOnlyExpansionGesture(
    progress: Animatable<Float, AnimationVector1D>,
    active: Boolean,
    onExpand: () -> Unit,
    screenHeightPx: Float
): Modifier =
    Modifier.verticalSheetGesture(
        progress,
        active,
        rememberCoroutineScope(),
        VerticalSheetGestureDirection.Upward,
        onExpand,
        0.3f,
        screenHeightPx.takeIf { it > 0f })
