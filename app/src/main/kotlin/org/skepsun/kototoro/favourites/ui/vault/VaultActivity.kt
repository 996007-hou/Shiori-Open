// Shiori change (Kototoro devel fork): standalone activity hosting the private vault shelf.
package org.skepsun.kototoro.favourites.ui.vault

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.skepsun.kototoro.core.model.parcelable.ParcelableContent
import org.skepsun.kototoro.core.nav.router
import org.skepsun.kototoro.core.prefs.AppSettings
import org.skepsun.kototoro.core.ui.BaseComposeActivity
import org.skepsun.kototoro.core.util.ext.getParcelableExtraCompat
import org.skepsun.kototoro.core.util.ext.observeEvent
import org.skepsun.kototoro.core.vault.VaultSession
import org.skepsun.kototoro.parsers.model.Content
import javax.inject.Inject

/**
 * Hosts the vault shelf. When the optional vault lock is on, entry goes through the existing app
 * lock (see [VaultEntryViewModel]) and the unlock only lives as long as the process: a recreated
 * process that restored this activity from recents closes instead of showing vault contents.
 * With the lock off the shelf opens without any authentication.
 */
@AndroidEntryPoint
class VaultActivity : BaseComposeActivity() {

    @Inject
    lateinit var vaultSession: VaultSession

    @Inject
    lateinit var appSettings: AppSettings

    private val viewModel by viewModels<VaultViewModel>()
    private val entryViewModel by viewModels<VaultEntryViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        entryViewModel.onStoreResult.observeEvent(this) { message -> showVaultStoreResult(this, message) }
        setComposeContent {
            val unlocked by vaultSession.unlocked.collectAsStateWithLifecycle()
            val lockEnabled = appSettings.isVaultLockEnabled
            LaunchedEffect(unlocked, lockEnabled) {
                if (lockEnabled && !unlocked) {
                    finishAfterTransition()
                    return@LaunchedEffect
                }
                val pending = intent.getParcelableExtraCompat<ParcelableContent>(EXTRA_PENDING_CONTENT)
                if (pending != null) {
                    intent.removeExtra(EXTRA_PENDING_CONTENT)
                    entryViewModel.storeContent(pending.manga)
                }
            }
            VaultScreen(
                viewModel = viewModel,
                onNavigateUp = ::finishAfterTransition,
                onOpenContent = { card -> router.openDetails(card.id) },
            )
        }
    }

    companion object {
        private const val EXTRA_PENDING_CONTENT = "vault_pending_content"

        fun newIntent(context: Context, pendingContent: Content? = null): Intent =
            Intent(context, VaultActivity::class.java).apply {
                if (pendingContent != null) {
                    putExtra(EXTRA_PENDING_CONTENT, ParcelableContent(pendingContent))
                }
            }
    }
}
