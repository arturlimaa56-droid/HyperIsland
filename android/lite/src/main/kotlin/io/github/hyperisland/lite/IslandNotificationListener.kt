package io.github.hyperisland.lite

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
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
    private var windowManager: WindowManager? = null
    private var mediaManager: MediaSessionManager? = null
    private var mediaController: MediaController? = null
    private var notificationTitle = ""
    private var notificationBody = ""
    private var notificationApp = ""
    private var notificationIntent: PendingIntent? = null
    private var mediaTitle = ""
    private var mediaArtist = ""
    private var mediaPlaying = false
    private var expanded = false
    private var removeTask: Runnable? = null

    private val mediaCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            mediaTitle = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
            mediaArtist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
            handler.post { renderIsland() }
        }
        override fun onPlaybackStateChanged(state: android.media.session.PlaybackState?) {
            mediaPlaying = state?.state == android.media.session.PlaybackState.STATE_PLAYING ||
                state?.state == android.media.session.PlaybackState.STATE_BUFFERING
            handler.post { renderIsland() }
        }
    }

    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        handler.post { selectMediaController(controllers.orEmpty()) }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        mediaManager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
        refreshMediaSessions()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshMediaSessions()
        try {
            mediaManager?.addOnActiveSessionsChangedListener(
                sessionsChanged, ComponentName(this, IslandNotificationListener::class.java)
            )
        } catch (_: Exception) { }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName || sbn.isOngoing) return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString()?.trim().orEmpty()
        val body = (extras.getCharSequence("android.text")
            ?: extras.getCharSequence("android.bigText"))?.toString()?.trim().orEmpty()
        if (title.isBlank() && body.isBlank()) return
        handler.post {
            notificationTitle = title.ifBlank { sbn.packageName.substringAfterLast('.') }
            notificationBody = body
            notificationApp = sbn.packageName.substringAfterLast('.')
            notificationIntent = sbn.notification.contentIntent
            expanded = false
            renderIsland()
            removeTask?.let(handler::removeCallbacks)
            removeTask = Runnable {
                notificationTitle = ""
                notificationBody = ""
                notificationIntent = null
                if (!mediaPlaying) removeIsland() else renderIsland()
            }.also { handler.postDelayed(it, 6500) }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        handler.post {
            if (notificationApp == sbn.packageName.substringAfterLast('.')) {
                notificationTitle = ""
                notificationBody = ""
                notificationIntent = null
                if (!mediaPlaying) removeIsland() else renderIsland()
            }
        }
    }

    private fun refreshMediaSessions() {
        try {
            selectMediaController(mediaManager?.getActiveSessions(
                ComponentName(this, IslandNotificationListener::class.java)
            ).orEmpty())
        } catch (_: Exception) { }
    }

    private fun selectMediaController(controllers: List<MediaController>) {
        val selected = controllers.firstOrNull { c ->
            val s = c.playbackState?.state
            s == android.media.session.PlaybackState.STATE_PLAYING ||
                s == android.media.session.PlaybackState.STATE_BUFFERING ||
                s == android.media.session.PlaybackState.STATE_PAUSED
        }
        if (mediaController !== selected) {
            try { mediaController?.unregisterCallback(mediaCallback) } catch (_: Exception) { }
            mediaController = selected
            try { selected?.registerCallback(mediaCallback) } catch (_: Exception) { }
        }
        val metadata = selected?.metadata
        mediaTitle = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        mediaArtist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        val state = selected?.playbackState?.state
        mediaPlaying = state == android.media.session.PlaybackState.STATE_PLAYING ||
            state == android.media.session.PlaybackState.STATE_BUFFERING
        handler.post { if (mediaTitle.isNotBlank() || notificationTitle.isNotBlank()) renderIsland() else removeIsland() }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }

    private fun renderIsland() {
        if (!Settings.canDrawOverlays(this)) return
        val wm = windowManager ?: return
        val hasMedia = mediaTitle.isNotBlank()
        val hasNotification = notificationTitle.isNotBlank()
        if (!hasMedia && !hasNotification) { removeIsland(); return }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(10), dp(15), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.rgb(5, 5, 7))
                cornerRadius = dp(if (expanded) 25 else 36).toFloat()
                setStroke(dp(1), Color.rgb(48, 48, 53))
            }
            elevation = dp(12).toFloat()
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(label(if (hasMedia) "♫" else "●", 17f, Color.WHITE, true),
            LinearLayout.LayoutParams(dp(25), dp(28)))
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val mainText = if (hasMedia) mediaTitle else notificationTitle
        val subText = if (hasMedia) mediaArtist else notificationBody
        texts.addView(label(mainText.ifBlank { "HyperIsland" }, 13f, Color.WHITE, true))
        if (expanded || !hasMedia) texts.addView(label(
            subText.ifBlank { notificationApp.ifBlank { "Notificação" } }, 11f, Color.LTGRAY
        ))
        row.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
        if (hasMedia) row.addView(label(if (mediaPlaying) "Ⅱ" else "▶", 19f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            setOnClickListener {
                try {
                    if (mediaPlaying) mediaController?.transportControls?.pause()
                    else mediaController?.transportControls?.play()
                } catch (_: Exception) { }
            }
        }, LinearLayout.LayoutParams(dp(38), dp(36)))
        card.addView(row)
        if (expanded && hasNotification && hasMedia) {
            card.addView(label(notificationBody.ifBlank { notificationTitle }, 12f, Color.LTGRAY).apply {
                setPadding(dp(25), dp(8), 0, 0)
            })
        }
        card.setOnClickListener {
            if (!hasMedia) {
                try { notificationIntent?.send() } catch (_: Exception) { }
            }
            expanded = !expanded
            renderIsland()
        }

        val params = WindowManager.LayoutParams(
            dp(if (expanded) 340 else 300), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = dp(8) }
        try {
            islandView?.let { wm.removeView(it) }
            islandView = card
            wm.addView(card, params)
        } catch (_: Exception) { islandView = null }
    }

    private fun removeIsland() {
        try { islandView?.let { windowManager?.removeView(it) } } catch (_: Exception) { }
        islandView = null
    }

    override fun onDestroy() {
        removeTask?.let(handler::removeCallbacks)
        try { mediaManager?.removeOnActiveSessionsChangedListener(sessionsChanged) } catch (_: Exception) { }
        try { mediaController?.unregisterCallback(mediaCallback) } catch (_: Exception) { }
        removeIsland()
        super.onDestroy()
    }

    companion object {
        fun showDemo(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            context.startService(Intent(context, DemoIslandService::class.java))
        }
    }
}
