package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = OnTealContainer,
    secondary = GlacierBlue,
    onSecondary = Color.White,
    secondaryContainer = GlacierBlueContainer,
    onSecondaryContainer = OnGlacierBlueContainer,
    tertiary = MintAccent,
    onTertiary = Color.White,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = OnMintContainer,
    error = EmergencyCoral,
    onError = Color.White,
    errorContainer = EmergencyContainer,
    onErrorContainer = OnEmergencyContainer,
    background = CanvasWhite,
    onBackground = MedicalNavy,
    surface = SurfacePure,
    onSurface = MedicalNavy,
    surfaceVariant = SurfaceLow,
    onSurfaceVariant = SlateInk,
    outline = HairlineBorder,
    outlineVariant = Color(0xFFD2E2E6),
    surfaceContainerLowest = SurfacePure,
    surfaceContainerLow = Color(0xFFF9FCFD),
    surfaceContainer = SurfaceLow,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = Color(0xFFD8E7EB)
)

private val DarkColors = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = Color(0xFF003736),
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = Color(0xFFB2F5EA),
    secondary = DarkBlueSecondary,
    onSecondary = Color(0xFF052E4D),
    secondaryContainer = Color(0xFF103A59),
    onSecondaryContainer = Color(0xFFD6E9FA),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF023029),
    tertiaryContainer = Color(0xFF0E3E33),
    onTertiaryContainer = Color(0xFFC6F6D5),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1A16),
    onErrorContainer = Color(0xFFFEE2E2),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkBorder,
    outlineVariant = Color(0xFF28495B)
)

val CareNavShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CareNavTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CareNavTypography,
        shapes = CareNavShapes,
        content = content
    )
}
