package com.musx.player.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.musx.player.BuildConfig
import com.musx.player.data.model.YouTubeAccount
import com.musx.player.data.scrobbling.LastFM
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class LastFmSession(
    val endpoint: String = LastFM.DEFAULT_API_ENDPOINT,
    val apiKey: String = "",
    val apiSecret: String = "",
    val sessionKey: String = "",
    val username: String = "",
) {
    val effectiveApiKey: String get() = apiKey.ifBlank { BuildConfig.LASTFM_API_KEY }
    val effectiveApiSecret: String get() = apiSecret.ifBlank { BuildConfig.LASTFM_API_SECRET }
    val isSignedIn: Boolean
        get() = sessionKey.isNotBlank() && effectiveApiKey.isNotBlank() && effectiveApiSecret.isNotBlank()
}

/** Provider credentials are isolated from ordinary settings and encrypted at rest. */
class AuthStore(
    context: Context,
    private val legacy: SharedPreferences =
        context.getSharedPreferences("musx_auth_legacy", Context.MODE_PRIVATE),
) {
    private val context = context.applicationContext
    private val prefs: SharedPreferences = EncryptedAuthPreferences.open(this.context, "musx_auth", "musx_auth_fallback")

    init {
        listOf(KEY_ACTIVE_YT, KEY_YT_ACCOUNTS).forEach { key ->
            if (!prefs.contains(key) && legacy.contains(key)) {
                prefs.edit().putString(key, legacy.getString(key, null)).apply()
                legacy.edit().remove(key).apply()
            }
        }
    }

    val youtubeAccount: YouTubeAccount? get() =
        readAccount(prefs.getString(KEY_ACTIVE_YT, null)) ?: readAccount(legacy.getString(KEY_ACTIVE_YT, null))

    val youtubeAccounts: List<YouTubeAccount> get() {
        val primary = readAccounts(prefs.getString(KEY_YT_ACCOUNTS, "[]"))
        return if (primary.isNotEmpty()) primary else readAccounts(legacy.getString(KEY_YT_ACCOUNTS, "[]"))
    }

    private val _accounts = MutableStateFlow(youtubeAccounts)

    /** Observable account list, so the account switcher updates without re-reading storage. */
    val accounts: StateFlow<List<YouTubeAccount>> = _accounts.asStateFlow()

    private val _lastFmSession = MutableStateFlow(readLastFmSession())

    /** Observable Last.fm / Libre.fm session stored encrypted in AuthStore. */
    val lastFmSession: StateFlow<LastFmSession?> = _lastFmSession.asStateFlow()

    fun saveYouTubeAccount(account: YouTubeAccount) {
        val accounts = youtubeAccounts.filterNot {
            (account.email.isNotBlank() && it.email.equals(account.email, ignoreCase = true)) ||
            (it.cookie == account.cookie && it.dataSyncId == account.dataSyncId && it.pageId == account.pageId)
        } + account
        val encoded = encode(account)
        val encodedList = JSONArray().apply { accounts.forEach { put(encode(it)) } }.toString()
        prefs.edit().putString(KEY_ACTIVE_YT, encoded).putString(KEY_YT_ACCOUNTS, encodedList).commit()
        legacy.edit().putString(KEY_ACTIVE_YT, encoded).putString(KEY_YT_ACCOUNTS, encodedList).commit()
        _accounts.value = accounts
        BrowserCookieSessions.installGoogleCookies(account.cookie)
    }

    fun selectYouTubeAccount(account: YouTubeAccount) {
        val encoded = encode(account)
        prefs.edit().putString(KEY_ACTIVE_YT, encoded).commit()
        legacy.edit().putString(KEY_ACTIVE_YT, encoded).commit()
        BrowserCookieSessions.installGoogleCookies(account.cookie)
    }

    fun removeYouTubeAccount(account: YouTubeAccount) {
        val accounts = youtubeAccounts.filterNot { it.cookie == account.cookie }
        val next = if (youtubeAccount?.cookie == account.cookie) accounts.firstOrNull() else youtubeAccount
        val encodedList = JSONArray().apply { accounts.forEach { put(encode(it)) } }.toString()
        val edit = prefs.edit().putString(KEY_YT_ACCOUNTS, encodedList)
        val legEdit = legacy.edit().putString(KEY_YT_ACCOUNTS, encodedList)
        if (next == null) {
            edit.remove(KEY_ACTIVE_YT)
            legEdit.remove(KEY_ACTIVE_YT)
        } else {
            val enc = encode(next)
            edit.putString(KEY_ACTIVE_YT, enc)
            legEdit.putString(KEY_ACTIVE_YT, enc)
        }
        edit.commit()
        legEdit.commit()
        _accounts.value = accounts
    }

    fun signOutYouTube() {
        prefs.edit().remove(KEY_ACTIVE_YT).commit()
        legacy.edit().remove(KEY_ACTIVE_YT).commit()
        BrowserCookieSessions.clearGoogleCookies()
    }

    /** Signs out of every provider and forgets all stored accounts. */
    fun clear() {
        prefs.edit()
            .remove(KEY_ACTIVE_YT)
            .remove(KEY_YT_ACCOUNTS)
            .remove(KEY_SPOTIFY_COOKIE)
            .remove(KEY_LASTFM_SESSION)
            .commit()
        legacy.edit()
            .remove(KEY_ACTIVE_YT)
            .remove(KEY_YT_ACCOUNTS)
            .commit()
        _accounts.value = emptyList()
        _lastFmSession.value = null
        LastFM.clearSession()
        BrowserCookieSessions.clearGoogleCookies()
        BrowserCookieSessions.clearSpotifyCookies()
    }
    fun spotifyCookie(): String? = prefs.getString(KEY_SPOTIFY_COOKIE, null)
    fun saveSpotifyCookie(cookie: String) { prefs.edit().putString(KEY_SPOTIFY_COOKIE, cookie).apply() }
    fun signOutSpotify() { prefs.edit().remove(KEY_SPOTIFY_COOKIE).apply(); BrowserCookieSessions.clearSpotifyCookies() }

    fun saveLastFmSession(session: LastFmSession) {
        val encoded = JSONObject().apply {
            put("endpoint", session.endpoint)
            put("apiKey", session.apiKey)
            put("apiSecret", session.apiSecret)
            put("sessionKey", session.sessionKey)
            put("username", session.username)
        }.toString()
        prefs.edit().putString(KEY_LASTFM_SESSION, encoded).commit()
        _lastFmSession.value = session
    }

    fun signOutLastFm() {
        prefs.edit().remove(KEY_LASTFM_SESSION).commit()
        _lastFmSession.value = null
        LastFM.clearSession()
    }

    private fun readLastFmSession(): LastFmSession? {
        val raw = prefs.getString(KEY_LASTFM_SESSION, null) ?: return null
        return runCatching {
            val j = JSONObject(raw)
            LastFmSession(
                endpoint = j.optString("endpoint").ifBlank { LastFM.DEFAULT_API_ENDPOINT },
                apiKey = j.optString("apiKey"),
                apiSecret = j.optString("apiSecret"),
                sessionKey = j.optString("sessionKey"),
                username = j.optString("username"),
            )
        }.getOrNull()
    }

    private fun encode(account: YouTubeAccount) = JSONObject().apply {
        put("name", account.name); put("email", account.email); put("channelHandle", account.channelHandle)
        put("cookie", account.cookie); put("visitorData", account.visitorData); put("dataSyncId", account.dataSyncId); put("avatarUrl", account.avatarUrl); put("pageId", account.pageId); put("authUser", account.authUser)
    }.toString()

    private fun readAccount(raw: String?): YouTubeAccount? = raw?.let {
        runCatching {
            val j = JSONObject(it)
            YouTubeAccount(j.optString("name"), j.optString("email"), j.optString("channelHandle"),
                j.optString("cookie"), j.optString("visitorData"), j.optString("dataSyncId"), j.optString("avatarUrl"), j.optString("pageId").ifBlank { null }, j.optString("authUser").ifBlank { null })
        }.getOrNull()?.takeIf { account -> account.cookie.isNotBlank() }
    }

    private fun readAccounts(raw: String?): List<YouTubeAccount> = runCatching {
        val array = JSONArray(raw ?: "[]")
        (0 until array.length()).mapNotNull { readAccount(array.optString(it)) }
    }.getOrDefault(emptyList())

    private companion object {
        const val KEY_ACTIVE_YT = "key_yt_account"
        const val KEY_YT_ACCOUNTS = "key_yt_accounts"
        const val KEY_SPOTIFY_COOKIE = "spotify_sp_dc"
        const val KEY_LASTFM_SESSION = "lastfm_session"
    }
}

