package com.example.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class BroadcastPollingWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val baseUrl = BuildConfig.TABLICS_SERVER_URL.trimEnd('/')
        if (baseUrl.isBlank()) return Result.retry()

        return try {
            val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val since = prefs.getLong(KEY_CURSOR, 0L)
            val request = Request.Builder()
                .url("$baseUrl/api/push/updates?since=$since")
                .get()
                .build()
            val response = OkHttpClient.Builder()
                .callTimeout(20, TimeUnit.SECONDS)
                .build()
                .newCall(request)
                .execute()

            response.use { res ->
                if (!res.isSuccessful) return if (res.code in 400..499) Result.failure() else Result.retry()
                val payload = res.body?.string() ?: return Result.retry()
                val json = JSONObject(payload)
                if (!json.optBoolean("ok")) return Result.retry()
                val updates = json.optJSONArray("updates") ?: return Result.success()
                val shown = prefs.getStringSet(KEY_SHOWN, emptySet())?.toMutableSet() ?: mutableSetOf()
                var newest = since

                for (i in 0 until updates.length()) {
                    val item = updates.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    val title = item.optString("title")
                    val body = item.optString("body")
                    val sentAt = item.optLong("sentAtMs", 0L)
                    if (id.isBlank() || title.isBlank() || body.isBlank()) continue
                    if (id !in shown) {
                        NotificationHelper.showBroadcastNotification(
                            applicationContext, title, body, item.optString("url"),
                            notificationId = id.hashCode()
                        )
                        shown.add(id)
                    }
                    if (sentAt > newest) newest = sentAt
                }

                // Keep a bounded de-duplication set. Cursor advances only after successful parsing.
                prefs.edit()
                    .putStringSet(KEY_SHOWN, shown.toList().takeLast(100).toSet())
                    .putLong(KEY_CURSOR, newest)
                    .apply()
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val PREFS = "tablics_broadcast_polling"
        private const val KEY_CURSOR = "last_sent_at_ms"
        private const val KEY_SHOWN = "shown_broadcast_ids"
    }
}
