package com.noesis.app.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class CardVisualStyle {
    FLAT,
    LIQUID_GLASS,
    BRUSHED_METAL,
    SOFT_ELEVATED
}

enum class NoesisThemeMode(val id: String, val labelRu: String, val labelEn: String) {
    AUTO("auto", "Авто", "Auto"),
    SKY_LIGHT("sky_light", "Голубая", "Sky"),
    PURE_BLACK("pure_black", "Чёрная", "Black"),
    OBSIDIAN("obsidian", "Графит", "Graphite"),
    LIGHT("light", "Светлая", "Light"),
    LIQUID_GLASS("liquid_glass", "Liquid Glass", "Liquid Glass"),
    ONYX_METAL("onyx_metal", "Оникс", "Onyx"),
    LATTE_CREAM("latte_cream", "Латте", "Latte");

    companion object {
        fun fromId(id: String): NoesisThemeMode = when (id) {
            "auto" -> AUTO
            "sky_light", "sky" -> SKY_LIGHT
            "pure_black", "black" -> PURE_BLACK
            "obsidian", "midnight" -> OBSIDIAN
            "light" -> LIGHT
            "liquid_glass", "aurora_glass", "amethyst_glass" -> LIQUID_GLASS
            "onyx_metal", "emerald_glass" -> ONYX_METAL
            "latte_cream" -> LATTE_CREAM
            else -> entries.firstOrNull { it.id == id } ?: AUTO
        }

        fun resolveEffective(mode: NoesisThemeMode, isSystemDark: Boolean): NoesisThemeMode =
            if (mode == AUTO) {
                if (isSystemDark) PURE_BLACK else SKY_LIGHT
            } else {
                mode
            }
    }
}

data class GoalColorOption(
    val key: String,
    val labelRu: String,
    val color: Color
)

val NoesisGoalColorOptions: List<GoalColorOption> = listOf(
    GoalColorOption("blue", "Синий", Color(0xFF3B82F6)),
    GoalColorOption("indigo", "Индиго", Color(0xFF6366F1)),
    GoalColorOption("violet", "Фиолет", Color(0xFF8B5CF6)),
    GoalColorOption("berry", "Пурпур", Color(0xFFD946EF)),
    GoalColorOption("rose", "Алый", Color(0xFFF43F5E)),
    GoalColorOption("coral", "Терракот", Color(0xFFF97316)),
    GoalColorOption("amber", "Янтарь", Color(0xFFF59E0B)),
    GoalColorOption("gold", "Золото", Color(0xFFEAB308)),
    GoalColorOption("emerald", "Изумруд", Color(0xFF10B981)),
    GoalColorOption("teal", "Морской", Color(0xFF14B8A6)),
    GoalColorOption("cyan", "Небесный", Color(0xFF06B6D4)),
    GoalColorOption("slate", "Сталь", Color(0xFF64748B))
)

fun goalColorForKey(key: String): Color = when (key.lowercase()) {
    "indigo" -> Color(0xFF6366F1)
    "violet", "dusk" -> Color(0xFF8B5CF6)
    "berry" -> Color(0xFFD946EF)
    "rose" -> Color(0xFFF43F5E)
    "coral" -> Color(0xFFFB7185)
    "blossom" -> Color(0xFFF472B6)
    "peach" -> Color(0xFFFB923C)
    "amber" -> Color(0xFFF59E0B)
    "gold", "sand" -> Color(0xFFEAB308)
    "emerald", "mint" -> Color(0xFF10B981)
    "teal", "sage" -> Color(0xFF14B8A6)
    "cyan", "fog" -> Color(0xFF06B6D4)
    "storm" -> Color(0xFF60A5FA)
    "clay" -> Color(0xFFD6A87C)
    "slate", "chalk" -> Color(0xFF94A3B8)
    else -> Color(0xFF3B82F6)
}

fun goalColorIntForKey(key: String): Int = when (key.lowercase()) {
    "indigo" -> 0xFF6366F1.toInt()
    "violet", "dusk" -> 0xFF8B5CF6.toInt()
    "berry" -> 0xFFD946EF.toInt()
    "rose" -> 0xFFF43F5E.toInt()
    "coral" -> 0xFFFB7185.toInt()
    "blossom" -> 0xFFF472B6.toInt()
    "peach" -> 0xFFFB923C.toInt()
    "amber" -> 0xFFF59E0B.toInt()
    "gold", "sand" -> 0xFFEAB308.toInt()
    "emerald", "mint" -> 0xFF10B981.toInt()
    "teal", "sage" -> 0xFF14B8A6.toInt()
    "cyan", "fog" -> 0xFF06B6D4.toInt()
    "storm" -> 0xFF60A5FA.toInt()
    "clay" -> 0xFFD6A87C.toInt()
    "slate", "chalk" -> 0xFF94A3B8.toInt()
    else -> 0xFF3B82F6.toInt()
}

