package org.skepsun.kototoro.core.vault

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class VaultPolicyTest {
    @Test fun privateCategoryAlwaysUsesLocalVault() {
        for (collision in listOf(false, true)) for (legacy in listOf(false, true)) {
            assertEquals(CategoryRestore.VAULT, categoryRestore(true, collision, legacy))
        }
    }

    @Test fun normalCategoryCannotOverwriteVault() {
        assertEquals(CategoryRestore.REMAP, categoryRestore(false, true, false))
    }

    @Test fun legacyMergeKeepsTitleMapping() {
        assertEquals(CategoryRestore.REMAP, categoryRestore(false, false, true))
    }

    @Test fun normalSnapshotKeepsCategoryIds() {
        assertEquals(CategoryRestore.DIRECT, categoryRestore(false, false, false))
    }

    @Test fun everyDownloadIdentityIsChecked() {
        for (id in 1L..3L) assertTrue(hideDownload(setOf(id), 1L, 2L, 3L))
    }

    @Test fun visibleDownloadsRemainUsable() {
        assertFalse(hideDownload(setOf(9L), 3L, null))
        assertFalse(hideDownload(emptySet(), 1L, 2L, 3L))
    }
}
