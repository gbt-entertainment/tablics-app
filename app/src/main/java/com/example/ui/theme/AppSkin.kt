package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class SkinRarity(
    val titleRu: String,
    val badgeColor: Color,
    val containerColor: Color,
    val textColor: Color
) {
    COMMON("Обычный", Color(0xFF64748B), Color(0xFFF1F5F9), Color(0xFF0F172A)),
    RARE("Редкий", Color(0xFF0284C7), Color(0xFFE0F2FE), Color(0xFF0369A1)),
    EPIC("Эпический", Color(0xFF9333EA), Color(0xFFF3E8FF), Color(0xFF6B21A8)),
    MYTHIC("Мифический", Color(0xFFE11D48), Color(0xFFFFE4E6), Color(0xFF9F1239)),
    LEGENDARY("Легендарный", Color(0xFFD97706), Color(0xFFFEF3C7), Color(0xFF92400E))
}

data class AppSkin(
    val id: String,
    val nameRu: String,
    val descriptionRu: String,
    val rarity: SkinRarity,
    val priceCoins: Int,
    val primaryColor: Color,
    val accentColor: Color,
    val gradientColors: List<Color>,
    val lightColors: ColorScheme,
    val darkColors: ColorScheme
) {
    fun getGradientBrush(): Brush = Brush.horizontalGradient(gradientColors)
}

object AppSkins {

