package org.skepsun.kototoro.core.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ReadingPerformanceTest {
    @Test fun preloadStopsAtUserLimit() {
        for (n in 0..10) {
            val planner = PreviewPlanner()
            assertEquals(PreviewWindow(6, 1, n), planner.plan(4, 6, false, 0, n, false))
        }
    }

    @Test fun reverseUsesLeadingEdgeAndKeepsDirectionAtRest() {
        val planner = PreviewPlanner()
        planner.plan(8, 9, false, 0, 5, false)
        assertEquals(PreviewWindow(7, -1, 2), planner.plan(7, 8, true, 400, 5, false))
        assertEquals(PreviewWindow(7, -1, 5), planner.plan(7, 8, false, 500, 5, false))
        assertEquals(PreviewWindow(10, 1, 2), planner.plan(8, 10, true, 800, 5, false))
    }

    @Test fun rapidPageChangesDeferDecode() {
        val planner = PreviewPlanner()
        planner.plan(0, 1, false, 0, 5, false)
        assertEquals(0, planner.plan(1, 2, true, 70, 5, false).count)
        assertEquals(0, planner.plan(6, 7, true, 400, 5, false).count)
        assertEquals(5, planner.plan(6, 7, false, 450, 5, false).count)
    }

    @Test fun lowMemoryLimitsQueue() {
        assertEquals(1, PreviewPlanner().plan(1, 2, false, 0, 10, true).count)
        assertEquals(0, PreviewPlanner().plan(1, 2, false, 0, 0, true).count)
    }

    @Test fun measuredRatesUseElapsedTime() {
        for (rate in listOf(30, 60, 90, 120, 144)) {
            val sampler = FrameSampler()
            val readings = (0..rate).mapNotNull { sampler.record(1L + it * 1_000_000_000L / rate) }
            assertEquals(listOf(rate), readings)
        }
    }

    @Test fun duplicateFramesAndIdleGapsDoNotInflateRate() {
        val sampler = FrameSampler()
        assertNull(sampler.record(1))
        assertNull(sampler.record(2_000_000_000))
        repeat(30) {
            val t = 2_000_000_000L + it * 25_000_000L
            assertNull(sampler.record(t))
            assertNull(sampler.record(t))
        }
        assertEquals(40, sampler.record(2_750_000_000))
    }
}
