package com.noscroll.app.util

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.noscroll.app.service.ShortsAccessibilityService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object YouTubePackages {
    const val STOCK = "com.google.android.youtube"
    const val REVANCED = "app.revanced.android.youtube"
    const val MORPHE = "app.morphe.android.youtube"
    val all = setOf(STOCK, REVANCED, MORPHE)
}

object AccessibilityUtils {

    fun isServiceEnabled(context: Context): Boolean {
        val master = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED,
            0
        ) == 1
        if (!master) return false

        val expected = ComponentName(context, ShortsAccessibilityService::class.java)
        val manager = context.getSystemService(AccessibilityManager::class.java)
        val viaManager = manager
            ?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            ?.any { info ->
                val serviceInfo = info.resolveInfo?.serviceInfo
                serviceInfo?.packageName == expected.packageName &&
                    serviceInfo.name?.endsWith("ShortsAccessibilityService") == true
            } == true
        if (viaManager) return true

        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val short = expected.flattenToShortString()
        val full = expected.flattenToString()
        return enabled.split(':').any { entry ->
            entry.equals(short, ignoreCase = true) ||
                entry.equals(full, ignoreCase = true) ||
                (entry.contains(expected.packageName) &&
                    entry.contains("ShortsAccessibilityService"))
        }
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean =
        try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

    fun openAccessibilitySettings(context: Context) {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /**
     * AOSP has a hidden-but-public action for the detail page of one service.
     * Samsung often honors it; if it doesn't, fall back to the generic Accessibility list.
     */
    fun openAccessibilityServiceDetails(context: Context): Boolean {
        val component = ComponentName(context, ShortsAccessibilityService::class.java)
        val detail = Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS").apply {
            putExtra(Intent.EXTRA_COMPONENT_NAME, component.flattenToString())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(detail)
            return true
        } catch (_: ActivityNotFoundException) {
            // Samsung/older Settings doesn't expose the details action.
        } catch (_: SecurityException) {
            // Some OEMs treat the hidden action as privileged.
        }
        return try {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openAppDetails(context: Context) {
        context.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openBatterySettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

}

object Formatters {
    fun duration(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0)
        val minutes = safe / 60
        if (minutes < 60L) return "${minutes}m"
        val hours = minutes / 60
        val rest = minutes % 60
        return if (rest == 0L) "${hours}h" else "${hours}h ${rest}m"
    }

    fun durationLong(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0)
        val minutes = safe / 60
        val rest = safe % 60
        return if (minutes < 60L) "${minutes}m ${rest}s" else duration(safe)
    }

    fun time(timestamp: Long): String =
        SimpleDateFormat("HH:mm", Locale.ITALY).format(Date(timestamp))

    fun dateTime(timestamp: Long): String =
        SimpleDateFormat("dd/MM HH:mm", Locale.ITALY).format(Date(timestamp))
}
