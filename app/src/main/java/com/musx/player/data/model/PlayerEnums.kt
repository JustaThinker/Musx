package com.musx.player.data.model

enum class OutputPcmMode(val label: String) {
    PCM_16("16-bit PCM"),
    FLOAT_32("32-bit float"),
}

enum class DownloadQuality(
    val maxKbps: Int,
    val label: String,
    val detail: String,
    val perTrack: String,
    val keepsLossless: Boolean,
) {
    STANDARD(128, "Standard", "~128 kbps Opus · fits more on device", "~4 MB", false),
    HIGH(Int.MAX_VALUE, "High", "Best audio on offer", "~8 MB", false),
    LOSSLESS(Int.MAX_VALUE, "Lossless", "Bit-exact if source available", "~35 MB", true),
}
