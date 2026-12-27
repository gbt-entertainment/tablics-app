package com.example.ui.components

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ScheduleViewModel
import com.example.ui.localization.AppL10nDialogs
import com.example.ui.localization.AppL10nDialogsUi
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes

@Composable
fun TablicsPremiumDialog(
    viewModel: ScheduleViewModel,
    onDismiss: () -> Unit,
    language: AppLanguage = Strings.currentLanguage(LocalContext.current)
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val isPremium by viewModel.isPremium.collectAsState()
    val isPurchasing by viewModel.isPurchasing.collectAsState()
    val isPaymentAvailable by viewModel.isPaymentAvailable.collectAsState()
    val statusMessage by viewModel.billingStatusMessage.collectAsState()

    val premiumGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF6366F1), // Indigo
            Color(0xFF8B5CF6), // Purple
            Color(0xFFEC4899)  // Pink accent
        )
    )

    AlertDialog(
        onDismissRequest = {
            if (!isPurchasing) {
                viewModel.clearBillingStatusMessage()
                onDismiss()
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("tablics_premium_dialog"),
        shape = BubbleShapes.Card,
        containerColor = MaterialTheme.colorScheme.surface,
        title = null,
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Banner with Gradient
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BubbleShapes.Inner)
                        .background(premiumGradient)
                        .padding(vertical = 22.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = "Tablics Premium",
                                    tint = Color(0xFFFFD700),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }

                        Text(
                            text = "Tablics Premium",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = if (isPremium) AppL10nDialogsUi.premiumActiveSubtitle(language) else AppL10nDialogsUi.premiumPromoSubtitle(language),
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Subscription Status / Pricing Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = BubbleShapes.Inner,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPremium) Color(0xFFECFDF5) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isPremium) Color(0xFF10B981) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (isPremium) AppL10nDialogsUi.subscriptionStatusLabel(language) else AppL10nDialogsUi.tariffPlanTitle(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isPremium) AppL10nDialogsUi.premiumActivePlanTitle(language) else AppL10nDialogsUi.tariffPromoDesc(language),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = if (isPremium) Color(0xFF047857) else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Surface(
                            shape = BubbleShapes.Pill,
                            color = if (isPremium) Color(0xFFD1FAE5) else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = if (isPremium) AppL10nDialogsUi.activeChipBadge(language) else "tablics_premium_monthly",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPremium) Color(0xFF065F46) else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Benefits List
                Text(
                    text = AppL10nDialogsUi.whatsIncludedHeader(language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, bottom = 8.dp)
                )

                PremiumFeatureItem(
                    icon = Icons.Default.LockOpen,
                    iconTint = Color(0xFF4F46E5),
                    title = AppL10nDialogsUi.premUnlimitedTitle(language),
                    description = AppL10nDialogsUi.premUnlimitedDesc(language)
                )

                PremiumFeatureItem(
                    icon = Icons.Default.CloudDone,
                    iconTint = Color(0xFF059669),
                    title = AppL10nDialogsUi.premFeatCloudTitle(language),
                    description = AppL10nDialogsUi.premFeatCloudDesc(language)
                )

                PremiumFeatureItem(
                    icon = Icons.Default.Palette,
                    iconTint = Color(0xFFD97706),
                    title = AppL10nDialogsUi.premFeatThemesTitle(language),
                    description = AppL10nDialogsUi.premFeatThemesDesc(language)
                )

                PremiumFeatureItem(
                    icon = Icons.Default.AutoAwesome,
                    iconTint = Color(0xFF7C3AED),
                    title = AppL10nDialogsUi.premFeatAiTitle(language),
                    description = AppL10nDialogsUi.premFeatAiDesc(language)
                )

                PremiumFeatureItem(
                    icon = Icons.Default.Star,
                    iconTint = Color(0xFFE11D48),
                    title = AppL10nDialogsUi.premBadgeTitle(language),
                    description = AppL10nDialogsUi.premBadgeDesc(language)
                )

                // Feedback status message
                AnimatedVisibility(
                    visible = statusMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    statusMessage?.let { msg ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            shape = BubbleShapes.Inner,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                        ) {
                            Text(
                                text = msg,
                                modifier = Modifier.padding(10.dp),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // RuStore payment security badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = AppL10nDialogsUi.ruStoreFooterNote(language),
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isPremium) {
                    // Кнопка покупки через RuStore
                    Button(
                        onClick = {
                            if (activity != null) {
                                viewModel.purchasePremium(activity) { success, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            } else {
                                Toast.makeText(context, AppL10nDialogsUi.paymentWindowErr("", language), Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = !isPurchasing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("rustore_buy_button"),
                        shape = BubbleShapes.Pill,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0077FF)
                        )
                    ) {
                        if (isPurchasing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(AppL10nDialogsUi.processingPayment(language), color = Color.White, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Default.ShoppingBag,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AppL10nDialogsUi.buyViaRuStoreBtn(language),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        viewModel.restorePurchases(context) { success, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    },
                    enabled = !isPurchasing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("rustore_restore_button"),
                    shape = BubbleShapes.Pill
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = AppL10nDialogsUi.restorePurchasesBtn(language),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }

                TextButton(
                    onClick = {
                        viewModel.clearBillingStatusMessage()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    shape = BubbleShapes.Pill
                ) {
                    Text(AppL10nDialogs.closeBtn(language))
                }
            }
        },
        dismissButton = null
    )
}

@Composable
private fun PremiumFeatureItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = iconTint.copy(alpha = 0.12f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 14.sp
            )
        }
    }
}
