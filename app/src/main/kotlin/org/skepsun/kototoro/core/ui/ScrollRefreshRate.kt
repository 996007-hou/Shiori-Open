package org.skepsun.kototoro.core.ui

import android.view.Display
import android.view.Window
import kotlin.math.roundToInt

internal const val SYSTEM_REFRESH_RATE = 0
internal const val MAX_REFRESH_RATE = -1

internal fun Display.scrollRates(): List<Float> {
    val current = mode
    return supportedModes.filter {
        it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight
    }.map { it.refreshRate }.filter { it.isFinite() && it >= 59f }.sortedDescending()
        .distinctBy { it.roundToInt() }.reversed()
}

internal fun Window.applyScrollRate(request: Int) {
    val rates = if (request == SYSTEM_REFRESH_RATE) emptyList() else decorView.display?.scrollRates().orEmpty()
    val rate = when (request) {
        MAX_REFRESH_RATE -> rates.lastOrNull()
        else -> rates.firstOrNull { it.roundToInt() == request }
    } ?: 0f
    if (attributes.preferredRefreshRate != rate) {
        attributes = attributes.apply { preferredRefreshRate = rate }
    }
}
