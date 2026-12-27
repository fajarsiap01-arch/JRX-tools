package com.jrx.gamebooster

import android.app.ActivityManager
import android.app.AlertDialog
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private lateinit var tvBattery: TextView
    private lateinit var tvRam: TextView
    private lateinit var tvStorage: TextView
    private lateinit var tvCpu: TextView
    private lateinit var tvStatus: TextView

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        tvStatus.text = if (grantResult == PackageManager.PERMISSION_GRANTED)
            getString(R.string.shizuku_granted) else getString(R.string.shizuku_denied)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvBattery = findViewById(R.id.tvBattery)
        tvRam = findViewById(R.id.tvRam)
        tvStorage = findViewById(R.id.tvStorage)
        tvCpu = findViewById(R.id.tvCpu)
        tvStatus = findViewById(R.id.tvStatus)

        Shizuku.addRequestPermissionResultListener(permissionListener)
        requestShizuku()
        updateStats()

        findViewById<Button>(R.id.btnBoost).setOnClickListener { runBoost() }
        findViewById<Button>(R.id.btnClean).setOnClickListener { runClean() }
        findViewById<Button>(R.id.btnDnd).setOnClickListener { toggleDnd() }
        findViewById<Button>(R.id.btnApplyRes).setOnClickListener { applyResolution() }
        findViewById<Button>(R.id.btnResetRes).setOnClickListener { resetResolution() }
        findViewById<Button>(R.id.btnRefresh).setOnClickListener { updateStats() }
        findViewById<Button>(R.id.btnOverlayPerm).setOnClickListener { requestOverlayPermission() }
        findViewById<Button>(R.id.btnAddGame).setOnClickListener { showAddGameDialog() }

        renderGameList()
    }

    override fun onResume() {
        super.onResume()
        renderGameList() // package set may have changed after returning from the picker
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun requestShizuku() {
        try {
            if (!Shizuku.pingBinder()) {
                tvStatus.text = getString(R.string.shizuku_not_running)
                return
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                tvStatus.text = getString(R.string.shizuku_granted)
            } else {
                Shizuku.requestPermission(100)
            }
        } catch (e: Exception) {
            tvStatus.text = getString(R.string.shizuku_not_running)
        }
    }

    private fun updateStats() {
        val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        tvBattery.text = getString(R.string.fmt_battery, level)

        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val usedPct = (100 - (mi.availMem * 100 / mi.totalMem)).toInt()
        tvRam.text = getString(R.string.fmt_ram, usedPct)

        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.blockCountLong * stat.blockSizeLong
        val free = stat.availableBlocksLong * stat.blockSizeLong
        val usedStoragePct = if (total > 0) (100 - (free * 100 / total)).toInt() else 0
        tvStorage.text = getString(R.string.fmt_storage, usedStoragePct)

        tvCpu.text = getString(R.string.fmt_cpu, DeviceStats.readCpuFreqMHz())
    }

    private fun runBoost() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = packageManager
        var killed = 0
        for (app in pm.getInstalledApplications(0)) {
            if (app.packageName == packageName) continue
            if ((app.flags and ApplicationInfo.FLAG_SYSTEM) != 0) continue
            am.killBackgroundProcesses(app.packageName)
            killed++
        }
        Toast.makeText(this, getString(R.string.toast_boost, killed), Toast.LENGTH_SHORT).show()
        updateStats()
    }

    private fun runClean() {
        if (!BoosterEngine.ready()) {
            Toast.makeText(this, getString(R.string.toast_need_shizuku), Toast.LENGTH_SHORT).show()
            return
        }
        BoosterEngine.run("pm trim-caches 999999999999")
        Toast.makeText(this, getString(R.string.toast_clean_done), Toast.LENGTH_SHORT).show()
        updateStats()
    }

    private fun toggleDnd() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            return
        }
        val isOn = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        nm.setInterruptionFilter(
            if (isOn) NotificationManager.INTERRUPTION_FILTER_ALL
            else NotificationManager.INTERRUPTION_FILTER_NONE
        )
        Toast.makeText(
            this,
            if (isOn) getString(R.string.toast_dnd_off) else getString(R.string.toast_dnd_on),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun applyResolution() {
        if (!BoosterEngine.ready()) {
            Toast.makeText(this, getString(R.string.toast_need_shizuku), Toast.LENGTH_SHORT).show()
            return
        }
        val w = findViewById<EditText>(R.id.etWidth).text.toString().toIntOrNull()
        val h = findViewById<EditText>(R.id.etHeight).text.toString().toIntOrNull()
        val dpi = findViewById<EditText>(R.id.etDpi).text.toString().toIntOrNull()
        if (w != null && h != null) BoosterEngine.run("wm size ${w}x${h}")
        if (dpi != null) BoosterEngine.run("wm density $dpi")
        Toast.makeText(this, getString(R.string.toast_res_applied), Toast.LENGTH_SHORT).show()
    }

    private fun resetResolution() {
        if (!BoosterEngine.ready()) return
        BoosterEngine.run("wm size reset")
        BoosterEngine.run("wm density reset")
        Toast.makeText(this, getString(R.string.toast_res_reset), Toast.LENGTH_SHORT).show()
    }

    // ---- Overlay permission ----

    private fun requestOverlayPermission() {
        if (Settings.canDrawOverlays(this)) {
            Toast.makeText(this, getString(R.string.overlay_granted), Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
        )
    }

    // ---- Game Space: add / launch / remove ----

    private fun showAddGameDialog() {
        val pm = packageManager
        val launchable = pm.getInstalledApplications(0)
            .filter { it.packageName != packageName && pm.getLaunchIntentForPackage(it.packageName) != null }
            .sortedBy { it.loadLabel(pm).toString() }

        val labels = launchable.map { it.loadLabel(pm).toString() }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle(R.string.label_add_game)
            .setItems(labels) { _, which ->
                GameListStore.add(this, launchable[which].packageName)
                renderGameList()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun renderGameList() {
        val container = findViewById<LinearLayout>(R.id.gameListContainer)
        container.removeAllViews()
        val pm = packageManager
        for (pkg in GameListStore.list(this)) {
            val row = LayoutInflater.from(this).inflate(R.layout.item_game, container, false)
            val label = try {
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            } catch (e: Exception) {
                pkg
            }
            row.findViewById<TextView>(R.id.tvGameLabel).text = label
            row.findViewById<Button>(R.id.btnLaunch).setOnClickListener { launchGame(pkg) }
            row.findViewById<Button>(R.id.btnRemove).setOnClickListener {
                GameListStore.remove(this, pkg)
                renderGameList()
            }
            container.addView(row)
        }
    }

    private fun launchGame(packageName: String) {
        val intent = this.packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            Toast.makeText(this, "App not found", Toast.LENGTH_SHORT).show()
            return
        }
        if (Settings.canDrawOverlays(this)) {
            startService(Intent(this, GameBarService::class.java))
        } else {
            Toast.makeText(this, getString(R.string.toast_overlay_need), Toast.LENGTH_SHORT).show()
        }
        startActivity(intent)
    }
}
