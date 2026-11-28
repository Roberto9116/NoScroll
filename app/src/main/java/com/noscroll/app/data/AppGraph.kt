package com.noscroll.app.data

import android.content.Context
import com.noscroll.app.NoScrollApp

object AppGraph {
    lateinit var settings: SettingsRepository
        private set
    lateinit var stats: StatsRepository
        private set

    fun init(context: Context) {
        if (::settings.isInitialized) return
        settings = SettingsRepository(context.applicationContext)
        stats = StatsRepository(context.applicationContext)
    }

    fun initFromApp(app: NoScrollApp) = init(app)
}
