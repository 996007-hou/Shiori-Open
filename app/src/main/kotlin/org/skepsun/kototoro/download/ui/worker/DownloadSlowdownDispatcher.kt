// Shiori change (Kototoro devel fork): per-source download pacing with jitter and concurrency cap.
package org.skepsun.kototoro.download.ui.worker

import android.content.Context
import android.os.SystemClock
import android.os.PowerManager
import android.net.wifi.WifiManager
import androidx.collection.MutableObjectLongMap
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.skepsun.kototoro.core.parser.ContentRepository
import org.skepsun.kototoro.core.prefs.AppSettings
import org.skepsun.kototoro.core.prefs.SourceSettings
import org.skepsun.kototoro.parsers.model.ContentSource
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class DownloadSlowdownDispatcher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val mangaRepositoryFactory: ContentRepository.Factory,
    private val settings: AppSettings,
) {
    private val timeMap = MutableObjectLongMap<ContentSource>()
    private val permits = HashMap<ContentSource, Semaphore>()

    private val history = java.util.concurrent.ConcurrentHashMap<String, ImagePace>()

    suspend fun delay(source: ContentSource) {
        if (isSlowdownEnabled(source)) {
            awaitInterval(source, history.getOrPut(source.name) { ImagePace() })
        }
    }

    private suspend fun awaitInterval(source: ContentSource, pace: ImagePace) {
        val baseDelayMs = pace.interval(
            DownloadPolicy.sourceDelayMs(settings.downloadRequestDelayMs),
            SourceSettings(context, source).downloadPace,
        )
        if (baseDelayMs <= 0L) {
            return
        }
        // Random jitter (+-30%) breaks the perfectly even machine cadence that rate-limit
        // heuristics fingerprint as a bot; the average spacing stays at the configured value.
        val jitter = (baseDelayMs * JITTER_RATIO).toLong()
        val delayMs = baseDelayMs + Random.nextLong(-jitter, jitter + 1)
        val waitMs = synchronized(timeMap) {
            val now = SystemClock.elapsedRealtime()
            val nextAllowed = timeMap.getOrDefault(source, 0L)
            val scheduledAt = maxOf(now, nextAllowed)
            timeMap[source] = scheduledAt + delayMs
            scheduledAt - now
        }
        if (waitMs > 0L) {
            delay(waitMs)
        }
    }

    /**
     * Caps how many requests to one source may be in flight at once (request + body transfer),
     * independent of the global thread count: a source only ever sees a handful of concurrent
     * connections no matter how many chapters are queued. No-op when the source's slowdown
     * switch is off.
     */
    suspend fun <T> withSourcePermit(source: ContentSource, block: suspend () -> T): T {
        return transfer(source) { withTransferPower(block) }
    }

    // Bound CPU use even if a source stalls. Only active requests hold locks.
    @Suppress("DEPRECATION")
    private suspend fun <T> withTransferPower(block: suspend () -> T): T {
        val cpu = try {
            context.getSystemService(PowerManager::class.java)
                ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Shiori:ImageDownload")
                ?.apply { acquire(5 * 60_000L) }
        } catch (_: SecurityException) {
            null
        }
        try {
            val wifi = try {
                context.getSystemService(WifiManager::class.java)
                    ?.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "Shiori:ImageDownload")
                    ?.apply { acquire() }
            } catch (_: RuntimeException) {
                null
            }
            try {
                return block()
            } finally {
                if (wifi != null) runCatching { wifi.release() }
            }
        } finally {
            if (cpu != null && cpu.isHeld) runCatching { cpu.release() }
        }
    }

    private suspend fun <T> transfer(source: ContentSource, block: suspend () -> T): T {
        if (!isSlowdownEnabled(source)) {
            return block()
        }
        val semaphore = synchronized(permits) {
            permits.getOrPut(source) { Semaphore(MAX_CONCURRENT_PER_SOURCE) }
        }
        val pace = history.getOrPut(source.name) { ImagePace() }
        return semaphore.withPermit {
            awaitInterval(source, pace)
            try {
                block().also { pace.record(true) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                pace.record(false)
                throw e
            }
        }
    }

    /**
     * Spacing applies only to a source whose "slow down downloads" switch is on. Only parser repositories read that
     * switch themselves; every other repository (Mihon, Aniyomi, Legado, ...) inherits a default that is true for any
     * remote source, which serialized all of their page requests at the request delay regardless of the thread count.
     * The switch lives in the same per-source preferences for every kind of source, so read it here.
     */
    private fun isSlowdownEnabled(source: ContentSource): Boolean =
        mangaRepositoryFactory.create(source).isSlowdownEnabled() && SourceSettings(context, source).isSlowdownEnabled

    private companion object {
        const val JITTER_RATIO = 0.3
        const val MAX_CONCURRENT_PER_SOURCE = 2
    }
}
