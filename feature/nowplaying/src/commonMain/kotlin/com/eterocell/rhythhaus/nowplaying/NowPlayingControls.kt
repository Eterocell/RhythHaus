package com.eterocell.rhythhaus.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.focusable
import com.eterocell.rhythhaus.ui.hausFocusIndicator
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import com.eterocell.rhythhaus.ui.rememberHausReducedMotion
import rhythhaus.feature.nowplaying.generated.resources.lyrics_resume
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.LyricLine
import com.eterocell.rhythhaus.PlaybackFailureKind
import com.eterocell.rhythhaus.PlaybackStatus
import com.eterocell.rhythhaus.RepeatMode
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausSpacing
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.ui.BackChip
import com.eterocell.rhythhaus.ui.hausClickable
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.nowplaying.generated.resources.Res
import rhythhaus.feature.nowplaying.generated.resources.lyrics_close
import rhythhaus.feature.nowplaying.generated.resources.lyrics_current_line
import rhythhaus.feature.nowplaying.generated.resources.lyrics_title
import rhythhaus.feature.nowplaying.generated.resources.playback_error_access_lost
import rhythhaus.feature.nowplaying.generated.resources.playback_error_decoder_failure
import rhythhaus.feature.nowplaying.generated.resources.playback_error_missing_file
import rhythhaus.feature.nowplaying.generated.resources.playback_error_unknown
import rhythhaus.feature.nowplaying.generated.resources.playback_error_unsupported_format
import rhythhaus.feature.nowplaying.generated.resources.playback_status_buffering
import rhythhaus.feature.nowplaying.generated.resources.playback_status_error
import rhythhaus.feature.nowplaying.generated.resources.playback_status_loading
import rhythhaus.feature.nowplaying.generated.resources.playback_status_paused
import rhythhaus.feature.nowplaying.generated.resources.playback_status_playing
import rhythhaus.feature.nowplaying.generated.resources.playback_status_ready
import rhythhaus.feature.nowplaying.generated.resources.playback_status_stopped
import rhythhaus.feature.nowplaying.generated.resources.repeat_mode_repeat_one
import rhythhaus.feature.nowplaying.generated.resources.repeat_mode_repeat_playlist
import rhythhaus.feature.nowplaying.generated.resources.repeat_mode_stop_after_current
import rhythhaus.feature.nowplaying.generated.resources.repeat_mode_stop_after_queue
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text

@Composable
internal fun TransportButton(
    size: androidx.compose.ui.unit.Dp,
    shape: androidx.compose.ui.graphics.Shape,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color = HausColors.current.textPrimary,
    iconSize: androidx.compose.ui.unit.Dp = 26.dp,
    focusColor: Color = HausColors.current.focus,
    outerColor: Color? = null,
    testTag: String? = null,
    enabled: Boolean = true,
) {
    Box(
        Modifier.size(size)
            .clip(shape)
            .background(color)
            .then(testTag?.let(Modifier::testTag) ?: Modifier)
            .then(
                if (enabled) Modifier.hausClickable(onClick, focusColor, outerColor)
                else Modifier.semantics(mergeDescendants = true) { disabled() }),
        contentAlignment = Alignment.Center) {
            Icon(
                icon,
                description,
                tint = if (enabled) tint else HausColors.current.disabledContent,
                modifier = Modifier.size(iconSize))
        }
}

/**
 * Recovery action in the error-only failure section: 48dp minimum, 14dp corner
 * radius, 14sp bold label. Primary uses ink/paper, destructive uses the shared
 * danger tint, and neutral uses the shared panel surface.
 */
