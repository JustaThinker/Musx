package com.musx.player.data.sources

import android.content.Context
import android.content.SharedPreferences
import com.musx.player.data.model.RemoteSource
import com.musx.player.data.model.RemoteFolderListing
import com.musx.player.data.smb.SmbAuth
import com.musx.player.data.smb.SmbRepository
import com.musx.player.data.webdav.WebDavAuth
import com.musx.player.data.webdav.WebDavRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Credentials for the three remote libraries, and the one place they are
 * published from.
 *
 * The repositories read [SmbAuth] / [WebDavAuth] rather than storage, so this
 * object exists to be the single writer: every edit lands in
 * SharedPreferences, is republished into those holders, and pushes a new
 * [StateFlow] value so a screen redraws without re-reading the disk.
 *
 * A process-wide object rather than a graph member because `PlaybackService`
 * opens its data sources itself — it needs the same live credentials the
 * settings screen wrote, without a Context to hand.
 */
object RemoteSources {

    private const val PREFS = "musx_remote_sources"

    private const val KEY_SMB_HOST = "smb_host"
    private const val KEY_SMB_SHARE = "smb_share"
    private const val KEY_SMB_BASE = "smb_base"
    private const val KEY_SMB_USER = "smb_user"
    private const val KEY_SMB_PASS = "smb_pass"

    private const val KEY_DAV_URL = "webdav_url"
    private const val KEY_DAV_USER = "webdav_user"
    private const val KEY_DAV_PASS = "webdav_pass"
    private const val KEY_DAV_SELF_SIGNED = "webdav_self_signed"

    data class SmbSettings(
        val host: String = "",
        val share: String = "",
        val basePath: String = "",
        val username: String = "",
        val password: String = "",
    ) {
        val isConfigured: Boolean get() = host.isNotBlank() && share.isNotBlank()
    }

    data class WebDavSettings(
        val url: String = "",
        val username: String = "",
        val password: String = "",
        /** Opt-in trust of an unsigned certificate, for a self-hosted server. */
        val allowSelfSigned: Boolean = false,
    ) {
        val isConfigured: Boolean
            get() = url.isNotBlank() && com.musx.player.data.webdav.WebDavConfig.isConfigured(url)
    }

    private lateinit var prefs: SharedPreferences

    private val _smb = MutableStateFlow(SmbSettings())
    val smb: StateFlow<SmbSettings> = _smb.asStateFlow()

    private val _webdav = MutableStateFlow(WebDavSettings())
    val webdav: StateFlow<WebDavSettings> = _webdav.asStateFlow()

    /** Called once from [com.musx.player.App.onCreate]. Idempotent. */
    fun install(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _smb.value = SmbSettings(
            host = prefs.getString(KEY_SMB_HOST, "").orEmpty(),
            share = prefs.getString(KEY_SMB_SHARE, "").orEmpty(),
            basePath = prefs.getString(KEY_SMB_BASE, "").orEmpty(),
            username = prefs.getString(KEY_SMB_USER, "").orEmpty(),
            password = prefs.getString(KEY_SMB_PASS, "").orEmpty(),
        )
        _webdav.value = WebDavSettings(
            url = prefs.getString(KEY_DAV_URL, "").orEmpty(),
            username = prefs.getString(KEY_DAV_USER, "").orEmpty(),
            password = prefs.getString(KEY_DAV_PASS, "").orEmpty(),
            allowSelfSigned = prefs.getBoolean(KEY_DAV_SELF_SIGNED, false),
        )
        publish()
    }

    fun saveSmb(settings: SmbSettings) {
        _smb.value = settings
        prefs.edit()
            .putString(KEY_SMB_HOST, settings.host)
            .putString(KEY_SMB_SHARE, settings.share)
            .putString(KEY_SMB_BASE, settings.basePath)
            .putString(KEY_SMB_USER, settings.username)
            .putString(KEY_SMB_PASS, settings.password)
            .apply()
        publish()
    }

    fun saveWebDav(settings: WebDavSettings) {
        _webdav.value = settings
        prefs.edit()
            .putString(KEY_DAV_URL, settings.url)
            .putString(KEY_DAV_USER, settings.username)
            .putString(KEY_DAV_PASS, settings.password)
            .putBoolean(KEY_DAV_SELF_SIGNED, settings.allowSelfSigned)
            .apply()
        publish()
    }

    /** True when [source] has enough saved to attempt a listing. */
    fun isConfigured(source: RemoteSource): Boolean = when (source) {
        RemoteSource.SMB -> _smb.value.isConfigured
        RemoteSource.WEBDAV -> _webdav.value.isConfigured
        // JioSaavn needs no account: the public catalogue endpoint answers
        // anonymous searches.
        RemoteSource.JIOSAAVN -> true
    }

    /** Where a browse page starts for [source]: the base folder or server URL. */
    fun rootPath(source: RemoteSource): String = when (source) {
        RemoteSource.SMB -> SmbAuth.basePath
        RemoteSource.WEBDAV -> WebDavAuth.url
        RemoteSource.JIOSAAVN -> ""
    }

    /**
     * One directory of [source].
     *
     * The failure is returned rather than swallowed: "this folder is empty"
     * and "the server refused you" look identical on screen otherwise, and the
     * second one is the answer a user actually needs.
     */
    suspend fun browse(source: RemoteSource, path: String): Result<RemoteFolderListing> = when (source) {
        RemoteSource.SMB -> runCatching { SmbRepository.browse(path) }
        RemoteSource.WEBDAV -> runCatching { WebDavRepository.browse(path) }
        RemoteSource.JIOSAAVN -> Result.success(RemoteFolderListing(emptyList(), emptyList()))
    }

    private fun publish() {
        val smb = _smb.value
        SmbAuth.update(smb.host, smb.share, smb.basePath, smb.username, smb.password)
        val dav = _webdav.value
        WebDavAuth.update(dav.url, dav.username, dav.password, dav.allowSelfSigned)
    }
}
