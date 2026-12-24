package com.mindsparq.keyboard.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.data.ThemePresetId

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4FD1C5),
    onPrimary = Color(0xFF002523),
    primaryContainer = Color(0xFF0D4C4A),
    onPrimaryContainer = Color(0xFFBDF5EE),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF002910),
    secondaryContainer = Color(0xFF14532D),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF00204A),
    tertiaryContainer = Color(0xFF1E3A5F),
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceCardDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = Color(0xFF192B38),
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = BrandTealPrimary,
    onPrimary = Color.White,
    primaryContainer = BrandTealContainer,
    onPrimaryContainer = BrandOnTealContainer,
    secondary = BrandEmeraldSecondary,
    onSecondary = Color.White,
    secondaryContainer = BrandEmeraldContainer,
    onSecondaryContainer = Color(0xFF052E16),
    tertiary = BrandAzureTertiary,
    onTertiary = Color.White,
    tertiaryContainer = BrandAzureContainer,
    onTertiaryContainer = Color(0xFF0B254B),
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceCardLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = Color(0xFFEDF3F5),
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight
)

data class KeyboardPalette(
    val boardBackground: Color,
    val keyBackground: Color,
    val specialKeyBackground: Color,
    val keyText: Color,
    val keySubText: Color,
    val accent: Color,
    val onAccent: Color,
    val toolbarBackground: Color,
    val keyShadow: Color
)

fun resolveIsDarkTheme(config: KeyboardConfigState, systemDark: Boolean): Boolean {
    return when (config.dayNightMode) {
        com.mindsparq.keyboard.core.data.DayNightMode.DAY -> false
        com.mindsparq.keyboard.core.data.DayNightMode.NIGHT -> true
        com.mindsparq.keyboard.core.data.DayNightMode.SYSTEM -> systemDark
    }
}

