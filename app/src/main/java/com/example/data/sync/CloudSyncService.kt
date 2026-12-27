package com.example.data.sync

import android.content.Context
import android.util.Log
import com.example.R
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class CloudSyncService(private val context: Context? = null) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val mediaType = "application/json; charset=utf-8".toMediaType()
    private val baseUrl = "https://api.restful-api.dev/objects"
    private val masterRegistryId = "ff808181a09d98f701a105fa8afa7176"

    private fun resolveLang(override: AppLanguage? = null): AppLanguage =
        override ?: context?.let { Strings.currentLanguage(it) } ?: AppLanguage.RU

    /**
     * Uploads the schedule payload to cloud storage.
     */
    suspend fun uploadSchedule(
        payloadJson: String,
        existingSyncId: String?,
        language: AppLanguage? = null
    ): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val dataObj = JSONObject(payloadJson)
                val bodyObj = JSONObject().apply {
                    put("name", "tablics_schedule")
                    put("data", dataObj)
                }

                if (!existingSyncId.isNullOrBlank()) {
                    val updateUrl = "$baseUrl/$existingSyncId"
                    val putRequest = Request.Builder()
                        .url(updateUrl)
                        .put(bodyObj.toString().toRequestBody(mediaType))
                        .build()

                    client.newCall(putRequest).execute().use { putResponse ->
                        if (putResponse.isSuccessful) {
                            return@withContext Result.success(existingSyncId)
                        }
                    }
                }

                val postRequest = Request.Builder()
                    .url(baseUrl)
                    .post(bodyObj.toString().toRequestBody(mediaType))
                    .build()

                client.newCall(postRequest).execute().use { response ->
                    if (response.isSuccessful) {
                        val respStr = response.body?.string() ?: ""
                        val respJson = JSONObject(respStr)
                        val id = respJson.optString("id", "")
                        if (id.isNotEmpty()) {
                            Result.success(id)
                        } else {
                            Result.failure(Exception(AppL10nServices.emptyServerResponse(resolveLang(language))))
                        }
                    } else {
                        Result.failure(Exception(AppL10nServices.serverHttpError(response.code, resolveLang(language))))
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Fetches the timetable data from the cloud using the [syncId].
     */
    suspend fun downloadSchedule(syncId: String, language: AppLanguage? = null): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val cleanedId = syncId.trim()
                val url = "$baseUrl/$cleanedId"
                val request = Request.Builder().url(url).get().build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val respStr = response.body?.string() ?: ""
                        val respJson = JSONObject(respStr)
                        if (respJson.has("data")) {
                            Result.success(respJson.getJSONObject("data").toString())
                        } else {
                            Result.success(respStr)
                        }
                    } else {
                        Result.failure(Exception(AppL10nServices.syncCodeNotFound(response.code, resolveLang(language))))
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun uploadTransferBundle(
        cleanCode: String,
        payloadJson: String,
        language: AppLanguage? = null
    ): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val xferKey = "xfer_" + hashEmail(cleanCode)
                val topic = "tablics_$xferKey"

                var existingId: String? = null
                try {
                    val regReq = Request.Builder().url("$baseUrl/$masterRegistryId").get().build()
                    client.newCall(regReq).execute().use { regResp ->
                        if (regResp.isSuccessful) {
                            val regJson = JSONObject(regResp.body?.string() ?: "{}")
                            existingId = regJson.optJSONObject("data")?.optString(xferKey)?.takeIf { it.isNotBlank() }
                        }
                    }
                } catch (_: Throwable) {
                }

                val uploadRes = uploadSchedule(payloadJson, existingId, language)
                val syncObjectId = uploadRes.getOrNull()

                if (!syncObjectId.isNullOrBlank() && syncObjectId != existingId) {
                    try {
                        val currentData = client.newCall(
                            Request.Builder().url("$baseUrl/$masterRegistryId").get().build()
                        ).execute().use { getResp ->
                            if (getResp.isSuccessful) {
                                JSONObject(getResp.body?.string() ?: "{}").optJSONObject("data") ?: JSONObject()
                            } else JSONObject()
                        }
                        currentData.put(xferKey, syncObjectId)
                        val updateBody = JSONObject().apply {
                            put("name", "tablics_cloud_registry_v1")
                            put("data", currentData)
                        }
                        client.newCall(
                            Request.Builder()
                                .url("$baseUrl/$masterRegistryId")
                                .put(updateBody.toString().toRequestBody(mediaType))
                                .build()
                        ).execute().close()
                    } catch (_: Throwable) {
                    }
                }

                var ntfyOk = false
                try {
                    val compressed = com.example.data.auth.PayloadCodec.compressToBase64(payloadJson)
                    val envelopeObj = JSONObject().apply {
                        put("serverObjectId", syncObjectId ?: "")
                        put("updatedAt", System.currentTimeMillis())
                        if (compressed.length <= 3200) {
                            put("bundleB64", compressed)
                        }
                    }
                    client.newCall(
                        Request.Builder()
                            .url("https://ntfy.sh/$topic")
                            .post(envelopeObj.toString().toRequestBody(mediaType))
                            .header("Title", "Tablics Transfer Bundle")
                            .build()
                    ).execute().use { resp ->
                        ntfyOk = resp.isSuccessful
                    }
                } catch (_: Throwable) {
                }

                if (!syncObjectId.isNullOrBlank() || ntfyOk) {
                    Result.success(syncObjectId ?: "ntfy_ok")
                } else {
                    Result.failure(Exception(AppL10nServices.syncServerConnectFailed(resolveLang(language))))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun downloadTransferBundle(
        cleanCode: String,
        language: AppLanguage? = null
    ): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val xferKey = "xfer_" + hashEmail(cleanCode)
                val topic = "tablics_$xferKey"

                var ntfyBundle: String? = null
                var ntfyObjectId: String? = null
                try {
                    val pollReq = Request.Builder().url("https://ntfy.sh/$topic/json?poll=1&since=all").get().build()
                    client.newCall(pollReq).execute().use { pollResp ->
                        val pollBody = pollResp.body?.string() ?: ""
                        if (pollResp.isSuccessful && pollBody.isNotBlank()) {
                            val lines = pollBody.trim().lines().filter { it.isNotBlank() }
                            for (line in lines.reversed()) {
                                try {
                                    val msgObj = JSONObject(line)
                                    if (msgObj.optString("event") == "message" && msgObj.has("message")) {
                                        val inner = JSONObject(msgObj.getString("message"))
                                        val objId = inner.optString("serverObjectId", "")
                                        if (objId.isNotBlank()) ntfyObjectId = objId
                                        val b64 = inner.optString("bundleB64", "")
                                        if (b64.isNotBlank()) {
                                            val decoded = com.example.data.auth.PayloadCodec.decompressFromBase64(b64)
                                            if (!decoded.isNullOrBlank()) {
                                                ntfyBundle = decoded
                                            }
                                        }
                                        break
                                    }
                                } catch (_: Exception) {
                                }
                            }
                        }
                    }
                } catch (_: Throwable) {
                }

                // Prefer direct persistent REST object when available
                val registryObjectId = try {
                    client.newCall(Request.Builder().url("$baseUrl/$masterRegistryId").get().build())
                        .execute().use { regResp ->
                            if (regResp.isSuccessful) {
                                JSONObject(regResp.body?.string() ?: "{}")
                                    .optJSONObject("data")?.optString(xferKey)?.takeIf { it.isNotBlank() }
                            } else null
                        }
                } catch (_: Throwable) {
                    null
                }

                val targetId = registryObjectId ?: ntfyObjectId
                if (!targetId.isNullOrBlank()) {
                    val restRes = downloadSchedule(targetId, language)
                    if (restRes.isSuccess) {
                        return@withContext restRes
                    }
                }

                if (!ntfyBundle.isNullOrBlank()) {
                    return@withContext Result.success(ntfyBundle!!)
                }

                Result.failure(Exception(AppL10nServices.transferCodeNotFoundOnServer(cleanCode, resolveLang(language))))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Automatically uploads the schedule for a Google Account:
     * 1) Uploads to persistent cloud storage
     * 2) Updates master registry mapping account key to object ID
     * 3) Pushes real-time update to user's private ntfy channel
     */
    suspend fun uploadUserAccountSchedule(email: String, payloadJson: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val userKey = "u_" + hashEmail(email)
                val topic = "tablics_$userKey"

                // 0. Save to Firebase Firestore
                try {
                    val db = context?.let {
                        val dbId = it.getString(R.string.firestore_database_id)
                        FirebaseFirestore.getInstance(dbId)
                    }
                    if (db != null) {
                        val map = hashMapOf(
                            "email" to email,
                            "payload" to payloadJson,
                            "updatedAt" to System.currentTimeMillis()
                        )
                        db.collection("users").document(userKey).set(map).await()
                    }
                } catch (e: Throwable) {
                    Log.w("CloudSync", "Firestore upload: ${e.message}")
                }

                // Fetch existing object ID from registry if available
                var existingId: String? = null
                try {
                    val regReq = Request.Builder().url("$baseUrl/$masterRegistryId").get().build()
                    client.newCall(regReq).execute().use { regResp ->
                        if (regResp.isSuccessful) {
                            val regJson = JSONObject(regResp.body?.string() ?: "{}")
                            val dataObj = regJson.optJSONObject("data")
                            existingId = dataObj?.optString(userKey)?.takeIf { it.isNotBlank() }
                        }
                    }
                } catch (e: Throwable) {
                    Log.w("CloudSync", "Could not check registry", e)
                }

                // Upload to persistent object
                val uploadRes = uploadSchedule(payloadJson, existingId)
                val syncObjectId = uploadRes.getOrNull()

                if (syncObjectId != null && syncObjectId != existingId) {
                    // Update master registry with new sync ID
                    try {
                        val getReq = Request.Builder().url("$baseUrl/$masterRegistryId").get().build()
                        val currentData = client.newCall(getReq).execute().use { getResp ->
                            if (getResp.isSuccessful) {
                                JSONObject(getResp.body?.string() ?: "{}").optJSONObject("data") ?: JSONObject()
                            } else JSONObject()
                        }

                        currentData.put(userKey, syncObjectId)
                        val updateBody = JSONObject().apply {
                            put("name", "tablics_cloud_registry_v1")
                            put("data", currentData)
                        }

                        val putReq = Request.Builder()
                            .url("$baseUrl/$masterRegistryId")
                            .put(updateBody.toString().toRequestBody(mediaType))
                            .build()
                        client.newCall(putReq).execute().close()
                    } catch (e: Throwable) {
                        Log.w("CloudSync", "Could not update registry", e)
                    }
                }

                // Also publish real-time notification to user's private topic
                try {
                    val ntfyReq = Request.Builder()
                        .url("https://ntfy.sh/$topic")
                        .post(payloadJson.toRequestBody(mediaType))
                        .header("Title", "Tablics Schedule Sync")
                        .build()
                    client.newCall(ntfyReq).execute().close()
                } catch (e: Throwable) {
                    Log.w("CloudSync", "Could not publish to ntfy", e)
                }

                Result.success(syncObjectId ?: "ok")
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Automatically downloads the schedule for a Google Account:
     * Checks both the real-time channel and the master registry.
     */
    suspend fun downloadUserAccountSchedule(email: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val userKey = "u_" + hashEmail(email)
                val topic = "tablics_$userKey"

                // 1. Try Firebase Firestore first
                try {
                    val db = context?.let {
                        val dbId = it.getString(R.string.firestore_database_id)
                        FirebaseFirestore.getInstance(dbId)
                    }
                    if (db != null) {
                        val doc = db.collection("users").document(userKey).get().await()
                        val firestorePayload = doc.getString("payload")
                        if (!firestorePayload.isNullOrBlank() && (firestorePayload.contains("lessons") || firestorePayload.contains("subject"))) {
                            return@withContext Result.success(firestorePayload)
                        }
                    }
                } catch (e: Throwable) {
                    Log.w("CloudSync", "Firestore fetch: ${e.message}")
                }

                // 2. Try real-time topic (instant)
                try {
                    val pollReq = Request.Builder().url("https://ntfy.sh/$topic/json?poll=1&since=all").get().build()
                    client.newCall(pollReq).execute().use { pollResp ->
                        val pollBody = pollResp.body?.string() ?: ""
                        if (pollResp.isSuccessful && pollBody.isNotBlank()) {
                            val lines = pollBody.trim().lines().filter { it.isNotBlank() }
                            for (line in lines.reversed()) {
                                try {
                                    val obj = JSONObject(line)
                                    if (obj.optString("event") == "message" && obj.has("message")) {
                                        val msg = obj.getString("message")
                                        if (msg.contains("lessons") || msg.contains("subject")) {
                                            return@withContext Result.success(msg)
                                        }
                                    }
                                } catch (_: Exception) {}
                            }
                        }
                    }
                } catch (e: Throwable) {
                    Log.w("CloudSync", "Polling ntfy failed, checking registry", e)
                }

                // 3. Fallback to master registry & persistent object
                client.newCall(Request.Builder().url("$baseUrl/$masterRegistryId").get().build())
                    .execute().use { regResp ->
                        if (regResp.isSuccessful) {
                            val regJson = JSONObject(regResp.body?.string() ?: "{}")
                            val dataObj = regJson.optJSONObject("data")
                            val syncId = dataObj?.optString(userKey)
                            if (!syncId.isNullOrBlank()) {
                                return@withContext downloadSchedule(syncId)
                            }
                        }
                    }

                Result.failure(Exception(AppL10nServices.noCloudScheduleForAccount(resolveLang())))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    companion object {
        fun hashEmail(email: String): String {
            val clean = email.lowercase().trim()
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(clean.toByteArray())
            return digest.take(16).fold("") { str, it -> str + "%02x".format(it) }
        }
    }
}
