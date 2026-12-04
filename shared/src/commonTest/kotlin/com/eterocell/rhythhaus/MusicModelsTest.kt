package com.eterocell.rhythhaus

import kotlin.test.Test
import kotlin.test.assertEquals

class MusicModelsTest {
    @Test
    fun accentForNegativeIndexWrapsInsteadOfThrowing() {
        assertEquals(accentForIndex(0), accentForIndex(-7))
        assertEquals(accentForIndex(6), accentForIndex(-1))
        assertEquals(accentForIndex(2), accentForIndex(-5))
    }
}
