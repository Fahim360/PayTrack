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
    primary = Color(0xFF0F4C5C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EEF4),
    onPrimaryContainer = Color(0xFF06252E),
    secondary = Color(0xFFE36414),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE5D4),
    onSecondaryContainer = Color(0xFF4A1D00),
    tertiary = Color(0xFF1E6F5C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD3F3EA),
    onTertiaryContainer = Color(0xFF072B22),
    error = Color(0xFFB42318),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE4E2),
    onErrorContainer = Color(0xFF55160C),
    background = Color(0xFFF6F8FA),
    onBackground = Color(0xFF101828),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF101828),
    surfaceVariant = Color(0xFFEAECF0),
    onSurfaceVariant = Color(0xFF475467)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5AC8E0),
    onPrimary = Color(0xFF052933),
    primaryContainer = Color(0xFF0E4554),
    onPrimaryContainer = Color(0xFFD6EEF4),
    secondary = Color(0xFFF4A261),
    onSecondary = Color(0xFF3E1900),
    secondaryContainer = Color(0xFF6B2D00),
    onSecondaryContainer = Color(0xFFFFE5D4),
    tertiary = Color(0xFF52B788),
    onTertiary = Color(0xFF042F1E),
    tertiaryContainer = Color(0xFF15533E),
    onTertiaryContainer = Color(0xFFD3F3EA),
    error = Color(0xFFF97066),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7A271A),
    onErrorContainer = Color(0xFFFEE4E2),
    background = Color(0xFF0B131A),
    onBackground = Color(0xFFF2F4F7),
    surface = Color(0xFF131F2A),
    onSurface = Color(0xFFF2F4F7),
    surfaceVariant = Color(0xFF1D2D3C),
    onSurfaceVariant = Color(0xFF98A2B3)
)

val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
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
        fontSize = 16.sp,
        lineHeight = 22.sp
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
        fontSize = 12.sp,
        lineHeight = 16.sp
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
