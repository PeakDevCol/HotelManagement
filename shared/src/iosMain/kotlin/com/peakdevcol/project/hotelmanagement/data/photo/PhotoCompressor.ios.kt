package com.peakdevcol.project.hotelmanagement.data.photo

import com.peakdevcol.project.hotelmanagement.domain.repository.PhotoCompressor
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.posix.memcpy
import kotlin.math.max
import kotlin.math.roundToInt

internal actual fun photoCompressor(): PhotoCompressor = SteppedPhotoCompressor(IosPhotoCodec)

/** iOS with UIKit: drawing the photo again stands it up, as the camera left it (V7). */
@OptIn(ExperimentalForeignApi::class)
private object IosPhotoCodec : PhotoCodec<UIImage> {
    override fun decode(bytes: ByteArray): UIImage? = UIImage(data = bytes.toNSData())

    // One point is one pixel, whatever the screen of the device: the photo keeps the size asked for.
    override fun scaled(image: UIImage, maxSide: Int): UIImage {
        val (width, height) = image.size.useContents { width to height }
        val factor = minOf(1.0, maxSide / max(width, height))
        val newWidth = (width * factor).roundToInt().coerceAtLeast(1).toDouble()
        val newHeight = (height * factor).roundToInt().coerceAtLeast(1).toDouble()
        val format = UIGraphicsImageRendererFormat.defaultFormat().apply {
            scale = 1.0
            opaque = true
        }
        val renderer = UIGraphicsImageRenderer(size = CGSizeMake(newWidth, newHeight), format = format)
        return renderer.imageWithActions { image.drawInRect(CGRectMake(0.0, 0.0, newWidth, newHeight)) }
    }

    override fun jpeg(image: UIImage, quality: Int): ByteArray? = UIImageJPEGRepresentation(image, quality / 100.0)?.toByteArray()
}

@OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
internal fun ByteArray.toNSData(): NSData = usePinned { pinned -> NSData.create(bytes = pinned.addressOf(0), length = size.toULong()) }

@OptIn(ExperimentalForeignApi::class)
internal fun NSData.toByteArray(): ByteArray {
    val result = ByteArray(length.toInt())
    if (result.isNotEmpty()) result.usePinned { pinned -> memcpy(pinned.addressOf(0), bytes, length) }
    return result
}
