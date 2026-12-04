package com.eterocell.rhythhaus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AndroidServiceProtocolTest {
    @Test
    fun requiredLongFieldsRejectMissingAndWrongTypes() {
        assertFailsWith<IllegalArgumentException>("missing run") {
            requiredAndroidServiceField<Long>("run", false, null)
        }
        assertFailsWith<IllegalArgumentException>("wrong run type") {
            requiredAndroidServiceField<Long>("run", true, "1")
        }
        assertFailsWith<IllegalArgumentException>("missing position") {
            requiredAndroidServiceField<Long>("position", false, null)
        }
        assertFailsWith<IllegalArgumentException>("wrong position type") {
            requiredAndroidServiceField<Long>("position", true, 1)
        }
    }

    @Test
    fun requiredFloatFieldsRejectMissingAndWrongTypes() {
        assertFailsWith<IllegalArgumentException>("missing gain") {
            requiredAndroidServiceField<Float>("gain", false, null)
        }
        assertFailsWith<IllegalArgumentException>("wrong gain type") {
            requiredAndroidServiceField<Float>("gain", true, 1)
        }
        assertFailsWith<IllegalArgumentException>("missing outgoing gain") {
            requiredAndroidServiceField<Float>("outgoing", false, null)
        }
        assertFailsWith<IllegalArgumentException>("wrong outgoing gain type") {
            requiredAndroidServiceField<Float>("outgoing", true, 1)
        }
        assertFailsWith<IllegalArgumentException>("missing incoming gain") {
            requiredAndroidServiceField<Float>("incoming", false, null)
        }
        assertFailsWith<IllegalArgumentException>("wrong incoming gain type") {
            requiredAndroidServiceField<Float>("incoming", true, 1)
        }
    }

    @Test
    fun preservesExplicitZeroValues() {
        assertEquals(
            0L, requiredAndroidServiceField<Long>("position", true, 0L))
        assertEquals(0f, requiredAndroidServiceField<Float>("gain", true, 0f))
        assertEquals(
            0f, requiredAndroidServiceField<Float>("outgoing", true, 0f))
        assertEquals(
            0f, requiredAndroidServiceField<Float>("incoming", true, 0f))
    }
}