@Composable
internal fun RecoveryActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    destructive: Boolean = false,
) {
    val background =
        when {
            destructive -> HausColors.current.errorContainer
            primary -> HausColors.current.primaryAction
            else -> HausColors.current.surface
        }
    val contentColor =
        when {
            destructive -> HausColors.current.error
            primary -> HausColors.current.onPrimaryAction
            else -> HausColors.current.textPrimary
        }
    val focusColor =
        when {
            destructive -> HausColors.current.error
            primary -> HausColors.current.onPrimaryAction
            else -> HausColors.current.focus
        }
    val outerColor =
        if (destructive || primary) HausColors.current.essentialBoundary
        else null
    Box(
        modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(HausShapes.group))
            .background(background)
            .hausClickable(
                onClick = onClick,
                focusColor = focusColor,
                outerColor = outerColor,
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center) {
            Text(
                label,
                color = contentColor,
                style = HausTypography.secondary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
}

/** Localized listener wording that summarizes [kind]. */
@Composable
internal fun recoveryFailureSummary(kind: PlaybackFailureKind): String =
    when (kind) {
        PlaybackFailureKind.MissingFile ->
            stringResource(Res.string.playback_error_missing_file)
        PlaybackFailureKind.AccessLost ->
            stringResource(Res.string.playback_error_access_lost)
        PlaybackFailureKind.UnsupportedFormat ->
            stringResource(Res.string.playback_error_unsupported_format)
        PlaybackFailureKind.DecoderFailure ->
            stringResource(Res.string.playback_error_decoder_failure)
        PlaybackFailureKind.Unknown ->
            stringResource(Res.string.playback_error_unknown)
    }

@Composable
internal fun LyricsPanel(
    lines: List<LyricLine>,
    rawLyrics: String,
    positionMillis: Long,
    onDismiss: () -> Unit,
) {
    val visibleLines =
        remember(lines, rawLyrics) {
            lines.ifEmpty { listOf(LyricLine(null, rawLyrics.trim())) }
        }
    val activeIndex = activeTimedLyricIndex(visibleLines, positionMillis)
    val listState = rememberLazyListState()
    var following by remember(rawLyrics) { mutableStateOf(true) }
    var viewport by remember { mutableStateOf(0) }
    val reducedMotion = rememberHausReducedMotion()
    val scope = rememberCoroutineScope()
    val browsing = remember(rawLyrics) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) following = false
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(activeIndex, following, viewport, reducedMotion) {
        if (!following || activeIndex < 0 || viewport == 0) return@LaunchedEffect
        fun activeItem() = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == activeIndex }
        val current = activeItem()
        val offset = ((current?.size ?: 0) - viewport) / 2
        if (reducedMotion || current == null) listState.scrollToItem(activeIndex, offset)
        else listState.animateScrollToItem(activeIndex, offset)
        // A newly composed line can wrap. Correct using its measured height.
        activeItem()?.let { line ->
            val correction = line.offset + (line.size - viewport) / 2
            if (correction != 0) listState.scrollBy(correction.toFloat())
        }
    }
    Card(
        modifier =
            Modifier.fillMaxSize()
                .padding(20.dp)
                .testTag(NowPlayingLyricsDialogTestTag),
        cornerRadius = 24.dp,
        colors = CardDefaults.defaultColors(color = HausColors.current.surface),
    ) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(HausSpacing.md),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val closeLabel = stringResource(Res.string.lyrics_close)
                Text(
                    stringResource(Res.string.lyrics_title),
                    color = HausColors.current.textPrimary,
                    style = HausTypography.section,
                )
                BackChip(
                    onClick = onDismiss,
                    modifier =
                        Modifier.testTag(NowPlayingLyricsCloseTestTag)
                            .semantics {
                                contentDescription = closeLabel
                            },
                )
            }
            if (!following && activeIndex >= 0) {
                PanelActionButton(
                    stringResource(Res.string.lyrics_resume),
                    onClick = { following = true },
                    modifier = Modifier.testTag("LyricsResume"),
                )
            }
            LazyColumn(
                modifier =
                    Modifier.fillMaxWidth()
                        .weight(1f)
                        .nestedScroll(browsing)
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            val step = listState.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0
                            val distance = when (event.key) {
                                Key.DirectionDown -> step
                                Key.DirectionUp -> -step
                                Key.PageDown -> viewport
                                Key.PageUp -> -viewport
                                else -> return@onPreviewKeyEvent false
                            }
                            if (distance > 0 && !listState.canScrollForward ||
                                distance < 0 && !listState.canScrollBackward) return@onPreviewKeyEvent false
                            following = false
                            scope.launch { listState.scrollBy(distance.toFloat()) }
                            true
                        }
                        .hausFocusIndicator()
                        .focusable()
                        .onSizeChanged { viewport = it.height }
                        .testTag(NowPlayingLyricsListTestTag),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(visibleLines) { index, line ->
                    val active = index == activeIndex
                    val activeLineLabel =
                        stringResource(Res.string.lyrics_current_line)
                    Text(
                        line.text,
                        modifier =
                            Modifier.fillMaxWidth()
                                .testTag("$NowPlayingLyricLineTestTag-$index")
                                .semantics {
                                    if (active) {
                                        stateDescription = activeLineLabel
                                    }
                                },
                        color =
                            if (active) HausColors.current.primaryAction
                            else HausColors.current.textPrimary,
                        style = HausTypography.title,
                    )
                }
            }
        }
    }
}

