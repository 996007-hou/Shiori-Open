package org.skepsun.kototoro.core.github

import android.content.Context
import android.os.Build
import android.os.SystemClock
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.skepsun.kototoro.BuildConfig
import org.skepsun.kototoro.R
import org.skepsun.kototoro.core.network.BaseHttpClient
import org.skepsun.kototoro.core.prefs.AppSettings
import org.skepsun.kototoro.parsers.exception.TooManyRequestExceptions
import org.skepsun.kototoro.parsers.util.await
import org.skepsun.kototoro.parsers.util.json.mapJSONNotNull
import org.skepsun.kototoro.parsers.util.parseJsonArray
import org.skepsun.kototoro.parsers.util.runCatchingCancellable
import org.skepsun.kototoro.parsers.util.suspendlazy.getOrNull
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val CONTENT_TYPE_APK = "application/vnd.android.package-archive"
private const val BUILD_TYPE_RELEASE = "release"
private const val ABI_ARM64_V8A = "arm64-v8a"
private const val ABI_ARMEABI_V7A = "armeabi-v7a"
private const val ABI_X86_64 = "x86_64"
private const val ABI_X86 = "x86"
private const val ABI_UNIVERSAL = "universal"
private const val UPDATE_REQUEST_TIMEOUT_SECONDS = 12L

data class AppUpdateSourceProbe(
    val latencyMillis: Long?,
    val isAvailable: Boolean,
)

