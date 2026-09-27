package com.example.listadelacompra.data.local

import platform.Foundation.NSUserDefaults

/**
 * iOS keeps the per-app language in the app's `AppleLanguages` default (the same one the
 * system Settings > App > Language screen writes), and `NSLocale.preferredLanguages` follows it.
 */
class IosAppLocaleStore : AppLocaleStore {
    private val defaults get() = NSUserDefaults.standardUserDefaults

    override fun getLanguageTag(): String? =
        defaults.stringArrayForKey(APPLE_LANGUAGES_KEY)?.firstOrNull() as? String

    override fun setLanguageTag(tag: String) {
        defaults.setObject(listOf(tag), forKey = APPLE_LANGUAGES_KEY)
    }

    private companion object {
        const val APPLE_LANGUAGES_KEY = "AppleLanguages"
    }
}
