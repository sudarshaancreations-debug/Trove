package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compresses picked meal photos (via Android Photo Picker) into compact JPEG Base64 strings
 * safely under Firestore document bounds, with an in-memory LRU decode cache for smooth scrolling.
 */
object TastePhotoHelper {

    private const val MAX_DIM_PX = 640
    private const val MAX_BASE64_CHARS = 140_000

    private val decodeCache = object : LruCache<Int, Bitmap>(24) {}

    suspend fun encodeUriToCompactBase64(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                // First pass: bounds check
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                var sampleSize = 1
                val longest = max(bounds.outWidth, bounds.outHeight)
                while (longest / sampleSize > MAX_DIM_PX * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext null

                val scale = (MAX_DIM_PX.toFloat() / max(raw.width, raw.height).toFloat()).coerceAtMost(1f)
                val resized = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        raw,
                        (raw.width * scale).roundToInt().coerceAtLeast(1),
                        (raw.height * scale).roundToInt().coerceAtLeast(1),
                        true
                    ).also { if (it !== raw) raw.recycle() }
                } else {
                    raw
                }

                val qualities = listOf(76, 62, 48, 36)
                var encoded: String? = null
                for (q in qualities) {
                    val baos = ByteArrayOutputStream()
                    resized.compress(Bitmap.CompressFormat.JPEG, q, baos)
                    val candidate = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    if (candidate.length <= MAX_BASE64_CHARS) {
                        encoded = candidate
                        break
                    }
                }
                resized.recycle()
                encoded
            } catch (_: Exception) {
                null
            }
        }

    fun decodeBase64Bitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        val key = base64.hashCode()
        decodeCache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bmp != null) decodeCache.put(key, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }
}
