// Shiori change (Kototoro devel fork): unit tests for the vault triple-tap detector.
package org.skepsun.kototoro.favourites.ui.vault

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class VaultTapDetectorTest : FunSpec({

    test("single and double taps never trigger the vault") {
        val detector = VaultTapDetector()
        detector.onTap(1000) shouldBe VaultTapDetector.Result.NONE
        detector.onTap(1200) shouldBe VaultTapDetector.Result.NONE
    }

    test("three taps inside the window open the vault") {
        val detector = VaultTapDetector()
        detector.onTap(1000) shouldBe VaultTapDetector.Result.NONE
        detector.onTap(1200) shouldBe VaultTapDetector.Result.NONE
        detector.onTap(1400) shouldBe VaultTapDetector.Result.TRIPLE
    }

    test("the counter resets after a triple so a fourth tap starts a new sequence") {
        val detector = VaultTapDetector()
        detector.onTap(1000)
        detector.onTap(1200)
        detector.onTap(1400) shouldBe VaultTapDetector.Result.TRIPLE
        detector.onTap(1600) shouldBe VaultTapDetector.Result.NONE
    }

    test("a slow tap breaks the window and restarts the count") {
        val detector = VaultTapDetector()
        detector.onTap(1000)
        detector.onTap(1200)
        detector.onTap(1000 + VaultTapDetector.WINDOW_MILLIS + 1) shouldBe VaultTapDetector.Result.NONE
        detector.onTap(2000) shouldBe VaultTapDetector.Result.NONE
        detector.onTap(2200) shouldBe VaultTapDetector.Result.TRIPLE
    }
})
