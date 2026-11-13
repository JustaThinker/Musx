package com.musx.player.data.model

import androidx.compose.ui.graphics.Color

enum class ThemeMode(val displayName: String) {
    SYSTEM("System Default"),
    DARK("Dark Noir"),
    LIGHT("Pure Light")
}

enum class FontOption(val displayName: String) {
    MUSX_DEFAULT("Musx Default"),
    SANS_FLEX("Sans Flex"),
    GOOGLE_SANS("Google Sans"),
    MONOSPACE("Monospace"),
    SYSTEM("System Default")
}

enum class PlayerStyle(val displayName: String, val description: String) {
    MUSX("Musx Player", "The original Musx player layout"),
    APPLE("Apple Styled", "Full artwork player inspired by BitChord")
}

enum class AccentColor(
    val displayName: String,
    val primary: Color,
    val container: Color,
    val onPrimary: Color = Color.White
) {
    RED(
        displayName = "Apple Red",
        primary = Color(0xFFFA2D48),
        container = Color(0x33FA2D48),
        onPrimary = Color.White
    ),
    AMBER(
        displayName = "Electric Amber",
        primary = Color(0xFFFFB300),
        container = Color(0x33FFB300),
        onPrimary = Color(0xFF1E1400)
    ),
    EMERALD(
        displayName = "Neon Emerald",
        primary = Color(0xFF00E676),
        container = Color(0x3300E676),
        onPrimary = Color(0xFF00220E)
    ),
    VIOLET(
        displayName = "Cyber Violet",
        primary = Color(0xFFA855F7),
        container = Color(0x33A855F7),
        onPrimary = Color.White
    ),
    AZURE(
        displayName = "Ocean Azure",
        primary = Color(0xFF00B4D8),
        container = Color(0x3300B4D8),
        onPrimary = Color.White
    ),
    MINT(
        displayName = "Nordic Mint",
        primary = Color(0xFF2DD4BF),
        container = Color(0x332DD4BF),
        onPrimary = Color(0xFF00231E)
    )
}
