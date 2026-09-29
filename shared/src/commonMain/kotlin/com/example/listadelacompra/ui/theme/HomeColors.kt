package com.example.listadelacompra.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TileColors(
    val container: Color,
    val content: Color,
    val supporting: Color
)

/** Home screen tile colors, drawn from the app's "market" palette in Color.kt. */
@Immutable
data class HomeColors(
    val background: Color,
    val onBackground: Color,
    val muted: Color,
    val menuButton: Color,
    val lists: TileColors,
    val categories: TileColors,
    val items: TileColors,
    val supermarkets: TileColors,
    val fabContainer: Color,
    val fabContent: Color
)

val LightHomeColors = HomeColors(
    background = Paper,
    onBackground = Ink,
    muted = Stone,
    menuButton = Oat,
    lists = TileColors(Forest, Color.White, ForestContainer),
    categories = TileColors(TerracottaContainer, TerracottaDeep, TerracottaMuted),
    items = TileColors(OliveContainer, OliveDeep, OliveMuted),
    supermarkets = TileColors(MustardContainer, MustardDeep, MustardMuted),
    fabContainer = Ink,
    fabContent = Paper
)

val DarkHomeColors = HomeColors(
    background = Night,
    onBackground = Mist,
    muted = MistMuted,
    menuButton = NightHigh,
    lists = TileColors(Sage, ForestDeep, ForestMuted),
    categories = TileColors(ClayContainer, ClayOnContainer, ClayMuted),
    items = TileColors(MossContainer, OliveContainer, Moss),
    supermarkets = TileColors(OchreContainer, OchreOnContainer, OchreMuted),
    fabContainer = Mist,
    fabContent = Night
)

val LocalHomeColors = staticCompositionLocalOf { LightHomeColors }
