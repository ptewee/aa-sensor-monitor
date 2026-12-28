package com.aasensormonitor

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.View
import android.widget.ScrollView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.aasensormonitor.databinding.ActivityMainBinding
import com.aasensormonitor.monitor.AccessMode
import com.aasensormonitor.monitor.MonitorService
import com.aasensormonitor.monitor.ShellAccess
import com.google.android.material.chip.Chip
import com.google.android.material.tabs.TabLayout
import java.util.LinkedHashMap

class MainActivity : AppCompatActivity(), MonitorService.MonitorListener {
    private lateinit var binding: ActivityMainBinding
    private var service: MonitorService? = null
    private var currentTab = Tab.LIVE

    private val liveBuffer = StringBuilder()
    private val filteredBuffer = StringBuilder()
    private val dumpsysBuffer = StringBuilder()
    private val lastSensorValues = LinkedHashMap<String, String>()

    private enum class Tab { LIVE, FILTERED, DUMPSYS }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val local = binder as MonitorService.LocalBinder
            service = local.service()
            service?.setListener(this@MainActivity)
            val mode = ShellAccess.detect()
            onAccessMode(mode, ShellAccess.describe(mode))
            if (service?.isMonitoring() == true) {
                setUiRunning(true)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service?.setListener(null)
            service = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.accessText.text = getString(R.string.hint_root) + "\n" + getString(R.string.hint_safety)

        setupTabs()
        setupChips()
        requestNotificationIfNeeded()

        binding.startButton.setOnClickListener {
            MonitorService.start(this)
            bindService(
                Intent(this, MonitorService::class.java),
                connection,
                Context.BIND_AUTO_CREATE,
            )
            setUiRunning(true)
        }

        binding.stopButton.setOnClickListener {
            MonitorService.stop(this)
            setUiRunning(false)
        }

        binding.clearButton.setOnClickListener {
            liveBuffer.clear()
            filteredBuffer.clear()
            dumpsysBuffer.clear()
            lastSensorValues.clear()
            refreshChips()
            refreshLogView()
        }

        binding.shareButton.setOnClickListener { shareSession() }

        binding.keepScreenOnSwitch.setOnCheckedChangeListener { _, checked ->
            if (checked) {
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        val mode = ShellAccess.detect()
        binding.statusText.text = ShellAccess.describe(mode)

        bindService(Intent(this, MonitorService::class.java), connection, Context.BIND_AUTO_CREATE)
    }

    override fun onDestroy() {
        service?.setListener(null)
        if (service != null) unbindService(connection)
        super.onDestroy()
    }

    private fun setupTabs() {
        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.tab_live))
        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.tab_all_log))
        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.tab_dumpsys))
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTab = when (tab?.position) {
                    1 -> Tab.FILTERED
                    2 -> Tab.DUMPSYS
                    else -> Tab.LIVE
                }
                refreshLogView()
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
            override fun onTabReselected(tab: TabLayout.Tab?) = Unit
        })
    }

    private fun setupChips() {
        AaSensorPatterns.sensorKinds.forEach { kind ->
            lastSensorValues[kind.label] = "—"
        }
        refreshChips()
    }

    private fun refreshChips() {
        binding.sensorChips.removeAllViews()
        lastSensorValues.forEach { (label, value) ->
            val chip = Chip(this).apply {
                text = "$label: $value"
                isClickable = false
            }
            binding.sensorChips.addView(chip)
        }
    }

    private fun requestNotificationIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun setUiRunning(running: Boolean) {
        binding.startButton.isEnabled = !running
        binding.stopButton.isEnabled = running
        binding.statusText.text = if (running) getString(R.string.status_running) else getString(R.string.status_idle)
    }

    override fun onAccessMode(mode: AccessMode, description: String) {
        runOnUiThread {
            binding.statusText.text = description
        }
    }

    override fun onLogLine(line: String, highlight: Boolean, kindLabel: String?) {
        runOnUiThread {
            if (highlight) {
                appendWithLimit(liveBuffer, line)
                if (kindLabel != null) {
                    lastSensorValues[kindLabel] = summarizeValue(line)
                    refreshChips()
                }
            }
            appendWithLimit(filteredBuffer, line)
            refreshLogView()
        }
    }

    override fun onDumpsysSnapshot(text: String) {
        runOnUiThread {
            dumpsysBuffer.clear()
            dumpsysBuffer.append(text)
            if (currentTab == Tab.DUMPSYS) refreshLogView()
        }
    }

    override fun onStatus(message: String) {
        runOnUiThread {
            binding.statusText.text = message
            if (message == "Stopped") setUiRunning(false)
        }
    }

    private fun summarizeValue(line: String): String {
        val trimmed = line.take(120)
        val idx = trimmed.indexOf(':')
        return if (idx in 0 until trimmed.length - 1) {
            trimmed.substring(idx + 1).trim().take(40)
        } else {
            trimmed.take(40)
        }
    }

    private fun appendWithLimit(buffer: StringBuilder, line: String) {
        buffer.appendLine(line)
        val maxChars = 80_000
        if (buffer.length > maxChars) {
            buffer.delete(0, buffer.length - maxChars)
        }
    }

    private fun refreshLogView() {
        binding.logText.text = when (currentTab) {
            Tab.LIVE -> if (liveBuffer.isEmpty()) "(waiting for matching log lines…)" else liveBuffer.toString()
            Tab.FILTERED -> if (filteredBuffer.isEmpty()) "(no filtered lines yet)" else filteredBuffer.toString()
            Tab.DUMPSYS -> if (dumpsysBuffer.isEmpty()) "(waiting for dumpsys…)" else dumpsysBuffer.toString()
        }
        binding.logScroll.post { binding.logScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun shareSession() {
        val file = service?.getSessionFile()
        if (file == null || !file.exists()) {
            Toast.makeText(this, "Start monitoring first to create a session file", Toast.LENGTH_SHORT).show()
            return
        }
        val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Share session log"))
    }
}