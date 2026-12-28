package com.aasensormonitor.monitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.aasensormonitor.AaSensorPatterns
import com.aasensormonitor.MainActivity
import com.aasensormonitor.R
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

class MonitorService : Service() {
    private val binder = LocalBinder()
    private val running = AtomicBoolean(false)
    private lateinit var sessionLogger: SessionLogger
    private var accessMode: AccessMode = AccessMode.NONE
    private var logcatThread: Thread? = null
    private var dumpsysThread: Thread? = null

    private var listener: MonitorListener? = null

    interface MonitorListener {
        fun onAccessMode(mode: AccessMode, description: String)
        fun onLogLine(line: String, highlight: Boolean, kindLabel: String?)
        fun onDumpsysSnapshot(text: String)
        fun onStatus(message: String)
    }

    inner class LocalBinder : Binder() {
        fun service(): MonitorService = this@MonitorService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        sessionLogger = SessionLogger(this)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopMonitoring()
            else -> startMonitoring()
        }
        return START_STICKY
    }

    fun setListener(listener: MonitorListener?) {
        this.listener = listener
    }

    fun getSessionFile() = sessionLogger.sessionFile

    fun isMonitoring() = running.get()

    fun startMonitoring() {
        if (!running.compareAndSet(false, true)) return

        accessMode = ShellAccess.detect()
        listener?.onAccessMode(accessMode, ShellAccess.describe(accessMode))
        sessionLogger.appendLine("# AA Sensor Monitor session ${sessionLogger.sessionFile.name}")
        sessionLogger.appendLine("# ${ShellAccess.describe(accessMode)}")
        sessionLogger.appendLine("")

        startForeground(NOTIFICATION_ID, buildNotification())

        if (accessMode == AccessMode.NONE) {
            listener?.onStatus("Cannot start: no shell/log access")
            running.set(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            return
        }

        listener?.onStatus("Monitoring")

        logcatThread = thread(name = "logcat-reader") {
            streamLogcat()
        }

        dumpsysThread = thread(name = "dumpsys-poller") {
            pollDumpsys()
        }
    }

    fun stopMonitoring() {
        if (!running.compareAndSet(true, false)) return
        logcatThread?.interrupt()
        dumpsysThread?.interrupt()
        listener?.onStatus("Stopped")
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun streamLogcat() {
        val process = ShellAccess.startLogcat(accessMode) ?: run {
            listener?.onLogLine("Failed to start logcat process", true, null)
            return
        }

        sessionLogger.appendLine("--- logcat (matching lines) start ---")
        try {
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                var line = reader.readLine()
                while (line != null && running.get() && !Thread.currentThread().isInterrupted) {
                    handleLogLine(line)
                    line = reader.readLine()
                }
            }
        } catch (_: Exception) {
            // interrupted
        } finally {
            process.destroy()
            sessionLogger.appendLine("--- logcat end ---")
        }
    }

    private fun handleLogLine(line: String) {
        val matchesFilter = AaSensorPatterns.logLineRegex.containsMatchIn(line)
        val kind = AaSensorPatterns.kindForLine(line)
        if (matchesFilter || kind != null) {
            sessionLogger.appendLine(line)
            listener?.onLogLine(line, highlight = true, kindLabel = kind?.label)
        }
    }

    private fun pollDumpsys() {
        if (accessMode != AccessMode.ROOT) {
            listener?.onDumpsysSnapshot(
                "dumpsys unavailable without root.\n\n" +
                    ShellAccess.describe(accessMode),
            )
            return
        }

        val command =
            "dumpsys activity service com.google.android.projection.gearhead"

        while (running.get() && !Thread.currentThread().isInterrupted) {
            val process = ShellAccess.runShell(command, accessMode)
            val output = if (process != null) {
                try {
                    ShellAccess.readAll(process)
                } finally {
                    process.destroy()
                }
            } else {
                "(dumpsys failed)"
            }

            val header = "--- dumpsys gearhead ${System.currentTimeMillis()} ---\n"
            sessionLogger.append(header)
            sessionLogger.append(output)
            sessionLogger.appendLine("")
            listener?.onDumpsysSnapshot(header + output)

            try {
                Thread.sleep(DUMPSYS_INTERVAL_MS)
            } catch (_: InterruptedException) {
                break
            }
        }
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, MonitorService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.monitor_notification_title))
            .setContentText(getString(R.string.monitor_notification_text))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(open)
            .addAction(0, getString(R.string.action_stop), stop)
            .setOngoing(true)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "AA sensor monitoring",
            NotificationManager.IMPORTANCE_LOW,
        )
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_STOP = "com.aasensormonitor.STOP_MONITOR"
        private const val CHANNEL_ID = "aa_sensor_monitor"
        private const val NOTIFICATION_ID = 42
        private const val DUMPSYS_INTERVAL_MS = 20_000L

        fun start(context: Context) {
            val intent = Intent(context, MonitorService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, MonitorService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}