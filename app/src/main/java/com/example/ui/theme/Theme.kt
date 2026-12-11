package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkPrecisionScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = CyanOnPrimary,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanOnContainer,
    secondary = SignalOrange,
    onSecondary = SignalOnSecondary,
    secondaryContainer = SignalContainer,
    onSecondaryContainer = SignalOnContainer,
    tertiary = LogicEmerald,
    onTertiary = LogicOnTertiary,
    tertiaryContainer = LogicContainer,
    onTertiaryContainer = LogicOnContainer,
    background = DarkBg,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBg,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val LightBlueprintScheme = lightColorScheme(
    primary = BlueprintPrimary,
    onPrimary = BlueprintOnPrimary,
    primaryContainer = BlueprintContainer,
    onPrimaryContainer = BlueprintOnContainer,
    secondary = DraftingOrange,
    onSecondary = DraftingOnSecondary,
    secondaryContainer = DraftingContainer,
    onSecondaryContainer = DraftingOnContainer,
    tertiary = DraftingEmerald,
    onTertiary = DraftingOnTertiary,
    tertiaryContainer = DraftingContainerEmerald,
    onTertiaryContainer = DraftingOnContainerEmerald,
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

val VectorCalcShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun VectorCalcTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkPrecisionScheme else LightBlueprintScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = VectorCalcTypography,
        shapes = VectorCalcShapes,
        content = content
    )
}
