// Shiori change (Kototoro devel fork): in-process vault unlock gate.
package org.skepsun.kototoro.core.vault

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Session-level gate for the private vault.
 *
 * The vault itself is protected by the existing app lock (biometric/numeric password via
 * `ProtectActivity`). Once the user authenticates for the vault, [unlock] opens this in-process
 * gate so repositories stop filtering `vault_hidden` works out of library shelves, history,
 * updates, suggestions, bookmarks, stats and search. The gate is deliberately NOT persisted:
 * when the process dies the vault relocks automatically, and the user authenticates again.
 *
 * `showVault` is the value external queries gate on: `1` reveals vault works, `0` hides them.
 * Repositories combine their flow with [unlocked] so a lock/unlock immediately re-queries.
 */
@Singleton
class VaultSession @Inject constructor() {

    private val _unlocked = MutableStateFlow(false)

    /** Whether the vault is currently unlocked for this process. */
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    /** SQL gate value for `showVault`-style DAO parameters: 1 when unlocked, else 0. */
    val showVault: Int
        get() = if (_unlocked.value) 1 else 0

    fun unlock() {
        _unlocked.value = true
    }

    fun lock() {
        _unlocked.value = false
    }
}
