package com.noesis.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.noesis.app.core.i18n.LocalAppStrings
import com.noesis.app.core.i18n.StringsEn
import com.noesis.app.core.i18n.StringsRu

val LocalNoesisColors = staticCompositionLocalOf { NoesisExtendedColors() }
val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalHapticsEnabled = staticCompositionLocalOf { true }

val NoesisShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun NoesisTheme(
    themeMode: NoesisThemeMode = NoesisThemeMode.OBSIDIAN,
    fontMode: NoesisFontMode = NoesisFontMode.MODERN,
    language: String = "en",
    reducedMotion: Boolean = false,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val palette = paletteForTheme(themeMode, systemDark)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.textPrimary,
            onPrimary = palette.bgVoid,
            primaryContainer = palette.surface2,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.accentStrategy,
            onSecondary = palette.bgVoid,
            background = palette.bgVoid,
            onBackground = palette.textPrimary,
            surface = palette.surface1,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            outlineVariant = palette.borderStrong,
            error = palette.danger,
            onError = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = palette.textPrimary,
            onPrimary = palette.surface1,
            primaryContainer = palette.surface2,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.accentStrategy,
            onSecondary = palette.surface1,
            background = palette.bgVoid,
            onBackground = palette.textPrimary,
            surface = palette.surface1,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            outlineVariant = palette.borderStrong,
            error = palette.danger,
            onError = palette.surface1
        )
    }

    val strings = if (language == "en") StringsEn else StringsRu

    CompositionLocalProvider(
        LocalNoesisColors provides palette,
        LocalNoesisFontMode provides fontMode,
        LocalAppStrings provides strings,
        LocalReducedMotion provides reducedMotion,
        LocalHapticsEnabled provides hapticsEnabled
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyForMode(fontMode),
            shapes = NoesisShapes,
            content = content
        )
    }
}

object NoesisThemeTokens {
    val colors: NoesisExtendedColors
        @Composable get() = LocalNoesisColors.current
}
