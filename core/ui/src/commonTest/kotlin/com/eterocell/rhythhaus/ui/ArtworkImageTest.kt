package com.eterocell.rhythhaus.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ArtworkImageTest {
    @Test
    fun equalArtworkReusesKeysOnlyWithinTheSameRole() {
        val bytes = byteArrayOf(1, 2, 3, 4)

        val thumbnailKey =
            artworkMemoryCacheKey(bytes, ArtworkImageRole.Thumbnail)
        val heroKey = artworkMemoryCacheKey(bytes, ArtworkImageRole.Hero)

        assertNotEquals(thumbnailKey, heroKey)
        assertEquals(
            thumbnailKey,
            artworkMemoryCacheKey(bytes.copyOf(), ArtworkImageRole.Thumbnail))
    }

    @Test
    fun emptyArtworkHasItsOwnCacheEntry() {
        assertNotEquals(
            artworkMemoryCacheKey(byteArrayOf(), ArtworkImageRole.Thumbnail),
            artworkMemoryCacheKey(byteArrayOf(0), ArtworkImageRole.Thumbnail),
        )
    }
}
