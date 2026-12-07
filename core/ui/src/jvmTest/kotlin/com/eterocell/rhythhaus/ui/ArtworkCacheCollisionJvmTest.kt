package com.eterocell.rhythhaus.ui

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking

class ArtworkCacheCollisionJvmTest {
    @Test
    fun distinctCoversWithCollidingLegacyKeysDecodeToTheirOwnPixels() =
        runBlocking {
            val firstColor = 0xff1f0040.toInt()
            val secondColor = 0xff000140.toInt()
            val first = bmp(firstColor)
            val second = bmp(secondColor)
            // In the BMP pixel's BGR bytes, +1 green and -31 red cancel in the
            // old hash.
            assertEquals(first.size, second.size)
            assertEquals(first.contentHashCode(), second.contentHashCode())
            val context = PlatformContext.INSTANCE
            val loader = ImageLoader.Builder(context).diskCache(null).build()
            try {
                suspend fun load(bytes: ByteArray): Int {
                    val request =
                        ImageRequest.Builder(context)
                            .data(bytes)
                            .memoryCacheKey(
                                artworkMemoryCacheKey(
                                    bytes, ArtworkImageRole.Thumbnail))
                            .build()
                    return assertIs<SuccessResult>(loader.execute(request))
                        .image
                        .toBitmap()
                        .getColor(0, 0)
                }

                assertEquals(firstColor, load(first))
                assertEquals(secondColor, load(second))
            } finally {
                loader.shutdown()
            }
        }

    private fun bmp(color: Int): ByteArray =
        ByteArrayOutputStream().use { output ->
            val image = BufferedImage(1, 1, BufferedImage.TYPE_3BYTE_BGR)
            image.setRGB(0, 0, color)
            check(ImageIO.write(image, "bmp", output))
            output.toByteArray()
        }
}
