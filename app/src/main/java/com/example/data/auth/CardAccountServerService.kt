package com.example.data.auth

import android.content.Context
import android.util.Log
import com.example.data.classroom.PersistentServerConfig
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordCryptoHelper {
    private const val ITERATIONS = 65_536
    private const val SALT_BYTES = 16
    private const val KEY_LENGTH_SHA256 = 256
    private const val KEY_LENGTH_SHA1 = 256
    private const val PREFIX_SHA256 = "PBKDF2_SHA256"
    private const val PREFIX_SHA1 = "PBKDF2_SHA1"

    fun hashPassword(password: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val (algoPrefix, derived) = try {
            PREFIX_SHA256 to pbkdf2(password, salt, "PBKDF2WithHmacSHA256", KEY_LENGTH_SHA256)
        } catch (_: NoSuchAlgorithmException) {
            PREFIX_SHA1 to pbkdf2(password, salt, "PBKDF2WithHmacSHA1", KEY_LENGTH_SHA1)
        }
        return "$algoPrefix:${bytesToHex(salt)}:${bytesToHex(derived)}"
    }

    fun verifyPassword(password: String, storedHash: String): Boolean {
        if (password.isEmpty() || storedHash.isBlank()) return false
        val parts = storedHash.split(":")
        if (parts.size != 3) return false
        val algo = when (parts[0]) {
            PREFIX_SHA256 -> "PBKDF2WithHmacSHA256"
            PREFIX_SHA1 -> "PBKDF2WithHmacSHA1"
            else -> return false
        }
        val salt = hexToBytes(parts[1]) ?: return false
        val expected = hexToBytes(parts[2]) ?: return false
        if (salt.isEmpty() || expected.isEmpty()) return false
        return try {
            val actual = pbkdf2(password, salt, algo, expected.size * 8)
            MessageDigest.isEqual(actual, expected)
        } catch (_: Exception) {
            false
        }
    }

    private fun pbkdf2(password: String, salt: ByteArray, algorithm: String, keyLengthBits: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, keyLengthBits)
        return try {
            SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun bytesToHex(bytes: ByteArray): String = buildString(bytes.size * 2) {
        for (b in bytes) {
            append("%02x".format(b))
        }
    }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0 || hex.isEmpty()) return null
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            val hi = Character.digit(hex[i * 2], 16)
            val lo = Character.digit(hex[i * 2 + 1], 16)
            if (hi == -1 || lo == -1) return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }
}

object PayloadCodec {
    private const val B64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun compressToBase64(text: String): String {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { gzip ->
            gzip.write(text.toByteArray(Charsets.UTF_8))
        }
        return encodeBase64(bos.toByteArray())
    }

