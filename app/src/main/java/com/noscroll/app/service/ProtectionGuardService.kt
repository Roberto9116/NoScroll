package com.noscroll.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.noscroll.app.MainActivity
import com.noscroll.app.R
import com.noscroll.app.data.AppGraph
import com.noscroll.app.util.Localization
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Keeps the app process in the foreground so HyperOS does not kill the AccessibilityService when
 * the user removes NoScroll from the recent apps list. It also acts as a small health watchdog:
 * if the accessibility service died but the process is still alive, it rebinds it.
 */
class ProtectionGuardService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())

    private val healthCheck = object : Runnable {
        override fun run() {
            if (!AppGraph.settings.get().enabled) {
                stopSelf()
                return
            }
            scope.launch(Dispatchers.IO) {
                runCatching { AccessibilityHealer.ensureAlive(applicationContext) }
            }
            handler.postDelayed(this, HEALTH_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startInForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startInForeground()
        handler.removeCallbacks(healthCheck)
        handler.postDelayed(healthCheck, FIRST_CHECK_DELAY_MS)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        Log.i(TAG, "Task removed, guard stays alive")
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        scope.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        Log.i(TAG, "Guard destroyed")
        super.onDestroy()
    }

    private fun startInForeground() {
        runCatching {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            Log.w(TAG, "startForeground failed", it)
        }
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val language = AppGraph.settings.get().language
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_noscroll)
            .setContentTitle(Localization.tr(language, "NoScroll attivo"))
            .setContentText(Localization.tr(language, "Blocco social in esecuzione"))
            .setContentIntent(open)
            .setOngoing(true)
            .setShowWhen(false)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val language = AppGraph.settings.get().language
        val channel = NotificationChannel(
            CHANNEL_ID,
            Localization.tr(language, "Protezione NoScroll"),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = Localization.tr(language, "Mantiene attivo il blocco dei social")
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "NoScrollGuard"
        private const val CHANNEL_ID = "noscroll_protection"
        private const val NOTIFICATION_ID = 20052
        private const val FIRST_CHECK_DELAY_MS = 4_000L
        private const val HEALTH_INTERVAL_MS = 20_000L

        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, ProtectionGuardService::class.java)
                )
            }.onFailure {
                Log.w(TAG, "start failed", it)
            }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, ProtectionGuardService::class.java)) }
        }

        fun sync(context: Context, enabled: Boolean) {
            if (enabled) start(context) else stop(context)
        }
    }
}
