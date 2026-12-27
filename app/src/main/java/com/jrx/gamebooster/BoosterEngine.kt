package com.jrx.gamebooster

import rikka.shizuku.Shizuku

/**
 * Thin wrapper around Shizuku's shell-exec surface.
 * Every command here is a plain system shell command (pm, wm, settings) —
 * nothing game-specific, nothing that touches another app's memory or input.
 */
object BoosterEngine {

    fun ready(): Boolean {
        return try {
            Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            false
        }
    }

    fun run(cmd: String): String {
        return try {
            val process = newProcess(cmd)
            val inputStream = process.javaClass.getMethod("getInputStream")
                .invoke(process) as java.io.InputStream
            val output = inputStream.bufferedReader().readText()
            process.javaClass.getMethod("waitFor").invoke(process)
            output
        } catch (e: Exception) {
            "error: ${e.message}"
        }
    }

    /** Starts a long-running shell command (e.g. screenrecord) without waiting for it to finish. */
    fun startBackground(cmd: String): Any? {
        return try {
            newProcess(cmd)
        } catch (e: Exception) {
            null
        }
    }

    /** Reads the PID of a process started with startBackground(). */
    fun pidOf(process: Any): Int {
        return try {
            process.javaClass.getMethod("getPid").invoke(process) as Int
        } catch (e: Exception) {
            -1
        }
    }

    /** Sends SIGINT (like Ctrl+C) so tools like screenrecord finalize their output file cleanly. */
    fun stopBySignal(pid: Int) {
        if (pid > 0) run("kill -2 $pid")
    }

    /** Takes a screenshot via the shell, no MediaProjection consent dialog needed. */
    fun screenshot(path: String): Boolean {
        val out = run("mkdir -p \$(dirname '$path') && screencap -p '$path'")
        return !out.startsWith("error")
    }

    private fun newProcess(cmd: String): Any {
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        method.isAccessible = true
        return method.invoke(null, arrayOf("sh", "-c", cmd), null, null)!!
    }
}
