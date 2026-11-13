package com.musx.player.data.model

enum class SortField(val displayName: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    DATE_ADDED("Recently Added"),
    DURATION("Duration")
}

data class SortOrder(
    val field: SortField = SortField.TITLE,
    val ascending: Boolean = true
)
