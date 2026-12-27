package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.weather.WeatherUiState
import com.example.ui.localization.AppL10nCore
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AuroraGreetingBanner(
    currentHour: Int,
    language: AppLanguage,
    weatherState: WeatherUiState,
    onWeatherClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greetingText = remember(currentHour, language) {
        val base = Strings.getGreeting(language, currentHour)
        if (base.endsWith("!")) base else "$base!"
    }

    val formattedDate = remember(currentHour) {
        SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date())
    }

    val infiniteTransition = rememberInfiniteTransition(label = "aurora_transition")
    val phase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase1"
    )
    val phase2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 17000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase2"
    )
    val shimmer by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_shimmer"
    )

    val borderBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF34D399).copy(alpha = 0.65f),
                Color(0xFF38BDF8).copy(alpha = 0.55f),
                Color(0xFFA78BFA).copy(alpha = 0.65f)
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .shadow(
                elevation = 16.dp,
                shape = BubbleShapes.Card,
                spotColor = Color(0xFF10B981).copy(alpha = 0.36f),
                ambientColor = Color(0xFF6366F1).copy(alpha = 0.28f)
            )
            .clip(BubbleShapes.Card)
            .testTag("today_aurora_banner"),
        shape = BubbleShapes.Card,
        border = BorderStroke(1.4.dp, borderBrush),
        color = Color(0xFF060C1F)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Animated Northern Lights Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Deep polar night sky
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF040817),
                            Color(0xFF0A1634),
                            Color(0xFF111C3D)
                        )
                    )
                )

                // Soft background aurora bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF10B981).copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(w * (0.28f + 0.12f * sin(phase1)), h * 0.32f),
                        radius = w * 0.65f
                    ),
                    center = Offset(w * (0.28f + 0.12f * sin(phase1)), h * 0.32f),
                    radius = w * 0.65f
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF8B5CF6).copy(alpha = 0.26f),
                            Color.Transparent
                        ),
                        center = Offset(w * (0.74f + 0.10f * cos(phase2)), h * 0.28f),
                        radius = w * 0.60f
                    ),
                    center = Offset(w * (0.74f + 0.10f * cos(phase2)), h * 0.28f),
                    radius = w * 0.60f
                )

                // Curtain 1: Emerald-Teal Ribbon
                val path1 = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    val steps = 14
                    for (i in steps downTo 0) {
                        val t = i.toFloat() / steps
                        val x = w * t
                        val y = h * (0.56f + 0.14f * sin(t * 4.5f + phase1) + 0.06f * cos(t * 7f - phase2))
                        lineTo(x, y)
                    }
                    close()
                }
                drawPath(
                    path = path1,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF10B981).copy(alpha = 0.38f),
                            Color(0xFF34D399).copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )

                // Curtain 2: Cyan-Indigo Ribbon
                val path2 = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    val steps = 14
                    for (i in steps downTo 0) {
                        val t = i.toFloat() / steps
                        val x = w * t
                        val y = h * (0.44f + 0.13f * cos(t * 4.0f - phase2) + 0.05f * sin(t * 6.5f + phase1))
                        lineTo(x, y)
                    }
                    close()
                }
                drawPath(
                    path = path2,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF6366F1).copy(alpha = 0.16f),
                            Color(0xFF06B6D4).copy(alpha = 0.38f),
                            Color(0xFF38BDF8).copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    )
                )

                // Curtain 3: Violet Aurora Crest
                val path3 = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    val steps = 12
                    for (i in steps downTo 0) {
                        val t = i.toFloat() / steps
                        val x = w * t
                        val y = h * (0.30f + 0.10f * sin(t * 3.5f + phase2 + 1.1f))
                        lineTo(x, y)
                    }
                    close()
                }
                drawPath(
                    path = path3,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFA855F7).copy(alpha = 0.25f),
                            Color(0xFFEC4899).copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                )

                // Subtle stars
                val starPoints = listOf(
                    Offset(0.12f, 0.18f),
                    Offset(0.27f, 0.12f),
                    Offset(0.46f, 0.22f),
                    Offset(0.68f, 0.15f),
                    Offset(0.86f, 0.24f),
                    Offset(0.92f, 0.11f),
                    Offset(0.08f, 0.42f)
                )
                starPoints.forEachIndexed { idx, rel ->
                    val alpha = if (idx % 2 == 0) shimmer else (1.25f - shimmer).coerceIn(0.25f, 0.9f)
                    drawCircle(
                        color = Color.White.copy(alpha = alpha * 0.75f),
                        radius = if (idx % 3 == 0) 2.6f else 1.8f,
                        center = Offset(w * rel.x, h * rel.y)
                    )
                }
            }

            // Foreground Typography & Weather/Date Row
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Slightly above vertical middle
                Spacer(modifier = Modifier.weight(0.65f))

                Text(
                    text = greetingText,
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.45f),
                            offset = Offset(0f, 3f),
                            blurRadius = 12f
                        )
                    ),
                    modifier = Modifier.testTag("aurora_greeting_text")
                )

                Spacer(modifier = Modifier.weight(1.0f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Weather Pill (interactive for city picker / refresh)
                    Surface(
                        shape = BubbleShapes.Pill,
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .widthIn(max = 225.dp)
                            .clip(BubbleShapes.Pill)
                            .clickable { onWeatherClick() }
                            .testTag("aurora_weather_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when (weatherState) {
                                is WeatherUiState.Loading -> {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${AppL10nCore.weatherChipTitle(language)}...",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                is WeatherUiState.Ready -> {
                                    val w = weatherState.weather
                                    val sign = if (w.temperatureC > 0) "+" else ""
                                    Text(text = w.emoji, fontSize = 14.sp)
                                    Text(
                                        text = "$sign${w.temperatureC}° • ${w.cityName}",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                is WeatherUiState.NeedsLocationOrCity,
                                is WeatherUiState.Error -> {
                                    Text(text = "📍", fontSize = 13.sp)
                                    Text(
                                        text = AppL10nCore.selectCityChip(language),
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Right: Date in DD/MM format
                    Surface(
                        shape = BubbleShapes.Pill,
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.testTag("aurora_date_pill")
                    ) {
                        Text(
                            text = formattedDate,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}
