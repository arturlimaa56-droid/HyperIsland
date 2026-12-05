package io.github.hyperisland.lite

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            setBackgroundColor(Color.rgb(12, 14, 20))
        }
        root.addView(TextView(this).apply {
            text = "HyperIsland"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, dp(64)))
        root.addView(TextView(this).apply {
            text = "Ilha dinâmica • modo sem root"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, dp(36)))

        status = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(30, 33, 42))
                cornerRadius = dp(16).toFloat()
            }
        }
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) })

        fun addButton(label: String, action: () -> Unit) {
            root.addView(Button(this).apply {
                text = label
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)).apply {
                topMargin = dp(10)
            })
        }

        addButton("1. Ativar acesso às notificações") {
            startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
        }
        addButton("2. Permitir exibição sobre outros apps") {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        }
        addButton("3. Remover restrições de bateria") {
            try { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }
            catch (_: Exception) { }
        }
        addButton("Testar aparência da ilha") {
            IslandNotificationListener.showDemo(this)
        }
        root.addView(TextView(this).apply {
            text = "Depois de ativar as duas primeiras permissões, reproduza uma música ou receba uma notificação. Toque na ilha para expandir. Em celulares Xiaomi, permita início automático e deixe a bateria sem restrições nas configurações do aplicativo."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(20), 0, 0)
        }, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refreshStatus()
    }

    private fun refreshStatus() {
        val notificationAccess = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?.contains(packageName) == true
        val overlayAccess = Settings.canDrawOverlays(this)
        status.text = "STATUS\nNotificações: ${if (notificationAccess) "ATIVADO" else "PENDENTE"}\nSobre outros apps: ${if (overlayAccess) "ATIVADO" else "PENDENTE"}"
    }
}