/** Clears only the chosen provider's WebView storage; other providers stay signed in. */
internal object BrowserCookieSessions {
    private val GOOGLE_ORIGINS = listOf(
        "https://music.youtube.com",
        "https://www.youtube.com",
        "https://youtube.com",
        "https://accounts.google.com",
        "https://www.google.com",
        "https://google.com"
    )

    private val YOUTUBE_ORIGINS = listOf(
        "https://music.youtube.com",
        "https://www.youtube.com",
        "https://youtube.com"
    )

    fun clearGoogleCookies() {
        val manager = runCatching { android.webkit.CookieManager.getInstance() }.getOrNull() ?: return
        GOOGLE_ORIGINS.forEach { origin ->
            val host = android.net.Uri.parse(origin).host.orEmpty()
            manager.getCookie(origin).orEmpty().split(';').forEach { entry ->
                val name = entry.substringBefore('=').trim()
                if (name.isNotEmpty()) {
                    val expired = "$name=; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Max-Age=0"
                    manager.setCookie(origin, "$expired; Path=/")
                    manager.setCookie(origin, "$expired; Path=/; Domain=$host")
                    manager.setCookie(origin, "$expired; Path=/; Domain=.$host")
                    manager.setCookie(origin, "$expired; Path=/accounts")
                    manager.setCookie(origin, "$expired; Path=/ServiceLogin")
                }
            }
            runCatching { android.webkit.WebStorage.getInstance().deleteOrigin(origin) }
        }
        runCatching { manager.flush() }
    }

