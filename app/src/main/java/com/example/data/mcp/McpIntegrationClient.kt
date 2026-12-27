package com.example.data.mcp

import com.example.data.classroom.PersistentServerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class SchoolEvent(
    val id: String = UUID.randomUUID().toString().replace("-", "").take(12),
    val title: String,
    val date: String, // YYYY-MM-DD (Asia/Baku)
    val startTime: String = "",
    val location: String = "",
    val description: String = "",
    val category: String = "event"
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title.trim())
        put("date", date.trim())
        put("startTime", startTime.trim())
        put("location", location.trim())
        put("description", description.trim())
        put("category", category.trim().ifBlank { "event" })
    }

    companion object {
        private val DATE_RE = Regex("^\\d{4}-\\d{2}-\\d{2}$")

        fun isValidDate(raw: String): Boolean = DATE_RE.matches(raw.trim())

        fun fromJson(obj: JSONObject): SchoolEvent? {
            val title = obj.optString("title", "").trim()
            val date = obj.optString("date", "").trim()
            if (title.isBlank() || !isValidDate(date)) return null
            return SchoolEvent(
                id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString().replace("-", "").take(12) },
                title = title,
                date = date,
                startTime = obj.optString("startTime", "").trim(),
                location = obj.optString("location", "").trim(),
                description = obj.optString("description", "").trim(),
                category = obj.optString("category", "event").trim().ifBlank { "event" }
            )
        }

        fun toJsonArray(events: List<SchoolEvent>): JSONArray = JSONArray().apply {
            events.forEach { put(it.toJson()) }
        }

        fun parseJsonArray(arr: JSONArray?): List<SchoolEvent> {
            if (arr == null) return emptyList()
            val out = mutableListOf<SchoolEvent>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                fromJson(obj)?.let { out.add(it) }
            }
            return out.sortedWith(compareBy({ it.date }, { it.startTime.ifBlank { "99:99" } }))
        }
    }
}

data class McpLinkCodeResult(
    val mcpUrl: String,
    val code: String,
    val expiresInSec: Int,
    val expiresAtMs: Long,
    val timezone: String
)

data class McpDirectTokenResult(
    val mcpUrl: String,
    val token: String,
    val tokenId: String,
    val prefix: String,
    val expiresAtMs: Long,
    val timezone: String
)

data class McpConnectedToken(
    val tokenId: String,
    val label: String,
    val prefix: String,
    val scope: String,
    val createdAtMs: Long,
    val expiresAtMs: Long
)

