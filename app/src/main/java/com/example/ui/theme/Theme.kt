package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PakDialDarkColorScheme = darkColorScheme(
    primary = NeonGreen,
    onPrimary = OnNeonGreen,
    primaryContainer = NeonGreenContainer,
    onPrimaryContainer = NeonGreenSoft,
    secondary = NeonGreenSoft,
    onSecondary = OnNeonGreen,
    secondaryContainer = SurfaceContainerHigh,
    onSecondaryContainer = TextPrimary,
    tertiary = TelenorAccent,
    onTertiary = OnNeonGreen,
    background = SurfaceDeep,
    onBackground = TextPrimary,
    surface = SurfaceDeep,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = SurfaceContainerLowest,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SurfaceContainerHighest,
    outline = OutlineStrong,
    outlineVariant = OutlineSubtle,
    error = EmergencyRed,
    onError = TextPrimary,
    errorContainer = EmergencyRedBg,
    onErrorContainer = EmergencyRed
)

val PakDialShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PakDialProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PakDialDarkColorScheme,
        typography = PakDialTypography,
        shapes = PakDialShapes,
        content = content
    )
}