    fun decompressFromBase64(encoded: String): String? {
        return try {
            val raw = decodeBase64(encoded.trim())
            GZIPInputStream(ByteArrayInputStream(raw)).use { gzip ->
                String(gzip.readBytes(), Charsets.UTF_8)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun encodeBase64(data: ByteArray): String {
        val out = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val hasB1 = i + 1 < data.size
            val hasB2 = i + 2 < data.size
            val b1 = if (hasB1) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) data[i + 2].toInt() and 0xFF else 0
            val triplet = (b0 shl 16) or (b1 shl 8) or b2
            out.append(B64_ALPHABET[(triplet shr 18) and 0x3F])
            out.append(B64_ALPHABET[(triplet shr 12) and 0x3F])
            out.append(if (hasB1) B64_ALPHABET[(triplet shr 6) and 0x3F] else '=')
            out.append(if (hasB2) B64_ALPHABET[triplet and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    fun decodeBase64(input: String): ByteArray {
        val cleaned = input.filter { !it.isWhitespace() }
        if (cleaned.isEmpty()) return ByteArray(0)
        val out = ByteArrayOutputStream()
        var i = 0
        while (i + 3 < cleaned.length) {
            val c0 = B64_ALPHABET.indexOf(cleaned[i])
            val c1 = B64_ALPHABET.indexOf(cleaned[i + 1])
            val c2 = if (cleaned[i + 2] == '=') -1 else B64_ALPHABET.indexOf(cleaned[i + 2])
            val c3 = if (cleaned[i + 3] == '=') -1 else B64_ALPHABET.indexOf(cleaned[i + 3])
            if (c0 < 0 || c1 < 0) break
            out.write((c0 shl 2) or (c1 shr 4))
            if (c2 >= 0) {
                out.write(((c1 and 0x0F) shl 4) or (c2 shr 2))
                if (c3 >= 0) {
                    out.write(((c2 and 0x03) shl 6) or c3)
                }
            }
            i += 4
        }
        return out.toByteArray()
    }
}

data class ServerAccountRecord(
    val cardId: String,
    val cardNumber: String,
    val firstName: String,
    val surname: String,
    val createdDate: String,
    val roleName: String,
    val grade: Int,
    val countryCode: String,
    val schoolShiftName: String,
    val passwordHash: String,
    val scheduleJson: String = "",
    val tabCoins: Int = 100,
    val themeMode: String = "SYSTEM",
    val activeSkinId: String = "classic_indigo",
    val purchasedSkinsJson: String = "[]",
    val tabCoinsStateJson: String = "",
    val streakStateJson: String = "",
    val templatesJson: String = "[]",
    val highlightsJson: String = "[]",
    val languageCode: String = "ru",
    val serverObjectId: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    val emailVerifiedAtMs: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("schemaVersion", 2)
        put("cardId", cardId.trim().uppercase(Locale.US))
        put("cardNumber", cardNumber.trim())
        put("firstName", firstName.trim())
        put("surname", surname.trim())
        put("createdDate", createdDate.trim())
        put("roleName", roleName)
        put("grade", grade)
        put("countryCode", countryCode)
        put("schoolShiftName", schoolShiftName)
        put("passwordHash", passwordHash)
        put("scheduleJson", scheduleJson)
        put("tabCoins", tabCoins)
        put("themeMode", themeMode)
        put("activeSkinId", activeSkinId)
        put("purchasedSkinsJson", purchasedSkinsJson)
        put("tabCoinsStateJson", tabCoinsStateJson)
        put("streakStateJson", streakStateJson)
        put("templatesJson", templatesJson)
        put("highlightsJson", highlightsJson)
        put("languageCode", languageCode)
        put("serverObjectId", serverObjectId)
        put("email", email.trim().lowercase(Locale.US))
        put("emailVerified", emailVerified)
        put("emailVerifiedAtMs", emailVerifiedAtMs)
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(obj: JSONObject): ServerAccountRecord? {
            if (obj.has("compressedPayload")) {
                val decoded = PayloadCodec.decompressFromBase64(obj.optString("compressedPayload", ""))
                if (!decoded.isNullOrBlank()) {
                    try {
                        val expanded = fromJson(JSONObject(decoded))
                        if (expanded != null) {
                            val outerObjId = obj.optString("serverObjectId", "")
                            return if (outerObjId.isNotBlank() && expanded.serverObjectId.isBlank()) {
                                expanded.copy(serverObjectId = outerObjId)
                            } else {
                                expanded
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
            }

            val cardId = obj.optString("cardId", "").trim().uppercase(Locale.US)
            val passwordHash = obj.optString("passwordHash", "")
            if (cardId.length != 8 || passwordHash.isBlank()) return null
            return ServerAccountRecord(
                cardId = cardId,
                cardNumber = obj.optString("cardNumber", ""),
                firstName = obj.optString("firstName", ""),
                surname = obj.optString("surname", ""),
                createdDate = obj.optString("createdDate", ""),
                roleName = obj.optString("roleName", "STUDENT"),
                grade = obj.optInt("grade", 5),
                countryCode = obj.optString("countryCode", "RU"),
                schoolShiftName = obj.optString("schoolShiftName", "FIRST"),
                passwordHash = passwordHash,
                scheduleJson = obj.optString("scheduleJson", ""),
                tabCoins = obj.optInt("tabCoins", 100),
                themeMode = obj.optString("themeMode", "SYSTEM"),
                activeSkinId = obj.optString("activeSkinId", "classic_indigo"),
                purchasedSkinsJson = obj.optString("purchasedSkinsJson", "[]"),
                tabCoinsStateJson = obj.optString("tabCoinsStateJson", ""),
                streakStateJson = obj.optString("streakStateJson", ""),
                templatesJson = obj.optString("templatesJson", "[]"),
                highlightsJson = obj.optString("highlightsJson", "[]"),
                languageCode = obj.optString("languageCode", "ru"),
                serverObjectId = obj.optString("serverObjectId", ""),
                email = obj.optString("email", "").trim().lowercase(Locale.US),
                emailVerified = obj.optBoolean("emailVerified", false),
                emailVerifiedAtMs = obj.optLong("emailVerifiedAtMs", 0L),
                updatedAt = obj.optLong("updatedAt", 0L)
            )
        }
    }
}

data class AccountSyncOutcome(
    val record: ServerAccountRecord,
    val savedOnServer: Boolean,
    val serverObjectId: String
)

data class LoginOutcome(
    val record: ServerAccountRecord,
    val loadedFromServer: Boolean
)

class CardAccountServerService(private val context: Context) {

    private val vaultPrefs = context.applicationContext
        .getSharedPreferences(VAULT_PREFS_NAME, Context.MODE_PRIVATE)

    private val client = PersistentServerConfig.createResilientClient(
        connectTimeoutSec = 12L,
        readTimeoutSec = 16L,
        writeTimeoutSec = 16L
    )

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun lang(): AppLanguage = Strings.currentLanguage(context)

    fun getLocalAccountRecord(cardId: String): ServerAccountRecord? {
        val normalized = normalizeCardId(cardId)
        if (normalized.length != 8) return null
        val raw = vaultPrefs.getString(vaultKey(normalized), null) ?: return null
        return try {
            ServerAccountRecord.fromJson(JSONObject(raw))
        } catch (_: Exception) {
            null
        }
    }

    fun hasPasswordForCard(cardId: String): Boolean = getLocalAccountRecord(cardId) != null

    fun isPendingServerSync(cardId: String): Boolean {
        val normalized = normalizeCardId(cardId)
        return normalized.length == 8 && vaultPrefs.getBoolean(pendingKey(normalized), false)
    }

    suspend fun registerOrUpdateAccount(input: ServerAccountRecord): Result<AccountSyncOutcome> =
        withContext(Dispatchers.IO) {
            try {
                val normalizedId = normalizeCardId(input.cardId)
                if (normalizedId.length != 8 || !normalizedId.all { it.isLetterOrDigit() }) {
                    return@withContext Result.failure(IllegalArgumentException(AppL10nServices.cardIdMustBe8(lang())))
                }
                if (input.passwordHash.isBlank()) {
                    return@withContext Result.failure(IllegalArgumentException(AppL10nServices.pwdHashMissing(lang())))
                }

                val existingLocal = getLocalAccountRecord(normalizedId)
                var objectId = input.serverObjectId.ifBlank { existingLocal?.serverObjectId.orEmpty() }
                if (objectId.isBlank()) {
                    objectId = lookupRegistryObjectId(normalizedId).orEmpty()
                }

                var finalRecord = input.copy(
                    cardId = normalizedId,
                    serverObjectId = objectId,
                    updatedAt = input.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                )

                // Always persist locally first so offline state stays durable
                saveLocalRecord(finalRecord, pendingSync = true)

                var restSaved = false
                // Optional permanent Cloudflare Worker + KV account store
                if (PersistentServerConfig.isCustomServerConfigured()) {
                    try {
                        val base = PersistentServerConfig.customServerBaseUrl()
                        val req = Request.Builder()
                            .url("$base/api/accounts/${hashCardId(normalizedId)}")
                            .put(finalRecord.toJson().toString().toRequestBody(jsonMediaType))
                            .build()
                        client.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) restSaved = true
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Worker account save failed: ${e.message}")
                    }
                }
                if (!restSaved) try {
                    val bodyPayload = JSONObject().apply {
                        put("name", "tablics_card_account_${hashCardId(normalizedId).take(12)}")
                        put("data", finalRecord.toJson())
                    }

                    if (objectId.isNotBlank()) {
                        val putReq = Request.Builder()
                            .url("$BASE_URL/$objectId")
                            .put(bodyPayload.toString().toRequestBody(jsonMediaType))
                            .build()
                        client.newCall(putReq).execute().use { resp ->
                            if (resp.isSuccessful) {
                                restSaved = true
                            } else if (resp.code == 404 || resp.code == 405) {
                                objectId = ""
                            }
                        }
                    }

                    if (!restSaved) {
                        val postReq = Request.Builder()
                            .url(BASE_URL)
                            .post(bodyPayload.toString().toRequestBody(jsonMediaType))
                            .build()
                        client.newCall(postReq).execute().use { resp ->
                            val respStr = resp.body?.string().orEmpty()
                            if (resp.isSuccessful && respStr.isNotBlank()) {
                                val createdId = JSONObject(respStr).optString("id", "")
                                if (createdId.isNotBlank()) {
                                    objectId = createdId
                                    finalRecord = finalRecord.copy(serverObjectId = createdId)
                                    restSaved = true
                                }
                            }
                        }
                    }

                    if (restSaved && objectId.isNotBlank()) {
                        updateRegistryObjectId(normalizedId, objectId)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "REST server save failed: ${e.message}")
                }

                val ntfySaved = publishToAccountTopic(finalRecord)
                val savedOnServer = restSaved || ntfySaved
                saveLocalRecord(finalRecord, pendingSync = !savedOnServer)

                Result.success(
                    AccountSyncOutcome(
                        record = finalRecord,
                        savedOnServer = savedOnServer,
                        serverObjectId = finalRecord.serverObjectId
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchLatestRemoteAccount(
        rawCardId: String,
        preferRemote: Boolean = false
    ): Result<LoginOutcome> =
        withContext(Dispatchers.IO) {
            try {
                val cleanId = normalizeCardId(rawCardId)
                if (cleanId.length != 8 || !cleanId.all { it.isLetterOrDigit() }) {
                    return@withContext Result.failure(IllegalArgumentException(AppL10nServices.invalidCardIdFormat(lang())))
                }
                val localRecord = getLocalAccountRecord(cleanId)
                val bestPair = fetchBestAccountCandidate(cleanId, localRecord, preferRemote = preferRemote)
                    ?: return@withContext Result.failure(
                        Exception(AppL10nServices.cardDataNotFoundOnServer(cleanId, lang()))
                    )
                val (bestRecord, fromRemote) = bestPair
                saveLocalRecord(bestRecord, pendingSync = false)
                Result.success(LoginOutcome(record = bestRecord, loadedFromServer = fromRemote))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun loginWithCardId(rawCardId: String, password: String): Result<LoginOutcome> =
        withContext(Dispatchers.IO) {
            try {
                val cleanId = normalizeCardId(rawCardId)
                if (cleanId.length != 8 || !cleanId.all { it.isLetterOrDigit() }) {
                    return@withContext Result.failure(IllegalArgumentException(AppL10nServices.enter8CharCardId(lang())))
                }
                if (password.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException(AppL10nServices.enterPassword(lang())))
                }

                val localRecord = getLocalAccountRecord(cleanId)
                val bestPair = fetchBestAccountCandidate(cleanId, localRecord)
                    ?: return@withContext Result.failure(
                        Exception(AppL10nServices.accountNotFoundOnServer(cleanId, lang()))
                    )
                val (bestRecord, fromRemote) = bestPair

                if (!PasswordCryptoHelper.verifyPassword(password, bestRecord.passwordHash)) {
                    return@withContext Result.failure(Exception(AppL10nServices.wrongPasswordForCard(cleanId, lang())))
                }

                saveLocalRecord(bestRecord, pendingSync = false)
                Result.success(
                    LoginOutcome(
                        record = bestRecord,
                        loadedFromServer = fromRemote
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun fetchBestAccountCandidate(
        cleanId: String,
        localRecord: ServerAccountRecord?,
        preferRemote: Boolean = false
    ): Pair<ServerAccountRecord, Boolean>? {
        val workerRecord = if (PersistentServerConfig.isCustomServerConfigured()) {
            try {
                val base = PersistentServerConfig.customServerBaseUrl()
                val req = Request.Builder()
                    .url("$base/api/accounts/${hashCardId(cleanId)}")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        ServerAccountRecord.fromJson(JSONObject(resp.body?.string().orEmpty()))
                    } else null
                }
            } catch (_: Exception) {
                null
            }
        } else null

        val ntfyRecord = fetchFromAccountTopic(cleanId)

        val candidateObjectId = ntfyRecord?.serverObjectId?.ifBlank { null }
            ?: lookupRegistryObjectId(cleanId)
            ?: localRecord?.serverObjectId?.ifBlank { null }

        val restRecord = if (!candidateObjectId.isNullOrBlank()) {
            fetchFromRestServer(candidateObjectId)
        } else {
            null
        }

        val remoteCandidates = listOfNotNull(workerRecord, restRecord, ntfyRecord)
        val bestRemote = remoteCandidates.maxByOrNull { candidate ->
            val richnessBonus = if (candidate.scheduleJson.isNotBlank() || candidate.streakStateJson.isNotBlank()) 1L else 0L
            candidate.updatedAt * 2L + richnessBonus
        }

        if (preferRemote && bestRemote != null) {
            return bestRemote to true
        }

        val bestOverall = listOfNotNull(bestRemote, localRecord).maxByOrNull { it.updatedAt }
            ?: return null
        val loadedFromRemote = bestRemote != null && bestOverall === bestRemote
        return bestOverall to loadedFromRemote
    }

    suspend fun changePassword(
        rawCardId: String,
        oldPassword: String,
        newPassword: String
    ): Result<AccountSyncOutcome> {
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException(AppL10nServices.newPwdMin6(lang())))
        }
        val loginRes = loginWithCardId(rawCardId, oldPassword)
        val current = loginRes.getOrElse { return Result.failure(it) }.record
        val updated = current.copy(
            passwordHash = PasswordCryptoHelper.hashPassword(newPassword),
            updatedAt = System.currentTimeMillis()
        )
        return registerOrUpdateAccount(updated)
    }

    fun cacheVerifiedEmailLocally(record: ServerAccountRecord) {
        saveLocalRecord(record, pendingSync = false)
    }

    private fun saveLocalRecord(record: ServerAccountRecord, pendingSync: Boolean) {
        val normalized = normalizeCardId(record.cardId)
        vaultPrefs.edit()
            .putString(vaultKey(normalized), record.toJson().toString())
            .putBoolean(pendingKey(normalized), pendingSync)
            .apply()
    }

    private fun lookupRegistryObjectId(cardId: String): String? {
        return try {
            val req = Request.Builder().url("$BASE_URL/$ACCOUNT_REGISTRY_ID").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val dataObj = JSONObject(resp.body?.string().orEmpty()).optJSONObject("data")
                    ?: return null
                dataObj.optString(registryFieldKey(cardId), "").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun updateRegistryObjectId(cardId: String, objectId: String) {
        val fieldKey = registryFieldKey(cardId)
        synchronized(registryLock) {
            repeat(4) { attempt ->
                try {
                    val getReq = Request.Builder().url("$BASE_URL/$ACCOUNT_REGISTRY_ID").get().build()
                    val currentData = client.newCall(getReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            JSONObject(resp.body?.string().orEmpty()).optJSONObject("data") ?: JSONObject()
                        } else {
                            return@repeat
                        }
                    }
                    if (currentData.optString(fieldKey, "") == objectId) return
                    currentData.put(fieldKey, objectId)
                    val body = JSONObject().apply {
                        put("name", "tablics_card_accounts_registry_v1")
                        put("data", currentData)
                    }
                    val putReq = Request.Builder()
                        .url("$BASE_URL/$ACCOUNT_REGISTRY_ID")
                        .put(body.toString().toRequestBody(jsonMediaType))
                        .build()
                    val ok = client.newCall(putReq).execute().use { it.isSuccessful }
                    if (ok) {
                        val verified = lookupRegistryObjectId(cardId) == objectId
                        if (verified) return
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Registry update attempt ${attempt + 1} failed: ${e.message}")
                }
                try {
                    Thread.sleep(250L * (attempt + 1))
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return
                }
            }
        }
    }

    private fun fetchFromRestServer(objectId: String): ServerAccountRecord? {
        return try {
            val req = Request.Builder().url("$BASE_URL/$objectId").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return null
                val dataObj = JSONObject(body).optJSONObject("data") ?: return null
                ServerAccountRecord.fromJson(dataObj)?.copy(serverObjectId = objectId)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun publishToAccountTopic(record: ServerAccountRecord): Boolean {
        return try {
            val topic = accountTopic(record.cardId)
            val rawJson = record.toJson().toString()
            val payloadString = if (rawJson.toByteArray(Charsets.UTF_8).size <= NTFY_MAX_INLINE_BYTES) {
                rawJson
            } else {
                val compressed = PayloadCodec.compressToBase64(rawJson)
                val compressedEnvelope = JSONObject().apply {
                    put("cardId", record.cardId)
                    put("serverObjectId", record.serverObjectId)
                    put("updatedAt", record.updatedAt)
                    put("compressedPayload", compressed)
                }.toString()

                if (compressedEnvelope.toByteArray(Charsets.UTF_8).size <= NTFY_MAX_INLINE_BYTES) {
                    compressedEnvelope
                } else {
                    // Pointer fallback when even compressed bundle exceeds ntfy inline limit; REST object holds full state
                    record.copy(
                        scheduleJson = "",
                        templatesJson = "[]",
                        tabCoinsStateJson = "",
                        streakStateJson = "",
                        highlightsJson = "[]"
                    ).toJson().toString()
                }
            }

            val req = Request.Builder()
                .url("https://ntfy.sh/$topic")
                .post(payloadString.toRequestBody(jsonMediaType))
                .header("Title", "Tablics Card Account Sync")
                .build()
            client.newCall(req).execute().use { resp -> resp.isSuccessful }
        } catch (e: Exception) {
            Log.w(TAG, "Account topic publish failed: ${e.message}")
            false
        }
    }

    private fun fetchFromAccountTopic(cardId: String): ServerAccountRecord? {
        return try {
            val topic = accountTopic(cardId)
            val req = Request.Builder().url("https://ntfy.sh/$topic/json?poll=1&since=all").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return null
                val lines = body.trim().lines().filter { it.isNotBlank() }
                for (line in lines.reversed()) {
                    try {
                        val envelope = JSONObject(line)
                        if (envelope.optString("event") == "message" && envelope.has("message")) {
                            val parsed = ServerAccountRecord.fromJson(JSONObject(envelope.getString("message")))
                            if (parsed != null && parsed.cardId.equals(cardId, ignoreCase = true)) {
                                return parsed
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val TAG = "CardAccountServer"
        private const val VAULT_PREFS_NAME = "tablics_accounts_vault"
        private const val BASE_URL = "https://api.restful-api.dev/objects"
        private const val ACCOUNT_REGISTRY_ID = "ff808181a09d98f701a105fa8afa7176"
        private const val NTFY_MAX_INLINE_BYTES = 3700
        private val registryLock = Any()

        fun normalizeCardId(raw: String): String =
            raw.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }

        fun hashCardId(cardId: String): String {
            val clean = normalizeCardId(cardId)
            val digest = MessageDigest.getInstance("SHA-256").digest("tablics:$clean".toByteArray())
            return digest.take(16).joinToString("") { "%02x".format(it) }
        }

        private fun accountTopic(cardId: String): String = "tablics_card_v1_${hashCardId(cardId)}"
        private fun registryFieldKey(cardId: String): String = "card_${hashCardId(cardId)}"
        private fun vaultKey(cardId: String): String = "acct_$cardId"
        private fun pendingKey(cardId: String): String = "pending_$cardId"
    }
}
