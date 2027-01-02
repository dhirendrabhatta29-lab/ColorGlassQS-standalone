package dev.colorcc.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Positive = Color(0xFF34D399)
val Warning = Color(0xFFFFC145)
val AccentCyan = Color(0xFF7DD3FC)
val AccentViolet = Color(0xFFA78BFA)

// Orion Store–inspired colorful semantic badge palette
val OrionIndigo = Color(0xFF6366F1)
val OrionSky = Color(0xFF38BDF8)
val OrionEmerald = Color(0xFF10B981)
val OrionAmber = Color(0xFFF59E0B)
val OrionCoral = Color(0xFFF43F5E)
val OrionViolet = Color(0xFF8B5CF6)
val OrionTeal = Color(0xFF14B8A6)
val OrionOrange = Color(0xFFF97316)
val OrionPink = Color(0xFFEC4899)

@Immutable
data class QsPalette(
    val isDark: Boolean, val bg: Color, val text: Color, val textMuted: Color,
    val cardFill: Color, val divider: Color, val accent: Color, val trackOff: Color, val toggleOn: Color
)

val LocalQsPalette = staticCompositionLocalOf {
    QsPalette(
        isDark = true, bg = Color(0xFF121318), text = Color(0xFFE6E1E5), textMuted = Color(0xFFCAC4D0),
        cardFill = Color(0xFF1D1B20), divider = Color(0xFF49454F),
        accent = Color(0xFFD0BCFF), trackOff = Color(0xFF49454F), toggleOn = Color(0xFF34D399)
    )
}
val BgColor: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface
val OnInk: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface
val OnInkMuted: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant
val CardFill: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceContainerLow
val Hairline: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outlineVariant
val Accent: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primary

@Composable
@ReadOnlyComposable
fun onTint(tint: Color): Color = MaterialTheme.colorScheme.onPrimary

private val QsTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)

@Composable
fun QsGlassTheme(accentColor: Color = Color(0xFF0A84FF), dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val context = LocalContext.current
    val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    val palette = QsPalette(
        isDark = dark,
        bg = scheme.surface,
        text = scheme.onSurface,
        textMuted = scheme.onSurfaceVariant,
        cardFill = scheme.surfaceContainerLow,
        divider = scheme.outlineVariant,
        accent = scheme.primary,
        trackOff = scheme.surfaceVariant,
        toggleOn = scheme.primary
    )
    CompositionLocalProvider(LocalQsPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = QsTypography, content = content)
    }
}
