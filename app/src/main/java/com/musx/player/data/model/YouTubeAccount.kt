package com.musx.player.data.model

import androidx.compose.runtime.Immutable

/** A YouTube Music web session saved for account switching, matching SonicSpace's fields. */
@Immutable
data class YouTubeAccount(
    val name: String,
    val email: String,
    val channelHandle: String,
    val cookie: String,
    val visitorData: String,
    val dataSyncId: String,
    val avatarUrl: String,
    val pageId: String? = null,
    val authUser: String? = null
)

/** Matches SonicSpace's advanced-login requirement for an authenticated SAPISID session. */
fun isValidYouTubeSessionCookie(cookie: String): Boolean =
    cookie.split(';').any { part ->
        val name = part.substringBefore('=', "").trim()
        val value = part.substringAfter('=', "").trim()
        name in setOf("SAPISID", "__Secure-3PAPISID", "__Secure-1PAPISID") && value.isNotEmpty()
    }

/**
 * Value accepted by Innertube as `context.user.onBehalfOfUser`.
 * YouTube commonly exposes `DATASYNC_ID` as `account||delegated`; the second
 * half is the active identity, while plain accounts can leave it empty.
 */
fun normalizeDataSyncId(raw: String?): String? {
    val value = raw?.takeIf { it.isNotBlank() } ?: return null
    if (!value.contains("||")) return value
    return value.substringAfter("||").takeIf { it.isNotBlank() }
        ?: value.substringBefore("||").takeIf { it.isNotBlank() }
}
