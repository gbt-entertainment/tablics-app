package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.classroom.PersistentServerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

@Composable
fun BroadcastNotificationPermissionCard() {
    if (Build.VERSION.SDK_INT < 33) return

    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted = it }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Push-уведомления Tablics", style = MaterialTheme.typography.titleSmall)
            Text(
                if (granted) "Разрешение на уведомления включено."
                else "Разрешите уведомления, чтобы получать объявления, когда Tablics закрыт.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!granted) {
                OutlinedButton(
                    onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Разрешить уведомления")
                }
            }
        }
    }
}

@Composable
fun AdminBroadcastCard(cardId: String) {
    if (cardId.length != 8) return

    val scope = rememberCoroutineScope()
    val client = remember { PersistentServerConfig.createResilientClient() }
    val jsonMediaType = remember { "application/json; charset=utf-8".toMediaType() }

    var password by remember(cardId) { mutableStateOf("") }
    var title by remember(cardId) { mutableStateOf("") }
    var message by remember(cardId) { mutableStateOf("") }
    var url by remember(cardId) { mutableStateOf("") }
    var authorized by remember(cardId) { mutableStateOf(false) }
    var busy by remember(cardId) { mutableStateOf(false) }
    var status by remember(cardId) { mutableStateOf("") }
    var showConfirm by remember(cardId) { mutableStateOf(false) }

    suspend fun post(path: String, payload: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${PersistentServerConfig.customServerBaseUrl()}$path")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            val parsed = JSONObject(raw.ifBlank { "{}" })
            if (!response.isSuccessful) {
                throw IllegalStateException(parsed.optString("error").ifBlank { "Ошибка сервера: ${response.code}" })
            }
            parsed
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Рассылка объявлений", style = MaterialTheme.typography.titleMedium)
            Text(
                "Отправка объявлений всем пользователям Tablics через Cloudflare. Доступ администратора проверяется сервером.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!authorized) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; status = "" },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Пароль аккаунта") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = !busy
                )
                Button(
                    onClick = {
                        scope.launch {
                            busy = true
                            status = ""
                            try {
                                val result = post(
                                    "/api/push/admin-check",
                                    JSONObject().put("cardId", cardId).put("password", password)
                                )
                                authorized = result.optBoolean("isAdmin")
                                status = if (authorized) "Доступ администратора подтверждён." else "Нет прав администратора."
                            } catch (error: Exception) {
                                status = error.message ?: "Не удалось проверить доступ."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = password.isNotEmpty() && !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (busy) "Проверка…" else "Проверить доступ")
                }
            } else {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Заголовок") },
                    singleLine = true,
                    enabled = !busy
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(500) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Текст объявления") },
                    minLines = 3,
                    enabled = !busy
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Ссылка (необязательно, HTTPS)") },
                    singleLine = true,
                    enabled = !busy
                )
                Button(
                    onClick = { showConfirm = true },
                    enabled = title.isNotBlank() && message.isNotBlank() && !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (busy) "Отправка…" else "Отправить всем")
                }
                TextButton(
                    onClick = {
                        authorized = false
                        password = ""
                        title = ""
                        message = ""
                        url = ""
                        status = ""
                    },
                    enabled = !busy
                ) {
                    Text("Закрыть панель администратора")
                }
            }

            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
    Spacer(modifier = Modifier.height(4.dp))

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { if (!busy) showConfirm = false },
            title = { Text("Подтвердить рассылку?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title.trim(), style = MaterialTheme.typography.titleSmall)
                    Text(message.trim(), style = MaterialTheme.typography.bodyMedium)
                    if (url.isNotBlank()) {
                        Text(url.trim(), style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "Уведомление будет отправлено всем подписанным устройствам Tablics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        scope.launch {
                            busy = true
                            status = ""
                            try {
                                post(
                                    "/api/push/broadcast",
                                    JSONObject()
                                        .put("cardId", cardId)
                                        .put("password", password)
                                        .put("title", title.trim())
                                        .put("body", message.trim())
                                        .put("url", url.trim())
                                )
                                status = "Объявление сохранено в Cloudflare. Пользователи получат его при следующей проверке приложения (обычно от 15 минут и дольше)."
                                title = ""
                                message = ""
                                url = ""
                                showConfirm = false
                            } catch (error: Exception) {
                                status = error.message ?: "Не удалось отправить рассылку."
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text(if (busy) "Отправка…" else "Отправить")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !busy,
                    onClick = { showConfirm = false }
                ) {
                    Text("Отмена")
                }
            }
        )
    }
}
