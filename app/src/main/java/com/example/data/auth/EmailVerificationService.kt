package com.example.data.auth

import com.example.data.classroom.PersistentServerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class EmailVerificationErrorKind {
    INVALID_EMAIL,
    INVALID_CODE,
    CODE_EXPIRED,
    RATE_LIMITED,
    SEND_FAILED,
    NETWORK,
    UNKNOWN
}

data class SendCodeResult(
    val expiresInSec: Int
)

data class VerifyCodeResult(
    val verified: Boolean,
    val email: String,
    val emailVerifiedAtMs: Long
)

class EmailVerificationException(
    val kind: EmailVerificationErrorKind,
    val serverMessage: String? = null
) : Exception(serverMessage?.takeIf { it.isNotBlank() } ?: kind.name)

class EmailVerificationService(
    private val baseUrlProvider: () -> String = { PersistentServerConfig.customServerBaseUrl() },
    private val client: OkHttpClient = defaultClient()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun sendCode(rawEmail: String): Result<SendCodeResult> = withContext(Dispatchers.IO) {
        val email = normalizeEmail(rawEmail)
        if (!isValidEmail(email)) {
            return@withContext Result.failure(EmailVerificationException(EmailVerificationErrorKind.INVALID_EMAIL))
        }
        val url = "${baseUrlProvider().trim().trimEnd('/')}/api/auth/send-code"
        val req = Request.Builder()
            .url(url)
            .post(buildSendCodeJson(email).toRequestBody(jsonMediaType))
            .build()
        return@withContext try {
            client.newCall(req).execute().use { resp ->
                parseSendCodeResponse(resp.code, resp.body?.string().orEmpty())
            }
        } catch (e: IOException) {
            Result.failure(EmailVerificationException(EmailVerificationErrorKind.NETWORK, e.message))
        } catch (e: Exception) {
            Result.failure(EmailVerificationException(EmailVerificationErrorKind.UNKNOWN, e.message))
        }
    }

    suspend fun verifyCode(
        rawEmail: String,
        rawCode: String,
        cardHash: String? = null
    ): Result<VerifyCodeResult> = withContext(Dispatchers.IO) {
        val email = normalizeEmail(rawEmail)
        val code = rawCode.trim()
        if (!isValidEmail(email)) {
            return@withContext Result.failure(EmailVerificationException(EmailVerificationErrorKind.INVALID_EMAIL))
        }
        if (!isValidSixDigitCode(code)) {
            return@withContext Result.failure(EmailVerificationException(EmailVerificationErrorKind.INVALID_CODE))
        }
        val url = "${baseUrlProvider().trim().trimEnd('/')}/api/auth/verify-code"
        val req = Request.Builder()
            .url(url)
            .post(buildVerifyCodeJson(email, code, cardHash).toRequestBody(jsonMediaType))
            .build()
        return@withContext try {
            client.newCall(req).execute().use { resp ->
                parseVerifyCodeResponse(resp.code, resp.body?.string().orEmpty(), email)
            }
        } catch (e: IOException) {
            Result.failure(EmailVerificationException(EmailVerificationErrorKind.NETWORK, e.message))
        } catch (e: Exception) {
            Result.failure(EmailVerificationException(EmailVerificationErrorKind.UNKNOWN, e.message))
        }
    }

    companion object {
        const val RESEND_COOLDOWN_SEC = 60
        const val CODE_LENGTH = 6
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

        fun normalizeEmail(raw: String): String = raw.trim().lowercase(Locale.US)

        fun isValidEmail(raw: String): Boolean {
            val email = normalizeEmail(raw)
            return email.length in 5..254 && !email.contains("..") && EMAIL_REGEX.matches(email)
        }

        fun isValidSixDigitCode(raw: String): Boolean =
            raw.length == CODE_LENGTH && raw.all { it in '0'..'9' }

        fun buildSendCodeJson(email: String): String = JSONObject().apply {
            put("email", normalizeEmail(email))
        }.toString()

        fun buildVerifyCodeJson(email: String, code: String, cardHash: String? = null): String =
            JSONObject().apply {
                put("email", normalizeEmail(email))
                put("code", code.trim())
                if (!cardHash.isNullOrBlank()) {
                    put("cardHash", cardHash.trim())
                }
            }.toString()

        fun parseSendCodeResponse(httpCode: Int, body: String): Result<SendCodeResult> {
            val json = parseJsonOrNull(body)
            val ok = json?.optBoolean("ok", false) ?: false
            if (httpCode in 200..299 && ok) {
                val expires = json?.optInt("expiresInSec", 600)?.takeIf { it > 0 } ?: 600
                return Result.success(SendCodeResult(expiresInSec = expires))
            }
            val serverError = json?.optString("error", "")?.takeIf { it.isNotBlank() }
            val kind = classifyError(httpCode, serverError.orEmpty(), isSendRequest = true)
            return Result.failure(EmailVerificationException(kind, serverError))
        }

        fun parseVerifyCodeResponse(
            httpCode: Int,
            body: String,
            fallbackEmail: String = ""
        ): Result<VerifyCodeResult> {
            val json = parseJsonOrNull(body)
            val ok = json?.optBoolean("ok", false) ?: false
            val verified = json?.optBoolean("verified", false) ?: false
            if (httpCode in 200..299 && ok && verified) {
                val email = normalizeEmail(json?.optString("email", "").orEmpty())
                    .ifBlank { normalizeEmail(fallbackEmail) }
                val verifiedAt = json?.optLong("emailVerifiedAtMs", 0L)
                    ?.takeIf { it > 0L } ?: System.currentTimeMillis()
                return Result.success(
                    VerifyCodeResult(
                        verified = true,
                        email = email,
                        emailVerifiedAtMs = verifiedAt
                    )
                )
            }
            val serverError = json?.optString("error", "")?.takeIf { it.isNotBlank() }
            val kind = classifyError(httpCode, serverError.orEmpty(), isSendRequest = false)
            return Result.failure(EmailVerificationException(kind, serverError))
        }

        fun classifyError(
            httpCode: Int,
            rawError: String,
            isSendRequest: Boolean = false
        ): EmailVerificationErrorKind {
            val msg = rawError.lowercase(Locale.US)
            return when {
                httpCode == 429 ||
                    msg.contains("too many") ||
                    msg.contains("rate limit") ||
                    msg.contains("limit") ||
                    msg.contains("attempt") ||
                    msg.contains("лимит") ||
                    msg.contains("попыт") ||
                    msg.contains("wait") ||
                    msg.contains("подожд") ||
                    msg.contains("cooldown") -> EmailVerificationErrorKind.RATE_LIMITED

                msg.contains("expired") ||
                    msg.contains("expire") ||
                    msg.contains("истек") ||
                    msg.contains("истёк") ||
                    msg.contains("просроч") -> EmailVerificationErrorKind.CODE_EXPIRED

                msg.contains("invalid email") ||
                    msg.contains("bad email") ||
                    (msg.contains("email") && (msg.contains("invalid") || msg.contains("невер") || msg.contains("некоррект"))) ->
                    EmailVerificationErrorKind.INVALID_EMAIL

                msg.contains("invalid code") ||
                    msg.contains("wrong code") ||
                    msg.contains("mismatch") ||
                    msg.contains("неверн") ||
                    (!isSendRequest && (msg.contains("code") || msg.contains("код"))) ->
                    EmailVerificationErrorKind.INVALID_CODE

                isSendRequest ||
                    httpCode >= 500 ||
                    msg.contains("send") ||
                    msg.contains("smtp") ||
                    msg.contains("mail") ||
                    msg.contains("отправ") -> EmailVerificationErrorKind.SEND_FAILED

                else -> EmailVerificationErrorKind.UNKNOWN
            }
        }

        private fun parseJsonOrNull(body: String): JSONObject? {
            if (body.isBlank()) return null
            return try {
                JSONObject(body)
            } catch (_: Exception) {
                null
            }
        }

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12L, TimeUnit.SECONDS)
            .readTimeout(18L, TimeUnit.SECONDS)
            .writeTimeout(18L, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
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
