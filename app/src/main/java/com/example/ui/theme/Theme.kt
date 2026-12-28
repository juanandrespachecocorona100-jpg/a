package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val IslaCeroColorScheme = darkColorScheme(
    primary = SunSand,
    onPrimary = CharcoalInk,
    primaryContainer = OceanSlate,
    onPrimaryContainer = SunSandLight,
    secondary = LagoonCyan,
    onSecondary = CharcoalInk,
    secondaryContainer = OceanAbyss,
    onSecondaryContainer = WarmBone,
    tertiary = JungleEmerald,
    onTertiary = CharcoalInk,
    error = SignalCoral,
    onError = WarmBone,
    background = OceanAbyss,
    onBackground = WarmBone,
    surface = OceanSlate,
    onSurface = WarmBone,
    surfaceVariant = OceanPanel,
    onSurfaceVariant = MutedDrift,
    outline = OceanBorder
)

private val IslaCeroShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun IslaCeroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = IslaCeroColorScheme,
        typography = Typography,
        shapes = IslaCeroShapes,
        content = content
    )
}
