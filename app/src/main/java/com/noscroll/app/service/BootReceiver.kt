package com.noscroll.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.noscroll.app.data.AppGraph

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Log.d("NoScrollHeal", "boot/update: ${intent?.action}")
        AccessibilityHealer.ensureEnabled(context)
        HealScheduler.schedule(context)
        ProtectionGuardService.sync(context, AppGraph.settings.get().enabled)
    }
}
