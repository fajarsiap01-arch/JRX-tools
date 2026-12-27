package com.jrx.gamebooster

import java.io.RandomAccessFile

object DeviceStats {
    fun readCpuFreqMHz(): Int {
        return try {
            val raf = RandomAccessFile("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq", "r")
            val khz = raf.readLine().trim().toLong()
            raf.close()
            (khz / 1000).toInt()
        } catch (e: Exception) {
            0
        }
    }

    private var lastTotal = 0L
    private var lastIdle = 0L

    /** Device-wide CPU usage %, based on the delta between two calls — call once per tick. */
    fun readCpuUsagePercent(): Int {
        return try {
            val raf = RandomAccessFile("/proc/stat", "r")
            val line = raf.readLine()
            raf.close()
            val parts = line.trim().split(Regex("\\s+")).drop(1).map { it.toLong() }
            val idle = parts[3] + parts.getOrElse(4) { 0L }
            val total = parts.sum()
            val diffTotal = total - lastTotal
            val diffIdle = idle - lastIdle
            lastTotal = total
            lastIdle = idle
            if (diffTotal <= 0) 0 else (100 * (diffTotal - diffIdle) / diffTotal).toInt().coerceIn(0, 100)
        } catch (e: Exception) {
            0
        }
    }

    // Common vendor sysfs busy-percentage nodes. None are guaranteed to exist;
    // this is best-effort and returns -1 (shown as "N/A") when nothing matches.
    private val gpuBusyPaths = listOf(
        "/sys/class/kgsl/kgsl-3d0/gpubusy",       // Qualcomm Adreno
        "/sys/kernel/gpu/gpu_busy",                 // Mali (some OEMs)
        "/sys/class/misc/mali0/device/utilization" // Mali (other OEMs)
    )

    /** Best-effort GPU load %, read via Shizuku shell since these nodes are usually root-only to read directly. */
    fun readGpuUsagePercent(): Int {
        for (path in gpuBusyPaths) {
            val out = BoosterEngine.run("cat $path 2>/dev/null").trim()
            if (out.isEmpty() || out.startsWith("error")) continue
            // kgsl gpubusy reports "<busy> <total>"
            val nums = out.split(Regex("\\s+")).mapNotNull { it.toLongOrNull() }
            if (nums.size >= 2 && nums[1] > 0) {
                return (100 * nums[0] / nums[1]).toInt().coerceIn(0, 100)
            }
            out.toIntOrNull()?.let { return it.coerceIn(0, 100) }
        }
        return -1
    }
}
