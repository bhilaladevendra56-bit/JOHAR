package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ScreenshotCodec {
    private const val MAX_DIMENSION_PX = 480
    private const val MAX_BASE64_LENGTH = 135_000

    suspend fun encodeUriToBase64(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                } ?: throw IllegalArgumentException("चुनी गई छवि खोली नहीं जा सकी।")

                val rawWidth = boundsOpts.outWidth
                val rawHeight = boundsOpts.outHeight
                if (rawWidth <= 0 || rawHeight <= 0) {
                    throw IllegalArgumentException("अमान्य छवि फ़ाइल। कृपया दूसरा स्क्रीनशॉट चुनें।")
                }

                var sampleSize = 1
                while (max(rawWidth / sampleSize, rawHeight / sampleSize) > MAX_DIMENSION_PX * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: throw IllegalArgumentException("स्क्रीनशॉट पढ़ा नहीं जा सका।")

                val scaled = scaleDown(decoded, MAX_DIMENSION_PX)
                if (scaled !== decoded) decoded.recycle()

                var quality = 78
                var encoded = ""
                val out = ByteArrayOutputStream()
                while (quality >= 25) {
                    out.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    if (encoded.length <= MAX_BASE64_LENGTH) break
                    quality -= 12
                }
                scaled.recycle()

                if (encoded.length > MAX_BASE64_LENGTH) {
                    throw IllegalStateException("छवि का आकार बहुत बड़ा है। कृपया छोटा या क्रॉप किया हुआ स्क्रीनशॉट चुनें।")
                }
                encoded
            }
        }

    fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val largest = max(w, h)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = (w * ratio).roundToInt().coerceAtLeast(1)
        val newH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
