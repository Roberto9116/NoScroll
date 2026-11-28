package com.noscroll.app.service

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings
import android.util.Log

/**
 * Best-effort self-healing for the Accessibility toggle.
 *
 * Two different failures are handled:
 * 1. the component is missing from ENABLED_ACCESSIBILITY_SERVICES, or the master
 *    ACCESSIBILITY_ENABLED flag is off;
 * 2. the component is still listed but the service is not running (crash state, HyperOS
 *    cleanup, force-stop). In that case the component is removed and added back so that
 *    AccessibilityManagerService performs a fresh bind.
 *
 * Without WRITE_SECURE_SETTINGS this class is a no-op and the UI must guide the user.
 */
object AccessibilityHealer {

    private const val TAG = "NoScrollHeal"
    private const val HEAL_COOLDOWN_MS = 8_000L
    private const val REBIND_GAP_MS = 700L

    private val lock = Any()
    private var lastHealAt = 0L

    fun canWrite(context: Context): Boolean =
        context.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    fun isMasterEnabled(context: Context): Boolean =
        runCatching {
            Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.ACCESSIBILITY_ENABLED,
                0
            ) == 1
        }.getOrDefault(false)

    fun isComponentListed(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        return entries(enabled).any { isOurEntry(context, it) }
    }

    fun ensureEnabled(context: Context): Boolean {
        if (!canWrite(context)) return false
        return try {
            val current = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            val list = entries(current).toMutableList()
            if (list.none { isOurEntry(context, it) }) {
                list.add(ComponentName(context, ShortsAccessibilityService::class.java).flattenToString())
                Settings.Secure.putString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    list.joinToString(":")
                )
            }
            if (!isMasterEnabled(context)) {
                Settings.Secure.putInt(
                    context.contentResolver,
                    Settings.Secure.ACCESSIBILITY_ENABLED,
                    1
                )
            }
            val now = isMasterEnabled(context) && isComponentListed(context)
            Log.d(TAG, "ensureEnabled: $now")
            now
        } catch (t: Throwable) {
            Log.w(TAG, "ensureEnabled failed", t)
            false
        }
    }

    /**
     * Called when the app comes to the foreground or by the periodic heal job.
     * It checks the live heartbeat, not only the settings toggle.
     */
    fun ensureAlive(context: Context): Boolean {
        if (!canWrite(context)) return false
        if (!isComponentListed(context) || !isMasterEnabled(context)) {
            return ensureEnabled(context)
        }
        // While the screen is off the watchdog is paused, so a stale heartbeat is normal.
        // Do not toggle the service in the dark: it would only create churn.
        val power = context.getSystemService(PowerManager::class.java)
        if (power?.isInteractive == false) return true
        if (ServiceHealth.isAlive()) return true
        return rebind(context)
    }

    /**
     * Blocking variant for JobService / background threads.
     */
    fun ensureAliveBlocking(context: Context): Boolean = ensureAlive(context)

    private fun rebind(context: Context): Boolean {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            if (now - lastHealAt < HEAL_COOLDOWN_MS) return false
            lastHealAt = now
            return try {
                val component = ComponentName(
                    context,
                    ShortsAccessibilityService::class.java
                )
                val full = component.flattenToString()
                val current = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                ).orEmpty()
                val without = entries(current).filterNot { isOurEntry(context, it) }
                Settings.Secure.putString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    without.joinToString(":")
                )
                Settings.Secure.putInt(
                    context.contentResolver,
                    Settings.Secure.ACCESSIBILITY_ENABLED,
                    1
                )
                Log.i(TAG, "rebind: component removed, waiting ${REBIND_GAP_MS}ms")
                Thread.sleep(REBIND_GAP_MS)
                val restored = (without + full).joinToString(":")
                Settings.Secure.putString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    restored
                )
                Settings.Secure.putInt(
                    context.contentResolver,
                    Settings.Secure.ACCESSIBILITY_ENABLED,
                    1
                )
                ServiceHealth.onHeal()
                Log.i(TAG, "rebind: component restored")
                isMasterEnabled(context) && isComponentListed(context)
            } catch (t: Throwable) {
                Log.w(TAG, "rebind failed", t)
                false
            }
        }
    }

    private fun entries(raw: String): List<String> =
        raw.split(':').filter { it.isNotBlank() }

    private fun isOurEntry(context: Context, entry: String): Boolean {
        val short = ComponentName(
            context,
            ShortsAccessibilityService::class.java
        ).flattenToShortString()
        val full = ComponentName(
            context,
            ShortsAccessibilityService::class.java
        ).flattenToString()
        return entry.equals(short, true) ||
            entry.equals(full, true) ||
            (entry.contains(context.packageName) &&
                entry.contains("ShortsAccessibilityService"))
    }
}
