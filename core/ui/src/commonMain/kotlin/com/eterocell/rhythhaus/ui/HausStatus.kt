package com.eterocell.rhythhaus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausSpacing
import com.eterocell.rhythhaus.theme.HausTypography
import top.yukonga.miuix.kmp.basic.Text

/** Content status, independent of the actions owned by the host screen. */
public enum class HausStatusKind { Loading, Empty, Failure }

/**
 * Presents localized feedback without blocking surrounding content.
 * @param message Localized user-facing copy, never a raw exception.
 * @param kind Current loading, empty or failure state.
 * @param modifier Layout and testing hooks from the screen.
 */
@Composable
public fun HausStatus(message: String, kind: HausStatusKind, modifier: Modifier = Modifier) {
    val colors = HausColors.current
    val failed = kind == HausStatusKind.Failure
    Column(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
            if (kind == HausStatusKind.Loading) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        }.background(if (failed) colors.errorContainer else colors.surface, RoundedCornerShape(HausShapes.group))
            .padding(HausSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(HausSpacing.md),
    ) {
        Text(message, style = HausTypography.body, color = if (failed) colors.error else colors.textSecondary)
        if (kind == HausStatusKind.Loading) {
            // Static, non-focusable shapes avoid a second animation clock on startup.
            val placeholder = Modifier.background(colors.raisedSurface, RoundedCornerShape(HausShapes.artwork))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HausSpacing.md)) {
                Spacer(Modifier.size(40.dp).then(placeholder))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HausSpacing.sm)) {
                    Spacer(Modifier.fillMaxWidth(.74f).height(HausSpacing.md).then(placeholder))
                    Spacer(Modifier.fillMaxWidth(.46f).height(HausSpacing.sm).then(placeholder))
                }
            }
        }
    }
}
