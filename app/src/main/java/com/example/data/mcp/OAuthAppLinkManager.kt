package com.example.data.mcp

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.data.classroom.PersistentServerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.security.KeyStore
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class OAuthAuthorizationRequest(
    val authorizeOrigin: String,
    val clientId: String,
    val redirectUri: String,
    val redirectHost: String,
    val codeChallenge: String,
    val codeChallengeMethod: String,
    val state: String,
    val scopes: List<String>,
    val scopeRaw: String,
    val resource: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val expiresAtMs: Long = createdAtMs + SESSION_TTL_MS
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean = nowMs >= expiresAtMs

    fun remainingSeconds(nowMs: Long = System.currentTimeMillis()): Long =
        ((expiresAtMs - nowMs).coerceAtLeast(0L)) / 1000L

    companion object {
        const val SESSION_TTL_MS = 10L * 60L * 1000L // 10 minutes
    }
}

data class OAuthSessionInfo(
    val clientName: String,
    val scopes: List<String>,
    val scopeRaw: String,
    val sessionId: String? = null,
    val csrfToken: String? = null,
    val csrfFieldName: String = "csrf_token"
)

sealed class OAuthParseResult {
    data class Valid(val request: OAuthAuthorizationRequest) : OAuthParseResult()
    data class Invalid(val reason: String) : OAuthParseResult()
}

sealed class OAuthCallbackResult {
    data class Approved(val redirectUrl: String) : OAuthCallbackResult()
    data class Denied(val redirectUrl: String) : OAuthCallbackResult()
    data class Error(
        val message: String,
        val httpCode: Int = 0,
        val updatedSessionId: String? = null,
        val updatedCsrfToken: String? = null,
        val updatedCsrfFieldName: String? = null
    ) : OAuthCallbackResult()
}

object OAuthAppLinkParser {
    const val AUTHORIZE_PATH = "/oauth/authorize"
    private val PKCE_CHALLENGE_RE = Regex("^[A-Za-z0-9_-]{43,128}$")
    private val CLIENT_ID_RE = Regex("^[A-Za-z0-9_.-]{3,128}$")
    private val FORBIDDEN_TOKEN_KEYS = setOf("access_token", "refresh_token", "id_token", "token")
    private val ALLOWED_SCOPES = listOf("schedule:read", "homework:read", "events:read", "profile:read")

    fun parseUri(
        uri: Uri?,
        expectedBaseUrl: String = PersistentServerConfig.customServerBaseUrl(),
        nowMs: Long = System.currentTimeMillis()
    ): OAuthParseResult {
        if (uri == null) return OAuthParseResult.Invalid("Empty authorization link.")
        return parseUrlString(uri.toString(), expectedBaseUrl, nowMs)
    }

