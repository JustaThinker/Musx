package com.musx.player.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.musx.player.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.Call
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

@Immutable
data class UpdateInfo(
    val version: String,
    val tag: String,
    val notes: String,
    val apkUrl: String,
    val sizeBytes: Long,
    val expectedSha256: String? = null,
)

private const val UPDATES_DIR = "updates"
private val HEX_SHA256_REGEX = Regex("""(?i)\bsha[-_ ]?256\b[:\s`]*([0-9a-f]{64})\b""")
private val ALLOWED_GITHUB_HOSTS = setOf(
    "github.com",
    "api.github.com",
    "objects.githubusercontent.com",
    "release-assets.githubusercontent.com",
)

private val updaterHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addNetworkInterceptor { chain ->
            val request = chain.request()
            if (!request.url.isHttps) {
                throw IOException("Blocked non-HTTPS update request: ${request.url.host}")
            }
            chain.proceed(request)
        }
        .build()
}

internal class ReleaseCheckException(val userMessage: String) : IOException(userMessage)

/**
 * Checks GitHub Releases for newer APKs, downloads with live progress and integrity checks,
 * and launches the Android package installer via [FileProvider].
 */
@Stable
class UpdateState(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val githubRepo: String = BuildConfig.GITHUB_REPO,
) {
    var info by mutableStateOf<UpdateInfo?>(null)
        private set
    var visible by mutableStateOf(false)
        private set
    var checking by mutableStateOf(false)
        private set
    var downloading by mutableStateOf(false)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var downloaded by mutableStateOf<File?>(null)
        private set
    var statusMessage by mutableStateOf<String?>(null)
        private set
    var statusIsError by mutableStateOf(false)
        private set

    private var downloadedTag: String? = null
    private var downloadJob: Job? = null
    @Volatile
    private var activeDownloadCall: Call? = null

    fun check(manual: Boolean = false) {
        if (checking) return
        checking = true
        if (manual) {
            statusMessage = null
            statusIsError = false
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { fetchLatestRelease() }
            }
            checking = false
            result.fold(
                onSuccess = { latest ->
                    if (latest != null && isNewerVersion(latest.version, BuildConfig.VERSION_NAME)) {
                        if (downloadedTag != latest.tag) {
                            downloaded = null
                            downloadedTag = null
                        }
                        info = latest
                        error = null
                        statusIsError = false
                        statusMessage = "Update v${latest.version} is ready to download."
                        visible = true
                    } else if (manual) {
                        statusIsError = false
                        statusMessage = if (latest == null) {
                            "No downloadable APK release found yet."
                        } else {
                            "You're on the latest version (v${BuildConfig.VERSION_NAME})."
                        }
                    }
                },
                onFailure = { err ->
                    if (manual) {
                        statusIsError = true
                        statusMessage = (err as? ReleaseCheckException)?.userMessage
                            ?: "Couldn't check for updates. Check your connection."
                    }
                },
            )
        }
    }

    fun show() {
        if (info != null) {
            error = null
            visible = true
        }
    }

    fun dismiss() {
        if (!downloading) visible = false
    }

    fun clearStatusMessage() {
        statusMessage = null
        statusIsError = false
    }

    fun hasReadyDownload(): Boolean {
        val current = info ?: return false
        val file = downloaded ?: return false
        return downloadedTag == current.tag && file.exists() && file.length() > 0L
    }

    fun downloadOrInstall(context: Context = appContext) {
        if (hasReadyDownload()) {
            install(context)
        } else {
            download(context)
        }
    }

    fun download(context: Context = appContext) {
        val update = info ?: return
        if (downloading) return
        downloading = true
        error = null
        progress = 0f
        downloaded = null
        downloadedTag = null

        downloadJob = scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching { downloadApk(update) { p -> progress = p } }
            }
            activeDownloadCall = null
            downloading = false
            downloadJob = null
            outcome.fold(
                onSuccess = { file ->
                    downloaded = file
                    downloadedTag = update.tag
                    install(context)
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    error = err.message?.takeIf { it.isNotBlank() }
                        ?: "Download failed. Check your connection and try again."
                },
            )
        }
    }

    fun cancelDownload() {
        activeDownloadCall?.cancel()
        activeDownloadCall = null
        downloadJob?.cancel()
        downloadJob = null
        downloading = false
        progress = 0f
        runCatching {
            File(appContext.cacheDir, "$UPDATES_DIR/Musx-update.apk.part").delete()
        }
    }

    fun install(context: Context = appContext) {
        val current = info ?: return
        val file = downloaded?.takeIf { downloadedTag == current.tag && it.exists() && it.length() > 0L }
        if (file == null) {
            downloaded = null
            downloadedTag = null
            error = "Update file is no longer cached. Tap Update to download again."
            return
        }

        if (!isArchiveSignatureCompatible(context, file)) {
            downloaded = null
            downloadedTag = null
            file.delete()
            error = "Update signature doesn't match this installation."
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            error = "Allow installs from Musx in Settings, then tap Install."
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            return
        }

        error = null
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            error = "Couldn't open the package installer. Try again."
        }
    }

    private fun fetchLatestRelease(): UpdateInfo? {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$githubRepo/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Musx/${BuildConfig.VERSION_NAME}")
            .build()
        updaterHttpClient.newCall(request).execute().use { response ->
            when (response.code) {
                404 -> throw ReleaseCheckException("No GitHub release published yet.")
                403, 429 -> throw ReleaseCheckException("GitHub rate limit reached. Try again later.")
            }
            if (!response.isSuccessful) {
                throw ReleaseCheckException("Update check failed (HTTP ${response.code}).")
            }
            val payload = response.body.string()
            return parseLatestReleaseJson(payload)
        }
    }

    private suspend fun downloadApk(
        update: UpdateInfo,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        if (!isAllowedUpdateDownloadUrl(update.apkUrl)) {
            error("Blocked untrusted update download host.")
        }
        val dir = File(appContext.cacheDir, UPDATES_DIR).apply { mkdirs() }
        // Keep only the current release file in the cache folder.
        dir.listFiles()?.forEach { existing ->
            if (existing.isFile) existing.delete()
        }
        val partFile = File(dir, "Musx-update.apk.part")
        val safeTag = update.tag.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "latest" }
        val finalFile = File(dir, "Musx-$safeTag.apk")

        val request = Request.Builder()
            .url(update.apkUrl)
            .header("User-Agent", "Musx/${BuildConfig.VERSION_NAME}")
            .build()
        val call = updaterHttpClient.newCall(request)
        activeDownloadCall = call

        try {
            call.execute().use { response ->
                if (!response.isSuccessful) error("Download failed (HTTP ${response.code}).")
                val body = response.body
                val total = body.contentLength().takeIf { it > 0L } ?: update.sizeBytes
                body.byteStream().use { input ->
                    partFile.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var read: Int
                        var done = 0L
                        var lastTick = 0L
                        while (input.read(buffer).also { read = it } > 0) {
                            coroutineContext.ensureActive()
                            output.write(buffer, 0, read)
                            done += read
                            if (total > 0L) {
                                val p = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                val now = System.currentTimeMillis()
                                if (now - lastTick > 80L || p >= 1f) {
                                    lastTick = now
                                    withContext(Dispatchers.Main) { onProgress(p) }
                                }
                            }
                        }
                    }
                }
            }

            if (!verifyDownloadedApk(partFile, update.sizeBytes, update.expectedSha256)) {
                partFile.delete()
                error("Downloaded update failed verification.")
            }
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }
            finalFile
        } catch (t: Throwable) {
            partFile.delete()
            throw t
        }
    }
}

