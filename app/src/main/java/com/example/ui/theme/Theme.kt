package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GlacierColorScheme = darkColorScheme(
    primary = IceCyan,
    onPrimary = ArenaVoid,
    primaryContainer = ArenaSurfaceElevated,
    onPrimaryContainer = IceWhite,
    secondary = BlazeOrange,
    onSecondary = ArenaVoid,
    secondaryContainer = ArenaSurface,
    onSecondaryContainer = IceWhite,
    tertiary = TrophyGold,
    onTertiary = ArenaVoid,
    background = ArenaVoid,
    onBackground = IceWhite,
    surface = ArenaDeepNavy,
    onSurface = IceWhite,
    surfaceVariant = ArenaSurface,
    onSurfaceVariant = IceMist,
    outline = ArenaBorder,
    error = BlazeRed,
    onError = IceWhite
)

private val GlacierShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun GlacierFuryTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GlacierColorScheme,
        typography = GlacierTypography,
        shapes = GlacierShapes,
        content = content
    )
}
