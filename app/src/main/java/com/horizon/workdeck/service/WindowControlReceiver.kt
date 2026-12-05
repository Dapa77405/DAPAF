package com.horizon.workdeck.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class WindowControlReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        FloatingWindowService.sendCommand(context, action)
    }
}
