package org.skepsun.kototoro.core.ui

import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.FrameMetrics
import android.view.Gravity
import android.view.Window
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.skepsun.kototoro.core.prefs.AppSettings
import org.skepsun.kototoro.core.prefs.observeAsFlow
import kotlin.math.roundToInt

internal fun ComponentActivity.observeDisplaySettings(settings: AppSettings) {
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.RESUMED) {
            settings.observeAsFlow(setOf(AppSettings.KEY_SHOW_FPS, AppSettings.KEY_SCROLL_REFRESH_RATE, AppSettings.KEY_EINK_MODE)) {
                if (isEInkModeEnabled) 0 to false else scrollRefreshRate to showFps
            }.collectLatest { (rate, enabled) ->
                window.applyScrollRate(rate)
                if (!enabled) return@collectLatest
                val root = window.decorView as? FrameLayout ?: return@collectLatest
                val dp = resources.displayMetrics.density
                val badge = TextView(this@observeDisplaySettings).apply {
                    textSize = 12f
                    setTextColor(Color.WHITE)
                    setBackgroundColor(0xB0000000.toInt())
                    setPadding((6 * dp).toInt(), 0, (6 * dp).toInt(), 0)
                    importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    text = "– FPS"
                }
                val sampler = FrameSampler()
                val handler = Handler(Looper.getMainLooper())
                val clear = Runnable { if (badge.text != "– FPS") badge.text = "– FPS" }
                val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
                    if (badge.parent == null) return@OnFrameMetricsAvailableListener
                    val fps = sampler.record(metrics.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP))
                    if (fps != null) {
                        val hz = root.display?.refreshRate?.roundToInt() ?: 0
                        val label = "$fps FPS  ·  $hz Hz"
                        if (badge.text != label) badge.text = label
                        handler.removeCallbacks(clear)
                        handler.postDelayed(clear, 1500)
                    }
                }
                root.addView(badge, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply {
                    topMargin = (44 * dp).toInt()
                    marginEnd = (10 * dp).toInt()
                })
                window.addOnFrameMetricsAvailableListener(listener, handler)
                try {
                    awaitCancellation()
                } finally {
                    window.removeOnFrameMetricsAvailableListener(listener)
                    handler.removeCallbacks(clear)
                    root.removeView(badge)
                }
            }
        }
    }
}