private fun JsonObject.primitiveOrNull(key: String) =
    (this[key] as? kotlinx.serialization.json.JsonPrimitive)

internal fun parseLatestReleaseJson(jsonText: String): UpdateInfo? {
    val root = runCatching { Json.parseToJsonElement(jsonText) as? JsonObject }.getOrNull() ?: return null
    val isDraft = root.primitiveOrNull("draft")?.booleanOrNull == true
    val isPrerelease = root.primitiveOrNull("prerelease")?.booleanOrNull == true
    if (isDraft || isPrerelease) return null

    val tag = root.primitiveOrNull("tag_name")?.contentOrNull?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val version = tag.removePrefix("v").removePrefix("V").trim()
    if (version.isBlank()) return null

    val assets = root["assets"] as? JsonArray ?: return null
    var chosenUrl: String? = null
    var chosenSize = 0L
    var chosenSha256: String? = null
    var chosenPriority = Int.MIN_VALUE

    for (element in assets) {
        val asset = element as? JsonObject ?: continue
        val name = asset.primitiveOrNull("name")?.contentOrNull?.trim().orEmpty()
        if (!name.endsWith(".apk", ignoreCase = true)) continue
        val url = asset.primitiveOrNull("browser_download_url")?.contentOrNull?.trim().orEmpty()
        if (!isAllowedUpdateDownloadUrl(url)) continue

        val lower = name.lowercase(Locale.US)
        val priority = when {
            lower == "musx.apk" -> 100
            lower.contains("musx") && !lower.contains("debug") -> 80
            !lower.contains("debug") -> 50
            else -> 10
        }
        if (chosenUrl == null || priority > chosenPriority) {
            chosenUrl = url
            chosenSize = (asset.primitiveOrNull("size")?.longOrNull ?: 0L).coerceAtLeast(0L)
            chosenSha256 = parseSha256Digest(asset.primitiveOrNull("digest")?.contentOrNull)
            chosenPriority = priority
        }
    }

    val apkUrl = chosenUrl ?: return null
    val notes = root.primitiveOrNull("body")?.contentOrNull.orEmpty()
    val bodySha256 = chosenSha256 ?: extractSha256FromReleaseBody(notes)
    return UpdateInfo(
        version = version,
        tag = tag,
        notes = notes,
        apkUrl = apkUrl,
        sizeBytes = chosenSize,
        expectedSha256 = bodySha256,
    )
}

