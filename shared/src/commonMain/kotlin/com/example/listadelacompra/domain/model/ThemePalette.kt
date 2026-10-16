package com.example.listadelacompra.domain.model

/** The app's colors; each one has a light and a dark version, picked by [ThemeMode]. */
enum class ThemePalette {
    MARKET,
    CITRUS,
    TIDE,
    PLUM,
    SLATE,
    NIGHT;

    companion object {
        val DEFAULT = NIGHT
    }
}
