// Shiori change (Kototoro devel fork): shared entry logic for the private vault (auth + launch).
package org.skepsun.kototoro.favourites.ui.vault

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import org.skepsun.kototoro.core.prefs.AppSettings
import org.skepsun.kototoro.R
import org.skepsun.kototoro.core.ui.BaseViewModel
import org.skepsun.kototoro.core.util.ext.MutableEventFlow
import org.skepsun.kototoro.core.util.ext.call
import org.skepsun.kototoro.core.vault.VaultSession
import org.skepsun.kototoro.favourites.domain.FavouritesRepository
import org.skepsun.kototoro.main.ui.protect.ProtectActivity
import org.skepsun.kototoro.parsers.model.Content
import org.skepsun.kototoro.settings.protect.ProtectSetupActivity
import javax.inject.Inject

/**
 * Decides how the vault is entered: straight in when this process already unlocked it,
 * through the existing app lock ([ProtectActivity]) when a lock is configured, or through the
 * lock setup screen when the user never configured one. The vault reuses the app lock by design;
 * [VaultSession] keeps the unlock for the rest of the process only.
 */
@HiltViewModel
class VaultEntryViewModel @Inject constructor(
    private val settings: AppSettings,
    private val vaultSession: VaultSession,
    private val favouritesRepository: FavouritesRepository,
) : BaseViewModel() {

    val unlocked: StateFlow<Boolean> = vaultSession.unlocked

    /** Whether the user asked the vault to require the app lock at all. */
    val isVaultLockEnabled: Boolean
        get() = settings.isVaultLockEnabled

    /**
     * True when storing or entering can proceed without any authentication: either the lock is
     * switched off, or this process already unlocked it.
     */
    fun isAccessibleWithoutAuth(): Boolean =
        !settings.isVaultLockEnabled || vaultSession.unlocked.value

    /**
     * True when the user can actually authenticate: a password is set (the app's own lock
     * semantics — no password means no lock), or biometrics are enabled AND enrolled on this
     * device. Only consulted while the vault lock is on; with the lock off the vault needs no
     * authentication at all.
     */
    fun isLockConfigured(context: Context): Boolean {
        if (!settings.isVaultLockEnabled) return true
        if (!settings.appPassword.isNullOrEmpty()) return true
        return settings.isBiometricProtectionEnabled &&
            BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /** Returns the intent that enters the vault, authenticating first when the lock is on. */
    fun vaultEntryIntent(context: Context, pendingContent: Content? = null): Intent {
        val vaultIntent = VaultActivity.newIntent(context, pendingContent)
        return if (vaultSession.unlocked.value || !settings.isVaultLockEnabled) {
            vaultIntent
        } else {
            ProtectActivity.newIntent(context, vaultIntent)
        }
    }

    fun setupIntent(context: Context): Intent = Intent(context, ProtectSetupActivity::class.java)

    val onStoreResult = MutableEventFlow<Int>()

    fun storeContent(content: Content) {
        launchJob(Dispatchers.Default) {
            val message = try {
                favouritesRepository.addToVault(content)
                R.string.vault_stored
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                R.string.vault_store_failed
            }
            onStoreResult.call(message)
        }
    }
}

internal fun showVaultStoreResult(context: Context, message: Int) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