    fun parseUrlString(
        rawUrl: String?,
        expectedBaseUrl: String = PersistentServerConfig.customServerBaseUrl(),
        nowMs: Long = System.currentTimeMillis()
    ): OAuthParseResult {
        if (rawUrl.isNullOrBlank()) return OAuthParseResult.Invalid("Empty authorization link.")
        val parsed = try {
            URI(rawUrl.trim())
        } catch (_: Exception) {
            return OAuthParseResult.Invalid("Malformed authorization link.")
        }
        val expected = try {
            URI(expectedBaseUrl.trim().trimEnd('/'))
        } catch (_: Exception) {
            return OAuthParseResult.Invalid("Invalid server configuration.")
        }

        val scheme = parsed.scheme?.lowercase(Locale.US).orEmpty()
        if (scheme != "https") {
            return OAuthParseResult.Invalid("Authorization link must use HTTPS.")
        }
        val host = parsed.host?.lowercase(Locale.US).orEmpty()
        val expectedHost = expected.host?.lowercase(Locale.US).orEmpty()
        if (host.isBlank() || host != expectedHost) {
            return OAuthParseResult.Invalid("Authorization link host is not trusted.")
        }
        val path = (parsed.rawPath ?: "").trimEnd('/')
        if (path != AUTHORIZE_PATH) {
            return OAuthParseResult.Invalid("Unsupported authorization path.")
        }

        val fragment = parsed.rawFragment.orEmpty().lowercase(Locale.US)
        if (FORBIDDEN_TOKEN_KEYS.any { fragment.contains("$it=") }) {
            return OAuthParseResult.Invalid("Tokens are not allowed in authorization links.")
        }

        val parsedQuery = parseQueryParamsChecked(parsed.rawQuery)
            ?: return OAuthParseResult.Invalid("Malformed authorization query parameters.")
        val (params, duplicates) = parsedQuery
        val singleValueKeys = setOf(
            "response_type", "client_id", "redirect_uri",
            "code_challenge", "code_challenge_method", "state", "resource", "code"
        )
        if (duplicates.any { it in singleValueKeys }) {
            return OAuthParseResult.Invalid("Duplicate OAuth parameters are not allowed.")
        }
        if (FORBIDDEN_TOKEN_KEYS.any { params.containsKey(it) } || params.containsKey("code")) {
            return OAuthParseResult.Invalid("Direct tokens or codes are not allowed in authorization links.")
        }

        val responseType = params["response_type"].orEmpty().trim()
        if (responseType != "code") {
            return OAuthParseResult.Invalid("Only OAuth authorization code flow (response_type=code) is supported.")
        }
        val clientId = params["client_id"].orEmpty().trim()
        if (!CLIENT_ID_RE.matches(clientId)) {
            return OAuthParseResult.Invalid("Missing or invalid client_id.")
        }
        val redirectUri = params["redirect_uri"].orEmpty().trim()
        val redirectParsed = parseAllowedRedirectUri(redirectUri)
            ?: return OAuthParseResult.Invalid("Invalid or unsafe redirect_uri.")

        val codeChallengeMethod = params["code_challenge_method"].orEmpty().trim()
        val codeChallenge = params["code_challenge"].orEmpty().trim()
        if (codeChallengeMethod != "S256" || !PKCE_CHALLENGE_RE.matches(codeChallenge)) {
            return OAuthParseResult.Invalid("Valid PKCE S256 code_challenge is required.")
        }

        val state = params["state"].orEmpty()
        if (state.length > 512) {
            return OAuthParseResult.Invalid("OAuth state parameter is too long.")
        }

        val rawResource = params["resource"]?.trim()?.takeIf { it.isNotEmpty() }
        val resource = if (rawResource != null) {
            if (rawResource.length > 512 || parseAllowedRedirectUri(rawResource) == null) {
                return OAuthParseResult.Invalid("Invalid or unsafe resource parameter.")
            }
            rawResource
        } else {
            null
        }

        val scopes = normalizeScopes(params["scope"].orEmpty())
        val origin = "${expected.scheme}://${expected.host}${if (expected.port != -1) ":${expected.port}" else ""}"

        return OAuthParseResult.Valid(
            OAuthAuthorizationRequest(
                authorizeOrigin = origin,
                clientId = clientId,
                redirectUri = redirectUri,
                redirectHost = redirectParsed.host.orEmpty(),
                codeChallenge = codeChallenge,
                codeChallengeMethod = codeChallengeMethod,
                state = state,
                scopes = scopes,
                scopeRaw = scopes.joinToString(" "),
                resource = resource,
                createdAtMs = nowMs,
                expiresAtMs = nowMs + OAuthAuthorizationRequest.SESSION_TTL_MS
            )
        )
    }

    fun isOAuthAppLink(
        uri: Uri?,
        expectedBaseUrl: String = PersistentServerConfig.customServerBaseUrl()
    ): Boolean {
        if (uri == null) return false
        val expectedHost = try {
            URI(expectedBaseUrl.trim()).host?.lowercase(Locale.US)
        } catch (_: Exception) {
            null
        } ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            uri.host.equals(expectedHost, ignoreCase = true) &&
            (uri.path ?: "").trimEnd('/') == AUTHORIZE_PATH
    }

