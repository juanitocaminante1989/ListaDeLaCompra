package com.example.listadelacompra.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = ForestContainer,
    onPrimaryContainer = ForestDeep,
    inversePrimary = Sage,
    secondary = Terracotta,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = TerracottaDeep,
    tertiary = Olive,
    onTertiary = Color.White,
    tertiaryContainer = OliveContainer,
    onTertiaryContainer = OliveDeep,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Oat,
    onSurfaceVariant = Stone,
    surfaceTint = Forest,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    outline = StoneLight,
    outlineVariant = Linen,
    surfaceBright = Paper,
    surfaceDim = Linen,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PaperDim,
    surfaceContainer = Oat,
    surfaceContainerHigh = OatDark,
    surfaceContainerHighest = Linen
)

private val DarkColorScheme = darkColorScheme(
    primary = Sage,
    onPrimary = ForestDeep,
    primaryContainer = Forest,
    onPrimaryContainer = ForestContainer,
    inversePrimary = Forest,
    secondary = Clay,
    onSecondary = TerracottaDeep,
    secondaryContainer = ClayContainer,
    onSecondaryContainer = ClayOnContainer,
    tertiary = Moss,
    onTertiary = OliveDeep,
    tertiaryContainer = MossContainer,
    onTertiaryContainer = OliveContainer,
    background = Night,
    onBackground = Mist,
    surface = Night,
    onSurface = Mist,
    surfaceVariant = NightHigh,
    onSurfaceVariant = MistMuted,
    surfaceTint = Sage,
    inverseSurface = Mist,
    inverseOnSurface = Ink,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    surfaceBright = NightHighest,
    surfaceDim = Night,
    surfaceContainerLowest = NightLowest,
    surfaceContainerLow = NightLow,
    surfaceContainer = NightMid,
    surfaceContainerHigh = NightHigh,
    surfaceContainerHighest = NightHighest
)

@Composable
fun ListaDelaCompraTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalHomeColors provides if (darkTheme) DarkHomeColors else LightHomeColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography,
            content = content
        )
    }
}
