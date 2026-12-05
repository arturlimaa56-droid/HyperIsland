package io.github.hyperisland.lite

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

class DemoIslandService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var view: TextView? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Settings.canDrawOverlays(this)) {
            val density = resources.displayMetrics.density
            val text = TextView(this).apply {
                this.text = "●  HyperIsland Lite  •  Teste concluído"
                setTextColor(Color.WHITE)
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding((20*density).toInt(), (14*density).toInt(), (20*density).toInt(), (14*density).toInt())
                background = GradientDrawable().apply {
                    setColor(Color.BLACK)
                    cornerRadius = 40*density
                    setStroke((1*density).toInt(), Color.DKGRAY)
                }
            }
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                android.graphics.PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = (10*density).toInt() }
            try {
                view?.let(wm::removeView)
                view = text
                wm.addView(text, params)
                handler.postDelayed({
                    try { view?.let(wm::removeView) } catch (_: Exception) { }
                    view = null
                    stopSelf()
                }, 3000)
            } catch (_: Exception) { stopSelf() }
        } else stopSelf()
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() {
        try { view?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } } catch (_: Exception) { }
        view = null
        super.onDestroy()
    }
}
