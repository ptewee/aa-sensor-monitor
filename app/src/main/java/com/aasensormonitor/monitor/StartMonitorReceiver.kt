package com.aasensormonitor.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Reserved for notification actions if expanded later. */
class StartMonitorReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            MonitorService.ACTION_STOP -> MonitorService.stop(context)
        }
    }
}