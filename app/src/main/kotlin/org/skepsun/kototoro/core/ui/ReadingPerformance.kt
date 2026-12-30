package org.skepsun.kototoro.core.ui

internal data class PreviewWindow(val edge: Int, val direction: Int, val count: Int)

internal class PreviewPlanner {
    private var previous = -1
    private var lastChange = 0L
    private var direction = 1

    fun plan(first: Int, last: Int, scrolling: Boolean, nowMs: Long, limit: Int, constrained: Boolean): PreviewWindow {
        val delta = if (previous < 0) 0 else first - previous
        val elapsed = nowMs - lastChange
        if (delta != 0) direction = if (delta > 0) 1 else -1
        if (previous != first || !scrolling) lastChange = nowMs
        previous = first
        val count = when {
            !scrolling -> limit
            kotlin.math.abs(delta) > 1 || (delta != 0 && elapsed < 90) -> 0
            else -> minOf(limit, 2)
        }
        return PreviewWindow(if (direction > 0) last else first, direction, if (constrained) minOf(1, count) else count)
    }
}

// Count distinct rendered frames over elapsed time, not display refresh callbacks.
internal class FrameSampler {
    private var start = 0L
    private var previous = 0L
    private var intervals = 0
    fun record(ns: Long): Int? {
        if (ns <= previous) return null
        if (previous == 0L || ns - previous > 500_000_000L) {
            start = ns
            intervals = 0
        } else {
            intervals++
        }
        previous = ns
        val elapsed = ns - start
        if (elapsed < 750_000_000L) return null
        val fps = ((intervals * 1_000_000_000L + elapsed / 2) / elapsed).toInt()
        start = ns
        intervals = 0
        return fps
    }
}
