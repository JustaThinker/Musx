package com.musx.player.data.model

/**
 * A YouTube personal identity or brand channel available under an authenticated session.
 *
 * @param pageId `X-Goog-PageId`. Null for the account's own personal channel.
 * @param dataSyncId `context.user.onBehalfOfUser`, taken from the switcher's `datasyncIdToken`.
 * @param activeOnWeb Whether YouTube's switcher marks this as active on the web session.
 */
data class AccountChannel(
    val name: String,
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
    val pageId: String? = null,
    val dataSyncId: String? = null,
    val activeOnWeb: Boolean = false
) {
    /** Stable identifier across refetches. */
    val key: String get() = pageId ?: dataSyncId ?: name
}
