package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CricketLightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E6F5),
    onPrimaryContainer = NavyDeep,
    secondary = CricketGreen,
    onSecondary = Color.White,
    secondaryContainer = LiveGreenTint,
    onSecondaryContainer = CricketGreen,
    tertiary = GoldAccent,
    onTertiary = Color.White,
    tertiaryContainer = ActiveBatCream,
    onTertiaryContainer = Color(0xFF5C3D00),
    error = WicketRed,
    onError = Color.White,
    errorContainer = WicketBgTint,
    onErrorContainer = WicketRed,
    background = ConsoleBackground,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = CardMuted,
    onSurfaceVariant = TextSecondary,
    outline = BorderLight,
    outlineVariant = BorderMedium
)

val CricketShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp)
)

@Composable
fun CricketLiveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CricketLightColorScheme,
        typography = CricketTypography,
        shapes = CricketShapes,
        content = content
    )
}
