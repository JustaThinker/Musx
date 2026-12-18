package com.musx.player.data.model

/** Maximum stream bitrate requested from the available YouTube audio renditions. */
enum class AudioQuality(
    val title: String,
    val description: String,
    val maxBitrate: Int?
) {
    AUTO("Automatic", "Use the highest rendition available", null),
    LOW("Low", "Prefer renditions up to 48 kbps", 48_000),
    MEDIUM("Medium", "Best available · ~171 kbps Opus", 171_000),
    NORMAL("Normal", "Prefer renditions up to 128 kbps", 128_000),
    HIGH("High", "Prefer renditions up to 256 kbps", 256_000),
    LOSSLESS("Lossless", "Bit-exact where available", null);

    val label: String get() = title
    val detail: String get() = description
    val maxKbps: Int get() = maxBitrate?.div(1000) ?: Int.MAX_VALUE
}
