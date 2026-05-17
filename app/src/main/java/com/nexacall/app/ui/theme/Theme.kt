package com.nexacall.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.core.view.WindowInsetsControllerCompat

// ─── LIGHT COLOR SCHEME ─────────────────────────────────────────
private val LightColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = BrandPrimaryOn,
    primaryContainer = BrandPrimarySurface,
    onPrimaryContainer = BrandPrimaryDark,
    secondary = CallActive,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = CallRinging,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF4C1D95),
    error = CallEnded,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = CallFailed,
    background = LightSurface00,
    onBackground = LightTextPrimary,
    surface = LightSurface01,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurface03,
    onSurfaceVariant = LightTextSecondary,
    outline = BorderMedium,
    outlineVariant = BorderSubtle,
    scrim = LightScrim,
    inverseSurface = DarkSurface01,
    inverseOnSurface = DarkTextPrimary,
    inversePrimary = Color(0xFF93C5FD)
)

// ─── DARK COLOR SCHEME ──────────────────────────────────────────
private val DarkColorScheme = darkColorScheme(
    primary = BrandPrimary,
    onPrimary = BrandPrimaryOn,
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFBFDBFE),
    secondary = CallActive,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = CallRinging,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF4C1D95),
    onTertiaryContainer = Color(0xFFDDD6FE),
    error = Color(0xFFF87171),
    onError = Color.White,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA),
    background = DarkSurface00,
    onBackground = DarkTextPrimary,
    surface = DarkSurface01,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurface03,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0x14FFFFFF),
    outlineVariant = Color(0x0AFFFFFF),
    scrim = DarkScrim,
    inverseSurface = LightSurface01,
    inverseOnSurface = LightTextPrimary,
    inversePrimary = BrandPrimaryDark
)

// ─── THEME COMPOSABLE ───────────────────────────────────────────
@Composable
fun NexaCallTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    // Update system bar colors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val controller = WindowInsetsControllerCompat(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NexaCallTypography,
        shapes = NexaCallShapes,
        content = content
    )
}