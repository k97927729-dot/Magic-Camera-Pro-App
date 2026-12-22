package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MagicCameraColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = ObsidianBlack,
    primaryContainer = ChampagneGoldDim,
    onPrimaryContainer = PureWhite,
    secondary = AiPrismCyan,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = PureWhite,
    tertiary = AiPrismViolet,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = CarbonSurface,
    onSurface = PureWhite,
    surfaceVariant = GraphitePanel,
    onSurfaceVariant = SoftSilver,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = DeepVoid,
    surfaceContainer = CarbonSurface,
    surfaceContainerHigh = GraphitePanel,
    surfaceContainerHighest = ElevatedSlate,
    outline = HairlineBorder,
    outlineVariant = GlassBorder,
    error = RecordCrimson,
    onError = PureWhite
)

private val CameraShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MagicCameraProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MagicCameraColorScheme,
        typography = CameraTypography,
        shapes = CameraShapes,
        content = content
    )
}
