package com.example.data.classroom

import com.example.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.Response
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

object ServerClock {
    private val offsetMs = AtomicLong(0L)

    fun nowMs(): Long = System.currentTimeMillis() + offsetMs.get()

    fun syncFromServerTimeMs(serverTimeMs: Long) {
        if (serverTimeMs > 1_600_000_000_000L) {
            offsetMs.set(serverTimeMs - System.currentTimeMillis())
        }
    }

    fun syncFromHttpDate(dateHeader: String?) {
        if (dateHeader.isNullOrBlank()) return
        val parsed = try {
            val fmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone("GMT")
            fmt.parse(dateHeader.trim())?.time ?: return
        } catch (_: Exception) {
            return
        }
        syncFromServerTimeMs(parsed)
    }

    internal fun resetForTest() {
        offsetMs.set(0L)
    }
}

object PersistentServerConfig {
    const val USER_AGENT = "TablicsAndroid/2.0"
    const val DEFAULT_WORKER_URL = "https://tablics.shamxalrasul.workers.dev"

    fun customServerBaseUrl(): String =
        BuildConfig.TABLICS_SERVER_URL.trim().trimEnd('/').ifBlank { DEFAULT_WORKER_URL }

    fun isCustomServerConfigured(): Boolean {
        val url = customServerBaseUrl()
        return url.startsWith("https://") || url.startsWith("http://")
    }

    fun createResilientClient(
        connectTimeoutSec: Long = 12L,
        readTimeoutSec: Long = 18L,
        writeTimeoutSec: Long = 18L
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
        .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
        .writeTimeout(writeTimeoutSec, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            val canRetryBody = req.method == "GET" || req.method == "PUT" || req.method == "HEAD"
            val maxAttempts = 3
            var attempt = 0
            var lastError: IOException? = null
            var response: Response? = null

            while (attempt < maxAttempts) {
                attempt++
                try {
                    response?.close()
                    val resp = chain.proceed(req)
                    ServerClock.syncFromHttpDate(resp.header("Date"))
                    val retryableCode = resp.code == 429 || resp.code == 502 || resp.code == 503 || resp.code == 504
                    val shouldRetry = attempt < maxAttempts && retryableCode && (canRetryBody || resp.code == 429 || resp.code == 503)
                    if (!shouldRetry) {
                        return@addInterceptor resp
                    }
                    response = resp
                } catch (e: IOException) {
                    lastError = e
                    if (attempt >= maxAttempts || !canRetryBody) throw e
                }
                val baseDelay = if (attempt == 1) 250L else 650L
                try {
                    Thread.sleep(baseDelay + Random.nextLong(50L, 200L))
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw lastError ?: IOException("Interrupted during retry")
                }
            }
            response ?: throw (lastError ?: IOException("Request failed after retries"))
        }
        .build()

    fun createSseClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", USER_AGENT)
                .build()
            chain.proceed(req)
        }
        .build()
}
