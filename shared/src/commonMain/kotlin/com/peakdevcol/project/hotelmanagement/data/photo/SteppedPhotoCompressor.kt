package com.peakdevcol.project.hotelmanagement.data.photo

import com.peakdevcol.project.hotelmanagement.domain.model.PHOTO_MAX_SIDE_PIXELS
import com.peakdevcol.project.hotelmanagement.domain.model.PhotoError
import com.peakdevcol.project.hotelmanagement.domain.repository.PhotoCompressor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What each system does with an image of type [T]: read it upright, make it smaller and write it as a JPEG. */
internal interface PhotoCodec<T> {
    /** Null when the bytes are not an image the system reads. */
    fun decode(bytes: ByteArray): T?

    /** The same image with its longest side at most [maxSide] pixels; unchanged if it is already smaller. */
    fun scaled(image: T, maxSide: Int): T

    /** [quality] goes from 0 to 100. */
    fun jpeg(image: T, quality: Int): ByteArray?
}

/**
 * V7: tries the longest side from 1,600 pixels down and, for each, a lower JPEG quality, until the
 * photo fits. In the tests of V7 every photo fit at 1,600 pixels, the hardest at a quality of 55.
 */
internal class SteppedPhotoCompressor<T>(private val codec: PhotoCodec<T>) : PhotoCompressor {
    override suspend fun compress(image: ByteArray, maxBytes: Int): Result<ByteArray> = withContext(Dispatchers.Default) {
        try {
            val decoded = codec.decode(image) ?: return@withContext Result.failure(PhotoError.Unreadable)
            for (side in SIDES) {
                val scaled = codec.scaled(decoded, side)
                for (quality in QUALITIES) {
                    val jpeg = codec.jpeg(scaled, quality) ?: return@withContext Result.failure(PhotoError.Unreadable)
                    if (jpeg.size <= maxBytes) return@withContext Result.success(jpeg)
                }
            }
            Result.failure(PhotoError.Unreadable)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(PhotoError.Unreadable)
        }
    }

    private companion object {
        val SIDES = listOf(PHOTO_MAX_SIDE_PIXELS, 1_280, 1_024, 800, 640)
        val QUALITIES = listOf(85, 75, 65, 55, 45)
    }
}

/** The compressor of the system the app runs on (decision 9A of M14: without libraries). */
internal expect fun photoCompressor(): PhotoCompressor