@Singleton
class AppUpdateRepository @Inject constructor(
    private val downloads: UpdateDownloads,
    private val settings: AppSettings,
    @BaseHttpClient okHttp: OkHttpClient,
    @ApplicationContext context: Context,
) {

    private val availableUpdate = MutableStateFlow<AppVersion?>(null)
    private val githubRepository = context.getString(R.string.github_updates_repo)
    private val gitcodeRepository = context.getString(R.string.gitcode_updates_repo)
    private val primaryLocale = context.resources.configuration.locales[0]
    private val updateHttp = okHttp.newBuilder()
        .connectTimeout(UPDATE_REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(UPDATE_REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(UPDATE_REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    val defaultSource: AppUpdateSource
        get() = (settings.appUpdateSource?.takeIf { it != AppUpdateSource.GITCODE }
            ?: preferredUpdateSource(primaryLocale))
            .takeIf { it != AppUpdateSource.GITCODE } ?: AppUpdateSource.GITHUB

    val isUpdateAvailable: Boolean
        get() = availableUpdate.value != null

    fun observeAvailableUpdate() = availableUpdate.asStateFlow()

    suspend fun getAvailableVersions(
        source: AppUpdateSource = defaultSource,
    ): List<AppVersion> = fetchAvailableVersions(source)

    suspend fun probeUpdateSources(): Map<AppUpdateSource, AppUpdateSourceProbe> = coroutineScope {
        AppUpdateSource.entries.filter { it != AppUpdateSource.GITCODE }.map { source ->
            async {
                val startedAt = SystemClock.elapsedRealtime()
                val available = try {
                    fetchAvailableVersions(source).isNotEmpty()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                }
                val latency = if (available) SystemClock.elapsedRealtime() - startedAt else null
                source to AppUpdateSourceProbe(latencyMillis = latency, isAvailable = available)
            }
        }.awaitAll().toMap()
    }

    private suspend fun fetchAvailableVersions(source: AppUpdateSource): List<AppVersion> {
        val repository = repositoryFor(source)
        val releasesUrl = when (source) {
            AppUpdateSource.GITHUB -> "https://api.github.com/repos/$repository/releases?page=1&per_page=10"
            AppUpdateSource.GITCODE -> "https://api.gitcode.com/api/v5/repos/$repository/releases?page=1&per_page=10"
        }
        val request = Request.Builder().get().url(releasesUrl).build()
        val releases = updateHttp.newCall(request).await().use { response ->
            if (response.code == 403) {
                val body = response.body.string()
                if (body.contains("API rate limit exceeded", ignoreCase = true)) {
                    throw TooManyRequestExceptions(releasesUrl, 0L)
                }
                throw IllegalStateException("HTTP error 403")
            }
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP error ${response.code}")
            }
            response.parseJsonArray()
        }
        return parseUpdateReleases(releases, source, repository, Build.SUPPORTED_ABIS.asList(), BuildConfig.BUILD_TYPE)
    }

    private val checkLock = kotlinx.coroutines.sync.Mutex()
    val prompt = MutableStateFlow<AppVersion?>(null)
    private val prefs get() = settings.prefs

    suspend fun checkDaily() = withContext(Dispatchers.IO) {
        if (!prefs.getBoolean("update_daily", true) || !checkLock.tryLock()) return@withContext
        try {
            val today = java.time.LocalDate.now().toString()
            if (prefs.getString("update_day", null) == today) return@withContext
            prefs.edit().putString("update_day", today).apply()
            val update = fetchUpdate()
            if (update != null && prefs.getString("ignored_update", null) != update.name &&
                prefs.getBoolean("update_daily", true)) {
                prompt.value = update
                if (prefs.getBoolean("update_download", false)) downloads.enqueue(update, true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Manual checks report the error. Startup must remain usable offline.
        } finally {
            checkLock.unlock()
        }
    }

    fun dismiss(ignore: Boolean) {
        val version = prompt.value ?: return
        if (ignore) prefs.edit().putString("ignored_update", version.name).apply()
        prompt.value = null
    }

    suspend fun fetchUpdate(source: AppUpdateSource = defaultSource): AppVersion? = withContext(Dispatchers.IO) {
        if (!isUpdateSupported()) return@withContext null
        val current = VersionId(BuildConfig.VERSION_NAME)
        val update = getAvailableVersions(source)
            .filter { it.versionId > current && (settings.isUnstableUpdatesAllowed ||
                (!it.preview && it.versionId.isStable)) }
            .maxByOrNull { it.versionId }
        availableUpdate.value = update
        update
    }

    suspend fun isUpdateSupported() = githubRepository.isNotBlank() &&
        BuildConfig.BUILD_TYPE in setOf("perf", "release", "debug")

    private fun repositoryFor(source: AppUpdateSource): String = when (source) {
        AppUpdateSource.GITHUB -> githubRepository
        AppUpdateSource.GITCODE -> gitcodeRepository
    }
}

internal fun preferredUpdateSource(locale: Locale): AppUpdateSource {
    // GitCode route is temporarily disabled due to instability
    return AppUpdateSource.GITHUB
}

internal fun parseUpdateReleases(
    jsonArray: JSONArray,
    source: AppUpdateSource,
    repository: String,
    supportedAbis: List<String>,
    channel: String? = null,
): List<AppVersion> = jsonArray.mapJSONNotNull { json ->
    if (json.optBoolean("draft")) return@mapJSONNotNull null
    val tag = json.optString("tag_name").removePrefix("v")
    if (channel != null && !Regex("""\d+\.\d+\.\d+(-(alpha|beta|rc)\d+)?""").matches(tag)) return@mapJSONNotNull null
    val assets = json.optJSONArray("assets")?.toAssetList().orEmpty().filter {
        if (channel == null) true else {
            val name = it.optString("name")
            val url = it.optString("browser_download_url")
            name in listOf("arm64", "arm64-v8a", "armeabi-v7a", "x86", "x86_64", "universal").map { "Shiori-$tag-$channel-$it.apk" } &&
                url == "https://github.com/$repository/releases/download/${json.getString("tag_name")}/$name" &&
                it.optLong("size") > 0 && Regex("sha256:[a-fA-F0-9]{64}").matches(it.optString("digest"))
        }
    }
    if (assets.isEmpty()) {
        return@mapJSONNotNull null
    }
    val apkAsset = assets.findBestAsset(supportedAbis) ?: return@mapJSONNotNull null
    val apkUrl = apkAsset.optString("browser_download_url").takeIf { it.isNotBlank() }
        ?: return@mapJSONNotNull null
    val tagName = json.optString("tag_name")
    val versionName = when (source) {
        AppUpdateSource.GITHUB -> tag
        AppUpdateSource.GITCODE -> tagName.toVersionName()
    }
    val releaseUrl = when (source) {
        AppUpdateSource.GITHUB -> json.optString("html_url")
        AppUpdateSource.GITCODE -> "https://gitcode.com/$repository/releases/$tagName"
    }
    AppVersion(
        id = json.optLong("id", tagName.hashCode().toLong() and 0xffffffffL),
        url = releaseUrl,
        name = versionName,
        apkSize = apkAsset.optLong("size", 0L),
        apkUrl = apkUrl,
        description = json.optString("body"),
        source = source,
        preview = json.optBoolean("prerelease"),
        digest = apkAsset.optString("digest"),
    )
}

private fun String.toVersionName(): String {
    return if (startsWith("nightly-", ignoreCase = true)) {
        "N${filter(Char::isDigit)}"
    } else {
        removePrefix("v")
    }
}

private fun JSONArray.toAssetList(): List<JSONObject> {
    val assetList = ArrayList<JSONObject>(length())
    for (i in 0 until length()) {
        val item = getJSONObject(i)
        if (item.isApkAsset()) {
            assetList += item
        }
    }
    return assetList
}

private fun JSONObject.isApkAsset(): Boolean {
    return optString("content_type") == CONTENT_TYPE_APK ||
        optString("name").endsWith(".apk", ignoreCase = true)
}

private fun List<JSONObject>.findBestAsset(supportedAbis: List<String>): JSONObject? {
    val normalizedAbis = supportedAbis.mapNotNull { it.normalizeAbi() }.distinct()
    for (abi in normalizedAbis) {
        firstOrNull { it.detectAssetAbi() == abi }?.let { return it }
    }
    return firstOrNull { it.detectAssetAbi() == ABI_UNIVERSAL }

}

private fun String.normalizeAbi(): String? = when (lowercase()) {
    ABI_ARM64_V8A -> ABI_ARM64_V8A
    ABI_ARMEABI_V7A -> ABI_ARMEABI_V7A
    ABI_X86_64 -> ABI_X86_64
    ABI_X86 -> ABI_X86
    else -> null
}

private fun JSONObject.detectAssetAbi(): String? {
    val name = optString("name").lowercase().removeSuffix(".apk").let { if (it.endsWith("-arm64")) "$it-v8a-" else "$it-" }
    return when {
        "-$ABI_ARM64_V8A-" in name -> ABI_ARM64_V8A
        "-$ABI_ARMEABI_V7A-" in name -> ABI_ARMEABI_V7A
        "-$ABI_X86_64-" in name -> ABI_X86_64
        "-$ABI_X86-" in name -> ABI_X86
        "-$ABI_UNIVERSAL-" in name -> ABI_UNIVERSAL
        else -> null
    }
}
