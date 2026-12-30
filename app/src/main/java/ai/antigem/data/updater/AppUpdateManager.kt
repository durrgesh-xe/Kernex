package ai.antigem.data.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import ai.antigem.BuildConfig
import ai.antigem.data.local.StorageSpace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import ai.antigem.i18n.L

private const val TAG = "AppUpdateManager"
private const val GITHUB_REPO = "durrgesh-xe/Kernex"
private const val RELEASES_API_URL = "https://api.github.com/repos/$GITHUB_REPO/releases?per_page=5"
private const val DEFAULT_VERSION_URL = "https://raw.githubusercontent.com/$GITHUB_REPO/main/version.json"

// the updater's prefs (UpdateCheckWorker keeps its "last notified" version there too)
private const val UPDATE_PREFS = "app_update_prefs"
private const val KEY_LAST_AUTO_CHECK_MS = "last_auto_check_ms"
private const val KEY_RELEASES_ETAG = "releases_etag"
private const val KEY_RELEASES_CACHE_JSON = "releases_cache_json"
private const val AUTO_CHECK_COOLDOWN_MS = 6L * 60 * 60 * 1000L
// the version_code beta updates were turned on at (on a beta build: the beta's own, kept up to date by offNoticeDue)
private const val KEY_BETA_ON_AT = "beta_updates_on_at"
// the version_code whose "beta updates turned off" notice was shown
private const val KEY_BETA_OFF_NOTICE = "beta_updates_off_notice"
// before: a plain on/off kept for good; read once by offNoticeDue, then removed
private const val KEY_BETA_UPDATES_OLD = "beta_updates"

/**
 * "Get beta updates" (Settings > Updates). It lasts until the next stable release: a beta build always gets betas
 * (the switch can't be turned off there), and a stable build only while it is still the version the switch was turned
 * on at. So installing any newer stable version turns it off by itself, and the user turns it on again to get the
 * betas after it: no one stays on betas only because the switch was once on.
 */
object BetaUpdates {
    private fun prefs(context: Context) = context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        BuildConfig.IS_BETA || prefs(context).getInt(KEY_BETA_ON_AT, -1) == BuildConfig.VERSION_CODE

    /** Only on a stable build (on a beta the switch is locked on). */
    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().apply {
            if (enabled) putInt(KEY_BETA_ON_AT, BuildConfig.VERSION_CODE) else remove(KEY_BETA_ON_AT)
        }.apply()
    }

    /** Beta updates were on for an older version and turned off by themselves when this stable version was installed. */
    fun turnedOffByStable(context: Context): Boolean {
        if (BuildConfig.IS_BETA) return false
        val prefs = prefs(context)
        return prefs.contains(KEY_BETA_ON_AT) && prefs.getInt(KEY_BETA_ON_AT, -1) != BuildConfig.VERSION_CODE
    }

    /**
     * At app start (MainActivity): true on the first start of the stable version that turned beta updates off, so
     * the app tells the user once ([offNoticeShown] after). On a beta it notes the beta, so the next stable one tells.
     */
    fun offNoticeDue(context: Context): Boolean {
        val prefs = prefs(context)
        prefs.edit().apply {
            if (prefs.contains(KEY_BETA_UPDATES_OLD)) {
                if (prefs.getBoolean(KEY_BETA_UPDATES_OLD, false) && !prefs.contains(KEY_BETA_ON_AT)) putInt(KEY_BETA_ON_AT, 0)
                remove(KEY_BETA_UPDATES_OLD)
            }
            if (BuildConfig.IS_BETA) putInt(KEY_BETA_ON_AT, BuildConfig.VERSION_CODE)
        }.apply()
        return turnedOffByStable(context) && prefs.getInt(KEY_BETA_OFF_NOTICE, -1) != BuildConfig.VERSION_CODE
    }

    fun offNoticeShown(context: Context) {
        prefs(context).edit().putInt(KEY_BETA_OFF_NOTICE, BuildConfig.VERSION_CODE).apply()
    }
}

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val currentVersionCode: Int,
    val currentVersionName: String,
    val downloadUrl: String,
    val changelog: List<String>,
    val isCritical: Boolean = false
)

sealed class DownloadState {
    object Idle : DownloadState()
    data class Downloading(val progress: Float, val downloadedBytes: Long, val totalBytes: Long) : DownloadState()
    data class Completed(val file: File) : DownloadState()
    data class Error(val message: String) : DownloadState()
}

