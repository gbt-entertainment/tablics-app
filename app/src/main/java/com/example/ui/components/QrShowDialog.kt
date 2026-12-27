package com.example.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.qr.QrCodeHelper
import com.example.nfc.TablicsNfcManager
import com.example.ui.CloudSyncState
import com.example.ui.ScheduleViewModel
import com.example.ui.localization.AppL10nAuth
import com.example.ui.localization.AppL10nTransfer
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class QrMode {
    OFFLINE_DIRECT,
    CLOUD_SYNC
}

@Composable
fun QrShowDialog(
    viewModel: ScheduleViewModel,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lessons by viewModel.allLessons.collectAsState()
    val syncId by viewModel.syncId.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val userGrade by viewModel.userGrade.collectAsState()

    var qrMode by remember { mutableStateOf(QrMode.OFFLINE_DIRECT) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isGenerating by remember { mutableStateOf(true) }

    val activity = context as? Activity
    val isNfcSupported = remember { TablicsNfcManager.isNfcSupported(context) }
    val isNfcEnabled = remember { TablicsNfcManager.isNfcEnabled(context) }

    // Start broadcasting schedule via NFC Tap-to-Share while this dialog is open
    DisposableEffect(lessons, syncId, qrMode) {
        if (activity != null && lessons.isNotEmpty()) {
            val payload = when (qrMode) {
                QrMode.OFFLINE_DIRECT -> QrCodeHelper.encodeLessonsToQrPayload(lessons)
                QrMode.CLOUD_SYNC -> if (syncId.isNotBlank()) "TABLICS:SYNC:$syncId" else ""
            }
            if (payload.isNotBlank()) {
                TablicsNfcManager.startBroadcastingSchedule(activity, payload)
            }
        }
        onDispose {
            if (activity != null) {
                TablicsNfcManager.stopBroadcastingSchedule(activity)
            }
        }
    }

    // Generate QR bitmap when mode or lessons change
    LaunchedEffect(qrMode, lessons, syncId) {
        isGenerating = true
        withContext(Dispatchers.Default) {
            val content = when (qrMode) {
                QrMode.OFFLINE_DIRECT -> {
                    QrCodeHelper.encodeLessonsToQrPayload(lessons)
                }
                QrMode.CLOUD_SYNC -> {
                    if (syncId.isNotBlank()) "TABLICS:SYNC:$syncId" else ""
                }
            }
            if (content.isNotBlank()) {
                val bitmap = QrCodeHelper.generateQrBitmap(content, sizePx = 600)
                withContext(Dispatchers.Main) {
                    qrBitmap = bitmap
                    isGenerating = false
                }
            } else {
                withContext(Dispatchers.Main) {
                    qrBitmap = null
                    isGenerating = false
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .bubbleGlow(shape = BubbleShapes.Card)
                .testTag("qr_show_dialog"),
            shape = BubbleShapes.Card,
            border = bubbleGlowBorder(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.QrCode2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = Strings.qrCodeTitle(language),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            val subtitle = AppL10nTransfer.qrGradeSubtitle(userName, userGrade, lessons.size, language)
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Mode switch: Offline vs Cloud
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = qrMode == QrMode.OFFLINE_DIRECT,
                        onClick = { qrMode = QrMode.OFFLINE_DIRECT },
                        label = { Text(AppL10nTransfer.qrOfflineChip(language), fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.WifiOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.weight(1f)
                    )

                    FilterChip(
                        selected = qrMode == QrMode.CLOUD_SYNC,
                        onClick = { qrMode = QrMode.CLOUD_SYNC },
                        label = { Text(AppL10nTransfer.qrCloudChip(language), fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // QR Code Display Card (White background is essential for QR scanning contrast!)
                Box(
                    modifier = Modifier
                        .clip(BubbleShapes.Card)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF4F46E5),
                                    Color(0xFF7C3AED),
                                    Color(0xFF06B6D4)
                                )
                            )
                        )
                        .padding(3.dp)
                ) {
                    Card(
                        modifier = Modifier.clip(BubbleShapes.Inner),
                        shape = BubbleShapes.Inner,
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = BubbleShapes.Pill,
                                color = Color(0xFFEEF2FF)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = AppL10nTransfer.qrScanWithCamTag(language),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF4338CA)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier.size(250.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    isGenerating -> {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(36.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(AppL10nTransfer.qrGenerating(language), fontSize = 12.sp, color = Color.DarkGray)
                                        }
                                    }
                                    qrMode == QrMode.CLOUD_SYNC && syncId.isBlank() -> {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Text(
                                                text = AppL10nTransfer.qrCloudNeedUpload(language),
                                                fontSize = 12.sp,
                                                color = Color.DarkGray,
                                                textAlign = TextAlign.Center
                                            )
                                            Button(
                                                onClick = { viewModel.uploadToCloud() },
                                                enabled = syncState !is CloudSyncState.Loading
                                            ) {
                                                if (syncState is CloudSyncState.Loading) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(18.dp),
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        strokeWidth = 2.dp
                                                    )
                                                } else {
                                                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(AppL10nTransfer.uploadToCloudBtn(language), fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                    qrBitmap != null -> {
                                        Image(
                                            bitmap = qrBitmap!!.asImageBitmap(),
                                            contentDescription = "QR Code",
                                            modifier = Modifier
                                                .size(250.dp)
                                                .testTag("qr_code_image")
                                        )
                                    }
                                    else -> {
                                        Text(
                                            text = AppL10nTransfer.qrAddLessonsHint(language),
                                            fontSize = 13.sp,
                                            color = Color.Gray,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // NFC Tap-to-Share Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nfc_tap_to_share_card"),
                    shape = BubbleShapes.Inner,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isNfcSupported && isNfcEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isNfcSupported && isNfcEnabled) MaterialTheme.colorScheme.primary else Color.Gray,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Nfc,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = AppL10nTransfer.nfcTapTitle(language),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (isNfcSupported && isNfcEnabled) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF10B981))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = AppL10nTransfer.nfcStatusMsg(isNfcSupported, isNfcEnabled, language),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }

                // Friendly instruction for classmates
                Surface(
                    shape = BubbleShapes.Inner,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = AppL10nTransfer.howToShareTitle(language),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Strings.qrShareDialogDesc(language),
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val textToShare = if (qrMode == QrMode.CLOUD_SYNC && syncId.isNotBlank()) {
                                AppL10nTransfer.myTransferCodePrefix(syncId, language)
                            } else {
                                QrCodeHelper.encodeLessonsToQrPayload(lessons)
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, AppL10nTransfer.qrShareEmailSubject(language))
                                putExtra(Intent.EXTRA_TEXT, textToShare)
                            }
                            context.startActivity(Intent.createChooser(intent, AppL10nTransfer.shareBtn(language)))
                        },
                        modifier = Modifier.weight(1f),
                        shape = BubbleShapes.Pill
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(AppL10nTransfer.shareBtn(language), fontSize = 12.sp)
                    }

                    if (qrMode == QrMode.CLOUD_SYNC && syncId.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Sync Code", syncId))
                                Toast.makeText(context, AppL10nTransfer.codeCopiedToast(syncId, language), Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            shape = BubbleShapes.Pill
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppL10nAuth.copyShort(language), fontSize = 12.sp)
                        }
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(Strings.cancel(language))
                }
            }
        }
    }
}
