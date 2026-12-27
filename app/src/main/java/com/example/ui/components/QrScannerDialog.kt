package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.Lesson
import com.example.data.qr.QrCodeHelper
import com.example.data.qr.QrScanResult
import com.example.ui.CloudSyncState
import com.example.ui.ScheduleViewModel
import com.example.ui.localization.AppL10nDialogs
import com.example.ui.localization.AppL10nTransfer
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import java.util.concurrent.Executors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrScannerDialog(
    viewModel: ScheduleViewModel,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val syncState by viewModel.syncState.collectAsState()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    // Camera controller references
    var camera by remember { mutableStateOf<Camera?>(null) }
    var isTorchOn by remember { mutableStateOf(false) }

    // Scan result state
    var scannedResult by remember { mutableStateOf<QrScanResult?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var scanErrorMessage by remember { mutableStateOf<String?>(null) }

    fun triggerVibration() {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (vibrator != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(120)
                }
            }
        } catch (_: Exception) {}
    }

    fun handleRawScannedText(rawText: String) {
        if (isProcessing) return
        isProcessing = true
        triggerVibration()
        val result = QrCodeHelper.parseScannedPayload(rawText, language)
        scannedResult = result
        when (result) {
            is QrScanResult.DirectSchedule -> {
                scanErrorMessage = null
            }
            is QrScanResult.CloudSyncCode -> {
                scanErrorMessage = null
                viewModel.downloadFromCloud(result.syncId)
            }
            is QrScanResult.StudentIdCard -> {
                scanErrorMessage = null
            }
            is QrScanResult.Error -> {
                scanErrorMessage = result.message
            }
        }
    }

    // Photo picker for scanning saved QR code screenshots
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val bitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                val decodedText = QrCodeHelper.decodeQrFromBitmap(bitmap)
                if (!decodedText.isNullOrBlank()) {
                    handleRawScannedText(decodedText)
                } else {
                    Toast.makeText(context, AppL10nTransfer.qrNotFoundInImage(language), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, AppL10nTransfer.imageReadError(e.localizedMessage ?: "", language), Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Auto-dismiss on successful cloud download
    LaunchedEffect(syncState) {
        if (scannedResult is QrScanResult.CloudSyncCode && syncState is CloudSyncState.Success) {
            Toast.makeText(context, AppL10nTransfer.scheduleSyncedToast(language), Toast.LENGTH_SHORT).show()
            onDismiss()
        }
    }

    // Infinite scanning line animation
    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val lineProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_line_progress"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("qr_scanner_dialog")
        ) {
            // Live Camera View
            if (hasCameraPermission && scannedResult == null) {
                val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }

                            val imageAnalysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                try {
                                    if (!isProcessing && scannedResult == null) {
                                        val bitmap = imageProxy.toBitmap()
                                        val rotation = imageProxy.imageInfo.rotationDegrees
                                        val decodedText = QrCodeHelper.decodeQrFromBitmap(bitmap, rotation)
                                        if (!decodedText.isNullOrBlank()) {
                                            previewView.post {
                                                handleRawScannedText(decodedText)
                                            }
                                        }
                                    }
                                } catch (_: Exception) {
                                } finally {
                                    imageProxy.close()
                                }
                            }

                            try {
                                cameraProvider.unbindAll()
                                val cam = cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageAnalysis
                                )
                                camera = cam
                            } catch (_: Exception) {}
                        }, ContextCompat.getMainExecutor(ctx))

                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                DisposableEffect(Unit) {
                    onDispose {
                        cameraExecutor.shutdown()
                    }
                }

                // Darkened overlay with target square cutout
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    // Scanning square reticle (260dp)
                    Box(
                        modifier = Modifier
                            .size(260.dp)
                            .border(3.dp, MaterialTheme.colorScheme.primary, BubbleShapes.Card)
                    ) {
                        // Animated horizontal scanline
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val y = size.height * lineProgress
                            drawLine(
                                color = androidx.compose.ui.graphics.Color(0xFF38BDF8),
                                start = Offset(16.dp.toPx(), y),
                                end = Offset(size.width - 16.dp.toPx(), y),
                                strokeWidth = 3.dp.toPx()
                            )
                        }
                    }
                }
            } else if (!hasCameraPermission) {
                // Camera permission denied state
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = AppL10nTransfer.cameraPermissionQrDesc(language),
                        color = Color.White,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        shape = BubbleShapes.Pill
                    ) {
                        Text(AppL10nTransfer.allowCameraBtn(language))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = BubbleShapes.Pill
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(AppL10nTransfer.pickPhotoGalleryBtn(language))
                    }
                }
            }

            // Top Bar: Close Button, Title, Flashlight
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 40.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.6f),
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = AppL10nDialogs.closeBtn(language), tint = Color.White)
                    }
                }

                Surface(
                    shape = BubbleShapes.Pill,
                    color = Color.Black.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = Strings.scanQr(language),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                if (hasCameraPermission && camera != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val nextState = !isTorchOn
                                camera?.cameraControl?.enableTorch(nextState)
                                isTorchOn = nextState
                            }
                        ) {
                            Icon(
                                imageVector = if (isTorchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = AppL10nTransfer.flashlightCd(language),
                                tint = if (isTorchOn) Color.Yellow else Color.White
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(44.dp))
                }
            }

            // Instruction Banner & Gallery button at Bottom
            if (scannedResult == null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 36.dp, start = 20.dp, end = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = BubbleShapes.Inner,
                        color = Color.Black.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = Strings.qrScanInstruction(language),
                            color = Color.White,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.9f),
                            contentColor = Color.Black
                        ),
                        shape = BubbleShapes.Pill,
                        modifier = Modifier.testTag("pick_qr_from_gallery_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppL10nTransfer.pickPhotoGalleryBtn(language), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // --- RESULT BOTTOM SHEET / CONFIRMATION MODAL ---
            when (val res = scannedResult) {
                is QrScanResult.DirectSchedule -> {
                    DirectSchedulePreviewSheet(
                        lessons = res.lessons,
                        language = language,
                        onApply = {
                            viewModel.applyQrLessons(res.lessons)
                            Toast.makeText(
                                context,
                                AppL10nTransfer.qrUpdatedCountToast(res.lessons.size, language),
                                Toast.LENGTH_LONG
                            ).show()
                            onDismiss()
                        },
                        onCancel = {
                            scannedResult = null
                            isProcessing = false
                        }
                    )
                }
                is QrScanResult.CloudSyncCode -> {
                    CloudSyncPreviewSheet(
                        syncId = res.syncId,
                        syncState = syncState,
                        language = language,
                        onRetry = { viewModel.downloadFromCloud(res.syncId) },
                        onCancel = {
                            scannedResult = null
                            isProcessing = false
                        }
                    )
                }
                is QrScanResult.StudentIdCard -> {
                    StudentIdPreviewSheet(
                        result = res,
                        language = language,
                        onScanAgain = {
                            scannedResult = null
                            isProcessing = false
                        },
                        onClose = onDismiss
                    )
                }
                is QrScanResult.Error -> {
                    Card(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = BubbleShapes.Card,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                text = AppL10nTransfer.qrRecognitionErr(language),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = res.message,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    scannedResult = null
                                    isProcessing = false
                                }
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppL10nTransfer.scanAgainBtn(language))
                            }
                        }
                    }
                }
                null -> Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DirectSchedulePreviewSheet(
    lessons: List<Lesson>,
    language: AppLanguage,
    onApply: () -> Unit,
    onCancel: () -> Unit
) {
    val daysWithLessons = lessons.map { it.dayOfWeek }.distinct().sorted()
    val dayNames = daysWithLessons.joinToString(", ") { day ->
        Strings.dayShortName(day, language)
    }

    val uniqueSubjects = lessons.map { it.subject }.distinct().take(8)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = BubbleShapes.CardCorner, topEnd = BubbleShapes.CardCorner))
            .testTag("qr_schedule_preview_sheet"),
        shape = RoundedCornerShape(topStart = BubbleShapes.CardCorner, topEnd = BubbleShapes.CardCorner),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = AppL10nTransfer.scheduleReceivedTitle(language),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppL10nTransfer.lessonsFoundLabel(lessons.size, dayNames, language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = AppL10nTransfer.subjectsInScheduleLabel(language),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                uniqueSubjects.forEach { subj ->
                    Surface(
                        shape = BubbleShapes.Pill,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = subj,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Surface(
                shape = BubbleShapes.Inner,
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = AppL10nTransfer.replaceScheduleWarning(language),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    shape = BubbleShapes.Pill
                ) {
                    Text(Strings.cancel(language))
                }

                Button(
                    onClick = onApply,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("apply_scanned_schedule_btn"),
                    shape = BubbleShapes.Pill
                ) {
                    Text(AppL10nTransfer.applyScheduleBtn(language), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun CloudSyncPreviewSheet(
    syncId: String,
    syncState: CloudSyncState,
    language: AppLanguage,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = BubbleShapes.CardCorner, topEnd = BubbleShapes.CardCorner)),
        shape = RoundedCornerShape(topStart = BubbleShapes.CardCorner, topEnd = BubbleShapes.CardCorner),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (syncState) {
                is CloudSyncState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.size(40.dp))
                    Text(
                        text = AppL10nTransfer.loadingFromCloudTitle(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppL10nTransfer.codePrefix(syncId, language),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                is CloudSyncState.Error -> {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = AppL10nTransfer.loadErrorTitle(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = syncState.error,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                            Text(Strings.cancel(language))
                        }
                        Button(onClick = onRetry, modifier = Modifier.weight(1f)) {
                            Text(AppL10nTransfer.retryBtn(language))
                        }
                    }
                }
                is CloudSyncState.Success -> {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = AppL10nTransfer.syncDoneTitle(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = syncState.message,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun StudentIdPreviewSheet(
    result: QrScanResult.StudentIdCard,
    language: AppLanguage,
    onScanAgain: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = BubbleShapes.CardCorner, topEnd = BubbleShapes.CardCorner))
                .testTag("qr_student_id_preview_sheet"),
            shape = RoundedCornerShape(topStart = BubbleShapes.CardCorner, topEnd = BubbleShapes.CardCorner),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = AppL10nTransfer.studentIdCardTitle(language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Surface(
                    shape = BubbleShapes.Inner,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = result.rawText,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onScanAgain,
                        modifier = Modifier.weight(1f),
                        shape = BubbleShapes.Pill
                    ) {
                        Text(AppL10nTransfer.scanAgainBtn(language))
                    }
                    Button(
                        onClick = onClose,
                        modifier = Modifier.weight(1f),
                        shape = BubbleShapes.Pill
                    ) {
                        Text(AppL10nTransfer.doneBtn(language))
                    }
                }
            }
        }
    }
}
