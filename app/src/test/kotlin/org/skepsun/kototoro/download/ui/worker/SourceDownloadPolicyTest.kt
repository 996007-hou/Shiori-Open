// Shiori change (Kototoro devel fork): verify source queue order and retry decisions.
package org.skepsun.kototoro.download.ui.worker

import okhttp3.Headers
import org.jsoup.HttpStatusException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.skepsun.kototoro.core.exceptions.CloudFlareProtectedException
import org.skepsun.kototoro.parsers.exception.TooManyRequestExceptions
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.UUID

class SourceDownloadPolicyTest {

    @Test
    fun `download order wins over worker start order`() {
        val first = UUID(1, 2)
        val second = UUID(0, 1)
        assertTrue(DownloadPolicy.precedes(10, first, 11, second))
        assertFalse(DownloadPolicy.precedes(11, second, 10, first))
        assertTrue(DownloadPolicy.precedes(0, second, 0, first))
    }

    @Test
    fun `source cooldown honors longer Retry-After and defaults to one minute`() {
        assertEquals(61_000L, DownloadPolicy.cooldownDeadline(now = 1_000L, retryDelay = -1L))
        assertEquals(121_000L, DownloadPolicy.cooldownDeadline(now = 1_000L, retryDelay = 120_000L))
    }

    @Test
    fun `HTTP 429 and verification are source-wide and are not ordinary retries`() {
        val url = "https://example.invalid/chapter"
        val limit = HttpStatusException("Too Many Requests", 429, url)
        val challenge = CloudFlareProtectedException(url, null, Headers.Builder().build())
        assertTrue(DownloadPolicy.sourceFailure(IOException(limit)) is TooManyRequestExceptions)
        assertSame(challenge, DownloadPolicy.sourceFailure(IOException(challenge)))
        assertFalse(DownloadPolicy.isTransientDownloadFailure(limit))
        assertFalse(DownloadPolicy.isTransientDownloadFailure(challenge))
    }

    @Test
    fun `a failed work retries transient errors but not ordinary HTTP 404 or 403`() {
        val url = "https://example.invalid/chapter"
        assertTrue(DownloadPolicy.isTransientDownloadFailure(SocketTimeoutException()))
        assertTrue(DownloadPolicy.isTransientDownloadFailure(HttpStatusException("Unavailable", 503, url)))
        assertFalse(DownloadPolicy.isTransientDownloadFailure(HttpStatusException("Missing", 404, url)))
        assertFalse(DownloadPolicy.isTransientDownloadFailure(HttpStatusException("Forbidden", 403, url)))
    }

    @Test
    fun adaptivePacingIsIndependentAndRecoversAfterFailure() {
        val first = ImagePace()
        val second = ImagePace()
        repeat(12) { first.record(true) }
        assertEquals(800L, first.interval(1600L, "auto"))
        assertEquals(1600L, second.interval(1600L, "auto"))
        assertEquals(1600L, first.interval(1600L, "fixed"))
        assertEquals(2500L, first.interval(1600L, "slow"))
        assertEquals(2100L, first.interval(2100L, "auto"))
        repeat(12) { first.record(true) }
        assertEquals(650L, first.interval(1600L, "auto"))
        first.record(false)
        assertEquals(3200L, first.interval(1600L, "auto"))
        repeat(6) { first.record(true) }
        assertEquals(1600L, first.interval(1600L, "auto"))
    }

    @Test
    fun transientPageFailureRetriesOnlyThisPage() = kotlinx.coroutines.test.runTest {
        var calls = 0
        val result = retryPageTransfer(2, 500) {
            calls++
            if (calls < 3) throw SocketTimeoutException()
            "ok"
        }
        assertEquals(1_500L, testScheduler.currentTime)
        assertEquals("ok", result)
        assertEquals(3, calls)
    }

    @Test
    fun verificationAndRateLimitsInterruptPageRetries() = kotlinx.coroutines.test.runTest {
        val url = "https://example.invalid/test"
        for (problem in listOf(
            CloudFlareProtectedException(url, null, Headers.Builder().build()),
            TooManyRequestExceptions(url, 3000),
            HttpStatusException("Forbidden", 403, url),
            kotlinx.coroutines.CancellationException(),
        )) {
            var calls = 0
            val result = runCatching {
                retryPageTransfer<Unit>(2, 100) {
                    calls++
                    throw problem
                }
            }
            assertSame(problem, result.exceptionOrNull())
            assertEquals(1, calls)
        }
    }
}
