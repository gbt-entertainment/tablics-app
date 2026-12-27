package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.classroom.PersistentServerConfig
import com.example.data.mcp.OAuthBrowserLauncher
import com.example.data.mcp.SchoolEvent
import com.example.ui.McpUiState
import com.example.ui.localization.AppL10nDialogs
import com.example.ui.localization.AppL10nMcp
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun McpChatGptSection(
    cardId: String,
    hasAccountPassword: Boolean,
    hasSessionPassword: Boolean,
    mcpUrl: String,
    mcpState: McpUiState,
    schoolEvents: List<SchoolEvent>,
    onGenerateLinkCode: (password: String, label: String) -> Unit,
    onGenerateDirectToken: (password: String, label: String) -> Unit,
    onLoadTokens: (password: String) -> Unit,
    onRevokeToken: (tokenId: String?, revokeAll: Boolean) -> Unit,
    onClearSecret: () -> Unit,
    onAddSchoolEvent: (SchoolEvent) -> Unit,
    onDeleteSchoolEvent: (String) -> Unit,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAuthDialog by remember { mutableStateOf(false) }
    var authDialogMode by remember { mutableStateOf("connect") } // "connect" | "sessions"
    var showAddEventDialog by remember { mutableStateOf(false) }

    fun copyText(label: String, value: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, AppL10nMcp.copiedToast(language), Toast.LENGTH_SHORT).show()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .bubbleGlow(elevation = 10.dp, glowAlpha = 0.16f)
            .clip(BubbleShapes.Card),
        shape = BubbleShapes.Card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = bubbleGlowBorder(alpha = 0.32f),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppL10nMcp.sectionTitle(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Asia/Baku • UTC+4 • OAuth 2.1",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Text(
                text = AppL10nMcp.sectionSubtitle(language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = BubbleShapes.Inner,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = AppL10nMcp.consentAppLinksHint(language),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            OAuthBrowserLauncher.openExternalUrl(
                                context,
                                "${PersistentServerConfig.customServerBaseUrl().trimEnd('/')}/privacy"
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mcp_privacy_policy_btn")
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(AppL10nMcp.consentPrivacyBtn(language), fontSize = 11.sp)
                    }
                }
            }

            // MCP URL pill with copy
            Surface(
                shape = BubbleShapes.Inner,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppL10nMcp.endpointLabel(language),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = mcpUrl,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { copyText("Tablics MCP URL", mcpUrl) },
                        modifier = Modifier.testTag("mcp_copy_url_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = AppL10nMcp.copyUrl(language),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Connect & Connections buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (!hasAccountPassword) {
                            Toast.makeText(context, AppL10nMcp.errNeedAccount(language), Toast.LENGTH_SHORT).show()
                        } else {
                            authDialogMode = "connect"
                            showAuthDialog = true
                        }
                    },
                    enabled = !mcpState.isLoading,
                    shape = BubbleShapes.Pill,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("mcp_connect_btn")
                ) {
                    if (mcpState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = AppL10nMcp.connectBtn(language),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                FilledTonalButton(
                    onClick = {
                        if (!hasAccountPassword) {
                            Toast.makeText(context, AppL10nMcp.errNeedAccount(language), Toast.LENGTH_SHORT).show()
                        } else {
                            authDialogMode = "sessions"
                            showAuthDialog = true
                        }
                    },
                    enabled = !mcpState.isLoading,
                    shape = BubbleShapes.Pill,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mcp_sessions_btn")
                ) {
                    Icon(Icons.Default.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(AppL10nMcp.sessionsBtn(language), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Transient one-time link code display
            AnimatedVisibility(visible = mcpState.linkCode != null) {
                mcpState.linkCode?.let { code ->
                    Surface(
                        shape = BubbleShapes.Inner,
                        color = Color(0xFF10B981).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = AppL10nMcp.linkCodeReadyTitle(language),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF047857)
                            )
                            Text(
                                text = code.code,
                                fontSize = 26.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 4.sp,
                                modifier = Modifier.testTag("mcp_generated_link_code")
                            )
                            Text(
                                text = AppL10nMcp.linkCodeHint(language),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { copyText("Tablics Link Code", code.code) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(AppL10nMcp.copyUrl(language).replace("URL", "").trim())
                                }
                                TextButton(
                                    onClick = onClearSecret,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(AppL10nMcp.hideSecretBtn(language))
                                }
                            }
                        }
                    }
                }
            }

            // Transient one-time personal Bearer token display
            AnimatedVisibility(visible = mcpState.directToken != null) {
                mcpState.directToken?.let { tok ->
                    Surface(
                        shape = BubbleShapes.Inner,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = AppL10nMcp.tokenReadyTitle(language),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = tok.token,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("mcp_generated_token")
                            )
                            Text(
                                text = AppL10nMcp.tokenReadyHint(language),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { copyText("Tablics Bearer Token", tok.token) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(Strings.save(language).ifBlank { "Copy" })
                                }
                                TextButton(
                                    onClick = onClearSecret,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(AppL10nMcp.hideSecretBtn(language))
                                }
                            }
                        }
                    }
                }
            }

            // Error / Status message
            AnimatedVisibility(visible = !mcpState.error.isNullOrBlank()) {
                Surface(
                    shape = BubbleShapes.Inner,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = mcpState.error.orEmpty(),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Loaded active sessions
            AnimatedVisibility(visible = mcpState.sessionsLoaded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = AppL10nMcp.activeSessionsTitle(language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (mcpState.tokens.isNotEmpty() && hasSessionPassword) {
                            TextButton(
                                onClick = { onRevokeToken(null, true) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(AppL10nMcp.revokeAllBtn(language), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                        }
                    }
                    if (mcpState.tokens.isEmpty()) {
                        Text(
                            text = AppL10nMcp.noActiveSessions(language),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        mcpState.tokens.forEach { token ->
                            Surface(
                                shape = BubbleShapes.Inner,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(token.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(token.prefix, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(
                                        onClick = {
                                            if (hasSessionPassword) {
                                                onRevokeToken(token.tokenId, false)
                                            } else {
                                                authDialogMode = "sessions"
                                                showAuthDialog = true
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(AppL10nMcp.revokeBtn(language), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // School events section (synced to Cloudflare KV -> MCP get_school_events)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = AppL10nMcp.eventsTitle(language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = { showAddEventDialog = true },
                    modifier = Modifier.testTag("mcp_add_event_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = AppL10nMcp.addEventBtn(language))
                }
            }

            if (schoolEvents.isEmpty()) {
                Text(
                    text = AppL10nMcp.noEventsText(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                schoolEvents.forEach { ev ->
                    Surface(
                        shape = BubbleShapes.Inner,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                val meta = listOfNotNull(
                                    ev.date.takeIf { it.isNotBlank() },
                                    ev.startTime.takeIf { it.isNotBlank() },
                                    ev.location.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                Text(meta, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteSchoolEvent(ev.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = Strings.delete(language),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Natural-language example chips
            Text(
                text = AppL10nMcp.examplesTitle(language),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppL10nMcp.examplePrompts(language).forEach { prompt ->
                    Surface(
                        onClick = { copyText("ChatGPT Prompt", prompt) },
                        shape = BubbleShapes.Pill,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(prompt, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }

    if (showAuthDialog) {
        var password by remember { mutableStateOf("") }
        var label by remember { mutableStateOf("ChatGPT") }
        var useDirectToken by remember { mutableStateOf(false) }

        DisposableEffect(Unit) {
            onDispose { password = "" }
        }

        AlertDialog(
            onDismissRequest = {
                password = ""
                showAuthDialog = false
            },
            shape = BubbleShapes.Card,
            title = { Text(AppL10nMcp.dialogTitle(language), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = AppL10nMcp.dialogDesc(cardId, language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (authDialogMode == "connect") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !useDirectToken,
                                onClick = { useDirectToken = false },
                                label = { Text(AppL10nMcp.modeLinkCode(language), fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = useDirectToken,
                                onClick = { useDirectToken = true },
                                label = { Text(AppL10nMcp.modeDirectToken(language), fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        OutlinedTextField(
                            value = label,
                            onValueChange = { label = it },
                            label = { Text(AppL10nMcp.labelField(language)) },
                            singleLine = true,
                            shape = BubbleShapes.Pill,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(AppL10nMcp.passwordLabel(language)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = BubbleShapes.Pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mcp_password_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val submittedPassword = password
                        password = ""
                        if (authDialogMode == "sessions") {
                            onLoadTokens(submittedPassword)
                        } else if (useDirectToken) {
                            onGenerateDirectToken(submittedPassword, label)
                        } else {
                            onGenerateLinkCode(submittedPassword, label)
                        }
                        showAuthDialog = false
                    },
                    enabled = password.isNotEmpty(),
                    shape = BubbleShapes.Pill
                ) {
                    Text(
                        if (authDialogMode == "sessions") AppL10nMcp.loadSessionsBtn(language)
                        else AppL10nMcp.generateBtn(language)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    password = ""
                    showAuthDialog = false
                }) {
                    Text(AppL10nDialogs.closeBtn(language))
                }
            }
        )
    }

    if (showAddEventDialog) {
        val defaultDate = remember {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Baku")
            }.format(Date())
        }
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(defaultDate) }
        var time by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var dateError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddEventDialog = false },
            shape = BubbleShapes.Card,
            title = { Text(AppL10nMcp.addEventBtn(language), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(AppL10nMcp.eventTitleLabel(language)) },
                        singleLine = true,
                        shape = BubbleShapes.Pill,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it; dateError = false },
                        label = { Text(AppL10nMcp.eventDateLabel(language)) },
                        isError = dateError,
                        supportingText = if (dateError) ({ Text(AppL10nMcp.errInvalidDate(language)) }) else null,
                        singleLine = true,
                        shape = BubbleShapes.Pill,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        label = { Text(AppL10nMcp.eventTimeLabel(language)) },
                        singleLine = true,
                        shape = BubbleShapes.Pill,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text(AppL10nMcp.eventLocationLabel(language)) },
                        singleLine = true,
                        shape = BubbleShapes.Pill,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(AppL10nMcp.eventDescLabel(language)) },
                        shape = BubbleShapes.Inner,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!SchoolEvent.isValidDate(date)) {
                            dateError = true
                            return@Button
                        }
                        if (title.isNotBlank()) {
                            onAddSchoolEvent(
                                SchoolEvent(
                                    title = title.trim(),
                                    date = date.trim(),
                                    startTime = time.trim(),
                                    location = location.trim(),
                                    description = description.trim()
                                )
                            )
                            showAddEventDialog = false
                        }
                    },
                    enabled = title.isNotBlank(),
                    shape = BubbleShapes.Pill
                ) {
                    Text(Strings.save(language))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddEventDialog = false }) {
                    Text(AppL10nDialogs.closeBtn(language))
                }
            }
        )
    }
}
