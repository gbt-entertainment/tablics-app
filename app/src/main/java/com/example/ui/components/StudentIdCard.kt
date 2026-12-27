package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.idcard.StudentIdCardData
import com.example.data.qr.QrCodeHelper
import com.example.ui.localization.AppL10nAuthAi
import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.AppL10nDialogs
import com.example.ui.localization.AppL10nExtras2
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import java.io.File

private val CardHeaderDarkTop = Color(0xFF5A5B5F)
private val CardHeaderDarkBottom = Color(0xFF47484C)
private val CardBodySilverTop = Color(0xFFD9DBDF)
private val CardBodySilverBottom = Color(0xFFC8CBD1)
private val CardInkColor = Color(0xFF2A2C30)
private val CardSubInkColor = Color(0xFF393C42)

/**
 * Peeking top/edge tab of the Student ID Card tucked directly beneath AuroraGreetingBanner.
 */
@Composable
fun StudentIdCardPeekStrip(
    onTap: () -> Unit,
    isHidden: Boolean = false,
    language: AppLanguage = AppLanguage.EN,
    modifier: Modifier = Modifier
) {
    val peekShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = 26.dp,
        bottomEnd = 26.dp
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(82.dp)
            .graphicsLayer {
                alpha = if (isHidden) 0f else 1f
            }
            .shadow(
                elevation = 10.dp,
                shape = peekShape,
                spotColor = Color.Black.copy(alpha = 0.25f)
            )
            .clip(peekShape)
            .clickable(enabled = !isHidden, onClick = onTap)
            .testTag("student_id_peek_tap_me"),
        shape = peekShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(CardHeaderDarkTop, CardHeaderDarkBottom)
                    )
                )
        ) {
            // Subtle metallic silver bottom edge rim hint
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(CardBodySilverBottom.copy(alpha = 0.55f))
            )

            // Visible peeking content in the lower half below the banner
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Badge,
                    contentDescription = AppL10nExtras2.idCardEditTitle(language),
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Tap me",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

/**
 * Full-fidelity Student ID Card matching the TABLICS reference card design.
 */
