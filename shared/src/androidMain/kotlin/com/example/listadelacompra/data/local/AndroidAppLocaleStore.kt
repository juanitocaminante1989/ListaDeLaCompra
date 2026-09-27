package com.example.listadelacompra.data.local

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/** Uses the androidx per-app language API, which persists the choice itself and recreates the activity. */
class AndroidAppLocaleStore : AppLocaleStore {
    override fun getLanguageTag(): String? =
        AppCompatDelegate.getApplicationLocales().toLanguageTags().ifBlank { null }

    override fun setLanguageTag(tag: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }
}
