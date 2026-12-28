package com.aasensormonitor.monitor

import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

enum class AccessMode {
    ROOT,
    READ_LOGS_ADB,
    NONE,
}

object ShellAccess {
    fun detect(): AccessMode {
        if (canRunRoot("id")) return AccessMode.ROOT
        if (canRunDirectLogcat()) return AccessMode.READ_LOGS_ADB
        return AccessMode.NONE
    }

    fun describe(mode: AccessMode): String = when (mode) {
        AccessMode.ROOT -> "Access: root (su) — logcat + dumpsys enabled"
        AccessMode.READ_LOGS_ADB -> "Access: READ_LOGS — logcat only (grant via adb; dumpsys needs root)"
        AccessMode.NONE ->
            "No log access. Use Magisk root, or: adb shell pm grant com.aasensormonitor android.permission.READ_LOGS"
    }

    fun startLogcat(mode: AccessMode): Process? {
        return try {
            when (mode) {
                AccessMode.ROOT ->
                    Runtime.getRuntime().exec(arrayOf("su", "-c", "logcat -v threadtime"))
                AccessMode.READ_LOGS_ADB ->
                    Runtime.getRuntime().exec(arrayOf("logcat", "-v", "threadtime"))
                AccessMode.NONE -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun runShell(command: String, mode: AccessMode): Process? {
        if (mode == AccessMode.NONE) return null
        return try {
            when (mode) {
                AccessMode.ROOT -> Runtime.getRuntime().exec(arrayOf("su", "-c", command))
                AccessMode.READ_LOGS_ADB ->
                    Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
                AccessMode.NONE -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun canRunRoot(command: String): Boolean {
        val process = try {
            Runtime.getRuntime().exec(arrayOf("su", "-c", command))
        } catch (_: Exception) {
            return false
        }
        return waitOk(process, 4000) && process.inputStream.bufferedReader().readText().contains("uid=0")
    }

    private fun canRunDirectLogcat(): Boolean {
        val process = try {
            Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-t", "1"))
        } catch (_: Exception) {
            return false
        }
        return waitOk(process, 3000)
    }

    private fun waitOk(process: Process, timeoutMs: Long): Boolean {
        return try {
            process.waitFor(timeoutMs, TimeUnit.MILLISECONDS) && process.exitValue() == 0
        } catch (_: Exception) {
            process.destroy()
            false
        }
    }

    fun readAll(process: Process): String {
        val out = StringBuilder()
        BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
            var line = reader.readLine()
            while (line != null) {
                out.appendLine(line)
                line = reader.readLine()
            }
        }
        return out.toString()
    }
}