@Composable
internal fun PlayerSubpanel(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HausSpacing.md),
        ) {
            BackChip(
                onClick = onBack,
                modifier = Modifier.testTag(NowPlayingPanelBackTestTag),
            )
            Text(
                title,
                color = HausColors.current.textPrimary,
                style = HausTypography.compactTitle,
            )
        }
        Box(Modifier.fillMaxWidth().weight(1f)) { content() }
    }
}

@Composable
internal fun PanelActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(HausShapes.group))
            .background(HausColors.current.surface)
            .hausClickable(onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = HausColors.current.primaryAction,
            style = HausTypography.secondary,
            fontWeight = FontWeight.Bold,
        )
    }
}

internal fun activeTimedLyricIndex(
    lines: List<LyricLine>,
    positionMillis: Long,
): Int = lines.indexOfLast { line ->
    line.timestampMillis?.let { it <= positionMillis } == true
}

@Composable
internal fun PlaybackModeButton(
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .size(48.dp)
            .clip(RoundedCornerShape(HausShapes.group))
            .background(
                if (selected) HausColors.current.primaryAction
                else HausColors.current.surface)
            .hausClickable(
                onClick = onClick,
                focusColor =
                    if (selected) HausColors.current.onPrimaryAction
                    else HausColors.current.focus,
                outerColor =
                    if (selected) HausColors.current.essentialBoundary
                    else null,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
        content = content)
}

@Composable
internal fun statusLabel(status: PlaybackStatus): String =
    when (status) {
        PlaybackStatus.Idle -> stringResource(Res.string.playback_status_ready)
        PlaybackStatus.Loading ->
            stringResource(Res.string.playback_status_loading)
        PlaybackStatus.Buffering ->
            stringResource(Res.string.playback_status_buffering)
        PlaybackStatus.Playing ->
            stringResource(Res.string.playback_status_playing)
        PlaybackStatus.Paused ->
            stringResource(Res.string.playback_status_paused)
        PlaybackStatus.Stopped ->
            stringResource(Res.string.playback_status_stopped)
        PlaybackStatus.Error -> stringResource(Res.string.playback_status_error)
    }

@Composable
internal fun repeatLabel(mode: RepeatMode): String =
    when (mode) {
        RepeatMode.StopAfterQueue ->
            stringResource(Res.string.repeat_mode_stop_after_queue)
        RepeatMode.RepeatPlaylist ->
            stringResource(Res.string.repeat_mode_repeat_playlist)
        RepeatMode.RepeatOne ->
            stringResource(Res.string.repeat_mode_repeat_one)
        RepeatMode.StopAfterCurrent ->
            stringResource(Res.string.repeat_mode_stop_after_current)
    }