class AppUpdateManager(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /**
     * Checks GitHub Releases (both stable releases and CI nightly builds with `kernex-build-<N>.txt`
     * markers and `Kernex-v<ver>_<abi>.apk` assets) on [GITHUB_REPO]. Automatically picks the `arm64-v8a`
     * APK when this install is the ARM64-only build, or the `universal` APK otherwise.
     */
    suspend fun checkForUpdates(
        versionJsonUrl: String = DEFAULT_VERSION_URL,
        forceCheck: Boolean = false
    ): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        if (BuildConfig.DEBUG || versionJsonUrl.isBlank()) return@withContext Result.success(null)
        try {
            val prefs = context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val lastCheck = prefs.getLong(KEY_LAST_AUTO_CHECK_MS, 0L)
            val cachedJson = prefs.getString(KEY_RELEASES_CACHE_JSON, null)
            val savedEtag = prefs.getString(KEY_RELEASES_ETAG, null)

            // Skip network call for automatic checks within the cooldown window and reuse cached metadata
            if (!forceCheck && cachedJson != null && lastCheck > 0L && now - lastCheck < AUTO_CHECK_COOLDOWN_MS) {
                val cachedCandidate = runCatching { pickLatestRelease(JSONArray(cachedJson)) }.getOrNull()
                return@withContext Result.success(toUpdateInfoIfNewer(cachedCandidate))
            }

            val reqBuilder = Request.Builder()
                .url(RELEASES_API_URL)
                .header("User-Agent", "Kernex-Updater/${BuildConfig.VERSION_NAME}")
                .header("Accept", "application/vnd.github+json")
            if (!savedEtag.isNullOrBlank() && !cachedJson.isNullOrBlank()) {
                reqBuilder.header("If-None-Match", savedEtag)
            }
            val apiReq = reqBuilder.build()

            val candidate = httpClient.newCall(apiReq).execute().use { resp ->
                if (resp.code == 304 && !cachedJson.isNullOrBlank()) {
                    prefs.edit().putLong(KEY_LAST_AUTO_CHECK_MS, now).apply()
                    pickLatestRelease(JSONArray(cachedJson))
                } else if (!resp.isSuccessful) {
                    val msg = when (resp.code) {
                        404 -> L.updater.appUpdateManager.versionJsonNotFoundOnGithub
                        403 -> L.updater.appUpdateManager.githubRateLimitExceededOrAccess
                        else -> "Failed to check releases: HTTP ${resp.code} (${resp.message})"
                    }
                    // Fallback cleanly to legacy version.json check on rate-limit / 404
                    return@withContext checkLegacyVersionJson(versionJsonUrl, msg)
                } else {
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) return@withContext Result.success(null)
                    val etag = resp.header("ETag")
                    prefs.edit()
                        .putLong(KEY_LAST_AUTO_CHECK_MS, now)
                        .putString(KEY_RELEASES_CACHE_JSON, body)
                        .apply {
                            if (!etag.isNullOrBlank()) putString(KEY_RELEASES_ETAG, etag)
                        }
                        .apply()
                    pickLatestRelease(JSONArray(body))
                }
            }

            Result.success(toUpdateInfoIfNewer(candidate))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check for updates: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun toUpdateInfoIfNewer(candidate: CandidateRelease?): AppUpdateInfo? {
        return if (candidate != null && candidate.buildNumber > BuildConfig.VERSION_CODE) {
            AppUpdateInfo(
                versionCode = candidate.buildNumber,
                versionName = candidate.versionName,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME,
                downloadUrl = candidate.apkUrl,
                changelog = candidate.changelog,
                isCritical = false
            )
        } else {
            null
        }
    }

    private data class CandidateRelease(
        val buildNumber: Int,
        val versionName: String,
        val apkUrl: String,
        val changelog: List<String>,
        val isPrerelease: Boolean
    )

    private fun pickLatestRelease(releases: JSONArray): CandidateRelease? {
        val markerRegex = Regex("""^kernex-build-(\d+)\.txt$""", RegexOption.IGNORE_CASE)
        val allowPrereleases = BetaUpdates.isEnabled(context)
        val allCandidates = mutableListOf<CandidateRelease>()

        for (i in 0 until releases.length()) {
            val rel = releases.optJSONObject(i) ?: continue
            if (rel.optBoolean("draft", false)) continue

            val isPre = rel.optBoolean("prerelease", false)
            val tag = rel.optString("tag_name", "")
            val title = rel.optString("name", "")
            val assets = rel.optJSONArray("assets") ?: continue

            var markerBuild = 0
            val apkAssets = mutableListOf<Pair<String, String>>() // name to url

            for (j in 0 until assets.length()) {
                val asset = assets.optJSONObject(j) ?: continue
                val name = asset.optString("name", "")
                val url = asset.optString("browser_download_url", "")
                if (name.isBlank() || url.isBlank()) continue

                markerRegex.matchEntire(name)?.let { m ->
                    val parsed = m.groupValues[1].toIntOrNull() ?: 0
                    if (parsed > markerBuild) markerBuild = parsed
                }
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkAssets += name to url
                }
            }

            if (apkAssets.isEmpty()) continue
            val chosenApk = selectMatchingApkUrl(apkAssets) ?: continue

            // Resolve build number from marker file first, then nightly tag, then versionName numeric fallback
            val buildNum = when {
                markerBuild > 0 -> markerBuild
                tag.startsWith("nightly-", ignoreCase = true) -> tag.removePrefix("nightly-").toIntOrNull() ?: 0
                else -> 0
            }
            if (buildNum <= 0) continue

            val cleanVer = (if (title.isNotBlank()) title else tag)
                .trim()
                .removePrefix("v")
                .removePrefix("V")
                .removePrefix("Kernex ")
                .trim()
                .ifBlank { "build-$buildNum" }

            val notes = parseReleaseNotes(rel.optString("body", ""))
            allCandidates += CandidateRelease(
                buildNumber = buildNum,
                versionName = cleanVer,
                apkUrl = chosenApk,
                changelog = notes,
                isPrerelease = isPre
            )
        }

        val hasStable = allCandidates.any { !it.isPrerelease }
        // Follow prereleases (nightly builds) whenever Beta updates / CI nightly build is active, OR when no stable release exists yet
        val eligible = if (allowPrereleases || !hasStable) allCandidates else allCandidates.filter { !it.isPrerelease }
        return eligible.maxByOrNull { it.buildNumber }
    }

    private fun selectMatchingApkUrl(assets: List<Pair<String, String>>): String? {
        val wantArm64 = BuildConfig.APK_SUFFIX == "-arm64"
        if (wantArm64) {
            return assets.firstOrNull { it.first.contains("arm64-v8a", ignoreCase = true) }?.second
                ?: assets.firstOrNull { it.first.contains("-arm64", ignoreCase = true) }?.second
                ?: assets.firstOrNull { it.first.contains("universal", ignoreCase = true) }?.second
                ?: assets.firstOrNull()?.second
        }
        return assets.firstOrNull { it.first.contains("universal", ignoreCase = true) }?.second
            ?: assets.firstOrNull { !it.first.contains("arm64", ignoreCase = true) && !it.first.contains("x86", ignoreCase = true) }?.second
            ?: assets.firstOrNull()?.second
    }

    private fun parseReleaseNotes(body: String): List<String> {
        val lines = body.lines()
            .map { it.trim() }
            .filter { line ->
                line.isNotBlank() &&
                    !line.startsWith("#") &&
                    !line.startsWith("Automatic preview", ignoreCase = true) &&
                    !line.startsWith("Build options:", ignoreCase = true)
            }
            .map { it.removePrefix("- ").removePrefix("* ").removePrefix("• ").trim() }
            .filter { it.isNotBlank() }
        return if (lines.isNotEmpty()) lines else listOf(L.updater.appUpdateManager.generalImprovementsAndBugFixes)
    }

    private suspend fun checkLegacyVersionJson(versionJsonUrl: String, primaryError: String): Result<AppUpdateInfo?> {
        return try {
            val request = Request.Builder()
                .url(versionJsonUrl)
                .header("User-Agent", "Kernex-Updater/${BuildConfig.VERSION_NAME}")
                .header("Cache-Control", "no-cache")
                .build()
            val response = httpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                response.close()
                return Result.failure(Exception(primaryError))
            }
            val rawJson = response.body?.string() ?: return Result.success(null)
            val json = JSONObject(rawJson)
            val release = releaseFor(json)
            val abiTag = if (BuildConfig.APK_SUFFIX == "-arm64") "arm64-v8a" else "universal"
            val url = "https://github.com/$GITHUB_REPO/releases/download/v${release.name}/Kernex-v${release.name}_$abiTag.apk"
            if (release.code > BuildConfig.VERSION_CODE && isPublished(url)) {
                Result.success(
                    AppUpdateInfo(
                        versionCode = release.code,
                        versionName = release.name,
                        currentVersionCode = BuildConfig.VERSION_CODE,
                        currentVersionName = BuildConfig.VERSION_NAME,
                        downloadUrl = url,
                        changelog = release.changelog,
                        isCritical = json.optBoolean("is_critical", false)
                    )
                )
            } else {
                Result.success(null)
            }
        } catch (_: Exception) {
            Result.failure(Exception(primaryError))
        }
    }

    private class RemoteRelease(val code: Int, val name: String, val changelog: List<String>)

    private fun releaseFor(json: JSONObject): RemoteRelease {
        val stable = RemoteRelease(json.optInt("version_code", 0), json.optString("version_name", "1.0.0"), changelogOf(json))
        if (!BetaUpdates.isEnabled(context)) return stable
        val beta = json.optJSONObject("beta") ?: return stable
        val betaCode = beta.optInt("version_code", 0)
        val betaName = beta.optString("version_name", "")
        return if (betaCode > stable.code && betaName.isNotBlank()) RemoteRelease(betaCode, betaName, changelogOf(beta)) else stable
    }

    private fun changelogOf(json: JSONObject): List<String> = when (val raw = json.opt("changelog")) {
        is JSONArray -> (0 until raw.length()).map { raw.optString(it) }
        is String -> listOf(raw)
        else -> listOf(L.updater.appUpdateManager.generalImprovementsAndBugFixes)
    }

    private fun isPublished(url: String): Boolean = if (url.isBlank()) false else try {
        val probe = Request.Builder()
            .url(url)
            .head()
            .header("User-Agent", "Kernex-Updater/${BuildConfig.VERSION_NAME}")
            .build()
        httpClient.newCall(probe).execute().use { it.isSuccessful || it.isRedirect }
    } catch (_: Exception) {
        false
    }

    suspend fun findChrootBuild(versionJsonUrl: String = DEFAULT_VERSION_URL): Result<String> = withContext(Dispatchers.IO) {
        Result.failure(Exception("Chroot builds are disabled in Kernex CI; use the Universal or ARM64 build."))
    }

    /**
     * Downloads the APK file to cache directory with live progress updates.
     */
    suspend fun downloadApk(
        downloadUrl: String,
        onProgress: (Float, Long, Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var targetFile: File? = null
        try {
            val request = Request.Builder()
                .url(downloadUrl)
                .header("User-Agent", "Kernex-Updater/${BuildConfig.VERSION_NAME}")
                .build()

            val response = httpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                response.close()
                return@withContext Result.failure(Exception("Download failed: HTTP ${response.code}"))
            }

            val body = response.body ?: return@withContext Result.failure(Exception("Empty download body"))
            val totalBytes = body.contentLength()

            val targetDir = context.cacheDir
            if (totalBytes > 0) {
                StorageSpace.shortage(targetDir, totalBytes * 2 + StorageSpace.MARGIN_BYTES, L.updater.appUpdateManager.theUpdate)?.let {
                    response.close()
                    return@withContext Result.failure(Exception(it))
                }
            }
            val apkFile = File(targetDir, "kernex_update_${System.currentTimeMillis()}.apk")
            targetFile = apkFile

            body.byteStream().use { input ->
                apkFile.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var bytesRead: Int
                    var downloadedBytes = 0L

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead

                        val progress = if (totalBytes > 0) {
                            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        withContext(Dispatchers.Main) {
                            onProgress(progress, downloadedBytes, totalBytes)
                        }
                    }
                    output.flush()
                }
            }

            Result.success(apkFile)
        } catch (e: Exception) {
            Log.e(TAG, "Download APK error: ${e.message}", e)
            if (StorageSpace.isOutOfSpace(e)) {
                targetFile?.delete()
                return@withContext Result.failure(Exception(StorageSpace.outOfSpaceMessage(L.updater.appUpdateManager.theUpdate)))
            }
            Result.failure(e)
        }
    }

    /**
     * Launches the system Package Installer using FileProvider.
     */
    fun installApk(apkFile: File): Boolean {
        return try {
            val authority = "${context.packageName}.fileprovider"
            val apkUri = FileProvider.getUriForFile(context, authority, apkFile)

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (!context.packageManager.canRequestPackageInstalls()) {
                    val manageIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(manageIntent)
                    return false
                }
            }

            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch package installer: ${e.message}", e)
            false
        }
    }
}
