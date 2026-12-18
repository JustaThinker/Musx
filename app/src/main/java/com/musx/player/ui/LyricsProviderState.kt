package com.musx.player.ui

import com.musx.player.data.lyrics.LyricsSource

enum class ProviderStatus { IDLE, RUNNING, MISS, FOUND, FAILED }

data class ProviderState(
    val source: LyricsSource,
    val status: ProviderStatus = ProviderStatus.IDLE,
    val wordSynced: Boolean = false,
)
