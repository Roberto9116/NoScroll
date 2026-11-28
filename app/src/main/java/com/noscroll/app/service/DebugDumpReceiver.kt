package com.noscroll.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Diagnostic-only receiver. Protected by android.permission.DUMP, so only adb shell/root can
 * trigger it. It logs view IDs, classes and bounds of the current accessibility root; it never
 * logs text or video content.
 */
class DebugDumpReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION) return
        Log.i("NoScrollDump", "requested")
        ShortsAccessibilityService.dumpActiveRoot("adb")
    }

    companion object {
        const val ACTION = "com.noscroll.app.DEBUG_DUMP"
    }
}
