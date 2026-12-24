package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DenizBrawlColorScheme = darkColorScheme(
    primary = BrawlGold,
    onPrimary = ArenaInk,
    primaryContainer = ArenaNavySurface,
    onPrimaryContainer = Color.White,
    secondary = HyperPurple,
    onSecondary = Color.White,
    secondaryContainer = HyperPurpleDeep,
    onSecondaryContainer = Color.White,
    tertiary = BrawlGreen,
    onTertiary = ArenaInk,
    background = ArenaCobalt,
    onBackground = Color.White,
    surface = ArenaNavySurface,
    onSurface = Color.White,
    surfaceVariant = ArenaNavyDark,
    onSurfaceVariant = Color(0xFFD1DDFC),
    error = BrawlRed,
    onError = Color.White,
    outline = ArenaInk
)

private val DenizBrawlShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun DenizBrawlTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DenizBrawlColorScheme,
        typography = Typography,
        shapes = DenizBrawlShapes,
        content = content
    )
}
