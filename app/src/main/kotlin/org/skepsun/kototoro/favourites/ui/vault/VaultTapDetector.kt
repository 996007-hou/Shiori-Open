// Shiori change (Kototoro devel fork): triple-tap detector for the private vault entry.
package org.skepsun.kototoro.favourites.ui.vault

/**
 * Counts rapid taps on the favourite button: three taps inside [WINDOW_MILLIS] open the vault.
 * A single or double tap reports [Result.NONE] and leaves the button's normal behaviour untouched.
 * Pure and clock-injected so the timing rules are unit-testable.
 */
class VaultTapDetector {

    enum class Result { NONE, TRIPLE }

    private var taps = 0
    private var firstTapAt = 0L

    fun onTap(nowMillis: Long): Result {
        if (taps == 0 || nowMillis - firstTapAt > WINDOW_MILLIS) {
            taps = 1
            firstTapAt = nowMillis
            return Result.NONE
        }
        taps++
        if (taps >= TRIPLE_TAPS) {
            taps = 0
            return Result.TRIPLE
        }
        return Result.NONE
    }

    companion object {
        const val WINDOW_MILLIS = 1000L
        const val TRIPLE_TAPS = 3
    }
}