fun resolveKeyboardPalette(config: KeyboardConfigState, systemDark: Boolean): KeyboardPalette {
    val effectiveDark = resolveIsDarkTheme(config, systemDark)
    val preset = when {
        config.themePreset == ThemePresetId.CUSTOM -> ThemePresetId.CUSTOM
        config.dayNightMode == com.mindsparq.keyboard.core.data.DayNightMode.NIGHT && !config.themePreset.isDark ->
            ThemePresetId.PROFESSIONAL_DARK
        config.dayNightMode == com.mindsparq.keyboard.core.data.DayNightMode.DAY && config.themePreset.isDark && config.themePreset != ThemePresetId.HIGH_CONTRAST ->
            ThemePresetId.PROFESSIONAL_TEAL
        config.dayNightAutoSwitch && effectiveDark && !config.themePreset.isDark ->
            ThemePresetId.PROFESSIONAL_DARK
        config.dayNightAutoSwitch && !effectiveDark && config.themePreset.isDark && config.themePreset != ThemePresetId.HIGH_CONTRAST ->
            ThemePresetId.PROFESSIONAL_TEAL
        else -> config.themePreset
    }

    val nightAccentOverride = if (preset == ThemePresetId.PROFESSIONAL_DARK) {
        when (config.themePreset) {
            ThemePresetId.OCEAN_BLUE, ThemePresetId.PURE_WHITE -> Color(0xFF60A5FA)
            ThemePresetId.FOREST_GREEN -> Color(0xFF4ADE80)
            ThemePresetId.MINIMAL_GREY -> Color(0xFF94A3B8)
            else -> Color(0xFF2DD4BF)
        }
    } else null

    val base = when (preset) {
        ThemePresetId.PROFESSIONAL_TEAL -> KeyboardPalette(
            boardBackground = Color(0xFFE9EFF2),
            keyBackground = Color(0xFFFFFFFF),
            specialKeyBackground = Color(0xFFD2DFE5),
            keyText = Color(0xFF111C21),
            keySubText = Color(0xFF546870),
            accent = Color(0xFF0A7E78),
            onAccent = Color.White,
            toolbarBackground = Color(0xFFE1EAEE),
            keyShadow = Color(0x2E0A1920)
        )
        ThemePresetId.PURE_WHITE -> KeyboardPalette(
            boardBackground = Color(0xFFF0F2F5),
            keyBackground = Color(0xFFFFFFFF),
            specialKeyBackground = Color(0xFFDCE1E9),
            keyText = Color(0xFF16191D),
            keySubText = Color(0xFF5E6673),
            accent = Color(0xFF1A73E8),
            onAccent = Color.White,
            toolbarBackground = Color(0xFFE8ECF1),
            keyShadow = Color(0x28000000)
        )
        ThemePresetId.PROFESSIONAL_DARK -> KeyboardPalette(
            boardBackground = Color(0xFF11161C),
            keyBackground = Color(0xFF242D38),
            specialKeyBackground = Color(0xFF1A222B),
            keyText = Color(0xFFF1F5F9),
            keySubText = Color(0xFF8C9BAE),
            accent = nightAccentOverride ?: Color(0xFF2DD4BF),
            onAccent = Color(0xFF05201E),
            toolbarBackground = Color(0xFF161C24),
            keyShadow = Color(0x55000000)
        )
        ThemePresetId.AMOLED_BLACK -> KeyboardPalette(
            boardBackground = Color(0xFF000000),
            keyBackground = Color(0xFF1B1E24),
            specialKeyBackground = Color(0xFF111317),
            keyText = Color(0xFFF8FAFC),
            keySubText = Color(0xFF8E97A4),
            accent = Color(0xFF34D399),
            onAccent = Color.Black,
            toolbarBackground = Color(0xFF08090B),
            keyShadow = Color(0x00000000)
        )
        ThemePresetId.OCEAN_BLUE -> KeyboardPalette(
            boardBackground = Color(0xFFE8F1FB),
            keyBackground = Color(0xFFFFFFFF),
            specialKeyBackground = Color(0xFFCFE2F7),
            keyText = Color(0xFF0D2542),
            keySubText = Color(0xFF47698F),
            accent = Color(0xFF1D6FE8),
            onAccent = Color.White,
            toolbarBackground = Color(0xFFDCEAFB),
            keyShadow = Color(0x240D2542)
        )
        ThemePresetId.FOREST_GREEN -> KeyboardPalette(
            boardBackground = Color(0xFFE8F4EC),
            keyBackground = Color(0xFFFFFFFF),
            specialKeyBackground = Color(0xFFCDE7D5),
            keyText = Color(0xFF0C2B18),
            keySubText = Color(0xFF456D53),
            accent = Color(0xFF15803D),
            onAccent = Color.White,
            toolbarBackground = Color(0xFFDCF0E2),
            keyShadow = Color(0x240C2B18)
        )
        ThemePresetId.MINIMAL_GREY -> KeyboardPalette(
            boardBackground = Color(0xFFECEEF1),
            keyBackground = Color(0xFFFAFAFC),
            specialKeyBackground = Color(0xFFD9DDE3),
            keyText = Color(0xFF1F2329),
            keySubText = Color(0xFF666D77),
            accent = Color(0xFF334155),
            onAccent = Color.White,
            toolbarBackground = Color(0xFFE3E6EB),
            keyShadow = Color(0x22000000)
        )
        ThemePresetId.HIGH_CONTRAST -> KeyboardPalette(
            boardBackground = Color(0xFF000000),
            keyBackground = Color(0xFF101010),
            specialKeyBackground = Color(0xFF222222),
            keyText = Color(0xFFFFFF00),
            keySubText = Color(0xFFFFFFFF),
            accent = Color(0xFF00E5FF),
            onAccent = Color.Black,
            toolbarBackground = Color(0xFF000000),
            keyShadow = Color(0x00000000)
        )
        ThemePresetId.CUSTOM -> KeyboardPalette(
            boardBackground = Color(config.customBgColor),
            keyBackground = Color(config.customKeyBgColor),
            specialKeyBackground = Color(config.customKeyBgColor).copy(alpha = 0.85f),
            keyText = Color(config.customKeyTextColor),
            keySubText = Color(config.customKeyTextColor).copy(alpha = 0.65f),
            accent = Color(config.customAccentColor),
            onAccent = Color.White,
            toolbarBackground = Color(config.customBgColor),
            keyShadow = Color(0x22000000)
        )
    }

    val hasBackdrop = config.backgroundPreset != com.mindsparq.keyboard.core.data.BackgroundPresetId.NONE
    val effectiveBase = if (hasBackdrop && config.backgroundPreset.isDarkOverlayRecommended) {
        base.copy(
            keyBackground = Color(0xCC1B2735),
            specialKeyBackground = Color(0xCC111A24),
            keyText = Color(0xFFF8FAFC),
            keySubText = Color(0xFFCBD5E1),
            toolbarBackground = Color(0xCC0F172A),
            boardBackground = Color(0x660B1120)
        )
    } else if (hasBackdrop) {
        base.copy(
            keyBackground = base.keyBackground.copy(alpha = 0.86f),
            specialKeyBackground = base.specialKeyBackground.copy(alpha = 0.86f),
            toolbarBackground = base.toolbarBackground.copy(alpha = 0.78f),
            boardBackground = base.boardBackground.copy(alpha = 0.35f)
        )
    } else {
        base
    }

    val applied = if (config.highContrastKeys && preset != ThemePresetId.HIGH_CONTRAST) {
        effectiveBase.copy(keyText = if (preset.isDark || (hasBackdrop && config.backgroundPreset.isDarkOverlayRecommended)) Color.White else Color.Black)
    } else {
        effectiveBase
    }

    val alpha = config.keyboardTransparency.coerceIn(0.45f, 1.0f)
    return applied.copy(
        boardBackground = if (hasBackdrop) applied.boardBackground else applied.boardBackground.copy(alpha = alpha),
        toolbarBackground = if (hasBackdrop) applied.toolbarBackground else applied.toolbarBackground.copy(alpha = alpha),
        keyBackground = applied.keyBackground.copy(alpha = (applied.keyBackground.alpha * alpha).coerceIn(0.45f, 1f)),
        specialKeyBackground = applied.specialKeyBackground.copy(alpha = (applied.specialKeyBackground.alpha * alpha).coerceIn(0.45f, 1f))
    )
}

@Composable
fun MindSparQTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
