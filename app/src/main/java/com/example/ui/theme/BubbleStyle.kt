package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object BubbleShapes {
    val CardCorner = 32.dp
    val InnerCorner = 28.dp
    val PillCorner = 60.dp

    val Card: Shape = RoundedCornerShape(CardCorner)
    val Inner: Shape = RoundedCornerShape(InnerCorner)
    val Pill: Shape = RoundedCornerShape(PillCorner)
}

@Composable
fun bubbleGlowBorder(
    glowColor: Color = MaterialTheme.colorScheme.primary,
    width: Dp = 1.2.dp,
    alpha: Float = 0.28f
): BorderStroke {
    return BorderStroke(
        width = width,
        brush = Brush.linearGradient(
            colors = listOf(
                glowColor.copy(alpha = alpha),
                Color.White.copy(alpha = (alpha * 0.85f).coerceAtMost(0.45f)),
                glowColor.copy(alpha = alpha * 0.7f)
            )
        )
    )
}

@Composable
fun Modifier.bubbleGlow(
    shape: Shape = BubbleShapes.Card,
    glowColor: Color = MaterialTheme.colorScheme.primary,
    elevation: Dp = 10.dp,
    glowAlpha: Float = 0.20f
): Modifier {
    return this.shadow(
        elevation = elevation,
        shape = shape,
        spotColor = glowColor.copy(alpha = glowAlpha),
        ambientColor = glowColor.copy(alpha = glowAlpha * 0.7f)
    )
}
