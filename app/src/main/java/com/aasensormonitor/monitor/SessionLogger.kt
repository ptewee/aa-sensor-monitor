package com.aasensormonitor.monitor

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SessionLogger(context: Context) {
    private val sessionsDir = File(context.filesDir, "sessions").apply { mkdirs() }
    private val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
    val sessionFile: File = File(sessionsDir, "aa-sensors-$stamp.log")

    @Synchronized
    fun append(block: String) {
        sessionFile.appendText(block)
    }

    fun appendLine(line: String) {
        append(line + "\n")
    }
}