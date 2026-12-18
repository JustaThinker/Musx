package com.musx.player.data.model

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class PlayerStyle(val displayName: String, val description: String) {
    MUSX("Musx Player", "The original Musx player layout"),
    APPLE("Apple Styled", "Full artwork player inspired by BitChord")
}
