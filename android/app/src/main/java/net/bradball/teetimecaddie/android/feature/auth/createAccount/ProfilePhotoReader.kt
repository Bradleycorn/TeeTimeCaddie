package net.bradball.teetimecaddie.android.feature.auth.createAccount

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import androidx.core.graphics.scale

/**
 * Turns a photo the person picked into JPEG bytes small enough to upload.
 *
 * Exists so `ContentResolver` and `Bitmap` stay out of the ViewModel and out of the KMP SDK: the
 * SDK's `completeSignUp` takes bytes, deliberately knowing nothing about how a platform produces
 * them.
 *
 * A camera photo off a modern phone is several megabytes and thousands of pixels square, for an
 * image the app only ever draws at 88dp. Downscaling here keeps that off the wire and out of
 * storage.
 *
 * @param maxDimension The longest side of the result, in pixels. A smaller photo is not scaled up.
 * @param jpegQuality The JPEG quality of the result, from 0 to 100.
 */
class ProfilePhotoReader(
    private val context: Context,
    private val maxDimension: Int,
    private val jpegQuality: Int,
) {

    /**
     * Reads [uri] and returns it as a downscaled JPEG, or null if it could not be read.
     *
     * Null rather than an exception: a photo is optional, so a picture that won't decode should
     * cost the person their photo, not their sign-up.
     */
    suspend fun read(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeDownsampled(uri) ?: return@runCatching null
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
                bitmap.recycle()
                out.toByteArray()
            }
        }.getOrNull()
    }

    /**
     * Decodes [uri] at roughly [maxDimension], never larger than the source.
     *
     * Two passes: the first reads only the header for the dimensions, so the full image is never
     * held at full size. `inSampleSize` halves, so this lands within a factor of two of the target
     * and the result is then scaled exactly.
     */
    private fun decodeDownsampled(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }

        val sourceSize = max(bounds.outWidth, bounds.outHeight)
        if (sourceSize <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = generateSequence(1) { it * 2 }
                .first { sourceSize / it <= maxDimension * 2 }
        }

        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val decodedSize = max(decoded.width, decoded.height)
        if (decodedSize <= maxDimension) return decoded

        val scale = maxDimension.toFloat() / decodedSize
        val scaled = decoded.scale(
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
        )
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }
}
