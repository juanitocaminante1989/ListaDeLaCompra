package com.example.listadelacompra.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.ThemePalette

private fun PaletteColors.toColorScheme(dark: Boolean): ColorScheme {
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    return scheme.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = background,
        onSurface = onBackground,
        surfaceVariant = if (dark) surfaceHigh else surface,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        inverseSurface = onBackground,
        inverseOnSurface = inverseOnSurface,
        outline = outline,
        outlineVariant = outlineVariant,
        surfaceBright = if (dark) surfaceHighest else background,
        surfaceDim = if (dark) background else surfaceHighest,
        surfaceContainerLowest = surfaceLowest,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHighest
    )
}

private val schemes: Map<Pair<ThemePalette, Boolean>, ColorScheme> = ThemePalette.entries.flatMap { palette ->
    val (light, dark) = when (palette) {
        ThemePalette.MARKET -> MarketLight to MarketDark
        ThemePalette.CITRUS -> CitrusLight to CitrusDark
        ThemePalette.TIDE -> TideLight to TideDark
        ThemePalette.PLUM -> PlumLight to PlumDark
        ThemePalette.SLATE -> SlateLight to SlateDark
        ThemePalette.NIGHT -> NightLight to NightDark
    }
    listOf((palette to false) to light.toColorScheme(dark = false), (palette to true) to dark.toColorScheme(dark = true))
}.toMap()

/** The colors of [palette] in light or dark mode; the settings also use it to preview each one. */
fun colorSchemeFor(palette: ThemePalette, darkTheme: Boolean): ColorScheme = schemes.getValue(palette to darkTheme)

/** Soft, generous corners: chips and buttons at 14dp, cards at 20–24dp, sheets at 30dp. */
private val appShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

/**
 * Wraps [content] in the Material theme of the app: the colors of [palette] in light or dark, its
 * typography and shapes.
 */
@Composable
fun ListaDelaCompraTheme(
    darkTheme: Boolean,
    palette: ThemePalette,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = colorSchemeFor(palette, darkTheme),
        typography = appTypography(),
        shapes = appShapes,
        content = content
    )
}
