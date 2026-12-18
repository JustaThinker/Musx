package com.musx.player.ui.screen

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musx.player.R
import androidx.compose.ui.viewinterop.AndroidView
import com.musx.player.data.model.isValidYouTubeSessionCookie
import com.musx.player.data.repository.BrowserCookieSessions
import com.musx.player.data.repository.YouTubeAuthVerifier
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconCheck
import com.musx.player.ui.component.MusxIconClose
import com.musx.player.ui.theme.MusxIdentity
import com.musx.player.ui.theme.MusxTheme
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.json.JSONTokener

private const val MUSIC_ORIGIN = "https://music.youtube.com"
private const val LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?ltmpl=music&service=youtube&prompt=select_account&continue=https%3A%2F%2Fmusic.youtube.com%2F"

// Standard clean Chrome mobile UA tested across BitChord TV and Android clients for Google login compatibility
private const val COMPAT_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

private val YOUTUBE_YTCFG_PROBE = """
(function(){try{if(!window.ytcfg||!window.ytcfg.get)return null;var get=function(k){var v=window.ytcfg.get(k);return v===undefined||v===null||v===''?null:String(v)};return {loggedIn:String(!!window.ytcfg.get('LOGGED_IN')),pageId:get('DELEGATED_SESSION_ID'),dataSyncId:get('DATASYNC_ID'),authUser:get('SESSION_INDEX'),visitorData:get('VISITOR_DATA'),clientVersion:get('INNERTUBE_CLIENT_VERSION')}}catch(e){return null}})()
""".trimIndent()

private fun resolveYouTubeCookies(): String {
    val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return ""
    val music = cm.getCookie(MUSIC_ORIGIN).orEmpty()
    if (isValidYouTubeSessionCookie(music)) return music
    val yt = cm.getCookie("https://www.youtube.com").orEmpty()
    if (isValidYouTubeSessionCookie(yt)) return yt
    val ytRoot = cm.getCookie("https://youtube.com").orEmpty()
    if (isValidYouTubeSessionCookie(ytRoot)) return ytRoot

    val list = listOf(
        music,
        yt,
        ytRoot,
        cm.getCookie("https://accounts.google.com").orEmpty(),
        cm.getCookie("https://google.com").orEmpty()
    ).filter { it.isNotBlank() }
    val map = LinkedHashMap<String, String>()
    list.forEach { jar ->
        jar.split(';').forEach { entry ->
            val k = entry.substringBefore('=').trim()
            val v = entry.substringAfter('=', "").trim()
            if (k.isNotEmpty() && v.isNotEmpty()) {
                map[k] = v
            }
        }
    }
    return map.entries.joinToString("; ") { "${it.key}=${it.value}" }
}

