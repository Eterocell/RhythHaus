package com.eterocell.rhythhaus.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausShapes

/** A themed popup retaining the platform menu's focus and dismissal policy. */
@Composable
public fun HausMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = RoundedCornerShape(HausShapes.control),
        containerColor = HausColors.current.raisedSurface,
        content = content,
    )
}

/** Themed menu action with the standard enabled and disabled interaction. */
@Composable
public fun HausMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    DropdownMenuItem(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors =
            MenuDefaults.itemColors(
                textColor = HausColors.current.textPrimary,
                disabledTextColor = HausColors.current.disabledContent,
            ),
    )
}
