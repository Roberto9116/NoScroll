package com.noscroll.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.noscroll.app.data.AppGraph
import com.noscroll.app.service.AccessibilityHealer
import com.noscroll.app.service.ProtectionGuardService
import com.noscroll.app.ui.NoScrollRoot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AccessibilityHealer.ensureEnabled(this)
        ProtectionGuardService.sync(this, AppGraph.settings.get().enabled)
        requestNotificationPermission()
        setContent {
            NoScrollRoot()
        }
    }

    override fun onResume() {
        super.onResume()
        ProtectionGuardService.sync(this, AppGraph.settings.get().enabled)
        lifecycleScope.launch {
            // Give the system a moment to bind a healthy service before forcing a rebind.
            delay(1_500L)
            withContext(Dispatchers.IO) {
                AccessibilityHealer.ensureAlive(applicationContext)
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        requestPermissions(
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            NOTIFICATION_PERMISSION_REQUEST
        )
    }

    companion object {
        private const val NOTIFICATION_PERMISSION_REQUEST = 1001
    }
}
