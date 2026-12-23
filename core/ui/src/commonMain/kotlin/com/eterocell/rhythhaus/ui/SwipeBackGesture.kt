package com.eterocell.rhythhaus.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

private val SwipeBackEdgeWidth = 56.dp
private val SwipeBackTriggerDistance = 96.dp

/** Invokes [onBack] after the preserved generic left-edge swipe threshold. */
public fun Modifier.leftEdgeSwipeBack(onBack: () -> Unit): Modifier =
    pointerInput(onBack) {
        val edgeWidthPx = SwipeBackEdgeWidth.toPx()
        val triggerDistancePx = SwipeBackTriggerDistance.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.type != PointerType.Touch || down.position.x > edgeWidthPx) return@awaitEachGesture
            var distance = 0f
            val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
                if (overSlop > 0f) {
                    distance = overSlop
                    change.consume()
                }
            } ?: return@awaitEachGesture
            val completed = horizontalDrag(drag.id) { change ->
                distance = (distance + change.position.x - change.previousPosition.x).coerceAtLeast(0f)
                change.consume()
            }
            if (completed && distance >= triggerDistancePx) onBack()
        }
    }