    fun parseAllowedRedirectUri(raw: String): URI? {
        if (raw.isBlank() || raw.length > 2048) return null
        if (raw.any { it.code < 0x20 || it.code == 0x7F }) return null
        val u = try {
            URI(raw)
        } catch (_: Exception) {
            return null
        }
        if (!u.rawUserInfo.isNullOrEmpty()) return null
        val scheme = u.scheme?.lowercase(Locale.US).orEmpty()
        val host = u.host?.lowercase(Locale.US).orEmpty()
        return when {
            scheme == "https" && host.isNotBlank() -> u
            scheme == "http" && (host == "localhost" || host == "127.0.0.1") -> u
            else -> null
        }
    }

    fun validateCallbackUrl(
        locationHeader: String?,
        request: OAuthAuthorizationRequest,
        expectCode: Boolean
    ): OAuthCallbackResult {
        if (locationHeader.isNullOrBlank()) {
            return OAuthCallbackResult.Error("Server did not return a redirect location.")
        }
        val target = parseAllowedRedirectUri(locationHeader.trim())
            ?: return OAuthCallbackResult.Error("Server returned an unsafe redirect URL.")
        val expected = parseAllowedRedirectUri(request.redirectUri)
            ?: return OAuthCallbackResult.Error("Invalid registered redirect URL.")

        val sameOriginAndPath =
            target.scheme.equals(expected.scheme, ignoreCase = true) &&
                target.host.equals(expected.host, ignoreCase = true) &&
                effectivePort(target) == effectivePort(expected) &&
                (target.rawPath ?: "") == (expected.rawPath ?: "")
        if (!sameOriginAndPath) {
            return OAuthCallbackResult.Error("Redirect URL does not match requested destination.")
        }

        val fragment = target.rawFragment.orEmpty().lowercase(Locale.US)
        if (FORBIDDEN_TOKEN_KEYS.any { fragment.contains("$it=") }) {
            return OAuthCallbackResult.Error("Blocked unexpected token in redirect URL.")
        }

        val parsedCbQuery = parseQueryParamsChecked(target.rawQuery)
            ?: return OAuthCallbackResult.Error("Malformed redirect query parameters.")
        val params = parsedCbQuery.first
        if (FORBIDDEN_TOKEN_KEYS.any { params.containsKey(it) }) {
            return OAuthCallbackResult.Error("Blocked unexpected token in redirect URL.")
        }

        if (request.state.isNotEmpty()) {
            val returnedState = params["state"].orEmpty()
            val match = MessageDigest.isEqual(
                returnedState.toByteArray(Charsets.UTF_8),
                request.state.toByteArray(Charsets.UTF_8)
            )
            if (!match) {
                return OAuthCallbackResult.Error("OAuth state verification failed.")
            }
        }

        return if (expectCode) {
            val err = params["error"]
            if (!err.isNullOrBlank()) {
                OAuthCallbackResult.Error(params["error_description"] ?: "Authorization error: $err")
            } else {
                val code = params["code"].orEmpty().trim()
                if (code.length < 8) {
                    OAuthCallbackResult.Error("Missing authorization code in server response.")
                } else {
                    OAuthCallbackResult.Approved(target.toString())
                }
            }
        } else {
            val err = params["error"].orEmpty()
            if (err == "access_denied") {
                OAuthCallbackResult.Denied(target.toString())
            } else {
                OAuthCallbackResult.Denied(buildDenyFallbackUrl(request))
            }
        }
    }

    fun buildDenyFallbackUrl(request: OAuthAuthorizationRequest): String {
        val base = request.redirectUri
        val sep = if (base.contains("?")) "&" else "?"
        val sb = StringBuilder(base).append(sep).append("error=access_denied")
        if (request.state.isNotEmpty()) {
            sb.append("&state=").append(URLEncoder.encode(request.state, "UTF-8"))
        }
        return sb.toString()
    }

