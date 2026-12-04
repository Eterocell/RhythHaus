package com.eterocell.rhythhaus.systemui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

@Composable
internal expect fun AppSystemBarAppearance(
    statusBarSurface: Color,
    navigationBarSurface: Color,
)

internal fun systemBarUsesLightIcons(surface: Color): Boolean {
    val luminance = surface.luminance()
    // Compare white's (1.05 / (L + 0.05)) and black's ((L + 0.05) / 0.05)
    // contrast.
    return (luminance + 0.05f) * (luminance + 0.05f) < 0.0525f
}
