package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MythicDarkScheme = darkColorScheme(
    primary = AntiqueGold,
    onPrimary = ObsidianInk,
    primaryContainer = DimGold,
    onPrimaryContainer = MistIvory,
    secondary = EmberOrange,
    onSecondary = ObsidianInk,
    tertiary = ManaAzure,
    onTertiary = ObsidianInk,
    background = ObsidianInk,
    onBackground = MistIvory,
    surface = WeatheredSlate,
    onSurface = MistIvory,
    surfaceVariant = StoneSurface,
    onSurfaceVariant = MutedParchment,
    outline = StoneBorder,
    error = CrimsonBright,
    onError = MistIvory,
)

private val MythicShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(14.dp),
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = MythicDarkScheme,
        typography = Typography,
        shapes = MythicShapes,
        content = content,
    )
}
