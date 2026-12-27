package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class ExpressivePalette(
    val id: String,
    val titleRu: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val tertiaryColor: Color
) {
    INDIGO(
        id = "indigo",
        titleRu = "Индиго",
        primaryColor = Color(0xFF4F46E5),
        secondaryColor = Color(0xFF0284C7),
        tertiaryColor = Color(0xFF0D9488)
    ),
    OCEAN_EMERALD(
        id = "emerald",
        titleRu = "Изумруд",
        primaryColor = Color(0xFF059669),
        secondaryColor = Color(0xFF0891B2),
        tertiaryColor = Color(0xFF4F46E5)
    ),
    SUNSET_AMBER(
        id = "sunset",
        titleRu = "Янтарь",
        primaryColor = Color(0xFFD97706),
        secondaryColor = Color(0xFFEA580C),
        tertiaryColor = Color(0xFFBE185D)
    ),
    BERRY_VIOLET(
        id = "berry",
        titleRu = "Ягода",
        primaryColor = Color(0xFF9333EA),
        secondaryColor = Color(0xFFDB2777),
        tertiaryColor = Color(0xFF4F46E5)
    ),
    MIDNIGHT_SLATE(
        id = "slate",
        titleRu = "Графит",
        primaryColor = Color(0xFF334155),
        secondaryColor = Color(0xFF2563EB),
        tertiaryColor = Color(0xFF0D9488)
    )
}

// 1. INDIGO PALETTE
val IndigoLight = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF0284C7),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0369A1),
    tertiary = Color(0xFF0D9488),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF115E59),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569)
)

val IndigoDark = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF3730A3),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF0369A1),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF115E59),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFF94A3B8)
)

// 2. OCEAN EMERALD PALETTE
val EmeraldLight = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0891B2),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = Color(0xFF4F46E5),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE0E7FF),
    onTertiaryContainer = Color(0xFF1E1B4B),
    background = Color(0xFFF0FDF4),
    onBackground = Color(0xFF064E3B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF064E3B),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF334155)
)

val EmeraldDark = darkColorScheme(
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF064E3B),
    primaryContainer = Color(0xFF065F46),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF164E63),
    secondaryContainer = Color(0xFF155E75),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = Color(0xFF818CF8),
    onTertiary = Color(0xFF1E1B4B),
    tertiaryContainer = Color(0xFF3730A3),
    onTertiaryContainer = Color(0xFFE0E7FF),
    background = Color(0xFF06281E),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF0D3328),
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = Color(0xFF1E3A34),
    onSurfaceVariant = Color(0xFF94A3B8)
)

// 3. SUNSET AMBER PALETTE
val SunsetLight = lightColorScheme(
    primary = Color(0xFFD97706),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF78350F),
    secondary = Color(0xFFEA580C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = Color(0xFF7C2D12),
    tertiary = Color(0xFFBE185D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFCE7F3),
    onTertiaryContainer = Color(0xFF831843),
    background = Color(0xFFFFFBEB),
    onBackground = Color(0xFF451A03),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF451A03),
    surfaceVariant = Color(0xFFF5EBE1),
    onSurfaceVariant = Color(0xFF785E4F)
)

val SunsetDark = darkColorScheme(
    primary = Color(0xFFFBBF24),
    onPrimary = Color(0xFF78350F),
    primaryContainer = Color(0xFFB45309),
    onPrimaryContainer = Color(0xFFFEF3C7),
    secondary = Color(0xFFFB923C),
    onSecondary = Color(0xFF7C2D12),
    secondaryContainer = Color(0xFF9A3412),
    onSecondaryContainer = Color(0xFFFFEDD5),
    tertiary = Color(0xFFF472B6),
    onTertiary = Color(0xFF831843),
    tertiaryContainer = Color(0xFF9D174D),
    onTertiaryContainer = Color(0xFFFCE7F3),
    background = Color(0xFF1C1308),
    onBackground = Color(0xFFFEF3C7),
    surface = Color(0xFF291C0E),
    onSurface = Color(0xFFFEF3C7),
    surfaceVariant = Color(0xFF3F2F20),
    onSurfaceVariant = Color(0xFFD6C3B3)
)

