package com.jinye.haomian.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.jinye.haomian.data.prefs.ThemeMode

@Immutable
data class GoodnightPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val tertiary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val outline: Color,
    val error: Color,
    val success: Color,
    val blobWarm: Color,
    val blobCool: Color,
    val blobCream: Color,
    val glassTint: Color,
    val glassTintOpaque: Color,
    val glassBorder: Color,
)

val LightPalette = GoodnightPalette(
    isDark = false,
    background = Color(0xFFFBF7F1),
    surface = Color(0xFFFFFCF7),
    surfaceVariant = Color(0xFFF3EBDF),
    primary = Color(0xFFB08968),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFC9A98C),
    tertiary = Color(0xFFE3C39D),
    textPrimary = Color(0xFF463A30),
    textSecondary = Color(0xFF8B7D6F),
    outline = Color(0xFFDCCFBE),
    error = Color(0xFFB3564C),
    success = Color(0xFF5E8B67),
    blobWarm = Color(0xFFF6D9C2),
    blobCool = Color(0xFFDCD5F0),
    blobCream = Color(0xFFFBEBCF),
    glassTint = Color(0xA6FFFFFF),
    glassTintOpaque = Color(0xF5FFFCF7),
    glassBorder = Color(0x80FFFFFF),
)

val DarkPalette = GoodnightPalette(
    isDark = true,
    background = Color(0xFF12141B),
    surface = Color(0xFF1A1D26),
    surfaceVariant = Color(0xFF232836),
    primary = Color(0xFFDDBE9F),
    onPrimary = Color(0xFF3B2C1E),
    secondary = Color(0xFF97A3BD),
    tertiary = Color(0xFFE3C39D),
    textPrimary = Color(0xFFECE6DC),
    textSecondary = Color(0xFFA39D93),
    outline = Color(0xFF3B4152),
    error = Color(0xFFE08A80),
    success = Color(0xFF9CC19C),
    blobWarm = Color(0xFF4F3833),
    blobCool = Color(0xFF232E5C),
    blobCream = Color(0xFF3F3828),
    glassTint = Color(0x99202433),
    glassTintOpaque = Color(0xF21A1D26),
    glassBorder = Color(0x2EFFFFFF),
)

val LocalGoodnightPalette = staticCompositionLocalOf { LightPalette }

private fun GoodnightPalette.toColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = Color(0xFF4A3B2E),
        onPrimaryContainer = Color(0xFFF6E3D0),
        secondary = secondary,
        onSecondary = Color(0xFF1F2A3C),
        secondaryContainer = Color(0xFF2C384B),
        onSecondaryContainer = Color(0xFFD8E2F7),
        tertiary = tertiary,
        onTertiary = Color(0xFF3E3020),
        tertiaryContainer = Color(0xFF57432C),
        onTertiaryContainer = Color(0xFFF8E3C6),
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = textSecondary,
        surfaceTint = primary,
        inverseSurface = textPrimary,
        inverseOnSurface = Color(0xFF2A2D37),
        inversePrimary = Color(0xFF8A6A4B),
        outline = outline,
        outlineVariant = Color(0xFF2C3242),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFF232734),
        surfaceDim = Color(0xFF12141B),
        surfaceContainerLowest = Color(0xFF0E1016),
        surfaceContainerLow = Color(0xFF161922),
        surfaceContainer = Color(0xFF1A1D26),
        surfaceContainerHigh = Color(0xFF212531),
        surfaceContainerHighest = Color(0xFF282D3A),
        error = error,
        onError = Color(0xFF4A1512),
        errorContainer = Color(0xFF5C2320),
        onErrorContainer = Color(0xFFFFD9D4),
    )
} else {
    lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = Color(0xFFF0E0CF),
        onPrimaryContainer = Color(0xFF4A3526),
        secondary = secondary,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFEFE6DA),
        onSecondaryContainer = Color(0xFF4C4036),
        tertiary = tertiary,
        onTertiary = Color(0xFF46372A),
        tertiaryContainer = Color(0xFFF7E7CF),
        onTertiaryContainer = Color(0xFF4C3A28),
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = textSecondary,
        surfaceTint = primary,
        inverseSurface = Color(0xFF3A322B),
        inverseOnSurface = Color(0xFFF8F2E9),
        inversePrimary = Color(0xFFD9C1A6),
        outline = outline,
        outlineVariant = Color(0xFFE9DFD2),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFFFFFCF7),
        surfaceDim = Color(0xFFEDE6DC),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFDF9F3),
        surfaceContainer = Color(0xFFF8F3EB),
        surfaceContainerHigh = Color(0xFFF3EDE3),
        surfaceContainerHighest = Color(0xFFEEE7DC),
        error = error,
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFF6DCD8),
        onErrorContainer = Color(0xFF6B2A24),
    )
}

val GoodnightTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = 0.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 34.sp, letterSpacing = 0.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = 0.2.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp, letterSpacing = 0.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp, letterSpacing = 0.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp, letterSpacing = 0.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 17.sp, letterSpacing = 0.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.sp),
)

val GoodnightShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun GoodnightTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = if (dark) DarkPalette else LightPalette
    val scheme = remember(dark) { palette.toColorScheme() }
    // Some phones allow 150%–200% system font scales, which overflow the fixed-height calendar
    // cells, month tiles and bottom bar; cap the scale at 130% (smaller sizes follow the system).
    val systemDensity = LocalDensity.current
    val density = remember(systemDensity) {
        Density(systemDensity.density, systemDensity.fontScale.coerceAtMost(1.3f))
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(
        LocalGoodnightPalette provides palette,
        LocalDensity provides density,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = GoodnightTypography,
            shapes = GoodnightShapes,
            content = content,
        )
    }
}
