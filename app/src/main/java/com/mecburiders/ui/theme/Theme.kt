package com.mecburiders.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val PureBlack = Color(0xFF0D0F14)
val CardDark = Color(0xFF171B24)
val CardElevated = Color(0xFF212735)
val AccentAmber = Color(0xFFFFB300)
val DangerRed = Color(0xFFFF4D4F)
val DangerSurface = Color(0xFF3A181B)
val SuccessGreen = Color(0xFF2ECC71)
val TextPrimary = Color(0xFFF4F6FA)
val TextSecondary = Color(0xFF9AA4B2)

private val MecburiDarkColorScheme = darkColorScheme(
    primary = AccentAmber,
    onPrimary = Color(0xFF1A1200),
    secondary = Color(0xFF4F8CFF),
    onSecondary = Color.White,
    background = PureBlack,
    onBackground = TextPrimary,
    surface = CardDark,
    onSurface = TextPrimary,
    surfaceVariant = CardElevated,
    onSurfaceVariant = TextSecondary,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerSurface,
    onErrorContainer = Color(0xFFFFB4B5),
    outline = Color(0xFF2F374A)
)

private val MecburiTypography = Typography(
    headlineLarge = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold)
)

@Composable
fun MecburiDersTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MecburiDarkColorScheme,
        typography = MecburiTypography,
        content = content
    )
}
