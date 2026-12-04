package com.eterocell.rhythhaus.systemui

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppSystemBarAppearanceJvmTest {
    @Test
    fun darkSurfacesChooseLightSystemBarIcons() {
        assertTrue(systemBarUsesLightIcons(Color(0xFF171717)))
        assertFalse(systemBarUsesLightIcons(Color(0xFFF4F4F4)))
        assertTrue(systemBarUsesLightIcons(Color(0xFF757575)))
        assertFalse(systemBarUsesLightIcons(Color(0xFF767676)))
        assertFalse(systemBarUsesLightIcons(Color(0xFF959595)))
    }
}