@Composable
fun StudentIdCardGraphic(
    data: StudentIdCardData,
    onPickPhoto: () -> Unit,
    language: AppLanguage = AppLanguage.EN,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val qrPayload = remember(
        data.effectiveFirstName,
        data.effectiveSurname,
        data.cardId,
        data.cardNumber,
        data.createdDate
    ) {
        data.toQrPayload()
    }
    val qrBitmap = remember(qrPayload) {
        QrCodeHelper.generateQrBitmap(
            content = qrPayload,
            sizePx = 420,
            darkColor = AndroidColor.BLACK,
            lightColor = AndroidColor.WHITE
        ).asImageBitmap()
    }

    val cardShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.56f)
            .shadow(
                elevation = 24.dp,
                shape = cardShape,
                spotColor = Color.Black.copy(alpha = 0.45f),
                ambientColor = Color.Black.copy(alpha = 0.30f)
            )
            .clip(cardShape)
            .testTag("student_id_card_graphic"),
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.7f))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(CardBodySilverTop, CardBodySilverBottom)
                    )
                )
        ) {
            val s = (maxWidth.value / 340f).coerceIn(0.85f, 1.6f)

            Column(modifier = Modifier.fillMaxSize()) {
                // Dark header band with spaced T A B L I C S
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((46f * s).dp)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(CardHeaderDarkTop, CardHeaderDarkBottom)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "T A B L I C S",
                        color = Color.White,
                        fontSize = (20f * s).sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (2.5f * s).sp,
                        maxLines = 1
                    )
                }

                // Silver-grey body: left credentials + QR, right photo frame
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(
                            horizontal = (18f * s).dp,
                            vertical = (12f * s).dp
                        ),
                    horizontalArrangement = Arrangement.spacedBy((12f * s).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left column
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy((2.5f * s).dp)
                        ) {
                            Text(
                                text = data.displayFullName,
                                color = CardInkColor,
                                fontSize = (15.5f * s).sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("student_id_card_name")
                            )
                            Text(
                                text = "ID: ${data.cardId}",
                                color = CardSubInkColor,
                                fontSize = (11.5f * s).sp,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                modifier = Modifier.testTag("student_id_card_id")
                            )
                            Text(
                                text = "Created: ${data.createdDate}",
                                color = CardSubInkColor,
                                fontSize = (11.5f * s).sp,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                modifier = Modifier.testTag("student_id_card_created")
                            )
                            Text(
                                text = data.cardNumber,
                                color = CardInkColor,
                                fontSize = (12f * s).sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (0.3f * s).sp,
                                maxLines = 1,
                                modifier = Modifier.testTag("student_id_card_number")
                            )
                        }

                        // Bottom-left crisp QR code
                        Surface(
                            shape = RoundedCornerShape((4f * s).dp),
                            color = Color.White,
                            modifier = Modifier.size((56f * s).dp)
                        ) {
                            Image(
                                bitmap = qrBitmap,
                                contentDescription = Strings.qrCodeTitle(language),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding((2f * s).dp)
                                    .testTag("student_id_qr_image")
                            )
                        }
                    }

                    // Right column: PHOTO HERE frame
                    Box(
                        modifier = Modifier
                            .width((106f * s).dp)
                            .fillMaxHeight(0.92f)
                            .clip(RoundedCornerShape((4f * s).dp))
                            .background(Color.White)
                            .border(
                                width = 1.2.dp,
                                color = Color(0xFF3E4147),
                                shape = RoundedCornerShape((4f * s).dp)
                            )
                            .clickable(onClick = onPickPhoto)
                            .testTag("student_id_photo_box"),
                        contentAlignment = Alignment.Center
                    ) {
                        val photoPath = data.photoPath
                        if (!photoPath.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(File(photoPath))
                                    .memoryCacheKey("${photoPath}_${data.photoVersion}")
                                    .diskCacheKey("${photoPath}_${data.photoVersion}")
                                    .crossfade(true)
                                    .build(),
                                contentDescription = AppL10nDialogs.idCardEditPhoto(false, language),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(6.dp)
                            ) {
                                Text(
                                    text = "PHOTO\nHERE",
                                    color = Color(0xFF374151),
                                    fontSize = (13f * s).sp,
                                    lineHeight = (16f * s).sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height((6f * s).dp))
                                Icon(
                                    imageVector = Icons.Default.AddAPhoto,
                                    contentDescription = AppL10nDialogs.idCardEditPhoto(false, language),
                                    tint = Color(0xFF6B7280),
                                    modifier = Modifier.size((16f * s).dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Back/sleeve side visible mid-flip (90..180 deg) before revealing front ID details.
 */
@Composable
private fun StudentIdCardBackCover(
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(24.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.56f)
            .shadow(22.dp, shape = cardShape)
            .clip(cardShape),
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.5f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(CardHeaderDarkTop, Color(0xFF2D2F34))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "T A B L I C S",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 5.sp
                )
                Surface(
                    shape = BubbleShapes.Pill,
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = "STUDENT ID",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

/**
 * Full-screen overlay with background blur (handled in TablicsApp) and smooth 3D flip expand/collapse.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentIdCardFullscreenOverlay(
    isExpanded: Boolean,
    data: StudentIdCardData,
    onDismiss: () -> Unit,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onUpdateNameSurname: (String, String) -> Unit,
    language: AppLanguage = AppLanguage.EN
) {
    var isMounted by remember { mutableStateOf(false) }
    val animProgress = remember { Animatable(0f) }
    var showEditNameDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            isMounted = true
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        } else if (isMounted) {
            animProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
            )
            isMounted = false
        }
    }

    if (!isMounted && !isExpanded) return

    BackHandler(enabled = isMounted) {
        onDismiss()
    }

    if (showEditNameDialog) {
        EditStudentNameDialog(
            initialName = data.effectiveFirstName,
            initialSurname = data.effectiveSurname,
            language = language,
            onSave = { newName, newSurname ->
                onUpdateNameSurname(newName, newSurname)
                showEditNameDialog = false
            },
            onDismiss = { showEditNameDialog = false }
        )
    }

    val p = animProgress.value
    val density = LocalDensity.current
    val rotationDeg = (1f - p) * 180f
    val scaleVal = 0.56f + 0.44f * p
    val translateYPx = with(density) { ((1f - p) * -190f).dp.toPx() }
    val actionsAlpha = ((p - 0.68f) / 0.32f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f * p))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("student_id_fullscreen_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 500.dp)
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 3D Flipping Student ID Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        rotationY = rotationDeg
                        scaleX = scaleVal
                        scaleY = scaleVal
                        translationY = translateYPx
                        alpha = (p * 2.4f).coerceIn(0f, 1f)
                        cameraDistance = 16f * density.density
                    }
            ) {
                if (rotationDeg > 90f) {
                    StudentIdCardBackCover(
                        modifier = Modifier.graphicsLayer { rotationY = 180f }
                    )
                } else {
                    StudentIdCardGraphic(
                        data = data,
                        onPickPhoto = onPickPhoto,
                        language = language
                    )
                }
            }

            // Action pills below the expanded card
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = actionsAlpha
                        translationY = (1f - actionsAlpha) * 24f
                    },
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = BubbleShapes.Pill,
                    color = Color.White.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .clip(BubbleShapes.Pill)
                        .clickable { onPickPhoto() }
                        .testTag("student_id_pick_photo_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddAPhoto,
                            contentDescription = AppL10nDialogs.idCardEditPhoto(data.photoPath != null, language),
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = AppL10nDialogs.idCardEditPhoto(data.photoPath != null, language),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (data.photoPath != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { onClearPhoto() }
                            .testTag("student_id_clear_photo_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = AppL10nExtras2.idCardDeletePhotoCd(language),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = BubbleShapes.Pill,
                    color = Color.White.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .clip(BubbleShapes.Pill)
                        .clickable { showEditNameDialog = true }
                        .testTag("student_id_edit_name_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = AppL10nDialogs.idCardNameBtn(language),
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = AppL10nDialogs.idCardNameBtn(language),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    shape = BubbleShapes.Pill,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier
                        .clip(BubbleShapes.Pill)
                        .clickable { onDismiss() }
                        .testTag("student_id_collapse_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = AppL10nCore.collapse(language),
                            tint = Color(0xFF1F2937),
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = AppL10nCore.collapse(language),
                            color = Color(0xFF1F2937),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EditStudentNameDialog(
    initialName: String,
    initialSurname: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
    language: AppLanguage = AppLanguage.EN
) {
    var name by remember { mutableStateOf(initialName) }
    var surname by remember { mutableStateOf(initialSurname) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = BubbleShapes.Card,
        title = {
            Text(
                text = AppL10nExtras2.idCardEditTitle(language),
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(AppL10nAuthAi.firstNameLabel(language)) },
                    singleLine = true,
                    shape = BubbleShapes.Pill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_id_name_input")
                )
                OutlinedTextField(
                    value = surname,
                    onValueChange = { surname = it },
                    label = { Text(AppL10nAuthAi.lastNameLabel(language)) },
                    singleLine = true,
                    shape = BubbleShapes.Pill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_id_surname_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), surname.trim()) },
                shape = BubbleShapes.Pill,
                modifier = Modifier.testTag("save_id_name_btn")
            ) {
                Text(Strings.save(language), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.cancel(language))
            }
        }
    )
}
