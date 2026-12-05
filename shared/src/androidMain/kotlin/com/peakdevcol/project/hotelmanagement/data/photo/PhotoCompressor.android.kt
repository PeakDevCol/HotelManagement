package com.peakdevcol.project.hotelmanagement.data.photo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import com.peakdevcol.project.hotelmanagement.domain.model.PHOTO_MAX_SIDE_PIXELS
import com.peakdevcol.project.hotelmanagement.domain.repository.PhotoCompressor
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

internal actual fun photoCompressor(): PhotoCompressor = SteppedPhotoCompressor(AndroidPhotoCodec)

/** Android with its own Bitmap, and the EXIF of the camera to stand the photo up (V7). */
private object AndroidPhotoCodec : PhotoCodec<Bitmap> {
    // A camera photo can have 50 megapixels: it is read already halved as many times as fit, so it never fills the memory.
    override fun decode(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= PHOTO_MAX_SIDE_PIXELS) sample *= 2
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        return bitmap.rotatedBy(orientationOf(bytes))
    }

    override fun scaled(image: Bitmap, maxSide: Int): Bitmap {
        val factor = minOf(1.0, maxSide.toDouble() / max(image.width, image.height))
        if (factor >= 1.0) return image
        return Bitmap.createScaledBitmap(image, (image.width * factor).roundToInt().coerceAtLeast(1), (image.height * factor).roundToInt().coerceAtLeast(1), true)
    }

    override fun jpeg(image: Bitmap, quality: Int): ByteArray? {
        val output = ByteArrayOutputStream()
        return if (image.compress(Bitmap.CompressFormat.JPEG, quality, output)) output.toByteArray() else null
    }

    private fun orientationOf(bytes: ByteArray): Int =
        runCatching { ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
            .getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    private fun Bitmap.rotatedBy(orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return this
        }
        return Bitmap.createBitmap(this, 0, 0, width, height, Matrix().apply { postRotate(degrees) }, true)
    }
}
