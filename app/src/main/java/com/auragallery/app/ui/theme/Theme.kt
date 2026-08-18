package com.auragallery.app.ui.theme

import android.app.Activity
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = SurfaceLight,
    primaryContainer = SurfaceVariantLight,
    onPrimaryContainer = PrimaryLight,
    secondary = SecondaryLight,
    onSecondary = SurfaceLight,
    secondaryContainer = SurfaceVariantLight,
    onSecondaryContainer = SecondaryLight,
    tertiary = TertiaryLight,
    onTertiary = SurfaceLight,
    tertiaryContainer = SurfaceVariantLight,
    onTertiaryContainer = TertiaryLight,
    error = ErrorLight,
    onError = SurfaceLight,
    errorContainer = SurfaceVariantLight,
    onErrorContainer = ErrorLight,
    background = SurfaceLight,
    onBackground = Color(0xFF101418),
    surface = SurfaceLight,
    onSurface = Color(0xFF101418),
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OutlineLight,
    outline = OutlineLight,
    outlineVariant = OutlineLight.copy(alpha = 0.4f),
    scrim = Color(0xFF000000),
)

private val DarkColors = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF003E40),
    onPrimaryContainer = PrimaryDark,
    secondary = SecondaryDark,
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF1F2937),
    onSecondaryContainer = SecondaryDark,
    tertiary = TertiaryDark,
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF2E1A0F),
    onTertiaryContainer = TertiaryDark,
    error = ErrorDark,
    onError = Color(0xFF000000),
    errorContainer = Color(0xFF4C0F0F),
    onErrorContainer = ErrorDark,
    background = SurfaceDark,
    onBackground = Color(0xFFE2E6E8),
    surface = SurfaceDark,
    onSurface = Color(0xFFE2E6E8),
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OutlineDark,
    outline = OutlineDark,
    outlineVariant = OutlineDark.copy(alpha = 0.4f),
    scrim = Color(0xFF000000),
)

@Composable
fun AuraGalleryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AuraTypography,
        content = content
    )
}