internal fun isAllowedUpdateDownloadUrl(url: String): Boolean {
    val parsed = url.toHttpUrlOrNull() ?: return false
    if (!parsed.isHttps) return false
    val host = parsed.host.lowercase(Locale.US)
    return host in ALLOWED_GITHUB_HOSTS ||
        host.endsWith(".githubusercontent.com") ||
        host.endsWith(".github.com")
}

internal fun parseSha256Digest(raw: String?): String? {
    val clean = raw?.trim()?.removePrefix("sha256:")?.trim()?.lowercase(Locale.US) ?: return null
    return clean.takeIf { it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'a'..'f' } }
}

internal fun extractSha256FromReleaseBody(notes: String): String? =
    HEX_SHA256_REGEX.find(notes)?.groupValues?.getOrNull(1)?.lowercase(Locale.US)

internal fun verifyDownloadedApk(
    file: File,
    expectedSizeBytes: Long,
    expectedSha256: String?,
): Boolean {
    if (!file.exists() || !file.isFile) return false
    val length = file.length()
    if (length <= 4L) return false
    if (expectedSizeBytes > 0L && length != expectedSizeBytes) return false

    val header = ByteArray(4)
    val readCount = runCatching {
        file.inputStream().use { it.read(header) }
    }.getOrDefault(-1)
    // Valid APKs are ZIP containers beginning with local file header signature PK\x03\x04.
    if (readCount < 4 ||
        header[0] != 0x50.toByte() ||
        header[1] != 0x4B.toByte() ||
        header[2] != 0x03.toByte() ||
        header[3] != 0x04.toByte()
    ) {
        return false
    }

    if (!expectedSha256.isNullOrBlank()) {
        val actual = computeFileSha256(file) ?: return false
        if (!actual.equals(expectedSha256, ignoreCase = true)) return false
    }
    return true
}

internal fun computeFileSha256(file: File): String? = runCatching {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(32 * 1024)
    file.inputStream().use { input ->
        var n: Int
        while (input.read(buffer).also { n = it } > 0) {
            digest.update(buffer, 0, n)
        }
    }
    digest.digest().joinToString("") { "%02x".format(it) }
}.getOrNull()

private fun isArchiveSignatureCompatible(context: Context, apkFile: File): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return true
    val pm = context.packageManager
    val archiveInfo = runCatching {
        @Suppress("DEPRECATION")
        pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
    }.getOrNull() ?: return true

    // Allow side-by-side install when testing a release APK from a `.debug` build.
    if (archiveInfo.packageName != context.packageName) return true

    val installedInfo: PackageInfo = runCatching {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    }.getOrNull() ?: return true

    val installedSigners = installedInfo.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet()
    val archiveSigners = archiveInfo.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet()
    if (installedSigners.isNullOrEmpty() || archiveSigners.isNullOrEmpty()) return true
    return installedSigners.intersect(archiveSigners).isNotEmpty()
}

/**
 * Compares dot-separated semantic versions while respecting pre-release suffixes
 * (`1.2.0` > `1.2.0-beta1` and `1.2.0-rc2` > `1.2.0-rc1`).
 */
internal fun isNewerVersion(remote: String, current: String): Boolean {
    fun splitVersion(raw: String): Pair<List<Int>, String?> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('+')
            .removeSuffix(".debug")
        val core = cleaned.substringBefore('-')
        val pre = cleaned.substringAfter('-', "").takeIf { it.isNotBlank() }?.lowercase(Locale.US)
        val nums = core.split('.').map { it.toIntOrNull() ?: 0 }
        return nums to pre
    }

    val (rNums, rPre) = splitVersion(remote)
    val (cNums, cPre) = splitVersion(current)
    for (i in 0 until maxOf(rNums.size, cNums.size)) {
        val a = rNums.getOrElse(i) { 0 }
        val b = cNums.getOrElse(i) { 0 }
        if (a != b) return a > b
    }
    return when {
        rPre == null && cPre != null -> true
        rPre != null && cPre == null -> false
        rPre != null && cPre != null -> rPre > cPre
        else -> false
    }
}
