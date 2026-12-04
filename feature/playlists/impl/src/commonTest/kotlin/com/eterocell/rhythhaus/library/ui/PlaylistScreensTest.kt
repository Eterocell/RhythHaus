package com.eterocell.rhythhaus.library.ui

import com.eterocell.rhythhaus.library.PlaylistSummary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaylistScreensTest {
    @Test
    fun createModalPresentationRetainsDraftAndShowsFailureAfterRevisionedOutcome() {
        val presentation =
            playlistNameModalPresentation(
                PlaylistNameDraft("  Name  "),
                PlaylistStateAction.MutationFailed(
                    PlaylistMutationFailedMessage, 8))
        assertEquals("  Name  ", presentation.enteredText)
        assertEquals(PlaylistModalNotice.MutationFailed, presentation.notice)
        // A confirmed outcome must drop the failure notice; without this the
        // assertion above would also pass for a permanently failing modal.
        val confirmed =
            playlistNameModalPresentation(
                PlaylistNameDraft("  Name  "),
                PlaylistStateAction.SnapshotConfirmed(PlaylistSnapshot(), 9))
        assertNull(confirmed.notice)
    }

    @Test
    fun failedDeleteOutcomeRetainsConfirmationAndPlaylistSnapshot() {
        val playlist = PlaylistSummary("playlist-1", "Name", 0, 1)
        val failure =
            PlaylistStateAction.MutationFailed(
                PlaylistMutationFailedMessage, 9)
        val state =
            reducePlaylistState(
                PlaylistState(
                    confirmedSnapshot =
                        PlaylistSnapshot(playlists = listOf(playlist)),
                    hasConfirmedSnapshot = true),
                failure)
        assertEquals(
            PlaylistMutationDecision.RetainConfirmationWithFailure,
            playlistMutationDecision(PlaylistMutationWorkflow.Delete, failure))
        assertEquals(playlist, state.confirmedSnapshot.playlist(playlist.id))
        // The snapshot survives either way, so assert the failure itself was
        // applied rather than dropped as stale.
        assertEquals(PlaylistMutationFailedMessage, state.mutationErrorMessage)
        assertEquals(9L, state.publicationRevision)
        assertTrue(state.hasConfirmedSnapshot)
    }
}
