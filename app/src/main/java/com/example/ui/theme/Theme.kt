package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorHighlightRed = androidx.compose.ui.graphics.Color(0xFFFF9AA9)

private val PitwallDarkColorScheme = darkColorScheme(
    primary = ApexRed,
    onPrimary = PureWhite,
    primaryContainer = ApexRedDim,
    onPrimaryContainer = ColorHighlightRed,
    secondary = TelemetryCyan,
    onSecondary = Slate950,
    secondaryContainer = TelemetryCyanDim,
    onSecondaryContainer = TelemetryCyan,
    tertiary = CautionAmber,
    onTertiary = Slate950,
    tertiaryContainer = CautionAmberDim,
    onTertiaryContainer = CautionAmber,
    background = Slate950,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate850,
    onSurfaceVariant = Slate400,
    outline = Slate800,
    outlineVariant = Slate700,
    error = ApexRed,
    onError = PureWhite,
    errorContainer = ApexRedDim,
    onErrorContainer = ColorHighlightRed,
    surfaceContainerLowest = Slate950,
    surfaceContainerLow = Slate925,
    surfaceContainer = Slate900,
    surfaceContainerHigh = Slate850,
    surfaceContainerHighest = Slate800,
)

val PitwallShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun ApexPitwallTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PitwallDarkColorScheme,
        typography = AppTypography,
        shapes = PitwallShapes,
        content = content,
    )
}
