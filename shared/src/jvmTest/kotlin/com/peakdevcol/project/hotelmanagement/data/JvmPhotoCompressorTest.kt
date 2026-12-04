package com.peakdevcol.project.hotelmanagement.data

import com.peakdevcol.project.hotelmanagement.data.photo.JvmPhotoCodec
import com.peakdevcol.project.hotelmanagement.data.photo.SteppedPhotoCompressor
import com.peakdevcol.project.hotelmanagement.domain.model.PHOTO_MAX_SIDE_PIXELS
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import kotlinx.coroutines.test.runTest
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Random
import javax.imageio.ImageIO
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** V7 on the desktop: what the photos of the tasks weigh once compressed with ImageIO. */
class JvmPhotoCompressorTest {
    private val compressor = SteppedPhotoCompressor(JvmPhotoCodec)

    @Test
    fun aTwelveMegapixelPhotoFullOfNoiseFitsInTwoHundredKilobytes() = runTest {
        val photo = encoded(noisyImage(4_032, 3_024), "jpg")

        val jpeg = compressor.compress(photo, maxBytes = 200 * 1_024).getOrThrow()

        val read = ImageIO.read(ByteArrayInputStream(jpeg))
        assertTrue(jpeg.size <= 200 * 1_024, "${jpeg.size} bytes")
        assertEquals(PHOTO_MAX_SIDE_PIXELS, max(read.width, read.height))
    }

    @Test
    fun aSmallPhotoKeepsItsSize() = runTest {
        val jpeg = compressor.compress(encoded(noisyImage(800, 600), "png"), maxBytes = 200 * 1_024).getOrThrow()

        val read = ImageIO.read(ByteArrayInputStream(jpeg))
        assertEquals(800 to 600, read.width to read.height)
    }

    @Test
    fun whatIsNotAPhotoIsRejected() = runTest {
        assertEquals(PhotoError.Unreadable, compressor.compress(byteArrayOf(1, 2, 3), maxBytes = 200 * 1_024).exceptionOrNull())
    }

    private fun noisyImage(width: Int, height: Int): BufferedImage {
        val random = Random(7)
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until height) for (x in 0 until width) {
            val base = (90 + 80 * Math.sin(x / 37.0) * Math.cos(y / 53.0)).toInt()
            fun channel(offset: Int) = (base + offset + (random.nextGaussian() * 28).toInt()).coerceIn(0, 255)
            image.setRGB(x, y, (channel(0) shl 16) or (channel(20) shl 8) or channel(-15))
        }
        return image
    }

    private fun encoded(image: BufferedImage, format: String): ByteArray =
        ByteArrayOutputStream().also { ImageIO.write(image, format, it) }.toByteArray()
}
