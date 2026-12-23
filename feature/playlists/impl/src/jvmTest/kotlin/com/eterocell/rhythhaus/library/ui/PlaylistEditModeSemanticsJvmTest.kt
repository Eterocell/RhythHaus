package com.eterocell.rhythhaus.library.ui

import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.PlayableTrack
import kotlin.test.Test
import kotlin.test.assertEquals

class PlaylistEditModeSemanticsJvmTest {
    @Test
    fun duplicateTracksRetainDistinctPositionsWhenPreparingEdits() {
        val entries = listOf(
            com.eterocell.rhythhaus.library.PlaylistEntry("first", "p", "song", 0, 1),
            com.eterocell.rhythhaus.library.PlaylistEntry("second", "p", "song", 1, 2))
        val song = PlayableTrack(id = "song", title = "Track", artist = "Artist", album = "Album",
            durationMillis = 1_000, source = AudioSource.FilePath("/song.mp3"))
        val detail = playlistDetailModel("p", "Mix", entries, mapOf(song.id to song))
        assertEquals(listOf("first", "second"), detail.rows.map { it.entry.id })
    }

    @Test
    fun failedDeleteChoosesRetainConfirmationWithFailure() {
        val failure =
            PlaylistStateAction.MutationFailed(PlaylistMutationFailedMessage, 7)
        assertEquals(
            PlaylistMutationDecision.RetainConfirmationWithFailure,
            playlistMutationDecision(PlaylistMutationWorkflow.Delete, failure))
    }
}
