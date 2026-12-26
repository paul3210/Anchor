package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class AnchorExtendedColors(
    val cardBackground: Color,
    val cardSubtle: Color,
    val hairlineBorder: Color,
    val mutedText: Color,
    val alertAccent: Color,
    val alertContainer: Color,
    val onAlertContainer: Color,
    val isDark: Boolean,
)

private val LightExtendedColors = AnchorExtendedColors(
    cardBackground = Sandstone,
    cardSubtle = SandstoneElevated,
    hairlineBorder = HairlineLight,
    mutedText = MutedCharcoal,
    alertAccent = WarmTerracotta,
    alertContainer = TerracottaContainerLight,
    onAlertContainer = OnTerracottaContainerLight,
    isDark = false,
)

private val DarkExtendedColors = AnchorExtendedColors(
    cardBackground = ElevatedCharcoal,
    cardSubtle = SurfaceHighDark,
    hairlineBorder = HairlineDark,
    mutedText = MutedLinen,
    alertAccent = WarmAmber,
    alertContainer = AmberContainerDark,
    onAlertContainer = OnAmberContainerDark,
    isDark = true,
)

val LocalAnchorColors = staticCompositionLocalOf { LightExtendedColors }

private val AnchorLightColorScheme = lightColorScheme(
    primary = SageEucalyptus,
    onPrimary = WarmAlabaster,
    primaryContainer = SageContainerLight,
    onPrimaryContainer = OnSageContainerLight,
    secondary = WarmTerracotta,
    onSecondary = WarmAlabaster,
    secondaryContainer = TerracottaContainerLight,
    onSecondaryContainer = OnTerracottaContainerLight,
    tertiary = MutedCharcoal,
    onTertiary = WarmAlabaster,
    background = WarmAlabaster,
    onBackground = DeepCharcoal,
    surface = Sandstone,
    onSurface = DeepCharcoal,
    surfaceVariant = SandstoneElevated,
    onSurfaceVariant = MutedCharcoal,
    surfaceContainerLowest = WarmAlabaster,
    surfaceContainerLow = SandstoneElevated,
    surfaceContainer = Sandstone,
    surfaceContainerHigh = Sandstone,
    surfaceContainerHighest = HairlineLight,
    outline = HairlineLight,
    outlineVariant = HairlineLight,
    error = WarmTerracotta,
    onError = WarmAlabaster,
)

private val AnchorDarkColorScheme = darkColorScheme(
    primary = MutedSage,
    onPrimary = DeepSlate,
    primaryContainer = SageContainerDark,
    onPrimaryContainer = OnSageContainerDark,
    secondary = WarmAmber,
    onSecondary = DeepSlate,
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = OnAmberContainerDark,
    tertiary = MutedLinen,
    onTertiary = DeepSlate,
    background = DeepSlate,
    onBackground = SoftLinen,
    surface = ElevatedCharcoal,
    onSurface = SoftLinen,
    surfaceVariant = SurfaceHighDark,
    onSurfaceVariant = MutedLinen,
    surfaceContainerLowest = DeepSlate,
    surfaceContainerLow = ElevatedCharcoal,
    surfaceContainer = ElevatedCharcoal,
    surfaceContainerHigh = SurfaceHighDark,
    surfaceContainerHighest = HairlineDark,
    outline = HairlineDark,
    outlineVariant = HairlineDark,
    error = WarmAmber,
    onError = DeepSlate,
)

val AnchorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object AnchorTheme {
    val extendedColors: AnchorExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAnchorColors.current
}

@Composable
fun AnchorAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) AnchorDarkColorScheme else AnchorLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalAnchorColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AnchorTypography,
            shapes = AnchorShapes,
            content = content,
        )
    }
}
