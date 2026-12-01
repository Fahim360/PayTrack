package com.example.paytrack.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.paytrack.R

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF059669),           // Emerald 600 (PayTrack-Web primary)
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1FAE5),  // Emerald 100
    onPrimaryContainer = Color(0xFF064E3B),// Emerald 900
    secondary = Color(0xFF0F172A),         // Slate 900
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2E8F0),// Slate 200
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFF047857),          // Emerald 700
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFECFDF5), // Emerald 50
    onTertiaryContainer = Color(0xFF065F46),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF8FAFC),        // Slate 50
    onBackground = Color(0xFF0F172A),      // Slate 900
    surface = Color(0xFFFFFFFF),           // White cards
    onSurface = Color(0xFF0F172A),         // Slate 900
    surfaceVariant = Color(0xFFF1F5F9),    // Slate 100
    onSurfaceVariant = Color(0xFF64748B),  // Slate 500
    outlineVariant = Color(0xFFE2E8F0)     // Slate 200
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF34D399),           // Emerald 400 (PayTrack-Web dark primary)
    onPrimary = Color(0xFF022C22),         // Emerald 950
    primaryContainer = Color(0xFF064E3B),  // Emerald 900
    onPrimaryContainer = Color(0xFFD1FAE5),// Emerald 100
    secondary = Color(0xFFE2E8F0),         // Slate 200
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1E293B),// Slate 800
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFF10B981),          // Emerald 500
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFD1FAE5),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = Color(0xFF020617),        // Slate 950
    onBackground = Color(0xFFF8FAFC),      // Slate 50
    surface = Color(0xFF0F172A),           // Slate 900 cards
    onSurface = Color(0xFFF8FAFC),         // Slate 50
    surfaceVariant = Color(0xFF1E293B),    // Slate 800
    onSurfaceVariant = Color(0xFF94A3B8),  // Slate 400
    outlineVariant = Color(0xFF1E293B)     // Slate 800
)

val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun PayTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
