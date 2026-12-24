package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NeonCircuitColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color(0xFF00201B),
    primaryContainer = Color(0xFF003830),
    onPrimaryContainer = NeonCyanGlow,
    secondary = NeonBlue,
    onSecondary = Color(0xFF001E2B),
    secondaryContainer = Color(0xFF003549),
    onSecondaryContainer = Color(0xFFBDE9FF),
    tertiary = NeonAmber,
    onTertiary = Color(0xFF262000),
    tertiaryContainer = Color(0xFF3E3400),
    onTertiaryContainer = Color(0xFFFFF0A0),
    background = CyberObsidian,
    onBackground = TextPrimary,
    surface = CyberSurface,
    onSurface = TextPrimary,
    surfaceVariant = CyberSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = CyberOutline,
    outlineVariant = Color(0xFF282B36),
    error = CyberError,
    onError = Color(0xFF2B000B),
    errorContainer = Color(0xFF4B0C1B),
    onErrorContainer = Color(0xFFFFD9E0)
)

private val NeonCircuitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NeonCircuitTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NeonCircuitColorScheme,
        typography = NeonCircuitTypography,
        shapes = NeonCircuitShapes,
        content = content
    )
}
