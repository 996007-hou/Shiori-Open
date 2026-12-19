// Shiori change (Kototoro devel fork): launch download verification directly from its notification.
package org.skepsun.kototoro.download.ui.list

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import org.skepsun.kototoro.core.nav.router
import org.skepsun.kototoro.core.ui.BaseComposeActivity
import org.skepsun.kototoro.core.util.ext.toUUIDOrNull
import java.util.UUID
import org.skepsun.kototoro.download.ui.compose.AppDownloadsRoute

@AndroidEntryPoint
class DownloadsActivity : BaseComposeActivity() {

    private val requestedVerification = mutableStateOf<UUID?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readVerificationRequest(intent)

        setComposeContent {
            AppDownloadsRoute(
                appRouter = router,
                contentPadding = PaddingValues(0.dp),
                requestedVerification = requestedVerification.value,
                onVerificationRequestHandled = { requestedVerification.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readVerificationRequest(intent)
    }

    private fun readVerificationRequest(intent: Intent) {
        requestedVerification.value = intent.getStringExtra(EXTRA_VERIFY_WORK)?.toUUIDOrNull()
        intent.removeExtra(EXTRA_VERIFY_WORK)
    }

    companion object {
        private const val EXTRA_VERIFY_WORK = "verify_download_work"

        fun verificationIntent(context: Context, id: UUID): Intent =
            Intent(context, DownloadsActivity::class.java)
                .setData(("shiori-download-verify://" + id).toUri())
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_VERIFY_WORK, id.toString())
    }
}
