package com.eterocell.rhythhaus

import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.hausPalette
import kotlin.test.Test
import kotlin.test.assertEquals

class HausMaterial3InversePrimaryTest {
    /**
     * Material3 draws [inversePrimary] on [inverseSurface], which carries
     * [textPrimary]; the readable counterpart is the inverse text role, not the
     * action accent.
     */
    @Test
    fun inversePrimaryUsesInverseTextRoleInBothAppearances() {
        listOf(false, true).forEach { isDark ->
            HausPaletteId.entries.forEach { paletteId ->
                val colors = hausPalette(paletteId, isDark)
                val scheme = hausMaterial3ColorScheme(colors, isDark)

                assertEquals(colors.textInverse, scheme.inversePrimary)
            }
        }
    }
}
