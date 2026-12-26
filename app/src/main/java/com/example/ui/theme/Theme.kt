package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ObsidianColorScheme = darkColorScheme(
    primary = IceBlue,
    onPrimary = OledBlack,
    primaryContainer = IceBlueDeep,
    onPrimaryContainer = IceBlue,
    secondary = WarmAmber,
    onSecondary = OledBlack,
    secondaryContainer = WarmAmberDeep,
    onSecondaryContainer = WarmAmber,
    tertiary = MintSignal,
    onTertiary = OledBlack,
    tertiaryContainer = MintDeep,
    onTertiaryContainer = MintSignal,
    background = OledBlack,
    onBackground = TitaniumWhite,
    surface = SurfaceLow,
    onSurface = TitaniumWhite,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = TitaniumSilver,
    surfaceContainerLowest = TrueBlack,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceBase,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    outline = BorderHairline,
    outlineVariant = BorderHairline.copy(alpha = 0.6f),
    error = RoseAlert,
    onError = OledBlack,
    errorContainer = RoseDeep,
    onErrorContainer = RoseAlert,
)

private val ObsidianShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ObsidianTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ObsidianColorScheme,
        typography = ObsidianTypography,
        shapes = ObsidianShapes,
        content = content,
    )
}
