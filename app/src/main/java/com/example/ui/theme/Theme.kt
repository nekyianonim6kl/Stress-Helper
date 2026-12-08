package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = SkyBlue,
    onPrimary = PureWhite,
    primaryContainer = SkyBlueSoft,
    onPrimaryContainer = SkyBlueDeep,
    secondary = LightTurquoise,
    onSecondary = SoftSlateText,
    secondaryContainer = LightTurquoiseSoft,
    onSecondaryContainer = SoftSlateText,
    tertiary = LavenderAccent,
    onTertiary = PureWhite,
    tertiaryContainer = VeryLightLavender,
    onTertiaryContainer = SoftSlateText,
    background = CloudBackground,
    onBackground = SoftSlateText,
    surface = PureWhite,
    onSurface = SoftSlateText,
    surfaceVariant = SkyBlueSoft,
    onSurfaceVariant = MutedSlateText,
    outline = SoftOutline,
    error = GentleSupportAccent,
    errorContainer = GentleSupportBg,
    onErrorContainer = SoftSlateText
)

private val DarkColors = darkColorScheme(
    primary = NightSkyPrimary,
    onPrimary = NightSkyBackground,
    primaryContainer = NightCardElevated,
    onPrimaryContainer = NightTextPrimary,
    secondary = NightTurquoiseSecondary,
    onSecondary = NightSkyBackground,
    secondaryContainer = NightCardSurface,
    onSecondaryContainer = NightTextPrimary,
    tertiary = NightLavenderTertiary,
    onTertiary = NightSkyBackground,
    tertiaryContainer = NightCardElevated,
    onTertiaryContainer = NightTextPrimary,
    background = NightSkyBackground,
    onBackground = NightTextPrimary,
    surface = NightCardSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightCardElevated,
    onSurfaceVariant = NightTextSecondary,
    outline = NightOutline,
    error = GentleSupportAccent,
    errorContainer = GentleSupportBgDark,
    onErrorContainer = NightTextPrimary
)

val FeelBetterShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun FeelBetterTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = FeelBetterTypography,
        shapes = FeelBetterShapes,
        content = content
    )
}
