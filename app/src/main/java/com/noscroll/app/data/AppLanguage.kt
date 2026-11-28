package com.noscroll.app.data

enum class AppLanguage(val key: String, val label: String) {
    ITALIAN("it", "Italiano"),
    ENGLISH("en", "English"),
    SPANISH("es", "Español"),
    FRENCH("fr", "Français");

    companion object {
        fun fromKey(value: String?): AppLanguage =
            entries.firstOrNull { it.key == value } ?: ITALIAN
    }
}