/**
 * BitChord's explicit profile confirmation flow. It never saves on redirect alone.
 *
 * Chrome: a quiet header (close, title, what this does), an aurora hairline that
 * only pulses while the page is still loading, the WebView as the content area,
 * and a footer that owns the single decision — confirm this profile — with the
 * two escape hatches (wipe the Google session, paste a cookie) demoted to
 * secondary actions.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeLoginScreen(
    onClose: () -> Unit,
    onSignedIn: (name: String, email: String, handle: String, avatar: String, cookie: String, visitorData: String, dataSyncId: String, pageId: String?, authUser: String?) -> Unit,
    initialCookie: String? = null,
) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canCapture by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var pageLoading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showManualCookieDialog by remember { mutableStateOf(false) }
    var manualCookieText by remember { mutableStateOf("") }
    var manualNameText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val colors = MusxTheme.colors
    val freshLogin = initialCookie == null

    BackHandler(enabled = true) {
        if (canGoBack) {
            webView?.goBack()
        } else {
            onClose()
        }
    }

    // Capture is deliberately two-step: read the cookie, ask YouTube who it belongs
    // to, and only then hand the identity back. No save on redirect alone.
    val captureProfile = {
        val view = webView
        if (view != null) {
            val cookie = resolveYouTubeCookies()
            if (!isValidYouTubeSessionCookie(cookie)) {
                error = context.getString(R.string.youtube_sign_in_not_finished_message)
            } else {
                busy = true
                error = null
                CookieManager.getInstance().flush()
                view.evaluateJavascript(YOUTUBE_YTCFG_PROBE) { raw ->
                    busy = false
                    val clean = if (raw != null && raw.startsWith("\"") && raw.endsWith("\"") && raw.length > 2) {
                        runCatching { JSONTokener(raw).nextValue().toString() }.getOrDefault(raw)
                    } else raw ?: "null"
                    val config = runCatching { JSONObject(clean) }.getOrNull()
                    val pageId = config?.optString("pageId")?.ifBlank { null }
                    val rawSync = config?.optString("dataSyncId").orEmpty()
                    val dataSync = (pageId ?: rawSync.substringAfter("||", rawSync)).takeIf(String::isNotBlank)
                    val authUser = config?.optString("authUser")?.ifBlank { null }
                    val visitorData = config?.optString("visitorData").orEmpty()
                    val clientVersion = config?.optString("clientVersion").orEmpty()

                    scope.launch {
                        val identity = YouTubeAuthVerifier.verify(cookie, visitorData, clientVersion, dataSync.orEmpty(), pageId, authUser)
                        onSignedIn(
                            identity.name.ifBlank { "YouTube Account" },
                            identity.email,
                            "",
                            identity.avatarUrl,
                            cookie,
                            visitorData,
                            dataSync.orEmpty(),
                            pageId,
                            authUser
                        )
                    }
                }
            }
        }
    }

    val statusText = when {
        busy -> stringResource(R.string.youtube_checking)
        canCapture -> stringResource(R.string.youtube_login_status_ready)
        pageLoading -> stringResource(R.string.youtube_login_status_loading)
        else -> stringResource(R.string.youtube_login_status_waiting)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
    ) {
        // ── Header ────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MusxIconButton(
                onClick = onClose,
                size = 36.dp,
                backgroundColor = colors.surfaceVariant,
                contentDescription = stringResource(R.string.action_close)
            ) {
                MusxIconClose(tint = colors.textPrimary, size = 15.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (freshLogin) R.string.youtube_sign_in_title else R.string.youtube_choose_profile),
                    style = MusxTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(if (freshLogin) R.string.youtube_login_subtitle else R.string.youtube_login_subtitle_switch),
                    style = MusxTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        // Aurora marks "still working"; once the page settles it collapses to a
        // plain divider so the screen is monochrome again.
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    if (pageLoading || busy) MusxIdentity.aurora
                    else Brush.horizontalGradient(listOf(colors.divider, colors.divider))
                )
        )

        // ── WebView ───────────────────────────────────────────────────────
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(colors.surface)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        if (initialCookie == null) {
                            // Cache/history are cosmetic; Google cookies are deliberately kept so a
                            // returning user lands on the account chooser instead of a password form.
                            clearCache(true)
                            clearHistory()
                            clearFormData()
                        } else {
                            BrowserCookieSessions.installGoogleCookies(initialCookie)
                        }

                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        // Standard clean Chrome mobile UA so Google OAuth does not throw 500 Backend Error
                        settings.userAgentString = COMPAT_USER_AGENT

                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                pageLoading = true
                                canGoBack = view.canGoBack()
                            }

                            override fun onPageFinished(view: WebView, url: String?) {
                                pageLoading = false
                                canGoBack = view.canGoBack()
                                val cookies = resolveYouTubeCookies()
                                canCapture = (url?.contains("music.youtube.com") == true) || isValidYouTubeSessionCookie(cookies)
                            }
                        }
                        webView = this
                        loadUrl(if (initialCookie == null) LOGIN_URL else "$MUSIC_ORIGIN/")
                    }
                },
                onRelease = { it.stopLoading(); it.destroy(); webView = null }
            )
        }

        // ── Footer ────────────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            error?.let { message ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MusxTheme.shapes.sm)
                        .background(colors.accentContainer)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.error)
                    )
                    Text(
                        text = message,
                        style = MusxTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canCapture) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MusxIdentity.aurora)
                    )
                } else {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.textTertiary)
                    )
                }
                Text(
                    text = statusText,
                    style = MusxTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val checkMark: (@Composable () -> Unit)? = if (canCapture && !busy) {
                { MusxIconCheck(tint = colors.onAccent, size = 15.dp) }
            } else null
            MusxButton(
                text = stringResource(if (busy) R.string.youtube_checking else R.string.youtube_use_profile),
                onClick = { captureProfile() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                variant = MusxButtonVariant.FILLED,
                enabled = canCapture && !busy,
                icon = checkMark
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (freshLogin) {
                    // Keeps the WebView's Google session so the account chooser can list it.
                    // Only an explicit tap wipes the jar and forces a password prompt.
                    MusxButton(
                        text = stringResource(R.string.account_switch),
                        onClick = {
                            error = null
                            BrowserCookieSessions.clearGoogleCookies()
                            webView?.loadUrl(LOGIN_URL)
                            pageLoading = true
                            canCapture = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        variant = MusxButtonVariant.OUTLINED
                    )
                }
                MusxButton(
                    text = stringResource(R.string.youtube_cookie_paste),
                    onClick = { showManualCookieDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    variant = MusxButtonVariant.OUTLINED
                )
            }
        }
    }

    if (showManualCookieDialog) {
        AlertDialog(
            onDismissRequest = { showManualCookieDialog = false },
            shape = MusxTheme.shapes.xl,
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text(stringResource(R.string.youtube_cookie_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.youtube_manual_cookie_description),
                        style = MusxTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = manualNameText,
                        onValueChange = { manualNameText = it },
                        label = { Text(stringResource(R.string.youtube_cookie_account_name)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = manualCookieText,
                        onValueChange = { manualCookieText = it },
                        label = { Text(stringResource(R.string.youtube_cookie_session_with_sapisid)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = isValidYouTubeSessionCookie(manualCookieText),
                    onClick = {
                        val cleanCookie = manualCookieText.trim()
                        val givenName = manualNameText.trim().ifBlank { context.getString(R.string.account_youtube) }
                        showManualCookieDialog = false
                        scope.launch {
                            val identity = YouTubeAuthVerifier.verify(cleanCookie, "", "", "", null, null)
                            onSignedIn(
                                identity.name.ifBlank { givenName },
                                identity.email,
                                "",
                                identity.avatarUrl,
                                cleanCookie,
                                "",
                                "",
                                null,
                                null
                            )
                        }
                    }
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showManualCookieDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}