/**
 * 5 signature high-contrast NOESIS palettes:
 * - Графит (clean solid dark slate)
 * - Светлая (crisp classic porcelain white & deep ink)
 * - Liquid Glass (iOS 26 translucent specular glass capsules & floating dock)
 * - Оникс (true OLED black + Apple Wallet brushed titanium sheen)
 * - Латте (warm oat-almond cream + dark roast espresso pill controls)
 */
@Immutable
data class NoesisExtendedColors(
    val isDark: Boolean = true,
    val cardStyle: CardVisualStyle = CardVisualStyle.FLAT,
    val bgVoid: Color = Color(0xFF0B0E14),
    val surface1: Color = Color(0xFF131823),
    val surface2: Color = Color(0xFF1B2232),
    val surface3: Color = Color(0xFF252F44),
    val borderSubtle: Color = Color(0xFF232C3F),
    val borderStrong: Color = Color(0xFF384663),
    val cardGradientTop: Color = Color(0xFF171D2B),
    val cardGradientBottom: Color = Color(0xFF111620),
    val glassHighlightTop: Color = Color(0x38FFFFFF),
    val glassHighlightMid: Color = Color(0x12FFFFFF),
    val glassHighlightBottom: Color = Color(0x1EFFFFFF),
    val ambientGlowPrimary: Color = Color(0xFF2563EB),
    val ambientGlowSecondary: Color = Color(0xFF14B8A6),
    val textPrimary: Color = Color(0xFFF8FAFC),
    val textSecondary: Color = Color(0xFFBAC5D8),
    val textTertiary: Color = Color(0xFF7D8CA6),
    val onAccent: Color = Color(0xFFFFFFFF),

    val accentFocus: Color = Color(0xFFF59E0B),
    val accentFlameGold: Color = Color(0xFFFBBF24),
    val accentBarrier: Color = Color(0xFFEF4444),
    val accentChess: Color = Color(0xFF10B981),
    val accentStrategy: Color = Color(0xFF3B82F6),
    val accentEq: Color = Color(0xFF38BDF8),
    val accentMemory: Color = Color(0xFF6366F1),
    val accentCyber: Color = Color(0xFF14B8A6),
    val accentYandex: Color = Color(0xFFF59E0B),

    val success: Color = Color(0xFF10B981),
    val warning: Color = Color(0xFFF59E0B),
    val danger: Color = Color(0xFFEF4444),
    val info: Color = Color(0xFF3B82F6)
) {
    val isGlass: Boolean get() = cardStyle == CardVisualStyle.LIQUID_GLASS
}