    // 1. COMMON: Classic Indigo (Default, Free)
    val CLASSIC_INDIGO = AppSkin(
        id = "classic_indigo",
        nameRu = "Классический Индиго",
        descriptionRu = "Стандартная элегантная тема в глубоких индиго тонах.",
        rarity = SkinRarity.COMMON,
        priceCoins = 0,
        primaryColor = Color(0xFF4F46E5),
        accentColor = Color(0xFF06B6D4),
        gradientColors = listOf(Color(0xFF4F46E5), Color(0xFF06B6D4)),
        lightColors = lightColorScheme(
            primary = Color(0xFF4F46E5),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEEF2FF),
            onPrimaryContainer = Color(0xFF1E1B4B),
            secondary = Color(0xFF0284C7),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE0F2FE),
            onSecondaryContainer = Color(0xFF075985),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF8FAFC),
            onSurfaceVariant = Color(0xFF475569),
            background = Color(0xFFF1F5F9),
            onBackground = Color(0xFF0F172A)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF818CF8),
            onPrimary = Color(0xFF1E1B4B),
            primaryContainer = Color(0xFF312E81),
            onPrimaryContainer = Color(0xFFE0E7FF),
            secondary = Color(0xFF38BDF8),
            onSecondary = Color(0xFF0C4A6E),
            secondaryContainer = Color(0xFF0369A1),
            onSecondaryContainer = Color(0xFFE0F2FE),
            surface = Color(0xFF1E293B),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF0F172A),
            onSurfaceVariant = Color(0xFF94A3B8),
            background = Color(0xFF0F172A),
            onBackground = Color(0xFFF8FAFC)
        )
    )

    // 2. COMMON: Minimal Graphite
    val MINIMAL_GRAPHITE = AppSkin(
        id = "minimal_graphite",
        nameRu = "Минималистичный Графит",
        descriptionRu = "Строгий матовый монохром с лёгким титановым отблеском.",
        rarity = SkinRarity.COMMON,
        priceCoins = 60,
        primaryColor = Color(0xFF334155),
        accentColor = Color(0xFF64748B),
        gradientColors = listOf(Color(0xFF1E293B), Color(0xFF475569)),
        lightColors = lightColorScheme(
            primary = Color(0xFF334155),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFF1F5F9),
            onPrimaryContainer = Color(0xFF0F172A),
            secondary = Color(0xFF475569),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE2E8F0),
            onSecondaryContainer = Color(0xFF1E293B),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF8FAFC),
            onSurfaceVariant = Color(0xFF475569),
            background = Color(0xFFF1F5F9),
            onBackground = Color(0xFF0F172A)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF94A3B8),
            onPrimary = Color(0xFF0F172A),
            primaryContainer = Color(0xFF1E293B),
            onPrimaryContainer = Color(0xFFF1F5F9),
            secondary = Color(0xFFCBD5E1),
            onSecondary = Color(0xFF0F172A),
            secondaryContainer = Color(0xFF334155),
            onSecondaryContainer = Color(0xFFF8FAFC),
            surface = Color(0xFF181E29),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF0F141C),
            onSurfaceVariant = Color(0xFF94A3B8),
            background = Color(0xFF0F141C),
            onBackground = Color(0xFFF8FAFC)
        )
    )

    // 3. RARE: Emerald Mint
    val EMERALD_MINT = AppSkin(
        id = "emerald_mint",
        nameRu = "Изумрудная Мята",
        descriptionRu = "Свежая травяная палитра с освежающим мятным акцентом.",
        rarity = SkinRarity.RARE,
        priceCoins = 160,
        primaryColor = Color(0xFF059669),
        accentColor = Color(0xFF10B981),
        gradientColors = listOf(Color(0xFF059669), Color(0xFF10B981)),
        lightColors = lightColorScheme(
            primary = Color(0xFF059669),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD1FAE5),
            onPrimaryContainer = Color(0xFF064E3B),
            secondary = Color(0xFF0D9488),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFCCFBF1),
            onSecondaryContainer = Color(0xFF115E59),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF064E3B),
            surfaceVariant = Color(0xFFF0FDF4),
            onSurfaceVariant = Color(0xFF047857),
            background = Color(0xFFECFDF5),
            onBackground = Color(0xFF064E3B)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF34D399),
            onPrimary = Color(0xFF064E3B),
            primaryContainer = Color(0xFF065F46),
            onPrimaryContainer = Color(0xFFD1FAE5),
            secondary = Color(0xFF2DD4BF),
            onSecondary = Color(0xFF115E59),
            secondaryContainer = Color(0xFF134E4A),
            onSecondaryContainer = Color(0xFFCCFBF1),
            surface = Color(0xFF064E3B).copy(alpha = 0.5f),
            onSurface = Color(0xFFECFDF5),
            surfaceVariant = Color(0xFF022C22),
            onSurfaceVariant = Color(0xFF6EE7B7),
            background = Color(0xFF022C22),
            onBackground = Color(0xFFECFDF5)
        )
    )

    // 4. RARE: Sunset Amber
    val SUNSET_AMBER = AppSkin(
        id = "sunset_amber",
        nameRu = "Закатный Янтарь",
        descriptionRu = "Тёплый закат с оттенками спелого апельсина и медового янтаря.",
        rarity = SkinRarity.RARE,
        priceCoins = 220,
        primaryColor = Color(0xFFD97706),
        accentColor = Color(0xFFEA580C),
        gradientColors = listOf(Color(0xFFD97706), Color(0xFFEA580C)),
        lightColors = lightColorScheme(
            primary = Color(0xFFD97706),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFEF3C7),
            onPrimaryContainer = Color(0xFF78350F),
            secondary = Color(0xFFEA580C),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFFEDD5),
            onSecondaryContainer = Color(0xFF9A3412),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF451A03),
            surfaceVariant = Color(0xFFFFFBEB),
            onSurfaceVariant = Color(0xFF92400E),
            background = Color(0xFFFFF7ED),
            onBackground = Color(0xFF451A03)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFFFBBF24),
            onPrimary = Color(0xFF78350F),
            primaryContainer = Color(0xFF92400E),
            onPrimaryContainer = Color(0xFFFEF3C7),
            secondary = Color(0xFFFB923C),
            onSecondary = Color(0xFF7C2D12),
            secondaryContainer = Color(0xFF9A3412),
            onSecondaryContainer = Color(0xFFFFEDD5),
            surface = Color(0xFF291507),
            onSurface = Color(0xFFFFFBEB),
            surfaceVariant = Color(0xFF1B0B03),
            onSurfaceVariant = Color(0xFFFDE68A),
            background = Color(0xFF1B0B03),
            onBackground = Color(0xFFFFFBEB)
        )
    )

    // 5. EPIC: Cyber Neon
    val CYBER_NEON = AppSkin(
        id = "cyber_neon",
        nameRu = "Кибер Неон",
        descriptionRu = "Футуристичный неоновый пульс в стиле ночного Киберпанка.",
        rarity = SkinRarity.EPIC,
        priceCoins = 420,
        primaryColor = Color(0xFF00E5FF),
        accentColor = Color(0xFF7C4DFF),
        gradientColors = listOf(Color(0xFF00E5FF), Color(0xFF7C4DFF)),
        lightColors = lightColorScheme(
            primary = Color(0xFF0091EA),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE1F5FE),
            onPrimaryContainer = Color(0xFF01579B),
            secondary = Color(0xFF651FFF),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFEDE7F6),
            onSecondaryContainer = Color(0xFF311B92),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF001E3C),
            surfaceVariant = Color(0xFFF0F7FF),
            onSurfaceVariant = Color(0xFF0277BD),
            background = Color(0xFFE8F4FD),
            onBackground = Color(0xFF001E3C)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF00E5FF),
            onPrimary = Color(0xFF002244),
            primaryContainer = Color(0xFF004477),
            onPrimaryContainer = Color(0xFFB3E5FC),
            secondary = Color(0xFFB388FF),
            onSecondary = Color(0xFF1A0033),
            secondaryContainer = Color(0xFF4A148C),
            onSecondaryContainer = Color(0xFFEDE7F6),
            surface = Color(0xFF0A1128),
            onSurface = Color(0xFFE1F5FE),
            surfaceVariant = Color(0xFF000814),
            onSurfaceVariant = Color(0xFF80D8FF),
            background = Color(0xFF000814),
            onBackground = Color(0xFFE1F5FE)
        )
    )

    // 6. EPIC: Velvet Purple
    val VELVET_PURPLE = AppSkin(
        id = "velvet_purple",
        nameRu = "Бархатный Аметист",
        descriptionRu = "Глубокая королевская лаванда и драгоценный фиолетовый вельвет.",
        rarity = SkinRarity.EPIC,
        priceCoins = 500,
        primaryColor = Color(0xFF9333EA),
        accentColor = Color(0xFFC084FC),
        gradientColors = listOf(Color(0xFF9333EA), Color(0xFFC084FC)),
        lightColors = lightColorScheme(
            primary = Color(0xFF9333EA),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFF3E8FF),
            onPrimaryContainer = Color(0xFF581C87),
            secondary = Color(0xFFA855F7),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFAF5FF),
            onSecondaryContainer = Color(0xFF6B21A8),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF3B0764),
            surfaceVariant = Color(0xFFFAF5FF),
            onSurfaceVariant = Color(0xFF7E22CE),
            background = Color(0xFFF5F3FF),
            onBackground = Color(0xFF3B0764)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFFC084FC),
            onPrimary = Color(0xFF3B0764),
            primaryContainer = Color(0xFF6B21A8),
            onPrimaryContainer = Color(0xFFF3E8FF),
            secondary = Color(0xFFD8B4FE),
            onSecondary = Color(0xFF581C87),
            secondaryContainer = Color(0xFF4C1D95),
            onSecondaryContainer = Color(0xFFFAF5FF),
            surface = Color(0xFF1E0B33),
            onSurface = Color(0xFFFAF5FF),
            surfaceVariant = Color(0xFF130424),
            onSurfaceVariant = Color(0xFFE9D5FF),
            background = Color(0xFF130424),
            onBackground = Color(0xFFFAF5FF)
        )
    )

    // 7. MYTHIC: Sakura Blossom
    val SAKURA_BLOSSOM = AppSkin(
        id = "sakura_blossom",
        nameRu = "Сакура Блоссом",
        descriptionRu = "Нежные лепестки цветущей вишни, розовый кварц и мягкий шелк.",
        rarity = SkinRarity.MYTHIC,
        priceCoins = 850,
        primaryColor = Color(0xFFE11D48),
        accentColor = Color(0xFFFB7185),
        gradientColors = listOf(Color(0xFFE11D48), Color(0xFFFB7185), Color(0xFFFDA4AF)),
        lightColors = lightColorScheme(
            primary = Color(0xFFE11D48),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFE4E6),
            onPrimaryContainer = Color(0xFF881337),
            secondary = Color(0xFFBE185D),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFCE7F3),
            onSecondaryContainer = Color(0xFF831843),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF4C0519),
            surfaceVariant = Color(0xFFFFF1F2),
            onSurfaceVariant = Color(0xFF9F1239),
            background = Color(0xFFFFF1F2),
            onBackground = Color(0xFF4C0519)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFFFB7185),
            onPrimary = Color(0xFF4C0519),
            primaryContainer = Color(0xFF881337),
            onPrimaryContainer = Color(0xFFFFE4E6),
            secondary = Color(0xFFF472B6),
            onSecondary = Color(0xFF500724),
            secondaryContainer = Color(0xFF831843),
            onSecondaryContainer = Color(0xFFFCE7F3),
            surface = Color(0xFF280715),
            onSurface = Color(0xFFFFF1F2),
            surfaceVariant = Color(0xFF1A020C),
            onSurfaceVariant = Color(0xFFFECDD3),
            background = Color(0xFF1A020C),
            onBackground = Color(0xFFFFF1F2)
        )
    )

    // 8. MYTHIC: Solar Gold
    val SOLAR_GOLD = AppSkin(
        id = "solar_gold",
        nameRu = "Солнечное Золото",
        descriptionRu = "Имперское чистое золото, сияющий янтарь и премиальный блеск.",
        rarity = SkinRarity.MYTHIC,
        priceCoins = 1100,
        primaryColor = Color(0xFFD97706),
        accentColor = Color(0xFFF59E0B),
        gradientColors = listOf(Color(0xFFB45309), Color(0xFFF59E0B), Color(0xFFFEF08A)),
        lightColors = lightColorScheme(
            primary = Color(0xFFB45309),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFEF3C7),
            onPrimaryContainer = Color(0xFF78350F),
            secondary = Color(0xFFD97706),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFDE68A),
            onSecondaryContainer = Color(0xFF92400E),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF451A03),
            surfaceVariant = Color(0xFFFFFBEB),
            onSurfaceVariant = Color(0xFF92400E),
            background = Color(0xFFFEFCE8),
            onBackground = Color(0xFF451A03)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFFFBBF24),
            onPrimary = Color(0xFF451A03),
            primaryContainer = Color(0xFF78350F),
            onPrimaryContainer = Color(0xFFFEF3C7),
            secondary = Color(0xFFFCD34D),
            onSecondary = Color(0xFF78350F),
            secondaryContainer = Color(0xFF92400E),
            onSecondaryContainer = Color(0xFFFEF3C7),
            surface = Color(0xFF241505),
            onSurface = Color(0xFFFEFCE8),
            surfaceVariant = Color(0xFF170C01),
            onSurfaceVariant = Color(0xFFFDE68A),
            background = Color(0xFF170C01),
            onBackground = Color(0xFFFEFCE8)
        )
    )

    // 9. LEGENDARY: Aurora Borealis
    val AURORA_BOREALIS = AppSkin(
        id = "aurora_borealis",
        nameRu = "Северное Сияние",
        descriptionRu = "Магическое полярное сияние: изумрудный, неоновый циан и мистический фиолет.",
        rarity = SkinRarity.LEGENDARY,
        priceCoins = 1800,
        primaryColor = Color(0xFF10B981),
        accentColor = Color(0xFF8B5CF6),
        gradientColors = listOf(Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFF8B5CF6)),
        lightColors = lightColorScheme(
            primary = Color(0xFF059669),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFCCFBF1),
            onPrimaryContainer = Color(0xFF064E3B),
            secondary = Color(0xFF7C3AED),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFEDE9FE),
            onSecondaryContainer = Color(0xFF4C1D95),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF022C22),
            surfaceVariant = Color(0xFFF0FDF4),
            onSurfaceVariant = Color(0xFF047857),
            background = Color(0xFFF0FDFA),
            onBackground = Color(0xFF022C22)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF34D399),
            onPrimary = Color(0xFF022C22),
            primaryContainer = Color(0xFF065F46),
            onPrimaryContainer = Color(0xFFA7F3D0),
            secondary = Color(0xFFA78BFA),
            onSecondary = Color(0xFF2E1065),
            secondaryContainer = Color(0xFF5B21B6),
            onSecondaryContainer = Color(0xFFEDE9FE),
            surface = Color(0xFF062325),
            onSurface = Color(0xFFE6FFFA),
            surfaceVariant = Color(0xFF021315),
            onSurfaceVariant = Color(0xFF6EE7B7),
            background = Color(0xFF021315),
            onBackground = Color(0xFFE6FFFA)
        )
    )

    // 10. LEGENDARY: Cosmic Void
    val COSMIC_VOID = AppSkin(
        id = "cosmic_void",
        nameRu = "Космическая Бездна",
        descriptionRu = "Глубокая звёздная вселенная, галактический ультрамарин и неоновая пыль.",
        rarity = SkinRarity.LEGENDARY,
        priceCoins = 2500,
        primaryColor = Color(0xFF6366F1),
        accentColor = Color(0xFFEC4899),
        gradientColors = listOf(Color(0xFF312E81), Color(0xFF6366F1), Color(0xFFEC4899)),
        lightColors = lightColorScheme(
            primary = Color(0xFF4338CA),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE0E7FF),
            onPrimaryContainer = Color(0xFF1E1B4B),
            secondary = Color(0xFFDB2777),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFCE7F3),
            onSecondaryContainer = Color(0xFF831843),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF5F3FF),
            onSurfaceVariant = Color(0xFF4F46E5),
            background = Color(0xFFEEF2FF),
            onBackground = Color(0xFF0F172A)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF818CF8),
            onPrimary = Color(0xFF1E1B4B),
            primaryContainer = Color(0xFF3730A3),
            onPrimaryContainer = Color(0xFFE0E7FF),
            secondary = Color(0xFFF472B6),
            onSecondary = Color(0xFF500724),
            secondaryContainer = Color(0xFF831843),
            onSecondaryContainer = Color(0xFFFCE7F3),
            surface = Color(0xFF0B0F2A),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF050716),
            onSurfaceVariant = Color(0xFFA5B4FC),
            background = Color(0xFF050716),
            onBackground = Color(0xFFF8FAFC)
        )
    )

    val ALL_SKINS: List<AppSkin> = listOf(
        CLASSIC_INDIGO,
        MINIMAL_GRAPHITE,
        EMERALD_MINT,
        SUNSET_AMBER,
        CYBER_NEON,
        VELVET_PURPLE,
        SAKURA_BLOSSOM,
        SOLAR_GOLD,
        AURORA_BOREALIS,
        COSMIC_VOID
    )

    fun getSkinById(id: String): AppSkin =
        ALL_SKINS.find { it.id == id } ?: CLASSIC_INDIGO
}
