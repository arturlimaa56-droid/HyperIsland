package io.github.hyperisland.lite

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class IslandNotificationListener : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private var islandView: LinearLayout? = null
    private var removeTask: Runnable? = null
    private var windowManager: WindowManager? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName || sbn.isOngoing) return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString()?.trim().orEmpty()
        val body = (extras.getCharSequence("android.text")
            ?: extras.getCharSequence("android.bigText"))?.toString()?.trim().orEmpty()
        val content = listOf(title, body).filter { it.isNotBlank() }.joinToString("  •  ")
        if (content.isBlank()) return
        handler.post { showIsland(content.take(180)) }
    }

    private fun showIsland(message: String) {
        if (!Settings.canDrawOverlays(this)) return
        val wm = windowManager ?: return
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val capsule = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(12), dp(20), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.rgb(8, 8, 10))
                cornerRadius = dp(36).toFloat()
                setStroke(dp(1), Color.rgb(54, 54, 60))
            }
            addView(TextView(this@IslandNotificationListener).apply {
                text = message
                setTextColor(Color.WHITE)
                textSize = 13f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(dp(280), -2))
        }

        val params = WindowManager.LayoutParams(
            dp(320), -2,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(10)
        }

        try {
            islandView?.let { wm.removeView(it) }
            islandView = capsule
            wm.addView(capsule, params)
            removeTask?.let(handler::removeCallbacks)
            removeTask = Runnable {
                try {
                    islandView?.let { wm.removeView(it) }
                } catch (_: Exception) { }
                islandView = null
            }.also { handler.postDelayed(it, 4500) }
        } catch (_: Exception) {
            islandView = null
        }
    }

    override fun onDestroy() {
        removeTask?.let(handler::removeCallbacks)
        try { islandView?.let { windowManager?.removeView(it) } } catch (_: Exception) { }
        islandView = null
        super.onDestroy()
    }

    companion object {
        fun showDemo(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = android.content.Intent(context, DemoIslandService::class.java)
            context.startService(intent)
        }
    }
}
