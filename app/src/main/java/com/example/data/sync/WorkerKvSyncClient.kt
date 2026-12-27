package com.example.data.sync

import android.content.Context
import com.example.data.classroom.PersistentServerConfig
import com.example.data.classroom.ServerClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

data class WorkerSaveResult(
    val key: String,
    val updatedAtMs: Long
)

data class WorkerLoadResult(
    val key: String,
    val found: Boolean,
    val updatedAtMs: Long,
    val dataJson: String
)

class WorkerNotReadyException(message: String) : Exception(message)

class WorkerKvSyncClient(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val client = PersistentServerConfig.createResilientClient(
        connectTimeoutSec = 10L,
        readTimeoutSec = 14L,
        writeTimeoutSec = 14L
    )
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun resolveScopeKey(rawCardId: String): String {
        val clean = rawCardId.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }
        if (clean.length >= 4) {
            return "card_${sha256Hex("tablics:$clean").take(16)}"
        }
        val existing = prefs.getString(KEY_DEVICE_SCOPE, null)
        if (!existing.isNullOrBlank()) return existing
        val created = "dev_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        prefs.edit().putString(KEY_DEVICE_SCOPE, created).apply()
        return created
    }

    suspend fun saveState(
        scopeKey: String,
        dataJson: String,
        updatedAtMs: Long = ServerClock.nowMs()
    ): Result<WorkerSaveResult> = withContext(Dispatchers.IO) {
        try {
            val baseUrl = PersistentServerConfig.customServerBaseUrl()
            val bodyStr = buildSaveBody(scopeKey, dataJson, updatedAtMs)
            val req = Request.Builder()
                .url(baseUrl)
                .header("Content-Type", "application/json")
                .post(bodyStr.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val respText = resp.body?.string().orEmpty()
                parseSaveResponse(resp.code, resp.isSuccessful, respText, scopeKey, updatedAtMs)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loadState(scopeKey: String): Result<WorkerLoadResult> = withContext(Dispatchers.IO) {
        try {
            val baseUrl = PersistentServerConfig.customServerBaseUrl()
            val encodedKey = URLEncoder.encode(scopeKey, Charsets.UTF_8.name())
            val req = Request.Builder()
                .url("$baseUrl?key=$encodedKey")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val respText = resp.body?.string().orEmpty()
                parseLoadResponse(resp.code, resp.isSuccessful, respText, scopeKey)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val PREFS_NAME = "tablics_worker_sync_prefs"
        private const val KEY_DEVICE_SCOPE = "device_scope_key"

        internal fun buildSaveBody(scopeKey: String, dataJson: String, updatedAtMs: Long): String {
            val parsedData = JSONObject(dataJson)
            return JSONObject().apply {
                put("key", scopeKey)
                put("updatedAtMs", updatedAtMs)
                put("data", parsedData)
            }.toString()
        }

        internal fun parseSaveResponse(
            httpCode: Int,
            isSuccessful: Boolean,
            rawBody: String,
            fallbackKey: String,
            fallbackUpdatedAtMs: Long
        ): Result<WorkerSaveResult> {
            val trimmed = rawBody.trim()
            if (!trimmed.startsWith("{")) {
                return Result.failure(WorkerNotReadyException("Unexpected non-JSON response"))
            }
            return try {
                val json = JSONObject(trimmed)
                val serverTime = json.optLong("serverTimeMs", 0L)
                if (serverTime > 0L) ServerClock.syncFromServerTimeMs(serverTime)
                if (!isSuccessful || !json.optBoolean("ok", false)) {
                    val errMsg = json.optString("error", "HTTP $httpCode")
                    Result.failure(Exception(errMsg))
                } else {
                    Result.success(
                        WorkerSaveResult(
                            key = json.optString("key", fallbackKey),
                            updatedAtMs = json.optLong("updatedAtMs", fallbackUpdatedAtMs)
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(WorkerNotReadyException(e.message ?: "Invalid JSON"))
            }
        }

        internal fun parseLoadResponse(
            httpCode: Int,
            isSuccessful: Boolean,
            rawBody: String,
            fallbackKey: String
        ): Result<WorkerLoadResult> {
            val trimmed = rawBody.trim()
            if (!trimmed.startsWith("{")) {
                return Result.failure(WorkerNotReadyException("Unexpected non-JSON response"))
            }
            return try {
                val json = JSONObject(trimmed)
                val serverTime = json.optLong("serverTimeMs", 0L)
                if (serverTime > 0L) ServerClock.syncFromServerTimeMs(serverTime)
                if (!isSuccessful || !json.optBoolean("ok", false)) {
                    val errMsg = json.optString("error", "HTTP $httpCode")
                    Result.failure(Exception(errMsg))
                } else {
                    val found = json.optBoolean("found", false)
                    val dataObj = json.optJSONObject("data")
                    Result.success(
                        WorkerLoadResult(
                            key = json.optString("key", fallbackKey),
                            found = found && dataObj != null,
                            updatedAtMs = json.optLong("updatedAtMs", 0L),
                            dataJson = dataObj?.toString().orEmpty()
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(WorkerNotReadyException(e.message ?: "Invalid JSON"))
            }
        }

        private fun sha256Hex(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
