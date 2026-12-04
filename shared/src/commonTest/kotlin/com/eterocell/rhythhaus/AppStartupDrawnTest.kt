package com.eterocell.rhythhaus

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppStartupDrawnTest {
    private val pending = InitialLibraryPublicationState()
    private val emptyLibrary = LibraryContentState(emptyList(), emptyList())

    @Test
    fun pendingHomeIsNotFullyDrawnEvenIfAnotherPublicationWasApplied() {
        assertFalse(pending.isAppliedAt(0))
        assertFalse(pending.isAppliedAt(1))
    }

    @Test
    fun emptyHomeMustApplyItsTerminalPublication() {
        val completed = pending.complete(emptyLibrary)
        assertFalse(completed.isAppliedAt(2))

        val initial = completed.copy(publicationRevision = 2)
        assertFalse(initial.isAppliedAt(1))
        assertTrue(initial.isAppliedAt(2))
    }

    @Test
    fun recoverableHomeCanUseAnAppliedNewerPublication() {
        val failed =
            pending.failSafe(
                emptyLibrary, IllegalStateException("restore failed"))
        assertFalse(failed.isAppliedAt(3))

        val initial = failed.copy(publicationRevision = 2)
        assertFalse(initial.isAppliedAt(1))
        assertTrue(initial.isAppliedAt(3))
    }
}
