package com.zilboard.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.zilboard.data.repository.AppAccentTheme

@Composable
fun ZilBoardTheme(
    darkTheme: Boolean = true,
    accentTheme: AppAccentTheme = AppAccentTheme.CLASSIC_BLUE,
    content: @Composable () -> Unit
) {
    val accentPrimary = Color(accentTheme.colorHex)

    val accentBright = when (accentTheme) {
        AppAccentTheme.CLASSIC_BLUE -> Color(0xFF60A5FA)
        AppAccentTheme.EMERALD_GREEN -> Color(0xFF34D399)
        AppAccentTheme.MODERN_INDIGO -> Color(0xFF818CF8)
        AppAccentTheme.WARM_GOLD -> Color(0xFFFBBF24)
    }

    val containerDark = when (accentTheme) {
        AppAccentTheme.CLASSIC_BLUE -> Color(0xFF172554)
        AppAccentTheme.EMERALD_GREEN -> Color(0xFF064E3B)
        AppAccentTheme.MODERN_INDIGO -> Color(0xFF1E1B4B)
        AppAccentTheme.WARM_GOLD -> Color(0xFF451A03)
    }

    val containerLight = when (accentTheme) {
        AppAccentTheme.CLASSIC_BLUE -> Color(0xFFDBEAFE)
        AppAccentTheme.EMERALD_GREEN -> Color(0xFFD1FAE5)
        AppAccentTheme.MODERN_INDIGO -> Color(0xFFE0E7FF)
        AppAccentTheme.WARM_GOLD -> Color(0xFFFEF3C7)
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentBright,
            onPrimary = Color(0xFF050505),
            primaryContainer = containerDark,
            onPrimaryContainer = Color.White,
            secondary = accentBright,
            onSecondary = Color(0xFF050505),
            secondaryContainer = containerDark,
            onSecondaryContainer = accentBright,
            background = AmoledBlack,
            onBackground = TextPrimaryDark,
            surface = AmoledSurface,
            onSurface = TextPrimaryDark,
            surfaceVariant = AmoledSurfaceVariant,
            onSurfaceVariant = TextSecondaryDark,
            outline = AmoledBorder,
            error = DangerRed
        )
    } else {
        lightColorScheme(
            primary = accentPrimary,
            onPrimary = Color.White,
            primaryContainer = containerLight,
            onPrimaryContainer = accentPrimary,
            secondary = accentPrimary,
            onSecondary = Color.White,
            secondaryContainer = containerLight,
            onSecondaryContainer = accentPrimary,
            background = LightBackground,
            onBackground = TextPrimaryLight,
            surface = LightSurface,
            onSurface = TextPrimaryLight,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = TextSecondaryLight,
            outline = LightBorder,
            error = DangerRed
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.surface.toArgb()
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}