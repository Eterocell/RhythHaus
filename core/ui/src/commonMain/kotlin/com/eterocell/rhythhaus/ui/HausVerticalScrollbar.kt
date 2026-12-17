package com.eterocell.rhythhaus.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.theme.HausColors
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

private const val ThumbProportion = 0.15f

/** Pointer-operated scrollbar for an overflowing vertical lazy list. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
public fun HausVerticalScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val canScroll by
        remember(listState) {
            derivedStateOf {
                listState.canScrollForward || listState.canScrollBackward
            }
        }
    if (!canScroll) return

    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    val scrollTargets =
        remember(listState) { Channel<Float>(Channel.CONFLATED) }
    val scrollFraction by
        remember(listState) { derivedStateOf { listState.scrollbarFraction() } }
    LaunchedEffect(listState, scrollTargets) {
        for (target in scrollTargets) {
            try {
                // A competing list gesture may cancel this scroll without
                // ending the reader.
                coroutineScope { listState.scrollToScrollbarFraction(target) }
            } catch (_: CancellationException) {
                currentCoroutineContext().ensureActive()
            }
        }
    }

    // The LazyColumn owns accessible scrolling; this overlay is a pointer
    // shortcut.
    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxHeight()
                .padding(vertical = 4.dp)
                .width(24.dp)
                .hoverable(hoverSource)
                .pointerInput(listState) {
                    detectTapGestures { offset ->
                        val thumbHeight = size.height * ThumbProportion
                        val travel = size.height - thumbHeight
                        val thumbTop = travel * listState.scrollbarFraction()
                        if (travel > 0f &&
                            offset.y !in thumbTop..(thumbTop + thumbHeight)) {
                            scrollTargets.trySend(
                                ((offset.y - thumbHeight / 2f) / travel)
                                    .coerceIn(0f, 1f))
                        }
                    }
                }
                .pointerInput(listState) {
                    var thumbTop = 0f
                    detectDragGestures(
                        orientationLock = Orientation.Vertical,
                        onDragStart = { down, _, _ ->
                            val thumbHeight = size.height * ThumbProportion
                            val travel = size.height - thumbHeight
                            val currentTop =
                                travel * listState.scrollbarFraction()
                            thumbTop =
                                if (down.position.y in
                                    currentTop..(currentTop + thumbHeight))
                                    currentTop
                                else down.position.y - thumbHeight / 2f
                        },
                    ) { _, delta ->
                        val travel = size.height * (1f - ThumbProportion)
                        if (travel > 0f) {
                            thumbTop = (thumbTop + delta.y).coerceIn(0f, travel)
                            scrollTargets.trySend(thumbTop / travel)
                        }
                    }
                },
        contentAlignment = Alignment.TopCenter,
    ) {
        val thumbHeight = maxHeight * ThumbProportion
        val thumbOffset = (maxHeight - thumbHeight) * scrollFraction
        Box(
            modifier =
                Modifier.align(Alignment.TopCenter)
                    .offset(y = thumbOffset)
                    .width(if (hovered) 10.dp else 6.dp)
                    .height(thumbHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (hovered) HausColors.current.textSecondary
                        else
                            HausColors.current.textSecondary.copy(
                                alpha = 0.42f)),
        )
    }
}

private fun LazyListState.scrollbarFraction(): Float {
    if (!canScrollBackward) return 0f
    if (!canScrollForward) return 1f
    val indicator = scrollIndicatorState ?: return 0f
    val range = indicator.contentSize - indicator.viewportSize
    return (indicator.scrollOffset.toFloat() / range.coerceAtLeast(1)).coerceIn(
        0f, 1f)
}

private suspend fun LazyListState.scrollToScrollbarFraction(fraction: Float) {
    if (!canScrollForward && !canScrollBackward) return
    val layout = layoutInfo
    val indicator = scrollIndicatorState ?: return
    val lastIndex = layout.totalItemsCount - 1
    when (fraction) {
        0f -> scrollToItem(0)
        1f -> {
            if (layout.visibleItemsInfo.lastOrNull()?.index != lastIndex) {
                scrollToItem(lastIndex)
            }
            val current = layoutInfo
            val last = current.visibleItemsInfo.lastOrNull() ?: return
            val remaining =
                last.offset + last.size + current.afterContentPadding -
                    current.viewportEndOffset
            if (remaining > 0) scrollBy(remaining.toFloat())
        }
        else -> {
            // Outside the viewport, use Foundation's estimated extent to skip
            // offscreen items.
            val range =
                (indicator.contentSize - indicator.viewportSize).coerceAtLeast(
                    1)
            val target = range * fraction
            val distance = target - indicator.scrollOffset
            if (abs(distance) <= indicator.viewportSize) {
                scrollBy(distance)
            } else {
                val itemExtent =
                    ((indicator.contentSize.toFloat() -
                            layout.beforeContentPadding -
                            layout.afterContentPadding +
                            layout.mainAxisItemSpacing) /
                            layout.totalItemsCount)
                        .coerceAtLeast(1f)
                val index = (target / itemExtent).toInt().coerceIn(0, lastIndex)
                scrollToItem(index, (target - index * itemExtent).roundToInt())
            }
        }
    }
}