    fun installGoogleCookies(cookieHeader: String) {
        // Only the YouTube origins are replaced; the accounts.google.com session is kept so the
        // next "Add account" still lands on Google's account chooser instead of a password form.
        clearCookies(YOUTUBE_ORIGINS)
        val manager = runCatching { android.webkit.CookieManager.getInstance() }.getOrNull() ?: return
        val entries = cookieHeader.split(';').mapNotNull { entry ->
            val name = entry.substringBefore('=').trim()
            val value = entry.substringAfter('=', "").trim()
            if (name.isEmpty() || value.isEmpty()) null else "$name=$value; Path=/; Secure"
        }
        YOUTUBE_ORIGINS.forEach { origin ->
            entries.forEach { cookie -> manager.setCookie(origin, cookie) }
        }
        runCatching { manager.flush() }
    }

    private fun clearCookies(origins: List<String>) {
        runCatching {
            val manager = android.webkit.CookieManager.getInstance()
            origins.forEach { origin ->
                val host = android.net.Uri.parse(origin).host.orEmpty()
                manager.getCookie(origin).orEmpty().split(';').forEach { entry ->
                    val name = entry.substringBefore('=').trim()
                    if (name.isNotEmpty()) {
                        val expired = "$name=; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Max-Age=0"
                        manager.setCookie(origin, "$expired; Path=/")
                        manager.setCookie(origin, "$expired; Path=/; Domain=.$host")
                    }
                }
                android.webkit.WebStorage.getInstance().deleteOrigin(origin)
            }
            manager.flush()
        }
    }

    fun clearSpotifyCookies() = clearCookies(listOf(
        "https://open.spotify.com", "https://accounts.spotify.com", "https://www.spotify.com", "https://spotify.com"
    ))
}
