package com.mecburiders.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Warm Editorial (Sıcak Minimal) Renk Token'ları
val CanvasBone = Color(0xFFF6F4F0)        // Ana Uygulama Arka Planı
val SurfaceOffWhite = Color(0xFFFDFCFB)   // Standart Kart Yüzeyi
val HighlightSand = Color(0xFFEBE6DD)     // Vurgulu / Öne Çıkan Kart Yüzeyi
val BorderWarm = Color(0xFFE2DDD5)        // 1dp Kart Kenarlığı (gölge yok)
val TextEspresso = Color(0xFF1C1917)      // Ana Başlık ve Rakamlar
val TextStone = Color(0xFF78716C)         // İkincil Metin ve Etiketler
val AccentAmber = Color(0xFFD97706)       // Tek Vurgu Rengi (Kehribar)
val AccentForest = Color(0xFF15803D)      // İkincil Doğal Vurgu (Orman Yeşili)
val ForestSoftBg = Color(0xFFE6F4EA)      // Olumlu rozet arka planı
val DangerCrimson = Color(0xFFB91C1C)     // Editoryal uyarı/ceza rengi
val DangerSoftBg = Color(0xFFFCECEC)      // Yumuşak uyarı yüzeyi

val BentoCardShape = RoundedCornerShape(24.dp)
val BentoBorder = BorderStroke(1.dp, BorderWarm)

val EditorialSerif = FontFamily.Serif
val EditorialSans = FontFamily.SansSerif

private val WarmEditorialColorScheme = lightColorScheme(
    primary = AccentAmber,
    onPrimary = Color.White,
    secondary = AccentForest,
    onSecondary = Color.White,
    background = CanvasBone,
    onBackground = TextEspresso,
    surface = SurfaceOffWhite,
    onSurface = TextEspresso,
    surfaceVariant = HighlightSand,
    onSurfaceVariant = TextStone,
    error = DangerCrimson,
    onError = Color.White,
    errorContainer = DangerSoftBg,
    onErrorContainer = DangerCrimson,
    outline = BorderWarm
)

private val WarmEditorialTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = EditorialSerif,
        fontSize = 34.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.5).sp,
        color = TextEspresso
    ),
    headlineLarge = TextStyle(
        fontFamily = EditorialSerif,
        fontSize = 28.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.3).sp,
        color = TextEspresso
    ),
    headlineMedium = TextStyle(
        fontFamily = EditorialSerif,
        fontSize = 22.sp,
        fontWeight = FontWeight.Medium,
        color = TextEspresso
    ),
    titleLarge = TextStyle(
        fontFamily = EditorialSans,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextEspresso
    ),
    titleMedium = TextStyle(
        fontFamily = EditorialSans,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextEspresso
    ),
    bodyLarge = TextStyle(
        fontFamily = EditorialSans,
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
        color = TextEspresso
    ),
    bodyMedium = TextStyle(
        fontFamily = EditorialSans,
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        color = TextStone
    ),
    labelLarge = TextStyle(
        fontFamily = EditorialSans,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontFamily = EditorialSans,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp,
        color = TextStone
    )
)

@Composable
fun MecburiDersTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WarmEditorialColorScheme,
        typography = WarmEditorialTypography,
        content = content
    )
}

@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val containerColor = if (highlighted) HighlightSand else SurfaceOffWhite
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = BentoCardShape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BentoBorder,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            content()
        }
    } else {
        Card(
            modifier = modifier,
            shape = BentoCardShape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BentoBorder,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            content()
        }
    }
}
