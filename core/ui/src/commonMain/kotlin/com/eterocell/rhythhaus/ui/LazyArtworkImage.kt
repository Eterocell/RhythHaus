package com.eterocell.rhythhaus.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders track artwork, resolving bytes lazily by [trackId] when
 * [eagerArtworkBytes] is absent.
 */
@Composable
public fun LazyArtworkImage(
    trackId: String?,
    eagerArtworkBytes: ByteArray?,
    contentDescription: String,
    role: ArtworkImageRole,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    artworkLoader: suspend (String) -> ByteArray?,
    fallback: @Composable () -> Unit,
) {
    val currentLoader by rememberUpdatedState(artworkLoader)
    var resolvedBytes by remember(trackId) { mutableStateOf(eagerArtworkBytes) }
    LaunchedEffect(eagerArtworkBytes) {
        if (eagerArtworkBytes != null) resolvedBytes = eagerArtworkBytes
    }
    LaunchedEffect(trackId) {
        if (trackId != null && resolvedBytes == null) {
            resolvedBytes =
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
