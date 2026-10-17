package com.example.listadelacompra.domain.model

/** A language the app is translated to; [tag] is its language tag. Unknown tags fall back to Spanish. */
enum class AppLanguage(val tag: String) {
    SPANISH("es"),
    ENGLISH("en");

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: SPANISH
    }
}
