package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Lesson
import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.AppL10nDialogs
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.LessonThemeHelper
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun LessonCard(
    lesson: Lesson,
    isCurrent: Boolean = false,
    isNext: Boolean = false,
    isNotesLocked: Boolean = false,
    isGradesLocked: Boolean = false,
    language: AppLanguage = AppLanguage.EN,
    bookManager: com.example.data.book.SubjectBookManager? = null,
    onOpenBookDialog: ((String) -> Unit)? = null,
    onToggleCompleted: () -> Unit,
    onToggleHomeworkDone: () -> Unit = {},
    onOpenHomework: () -> Unit = {},
    onRequestUnlock: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentBook = remember(lesson.subject, bookManager) {
        bookManager?.getBookForSubject(lesson.subject)
    }
    val hasBook = currentBook != null

    val parsedColor = try {
        Color(android.graphics.Color.parseColor(lesson.colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val offsetX = remember(lesson.id) { Animatable(0f) }
    var isLeftTrayOpen by remember(lesson.id) { mutableStateOf(false) }
    var rightThresholdHapticFired by remember(lesson.id) { mutableStateOf(false) }
    var leftDeepHapticFired by remember(lesson.id) { mutableStateOf(false) }

    val rightTriggerPx = with(density) { 82.dp.toPx() }
    val maxRightDragPx = with(density) { 142.dp.toPx() }
    val leftRevealThresholdPx = with(density) { 54.dp.toPx() }
    val leftSnapOpenPx = with(density) { 166.dp.toPx() }
    val leftDeepTriggerPx = with(density) { 210.dp.toPx() }
    val maxLeftDragPx = with(density) { 242.dp.toPx() }

    val currentOffset = offsetX.value
    val isSwipingRight = currentOffset > 4f
    val isSwipingLeft = currentOffset < -4f
    val isRightReady = currentOffset >= rightTriggerPx
    val isLeftDeepReady = currentOffset <= -leftDeepTriggerPx

    LaunchedEffect(isRightReady) {
        if (isRightReady && !rightThresholdHapticFired) {
            rightThresholdHapticFired = true
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else if (!isRightReady) {
            rightThresholdHapticFired = false
        }
    }

    LaunchedEffect(isLeftDeepReady) {
        if (isLeftDeepReady && !leftDeepHapticFired) {
            leftDeepHapticFired = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else if (!isLeftDeepReady) {
            leftDeepHapticFired = false
        }
    }

    val rightBadgeScale by animateFloatAsState(
        targetValue = if (isRightReady) 1.16f else 0.90f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swipe_right_scale"
    )

    val cardCornerRadius by animateDpAsState(
        targetValue = if (abs(currentOffset) > 12f) 26.dp else BubbleShapes.CardCorner,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "expressive_card_corner"
    )
    val dynamicShape = RoundedCornerShape(cardCornerRadius)

    val cardBorderColor by animateColorAsState(
        targetValue = when {
            isCurrent -> parsedColor
            isNext -> MaterialTheme.colorScheme.secondary
            lesson.isCompleted -> MaterialTheme.colorScheme.outlineVariant
            else -> Color.Transparent
        },
        label = "cardBorderColor"
    )

    val dragState = rememberDraggableState { delta ->
        scope.launch {
            val next = (offsetX.value + delta).coerceIn(-maxLeftDragPx, maxRightDragPx)
            offsetX.snapTo(next)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(BubbleShapes.Card)
            .testTag("swipeable_lesson_container_${lesson.id}")
    ) {
        // --- MATERIAL 3 EXPRESSIVE SWIPE BACKGROUND TRACK ---
        if (isSwipingRight) {
            val attendanceBrush = if (lesson.isCompleted) {
                Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF6366F1)))
            } else {
                Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF10B981)))
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(BubbleShapes.Card)
                    .background(attendanceBrush)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.scale(rightBadgeScale)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = if (isRightReady) 0.28f else 0.18f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (lesson.isCompleted) Icons.Default.RadioButtonUnchecked else Icons.Default.HowToReg,
                                contentDescription = AppL10nCore.markAttendance(language),
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (lesson.isCompleted) AppL10nCore.unmarkAttendance(language) else AppL10nCore.markAttendance(language),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (isRightReady) AppL10nCore.releaseToConfirm(language) else AppL10nCore.swipeRightAction(language),
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        } else if (isSwipingLeft) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(BubbleShapes.Card)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier.fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Quick Expressive Pill: + Д/З
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .width(72.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable {
                                scope.launch {
                                    isLeftTrayOpen = false
                                    offsetX.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                    )
                                }
                                onOpenHomework()
                            }
                            .testTag("swipe_homework_btn_${lesson.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Assignment,
                                contentDescription = AppL10nCore.addHwShort(language),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (lesson.homework.isBlank()) AppL10nCore.addHwShort(language) else Strings.tabHomework(language),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }

                    // Quick Expressive Pill: Детали (Edit / Delete)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .width(72.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable {
                                scope.launch {
                                    isLeftTrayOpen = false
                                    offsetX.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                    )
                                }
                                onEdit()
                            }
                            .testTag("swipe_details_btn_${lesson.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = AppL10nCore.detailsShort(language),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = AppL10nCore.detailsShort(language),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // --- FOREGROUND EXPRESSIVE LESSON CARD ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = dragState,
                    onDragStopped = { velocity ->
                        val curr = offsetX.value
                        scope.launch {
                            when {
                                // Swipe Right -> Toggle attendance & bounce back
                                curr >= rightTriggerPx || (curr > rightTriggerPx * 0.6f && velocity > 900f) -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    isLeftTrayOpen = false
                                    onToggleCompleted()
                                    offsetX.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                                // Deep Swipe Left -> Open Homework directly & bounce back
                                curr <= -leftDeepTriggerPx -> {
                                    isLeftTrayOpen = false
                                    onOpenHomework()
                                    offsetX.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                                // Medium Swipe Left -> Snap open Expressive "+ Д/З" & "Детали" pills
                                curr <= -leftRevealThresholdPx || (curr < -24f && velocity < -750f) -> {
                                    isLeftTrayOpen = true
                                    offsetX.animateTo(
                                        -leftSnapOpenPx,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                                // Otherwise spring closed
                                else -> {
                                    isLeftTrayOpen = false
                                    offsetX.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            }
                        }
                    }
                )
                .bubbleGlow(
                    shape = dynamicShape,
                    glowColor = if (isCurrent) parsedColor else MaterialTheme.colorScheme.primary,
                    elevation = if (isCurrent) 12.dp else 7.dp,
                    glowAlpha = if (isCurrent) 0.28f else 0.13f
                )
                .clip(dynamicShape)
                .clickable(enabled = isLeftTrayOpen) {
                    scope.launch {
                        isLeftTrayOpen = false
                        offsetX.animateTo(
                            0f,
                            spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                        )
                    }
                }
                .testTag("lesson_card_${lesson.id}"),
            shape = dynamicShape,
            colors = CardDefaults.cardColors(
                containerColor = if (lesson.isCompleted)
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                else
                    MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = if (isCurrent || isNext) {
                BorderStroke(width = 2.dp, color = cardBorderColor)
            } else {
                bubbleGlowBorder(alpha = 0.25f)
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Left Time Column & Attendance Indicator
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(64.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (lesson.isCompleted) Color(0xFF10B981) else parsedColor)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = lesson.startTime,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (lesson.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = lesson.endTime,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (lesson.isCompleted) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = BubbleShapes.Pill,
                            color = Color(0xFF10B981).copy(alpha = 0.16f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = AppL10nCore.attendedBadge(language),
                                tint = Color(0xFF059669),
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Main Info Column
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    // Top Tags Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = BubbleShapes.Pill,
                                color = parsedColor.copy(alpha = 0.15f),
                                modifier = Modifier.padding(bottom = 4.dp)
                            ) {
                                Text(
                                    text = AppL10nDialogs.localizeLessonType(lesson.type, language),
                                    color = parsedColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }

                            if (lesson.classroom.isNotBlank()) {
                                Text(
                                    text = AppL10nCore.roomShort(lesson.classroom, language),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        if (isCurrent) {
                            Surface(
                                shape = BubbleShapes.Pill,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "⚡ ${Strings.inProgress(language)}",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // Subject Name & Icon with Textbook support
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(parsedColor.copy(alpha = 0.15f))
                                .clickable {
                                    if (currentBook != null && bookManager != null) {
                                        bookManager.openBook(currentBook)
                                    } else {
                                        onOpenBookDialog?.invoke(lesson.subject)
                                    }
                                }
                                .testTag("lesson_icon_book_${lesson.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = LessonThemeHelper.getIconEmoji(lesson.iconName),
                                fontSize = 17.sp
                            )
                            if (hasBook) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF2563EB)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("📖", fontSize = 8.sp)
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(BubbleShapes.Pill)
                                .clickable {
                                    if (isLeftTrayOpen) {
                                        scope.launch {
                                            isLeftTrayOpen = false
                                            offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                        }
                                    } else {
                                        onOpenHomework()
                                    }
                                }
                        ) {
                            Text(
                                text = lesson.subject,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (lesson.isCompleted) TextDecoration.LineThrough else null,
                                color = if (lesson.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Teacher
                    if (lesson.teacher.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = lesson.teacher,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // --- CONTROL WORK ALERT BADGE ---
                    if (lesson.isControlWork) {
                        Surface(
                            shape = BubbleShapes.Inner,
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clip(BubbleShapes.Inner)
                                .clickable { onOpenHomework() }
                                .testTag("lesson_control_work_badge_${lesson.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = AppL10nCore.testWorkLabel(language),
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (lesson.controlWorkTopic.isNotBlank())
                                            AppL10nCore.testWorkWithTopic(lesson.controlWorkTopic, language)
                                        else
                                            "🔥 ${AppL10nCore.testWorkLabel(language)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = Color(0xFFB91C1C),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = AppL10nCore.tapForDetailsAndHw(language),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 10.sp,
                                        color = Color(0xFFDC2626).copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }

                    // --- HOMEWORK ASSIGNMENT BADGE (shown only when homework is present; adding via swipe left) ---
                    if (lesson.homework.isNotBlank()) {
                        Surface(
                            shape = BubbleShapes.Inner,
                            color = if (lesson.isHomeworkDone)
                                Color(0xFFDCFCE7)
                            else
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (lesson.isHomeworkDone) Color(0xFF86EFAC) else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clip(BubbleShapes.Inner)
                                .clickable { onOpenHomework() }
                                .testTag("lesson_homework_badge_${lesson.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (lesson.isHomeworkDone) Icons.Default.AssignmentTurnedIn
                                    else Icons.AutoMirrored.Filled.Assignment,
                                    contentDescription = null,
                                    tint = if (lesson.isHomeworkDone) Color(0xFF15803D)
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = AppL10nCore.hwPrefix(lesson.homework, language),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        textDecoration = if (lesson.isHomeworkDone) TextDecoration.LineThrough else null,
                                        color = if (lesson.isHomeworkDone) Color(0xFF166534)
                                        else MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = onToggleHomeworkDone,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = if (lesson.isHomeworkDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = Strings.homeworkDone(language),
                                        tint = if (lesson.isHomeworkDone) Color(0xFF15803D) else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // --- NOTES CONTAINER ---
                    if (lesson.note.isNotBlank()) {
                        if (isNotesLocked) {
                            Surface(
                                shape = BubbleShapes.Inner,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .clip(BubbleShapes.Inner)
                                    .clickable { onRequestUnlock() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = AppL10nCore.privateNoteProtected(language),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = AppL10nCore.privateNoteProtected(language),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = BubbleShapes.Inner,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Notes,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = lesson.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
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
