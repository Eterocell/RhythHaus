package com.eterocell.rhythhaus.ui

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.theme.HausColors

/** Whether the current application platform supports a desktop pointer. */
public val LocalHausDesktopPointer:
    androidx.compose.runtime.ProvidableCompositionLocal<Boolean> =
    staticCompositionLocalOf {
        false
    }

/** Reads the pointer capability supplied by the desktop app host. */
public val supportsHausDesktopPointer: Boolean
    @Composable get() = LocalHausDesktopPointer.current

/** Minimum action size; the compact and touch layouts retain 48dp. */
public val hausActionTarget: Dp
    @Composable
    get() =
        if (supportsHausDesktopPointer && LocalHausDesktopDensity.current) 40.dp
        else 48.dp

/**
 * Pointer feedback for enabled controls, without changing their touch target.
 */
@Composable
internal fun Modifier.hausDesktopHover(enabled: Boolean): Modifier {
    if (!enabled || !supportsHausDesktopPointer) return this
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    val tint = HausColors.current.essentialBoundary.copy(alpha = 0.08f)
    return hoverable(hoverSource)
        .pointerHoverIcon(PointerIcon.Hand)
        .drawWithContent {
            drawContent()
            if (hovered) drawRect(tint)
        }
}
