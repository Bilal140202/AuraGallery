package com.auragallery.app.ui.theme

import androidx.compose.ui.graphics.Color

// AuraGallery brand palette — desaturated cosmic tones, optimized for AMOLED.
// All shades are tuned for WCAG AA contrast against surface roles.

// Primary — aurora teal
val PrimaryLight = Color(0xFF006A6A)
val PrimaryDark = Color(0xFF4FE3E0)

// Secondary — deep amethyst
val SecondaryLight = Color(0xFF4B5E86)
val SecondaryDark = Color(0xFFB6C8FF)

// Tertiary — coral bloom
val TertiaryLight = Color(0xFF8B4513)
val TertiaryDark = Color(0xFFFFB77C)

// Errors / success
val ErrorLight = Color(0xFFBA1A1A)
val ErrorDark = Color(0xFFFFB4AB)
val SuccessLight = Color(0xFF2E7D32)
val SuccessDark = Color(0xFF81C784)

// Neutrals — true black background for AMOLED power saving
val SurfaceLight = Color(0xFFF9FBFC)
val SurfaceVariantLight = Color(0xFFDBE4E5)
val SurfaceDark = Color(0xFF000000)
val SurfaceVariantDark = Color(0xFF1A1F23)

val OutlineLight = Color(0xFF6F797A)
val OutlineDark = Color(0xFF899394)

// Accent shades used by similarity heatmaps and progress indicators.
val AccentSpectrum = listOf(
    Color(0xFF66D9EF),
    Color(0xFF8AB4F8),
    Color(0xFFE1BEE7),
    Color(0xFFFF8A80),
    Color(0xFFFFD180),
    Color(0xFFA5D6A7),
)
