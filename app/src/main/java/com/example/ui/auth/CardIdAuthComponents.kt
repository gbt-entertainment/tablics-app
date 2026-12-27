package com.example.ui.auth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Timer
import com.example.data.auth.EmailVerificationService
import com.example.data.idcard.StudentIdCardData
import com.example.ui.CardAuthUiState
import com.example.ui.EmailVerificationUiState
import com.example.ui.PendingLoginVerification
import com.example.ui.components.StudentIdCardGraphic
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.AppL10nAuth
import com.example.ui.localization.AppL10nDialogs
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AuthModeToggleHeader(
    isLoginMode: Boolean,
    onSelectMode: (Boolean) -> Unit,
    language: AppLanguage = Strings.currentLanguage(LocalContext.current),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .height(54.dp)
            .bubbleGlow(shape = BubbleShapes.Pill, elevation = 10.dp, glowAlpha = 0.16f),
        shape = BubbleShapes.Pill,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = bubbleGlowBorder(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AuthModeChip(
                text = AppL10nAuth.tabRegister(language),
                selected = !isLoginMode,
                onClick = { onSelectMode(false) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("auth_mode_register_tab")
            )
            AuthModeChip(
                text = AppL10nAuth.tabLoginByCardId(language),
                selected = isLoginMode,
                onClick = { onSelectMode(true) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("auth_mode_login_tab")
            )
        }
    }
}

@Composable
private fun AuthModeChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(BubbleShapes.Pill)
            .clickable(onClick = onClick),
        shape = BubbleShapes.Pill,
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        shadowElevation = if (selected) 6.dp else 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CardIdLoginPane(
    authUiState: CardAuthUiState,
    onSubmitLogin: (cardId: String, password: String) -> Unit,
    onSwitchToRegister: () -> Unit,
    onClearError: () -> Unit,
    language: AppLanguage = Strings.currentLanguage(LocalContext.current),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var cardIdInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val isLoading = authUiState is CardAuthUiState.Loading
    val cleanId = cardIdInput.trim().uppercase(Locale.US)
    val canSubmit = cleanId.length == 8 && passwordInput.isNotEmpty() && !isLoading

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        AuroraIdHeroBanner(previewCardId = cleanId, language = language)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .bubbleGlow(shape = BubbleShapes.Card, elevation = 14.dp, glowAlpha = 0.18f),
            shape = BubbleShapes.Card,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = bubbleGlowBorder(alpha = 0.34f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = AppL10nAuth.accountSignInTitle(language),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = AppL10nAuth.accountSignInSub(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = cardIdInput,
                    onValueChange = { raw ->
                        val filtered = raw.uppercase(Locale.US)
                            .filter { it.isLetterOrDigit() }
                            .take(8)
                        cardIdInput = filtered
                        if (authUiState is CardAuthUiState.Error) onClearError()
                    },
                    label = { Text(AppL10nAuth.cardIdFieldLabel(language)) },
                    placeholder = { Text(AppL10nAuth.cardIdPlaceholder(language)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Badge,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val pasted = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                val normalized = pasted.uppercase(Locale.US)
                                    .filter { it.isLetterOrDigit() }
                                    .take(8)
                                if (normalized.isNotEmpty()) {
                                    cardIdInput = normalized
                                    if (authUiState is CardAuthUiState.Error) onClearError()
                                } else {
                                    Toast.makeText(context, AppL10nAuth.clipboardEmpty(language), Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.testTag("login_paste_id_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = AppL10nAuth.pasteIdCd(language)
                            )
                        }
                    },
                    singleLine = true,
                    enabled = !isLoading,
                    supportingText = {
                        Text(AppL10nAuth.cardIdSupporting(cleanId.length, language))
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Next
                    ),
                    shape = BubbleShapes.Pill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_card_id_input")
                )

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = {
                        passwordInput = it
                        if (authUiState is CardAuthUiState.Error) onClearError()
                    },
                    label = { Text(AppL10nAuth.accountPasswordLabel(language)) },
                    placeholder = { Text(AppL10nAuth.enterPasswordPlaceholder(language)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("login_toggle_password_visibility")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) AppL10nAuth.hidePasswordCd(language) else AppL10nAuth.showPasswordCd(language)
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canSubmit) onSubmitLogin(cleanId, passwordInput)
                        }
                    ),
                    shape = BubbleShapes.Pill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_password_input")
                )

                AuthStatusBanner(authUiState = authUiState)

                Button(
                    onClick = { onSubmitLogin(cleanId, passwordInput) },
                    enabled = canSubmit,
                    shape = BubbleShapes.Pill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .bubbleGlow(shape = BubbleShapes.Pill, elevation = 10.dp, glowAlpha = 0.24f)
                        .testTag("login_submit_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(AppL10nAuth.loggingIn(language), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppL10nAuth.signInWithCardIdBtn(language), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(
                    onClick = onSwitchToRegister,
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("login_to_register_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(AppL10nAuth.noCardIdCreateAccount(language), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun AuroraIdHeroBanner(
    previewCardId: String,
    language: AppLanguage = AppLanguage.RU,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "login_aurora")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .height(188.dp)
            .shadow(18.dp, shape = BubbleShapes.Card, spotColor = Color(0xFF10B981).copy(alpha = 0.32f))
            .clip(BubbleShapes.Card),
        shape = BubbleShapes.Card,
        color = Color(0xFF071026),
        border = BorderStroke(
            1.4.dp,
            Brush.linearGradient(
                listOf(
                    Color(0xFF34D399).copy(alpha = 0.7f),
                    Color(0xFF38BDF8).copy(alpha = 0.6f),
                    Color(0xFFA78BFA).copy(alpha = 0.7f)
                )
            )
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF04091B), Color(0xFF0B1938), Color(0xFF121F44))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF10B981).copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(w * (0.25f + 0.14f * sin(phase)), h * 0.3f),
                        radius = w * 0.65f
                    ),
                    center = Offset(w * (0.25f + 0.14f * sin(phase)), h * 0.3f),
                    radius = w * 0.65f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF8B5CF6).copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(w * (0.76f + 0.10f * cos(phase)), h * 0.35f),
                        radius = w * 0.58f
                    ),
                    center = Offset(w * (0.76f + 0.10f * cos(phase)), h * 0.35f),
                    radius = w * 0.58f
                )
                val ribbon = Path().apply {
                    moveTo(0f, h * 0.62f)
                    cubicTo(
                        w * 0.32f, h * (0.36f + 0.08f * sin(phase)),
                        w * 0.68f, h * (0.78f - 0.08f * cos(phase)),
                        w, h * 0.44f
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = ribbon,
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF34D399).copy(alpha = 0.22f), Color.Transparent)
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = BubbleShapes.Pill,
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = Color(0xFF6EE7B7),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = AppL10nAuth.cloudServerSecureHeader(language),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Miniature metallic TABLICS ID preview pill card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(104.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFD6D9DF).copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.78f)),
                    shadowElevation = 10.dp
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF47484C), Color(0xFF61636A))
                                    )
                                )
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "T A B L I C S  •  I D",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.6.sp
                                )
                                Text(
                                    text = "STUDENT PASS",
                                    color = Color(0xFF6EE7B7),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                val displayedId = if (previewCardId.isNotEmpty()) {
                                    previewCardId.padEnd(8, '•')
                                } else {
                                    "••••••••"
                                }
                                Text(
                                    text = "ID: $displayedId",
                                    color = Color(0xFF1F2329),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "5451 8821 •••• ••••",
                                    color = Color(0xFF4B5563),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1E293B).copy(alpha = 0.12f),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Key,
                                        contentDescription = null,
                                        tint = Color(0xFF1E293B),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmailVerificationSection(
    state: EmailVerificationUiState,
    title: String,
    subtitle: String,
    emailReadOnly: Boolean,
    onEmailChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onVerifyCode: () -> Unit,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val canSend = !state.isSending && !state.isVerifying && state.resendSecondsLeft == 0 && state.email.isNotBlank()
    val canVerify = !state.isVerifying && !state.isSending && state.code.length == EmailVerificationService.CODE_LENGTH

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = BubbleShapes.Inner,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = bubbleGlowBorder(alpha = if (state.isVerified) 0.55f else 0.28f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (state.isVerified) Icons.Default.MarkEmailRead else Icons.Default.Email,
                    contentDescription = null,
                    tint = if (state.isVerified) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.email,
                onValueChange = onEmailChange,
                label = { Text(AppL10nAuth.emailFieldLabel(language)) },
                placeholder = { Text(AppL10nAuth.emailFieldPlaceholder(language)) },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                singleLine = true,
                readOnly = emailReadOnly,
                enabled = !state.isSending && !state.isVerifying,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done
                ),
                shape = BubbleShapes.Pill,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("email_verify_input")
            )

            AnimatedVisibility(visible = !state.isVerified) {
                FilledTonalButton(
                    onClick = onSendCode,
                    enabled = canSend,
                    shape = BubbleShapes.Pill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("email_send_code_btn")
                ) {
                    when {
                        state.isSending -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppL10nAuth.sendingCode(language), fontWeight = FontWeight.Bold)
                        }
                        state.resendSecondsLeft > 0 -> {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = AppL10nAuth.resendCodeTimer(state.resendSecondsLeft, language),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        else -> {
                            Text(
                                text = if (state.codeSent) {
                                    AppL10nAuth.resendCodeBtn(language)
                                } else {
                                    AppL10nAuth.sendCodeBtn(language)
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.codeSent && !state.isVerified) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = BubbleShapes.Inner,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = AppL10nAuth.codeSentInfo(state.email, language),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    OutlinedTextField(
                        value = state.code,
                        onValueChange = onCodeChange,
                        label = { Text(AppL10nAuth.codeFieldLabel(language)) },
                        placeholder = { Text(AppL10nAuth.codeFieldPlaceholder(language)) },
                        supportingText = {
                            Text(AppL10nAuth.codeSupporting(state.code.length, language))
                        },
                        singleLine = true,
                        enabled = !state.isVerifying && !state.isSending,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 4.sp,
                            textAlign = TextAlign.Center
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (canVerify) onVerifyCode() }
                        ),
                        shape = BubbleShapes.Pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_code_input")
                    )

                    Button(
                        onClick = onVerifyCode,
                        enabled = canVerify,
                        shape = BubbleShapes.Pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("email_verify_code_btn")
                    ) {
                        if (state.isVerifying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppL10nAuth.verifyingCode(language), fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppL10nAuth.verifyCodeBtn(language), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.isVerified) {
                Surface(
                    shape = BubbleShapes.Inner,
                    color = Color(0xFF10B981).copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("email_verified_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = AppL10nAuth.emailVerifiedBadge(
                                state.verifiedEmail.ifBlank { state.email },
                                language
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            AnimatedVisibility(visible = !state.error.isNullOrBlank()) {
                Surface(
                    shape = BubbleShapes.Inner,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("email_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = state.error.orEmpty(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LoginEmailVerificationStep(
    pending: PendingLoginVerification,
    state: EmailVerificationUiState,
    onEmailChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onVerifyCode: () -> Unit,
    onSkipLegacy: () -> Unit,
    onBack: () -> Unit,
    language: AppLanguage = Strings.currentLanguage(LocalContext.current),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .bubbleGlow(shape = BubbleShapes.Card, elevation = 14.dp, glowAlpha = 0.18f),
            shape = BubbleShapes.Card,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = bubbleGlowBorder(alpha = 0.34f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = BubbleShapes.Pill,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "ID: ${pending.record.cardId}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Text(
                    text = if (pending.isLegacyUnverified) {
                        AppL10nAuth.emailVerificationLegacyTitle(language)
                    } else {
                        AppL10nAuth.emailVerificationLoginTitle(language)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    text = if (pending.isLegacyUnverified) {
                        AppL10nAuth.emailVerificationLegacySub(language)
                    } else {
                        AppL10nAuth.emailVerificationLoginSub(language)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                EmailVerificationSection(
                    state = state,
                    title = AppL10nAuth.emailVerificationTitle(language),
                    subtitle = "",
                    emailReadOnly = pending.requiresEmailVerification,
                    onEmailChange = onEmailChange,
                    onCodeChange = onCodeChange,
                    onSendCode = onSendCode,
                    onVerifyCode = onVerifyCode,
                    language = language
                )

                if (pending.isLegacyUnverified) {
                    FilledTonalButton(
                        onClick = onSkipLegacy,
                        enabled = !state.isSending && !state.isVerifying,
                        shape = BubbleShapes.Pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("email_skip_legacy_btn")
                    ) {
                        Text(AppL10nAuth.continueLaterBtn(language), fontWeight = FontWeight.SemiBold)
                    }
                }

                TextButton(
                    onClick = onBack,
                    enabled = !state.isSending && !state.isVerifying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("email_verify_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(AppL10nAuth.changeAccountBtn(language))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun RegistrationIdCardPasswordStep(
    cardData: StudentIdCardData,
    firstName: String,
    surname: String,
    authUiState: CardAuthUiState,
    emailVerificationState: EmailVerificationUiState,
    onEmailChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onVerifyCode: () -> Unit,
    onPickPhoto: () -> Unit,
    onRegenerateId: () -> Unit,
    onSubmit: (password: String) -> Unit,
    onBack: () -> Unit,
    language: AppLanguage = Strings.currentLanguage(LocalContext.current),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val previewCard = remember(cardData, firstName, surname) {
        cardData.copy(firstName = firstName.trim(), surname = surname.trim())
    }
    val isLoading = authUiState is CardAuthUiState.Loading
    val strength = remember(password, language) { computePasswordStrength(password, language) }
    val animatedStrength by animateFloatAsState(
        targetValue = strength.progress,
        animationSpec = tween(250),
        label = "pwd_strength"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = AppL10nAuth.yourCardAndPwdTitle(language),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )

        Text(
            text = AppL10nAuth.save8CharCardIdSub(language),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        StudentIdCardGraphic(
            data = previewCard,
            onPickPhoto = onPickPhoto,
            language = language,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
        )

        // ID copy & regenerate bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            shape = BubbleShapes.Pill,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = bubbleGlowBorder(alpha = 0.32f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppL10nAuth.idForLoginLabel(language),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = previewCard.cardId,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("register_issued_card_id")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Tablics ID", previewCard.cardId))
                            Toast.makeText(context, AppL10nAuth.idCopiedToast(previewCard.cardId, language), Toast.LENGTH_SHORT).show()
                        },
                        shape = BubbleShapes.Pill,
                        modifier = Modifier.testTag("register_copy_id_btn")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = AppL10nAuth.copyIdCd(language), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(AppL10nAuth.copyShort(language), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(
                        onClick = onRegenerateId,
                        enabled = !isLoading,
                        modifier = Modifier.testTag("register_regenerate_id_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = AppL10nAuth.regenerateIdCd(language))
                    }
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .bubbleGlow(shape = BubbleShapes.Card, elevation = 10.dp, glowAlpha = 0.14f),
            shape = BubbleShapes.Card,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = bubbleGlowBorder(alpha = 0.28f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        localError = null
                    },
                    label = { Text(AppL10nAuth.createPasswordMin6(language)) },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) AppL10nAuth.hidePasswordCd(language) else AppL10nAuth.showPasswordCd(language)
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    shape = BubbleShapes.Pill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_password_input")
                )

                if (password.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { animatedStrength },
                            color = strength.color,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(BubbleShapes.Pill)
                        )
                        Text(
                            text = AppL10nAuth.passwordStrengthPrefix(strength.label, language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = strength.color
                        )
                    }
                }

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        localError = null
                    },
                    label = { Text(AppL10nAuth.repeatPassword(language)) },
                    leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null) },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isLoading,
                    isError = confirmPassword.isNotEmpty() && confirmPassword != password,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    shape = BubbleShapes.Pill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_confirm_password_input")
                )

                if (localError != null) {
                    Text(
                        text = localError!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                AuthStatusBanner(authUiState = authUiState)

                EmailVerificationSection(
                    state = emailVerificationState,
                    title = AppL10nAuth.emailVerificationTitle(language),
                    subtitle = AppL10nAuth.emailVerificationSub(language),
                    emailReadOnly = false,
                    onEmailChange = onEmailChange,
                    onCodeChange = onCodeChange,
                    onSendCode = onSendCode,
                    onVerifyCode = onVerifyCode,
                    language = language
                )

                Surface(
                    shape = BubbleShapes.Inner,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = AppL10nAuth.cloudAccountNotice(language),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        if (!emailVerificationState.isVerified) {
            Text(
                text = AppL10nAuth.registrationVerifyEmailHint(language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
            )
        }

        Button(
            onClick = {
                when {
                    password.length < 6 -> localError = AppL10nAuth.errPasswordMin6(language)
                    password != confirmPassword -> localError = AppL10nAuth.errPasswordsMismatch(language)
                    !emailVerificationState.isVerified -> localError = AppL10nAuth.errVerifyEmailFirst(language)
                    else -> {
                        localError = null
                        onSubmit(password)
                    }
                }
            },
            enabled = !isLoading && emailVerificationState.isVerified,
            shape = BubbleShapes.Pill,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .height(54.dp)
                .bubbleGlow(shape = BubbleShapes.Pill, elevation = 10.dp, glowAlpha = 0.25f)
                .testTag("register_create_account_btn")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(AppL10nAuth.savingToServer(language), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            } else {
                Text(AppL10nAuth.createAccountAndSave(language), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        TextButton(
            onClick = onBack,
            enabled = !isLoading,
            modifier = Modifier.height(48.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(Strings.back(language))
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun CardPasswordDialog(
    cardId: String,
    hasExistingPassword: Boolean,
    authUiState: CardAuthUiState,
    onCreatePassword: (newPassword: String) -> Unit,
    onChangePassword: (oldPassword: String, newPassword: String) -> Unit,
    onDismiss: () -> Unit,
    language: AppLanguage = Strings.currentLanguage(LocalContext.current)
) {
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val isLoading = authUiState is CardAuthUiState.Loading

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        shape = BubbleShapes.Card,
        title = {
            Text(
                text = if (hasExistingPassword) AppL10nAuth.pwdChangeTitle(language) else AppL10nAuth.pwdCreateForIdTitle(cardId, language),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasExistingPassword) {
                        AppL10nAuth.pwdChangeSub(cardId, language)
                    } else {
                        AppL10nAuth.pwdCreateSub(cardId, language)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (hasExistingPassword) {
                    OutlinedTextField(
                        value = oldPassword,
                        onValueChange = { oldPassword = it; localError = null },
                        label = { Text(AppL10nAuth.currentPasswordLabel(language)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = BubbleShapes.Pill,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; localError = null },
                    label = { Text(AppL10nAuth.newPasswordMin6Label(language)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = BubbleShapes.Pill,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; localError = null },
                    label = { Text(AppL10nAuth.repeatNewPasswordLabel(language)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = BubbleShapes.Pill,
                    modifier = Modifier.fillMaxWidth()
                )

                if (localError != null) {
                    Text(
                        text = localError!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }

                AuthStatusBanner(authUiState = authUiState)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        hasExistingPassword && oldPassword.isEmpty() ->
                            localError = AppL10nAuth.errEnterCurrentPwd(language)
                        newPassword.length < 6 ->
                            localError = AppL10nAuth.errMin6Chars(language)
                        newPassword != confirmPassword ->
                            localError = AppL10nAuth.errPasswordsMismatch(language)
                        hasExistingPassword -> {
                            localError = null
                            onChangePassword(oldPassword, newPassword)
                        }
                        else -> {
                            localError = null
                            onCreatePassword(newPassword)
                        }
                    }
                },
                enabled = !isLoading,
                shape = BubbleShapes.Pill
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(Strings.save(language))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text(AppL10nDialogs.closeBtn(language))
            }
        }
    )
}

@Composable
private fun AuthStatusBanner(authUiState: CardAuthUiState) {
    AnimatedVisibility(visible = authUiState !is CardAuthUiState.Idle) {
        when (authUiState) {
            is CardAuthUiState.Loading -> {
                Surface(
                    shape = BubbleShapes.Inner,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.2.dp)
                        Text(
                            text = authUiState.message,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            is CardAuthUiState.Error -> {
                Surface(
                    shape = BubbleShapes.Inner,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = authUiState.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            is CardAuthUiState.Success -> {
                Surface(
                    shape = BubbleShapes.Inner,
                    color = Color(0xFF10B981).copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = authUiState.message,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF065F46)
                        )
                    }
                }
            }
            CardAuthUiState.Idle -> {}
        }
    }
}

private data class PasswordStrength(val progress: Float, val label: String, val color: Color)

private fun computePasswordStrength(password: String, language: AppLanguage): PasswordStrength {
    var score = 0
    if (password.length >= 6) score++
    if (password.length >= 9) score++
    if (password.any { it.isDigit() } && password.any { it.isLetter() }) score++
    if (password.any { !it.isLetterOrDigit() } || (password.any { it.isUpperCase() } && password.any { it.isLowerCase() })) score++
    return when {
        password.length < 6 -> PasswordStrength(0.25f, AppL10nAuth.pwdWeakMin6(language), Color(0xFFEF4444))
        score <= 2 -> PasswordStrength(0.55f, AppL10nAuth.pwdMedium(language), Color(0xFFF59E0B))
        score == 3 -> PasswordStrength(0.80f, AppL10nAuth.pwdGood(language), Color(0xFF3B82F6))
        else -> PasswordStrength(1.0f, AppL10nAuth.pwdStrong(language), Color(0xFF10B981))
    }
}
