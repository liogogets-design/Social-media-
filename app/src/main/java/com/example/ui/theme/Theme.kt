package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PulseDarkColorScheme = darkColorScheme(
    primary = ElectricCoral,
    onPrimary = Color.White,
    primaryContainer = ElectricCoralContainer,
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = MarigoldGold,
    onSecondary = Color(0xFF1F1600),
    secondaryContainer = MarigoldContainer,
    onSecondaryContainer = Color(0xFFFFE08A),
    tertiary = ElectricCyan,
    onTertiary = Color(0xFF001F28),
    tertiaryContainer = ElectricCyanContainer,
    onTertiaryContainer = Color(0xFFB3EEFF),
    background = ObsidianBg,
    onBackground = CloudPrimaryText,
    surface = ObsidianSurface,
    onSurface = CloudPrimaryText,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = CloudSecondaryText,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    error = ErrorRed,
    onError = Color.White,
)

private val PulseLightColorScheme = lightColorScheme(
    primary = ElectricCoralDark,
    onPrimary = Color.White,
    primaryContainer = ElectricCoralLightContainer,
    onPrimaryContainer = Color(0xFF410400),
    secondary = Color(0xFFC98A00),
    onSecondary = Color.White,
    secondaryContainer = MarigoldLightContainer,
    onSecondaryContainer = Color(0xFF2B1D00),
    tertiary = Color(0xFF0087A8),
    onTertiary = Color.White,
    tertiaryContainer = ElectricCyanLightContainer,
    onTertiaryContainer = Color(0xFF002029),
    background = AlabasterBg,
    onBackground = InkPrimaryText,
    surface = AlabasterSurface,
    onSurface = InkPrimaryText,
    surfaceVariant = AlabasterSurfaceLow,
    onSurfaceVariant = InkSecondaryText,
    surfaceContainerLow = AlabasterSurfaceLow,
    surfaceContainer = AlabasterSurfaceHigh,
    surfaceContainerHigh = Color(0xFFDFD8CA),
    outline = AlabasterOutline,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
)

val PulseShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PulsePressTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) PulseDarkColorScheme else PulseLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = PulseTypography,
        shapes = PulseShapes,
        content = content
    )
}
