package com.peakdevcol.project.hotelmanagement.data.photo

import com.peakdevcol.project.hotelmanagement.domain.repository.PhotoCompressor
import java.awt.Color
import java.awt.Image
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import kotlin.math.max
import kotlin.math.roundToInt

internal actual fun photoCompressor(): PhotoCompressor = SteppedPhotoCompressor(JvmPhotoCodec)

/** The desktop reads JPG and PNG with ImageIO, which comes with Java. */
internal object JvmPhotoCodec : PhotoCodec<BufferedImage> {
    override fun decode(bytes: ByteArray): BufferedImage? = ImageIO.read(ByteArrayInputStream(bytes))

    // Averaging areas, as in the measures of V7: a large reduction keeps neither the noise nor the
    // jagged edges of a bilinear one. Drawn on white, so the transparent parts of a PNG do not turn black.
    override fun scaled(image: BufferedImage, maxSide: Int): BufferedImage {
        val factor = minOf(1.0, maxSide.toDouble() / max(image.width, image.height))
        val width = (image.width * factor).roundToInt().coerceAtLeast(1)
        val height = (image.height * factor).roundToInt().coerceAtLeast(1)
        val source = if (factor < 1.0) image.getScaledInstance(width, height, Image.SCALE_AREA_AVERAGING) else image
        val result = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val graphics = result.createGraphics()
        graphics.color = Color.WHITE
        graphics.fillRect(0, 0, width, height)
        graphics.drawImage(source, 0, 0, null)
        graphics.dispose()
        return result
    }

    override fun jpeg(image: BufferedImage, quality: Int): ByteArray? {
        val writer = ImageIO.getImageWritersByFormatName("jpeg").asSequence().firstOrNull() ?: return null
        val parameters = writer.defaultWriteParam.apply {
            compressionMode = ImageWriteParam.MODE_EXPLICIT
            compressionQuality = quality / 100f
        }
        val output = ByteArrayOutputStream()
        ImageIO.createImageOutputStream(output).use { stream ->
            writer.output = stream
            writer.write(null, IIOImage(image, null, null), parameters)
        }
        writer.dispose()
        return output.toByteArray()
    }
}