fun paletteForTheme(mode: NoesisThemeMode, isSystemDark: Boolean = true): NoesisExtendedColors =
    when (NoesisThemeMode.resolveEffective(mode, isSystemDark)) {
    NoesisThemeMode.AUTO -> paletteForTheme(if (isSystemDark) NoesisThemeMode.PURE_BLACK else NoesisThemeMode.SKY_LIGHT, isSystemDark)

    NoesisThemeMode.SKY_LIGHT -> NoesisExtendedColors(
        isDark = false,
        cardStyle = CardVisualStyle.FLAT,
        bgVoid = Color(0xFFEDF6FD),
        surface1 = Color(0xFFFFFFFF),
        surface2 = Color(0xFFE0F0FC),
        surface3 = Color(0xFFCCE6FA),
        borderSubtle = Color(0xFFC5E1F6),
        borderStrong = Color(0xFF93C7EE),
        cardGradientTop = Color(0xFFFFFFFF),
        cardGradientBottom = Color(0xFFF5FAFF),
        glassHighlightTop = Color(0xFFFFFFFF),
        glassHighlightMid = Color(0xFFC5E1F6),
        glassHighlightBottom = Color(0xFFC5E1F6),
        ambientGlowPrimary = Color(0xFF0EA5E9),
        ambientGlowSecondary = Color(0xFF38BDF8),
        textPrimary = Color(0xFF0C1C2C),
        textSecondary = Color(0xFF35506B),
        textTertiary = Color(0xFF5D7A96),
        onAccent = Color(0xFFFFFFFF),
        accentFocus = Color(0xFFEA580C),
        accentFlameGold = Color(0xFFF59E0B),
        accentBarrier = Color(0xFFDC2626),
        accentChess = Color(0xFF059669),
        accentStrategy = Color(0xFF0284C7),
        accentEq = Color(0xFF0EA5E9),
        accentMemory = Color(0xFF6366F1),
        accentCyber = Color(0xFF0D9488),
        accentYandex = Color(0xFFD97706),
        success = Color(0xFF059669),
        warning = Color(0xFFD97706),
        danger = Color(0xFFDC2626),
        info = Color(0xFF0284C7)
    )

    NoesisThemeMode.PURE_BLACK -> NoesisExtendedColors(
        isDark = true,
        cardStyle = CardVisualStyle.FLAT,
        bgVoid = Color(0xFF000000),
        surface1 = Color(0xFF141418),
        surface2 = Color(0xFF202027),
        surface3 = Color(0xFF2C2C36),
        borderSubtle = Color(0xFF2F2F3B),
        borderStrong = Color(0xFF474758),
        cardGradientTop = Color(0xFF18181E),
        cardGradientBottom = Color(0xFF111115),
        glassHighlightTop = Color(0xFF424250),
        glassHighlightMid = Color(0xFF262630),
        glassHighlightBottom = Color(0xFF1A1A22),
        ambientGlowPrimary = Color(0xFF38BDF8),
        ambientGlowSecondary = Color(0xFF10B981),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFC4C8D4),
        textTertiary = Color(0xFF868B9C),
        onAccent = Color(0xFFFFFFFF),
        accentFocus = Color(0xFFF59E0B),
        accentFlameGold = Color(0xFFFBBF24),
        accentBarrier = Color(0xFFFF453A),
        accentChess = Color(0xFF10B981),
        accentStrategy = Color(0xFF38BDF8),
        accentEq = Color(0xFF60A5FA),
        accentMemory = Color(0xFF818CF8),
        accentCyber = Color(0xFF14B8A6),
        accentYandex = Color(0xFFF59E0B),
        success = Color(0xFF10B981),
        warning = Color(0xFFF59E0B),
        danger = Color(0xFFFF453A),
        info = Color(0xFF38BDF8)
    )

    NoesisThemeMode.OBSIDIAN -> NoesisExtendedColors(
        isDark = true,
        cardStyle = CardVisualStyle.FLAT,
        onAccent = Color(0xFFFFFFFF)
    )

    NoesisThemeMode.LIGHT -> NoesisExtendedColors(
        isDark = false,
        cardStyle = CardVisualStyle.FLAT,
        bgVoid = Color(0xFFF5F7FB),
        surface1 = Color(0xFFFFFFFF),
        surface2 = Color(0xFFEEF2F8),
        surface3 = Color(0xFFE1E7F2),
        borderSubtle = Color(0xFFE2E8F2),
        borderStrong = Color(0xFFCBD5E4),
        cardGradientTop = Color(0xFFFFFFFF),
        cardGradientBottom = Color(0xFFFAFBFD),
        glassHighlightTop = Color(0xFFFFFFFF),
        glassHighlightMid = Color(0xFFE2E8F2),
        glassHighlightBottom = Color(0xFFE2E8F2),
        ambientGlowPrimary = Color(0xFF2563EB),
        ambientGlowSecondary = Color(0xFF0D9488),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF3E4C63),
        textTertiary = Color(0xFF64748B),
        onAccent = Color(0xFFFFFFFF),
        accentFocus = Color(0xFFD97706),
        accentFlameGold = Color(0xFFF59E0B),
        accentBarrier = Color(0xFFDC2626),
        accentChess = Color(0xFF059669),
        accentStrategy = Color(0xFF2563EB),
        accentEq = Color(0xFF0284C7),
        accentMemory = Color(0xFF4F46E5),
        accentCyber = Color(0xFF0D9488),
        accentYandex = Color(0xFFD97706),
        success = Color(0xFF059669),
        warning = Color(0xFFD97706),
        danger = Color(0xFFDC2626),
        info = Color(0xFF2563EB)
    )

    NoesisThemeMode.LIQUID_GLASS -> NoesisExtendedColors(
        isDark = true,
        cardStyle = CardVisualStyle.LIQUID_GLASS,
        bgVoid = Color(0xFF0B0F19),
        surface1 = Color(0xD61C2232),
        surface2 = Color(0xE0262E42),
        surface3 = Color(0xEB323C54),
        borderSubtle = Color(0x3DFFFFFF),
        borderStrong = Color(0x6BFFFFFF),
        cardGradientTop = Color(0xDE2B3347),
        cardGradientBottom = Color(0xEB151925),
        glassHighlightTop = Color(0x82FFFFFF),
        glassHighlightMid = Color(0x1AFFFFFF),
        glassHighlightBottom = Color(0x3A60A5FA),
        ambientGlowPrimary = Color(0xFF2563EB),
        ambientGlowSecondary = Color(0xFF14B8A6),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFC8D2E4),
        textTertiary = Color(0xFF8C99B2),
        onAccent = Color(0xFFFFFFFF),
        accentFocus = Color(0xFFFF9F0A),
        accentFlameGold = Color(0xFFFFD60A),
        accentBarrier = Color(0xFFFF3B5C),
        accentChess = Color(0xFF10B981),
        accentStrategy = Color(0xFF3B82F6),
        accentEq = Color(0xFF38BDF8),
        accentMemory = Color(0xFF818CF8),
        accentCyber = Color(0xFF14B8A6),
        accentYandex = Color(0xFFFF9F0A),
        success = Color(0xFF10B981),
        warning = Color(0xFFFF9F0A),
        danger = Color(0xFFFF3B5C),
        info = Color(0xFF3B82F6)
    )

    NoesisThemeMode.ONYX_METAL -> NoesisExtendedColors(
        isDark = true,
        cardStyle = CardVisualStyle.BRUSHED_METAL,
        bgVoid = Color(0xFF000000),
        surface1 = Color(0xFF121217),
        surface2 = Color(0xFF1C1C24),
        surface3 = Color(0xFF272732),
        borderSubtle = Color(0xFF24242E),
        borderStrong = Color(0xFF3F3F4F),
        cardGradientTop = Color(0xFF202029),
        cardGradientBottom = Color(0xFF0C0C10),
        glassHighlightTop = Color(0xFF4B4B5A),
        glassHighlightMid = Color(0xFF22222A),
        glassHighlightBottom = Color(0xFF15151B),
        ambientGlowPrimary = Color(0xFF3B82F6),
        ambientGlowSecondary = Color(0xFF10B981),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFB0B0BC),
        textTertiary = Color(0xFF737382),
        onAccent = Color(0xFFFFFFFF),
        accentFocus = Color(0xFFF59E0B),
        accentFlameGold = Color(0xFFFBBF24),
        accentBarrier = Color(0xFFFF453A),
        accentChess = Color(0xFF10B981),
        accentStrategy = Color(0xFF3B82F6),
        accentEq = Color(0xFF38BDF8),
        accentMemory = Color(0xFF8B5CF6),
        accentCyber = Color(0xFF14B8A6),
        accentYandex = Color(0xFFF59E0B),
        success = Color(0xFF10B981),
        warning = Color(0xFFF59E0B),
        danger = Color(0xFFFF453A),
        info = Color(0xFF3B82F6)
    )

    NoesisThemeMode.LATTE_CREAM -> NoesisExtendedColors(
        isDark = false,
        cardStyle = CardVisualStyle.SOFT_ELEVATED,
        bgVoid = Color(0xFFF5EFE7),
        surface1 = Color(0xFFFFFFFF),
        surface2 = Color(0xFFEDE5D9),
        surface3 = Color(0xFFE2D6C5),
        borderSubtle = Color(0xFFE5DBD0),
        borderStrong = Color(0xFFC9B9A4),
        cardGradientTop = Color(0xFFFFFFFF),
        cardGradientBottom = Color(0xFFFCF9F4),
        glassHighlightTop = Color(0xFFFFFFFF),
        glassHighlightMid = Color(0xFFE5DBD0),
        glassHighlightBottom = Color(0xFFDBD0C0),
        ambientGlowPrimary = Color(0xFF9A6B49),
        ambientGlowSecondary = Color(0xFFD6B99B),
        textPrimary = Color(0xFF221812),
        textSecondary = Color(0xFF5F4E42),
        textTertiary = Color(0xFF918073),
        onAccent = Color(0xFFFAF6F0),
        accentFocus = Color(0xFFB45309),
        accentFlameGold = Color(0xFFD97706),
        accentBarrier = Color(0xFFB91C1C),
        accentChess = Color(0xFF0F766E),
        accentStrategy = Color(0xFF33261E),
        accentEq = Color(0xFF7C563C),
        accentMemory = Color(0xFF5A4336),
        accentCyber = Color(0xFF0F766E),
        accentYandex = Color(0xFFB45309),
        success = Color(0xFF15803D),
        warning = Color(0xFFB45309),
        danger = Color(0xFFB91C1C),
        info = Color(0xFF33261E)
    )
}

enum class CognitiveSkill(
    val id: String,
    val titleRu: String,
    val shortTitleRu: String,
    val subtitleRu: String,
    val accentColor: Color
) {
    STRATEGY("strategy", "Стратегия", "Стратегия", "Просчёт наперёд", Color(0xFF3B82F6)),
    CYBER("cyber", "Логика", "Логика", "Сложные задачи", Color(0xFF06B6D4)),
    EQ("eq", "Лица", "Лица", "Чтение эмоций", Color(0xFF38BDF8)),
    CHESS("chess", "Шахматы", "Шахматы", "Уроки и практика", Color(0xFF10B981)),
    MEMORY("memory", "Память", "Память", "Интервалы", Color(0xFF6366F1)),
    DISCIPLINE("discipline", "Дисциплина", "Фокус", "Самоконтроль", Color(0xFFF59E0B));

    companion object {
        fun fromId(id: String): CognitiveSkill = entries.firstOrNull { it.id == id } ?: STRATEGY
    }
}
