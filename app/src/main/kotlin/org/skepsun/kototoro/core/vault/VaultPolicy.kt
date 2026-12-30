package org.skepsun.kototoro.core.vault

internal enum class CategoryRestore { VAULT, REMAP, DIRECT }

internal fun categoryRestore(isVault: Boolean, conflictsWithVault: Boolean, legacyMerge: Boolean) = when {
    isVault -> CategoryRestore.VAULT
    conflictsWithVault || legacyMerge -> CategoryRestore.REMAP
    else -> CategoryRestore.DIRECT
}

internal fun hideDownload(hidden: Set<Long>, execution: Long?, display: Long?, local: Long? = null): Boolean =
    execution in hidden || display in hidden || local in hidden