// 4. BERRY VIOLET PALETTE
val BerryLight = lightColorScheme(
    primary = Color(0xFF9333EA),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF3E8FF),
    onPrimaryContainer = Color(0xFF581C87),
    secondary = Color(0xFFDB2777),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFCE7F3),
    onSecondaryContainer = Color(0xFF831843),
    tertiary = Color(0xFF4F46E5),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE0E7FF),
    onTertiaryContainer = Color(0xFF1E1B4B),
    background = Color(0xFFFAF5FF),
    onBackground = Color(0xFF3B0764),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF3B0764),
    surfaceVariant = Color(0xFFF3E8FF),
    onSurfaceVariant = Color(0xFF6B21A8)
)

val BerryDark = darkColorScheme(
    primary = Color(0xFFC084FC),
    onPrimary = Color(0xFF581C87),
    primaryContainer = Color(0xFF6B21A8),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFFF472B6),
    onSecondary = Color(0xFF831843),
    secondaryContainer = Color(0xFF9D174D),
    onSecondaryContainer = Color(0xFFFCE7F3),
    tertiary = Color(0xFF818CF8),
    onTertiary = Color(0xFF1E1B4B),
    tertiaryContainer = Color(0xFF3730A3),
    onTertiaryContainer = Color(0xFFE0E7FF),
    background = Color(0xFF1E0B2B),
    onBackground = Color(0xFFF3E8FF),
    surface = Color(0xFF2C133E),
    onSurface = Color(0xFFF3E8FF),
    surfaceVariant = Color(0xFF421C5D),
    onSurfaceVariant = Color(0xFFD8B4FE)
)

// 5. MIDNIGHT SLATE PALETTE
val SlateLight = lightColorScheme(
    primary = Color(0xFF334155),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE2E8F0),
    onPrimaryContainer = Color(0xFF0F172A),
    secondary = Color(0xFF2563EB),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E40AF),
    tertiary = Color(0xFF0D9488),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF115E59),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569)
)

val SlateDark = darkColorScheme(
    primary = Color(0xFF94A3B8),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF475569),
    onPrimaryContainer = Color(0xFFF8FAFC),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF1E3A8A),
    secondaryContainer = Color(0xFF1D4ED8),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF115E59),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF0B0F17),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF151D2A),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF243042),
    onSurfaceVariant = Color(0xFF94A3B8)
)

fun getExpressiveColorScheme(palette: ExpressivePalette, isDark: Boolean): ColorScheme {
    return when (palette) {
        ExpressivePalette.INDIGO -> if (isDark) IndigoDark else IndigoLight
        ExpressivePalette.OCEAN_EMERALD -> if (isDark) EmeraldDark else EmeraldLight
        ExpressivePalette.SUNSET_AMBER -> if (isDark) SunsetDark else SunsetLight
        ExpressivePalette.BERRY_VIOLET -> if (isDark) BerryDark else BerryLight
        ExpressivePalette.MIDNIGHT_SLATE -> if (isDark) SlateDark else SlateLight
    }
}

// Preset lesson colors
data class LessonColor(val name: String, val hex: String, val color: Color)

val PRESET_LESSON_COLORS = listOf(
    LessonColor("Индиго", "#4F46E5", Color(0xFF4F46E5)),
    LessonColor("Бирюзовый", "#06B6D4", Color(0xFF06B6D4)),
    LessonColor("Янтарь", "#F59E0B", Color(0xFFF59E0B)),
    LessonColor("Изумруд", "#10B981", Color(0xFF10B981)),
    LessonColor("Фиолетовый", "#8B5CF6", Color(0xFF8B5CF6)),
    LessonColor("Розовый", "#EC4899", Color(0xFFEC4899)),
    LessonColor("Коралл", "#F43F5E", Color(0xFFF43F5E)),
    LessonColor("Оранжевый", "#F97316", Color(0xFFF97316)),
    LessonColor("Синий", "#2563EB", Color(0xFF2563EB)),
    LessonColor("Мятный", "#14B8A6", Color(0xFF14B8A6))
)
