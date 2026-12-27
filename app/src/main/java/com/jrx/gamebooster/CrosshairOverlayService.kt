package com.jrx.gamebooster

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager

class CrosshairOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var view: CrosshairView? = null

    companion object {
        const val ACTION_REFRESH = "com.jrx.gamebooster.action.REFRESH_CROSSHAIR"
        var isRunning = false
            private set
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        startForeground(2, NotificationHelper.notification(this, getString(R.string.gamebar_crosshair), "On"))
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val size = (200 * resources.displayMetrics.density).toInt()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            size, size, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.CENTER

        view = CrosshairView(this)
        windowManager?.addView(view, params)
        isRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_REFRESH) view?.refresh()
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        try { view?.let { windowManager?.removeView(it) } } catch (e: Exception) { /* already gone */ }
        super.onDestroy()
    }
}
