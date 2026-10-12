package com.example.listadelacompra.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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
    }
    listOf((palette to false) to light.toColorScheme(dark = false), (palette to true) to dark.toColorScheme(dark = true))
}.toMap()

/** The colors of [palette] in light or dark mode; the settings also use it to preview each one. */
fun colorSchemeFor(palette: ThemePalette, darkTheme: Boolean): ColorScheme = schemes.getValue(palette to darkTheme)

@Composable
fun ListaDelaCompraTheme(
    darkTheme: Boolean,
    palette: ThemePalette,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = colorSchemeFor(palette, darkTheme),
        typography = appTypography(),
        content = content
    )
}
