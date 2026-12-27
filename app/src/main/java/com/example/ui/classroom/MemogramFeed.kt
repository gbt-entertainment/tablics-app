package com.example.ui.classroom

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.classroom.FirestoreClassMeme
import com.example.data.classroom.FirestoreMemeComment
import com.example.data.classroom.MemeImageHelper
import com.example.ui.localization.AppL10nClass
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlowBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClassMemogramTab(
    memes: List<FirestoreClassMeme>,
    likedMemeIds: Set<String>,
    memeComments: List<FirestoreMemeComment>,
    currentUid: String,
    isClassOwner: Boolean,
    displayName: String,
    roleLabel: String,
    isPosting: Boolean,
    language: AppLanguage,
    onCreateMeme: (authorName: String, authorRole: String, caption: String, imageUri: Uri?, onComplete: (Boolean) -> Unit) -> Unit,
    onToggleLike: (memeId: String) -> Unit,
    onDeleteMeme: (memeId: String) -> Unit,
    onOpenComments: (memeId: String?) -> Unit,
    onAddComment: (memeId: String, authorName: String, text: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var caption by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var activeCommentsMemeId by remember { mutableStateOf<String?>(null) }
    var zoomedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val activeCommentsMeme = remember(memes, activeCommentsMemeId) {
        memes.firstOrNull { it.id == activeCommentsMemeId }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Twitter/X-style Meme Composer Card
        item(key = "memogram_composer") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = BubbleShapes.Card,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                border = bubbleGlowBorder(alpha = 0.28f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { if (it.length <= 500) caption = it },
                        placeholder = { Text(AppL10nClass.newMemeHint(language)) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memogram_caption_input")
                    )

                    selectedImageUri?.let { uri ->
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .clip(RoundedCornerShape(18.dp))
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = AppL10nClass.pickImageBtn(language),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth()
                            )
                            IconButton(
                                onClick = { selectedImageUri = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.58f))
                                    .testTag("memogram_clear_image_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = AppL10nClass.cancelBtn(language),
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("memogram_pick_image_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(AppL10nClass.pickImageBtn(language))
                        }

                        Button(
                            onClick = {
                                onCreateMeme(displayName, roleLabel, caption, selectedImageUri) { ok ->
                                    if (ok) {
                                        caption = ""
                                        selectedImageUri = null
                                    }
                                }
                            },
                            enabled = !isPosting && (caption.isNotBlank() || selectedImageUri != null),
                            shape = CircleShape,
                            modifier = Modifier.testTag("memogram_post_btn")
                        ) {
                            if (isPosting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(AppL10nClass.postMemeBtn(language))
                            }
                        }
                    }
                }
            }
        }

        if (memes.isEmpty()) {
            item(key = "memogram_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = BubbleShapes.Card,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = bubbleGlowBorder(alpha = 0.2f)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = AppL10nClass.memesEmpty(language),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(memes, key = { it.id }) { meme ->
                val isLiked = meme.id in likedMemeIds
                val canDelete = meme.authorId == currentUid || isClassOwner
                MemePostCard(
                    meme = meme,
                    isLiked = isLiked,
                    canDelete = canDelete,
                    language = language,
                    onLike = { onToggleLike(meme.id) },
                    onComments = {
                        activeCommentsMemeId = meme.id
                        onOpenComments(meme.id)
                    },
                    onDelete = { onDeleteMeme(meme.id) },
                    onImageZoom = { bmp -> zoomedBitmap = bmp }
                )
            }
        }
    }

    // Comments Dialog
    activeCommentsMeme?.let { meme ->
        var commentInput by remember(meme.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = {
                activeCommentsMemeId = null
                onOpenComments(null)
            },
            title = {
                Text(AppL10nClass.commentsTitle(memeComments.size.coerceAtLeast(meme.commentsCount), language))
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (memeComments.isEmpty()) {
                        Text(
                            text = AppL10nClass.addCommentHint(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(memeComments, key = { it.id }) { comment ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = comment.authorName.ifBlank { "Student" },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = comment.text,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = commentInput,
                            onValueChange = { if (it.length <= 500) commentInput = it },
                            placeholder = { Text(AppL10nClass.addCommentHint(language)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("meme_comment_input")
                        )
                        Spacer(Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                val text = commentInput.trim()
                                if (text.isNotEmpty()) {
                                    onAddComment(meme.id, displayName, text)
                                    commentInput = ""
                                }
                            },
                            enabled = commentInput.isNotBlank(),
                            modifier = Modifier.testTag("meme_comment_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = AppL10nClass.sendBtn(language),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        activeCommentsMemeId = null
                        onOpenComments(null)
                    }
                ) {
                    Text(AppL10nClass.cancelBtn(language))
                }
            }
        )
    }

    // Lightbox image preview dialog
    zoomedBitmap?.let { bmp ->
        Dialog(
            onDismissRequest = { zoomedBitmap = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { zoomedBitmap = null },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
                IconButton(
                    onClick = { zoomedBitmap = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = AppL10nClass.cancelBtn(language),
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun MemePostCard(
    meme: FirestoreClassMeme,
    isLiked: Boolean,
    canDelete: Boolean,
    language: AppLanguage,
    onLike: () -> Unit,
    onComments: () -> Unit,
    onDelete: () -> Unit,
    onImageZoom: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val timeStr = remember(meme.createdAtMs) {
        SimpleDateFormat("dd.MM • HH:mm", Locale.getDefault()).format(Date(meme.createdAtMs))
    }
    val initial = remember(meme.authorName) {
        meme.authorName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    }
    val decodedBitmap by produceState<Bitmap?>(
        initialValue = null,
        meme.id,
        meme.imageBase64,
        meme.imageObjectId
    ) {
        value = MemeImageHelper.loadMemeBitmap(
            context = context,
            cacheKey = meme.id,
            inlineBase64 = meme.imageBase64,
            imageObjectId = meme.imageObjectId
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = BubbleShapes.Card,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        border = bubbleGlowBorder(alpha = 0.22f)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = meme.authorName.ifBlank { "Student" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_meme_${meme.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = AppL10nClass.deleteBtn(language),
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            if (meme.caption.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = meme.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            decodedBitmap?.let { bmp ->
                Spacer(Modifier.height(10.dp))
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = meme.caption.ifBlank { "Meme" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 340.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onImageZoom(bmp) }
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onLike)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("meme_like_btn_${meme.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isLiked) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = meme.likesCount.coerceAtLeast(0).toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isLiked) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onComments)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("meme_comments_btn_${meme.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = AppL10nClass.commentsTitle(meme.commentsCount, language),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = meme.commentsCount.coerceAtLeast(0).toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
