package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val TrinkzeitDarkColorScheme =
  darkColorScheme(
    primary = VioletPrimary,
    onPrimary = PlumVoid,
    primaryContainer = DeepPurple,
    onPrimaryContainer = MistWhite,
    secondary = MagentaOrchid,
    onSecondary = MistWhite,
    secondaryContainer = PlumElevated,
    onSecondaryContainer = LavenderBright,
    tertiary = MintSuccess,
    onTertiary = PlumVoid,
    background = PlumVoid,
    onBackground = MistWhite,
    surface = PlumSurface,
    onSurface = MistWhite,
    surfaceVariant = PlumAbyss,
    onSurfaceVariant = LavenderSlate,
    outline = GlassBorderTop,
    outlineVariant = GlassBorderBottom,
  )

@Composable
fun TrinkzeitTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = TrinkzeitDarkColorScheme,
    typography = TrinkzeitTypography,
    content = content,
  )
}
