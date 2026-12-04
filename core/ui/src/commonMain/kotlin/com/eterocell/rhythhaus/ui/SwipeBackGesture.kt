package com.eterocell.rhythhaus.ui

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
        var startedAtLeftEdge = false
        var accumulatedDrag = 0f
        detectHorizontalDragGestures(
            onDragStart = { offset ->
                startedAtLeftEdge = offset.x <= edgeWidthPx
                accumulatedDrag = 0f
            },
            onHorizontalDrag = { _, dragAmount ->
                if (startedAtLeftEdge) {
                    accumulatedDrag =
                        (accumulatedDrag + dragAmount).coerceAtLeast(0f)
                }
            },
            onDragEnd = {
                if (startedAtLeftEdge &&
                    accumulatedDrag >= triggerDistancePx) {
                    onBack()
                }
                startedAtLeftEdge = false
                accumulatedDrag = 0f
            },
            onDragCancel = {
                startedAtLeftEdge = false
                accumulatedDrag = 0f
            },
        )
    }
