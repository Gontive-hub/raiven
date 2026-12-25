package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val ArafestaColorScheme = darkColorScheme(
    primary = SunGold,
    onPrimary = HudNight,
    primaryContainer = SunGoldDeep,
    onPrimaryContainer = TextPrimary,
    secondary = ArcaneCyan,
    onSecondary = HudNight,
    secondaryContainer = HudSurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldLife,
    onTertiary = HudNight,
    background = HudNight,
    onBackground = TextPrimary,
    surface = HudSurface,
    onSurface = TextPrimary,
    surfaceVariant = HudSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = CrimsonHp,
    onError = TextPrimary,
    outline = HudBorder
)

private val ArafestaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = ArafestaColorScheme,
            typography = AppTypography,
            shapes = ArafestaShapes,
            content = content
        )
    }
}
