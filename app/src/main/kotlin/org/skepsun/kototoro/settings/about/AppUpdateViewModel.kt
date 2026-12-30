package org.skepsun.kototoro.settings.about

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.os.Environment
import androidx.core.net.toUri
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import org.skepsun.kototoro.R
import org.skepsun.kototoro.core.github.AppUpdateRepository
import org.skepsun.kototoro.core.github.AppUpdateSource
import org.skepsun.kototoro.core.github.AppUpdateSourceProbe
import org.skepsun.kototoro.core.github.GitHubMirrorCatalogRepository
import org.skepsun.kototoro.core.prefs.AppSettings
import org.skepsun.kototoro.core.prefs.GitHubMirrorCatalog
import org.skepsun.kototoro.core.prefs.GitHubMirrorEntry
import org.skepsun.kototoro.core.prefs.GitHubMirrorProbeResult
import org.skepsun.kototoro.core.prefs.GitHubMirrorProbeState
import org.skepsun.kototoro.core.prefs.displayName
import org.skepsun.kototoro.core.ui.BaseViewModel
import org.skepsun.kototoro.core.util.ext.MutableEventFlow
import org.skepsun.kototoro.core.util.ext.call
import org.skepsun.kototoro.core.util.ext.requireValue
import org.skepsun.kototoro.extensions.repo.applyGitHubMirror
import javax.inject.Inject

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    private val repository: AppUpdateRepository,
    private val downloads: org.skepsun.kototoro.core.github.UpdateDownloads,
    private val settings: AppSettings,
    private val mirrorRepository: GitHubMirrorCatalogRepository,
    @ApplicationContext private val context: Context,
) : BaseViewModel() {

    val nextVersion = repository.observeAvailableUpdate()
    val selectedSource = MutableStateFlow(
        repository.defaultSource.takeIf { it != AppUpdateSource.GITCODE } ?: AppUpdateSource.GITHUB,
    )
    val sourceProbes = MutableStateFlow<Map<AppUpdateSource, AppUpdateSourceProbe>>(emptyMap())
    val selectedMirror = MutableStateFlow(settings.gitHubMirrorId)

    val mirrorEntries: StateFlow<List<GitHubMirrorEntry>> = mirrorRepository.entries
    val mirrorProbeState: StateFlow<GitHubMirrorProbeState> = mirrorRepository.probeState
    val mirrorProbeResults: StateFlow<Map<String, GitHubMirrorProbeResult>> = mirrorRepository.probeResults

    val mirrorOptions = combine(
        mirrorRepository.entries,
        mirrorRepository.probeResults,
        mirrorRepository.probeState,
    ) { entries, probeResults, probeState ->
        val fastestId = (probeState as? GitHubMirrorProbeState.Finished)?.fastestId
        entries.map { entry ->
            AppUpdateMirrorOption(
                id = entry.id,
                name = entry.displayName(context),
                probeResult = probeResults[entry.id],
                isFastest = entry.id == fastestId,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val downloadProgress = MutableStateFlow(-1f)
    val downloadState = MutableStateFlow(DownloadManager.STATUS_PENDING)
    val installIntent = MutableStateFlow<Intent?>(null)
    val updateMessage = MutableStateFlow<String?>(null)
    val onDownloadDone = MutableEventFlow<Intent>()

    private val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val appName = context.getString(R.string.app_name)
    private var sourceLoadJob: Job? = null

    init {
        loadSource(selectedSource.value, showEmptyMessage = true)
    }

    fun setSource(source: AppUpdateSource) {
        if (source == AppUpdateSource.GITCODE || source == selectedSource.value) {
            return
        }
        settings.appUpdateSource = source
        selectedSource.value = source
        loadSource(source, showEmptyMessage = true)
    }

    fun probeMirrors() {
        mirrorRepository.probeMirrors()
    }

    fun cancelMirrorProbes() {
        mirrorRepository.cancelProbes()
    }

    fun selectFastestMirror() {
        val fastestId = (mirrorRepository.probeState.value as? GitHubMirrorProbeState.Finished)?.fastestId
        if (fastestId != null) {
            setMirror(fastestId)
        }
    }

    fun retry() {
        loadSource(selectedSource.value, showEmptyMessage = true)
    }

    fun startDownload() {
        launchLoadingJob(Dispatchers.IO) {
            val version = nextVersion.requireValue()
            val id = downloads.enqueue(version.copy(apkUrl = applyMirror(version.apkUrl)), false)
            observeDownload(id)
            if (downloadState.value == DownloadManager.STATUS_SUCCESSFUL) {
                val intent = downloads.verifiedInstaller(id, version)
                installIntent.value = intent
                onDownloadDone.call(intent)
            }
        }
    }

    fun setMirror(mirror: String) {
        settings.gitHubMirrorId = mirror
        selectedMirror.value = mirror
    }

    private fun loadSource(source: AppUpdateSource, showEmptyMessage: Boolean) {
        sourceLoadJob?.cancel()
        updateMessage.value = null
        sourceLoadJob = launchLoadingJob(Dispatchers.Default) {
            val update = try {
                repository.fetchUpdate(source)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                updateMessage.value = "无法访问更新仓库，请检查网络或稍后重试"
                return@launchLoadingJob
            }
            if (showEmptyMessage && update == null) {
                updateMessage.value = context.getString(R.string.app_update_source_no_release)
            }
        }
    }

    fun getReleasePageUrl(): String? {
        return nextVersion.value?.url?.let(::applyMirror)
    }

    private suspend fun observeDownload(id: Long) {
        val query = DownloadManager.Query()
        query.setFilterById(id)
        while (currentCoroutineContext().isActive) {
            downloadManager.query(query).use { cursor ->
                if (cursor != null && cursor.moveToFirst()) {
                    val bytesDownloaded = cursor.getLong(
                        cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),
                    )
                    val bytesTotal = cursor.getLong(
                        cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES),
                    )
                    downloadProgress.value = if (bytesTotal > 0) bytesDownloaded.toFloat() / bytesTotal else -1f
                    val state = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    downloadState.value = state
                    if (state == DownloadManager.STATUS_SUCCESSFUL || state == DownloadManager.STATUS_FAILED || state == DownloadManager.STATUS_PAUSED) {
                        return
                    }
                } else {
                    downloadState.value = DownloadManager.STATUS_FAILED
                    return
                }
            }
            delay(350)
        }
    }

    private fun applyMirror(url: String): String {
        val entry = mirrorRepository.entry(selectedMirror.value) ?: GitHubMirrorCatalog.NATIVE
        return applyGitHubMirror(url, entry)
    }
}
