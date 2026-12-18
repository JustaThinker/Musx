package com.musx.player.ui.screen

import android.annotation.SuppressLint
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

private const val SPOTIFY_LOGIN_URL = "https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F"
private val spotifyDomains = listOf("spotify.com", "scdn.co", "google.com", "gstatic.com", "facebook.com", "apple.com")
private fun allowedSpotifyUrl(uri: Uri): Boolean = uri.scheme == "https" && spotifyDomains.any { uri.host == it || uri.host?.endsWith(".$it") == true }

/** BitChord's in-app Spotify login, capturing only the open.spotify.com sp_dc session cookie. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SpotifyLoginScreen(
    onConnected: (String) -> Unit,
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    AndroidView(modifier = modifier.fillMaxSize(), factory = { context ->
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.userAgentString = settings.userAgentString.replace("; wv", "").replace(Regex("Version/\\d+(\\.\\d+)*\\s*"), "").replace("  ", " ").trim()
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            var sent = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = !allowedSpotifyUrl(request.url)
                override fun onPageFinished(view: WebView, url: String?) {
                    canGoBack = view.canGoBack()
                    if (sent || url?.startsWith("https://open.spotify.com") != true) return
                    val cookie = CookieManager.getInstance().getCookie("https://open.spotify.com").orEmpty()
                        .split(';').map(String::trim).firstOrNull { it.startsWith("sp_dc=") }?.substringAfter('=')?.takeIf(String::isNotBlank) ?: return
                    sent = true
                    view.visibility = android.view.View.GONE
                    onConnected(cookie)
                }
            }
            webView = this
            loadUrl(SPOTIFY_LOGIN_URL)
        }
    }, onRelease = { it.destroy() })
    BackHandler(enabled = true) {
        if (canGoBack) {
            webView?.goBack()
        } else {
            onClose()
        }
    }
}
