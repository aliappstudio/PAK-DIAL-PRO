package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.PakCarrier

@Immutable
data class CarrierColors(
    val accent: Color,
    val container: Color
)

@Immutable
data class PakDialExtraColors(
    val isDark: Boolean,
    val textMuted: Color,
    val missedCall: Color,
    val incomingCall: Color,
    val outgoingCall: Color,
    val favoriteStar: Color,
    val emergencyAccent: Color,
    val emergencyContainer: Color
)

private val DayExtraColors = PakDialExtraColors(
    isDark = false,
    textMuted = DayTextMuted,
    missedCall = MissedDayRed,
    incomingCall = IncomingDayBlue,
    outgoingCall = OutgoingDayGreen,
    favoriteStar = UfoneDayAccent,
    emergencyAccent = EmergencyDayRed,
    emergencyContainer = EmergencyDayBg
)

private val DarkExtraColors = PakDialExtraColors(
    isDark = true,
    textMuted = DarkTextMuted,
    missedCall = MissedDarkRed,
    incomingCall = IncomingDarkBlue,
    outgoingCall = OutgoingDarkGreen,
    favoriteStar = UfoneDarkAccent,
    emergencyAccent = EmergencyDarkRed,
    emergencyContainer = EmergencyDarkBg
)

val LocalPakDialExtras = staticCompositionLocalOf { DayExtraColors }

private val PakDialLightColorScheme = lightColorScheme(
    primary = DayPrimary,
    onPrimary = DayOnPrimary,
    primaryContainer = DayPrimaryContainer,
    onPrimaryContainer = DayOnPrimaryContainer,
    secondary = DayPrimary,
    onSecondary = DayOnPrimary,
    secondaryContainer = DaySurface,
    onSecondaryContainer = DayTextPrimary,
    tertiary = TelenorDayAccent,
    onTertiary = DayOnPrimary,
    background = DayBackground,
    onBackground = DayTextPrimary,
    surface = DayBackground,
    onSurface = DayTextPrimary,
    surfaceVariant = DaySurface,
    onSurfaceVariant = DayTextSecondary,
    surfaceContainerLowest = DaySurfaceLowest,
    surfaceContainerLow = DaySurfaceLow,
    surfaceContainer = DaySurface,
    surfaceContainerHigh = DaySurfaceHigh,
    surfaceContainerHighest = DaySurfaceHighest,
    outline = DayOutlineStrong,
    outlineVariant = DayOutlineSubtle,
    error = EmergencyDayRed,
    onError = DayOnPrimary,
    errorContainer = EmergencyDayBg,
    onErrorContainer = EmergencyDayRed
)

private val PakDialDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkOnPrimaryContainer,
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkSurfaceHigh,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = TelenorDarkAccent,
    onTertiary = DarkOnPrimary,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkBackground,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkSurfaceLowest,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutlineStrong,
    outlineVariant = DarkOutlineSubtle,
    error = EmergencyDarkRed,
    onError = DarkTextPrimary,
    errorContainer = EmergencyDarkBg,
    onErrorContainer = EmergencyDarkRed
)

val PakDialShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PakCarrier.themedColors(): CarrierColors {
    val isDark = LocalPakDialExtras.current.isDark
    return when (this) {
        PakCarrier.JAZZ -> if (isDark) CarrierColors(JazzDarkAccent, JazzDarkBg) else CarrierColors(JazzDayAccent, JazzDayBg)
        PakCarrier.TELENOR -> if (isDark) CarrierColors(TelenorDarkAccent, TelenorDarkBg) else CarrierColors(TelenorDayAccent, TelenorDayBg)
        PakCarrier.ZONG -> if (isDark) CarrierColors(ZongDarkAccent, ZongDarkBg) else CarrierColors(ZongDayAccent, ZongDayBg)
        PakCarrier.UFONE -> if (isDark) CarrierColors(UfoneDarkAccent, UfoneDarkBg) else CarrierColors(UfoneDayAccent, UfoneDayBg)
        PakCarrier.SCOM -> if (isDark) CarrierColors(ScomDarkAccent, ScomDarkBg) else CarrierColors(ScomDayAccent, ScomDayBg)
        PakCarrier.PTCL -> if (isDark) CarrierColors(PtclDarkAccent, PtclDarkBg) else CarrierColors(PtclDayAccent, PtclDayBg)
        PakCarrier.USSD -> if (isDark) CarrierColors(DarkPrimary, DarkPrimaryContainer) else CarrierColors(DayOnPrimaryContainer, DayPrimaryContainer)
        PakCarrier.EMERGENCY -> if (isDark) CarrierColors(EmergencyDarkRed, EmergencyDarkBg) else CarrierColors(EmergencyDayRed, EmergencyDayBg)
        PakCarrier.UNKNOWN -> if (isDark) CarrierColors(DarkTextSecondary, DarkSurfaceHigh) else CarrierColors(DayTextSecondary, DaySurfaceHigh)
    }
}

@Composable
private fun animateScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 260)
    return target.copy(
        primary = animateColorAsState(target.primary, spec, label = "primary").value,
        onPrimary = animateColorAsState(target.onPrimary, spec, label = "onPrimary").value,
        primaryContainer = animateColorAsState(target.primaryContainer, spec, label = "primaryContainer").value,
        onPrimaryContainer = animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryContainer").value,
        background = animateColorAsState(target.background, spec, label = "background").value,
        onBackground = animateColorAsState(target.onBackground, spec, label = "onBackground").value,
        surface = animateColorAsState(target.surface, spec, label = "surface").value,
        onSurface = animateColorAsState(target.onSurface, spec, label = "onSurface").value,
        surfaceContainerLowest = animateColorAsState(target.surfaceContainerLowest, spec, label = "scl0").value,
        surfaceContainerLow = animateColorAsState(target.surfaceContainerLow, spec, label = "scl1").value,
        surfaceContainer = animateColorAsState(target.surfaceContainer, spec, label = "sc").value,
        surfaceContainerHigh = animateColorAsState(target.surfaceContainerHigh, spec, label = "sch").value,
        surfaceContainerHighest = animateColorAsState(target.surfaceContainerHighest, spec, label = "schh").value,
        onSurfaceVariant = animateColorAsState(target.onSurfaceVariant, spec, label = "onSurfaceVariant").value,
        outline = animateColorAsState(target.outline, spec, label = "outline").value,
        outlineVariant = animateColorAsState(target.outlineVariant, spec, label = "outlineVariant").value,
        error = animateColorAsState(target.error, spec, label = "error").value,
        errorContainer = animateColorAsState(target.errorContainer, spec, label = "errorContainer").value
    )
}

@Composable
fun PakDialProTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val targetScheme = if (darkTheme) PakDialDarkColorScheme else PakDialLightColorScheme
    val animatedScheme = animateScheme(targetScheme)
    val extras = if (darkTheme) DarkExtraColors else DayExtraColors

    CompositionLocalProvider(LocalPakDialExtras provides extras) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = PakDialTypography,
            shapes = PakDialShapes,
            content = content
        )
    }
}
