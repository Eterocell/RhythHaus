package com.eterocell.rhythhaus.library.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.eterocell.rhythhaus.library.TrackArtwork
import com.eterocell.rhythhaus.ui.ArtworkImage
import com.eterocell.rhythhaus.ui.ArtworkImageRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal sealed interface TrackArtworkLoadState {
    data object Loading : TrackArtworkLoadState

    data class Available(val bytes: ByteArray) : TrackArtworkLoadState

    data object Unavailable : TrackArtworkLoadState
}

internal fun initialTrackArtworkLoadState(
    trackId: String?,
    eagerArtworkBytes: ByteArray?,
): TrackArtworkLoadState =
    when {
        eagerArtworkBytes != null ->
            TrackArtworkLoadState.Available(eagerArtworkBytes)
        trackId != null -> TrackArtworkLoadState.Loading
        else -> TrackArtworkLoadState.Unavailable
    }

internal suspend fun loadTrackArtworkState(
    trackId: String,
    artworkLoader: suspend (String) -> TrackArtwork?,
): TrackArtworkLoadState =
    try {
        artworkLoader(trackId)?.bytes?.let(TrackArtworkLoadState::Available)
            ?: TrackArtworkLoadState.Unavailable
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        TrackArtworkLoadState.Unavailable
    }

@Composable
internal fun rememberLazyTrackArtworkState(
    trackId: String?,
    eagerArtworkBytes: ByteArray?,
    artworkLoader: suspend (String) -> ByteArray?,
): State<TrackArtworkLoadState> {
    val currentLoader by rememberUpdatedState(artworkLoader)
    val state =
        remember(trackId, eagerArtworkBytes) {
            mutableStateOf(
                initialTrackArtworkLoadState(trackId, eagerArtworkBytes))
        }
    LaunchedEffect(trackId, eagerArtworkBytes) {
        if (trackId != null && eagerArtworkBytes == null) {
            state.value =
                withContext(Dispatchers.Default) {
                    loadTrackArtworkState(trackId) { id ->
                        currentLoader(id)?.let { bytes ->
                            TrackArtwork(bytes = bytes, mimeType = null)
                        }
                    }
                }
        }
    }
    return state
}

@Composable
internal fun LazyTrackArtworkImage(
    trackId: String?,
    eagerArtworkBytes: ByteArray?,
    contentDescription: String,
    role: ArtworkImageRole,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    artworkLoader: suspend (String) -> ByteArray?,
    fallback: @Composable () -> Unit,
) {
    val artworkState =
        rememberLazyTrackArtworkState(
                trackId = trackId,
                eagerArtworkBytes = eagerArtworkBytes,
                artworkLoader = artworkLoader,
            )
            .value
    val artworkBytes = (artworkState as? TrackArtworkLoadState.Available)?.bytes
    ArtworkImage(
        artworkBytes = artworkBytes,
        contentDescription = contentDescription,
        role = role,
        modifier = modifier,
        contentScale = contentScale,
        fallback = fallback,
    )
}
