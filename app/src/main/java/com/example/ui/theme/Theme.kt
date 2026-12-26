package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = AbaCobalt,
    onPrimary = Color.White,
    primaryContainer = AbaSurfaceTint,
    onPrimaryContainer = AbaNavy,
    secondary = AbaMagenta,
    onSecondary = Color.White,
    secondaryContainer = AbaMagentaSoft,
    onSecondaryContainer = AbaMagenta,
    tertiary = AbaCyanGlow,
    onTertiary = AbaNavy,
    background = AbaIceBg,
    onBackground = AbaTextPrimary,
    surface = AbaSurface,
    onSurface = AbaTextPrimary,
    surfaceVariant = AbaSurfaceTint,
    onSurfaceVariant = AbaTextSecondary,
    outline = AbaOutline,
    error = AbaDanger,
    onError = Color.White,
    errorContainer = AbaDangerContainer,
    onErrorContainer = AbaDanger
)

private val DarkColorScheme = darkColorScheme(
    primary = AbaCobaltBright,
    onPrimary = Color.White,
    primaryContainer = AbaDarkSurfaceVariant,
    onPrimaryContainer = AbaDarkText,
    secondary = AbaMagenta,
    onSecondary = Color.White,
    tertiary = AbaCyanGlow,
    onTertiary = AbaNavy,
    background = AbaDarkBg,
    onBackground = AbaDarkText,
    surface = AbaDarkSurface,
    onSurface = AbaDarkText,
    surfaceVariant = AbaDarkSurfaceVariant,
    onSurfaceVariant = AbaDarkTextMuted,
    outline = AbaDarkOutline,
    error = AbaDanger,
    onError = Color.White
)

private val AbaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AbaUltraTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AbaShapes,
        content = content
    )
}
