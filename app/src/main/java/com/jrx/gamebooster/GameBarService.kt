package com.jrx.gamebooster

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * NOTE on scope (one stated assumption): this opens on a TAP of a small
 * floating handle pinned to the screen edge, not a true swipe-up-from-the-
 * bottom-of-the-screen gesture. A system-wide edge-swipe needs an
 * AccessibilityService (or root) and behaves inconsistently across OEM
 * skins; the tap handle is the reliable version of the same idea and is
 * what most "game space" tools (incl. ASUS's) fall back to as well.
 */
class GameBarService : Service() {

    private var windowManager: WindowManager? = null
    private var handleView: View? = null
    private var panelView: LinearLayout? = null
    private var handleParams: WindowManager.LayoutParams? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var panelShown = false

    private var recordProcess: Any? = null
    private var recordPid = -1
    private var recordPath = ""

    companion object {
        fun overlayType() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, getString(R.string.toast_overlay_need), Toast.LENGTH_LONG).show()
            stopSelf()
            return
        }
        startForeground(1, NotificationHelper.notification(this, getString(R.string.label_game_space), "On"))
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        addHandle()
    }

    private fun addHandle() {
        val density = resources.displayMetrics.density
        val sizePx = (48 * density).toInt()

        val handle = View(this)
        handle.setBackgroundResource(R.drawable.bg_handle)

        val params = WindowManager.LayoutParams(
            sizePx, sizePx, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 0
        params.y = 600

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        handle.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                    params.x = startX + dx
                    params.y = startY + dy
                    windowManager?.updateViewLayout(v, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePanel()
                    true
                }
                else -> false
            }
        }

        windowManager?.addView(handle, params)
        handleView = handle
        handleParams = params
    }

    private fun togglePanel() {
        if (panelShown) {
            removePanel()
        } else {
            addPanel()
        }
    }

    private fun addPanel() {
        val density = resources.displayMetrics.density
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_panel)
            setPadding((12 * density).toInt(), (12 * density).toInt(), (12 * density).toInt(), (12 * density).toInt())
        }

        fun addButton(label: String, onClick: () -> Unit): Button {
            val b = Button(this)
            b.text = label
            b.setTextColor(0xFFFFFFFF.toInt())
            b.setBackgroundColor(0x00000000)
            b.setOnClickListener { onClick() }
            panel.addView(
                b,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            )
            return b
        }

        addButton(getString(R.string.gamebar_screenshot)) { takeScreenshot() }

        val recordBtn = addButton(getString(R.string.gamebar_record)) { }
        recordBtn.setOnClickListener {
            if (recordProcess == null) {
                startRecording()
                recordBtn.text = getString(R.string.gamebar_record_stop)
            } else {
                stopRecording()
                recordBtn.text = getString(R.string.gamebar_record)
            }
        }

        val statsBtn = addButton(
            if (StatsOverlayService.isRunning) "${getString(R.string.gamebar_stats)} ✓"
            else getString(R.string.gamebar_stats)
        ) { }
        statsBtn.setOnClickListener {
            if (StatsOverlayService.isRunning) {
                stopService(Intent(this, StatsOverlayService::class.java))
                statsBtn.text = getString(R.string.gamebar_stats)
            } else {
                startService(Intent(this, StatsOverlayService::class.java))
                statsBtn.text = "${getString(R.string.gamebar_stats)} ✓"
            }
        }

        val crosshairBtn = addButton(
            if (CrosshairOverlayService.isRunning) "${getString(R.string.gamebar_crosshair)} ✓"
            else getString(R.string.gamebar_crosshair)
        ) { }
        crosshairBtn.setOnClickListener {
            if (CrosshairOverlayService.isRunning) {
                stopService(Intent(this, CrosshairOverlayService::class.java))
                crosshairBtn.text = getString(R.string.gamebar_crosshair)
            } else {
                startService(Intent(this, CrosshairOverlayService::class.java))
                crosshairBtn.text = "${getString(R.string.gamebar_crosshair)} ✓"
            }
        }

        val modeBtn = addButton(GameModeManager.label(this, GameModeManager.current)) { }
        modeBtn.setOnClickListener {
            val newMode = GameModeManager.cycle()
            modeBtn.text = GameModeManager.label(this, newMode)
        }

        addButton(getString(R.string.gamebar_boost)) {
            BoosterEngine.run("pm trim-caches 999999999999")
            val am = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            for (app in packageManager.getInstalledApplications(0)) {
                if (app.packageName == packageName) continue
                if ((app.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0) continue
                am.killBackgroundProcesses(app.packageName)
            }
            Toast.makeText(this, getString(R.string.toast_clean_done), Toast.LENGTH_SHORT).show()
        }

        addButton(getString(R.string.gamebar_close)) { removePanel() }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = (handleParams?.x ?: 0) + (56 * density).toInt()
        params.y = handleParams?.y ?: 600

        windowManager?.addView(panel, params)
        panelView = panel
        panelParams = params
        panelShown = true
    }

    private fun removePanel() {
        panelView?.let {
            try { windowManager?.removeView(it) } catch (e: Exception) { /* already gone */ }
        }
        panelView = null
        panelShown = false
    }

    private fun takeScreenshot() {
        if (!BoosterEngine.ready()) {
            Toast.makeText(this, getString(R.string.toast_need_shizuku), Toast.LENGTH_SHORT).show()
            return
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(java.util.Date())
        val dir = "${Environment.getExternalStorageDirectory().path}/Pictures/JRXBooster"
        val path = "$dir/ss_$stamp.png"
        val ok = BoosterEngine.screenshot(path)
        if (ok) {
            MediaScannerConnection.scanFile(this, arrayOf(path), null, null)
            Toast.makeText(this, getString(R.string.toast_screenshot_saved), Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, getString(R.string.toast_need_shizuku), Toast.LENGTH_SHORT).show()
        }
    }

    private fun startRecording() {
        if (!BoosterEngine.ready()) {
            Toast.makeText(this, getString(R.string.toast_need_shizuku), Toast.LENGTH_SHORT).show()
            return
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(java.util.Date())
        val dir = "${Environment.getExternalStorageDirectory().path}/Movies/JRXBooster"
        recordPath = "$dir/rec_$stamp.mp4"
        BoosterEngine.run("mkdir -p $dir")
        val process = BoosterEngine.startBackground("screenrecord '$recordPath'")
        if (process == null) {
            Toast.makeText(this, getString(R.string.toast_need_shizuku), Toast.LENGTH_SHORT).show()
            return
        }
        recordProcess = process
        recordPid = BoosterEngine.pidOf(process)
        Toast.makeText(this, getString(R.string.toast_record_start), Toast.LENGTH_SHORT).show()
    }

    private fun stopRecording() {
        if (recordPid > 0) BoosterEngine.stopBySignal(recordPid)
        // screenrecord needs a moment to flush the container after SIGINT
        Handler(Looper.getMainLooper()).postDelayed({
            MediaScannerConnection.scanFile(this, arrayOf(recordPath), null, null)
            Toast.makeText(this, getString(R.string.toast_record_stop), Toast.LENGTH_SHORT).show()
        }, 1200)
        recordProcess = null
        recordPid = -1
    }

    override fun onDestroy() {
        if (recordProcess != null) stopRecording()
        removePanel()
        handleView?.let {
            try { windowManager?.removeView(it) } catch (e: Exception) { /* already gone */ }
        }
        super.onDestroy()
    }
}
