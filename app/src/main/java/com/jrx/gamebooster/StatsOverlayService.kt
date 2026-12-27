package com.jrx.gamebooster

import android.app.ActivityManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Choreographer
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Locale

class StatsOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var view: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private var frameCount = 0
    private var fps = 0
    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            frameCount++
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            fps = frameCount
            frameCount = 0
            updateText()
            handler.postDelayed(this, 1000)
        }
    }

    companion object {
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
        startForeground(3, NotificationHelper.notification(this, getString(R.string.gamebar_stats), "On"))
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 24
        params.y = 120

        view = TextView(this).apply {
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#AA120000"))
            textSize = 11f
            setPadding(16, 12, 16, 12)
        }
        windowManager?.addView(view, params)

        Choreographer.getInstance().postFrameCallback(frameCallback)
        handler.post(ticker)
        isRunning = true
    }

    private fun updateText() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val ramPct = (100 - (mi.availMem * 100 / mi.totalMem)).toInt()

        val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val batt = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

        val cpu = DeviceStats.readCpuUsagePercent()
        val gpu = DeviceStats.readGpuUsagePercent()
        val gpuText = if (gpu < 0) "N/A" else "$gpu%"
        val time = timeFmt.format(java.util.Date())

        view?.text = "FPS $fps · CPU $cpu% · GPU $gpuText\nRAM $ramPct% · BATT $batt% · $time"
    }

    override fun onDestroy() {
        isRunning = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        handler.removeCallbacks(ticker)
        try { view?.let { windowManager?.removeView(it) } } catch (e: Exception) { /* already gone */ }
        super.onDestroy()
    }
}
