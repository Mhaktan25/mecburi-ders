package com.mecburiders.ui.theme

import android.graphics.Paint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Soft Claymorphism (Kabarık 3D & Dokunsal) Renk Token'ları
val ClayCanvas = Color(0xFFEBF0F5)         // Ana Uygulama Arka Planı (puslu buz mavisi-gri)
val ClaySurface = Color(0xFFF8FAFC)        // Standart Kart Yüzeyi (yumuşak bulut beyazı)
val ClayLavender = Color(0xFFEDE9FE)       // Vurgulu Bento Kutusu 1 (Soft Lavender)
val ClayMint = Color(0xFFDCFCE7)           // Vurgulu Bento Kutusu 2 (Soft Mint)
val ClayTextPrimary = Color(0xFF1E293B)    // Ana Başlık ve Rakamlar (koyu arduvaz)
val ClayTextSecondary = Color(0xFF64748B)  // İkincil Metinler (yumuşak gri)
val ClayIndigo = Color(0xFF6366F1)         // Ana Aksiyon Rengi (Yumuşak İndigo)
val ClayCoral = Color(0xFFF43F5E)          // İkincil Aksiyon / Ceza Rengi (Sıcak Mercan)
val ClayShadowDefault = Color(0x4094A3B8)  // rgba(148, 163, 184, 0.25)

val ClayCardRadius = 28.dp
val ClayCardShape = RoundedCornerShape(ClayCardRadius)

private val ClayColorScheme = lightColorScheme(
    primary = ClayIndigo,
    onPrimary = Color.White,
    secondary = ClayCoral,
    onSecondary = Color.White,
    background = ClayCanvas,
    onBackground = ClayTextPrimary,
    surface = ClaySurface,
    onSurface = ClayTextPrimary,
    surfaceVariant = ClayLavender,
    onSurfaceVariant = ClayTextSecondary,
    error = ClayCoral,
    onError = Color.White,
    outline = Color.Transparent
)

private val ClayTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 32.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp,
        color = ClayTextPrimary
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 26.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.3).sp,
        color = ClayTextPrimary
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold,
        color = ClayTextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = ClayTextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = ClayTextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
        color = ClayTextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = ClayTextSecondary
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = ClayTextSecondary
    )
)

@Composable
fun MecburiDersTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ClayColorScheme,
        typography = ClayTypography,
        content = content
    )
}

/**
 * Düz çizgi kenarlık (border) olmadan gerçek Claymorphism 3D dış gölge +
 * üstten parlak beyaz iç yansıma + alttan yumuşak iç gölge çizen modifier.
 */
fun Modifier.claySurface(
    backgroundColor: Color = ClaySurface,
    shadowColor: Color = ClayShadowDefault,
    cornerRadius: Dp = ClayCardRadius,
    topHighlightAlpha: Float = 0.95f,
    bottomShadeAlpha: Float = 0.15f
): Modifier = this
    .drawBehind {
        val radiusPx = cornerRadius.toPx()
        val blurPx = 22.dp.toPx()
        val offsetYPx = 12.dp.toPx()
        drawIntoCanvas { canvas ->
            val paint = Paint().apply {
                isAntiAlias = true
                color = backgroundColor.toArgb()
                setShadowLayer(blurPx, 0f, offsetYPx, shadowColor.toArgb())
            }
            canvas.nativeCanvas.drawRoundRect(
                0f,
                0f,
                size.width,
                size.height,
                radiusPx,
                radiusPx,
                paint
            )
        }
    }
    .clip(RoundedCornerShape(cornerRadius))
    .background(backgroundColor)
    .drawWithContent {
        drawContent()
        val r = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
        // Üst iç parlama (inset 0 3px 6px rgba(255,255,255,0.95))
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = topHighlightAlpha),
                    Color.White.copy(alpha = 0f)
                ),
                startY = 0f,
                endY = 14.dp.toPx()
            ),
            cornerRadius = r
        )
        // Alt iç gölge (inset 0 -3px 6px rgba(148,163,184,0.15))
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFF94A3B8).copy(alpha = bottomShadeAlpha)
                ),
                startY = (size.height - 14.dp.toPx()).coerceAtLeast(0f),
                endY = size.height
            ),
            cornerRadius = r
        )
    }

@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    containerColor: Color = ClaySurface,
    shadowColor: Color = ClayShadowDefault,
    cornerRadius: Dp = ClayCardRadius,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val baseModifier = modifier.claySurface(
        backgroundColor = containerColor,
        shadowColor = shadowColor,
        cornerRadius = cornerRadius
    )
    val finalModifier = if (onClick != null) {
        baseModifier.clickable(onClick = onClick)
    } else {
        baseModifier
    }
    Box(modifier = finalModifier, content = content)
}

@Composable
fun ClayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ClayIndigo,
    contentColor: Color = Color.White,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.96f else 1f, label = "clayPress")
    val effectiveBg = if (enabled) containerColor else Color(0xFFCBD5E1)
    val shadowTint = if (enabled) containerColor.copy(alpha = 0.35f) else ClayShadowDefault

    Box(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 52.dp)
            .drawBehind {
                val radiusPx = size.height / 2f
                drawIntoCanvas { canvas ->
                    val paint = Paint().apply {
                        isAntiAlias = true
                        color = effectiveBg.toArgb()
                        setShadowLayer(
                            if (isPressed) 8.dp.toPx() else 16.dp.toPx(),
                            0f,
                            if (isPressed) 4.dp.toPx() else 10.dp.toPx(),
                            shadowTint.toArgb()
                        )
                    }
                    canvas.nativeCanvas.drawRoundRect(
                        0f, 0f, size.width, size.height, radiusPx, radiusPx, paint
                    )
                }
            }
            .clip(CircleShape)
            .background(effectiveBg)
            .drawWithContent {
                drawContent()
                // Üstten beyaz iç parlama (inset 0 2px 4px rgba(255,255,255,0.4))
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.42f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = 12.dp.toPx()
                    )
                )
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
        }
    }
}
