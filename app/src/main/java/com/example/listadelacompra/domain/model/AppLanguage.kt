package com.example.listadelacompra.domain.model

enum class AppLanguage(val tag: String) {
    SPANISH("es"),
    ENGLISH("en");

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: SPANISH
    }
}
