package com.example.data.classroom

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

object MemeImageHelper {

    private const val MAX_DIM_PX = 720
    private const val MAX_BASE64_LEN = 220_000
    private const val REST_BASE_URL = "https://api.restful-api.dev/objects"

    private val bitmapCache = object : LruCache<String, Bitmap>(28) {}

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun compressUriToBase64(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            val maxSide = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSide / sampleSize > MAX_DIM_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val scaled = scaleDownIfNeeded(decoded, MAX_DIM_PX)
            if (scaled !== decoded) decoded.recycle()

            val baos = ByteArrayOutputStream()
            for (quality in listOf(72, 58, 45, 35)) {
                baos.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (b64.length <= MAX_BASE64_LEN) {
                    return@withContext b64
                }
            }
            val finalB64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            if (finalB4SizeValid(finalB64)) finalB64 else null
        } catch (_: Exception) {
            null
        }
    }

    private fun finalB4SizeValid(b64: String): Boolean = b64.length <= 320_000

    fun cacheBase64Locally(context: Context, cacheKey: String, base64: String) {
        try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return
            bitmapCache.put(cacheKey, bmp)
            val dir = File(context.cacheDir, "meme_cache").apply { mkdirs() }
            File(dir, "${cacheKey.filter { it.isLetterOrDigit() || it == '_' || it == '-' }}.jpg")
                .writeBytes(bytes)
        } catch (_: Exception) {
        }
    }

    suspend fun loadMemeBitmap(
        context: Context,
        cacheKey: String,
        inlineBase64: String?,
        imageObjectId: String?
    ): Bitmap? {
        bitmapCache.get(cacheKey)?.let { return it }

        if (!inlineBase64.isNullOrBlank()) {
            return decodeBase64(inlineBase64, cacheKey)
        }

        val cleanKey = cacheKey.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
        val diskFile = File(File(context.cacheDir, "meme_cache"), "$cleanKey.jpg")
        if (diskFile.exists() && diskFile.length() > 0L) {
            val diskBmp = withContext(Dispatchers.IO) {
                try {
                    BitmapFactory.decodeFile(diskFile.absolutePath)
                } catch (_: Exception) {
                    null
                }
            }
            if (diskBmp != null) {
                bitmapCache.put(cacheKey, diskBmp)
                return diskBmp
            }
        }

        val objId = imageObjectId?.trim().orEmpty()
        if (objId.isBlank()) return null

        return withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder().url("$REST_BASE_URL/$objId").get().build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null
                    val body = resp.body?.string().orEmpty()
                    val data = JSONObject(body).optJSONObject("data") ?: return@withContext null
                    val b64 = data.optString("imageBase64", "")
                    if (b64.isBlank()) return@withContext null
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
                    bitmapCache.put(cacheKey, bmp)
                    try {
                        diskFile.parentFile?.mkdirs()
                        diskFile.writeBytes(bytes)
                    } catch (_: Exception) {
                    }
                    bmp
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun decodeBase64(base64: String, cacheKey: String): Bitmap? {
        bitmapCache.get(cacheKey)?.let { return it }
        return withContext(Dispatchers.Default) {
            try {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp != null) {
                    bitmapCache.put(cacheKey, bmp)
                }
                bmp
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / max(w, h).toFloat()
        val newW = (w * ratio).roundToInt().coerceAtLeast(1)
        val newH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
