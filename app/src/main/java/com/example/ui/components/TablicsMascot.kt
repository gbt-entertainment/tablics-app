package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.MascotPhraseBankLocalized
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class MascotEmotion {
    NEUTRAL,
    HAPPY,
    SAD,
    ANGRY,
    SURPRISED,
    WINK
}

enum class MascotCorner {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT
}

const val MASCOT_FPS_DELAY_MS = 67L // ~15 FPS (1000ms / 15)

fun nextSequentialEmotion(current: MascotEmotion): MascotEmotion {
    val entries = MascotEmotion.entries
    return entries[(current.ordinal + 1) % entries.size]
}

/**
 * Interactive 15 FPS mascot modeled after the user's sketches:
 * - Vertical shield-bottomed head
 * - Closed 3-lobe sweeping hair silhouette
 * - Two floating circular ring hands on left and right
 * - Sequential tap-based emotion switching
 * - Free drag reaction anywhere on screen
 */
@Composable
fun TablicsMascot(
    emotion: MascotEmotion,
    frameTick: Int,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    jumpProgress: Float = 0f,
    isBeingDragged: Boolean = false,
    isWavingLeft: Boolean = false,
    isWavingRight: Boolean = false,
    isSpeaking: Boolean = false,
    tiltDegrees: Float = 0f,
    language: AppLanguage = AppLanguage.EN
) {
    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = AppL10nCore.mascotCd(language) }
            .testTag("tablics_mascot"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val minDim = minOf(w, h)

            // 15 FPS discrete stepped phase (0f..2*PI)
            val cyclePhase = (frameTick % 30) / 30f * (2f * PI.toFloat())
            val wavePhase = (frameTick % 12) / 12f * (2f * PI.toFloat())

            // Blink on frames 54..55 out of every 58 frames (~3.8s at 15 FPS)
            val isBlinking = (frameTick % 58) in 54..55

            // Stepped 15 FPS idle & interaction offsets
            val bobY = sin(cyclePhase) * (minDim * 0.02f)
            val jumpOffsetY = -sin(jumpProgress * PI.toFloat()) * (minDim * 0.16f)
            val totalBodyY = bobY + jumpOffsetY

            val angerShakeX = if (emotion == MascotEmotion.ANGRY) {
                if (frameTick % 2 == 0) minDim * 0.012f else -minDim * 0.012f
            } else {
                0f
            }

            val dragTilt = if (isBeingDragged) sin(wavePhase) * 5f else 0f

            val handIdleBobLeft = sin(cyclePhase + 0.8f) * (minDim * 0.032f)
            val handIdleBobRight = sin(cyclePhase + 2.4f) * (minDim * 0.032f)
            val handFloatX = cos(cyclePhase) * (minDim * 0.011f)

            val strokeWidth = (minDim * 0.036f).coerceAtLeast(2.2f)
            val outlineColor = Color(0xFF111827)
            val fillColor = Color.White

            rotate(
                degrees = tiltDegrees + dragTilt,
                pivot = Offset(w * 0.5f, h * 0.55f)
            ) {
                // --- 1. HEAD / BODY & HAIR SILHOUETTE ---
                drawMascotBodyAndHair(
                    w = w,
                    h = h,
                    offsetX = angerShakeX,
                    offsetY = totalBodyY,
                    hairTilt = sin(cyclePhase) * 1.4f,
                    strokeWidth = strokeWidth,
                    outlineColor = outlineColor,
                    fillColor = fillColor
                )

                // --- 2. FACIAL EXPRESSION ---
                drawMascotFace(
                    w = w,
                    h = h,
                    offsetX = angerShakeX,
                    offsetY = totalBodyY,
                    emotion = emotion,
                    isBeingDragged = isBeingDragged,
                    isBlinking = isBlinking,
                    isSpeaking = isSpeaking,
                    frameTick = frameTick,
                    strokeWidth = strokeWidth,
                    outlineColor = outlineColor
                )

                // --- 3. CIRCULAR HANDS ("руки это то, что круг") ---
                val handRadius = minDim * 0.068f
                val leftHandBaseX = w * 0.155f - handFloatX + angerShakeX * 0.5f
                val rightHandBaseX = w * 0.845f + handFloatX + angerShakeX * 0.5f

                val emotionHandOffsetY = when {
                    isBeingDragged -> minDim * 0.045f
                    emotion == MascotEmotion.HAPPY -> -minDim * 0.045f
                    emotion == MascotEmotion.SURPRISED -> -minDim * 0.06f
                    emotion == MascotEmotion.SAD -> minDim * 0.055f
                    emotion == MascotEmotion.ANGRY -> -minDim * 0.02f
                    else -> 0f
                }

                val leftWaveY = if (isWavingLeft) {
                    -minDim * 0.14f + sin(wavePhase) * (minDim * 0.065f)
                } else {
                    0f
                }
                val leftWaveX = if (isWavingLeft) {
                    cos(wavePhase) * (minDim * 0.04f)
                } else {
                    0f
                }

                val rightWaveY = if (isWavingRight) {
                    -minDim * 0.14f + sin(wavePhase) * (minDim * 0.065f)
                } else {
                    0f
                }
                val rightWaveX = if (isWavingRight) {
                    -cos(wavePhase) * (minDim * 0.04f)
                } else {
                    0f
                }

                val leftCenter = Offset(
                    x = leftHandBaseX + leftWaveX,
                    y = h * 0.625f + handIdleBobLeft + emotionHandOffsetY + jumpOffsetY * 1.15f + leftWaveY
                )
                val rightCenter = Offset(
                    x = rightHandBaseX + rightWaveX,
                    y = h * 0.625f + handIdleBobRight + emotionHandOffsetY + jumpOffsetY * 1.15f + rightWaveY
                )

                drawCircleHand(leftCenter, handRadius, strokeWidth, fillColor, outlineColor)
                drawCircleHand(rightCenter, handRadius, strokeWidth, fillColor, outlineColor)
            }
        }
    }
}

