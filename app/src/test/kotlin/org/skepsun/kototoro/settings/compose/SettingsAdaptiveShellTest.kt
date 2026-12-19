// Shiori fork (Apache-2.0 §4 notice): added test from upstream Kototoro devel — regression coverage
// for the forced compact settings rail (two-pane at every window size, clamped rail width).
// See NOTICE.
package org.skepsun.kototoro.settings.compose

import androidx.compose.ui.unit.dp
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class SettingsAdaptiveShellTest : FunSpec({

    test("compact settings always use the two-pane rail") {
        resolveSettingsTwoPane(
            isTwoPane = false,
            forceRail = true,
            isTvPresentation = false,
            searchActive = false,
            atRoot = true,
        ) shouldBe true
    }

    test("existing single-pane and tablet behavior is preserved without forceRail") {
        resolveSettingsTwoPane(false, false, false, false, true) shouldBe false
        resolveSettingsTwoPane(true, false, false, false, true) shouldBe true
    }

    test("TV root and search keep their existing single-pane exceptions") {
        resolveSettingsTwoPane(false, true, true, false, true) shouldBe false
        resolveSettingsTwoPane(false, true, true, true, false) shouldBe false
    }

    test("forced rail shrinks with the window but never collapses or exceeds its cap") {
        // Very narrow window: the 120dp floor wins over 45% of the width (e.g. 240dp -> 108dp).
        resolveSettingsRailWidth(240, compactRail = true) shouldBe 120.dp
        // Typical phone portrait: 45% of the window, below the 288dp cap.
        resolveSettingsRailWidth(400, compactRail = true) shouldBe 180.dp
        // Wider window: the 288dp cap wins over 45% (e.g. 800dp -> 360dp).
        resolveSettingsRailWidth(800, compactRail = true) shouldBe 288.dp
    }

    test("non-compact list pane keeps its fixed width at any window size") {
        resolveSettingsRailWidth(240, compactRail = false) shouldBe 360.dp
        resolveSettingsRailWidth(1200, compactRail = false) shouldBe 360.dp
    }
})
