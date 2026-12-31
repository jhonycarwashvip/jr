package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CupheadVintageScheme = darkColorScheme(
    primary = VintageGold,
    onPrimary = InkBlack,
    primaryContainer = RetroCrimson,
    onPrimaryContainer = ParchmentCream,
    secondary = AeroTeal,
    onSecondary = ParchmentCream,
    secondaryContainer = DeepStage,
    onSecondaryContainer = MarqueeYellow,
    tertiary = FlameOrange,
    onTertiary = InkBlack,
    background = NightStage,
    onBackground = ParchmentCream,
    surface = DeepStage,
    onSurface = ParchmentCream,
    surfaceVariant = EspressoBrown,
    onSurfaceVariant = WarmSepia,
    error = DangerRed,
    onError = ParchmentCream,
    outline = InkOutline
)

private val CartoonShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CupheadVintageScheme,
        typography = Typography,
        shapes = CartoonShapes,
        content = content
    )
}
