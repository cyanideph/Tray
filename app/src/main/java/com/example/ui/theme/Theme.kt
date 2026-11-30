package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Immutable
data class BlueprintPalette(
    val canvasBackground: Color,
    val gridMinor: Color,
    val gridMajor: Color,
    val metalFill: Color,
    val metalStroke: Color,
    val metalSlot: Color,
    val cutFill: Color,
    val cutStroke: Color,
    val foldLine: Color,
    val keepRail: Color,
    val dimensionLine: Color,
    val dimensionText: Color,
    val obstacleFill: Color,
    val obstacleStroke: Color,
    val warningBannerBg: Color,
    val warningBannerText: Color
)

val DarkBlueprintPalette = BlueprintPalette(
    canvasBackground = Zinc950,
    gridMinor = Color(0xFF121216),
    gridMajor = Zinc800,
    metalFill = Zinc900,
    metalStroke = Zinc400,
    metalSlot = Zinc950,
    cutFill = Color(0x44F59E0B),
    cutStroke = AmberAccentDark,
    foldLine = CyanAccentDark,
    keepRail = EmeraldDark,
    dimensionLine = Zinc200,
    dimensionText = Zinc50,
    obstacleFill = Zinc800,
    obstacleStroke = Zinc400,
    warningBannerBg = DestructiveContainerDark,
    warningBannerText = DestructiveDark
)

val LightBlueprintPalette = BlueprintPalette(
    canvasBackground = Color(0xFFFAFAFC),
    gridMinor = Color(0xFFF1F1F5),
    gridMajor = ZincBorderLight,
    metalFill = Zinc100,
    metalStroke = Zinc700,
    metalSlot = PureWhite,
    cutFill = Color(0x38D97706),
    cutStroke = AmberAccentLight,
    foldLine = CyanAccentLight,
    keepRail = EmeraldLight,
    dimensionLine = Zinc900,
    dimensionText = Zinc950,
    obstacleFill = Zinc200,
    obstacleStroke = Zinc700,
    warningBannerBg = DestructiveContainerLight,
    warningBannerText = DestructiveLight
)

val LocalBlueprintPalette = staticCompositionLocalOf { DarkBlueprintPalette }

private val DarkColorScheme = darkColorScheme(
    primary = Zinc50,
    onPrimary = Zinc900,
    primaryContainer = Zinc800,
    onPrimaryContainer = Zinc50,
    secondary = Zinc200,
    onSecondary = Zinc950,
    secondaryContainer = Zinc800,
    onSecondaryContainer = Zinc50,
    tertiary = EmeraldDark,
    onTertiary = Zinc950,
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = OnEmeraldContainerDark,
    error = DestructiveDark,
    errorContainer = DestructiveContainerDark,
    background = Zinc950,
    onBackground = Zinc50,
    surface = Zinc925,
    onSurface = Zinc50,
    surfaceVariant = Zinc900,
    onSurfaceVariant = Zinc400,
    surfaceContainerLow = Zinc925,
    surfaceContainer = Zinc900,
    surfaceContainerHigh = Zinc800,
    outline = Zinc800,
    outlineVariant = Zinc700
)

private val LightColorScheme = lightColorScheme(
    primary = Zinc900,
    onPrimary = Zinc50,
    primaryContainer = ZincMutedLight,
    onPrimaryContainer = Zinc950,
    secondary = Zinc900,
    onSecondary = Zinc50,
    secondaryContainer = ZincMutedLight,
    onSecondaryContainer = Zinc950,
    tertiary = EmeraldLight,
    onTertiary = PureWhite,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = OnEmeraldContainerLight,
    error = DestructiveLight,
    errorContainer = DestructiveContainerLight,
    background = PureWhite,
    onBackground = Zinc950,
    surface = PureWhite,
    onSurface = Zinc950,
    surfaceVariant = ZincMutedLight,
    onSurfaceVariant = ZincMutedTextLight,
    surfaceContainerLow = Color(0xFFFAFAFB),
    surfaceContainer = ZincMutedLight,
    surfaceContainerHigh = ZincBorderLight,
    outline = ZincBorderLight,
    outlineVariant = Color(0xFFD4D4D8)
)

// Tight, crisp shadcn/ui corner radii
val TrayBendShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

@Composable
fun TrayBendTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val blueprintPalette = if (darkTheme) DarkBlueprintPalette else LightBlueprintPalette

    CompositionLocalProvider(LocalBlueprintPalette provides blueprintPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TrayBendTypography,
            shapes = TrayBendShapes,
            content = content
        )
    }
}
