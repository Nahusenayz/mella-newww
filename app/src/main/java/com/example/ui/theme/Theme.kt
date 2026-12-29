package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MellaLightColorScheme = lightColorScheme(
    primary = BerryMagenta,
    onPrimary = Color.White,
    primaryContainer = BerryMagentaBlush,
    onPrimaryContainer = BerryMagentaDeep,
    secondary = VibrantViolet,
    onSecondary = Color.White,
    secondaryContainer = VibrantVioletSoft,
    onSecondaryContainer = DeepIndigo,
    tertiary = DarkTeal,
    onTertiary = Color.White,
    tertiaryContainer = FreshEmeraldSoft,
    onTertiaryContainer = DarkTeal,
    background = MellaBackground,
    onBackground = InkPrimary,
    surface = MellaSurface,
    onSurface = InkPrimary,
    surfaceVariant = MellaSurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    outline = MellaBorder,
    outlineVariant = MellaBorder,
    error = CoralAlert,
    onError = Color.White,
    errorContainer = CoralAlertSoft,
    onErrorContainer = CoralAlert
)

val MellaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MellaTheme(
    isAmharic: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MellaLightColorScheme,
        typography = mellaTypography(isAmharic),
        shapes = MellaShapes,
        content = content
    )
}