private fun DrawScope.drawCircleHand(
    center: Offset,
    radius: Float,
    strokeWidth: Float,
    fillColor: Color,
    outlineColor: Color
) {
    drawCircle(
        color = fillColor,
        radius = radius,
        center = center
    )
    drawCircle(
        color = outlineColor,
        radius = radius,
        center = center,
        style = Stroke(width = strokeWidth)
    )
}

private fun DrawScope.drawMascotBodyAndHair(
    w: Float,
    h: Float,
    offsetX: Float,
    offsetY: Float,
    hairTilt: Float,
    strokeWidth: Float,
    outlineColor: Color,
    fillColor: Color
) {
    // Thicker/fuller vertical shield-shaped head ("сделай голову чуть потолще")
    val leftX = w * 0.295f + offsetX
    val rightX = w * 0.705f + offsetX
    val midX = w * 0.50f + offsetX
    val topY = h * 0.432f + offsetY
    val cornerStartY = h * 0.725f + offsetY
    val chinY = h * 0.832f + offsetY

    val bodyPath = Path().apply {
        moveTo(leftX, topY)
        lineTo(leftX, cornerStartY)
        quadraticTo(leftX, h * 0.775f + offsetY, w * 0.360f + offsetX, h * 0.792f + offsetY)
        lineTo(midX - w * 0.025f, chinY - h * 0.005f)
        quadraticTo(midX, chinY + h * 0.006f, midX + w * 0.025f, chinY - h * 0.005f)
        lineTo(w * 0.640f + offsetX, h * 0.792f + offsetY)
        quadraticTo(rightX, h * 0.775f + offsetY, rightX, cornerStartY)
        lineTo(rightX, topY)
        close()
    }

    drawPath(path = bodyPath, color = fillColor)
    drawPath(
        path = bodyPath,
        color = outlineColor,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Fluffier, fuller closed hair silhouette matching the hair photo ("сделай волосы чуть пышные")
    rotate(
        degrees = hairTilt,
        pivot = Offset(midX, topY)
    ) {
        val hairPath = Path().apply {
            // Left pointed tip (slightly wider fluffy sweep)
            moveTo(w * 0.145f + offsetX, h * 0.468f + offsetY)
            // Left lush rounded dome up to cleft
            cubicTo(
                w * 0.168f + offsetX, h * 0.305f + offsetY,
                w * 0.320f + offsetX, h * 0.285f + offsetY,
                w * 0.375f + offsetX, h * 0.352f + offsetY
            )
            // Top-center taller, fluffier sweeping wave tuft pointing right
            cubicTo(
                w * 0.415f + offsetX, h * 0.198f + offsetY,
                w * 0.578f + offsetX, h * 0.192f + offsetY,
                w * 0.648f + offsetX, h * 0.278f + offsetY
            )
            // Hook back inward under the central wave tip
            quadraticTo(
                w * 0.585f + offsetX, h * 0.325f + offsetY,
                w * 0.545f + offsetX, h * 0.338f + offsetY
            )
            // Right lush rounded dome sweeping down to right pointed tip
            cubicTo(
                w * 0.672f + offsetX, h * 0.305f + offsetY,
                w * 0.808f + offsetX, h * 0.342f + offsetY,
                w * 0.855f + offsetX, h * 0.472f + offsetY
            )
            // Closed bottom hair contour across forehead back to left tip
            cubicTo(
                w * 0.700f + offsetX, h * 0.435f + offsetY,
                w * 0.300f + offsetX, h * 0.435f + offsetY,
                w * 0.145f + offsetX, h * 0.468f + offsetY
            )
            close()
        }

        drawPath(path = hairPath, color = fillColor)
        drawPath(
            path = hairPath,
            color = outlineColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawMascotFace(
    w: Float,
    h: Float,
    offsetX: Float,
    offsetY: Float,
    emotion: MascotEmotion,
    isBeingDragged: Boolean,
    isBlinking: Boolean,
    isSpeaking: Boolean,
    frameTick: Int,
    strokeWidth: Float,
    outlineColor: Color
) {
    // Balanced eye spacing for thicker head
    val leftEyeX = w * 0.422f + offsetX
    val rightEyeX = w * 0.578f + offsetX
    val eyeTopY = h * 0.525f + offsetY
    val eyeBottomY = h * 0.615f + offsetY
    val eyeMidY = (eyeTopY + eyeBottomY) * 0.5f
    val mouthY = h * 0.688f + offsetY
    val midX = w * 0.50f + offsetX

    val stroke = Stroke(width = strokeWidth * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val effectiveEmotion = if (isBeingDragged) MascotEmotion.SURPRISED else emotion

    if (isBlinking && effectiveEmotion != MascotEmotion.SURPRISED) {
        drawLine(
            color = outlineColor,
            start = Offset(leftEyeX - w * 0.025f, eyeMidY),
            end = Offset(leftEyeX + w * 0.025f, eyeMidY),
            strokeWidth = strokeWidth * 0.88f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = outlineColor,
            start = Offset(rightEyeX - w * 0.025f, eyeMidY),
            end = Offset(rightEyeX + w * 0.025f, eyeMidY),
            strokeWidth = strokeWidth * 0.88f,
            cap = StrokeCap.Round
        )
    } else {
        when (effectiveEmotion) {
            MascotEmotion.NEUTRAL -> {
                drawLine(outlineColor, Offset(leftEyeX, eyeTopY), Offset(leftEyeX, eyeBottomY), strokeWidth * 0.94f, StrokeCap.Round)
                drawLine(outlineColor, Offset(rightEyeX, eyeTopY), Offset(rightEyeX, eyeBottomY), strokeWidth * 0.94f, StrokeCap.Round)
            }

            MascotEmotion.HAPPY -> {
                val blushAlpha = 0.55f
                drawOval(
                    color = Color(0xFFFF8A9B).copy(alpha = blushAlpha),
                    topLeft = Offset(w * 0.342f + offsetX, h * 0.618f + offsetY),
                    size = Size(w * 0.06f, h * 0.032f)
                )
                drawOval(
                    color = Color(0xFFFF8A9B).copy(alpha = blushAlpha),
                    topLeft = Offset(w * 0.598f + offsetX, h * 0.618f + offsetY),
                    size = Size(w * 0.06f, h * 0.032f)
                )
                val leftArc = Path().apply {
                    moveTo(leftEyeX - w * 0.032f, eyeMidY + h * 0.015f)
                    quadraticTo(leftEyeX, eyeTopY - h * 0.015f, leftEyeX + w * 0.032f, eyeMidY + h * 0.015f)
                }
                val rightArc = Path().apply {
                    moveTo(rightEyeX - w * 0.032f, eyeMidY + h * 0.015f)
                    quadraticTo(rightEyeX, eyeTopY - h * 0.015f, rightEyeX + w * 0.032f, eyeMidY + h * 0.015f)
                }
                drawPath(leftArc, outlineColor, style = stroke)
                drawPath(rightArc, outlineColor, style = stroke)
            }

            MascotEmotion.SAD -> {
                drawLine(
                    outlineColor,
                    Offset(leftEyeX - w * 0.035f, eyeTopY - h * 0.01f),
                    Offset(leftEyeX + w * 0.025f, eyeTopY - h * 0.028f),
                    strokeWidth * 0.72f,
                    StrokeCap.Round
                )
                drawLine(
                    outlineColor,
                    Offset(rightEyeX - w * 0.025f, eyeTopY - h * 0.028f),
                    Offset(rightEyeX + w * 0.035f, eyeTopY - h * 0.01f),
                    strokeWidth * 0.72f,
                    StrokeCap.Round
                )
                drawLine(outlineColor, Offset(leftEyeX, eyeTopY + h * 0.015f), Offset(leftEyeX, eyeBottomY), strokeWidth * 0.9f, StrokeCap.Round)
                drawLine(outlineColor, Offset(rightEyeX, eyeTopY + h * 0.015f), Offset(rightEyeX, eyeBottomY), strokeWidth * 0.9f, StrokeCap.Round)
                drawCircle(
                    color = Color(0xFF38BDF8),
                    radius = w * 0.018f,
                    center = Offset(leftEyeX - w * 0.032f, eyeBottomY + h * 0.014f)
                )
            }

            MascotEmotion.ANGRY -> {
                drawLine(
                    outlineColor,
                    Offset(leftEyeX - w * 0.038f, eyeTopY - h * 0.026f),
                    Offset(leftEyeX + w * 0.03f, eyeTopY + h * 0.006f),
                    strokeWidth * 0.85f,
                    StrokeCap.Round
                )
                drawLine(
                    outlineColor,
                    Offset(rightEyeX - w * 0.03f, eyeTopY + h * 0.006f),
                    Offset(rightEyeX + w * 0.038f, eyeTopY - h * 0.026f),
                    strokeWidth * 0.85f,
                    StrokeCap.Round
                )
                drawLine(outlineColor, Offset(leftEyeX, eyeTopY + h * 0.018f), Offset(leftEyeX, eyeBottomY), strokeWidth * 0.94f, StrokeCap.Round)
                drawLine(outlineColor, Offset(rightEyeX, eyeTopY + h * 0.018f), Offset(rightEyeX, eyeBottomY), strokeWidth * 0.94f, StrokeCap.Round)
            }

            MascotEmotion.SURPRISED -> {
                drawOval(
                    color = outlineColor,
                    topLeft = Offset(leftEyeX - w * 0.026f, eyeTopY),
                    size = Size(w * 0.052f, h * 0.082f),
                    style = Stroke(width = strokeWidth * 0.82f)
                )
                drawOval(
                    color = outlineColor,
                    topLeft = Offset(rightEyeX - w * 0.026f, eyeTopY),
                    size = Size(w * 0.052f, h * 0.082f),
                    style = Stroke(width = strokeWidth * 0.82f)
                )
            }

            MascotEmotion.WINK -> {
                drawLine(outlineColor, Offset(leftEyeX, eyeTopY), Offset(leftEyeX, eyeBottomY), strokeWidth * 0.94f, StrokeCap.Round)
                val winkPath = Path().apply {
                    moveTo(rightEyeX + w * 0.028f, eyeTopY + h * 0.015f)
                    lineTo(rightEyeX - w * 0.024f, eyeMidY)
                    lineTo(rightEyeX + w * 0.028f, eyeBottomY - h * 0.015f)
                }
                drawPath(winkPath, outlineColor, style = stroke)
            }
        }
    }

    // Mouth (animated open/close when speaking, or static emotion mouth)
    if (isSpeaking) {
        val talkPhase = (frameTick / 2) % 4
        val mouthW = when (talkPhase) {
            0 -> w * 0.088f
            1 -> w * 0.116f
            2 -> w * 0.102f
            else -> w * 0.076f
        }
        val mouthH = when (talkPhase) {
            0 -> h * 0.024f
            1 -> h * 0.068f
            2 -> h * 0.046f
            else -> h * 0.012f
        }
        val mouthCenterY = mouthY + h * 0.012f
        if (talkPhase == 3) {
            drawLine(
                color = outlineColor,
                start = Offset(midX - mouthW * 0.5f, mouthCenterY),
                end = Offset(midX + mouthW * 0.5f, mouthCenterY),
                strokeWidth = strokeWidth * 0.9f,
                cap = StrokeCap.Round
            )
        } else {
            val topLeft = Offset(midX - mouthW * 0.5f, mouthCenterY - mouthH * 0.5f)
            val mouthSize = Size(mouthW, mouthH)
            drawOval(
                color = outlineColor,
                topLeft = topLeft,
                size = mouthSize
            )
            if (talkPhase == 1 || talkPhase == 2) {
                drawOval(
                    color = Color(0xFFFB7185),
                    topLeft = Offset(midX - mouthW * 0.28f, mouthCenterY + mouthH * 0.05f),
                    size = Size(mouthW * 0.56f, mouthH * 0.36f)
                )
            }
            drawOval(
                color = outlineColor,
                topLeft = topLeft,
                size = mouthSize,
                style = Stroke(width = strokeWidth * 0.65f)
            )
        }
    } else {
        when (effectiveEmotion) {
            MascotEmotion.NEUTRAL -> {
                drawLine(
                    color = outlineColor,
                    start = Offset(midX - w * 0.058f, mouthY),
                    end = Offset(midX + w * 0.058f, mouthY),
                    strokeWidth = strokeWidth * 0.9f,
                    cap = StrokeCap.Round
                )
            }

            MascotEmotion.HAPPY -> {
                val smilePath = Path().apply {
                    moveTo(midX - w * 0.068f, mouthY - h * 0.01f)
                    quadraticTo(midX, mouthY + h * 0.052f, midX + w * 0.068f, mouthY - h * 0.01f)
                }
                drawPath(smilePath, outlineColor, style = stroke)
            }

            MascotEmotion.SAD -> {
                val frownPath = Path().apply {
                    moveTo(midX - w * 0.06f, mouthY + h * 0.024f)
                    quadraticTo(midX, mouthY - h * 0.032f, midX + w * 0.06f, mouthY + h * 0.024f)
                }
                drawPath(frownPath, outlineColor, style = stroke)
            }

            MascotEmotion.ANGRY -> {
                val zigzagMouth = Path().apply {
                    moveTo(midX - w * 0.065f, mouthY + h * 0.014f)
                    lineTo(midX - w * 0.022f, mouthY - h * 0.016f)
                    lineTo(midX + w * 0.022f, mouthY + h * 0.014f)
                    lineTo(midX + w * 0.065f, mouthY - h * 0.016f)
                }
                drawPath(zigzagMouth, outlineColor, style = stroke)
            }

            MascotEmotion.SURPRISED -> {
                drawCircle(
                    color = outlineColor,
                    radius = w * 0.034f,
                    center = Offset(midX, mouthY + h * 0.005f),
                    style = Stroke(width = strokeWidth * 0.82f)
                )
            }

            MascotEmotion.WINK -> {
                val smirkPath = Path().apply {
                    moveTo(midX - w * 0.06f, mouthY + h * 0.005f)
                    quadraticTo(midX + w * 0.012f, mouthY + h * 0.042f, midX + w * 0.065f, mouthY - h * 0.016f)
                }
                drawPath(smirkPath, outlineColor, style = stroke)
            }
        }
    }
}

/**
 * Global corner peeking mascot overlay triggered when the user double-taps
 * with two fingers in any corner of ANY screen. Runs at 15 FPS.
 * - On TodayScreen (seatOffsetInContainer != null): hops onto its home seat next to search.
 * - On other screens (Schedule, Homework, AI, etc.): waves and slides back behind the corner edge.
 */
@Composable
fun CornerPeekingMascotOverlay(
    corner: MascotCorner,
    peekFrame: Int,
    containerWidthPx: Float,
    containerHeightPx: Float,
    seatOffsetInContainer: Offset?,
    mascotSizePx: Float,
    emotion: MascotEmotion,
    modifier: Modifier = Modifier,
    language: AppLanguage = AppLanguage.EN
) {
    val isLeft = corner == MascotCorner.TOP_LEFT || corner == MascotCorner.BOTTOM_LEFT
    val isTop = corner == MascotCorner.TOP_LEFT || corner == MascotCorner.TOP_RIGHT

    val edgeStartX = if (isLeft) -mascotSizePx * 0.82f else containerWidthPx - mascotSizePx * 0.18f
    val edgePeekX = if (isLeft) -mascotSizePx * 0.08f else containerWidthPx - mascotSizePx * 0.92f
    val edgeY = if (isTop) {
        containerHeightPx * 0.14f
    } else {
        containerHeightPx * 0.72f
    }

    val currentX: Float
    val currentY: Float
    val currentTilt: Float
    val jumpProg: Float

    when {
        peekFrame <= 10 -> {
            val t = peekFrame / 10f
            currentX = edgeStartX + (edgePeekX - edgeStartX) * t
            currentY = edgeY
            currentTilt = if (isLeft) 22f * t else -22f * t
            jumpProg = 0f
        }
        peekFrame <= 28 -> {
            currentX = edgePeekX
            currentY = edgeY
            currentTilt = if (isLeft) 22f else -22f
            jumpProg = 0f
        }
        seatOffsetInContainer != null -> {
            val t = ((peekFrame - 28) / 14f).coerceIn(0f, 1f)
            currentX = edgePeekX + (seatOffsetInContainer.x - edgePeekX) * t
            val arcLift = sin(t * PI.toFloat()) * (mascotSizePx * 0.95f)
            currentY = edgeY + (seatOffsetInContainer.y - edgeY) * t - arcLift
            currentTilt = (if (isLeft) 22f else -22f) * (1f - t)
            jumpProg = if (t > 0.85f) (1f - t) * 4f else 0f
        }
        else -> {
            val t = ((peekFrame - 28) / 12f).coerceIn(0f, 1f)
            currentX = edgePeekX + (edgeStartX - edgePeekX) * t
            currentY = edgeY
            currentTilt = (if (isLeft) 22f else -22f) * (1f - t)
            jumpProg = 0f
        }
    }

    val wavingLeft = !isLeft && peekFrame in 8..28
    val wavingRight = isLeft && peekFrame in 8..28

    val displayEmotion = when {
        peekFrame <= 10 -> MascotEmotion.SURPRISED
        peekFrame <= 28 -> MascotEmotion.HAPPY
        else -> emotion
    }

    Box(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val sizeDp = with(density) { mascotSizePx.toDp() }

        TablicsMascot(
            emotion = displayEmotion,
            frameTick = peekFrame,
            size = sizeDp,
            jumpProgress = jumpProg,
            isWavingLeft = wavingLeft,
            isWavingRight = wavingRight,
            tiltDegrees = currentTilt,
            language = language,
            modifier = Modifier.graphicsLayer {
                translationX = currentX
                translationY = currentY
            }
        )
    }
}

data class MascotSpeechEvent(
    val text: String,
    val emotion: MascotEmotion,
    val id: Long = System.currentTimeMillis()
)

object MascotPhraseBank {
    const val MIN_INTERVAL_MS = 20L * 1_000L
    const val MAX_INTERVAL_MS = 40L * 1_000L

    val russianPhrases: List<Pair<String, MascotEmotion>> = listOf(
        "Честно, я уже устал учиться." to MascotEmotion.SAD,
        "Может, сделаем перерыв на чай?" to MascotEmotion.WINK,
        "Сколько там минут до звонка осталось?" to MascotEmotion.SURPRISED,
        "Держись, осталось ещё чуть-чуть!" to MascotEmotion.HAPPY,
        "Опять домашка... Но мы справимся!" to MascotEmotion.NEUTRAL,
        "Кто вообще придумал учить это всё?!" to MascotEmotion.ANGRY,
        "Пора бы размять шею и потянуться." to MascotEmotion.HAPPY,
        "Хочу каникулы прямо с понедельника." to MascotEmotion.SAD,
        "Учебник сам себя не откроет, увы." to MascotEmotion.WINK,
        "Если долго смотреть в конспект, конспект моргнёт." to MascotEmotion.SURPRISED,
        "Не забудь попить воды, ты молодец!" to MascotEmotion.HAPPY,
        "Кажется, мозг просит 5 минут тишины." to MascotEmotion.SAD,
        "Ещё один урок — и мы на шаг ближе к пятнице!" to MascotEmotion.HAPPY,
        "Ударный режим сам себя не удержит!" to MascotEmotion.WINK,
        "Иногда я просто завидую котам — они не ходят в школу." to MascotEmotion.NEUTRAL,
        "Псст, спроси у Hex AI, если лень искать в тетради." to MascotEmotion.WINK,
        "У меня уже глаза в кучу от этих формул." to MascotEmotion.SAD,
        "Кто-нибудь видел мою мотивацию? Она ушла на перемену." to MascotEmotion.SURPRISED,
        "Спина прямая, взгляд уверенный — мы идём за пятёркой!" to MascotEmotion.HAPPY,
        "Вторая смена или первая — главное, что потом домой." to MascotEmotion.NEUTRAL,
        "Если закрыть тетрадь, домашка ведь не исчезнет?" to MascotEmotion.SURPRISED,
        "Давай хотя бы один параграф — и отдыхать!" to MascotEmotion.WINK,
        "Зачем учить синусы, если можно просто спать..." to MascotEmotion.SAD,
        "Ого, ты сегодня так быстро всё делаешь!" to MascotEmotion.HAPPY,
        "Контрольная близко... Но мы её победим!" to MascotEmotion.ANGRY,
        "Только не говори, что завтра ещё и диктант." to MascotEmotion.SURPRISED,
        "За выполненное Д/З дают +50 TabCoins, между прочим!" to MascotEmotion.WINK,
        "Когда уже изобретут закачку знаний прямо во сне?" to MascotEmotion.NEUTRAL,
        "Тихо, идёт сложный мыслительный процесс." to MascotEmotion.NEUTRAL,
        "А ты точно не забыл положить сменку?" to MascotEmotion.SURPRISED,
        "Сижу, смотрю на расписание и мечтаю о субботе." to MascotEmotion.SAD,
        "Главное — не уснуть прямо на первой парте." to MascotEmotion.WINK,
        "Ты сегодня просто машина продуктивности!" to MascotEmotion.HAPPY,
        "Опять эта домашка бесконечная, сколько можно!" to MascotEmotion.ANGRY,
        "Пять минут отдыха — и снова в бой." to MascotEmotion.HAPPY,
        "Надеюсь, учитель сегодня в хорошем настроении." to MascotEmotion.NEUTRAL,
        "А в столовке сегодня булочки с корицей?" to MascotEmotion.SURPRISED,
        "Пишу конспект так красиво, что сам себе завидую." to MascotEmotion.WINK,
        "Мои батарейки садятся быстрее телефона." to MascotEmotion.SAD,
        "Всё будет супер, просто делай шаг за шагом!" to MascotEmotion.HAPPY,
        "Кто вообще решил, что 8 утра — это время для учёбы?!" to MascotEmotion.ANGRY,
        "Слушай, а у нас каникулы скоро?" to MascotEmotion.SURPRISED,
        "Не переживай, даже Эйнштейн иногда тупил над задачами." to MascotEmotion.WINK,
        "Пора проверить, все ли уроки отмечены свайпом!" to MascotEmotion.HAPPY,
        "Чувствую, сегодня я запомню ровно ноль целых ноль десятых." to MascotEmotion.SAD,
        "Какая-то магия: час делаешь Д/З, а прошла минута." to MascotEmotion.SURPRISED,
        "Давай соберём монеток на новый скин для приложения!" to MascotEmotion.HAPPY,
        "Мозг: я всё понял. Рука: пишем полную ерунду." to MascotEmotion.WINK,
        "Только не проси меня пересказывать этот параграф." to MascotEmotion.SAD,
        "Сделай глубокий вдох. У тебя всё отлично получается!" to MascotEmotion.HAPPY,
        "Эх, сейчас бы на диван с пледом, а не вот это всё." to MascotEmotion.SAD,
        "Что-то мне подсказывает, что меня сегодня спросят..." to MascotEmotion.SURPRISED,
        "Без паники! У нас всё под контролем." to MascotEmotion.WINK,
        "Ого, ударный режим растёт как на дрожжах!" to MascotEmotion.HAPPY,
        "Опять забыл, какой кабинет? Посмотри в карточке урока." to MascotEmotion.NEUTRAL,
        "Задачи по физике ломают мне весь внутренний покой." to MascotEmotion.ANGRY,
        "Может, притворимся, что мы уже всё выучили?" to MascotEmotion.WINK,
        "Пятница всё ближе, я её уже почти слышу!" to MascotEmotion.HAPPY,
        "Почему выходные такие короткие, а понедельник такой длинный?" to MascotEmotion.SAD,
        "Упс, я чуть не забыл, что сегодня важный урок!" to MascotEmotion.SURPRISED,
        "Зато после уроков можно спокойно поиграть или погулять." to MascotEmotion.HAPPY,
        "Сначала сделаем самое сложное Д/З, потом будет легче." to MascotEmotion.NEUTRAL,
        "Если бы за зевки ставили оценки, у меня была бы медаль." to MascotEmotion.WINK,
        "Я бы порешал ещё, но мой внутренний ленивец против." to MascotEmotion.SAD,
        "Не сдавайся, даже если тема кажется запутанной!" to MascotEmotion.HAPPY,
        "Подожди... это точно правильная формула?!" to MascotEmotion.SURPRISED,
        "Не забудь глянуть свой Tablics ID-пропуск под баннером." to MascotEmotion.WINK,
        "Устал так, будто разгрузил вагон учебников." to MascotEmotion.SAD,
        "Кто сказал «выходим к доске»?! Я не готов!" to MascotEmotion.ANGRY,
        "Каждая решённая задача делает тебя умнее, честно!" to MascotEmotion.HAPPY,
        "Прямо сейчас где-то кто-то тоже мучается с этой темой." to MascotEmotion.NEUTRAL,
        "Перемена — лучшее изобретение человечества." to MascotEmotion.HAPPY,
        "Интересно, если не моргать, время пойдёт быстрее?" to MascotEmotion.SURPRISED,
        "Хочется просто закрыть глаза и проснуться в июне." to MascotEmotion.SAD,
        "Проверь карманы — ручка точно с собой?" to MascotEmotion.WINK,
        "Сегодня такой день, что хочется только обниматься с подушкой." to MascotEmotion.SAD,
        "Ого, до конца урока совсем немного осталось!" to MascotEmotion.HAPPY,
        "Почему почерк красивый только на первой строчке?!" to MascotEmotion.ANGRY,
        "Я верю в тебя больше, чем в свой будильник." to MascotEmotion.WINK,
        "Школьные годы чудесные... ну, иногда!" to MascotEmotion.NEUTRAL,
        "Пора размять пальцы — свайпни готовое Д/З!" to MascotEmotion.WINK,
        "А ты заметил, какая красивая погода сегодня?" to MascotEmotion.HAPPY,
        "Мне кажется, или в этом тексте слишком много букв?" to MascotEmotion.SAD,
        "Стоп, а какое сегодня число?" to MascotEmotion.SURPRISED,
        "Давай добьём этот предмет и выдохнем с облегчением." to MascotEmotion.HAPPY,
        "Снова забыл выучить правило... Ладно, импровизируем!" to MascotEmotion.WINK,
        "Голова кипит, срочно нужен свежий воздух!" to MascotEmotion.ANGRY,
        "Главное — вовремя зарядить и телефон, и себя." to MascotEmotion.NEUTRAL,
        "Даже маленькая победа сегодня — уже крутой результат." to MascotEmotion.HAPPY,
        "У меня такое чувство, что уроки сегодня длятся вечность." to MascotEmotion.SAD,
        "Слушай, а что будет, если нажать на микрофон в поиске?" to MascotEmotion.SURPRISED,
        "Я тут присматриваю за твоим расписанием, не волнуйся." to MascotEmotion.WINK,
        "Ох, как же не хочется открывать ещё одну страницу..." to MascotEmotion.SAD,
        "Ты справишься, я в этом на 100% уверен!" to MascotEmotion.HAPPY,
        "Если что-то непонятно — смело пиши Hex AI." to MascotEmotion.WINK,
        "Понедельник, зачем ты так быстро наступаешь?!" to MascotEmotion.ANGRY,
        "Улыбнись! Учёба заканчивается быстрее, чем кажется." to MascotEmotion.HAPPY,
        "Память, пожалуйста, не подведи на следующем уроке." to MascotEmotion.NEUTRAL,
        "Вау, ты реально всё успеваешь! Респект!" to MascotEmotion.SURPRISED,
        "Ладно, ещё чуть-чуть потерпим — и свобода!" to MascotEmotion.WINK
    )

    val englishPhrases: List<Pair<String, MascotEmotion>> = listOf(
        "Honestly, I'm already tired of studying." to MascotEmotion.SAD,
        "How many minutes until the bell?" to MascotEmotion.SURPRISED,
        "Hang in there, you've got this!" to MascotEmotion.HAPPY,
        "My brain is asking for a snack break." to MascotEmotion.WINK,
        "Don't forget to drink some water!" to MascotEmotion.HAPPY,
        "One step closer to the weekend!" to MascotEmotion.WINK
    )

    fun nextRandomDelayMs(random: Random = Random.Default): Long {
        return random.nextLong(MIN_INTERVAL_MS, MAX_INTERVAL_MS + 1L)
    }

    fun pickRandomPhrase(
        language: AppLanguage,
        lastPhrase: String? = null,
        random: Random = Random.Default
    ): MascotSpeechEvent {
        val pool = if (language == AppLanguage.RU) {
            russianPhrases
        } else {
            MascotPhraseBankLocalized.phrasesFor(language).ifEmpty { englishPhrases }
        }
        val filtered = if (pool.size > 1 && lastPhrase != null) {
            pool.filter { it.first != lastPhrase }
        } else {
            pool
        }
        val (text, emotion) = filtered[random.nextInt(filtered.size)]
        return MascotSpeechEvent(text = text, emotion = emotion)
    }

    fun pickRandomPhrase(
        isRussian: Boolean = true,
        lastPhrase: String? = null,
        random: Random = Random.Default
    ): MascotSpeechEvent = pickRandomPhrase(
        language = if (isRussian) AppLanguage.RU else AppLanguage.EN,
        lastPhrase = lastPhrase,
        random = random
    )
}

@Composable
fun MascotSpeechBubble(
    speech: MascotSpeechEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = speech != null,
        enter = scaleIn(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ) + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = modifier
    ) {
        if (speech != null) {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .widthIn(min = 120.dp, max = 210.dp)
                    .clickable { onDismiss() }
                    .testTag("mascot_speech_bubble")
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = bubbleGlowBorder(
                        glowColor = MaterialTheme.colorScheme.primary,
                        width = 1.2.dp,
                        alpha = 0.36f
                    ),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .bubbleGlow(
                            shape = RoundedCornerShape(22.dp),
                            glowColor = MaterialTheme.colorScheme.primary,
                            elevation = 8.dp,
                            glowAlpha = 0.22f
                        )
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Text(
                        text = speech.text,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                // Little bubble dots trailing toward the mascot
                Row(
                    modifier = Modifier.padding(end = 26.dp, top = 3.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = bubbleGlowBorder(alpha = 0.35f),
                        modifier = Modifier
                            .size(9.dp)
                            .offset(x = (-4).dp)
                    ) {}
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = bubbleGlowBorder(alpha = 0.35f),
                        modifier = Modifier
                            .size(6.dp)
                            .offset(y = 5.dp)
                    ) {}
                }
            }
        }
    }
}