    fun normalizeScopes(raw: String): List<String> {
        val requested = raw.split(Regex("\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        val filtered = requested.filter { it in ALLOWED_SCOPES }.distinct()
        return if (filtered.isNotEmpty()) filtered else listOf("schedule:read", "homework:read", "events:read")
    }

    private fun effectivePort(uri: URI): Int {
        if (uri.port != -1) return uri.port
        return if (uri.scheme.equals("https", ignoreCase = true)) 443 else 80
    }

    private fun parseQueryParamsChecked(rawQuery: String?): Pair<Map<String, String>, Set<String>>? {
        if (rawQuery.isNullOrBlank()) return emptyMap<String, String>() to emptySet()
        val out = linkedMapOf<String, String>()
        val duplicates = mutableSetOf<String>()
        return try {
            for (pair in rawQuery.split("&")) {
                if (pair.isBlank()) continue
                val idx = pair.indexOf('=')
                val key = if (idx >= 0) pair.substring(0, idx) else pair
                val value = if (idx >= 0) pair.substring(idx + 1) else ""
                val decodedKey = java.net.URLDecoder.decode(key, "UTF-8")
                val decodedVal = java.net.URLDecoder.decode(value, "UTF-8")
                if (out.containsKey(decodedKey)) duplicates.add(decodedKey)
                out[decodedKey] = decodedVal
            }
            out to duplicates
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}

class OAuthAuthorizeClient(
    private val client: OkHttpClient = defaultNoRedirectClient()
) {
    suspend fun fetchSessionInfo(request: OAuthAuthorizationRequest): Result<OAuthSessionInfo> =
        withContext(Dispatchers.IO) {
            if (request.isExpired()) {
                return@withContext Result.failure(Exception("Authorization session expired."))
            }
            val baseHttpUrl = "${request.authorizeOrigin}${OAuthAppLinkParser.AUTHORIZE_PATH}".toHttpUrlOrNull()
                ?: return@withContext Result.failure(Exception("Invalid authorization endpoint URL."))

            val url = baseHttpUrl.newBuilder()
                .addQueryParameter("response_type", "code")
                .addQueryParameter("client_id", request.clientId)
                .addQueryParameter("redirect_uri", request.redirectUri)
                .addQueryParameter("code_challenge", request.codeChallenge)
                .addQueryParameter("code_challenge_method", request.codeChallengeMethod)
                .apply {
                    if (request.state.isNotEmpty()) addQueryParameter("state", request.state)
                    if (request.scopeRaw.isNotEmpty()) addQueryParameter("scope", request.scopeRaw)
                    if (!request.resource.isNullOrBlank()) addQueryParameter("resource", request.resource)
                }
                .build()

            val httpReq = Request.Builder()
                .url(url)
                .header("Accept", "text/html, application/json")
                .get()
                .build()

            try {
                client.newCall(httpReq).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val serverMsg = extractHtmlError(body)
                            ?: "Authorization request rejected (HTTP ${resp.code})."
                        return@withContext Result.failure(Exception(serverMsg))
                    }
                    Result.success(parseConsentHtml(body, request))
                }
            } catch (e: IOException) {
                Result.failure(Exception(e.message ?: "Network error"))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun submitDecision(
        request: OAuthAuthorizationRequest,
        approve: Boolean,
        identifier: String = "",
        password: String = "",
        sessionId: String? = null,
        csrfToken: String? = null,
        csrfFieldName: String = "csrf_token"
    ): OAuthCallbackResult = withContext(Dispatchers.IO) {
        if (request.isExpired()) {
            return@withContext OAuthCallbackResult.Error("Authorization session expired.")
        }
        val cleanSessionId = sessionId?.trim().orEmpty()
        val cleanCsrfToken = csrfToken?.trim().orEmpty()
        if (cleanSessionId.isEmpty() || cleanCsrfToken.isEmpty()) {
            return@withContext OAuthCallbackResult.Error(
                "OAuth session is invalid or missing. Please restart authorization."
            )
        }
        val endpoint = "${request.authorizeOrigin}${OAuthAppLinkParser.AUTHORIZE_PATH}"
        val safeCsrfField = if (csrfFieldName == "csrf") "csrf" else "csrf_token"
        val formBuilder = FormBody.Builder()
            .add("action", if (approve) "approve" else "deny")
            .add("session", cleanSessionId)
            .add(safeCsrfField, cleanCsrfToken)
        if (approve) {
            formBuilder
                .add("identifier", identifier.trim())
                .add("password", password)
        }

        val httpReq = Request.Builder()
            .url(endpoint)
            .header("Accept", "text/html, application/json")
            .post(formBuilder.build())
            .build()

        try {
            client.newCall(httpReq).execute().use { resp ->
                if (resp.code in 301..308) {
                    val loc = resp.header("Location")
                    return@withContext OAuthAppLinkParser.validateCallbackUrl(
                        locationHeader = loc,
                        request = request,
                        expectCode = approve
                    )
                }
                val body = resp.body?.string().orEmpty()
                if (!approve) {
                    return@withContext OAuthCallbackResult.Denied(
                        OAuthAppLinkParser.buildDenyFallbackUrl(request)
                    )
                }
                // Live Worker rotates csrf_token on HTTP 401; preserve updated tokens for retry/cancel
                val refreshed = extractFormTokens(body)
                val msg = extractHtmlError(body)
                    ?: "Authorization failed (HTTP ${resp.code})."
                OAuthCallbackResult.Error(
                    message = msg,
                    httpCode = resp.code,
                    updatedSessionId = refreshed.sessionId,
                    updatedCsrfToken = refreshed.csrfToken,
                    updatedCsrfFieldName = refreshed.csrfFieldName
                )
            }
        } catch (e: IOException) {
            if (!approve) {
                OAuthCallbackResult.Denied(OAuthAppLinkParser.buildDenyFallbackUrl(request))
            } else {
                OAuthCallbackResult.Error(e.message ?: "Network error")
            }
        } catch (e: Exception) {
            OAuthCallbackResult.Error(e.message ?: "Authorization error")
        }
    }

    companion object {
        private val H1_RE = Regex("<h1[^>]*>(.*?)</h1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val ERR_DIV_RE = Regex("<div[^>]*class=\"[^\"]*err[^\"]*\"[^>]*>(.*?)</div>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val P_RE = Regex("<p[^>]*>(.*?)</p>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val INPUT_TAG_RE = Regex("<input\\b[^>]*>", RegexOption.IGNORE_CASE)
        private val ATTR_NAME_RE = Regex("\\bname=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
        private val ATTR_VALUE_RE = Regex("\\bvalue=[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)
        private val SCOPE_STRONG_RE = Regex("<strong[^>]*>\\s*(schedule:read|homework:read|events:read|profile:read)\\s*</strong>", RegexOption.IGNORE_CASE)
        private val TAG_RE = Regex("<[^>]+>")

        private data class ExtractedFormTokens(
            val sessionId: String? = null,
            val csrfToken: String? = null,
            val csrfFieldName: String = "csrf_token",
            val scopeRaw: String = ""
        )

        private fun extractFormTokens(html: String): ExtractedFormTokens {
            var sessionId: String? = null
            var csrfToken: String? = null
            var csrfFieldName = "csrf_token"
            var scopeRaw = ""
            for (match in INPUT_TAG_RE.findAll(html)) {
                val tag = match.value
                val name = ATTR_NAME_RE.find(tag)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val rawVal = ATTR_VALUE_RE.find(tag)?.groupValues?.getOrNull(1)?.let { decodeHtmlEntities(it).trim() } ?: continue
                when (name) {
                    "session" -> if (rawVal.isNotEmpty()) sessionId = rawVal
                    "csrf_token" -> if (rawVal.isNotEmpty()) {
                        csrfToken = rawVal
                        csrfFieldName = "csrf_token"
                    }
                    "csrf" -> if (csrfToken == null && rawVal.isNotEmpty()) {
                        csrfToken = rawVal
                        csrfFieldName = "csrf"
                    }
                    "scope" -> if (rawVal.isNotEmpty()) scopeRaw = rawVal
                }
            }
            return ExtractedFormTokens(
                sessionId = sessionId,
                csrfToken = csrfToken,
                csrfFieldName = csrfFieldName,
                scopeRaw = scopeRaw
            )
        }

        fun parseConsentHtml(html: String, fallback: OAuthAuthorizationRequest): OAuthSessionInfo {
            val h1Raw = H1_RE.find(html)?.groupValues?.getOrNull(1).orEmpty()
            val cleanedTitle = stripTagsAndDecode(h1Raw)
                .replaceFirst(Regex("^(Разрешить|Allow|Подключить|Connect|Qoşul)\\s+", RegexOption.IGNORE_CASE), "")
                .replaceFirst(Regex("\\s+(доступ\\s+к|access\\s+to).*$", RegexOption.IGNORE_CASE), "")
                .trim('?', ' ', '\n', '\r')
            val clientName = cleanedTitle.ifBlank { "ChatGPT" }.take(80)

            val tokens = extractFormTokens(html)
            val scopes = if (tokens.scopeRaw.isNotBlank()) {
                OAuthAppLinkParser.normalizeScopes(tokens.scopeRaw)
            } else {
                val liScopes = SCOPE_STRONG_RE.findAll(html)
                    .map { it.groupValues[1].lowercase(Locale.US) }
                    .distinct()
                    .toList()
                if (liScopes.isNotEmpty()) liScopes else fallback.scopes
            }
            return OAuthSessionInfo(
                clientName = clientName,
                scopes = scopes,
                scopeRaw = scopes.joinToString(" "),
                sessionId = tokens.sessionId,
                csrfToken = tokens.csrfToken,
                csrfFieldName = tokens.csrfFieldName
            )
        }

        fun extractHtmlError(html: String): String? {
            if (html.isBlank()) return null
            val fromDiv = ERR_DIV_RE.find(html)?.groupValues?.getOrNull(1)?.let { stripTagsAndDecode(it) }
            if (!fromDiv.isNullOrBlank()) return fromDiv.take(240)
            val fromP = P_RE.find(html)?.groupValues?.getOrNull(1)?.let { stripTagsAndDecode(it) }
            return fromP?.takeIf { it.isNotBlank() }?.take(240)
        }

        private fun stripTagsAndDecode(raw: String): String =
            decodeHtmlEntities(TAG_RE.replace(raw, " ")).replace(Regex("\\s+"), " ").trim()

        private fun decodeHtmlEntities(raw: String): String = raw
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")

        private fun defaultNoRedirectClient(): OkHttpClient = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(12L, TimeUnit.SECONDS)
            .readTimeout(18L, TimeUnit.SECONDS)
            .writeTimeout(18L, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", PersistentServerConfig.USER_AGENT)
                    .build()
                chain.proceed(req)
            }
            .build()
    }
}

object OAuthBrowserLauncher {
    private const val EXTRA_SESSION = "android.support.customtabs.extra.SESSION"
    private const val EXTRA_TOOLBAR_COLOR = "android.support.customtabs.extra.TOOLBAR_COLOR"
    private const val EXTRA_TITLE_VISIBILITY = "android.support.customtabs.extra.TITLE_VISIBILITY"

    fun openExternalUrl(context: Context, rawUrl: String, toolbarColor: Int? = null): Boolean {
        val parsed = OAuthAppLinkParser.parseAllowedRedirectUri(rawUrl) ?: return false
        val androidUri = Uri.parse(parsed.toString())
        val intent = Intent(Intent.ACTION_VIEW, androidUri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val extras = Bundle().apply {
                putBinder(EXTRA_SESSION, null)
                putInt(EXTRA_TITLE_VISIBILITY, 1)
                if (toolbarColor != null) putInt(EXTRA_TOOLBAR_COLOR, toolbarColor)
            }
            putExtras(extras)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, androidUri).apply {
                        addCategory(Intent.CATEGORY_BROWSABLE)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                true
            } catch (_: Exception) {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * Hardware-backed Android Keystore (AES-256-GCM) storage for sensitive OAuth tokens.
 * Excluded from Android Auto Backup and device-transfer rules.
 */
class SecureOAuthTokenStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveToken(key: String, value: String) {
        if (value.isBlank()) {
            removeToken(key)
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val encodedIv = Base64.encodeToString(iv, Base64.NO_WRAP)
        val encodedCt = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        prefs.edit().putString(key, "$encodedIv:$encodedCt").apply()
    }

    fun getToken(key: String): String? {
        val stored = prefs.getString(key, null) ?: return null
        val parts = stored.split(":")
        if (parts.size != 2) return null
        return try {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            removeToken(key)
            null
        }
    }

    fun removeToken(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        const val PREFS_NAME = "tablics_oauth_secure_prefs"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "tablics_oauth_aes_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
