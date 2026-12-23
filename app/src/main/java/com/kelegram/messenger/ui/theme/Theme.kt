package com.kelegram.messenger.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kelegram.messenger.data.settings.ThemeMode

private fun lightScheme(accent: Color, background: Color, surface: Color) = lightColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = accent.copy(alpha = 0.14f),
    onPrimaryContainer = accent,
    secondary = accent,
    onSecondary = Color.White,
    background = background,
    onBackground = Color(0xFF0F1720),
    surface = surface,
    onSurface = Color(0xFF0F1720),
    surfaceVariant = Color(0xFFF1F4F8),
    onSurfaceVariant = Color(0xFF6C7883),
    surfaceContainer = Color(0xFFF1F4F8),
    outline = Color(0xFFD7DEE6),
    error = Color(0xFFD9534F),
)

private fun darkScheme(accent: Color, background: Color, surface: Color) = darkColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = accent.copy(alpha = 0.22f),
    onPrimaryContainer = accent,
    secondary = accent,
    onSecondary = Color.White,
    background = background,
    onBackground = Color(0xFFF5F7FA),
    surface = surface,
    onSurface = Color(0xFFF5F7FA),
    surfaceVariant = Color(0xFF1F2C39),
    onSurfaceVariant = Color(0xFF8A9AA9),
    surfaceContainer = surface,
    outline = Color(0xFF2A3947),
    error = Color(0xFFFF8A80),
)

private val KelegramShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

/** Resolves the palette for a theme and provides both Material and messenger colors. */
@Composable
fun KelegramTheme(
    theme: ThemeMode,
    content: @Composable () -> Unit,
) {
    val scheme = when (theme) {
        ThemeMode.LIGHT -> lightScheme(
            accent = Color(0xFF3390EC),
            background = Color(0xFFFFFFFF),
            surface = Color(0xFFFFFFFF),
        )

        ThemeMode.DARK -> darkScheme(
            accent = Color(0xFF8774E1),
            background = Color(0xFF0F0F0F),
            surface = Color(0xFF212121),
        )

        ThemeMode.NIGHT_BLUE -> darkScheme(
            accent = Color(0xFF5288C1),
            background = Color(0xFF0E1621),
            surface = Color(0xFF17212B),
        )
    }
    val messengerColors = when (theme) {
        ThemeMode.LIGHT -> LightKelegramColors
        ThemeMode.DARK -> DarkKelegramColors
        ThemeMode.NIGHT_BLUE -> NightBlueKelegramColors
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = KelegramTypography,
        shapes = KelegramShapes,
    ) {
        CompositionLocalProvider(
            LocalKelegramColors provides messengerColors,
            content = content,
        )
    }
}

/** Shorthand for the active messenger palette. */
val kelegramColors: KelegramColors
    @Composable
    @ReadOnlyComposable
    get() = LocalKelegramColors.current

/** Dark palettes need light system bar icons. */
fun ThemeMode.isDark(): Boolean = this != ThemeMode.LIGHT
