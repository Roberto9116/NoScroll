package com.noscroll.app.service

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ServiceHealthState(
    val connected: Boolean = false,
    val lastHeartbeatAt: Long = 0L,
    val lastScanAt: Long = 0L,
    val lastDetectionAt: Long = 0L,
    val lastBlockAt: Long = 0L,
    val watchdogTicks: Long = 0L,
    val lastLeaveStep: Int = 0,
    val lastLeaveSuccess: Boolean? = null,
    val healCount: Int = 0,
    val lastHealAt: Long = 0L
) {
    fun isAlive(maxAgeMs: Long = 10_000L, now: Long = System.currentTimeMillis()): Boolean =
        connected && lastHeartbeatAt > 0L && now - lastHeartbeatAt in 0..maxAgeMs
}

/**
 * Live state of the AccessibilityService plus a persisted heartbeat.
 *
 * The heartbeat is what tells the difference between "the toggle is on" and "the service is
 * actually running". HyperOS can leave the toggle on while the service is not bound.
 */
object ServiceHealth {

    private const val PREFS = "noscroll_health"
    private const val HEARTBEAT_PERSIST_MS = 5_000L

    private var prefs: SharedPreferences? = null
    private val _state = MutableStateFlow(ServiceHealthState())
    val state: StateFlow<ServiceHealthState> = _state.asStateFlow()

    @Volatile
    private var lastPersistAt = 0L

    fun init(context: Context) {
        if (prefs != null) return
        val stored = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = stored
        _state.value = ServiceHealthState(
            connected = false,
            lastHeartbeatAt = stored.getLong("last_heartbeat", 0L),
            lastScanAt = stored.getLong("last_scan", 0L),
            lastDetectionAt = stored.getLong("last_detection", 0L),
            lastBlockAt = stored.getLong("last_block", 0L),
            watchdogTicks = stored.getLong("watchdog_ticks", 0L),
            lastLeaveStep = stored.getInt("last_leave_step", 0),
            lastLeaveSuccess = if (stored.contains("last_leave_success")) {
                stored.getBoolean("last_leave_success", false)
            } else {
                null
            },
            healCount = stored.getInt("heal_count", 0),
            lastHealAt = stored.getLong("last_heal", 0L)
        )
    }

    fun isAlive(maxAgeMs: Long = 10_000L): Boolean = _state.value.isAlive(maxAgeMs)

    fun onConnected() = update(force = true) {
        it.copy(connected = true, lastHeartbeatAt = System.currentTimeMillis())
    }

    fun onHeartbeat() = update(force = false) {
        it.copy(connected = true, lastHeartbeatAt = System.currentTimeMillis())
    }

    fun onDisconnected() = update(force = true) {
        it.copy(connected = false)
    }

    fun onWatchdogTick() = update(force = false) {
        it.copy(watchdogTicks = it.watchdogTicks + 1L)
    }

    fun onScan(detected: Boolean) = update(force = false) {
        val now = System.currentTimeMillis()
        if (detected) {
            it.copy(lastScanAt = now, lastDetectionAt = now)
        } else {
            it.copy(lastScanAt = now)
        }
    }

    fun onBlockAttempt(accepted: Boolean) = update(force = accepted) {
        if (accepted) it.copy(lastBlockAt = System.currentTimeMillis()) else it
    }

    fun onLeaveStep(step: Int) = update(force = false) {
        it.copy(lastLeaveStep = step)
    }

    fun onLeaveResult(success: Boolean) = update(force = true) {
        it.copy(lastLeaveSuccess = success, lastLeaveStep = 0)
    }

    fun onHeal() = update(force = true) {
        it.copy(
            healCount = it.healCount + 1,
            lastHealAt = System.currentTimeMillis()
        )
    }

    private fun update(
        force: Boolean,
        transform: (ServiceHealthState) -> ServiceHealthState
    ) {
        val next = transform(_state.value)
        _state.value = next
        val now = System.currentTimeMillis()
        if (!force && now - lastPersistAt < HEARTBEAT_PERSIST_MS) return
        lastPersistAt = now
        prefs?.edit()
            ?.putBoolean("connected", next.connected)
            ?.putLong("last_heartbeat", next.lastHeartbeatAt)
            ?.putLong("last_scan", next.lastScanAt)
            ?.putLong("last_detection", next.lastDetectionAt)
            ?.putLong("last_block", next.lastBlockAt)
            ?.putLong("watchdog_ticks", next.watchdogTicks)
            ?.putInt("last_leave_step", next.lastLeaveStep)
            ?.putBoolean("last_leave_success", next.lastLeaveSuccess ?: false)
            ?.putInt("heal_count", next.healCount)
            ?.putLong("last_heal", next.lastHealAt)
            ?.apply()
    }
}
