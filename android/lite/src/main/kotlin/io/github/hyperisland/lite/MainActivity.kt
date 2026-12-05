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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            setBackgroundColor(Color.rgb(12, 14, 20))
        }
        root.addView(TextView(this).apply {
            text = "HyperIsland Lite"
            textSize = 28f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, dp(64)))
        root.addView(TextView(this).apply {
            text = "Ilha dinâmica sem root • Redmi Note 12"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, dp(44)))

        fun addButton(label: String, action: () -> Unit) {
            root.addView(Button(this).apply {
                text = label
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)).apply {
                topMargin = dp(12)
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
        addButton("Testar a ilha") {
            IslandNotificationListener.showDemo(this)
        }
        root.addView(TextView(this).apply {
            text = "Depois de conceder as duas permissões, as notificações compatíveis aparecem em uma cápsula no topo da tela. O Android e a Xiaomi podem limitar a exibição em alguns apps ou na tela bloqueada."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(24), 0, 0)
        }, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }
}
