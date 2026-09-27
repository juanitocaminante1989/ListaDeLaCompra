package com.example.listadelacompra.data.local

/**
 * The per-app language as the platform itself stores it (Android per-app locales, iOS
 * `AppleLanguages`), so the app never keeps a second copy that could get out of sync.
 */
interface AppLocaleStore {
    /** Tag of the language chosen for the app (e.g. "es"), or null if it follows the system. */
    fun getLanguageTag(): String?
    fun setLanguageTag(tag: String)
}
