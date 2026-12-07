package com.eterocell.rhythhaus.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade

/**
 * Visual role used to keep artwork cache entries distinct by presentation size.
 */
public enum class ArtworkImageRole(
    internal val keySuffix: String,
) {
    Thumbnail("thumbnail"),
    Card("card"),
    Hero("hero")
}

internal fun artworkMemoryCacheKey(
    bytes: ByteArray,
    role: ArtworkImageRole
): String = "artwork:${role.keySuffix}:${artworkSha256(bytes).toHexString()}"

internal expect fun artworkSha256(bytes: ByteArray): ByteArray

/** Renders artwork bytes with the existing cache and fallback behavior. */
@Composable
public fun ArtworkImage(
    artworkBytes: ByteArray?,
    contentDescription: String,
    role: ArtworkImageRole,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable () -> Unit
): Unit {
    if (artworkBytes == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            fallback()
        }
        return
    }
    val platformContext = LocalPlatformContext.current
    val cacheKey =
        remember(artworkBytes, role) {
            artworkMemoryCacheKey(artworkBytes, role)
        }
    val request =
        remember(artworkBytes, cacheKey, platformContext) {
            ImageRequest.Builder(platformContext)
                .data(artworkBytes)
                .memoryCacheKey(cacheKey)
                .diskCacheKey(cacheKey)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .crossfade(false)
                .build()
        }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        error = {
            Box(
                modifier = Modifier.matchParentSize(),
                contentAlignment = Alignment.Center) {
                    fallback()
                }
        },
    )
}
