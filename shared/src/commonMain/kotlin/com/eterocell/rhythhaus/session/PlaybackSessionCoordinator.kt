package com.eterocell.rhythhaus.session

import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.toPlayableTrack

internal fun interface PlaybackSessionReconciler {
    suspend fun reconcile(
        tracks: List<LibraryTrack>
    ): PlaybackSessionReconcileResult
}

internal fun PlaybackSessionCoordinator.asLibraryReconciler():
    PlaybackSessionReconciler = PlaybackSessionReconciler { tracks ->
    reconcile(tracks.map { it.toPlayableTrack() })
}
