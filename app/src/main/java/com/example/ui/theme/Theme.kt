package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.model.AccentColorOption
import com.example.model.ThemeMode

private fun buildLightScheme(accent: AccentColorOption): ColorScheme {
    val (primary, container) = when (accent) {
        AccentColorOption.OCEAN_TEAL -> TealPrimaryLight to TealPrimaryContainerLight
        AccentColorOption.AMBER_SUN -> AmberPrimaryLight to AmberPrimaryContainerLight
        AccentColorOption.AURORA_VIOLET -> VioletPrimaryLight to VioletPrimaryContainerLight
        AccentColorOption.CORAL_SUNSET -> CoralPrimaryLight to CoralPrimaryContainerLight
        else -> SkyPrimaryLight to SkyPrimaryContainerLight
    }
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = container,
        onPrimaryContainer = Color(0xFF0A1B2E),
        secondary = SkySecondaryLight,
        tertiary = SkyTertiaryLight,
        background = LightBackground,
        surface = LightSurface,
        surfaceVariant = LightSurfaceVariant,
        surfaceContainerLow = Color(0xFFF1F5FB),
        surfaceContainer = Color(0xFFEAF0F8),
        surfaceContainerHigh = Color(0xFFE2E9F4),
    )
}

private fun buildDarkScheme(accent: AccentColorOption): ColorScheme {
    val (primary, container) = when (accent) {
        AccentColorOption.OCEAN_TEAL -> TealPrimaryDark to TealPrimaryContainerDark
        AccentColorOption.AMBER_SUN -> AmberPrimaryDark to AmberPrimaryContainerDark
        AccentColorOption.AURORA_VIOLET -> VioletPrimaryDark to VioletPrimaryContainerDark
        AccentColorOption.CORAL_SUNSET -> CoralPrimaryDark to CoralPrimaryContainerDark
        else -> SkyPrimaryDark to SkyPrimaryContainerDark
    }
    return darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF061E36),
        primaryContainer = container,
        onPrimaryContainer = Color(0xFFE6F0FF),
        secondary = SkySecondaryDark,
        tertiary = SkyTertiaryDark,
        background = DarkBackground,
        surface = DarkSurface,
        surfaceVariant = DarkSurfaceVariant,
        surfaceContainerLow = Color(0xFF141E32),
        surfaceContainer = Color(0xFF18243B),
        surfaceContainerHigh = Color(0xFF202E4A),
    )
}

fun AccentColorOption.swatchColor(): Color = when (this) {
    AccentColorOption.SYSTEM -> Color(0xFF4A90E2)
    AccentColorOption.SKY_BLUE -> Color(0xFF0061A4)
    AccentColorOption.OCEAN_TEAL -> Color(0xFF00897B)
    AccentColorOption.AMBER_SUN -> Color(0xFFEB8C00)
    AccentColorOption.AURORA_VIOLET -> Color(0xFF7B57C9)
    AccentColorOption.CORAL_SUNSET -> Color(0xFFD84339)
}

@Composable
fun MdMeteoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColor: AccentColorOption = AccentColorOption.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        accentColor == AccentColorOption.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> buildDarkScheme(accentColor)
        else -> buildLightScheme(accentColor)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
