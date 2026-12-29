package org.skepsun.kototoro.download.ui.worker

import android.content.SharedPreferences
import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// Android 15 shares dataSync time across workers. Count overlapping downloads once,
// including workers waiting for a pause, queue slot or browser verification.
internal class DownloadForegroundBudget(
    private val preferences: SharedPreferences,
) : DefaultLifecycleObserver {
    private var active = 0
    private var observing = false
    private var foreground = false
    private var lastTick = 0L
    private var spent = preferences.getLong(SPENT, 0L)
    private var started = preferences.getLong(STARTED, 0L)

    suspend fun acquire(): Boolean = withContext(NonCancellable + Dispatchers.Main.immediate) {
        if (!observing) {
            val lifecycle = ProcessLifecycleOwner.get().lifecycle
            foreground = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            lifecycle.addObserver(this@DownloadForegroundBudget)
            observing = true
        }
        update()
        if (spent >= LIMIT) return@withContext false
        active++
        true
    }

    suspend fun release() = withContext(NonCancellable + Dispatchers.Main.immediate) {
        update()
        active--
    }

    suspend fun awaitExhaustion() = withContext(Dispatchers.Main.immediate) {
        while (true) {
            update()
            val remaining = LIMIT - spent
            if (remaining <= 0L) break
            delay(minOf(remaining, 30_000L))
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        foreground = true
        update()
    }

    override fun onStop(owner: LifecycleOwner) {
        foreground = false
        started = System.currentTimeMillis()
        lastTick = SystemClock.elapsedRealtime()
    }

    private fun update() {
        val now = SystemClock.elapsedRealtime()
        val wallTime = System.currentTimeMillis()
        if (foreground || started == 0L || wallTime - started >= DAY) {
            spent = 0L
            started = if (foreground) 0L else wallTime
        } else if (active > 0) {
            spent += now - lastTick
        }
        lastTick = now
        preferences.edit().putLong(SPENT, spent).putLong(STARTED, started).apply()
    }

    private companion object {
        const val SPENT = "download_background_ms"
        const val STARTED = "download_budget_start"
        const val DAY = 24 * 60 * 60_000L
        const val LIMIT = 330 * 60_000L
    }
}
