package com.example.data.sync

import android.util.Base64
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

object TransferCodeManager {

    private const val CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ" // excludes confusing 0/O, 1/I
    private const val PREFIX_OFFLINE = "TABLICS_V1:"

    /**
     * Generates a 16-character code in the format: XXXX-XXXX-XXXX-XXXX
     */
    fun generate16CharCode(): String {
        val random = SecureRandom()
        val sb = StringBuilder()
        for (i in 0 until 16) {
            sb.append(CHARS[random.nextInt(CHARS.length)])
        }
        return formatCodeWithHyphens(sb.toString())
    }

    /**
     * Formats raw 16 characters into XXXX-XXXX-XXXX-XXXX
     */
    fun formatCodeWithHyphens(raw: String): String {
        val clean = raw.replace("-", "").replace(" ", "").uppercase()
        return if (clean.length == 16) {
            "${clean.substring(0, 4)}-${clean.substring(4, 8)}-${clean.substring(8, 12)}-${clean.substring(12, 16)}"
        } else {
            clean
        }
    }

    /**
     * Strips hyphens and whitespace
     */
    fun cleanCode(input: String): String {
        return input.replace("-", "").replace(" ", "").trim().uppercase()
    }

    /**
     * Creates an offline compressed backup string that includes full bundle JSON and school shift.
     */
    fun createOfflineEncryptedBackup(bundleOrScheduleJson: String, schoolShift: String): String {
        val root = JSONObject().apply {
            put("version", 2)
            put("shift", schoolShift)
            put("timestamp", System.currentTimeMillis())
            put("data", JSONObject(bundleOrScheduleJson))
        }
        val uncompressed = root.toString().toByteArray(Charsets.UTF_8)

        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { gzip ->
            gzip.write(uncompressed)
        }
        val compressed = bos.toByteArray()
        val encoded = Base64.encodeToString(compressed, Base64.NO_WRAP)
        return PREFIX_OFFLINE + encoded
    }

    /**
     * Restores bundle/schedule JSON and school shift from an offline backup string.
     */
    fun restoreOfflineEncryptedBackup(backupStr: String): Pair<String, String>? {
        return try {
            val content = backupStr.trim()
            val rawB64 = if (content.startsWith(PREFIX_OFFLINE)) {
                content.removePrefix(PREFIX_OFFLINE)
            } else {
                content
            }
            val compressed = Base64.decode(rawB64, Base64.DEFAULT)
            val bis = ByteArrayInputStream(compressed)
            val decompressedBytes = GZIPInputStream(bis).use { it.readBytes() }
            val jsonStr = String(decompressedBytes, Charsets.UTF_8)
            val root = JSONObject(jsonStr)
            val shift = root.optString("shift", "FIRST")
            val dataObj = root.optJSONObject("data")?.toString() ?: jsonStr
            Pair(dataObj, shift)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Uploads full app bundle payload (schedule, templates, themes, coins, streak) with a 16-character transfer code.
     */
    suspend fun exportViaTransferCode(
        cloudSyncService: CloudSyncService,
        bundleOrScheduleJson: String,
        schoolShift: String,
        existingCode: String? = null,
        language: AppLanguage = AppLanguage.RU
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val code = if (!existingCode.isNullOrBlank() && cleanCode(existingCode).length == 16) {
                formatCodeWithHyphens(cleanCode(existingCode))
            } else {
                generate16CharCode()
            }

            val payloadObj = JSONObject().apply {
                put("version", 2)
                put("transferCode", cleanCode(code))
                put("shift", schoolShift)
                put("updatedAt", System.currentTimeMillis())
                put("bundle", JSONObject(bundleOrScheduleJson))
            }

            val result = cloudSyncService.uploadTransferBundle(cleanCode(code), payloadObj.toString(), language)
            result.fold(
                onSuccess = { Result.success(code) },
                onFailure = { err -> Result.failure(err) }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Imports full bundle/schedule payload using a 16-character transfer code or offline backup string.
     */
    suspend fun importViaTransferCode(
        cloudSyncService: CloudSyncService,
        inputCodeOrBackup: String,
        language: AppLanguage = AppLanguage.RU
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        val trimmed = inputCodeOrBackup.trim()

        // 1. Check if it's an offline compressed string
        if (trimmed.startsWith(PREFIX_OFFLINE) || trimmed.length > 32) {
            val offlineResult = restoreOfflineEncryptedBackup(trimmed)
            if (offlineResult != null) {
                return@withContext Result.success(offlineResult)
            }
        }

        // 2. Otherwise treat as 16-character code
        val cleaned = cleanCode(trimmed)
        if (cleaned.length != 16) {
            return@withContext Result.failure(
                Exception(AppL10nServices.invalidTransferCodeFormat(language))
            )
        }

        val result = cloudSyncService.downloadTransferBundle(cleaned, language)
        result.fold(
            onSuccess = { respJsonStr ->
                try {
                    val root = JSONObject(respJsonStr)
                    val shift = root.optString("shift", "FIRST")
                    val innerJson = when {
                        root.has("bundle") -> root.getJSONObject("bundle").toString()
                        root.has("schedule") -> root.getJSONObject("schedule").toString()
                        else -> respJsonStr
                    }
                    Result.success(Pair(innerJson, shift))
                } catch (_: Exception) {
                    Result.success(Pair(respJsonStr, "FIRST"))
                }
            },
            onFailure = { err -> Result.failure(err) }
        )
    }
}
