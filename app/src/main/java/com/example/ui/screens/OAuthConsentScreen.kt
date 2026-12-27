package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.OAuthConsentUiState
import com.example.ui.localization.AppL10nMcp
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder
import kotlinx.coroutines.delay

@Composable
fun OAuthConsentScreen(
    state: OAuthConsentUiState,
    defaultIdentifier: String,
    language: AppLanguage,
    onApprove: (identifier: String, password: String) -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    onOpenInBrowser: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val request = state.request
    var identifier by remember(request?.clientId, request?.state) { mutableStateOf(defaultIdentifier) }
    var password by remember(request?.clientId, request?.state) { mutableStateOf("") }
    DisposableEffect(Unit) {
        onDispose { password = "" }
    }
    var localError by remember(state.error) { mutableStateOf<String?>(null) }
    var remainingSec by remember(request?.expiresAtMs) {
        mutableLongStateOf(request?.remainingSeconds() ?: 0L)
    }

    LaunchedEffect(request?.expiresAtMs) {
        val req = request ?: return@LaunchedEffect
        while (true) {
            val left = req.remainingSeconds()
            remainingSec = left
            if (left <= 0L) break
            delay(1_000L)
        }
    }

    val isExpired = request != null && remainingSec <= 0L

    BackHandler {
        password = ""
        if (request != null && !isExpired && !state.isSubmitting) {
            onCancel()
        } else {
            onDismiss()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .bubbleGlow(elevation = 16.dp, glowAlpha = 0.2f)
                .clip(BubbleShapes.Card),
            shape = BubbleShapes.Card,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = bubbleGlowBorder(alpha = 0.38f),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (request == null || isExpired) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (request == null || isExpired) Icons.Default.ErrorOutline else Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = if (request == null || isExpired) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // Invalid link state
                if (request == null) {
                    Text(
                        text = AppL10nMcp.consentInvalidTitle(language),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = state.error ?: AppL10nMcp.consentSessionExpired(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onDismiss,
                        shape = BubbleShapes.Pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("oauth_consent_close_btn")
                    ) {
                        Text(AppL10nMcp.consentCloseBtn(language), fontWeight = FontWeight.Bold)
                    }
                    return@Column
                }

                // Security badge
                Surface(
                    shape = BubbleShapes.Pill,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = AppL10nMcp.consentBadge(language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                // Title matching user spec
                Text(
                    text = AppL10nMcp.consentTitle(state.clientName, language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("oauth_consent_title")
                )

                // Session expiry countdown pill
                Surface(
                    shape = BubbleShapes.Pill,
                    color = if (isExpired) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    }
                ) {
                    val mm = (remainingSec / 60L).toString().padStart(2, '0')
                    val ss = (remainingSec % 60L).toString().padStart(2, '0')
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = if (isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isExpired) {
                                AppL10nMcp.consentSessionExpired(language)
                            } else {
                                AppL10nMcp.consentSessionExpires("$mm:$ss", language)
                            },
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = if (isExpired) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.isLoadingSession) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = AppL10nMcp.consentChecking(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Requested scopes box
                Surface(
                    shape = BubbleShapes.Inner,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = AppL10nMcp.consentSubtitle(language),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        val activeScopes = state.scopes.ifEmpty { request.scopes }
                        if ("schedule:read" in activeScopes) {
                            ConsentScopeRow(Icons.Default.CalendarMonth, AppL10nMcp.scopeSchedule(language))
                        }
                        if ("homework:read" in activeScopes) {
                            ConsentScopeRow(Icons.Default.MenuBook, AppL10nMcp.scopeHomework(language))
                        }
                        if ("schedule:read" in activeScopes) {
                            ConsentScopeRow(Icons.Default.Schedule, AppL10nMcp.scopeNextLesson(language))
                        }
                        if ("events:read" in activeScopes) {
                            ConsentScopeRow(Icons.Default.Event, AppL10nMcp.scopeEvents(language))
                        }
                        if ("profile:read" in activeScopes) {
                            ConsentScopeRow(Icons.Default.Person, AppL10nMcp.scopeProfile(language))
                        }
                    }
                }

                // Credentials inputs for direct Cloudflare verification
                if (!isExpired && !state.sessionRejected) {
                    OutlinedTextField(
                        value = identifier,
                        onValueChange = {
                            identifier = it
                            localError = null
                        },
                        label = { Text(AppL10nMcp.consentIdentifierLabel(language)) },
                        singleLine = true,
                        enabled = !state.isSubmitting && !state.isLoadingSession,
                        shape = BubbleShapes.Pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("oauth_identifier_input")
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            localError = null
                        },
                        label = { Text(AppL10nMcp.consentPasswordLabel(language)) },
                        singleLine = true,
                        enabled = !state.isSubmitting && !state.isLoadingSession,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = BubbleShapes.Pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("oauth_password_input")
                    )
                }

                val displayError = localError ?: state.error
                AnimatedVisibility(visible = !displayError.isNullOrBlank()) {
                    Surface(
                        shape = BubbleShapes.Inner,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = displayError.orEmpty(),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Text(
                    text = AppL10nMcp.consentRedirectLabel(request.redirectHost, language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = AppL10nMcp.consentPasswordHint(language),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )

                // Primary action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            password = ""
                            if (state.sessionRejected || isExpired) onDismiss() else onCancel()
                        },
                        enabled = !state.isSubmitting,
                        shape = BubbleShapes.Pill,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("oauth_consent_cancel_btn")
                    ) {
                        Text(
                            text = if (state.sessionRejected || isExpired) {
                                AppL10nMcp.consentCloseBtn(language)
                            } else {
                                AppL10nMcp.consentCancelBtn(language)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!isExpired && !state.sessionRejected) {
                        Button(
                            onClick = {
                                if (identifier.isBlank() || password.isEmpty()) {
                                    localError = AppL10nMcp.consentCredentialsRequired(language)
                                    return@Button
                                }
                                val submittedPassword = password
                                password = ""
                                onApprove(identifier.trim(), submittedPassword)
                            },
                            enabled = !state.isSubmitting && !state.isLoadingSession,
                            shape = BubbleShapes.Pill,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("oauth_consent_allow_btn")
                        ) {
                            if (state.isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(AppL10nMcp.consentAllowBtn(language), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (onOpenInBrowser != null && !isExpired) {
                    Spacer(modifier = Modifier.height(2.dp))
                    TextButton(
                        onClick = {
                            password = ""
                            onOpenInBrowser()
                        },
                        enabled = !state.isSubmitting,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(AppL10nMcp.consentOpenInBrowser(language), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsentScopeRow(icon: ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
