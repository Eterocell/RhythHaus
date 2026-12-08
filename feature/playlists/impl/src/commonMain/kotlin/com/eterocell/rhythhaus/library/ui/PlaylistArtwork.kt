package com.eterocell.rhythhaus.library.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.eterocell.rhythhaus.ui.ArtworkImageRole
import com.eterocell.rhythhaus.ui.LazyArtworkImage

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
    LazyArtworkImage(
        trackId = trackId,
        eagerArtworkBytes = eagerArtworkBytes,
        contentDescription = contentDescription,
        role = role,
        modifier = modifier,
        contentScale = contentScale,
        artworkLoader = artworkLoader,
        fallback = fallback,
    )
}
