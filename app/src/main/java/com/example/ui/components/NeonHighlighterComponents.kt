package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.highlighter.DayHighlight
import com.example.data.highlighter.NeonColor
import com.example.ui.localization.AppL10nCatalogs
import com.example.ui.localization.AppL10nTransfer
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder

/**
 * Visual translucent neon highlighter effect mimicking physical stationery markers on paper.
 */
@Composable
fun NeonHighlightRibbon(
    color: NeonColor,
    modifier: Modifier = Modifier,
    alpha: Float = 0.42f
) {
    val baseColor = color.previewColor
    val ribbonBrush = Brush.horizontalGradient(
        colors = listOf(
            baseColor.copy(alpha = alpha * 0.7f),
            baseColor.copy(alpha = alpha),
            baseColor.copy(alpha = alpha * 0.85f),
            baseColor.copy(alpha = alpha)
        )
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ribbonBrush)
            .border(
                width = 1.dp,
                color = baseColor.copy(alpha = 0.6f),
                shape = RoundedCornerShape(16.dp)
            )
    )
}

@Composable
fun NeonHighlightRibbon(
    highlight: DayHighlight,
    modifier: Modifier = Modifier,
    alpha: Float = 0.42f,
    language: AppLanguage = Strings.currentLanguage(LocalContext.current)
) {
    val baseColor = highlight.color.previewColor
    val ribbonBrush = Brush.horizontalGradient(
        colors = listOf(
            baseColor.copy(alpha = alpha * 0.7f),
            baseColor.copy(alpha = alpha),
            baseColor.copy(alpha = alpha * 0.85f),
            baseColor.copy(alpha = alpha)
        )
    )

    Row(
        modifier = modifier
            .clip(BubbleShapes.Pill)
            .background(ribbonBrush)
            .border(
                width = 1.dp,
                color = baseColor.copy(alpha = 0.65f),
                shape = BubbleShapes.Pill
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "🖍️ ${if (highlight.label.isNotBlank()) highlight.label else AppL10nCatalogs.neonColorName(highlight.color, language)}",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
    }
}

/**
 * Interactive dialog to apply, customize, or remove neon highlighter for a given schedule day.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeonMarkerPaletteDialog(
    dayName: String,
    currentHighlight: DayHighlight?,
    onSave: (NeonColor, String) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    language: AppLanguage = Strings.currentLanguage(LocalContext.current)
) {
    var selectedColor by remember { mutableStateOf(currentHighlight?.color ?: NeonColor.YELLOW) }
    var noteText by remember { mutableStateOf(currentHighlight?.label ?: "") }

    val quickTags = remember(language) { AppL10nTransfer.neonQuickTags(language) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .bubbleGlow(shape = BubbleShapes.Card, glowColor = selectedColor.previewColor)
                .testTag("neon_marker_dialog"),
            shape = BubbleShapes.Card,
            border = bubbleGlowBorder(glowColor = selectedColor.previewColor),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header with marker icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = selectedColor.previewColor.copy(alpha = 0.25f),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, selectedColor.previewColor),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.BorderColor,
                                contentDescription = null,
                                tint = selectedColor.previewColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppL10nTransfer.neonMarkerTitle(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = AppL10nTransfer.neonHighlightDatePrefix(dayName, language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Live Preview of the Neon Streak
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NeonHighlightRibbon(
                        color = selectedColor,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(30.dp)
                            .rotate(-1f)
                    )
                    Text(
                        text = if (noteText.isNotBlank()) "🖍️ $dayName • $noteText" else "🖍️ $dayName • ${AppL10nTransfer.neonPreviewFallback(language)}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color.Black
                    )
                }

                // Color Selection Circles
                Text(
                    text = AppL10nTransfer.neonPickShadeLabel(language),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    NeonColor.entries.forEach { neonColor ->
                        val isChosen = selectedColor == neonColor
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .shadow(
                                    elevation = if (isChosen) 6.dp else 1.dp,
                                    shape = CircleShape,
                                    spotColor = neonColor.previewColor
                                )
                                .clip(CircleShape)
                                .background(neonColor.previewColor)
                                .clickable { selectedColor = neonColor }
                                .border(
                                    width = if (isChosen) 3.dp else 1.dp,
                                    color = if (isChosen) Color.White else Color.Black.copy(alpha = 0.15f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChosen) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Quick Note / Label Input
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(AppL10nTransfer.neonNoteLabel(language)) },
                    placeholder = { Text(AppL10nTransfer.neonNotePlaceholder(language)) },
                    singleLine = true,
                    shape = BubbleShapes.Inner,
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick tags
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickTags.forEach { tag ->
                        Surface(
                            shape = BubbleShapes.Pill,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .clip(BubbleShapes.Pill)
                                .clickable { noteText = tag }
                        ) {
                            Text(
                                text = tag,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentHighlight != null) {
                        OutlinedButton(
                            onClick = onRemove,
                            shape = BubbleShapes.Pill,
                            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppL10nTransfer.eraseBtn(language))
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    TextButton(onClick = onDismiss) {
                        Text(Strings.cancel(language))
                    }

                    Button(
                        onClick = { onSave(selectedColor, noteText.trim()) },
                        shape = BubbleShapes.Pill
                    ) {
                        Text(AppL10nTransfer.highlightBtn(language))
                    }
                }
            }
        }
    }
}
