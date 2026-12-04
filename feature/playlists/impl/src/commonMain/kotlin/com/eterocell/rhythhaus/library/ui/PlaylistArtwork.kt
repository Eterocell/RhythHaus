package com.eterocell.rhythhaus.library.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.eterocell.rhythhaus.ui.ArtworkImage
import com.eterocell.rhythhaus.ui.ArtworkImageRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders a track's artwork, resolving bytes lazily by track ID when the track
 * does not carry embedded bytes.
 */
@Composable
internal fun PlaylistLazyArtworkImage(
    trackId: String?,
    eagerArtworkBytes: ByteArray?,
    contentDescription: String,
    role: ArtworkImageRole,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    artworkLoader: suspend (String) -> ByteArray?,
    fallback: @Composable () -> Unit,
) {
    // The loader lambda is recreated by most callers on every recomposition and
    // the eager bytes arrive as a new array; neither may reset resolved state
    // or restart the load. Only the track identity may do that.
    val currentLoader by rememberUpdatedState(artworkLoader)
    var resolvedBytes by remember(trackId) { mutableStateOf(eagerArtworkBytes) }
    LaunchedEffect(eagerArtworkBytes) {
        if (eagerArtworkBytes != null) resolvedBytes = eagerArtworkBytes
    }
    LaunchedEffect(trackId) {
        if (trackId != null && resolvedBytes == null) {
            resolvedBytes =
                // Dispatchers.IO is not part of the commonMain metadata for
                // this KMP module (it resolves to an internal declaration), so
                // the platform-neutral Default pool is used here. Artwork
                // loading is invoked off the composition thread either way.
                withContext(Dispatchers.Default) {
                    try {
                        currentLoader(trackId)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        null
                    }
                }
        }
    }
    ArtworkImage(
        artworkBytes = resolvedBytes,
        contentDescription = contentDescription,
        role = role,
        modifier = modifier,
        contentScale = contentScale,
        fallback = fallback,
    )
}
