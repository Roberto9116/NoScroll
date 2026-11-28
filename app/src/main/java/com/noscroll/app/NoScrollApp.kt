package com.noscroll.app

import android.app.Application
import com.noscroll.app.data.AppGraph
import com.noscroll.app.service.AccessibilityHealer
import com.noscroll.app.service.HealScheduler
import com.noscroll.app.service.ServiceHealth

class NoScrollApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
        ServiceHealth.init(this)
        AccessibilityHealer.ensureEnabled(this)
        HealScheduler.schedule(this)
    }
}
