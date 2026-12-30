// Shiori change (Kototoro devel fork): in-process vault unlock gate.
package org.skepsun.kototoro.core.vault

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Authentication opens the dedicated vault only. Public queries always hide its entries. */
@Singleton
class VaultSession @Inject constructor() {

    private val _unlocked = MutableStateFlow(false)

    /** Whether the vault is currently unlocked for this process. */
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    /** SQL gate value for `showVault`-style DAO parameters: always hidden outside the vault. */
    val showVault: Int
        get() = 0

    fun unlock() {
        _unlocked.value = true
    }

    fun lock() {
        _unlocked.value = false
    }
}
