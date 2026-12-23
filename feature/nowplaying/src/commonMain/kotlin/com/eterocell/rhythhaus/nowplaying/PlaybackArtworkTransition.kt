package com.eterocell.rhythhaus.nowplaying

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

private class ArtworkTransition(val scope: SharedTransitionScope, val expanded: Boolean)
private val LocalArtworkTransition = compositionLocalOf<ArtworkTransition?> { null }

/**
 * Matches only the current dock and full-player covers, never list thumbnails.
 * @param expanded Whether the full player owns the visible cover.
 * @param reducedMotion Skip matching and overlay drawing when motion is disabled.
 * @param content Shell containing both playback presentations.
 */
@Composable
public fun PlaybackArtworkTransition(
    expanded: Boolean,
    reducedMotion: Boolean,
    content: @Composable () -> Unit,
) {
    SharedTransitionLayout {
        val transition = remember(this, expanded, reducedMotion) {
            if (reducedMotion) null else ArtworkTransition(this, expanded)
        }
        CompositionLocalProvider(LocalArtworkTransition provides transition, content = content)
    }
}

@Composable
internal fun Modifier.playbackCover(trackId: String, hero: Boolean): Modifier {
    val transition = LocalArtworkTransition.current ?: return this
    return with(transition.scope) {
        this@playbackCover.sharedElementWithCallerManagedVisibility(
            sharedContentState = rememberSharedContentState(trackId),
            visible = transition.expanded == hero,
            boundsTransform = { _, _ -> tween(200) },
        )
    }
}