class McpIntegrationClient(
    private val baseUrlProvider: () -> String = { PersistentServerConfig.customServerBaseUrl() },
    private val client: OkHttpClient = defaultClient()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun mcpEndpointUrl(): String = "${baseUrlProvider().trim().trimEnd('/')}/mcp"

    suspend fun createLinkCode(
        cardId: String,
        password: String,
        label: String = "ChatGPT"
    ): Result<McpLinkCodeResult> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("cardId", normalizeCardId(cardId))
            put("password", password)
            put("label", label.trim().ifBlank { "ChatGPT" })
            put("mode", "link_code")
        }.toString()
        postJson("/api/mcp/link-code", body).mapCatching { json ->
            parseLinkCodeResponse(json).getOrThrow()
        }
    }

    suspend fun createDirectToken(
        cardId: String,
        password: String,
        label: String = "ChatGPT Token"
    ): Result<McpDirectTokenResult> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("cardId", normalizeCardId(cardId))
            put("password", password)
            put("label", label.trim().ifBlank { "ChatGPT Token" })
            put("mode", "token")
        }.toString()
        postJson("/api/mcp/link-code", body).mapCatching { json ->
            parseDirectTokenResponse(json).getOrThrow()
        }
    }

    suspend fun listTokens(
        cardId: String,
        password: String
    ): Result<List<McpConnectedToken>> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("cardId", normalizeCardId(cardId))
            put("password", password)
        }.toString()
        postJson("/api/mcp/tokens", body).mapCatching { json ->
            parseTokensListResponse(json).getOrThrow()
        }
    }

    suspend fun revokeTokens(
        cardId: String,
        password: String,
        tokenId: String? = null,
        revokeAll: Boolean = false
    ): Result<Int> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("cardId", normalizeCardId(cardId))
            put("password", password)
            put("revokeAll", revokeAll)
            if (!tokenId.isNullOrBlank()) put("tokenId", tokenId.trim())
        }.toString()
        postJson("/api/mcp/tokens/revoke", body).mapCatching { json ->
            if (!json.optBoolean("ok", false)) {
                throw Exception(json.optString("error", "Revoke failed"))
            }
            json.optInt("revokedCount", 0)
        }
    }

    private fun postJson(path: String, body: String): Result<JSONObject> {
        val url = "${baseUrlProvider().trim().trimEnd('/')}$path"
        val req = Request.Builder()
            .url(url)
            .post(body.toRequestBody(jsonMediaType))
            .build()
        return try {
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                val json = try {
                    if (text.isNotBlank()) JSONObject(text) else JSONObject()
                } catch (_: Exception) {
                    return Result.failure(Exception("HTTP ${resp.code}"))
                }
                if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                    val rawError = json.optString("error", "").trim()
                    val message = when {
                        resp.code == 404 && (rawError.isBlank() || rawError.equals("Not found", ignoreCase = true)) ->
                            "Endpoint $path is not available on the server (HTTP 404)"
                        rawError == "invalid_credentials" ->
                            "Invalid Card ID or password (HTTP ${resp.code})"
                        rawError.isNotBlank() -> rawError
                        else -> "HTTP ${resp.code}"
                    }
                    Result.failure(Exception(message))
                } else {
                    Result.success(json)
                }
            }
        } catch (e: IOException) {
            Result.failure(Exception(e.message ?: "Network error"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun normalizeCardId(raw: String): String =
            raw.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }

        fun parseLinkCodeResponse(json: JSONObject): Result<McpLinkCodeResult> {
            val code = json.optString("code", "").trim()
            if (!json.optBoolean("ok", false) || code.length != 6) {
                return Result.failure(Exception(json.optString("error", "Invalid link code response")))
            }
            return Result.success(
                McpLinkCodeResult(
                    mcpUrl = json.optString("mcpUrl", "${PersistentServerConfig.DEFAULT_WORKER_URL}/mcp"),
                    code = code,
                    expiresInSec = json.optInt("expiresInSec", 600),
                    expiresAtMs = json.optLong("expiresAtMs", 0L),
                    timezone = json.optString("timezone", "Asia/Baku")
                )
            )
        }

        fun parseDirectTokenResponse(json: JSONObject): Result<McpDirectTokenResult> {
            val token = json.optString("token", "").trim()
            if (!json.optBoolean("ok", false) || token.isBlank()) {
                return Result.failure(Exception(json.optString("error", "Invalid token response")))
            }
            return Result.success(
                McpDirectTokenResult(
                    mcpUrl = json.optString("mcpUrl", "${PersistentServerConfig.DEFAULT_WORKER_URL}/mcp"),
                    token = token,
                    tokenId = json.optString("tokenId", ""),
                    prefix = json.optString("prefix", ""),
                    expiresAtMs = json.optLong("expiresAtMs", 0L),
                    timezone = json.optString("timezone", "Asia/Baku")
                )
            )
        }

        fun parseTokensListResponse(json: JSONObject): Result<List<McpConnectedToken>> {
            if (!json.optBoolean("ok", false)) {
                return Result.failure(Exception(json.optString("error", "Failed to load tokens")))
            }
            val arr = json.optJSONArray("tokens") ?: JSONArray()
            val list = mutableListOf<McpConnectedToken>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    McpConnectedToken(
                        tokenId = obj.optString("tokenId", ""),
                        label = obj.optString("label", "ChatGPT"),
                        prefix = obj.optString("prefix", ""),
                        scope = obj.optString("scope", ""),
                        createdAtMs = obj.optLong("createdAtMs", 0L),
                        expiresAtMs = obj.optLong("expiresAtMs", 0L)
                    )
                )
            }
            return Result.success(list)
        }

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12L, TimeUnit.SECONDS)
            .readTimeout(18L, TimeUnit.SECONDS)
            .writeTimeout(18L, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", PersistentServerConfig.USER_AGENT)
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(req)
            }
            .build()
    }
}
