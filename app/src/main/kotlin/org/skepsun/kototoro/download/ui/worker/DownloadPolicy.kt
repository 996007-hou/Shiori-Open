// Shiori change (Kototoro devel fork): ordered downloads distinguish task retries from source-wide stops.
package org.skepsun.kototoro.download.ui.worker

import org.skepsun.kototoro.core.download.DownloadPolicy as SharedDownloadPolicy
import org.skepsun.kototoro.core.util.ext.findCloudFlareException
import org.skepsun.kototoro.parsers.exception.TooManyRequestExceptions
import org.jsoup.HttpStatusException
import java.io.FileNotFoundException
import java.io.IOException
import java.util.UUID

/**
 * The Android side of the shared download rules: the numbers live in [SharedDownloadPolicy] (the Windows queue reads
 * the same ones), and only what needs the JVM's exception types stays here.
 */
internal object DownloadPolicy {
    const val HLS_SEGMENT_CONCURRENCY = 3
    const val MAX_WORK_RETRIES = 2

    /** Spacing between requests to a slowdown-enabled source; 0 turns the spacing off. */
    fun sourceDelayMs(settingDelayMs: Int): Long = SharedDownloadPolicy.sourceDelayMs(settingDelayMs)

    /** A server-provided Retry-After wins; otherwise the fixed user delay, as in Kotatsu-Redo. */
    fun retryDelayMs(settingDelayMs: Int, serverDelayMs: Long): Long =
        SharedDownloadPolicy.retryDelayMs(settingDelayMs, serverDelayMs)

    /** `null` when the series cap is disabled. */
    fun activeSeriesLimit(setting: Int, unlimited: Int): Int? =
        SharedDownloadPolicy.activeSeriesLimit(setting, unlimited)

    fun shouldRetry(error: Throwable): Boolean = error is IOException

    const val RETRY_DELAY_MS = 60_000L

    private const val ORDER_TAG_PREFIX = "download-order:"

    fun orderTag(order: Long): String = ORDER_TAG_PREFIX + order

    fun orderOf(tags: Set<String>): Long = tags.firstNotNullOfOrNull { tag ->
        tag.takeIf { it.startsWith(ORDER_TAG_PREFIX) }?.removePrefix(ORDER_TAG_PREFIX)?.toLongOrNull()
    } ?: 0L

    fun precedes(otherOrder: Long, otherId: UUID, currentOrder: Long, currentId: UUID): Boolean =
        otherOrder < currentOrder || (otherOrder == currentOrder && otherId < currentId)

    fun cooldownDeadline(now: Long, retryDelay: Long): Long =
        now + retryDelay.coerceAtLeast(RETRY_DELAY_MS).coerceAtMost(Long.MAX_VALUE - now)

    fun sourceFailure(error: Throwable): Throwable? {
        error.findCloudFlareException()?.let { return it }
        for (cause in causes(error)) {
            if (cause is TooManyRequestExceptions) return cause
            if (cause is HttpStatusException && cause.statusCode == 429) {
                return TooManyRequestExceptions(cause.url, 0L)
            }
            if (cause is eu.kanade.tachiyomi.network.HttpException && cause.code == 429) {
                return TooManyRequestExceptions("", 0L)
            }
        }
        return null
    }

    fun isTransientDownloadFailure(error: Throwable): Boolean {
        if (sourceFailure(error) != null || error.storageFull()) return false
        for (cause in causes(error)) {
            when (cause) {
                is HttpStatusException -> return isTransientStatus(cause.statusCode)
                is eu.kanade.tachiyomi.network.HttpException -> return isTransientStatus(cause.code)
                is FileNotFoundException -> return false
            }
        }
        return causes(error).any { it is IOException }
    }

    private fun isTransientStatus(code: Int): Boolean = code == 408 || code in 500..599

    private fun causes(error: Throwable): Sequence<Throwable> =
        generateSequence(error) { cause -> cause.cause?.takeUnless { it === cause } }
}

/** Per-source history. A failed transfer resets the streak before the next request. */
internal class ImagePace {
    private var successes = 0
    private var penalty = 0

    @Synchronized
    fun interval(baseMs: Long, mode: String): Long {
        if (mode == "fixed" || baseMs == 0L) return baseMs
        if (mode == "slow") return maxOf(2500L, baseMs)
        if (penalty > 0) return baseMs * 2
        // Respect user-configured intervals. Only tune the default automatically.
        if (baseMs != 1600L) return baseMs
        return when {
            successes >= 24 -> 650L
            successes >= 12 -> 800L
            successes >= 6 -> 1200L
            else -> baseMs
        }
    }

    @Synchronized
    fun record(success: Boolean) {
        if (!success) {
            successes = 0
            penalty = 6
        } else if (penalty > 0) {
            penalty--
        } else {
            successes = (successes + 1).coerceAtMost(24)
        }
    }
}

internal suspend fun <T> retryPageTransfer(
    retries: Int,
    retryDelayMs: Long,
    fetch: suspend () -> T,
): T {
    var remaining = retries
    var backoffMs = retryDelayMs.coerceAtLeast(500L)
    while (true) {
        try {
            return fetch()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (remaining <= 0 || !DownloadPolicy.isTransientDownloadFailure(e)) throw e
            remaining--
            kotlinx.coroutines.delay(backoffMs)
            // Give an overloaded image host time to recover without increasing the retry count.
            if (backoffMs < 15_000L) backoffMs = (backoffMs * 2).coerceAtMost(15_000L)
        }
    }
}
