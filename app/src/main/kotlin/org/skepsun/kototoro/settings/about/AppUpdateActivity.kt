package org.skepsun.kototoro.settings.about

import android.Manifest
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import org.skepsun.kototoro.R
import org.skepsun.kototoro.core.ui.BaseComposeActivity
import org.skepsun.kototoro.core.util.ext.getDisplayMessage
import org.skepsun.kototoro.core.util.ext.observeEvent
import org.skepsun.kototoro.core.util.ext.printStackTraceDebug
import org.skepsun.kototoro.core.nav.router

@AndroidEntryPoint
class AppUpdateActivity : BaseComposeActivity() {

    private val viewModel: AppUpdateViewModel by viewModels()
    private var operationErrorMessage by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.onError.observeEvent(this) {
            operationErrorMessage = it.getDisplayMessage(resources)
        }
        viewModel.onDownloadDone.observeEvent(this) { intent ->
            launchInstaller(intent)
        }

        setComposeContent {
            val nextVersion = viewModel.nextVersion.collectAsStateWithLifecycle().value
            val isLoading = viewModel.isLoading.collectAsStateWithLifecycle().value
            val downloadProgress = viewModel.downloadProgress.collectAsStateWithLifecycle().value
            val downloadState = viewModel.downloadState.collectAsStateWithLifecycle().value
            val selectedMirror = viewModel.selectedMirror.collectAsStateWithLifecycle().value
            val mirrorOptions = viewModel.mirrorOptions.collectAsStateWithLifecycle().value
            val mirrorProbeState = viewModel.mirrorProbeState.collectAsStateWithLifecycle().value
            val selectedSource = viewModel.selectedSource.collectAsStateWithLifecycle().value
            val sourceProbes = viewModel.sourceProbes.collectAsStateWithLifecycle().value
            val updateMessage = viewModel.updateMessage.collectAsStateWithLifecycle().value

            AppUpdateScreen(
                version = nextVersion,
                isLoading = isLoading,
                downloadProgress = downloadProgress,
                downloadState = downloadState,
                updateMessage = updateMessage,
                operationErrorMessage = operationErrorMessage,
                mirrorOptions = mirrorOptions,
                selectedMirror = selectedMirror,
                selectedSource = selectedSource,
                sourceProbes = sourceProbes,
                mirrorProbeState = mirrorProbeState,
                onSourceSelected = viewModel::setSource,
                onMirrorSelected = viewModel::setMirror,
                onProbeMirrors = viewModel::probeMirrors,
                onCancelMirrorProbes = viewModel::cancelMirrorProbes,
                onSelectFastestMirror = viewModel::selectFastestMirror,
                onRetry = viewModel::retry,
                onCancel = ::finishAfterTransition,
                onUpdate = ::doUpdate,
            )
        }
    }

    private fun doUpdate() {
        operationErrorMessage = null
        viewModel.installIntent.value?.let { launchInstaller(it) } ?: viewModel.startDownload()
    }

    private val permission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (packageManager.canRequestPackageInstalls()) {
            viewModel.installIntent.value?.let { launchInstaller(it) }
        } else operationErrorMessage = "未允许安装应用，可再次点击更新授权"
    }

    private fun launchInstaller(intent: Intent) {
        try {
            if (packageManager.canRequestPackageInstalls()) startActivity(intent)
            else permission.launch(Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                android.net.Uri.parse("package:$packageName")))
        } catch (e: Exception) {
            operationErrorMessage = e.getDisplayMessage(resources)
        }
    }
}
