package com.noscroll.app.service

import android.os.SystemClock

class SessionTracker {
    var isActive: Boolean = false
        private set
    private var misses = 0

    fun onShortsVisible() {
        isActive = true
        misses = 0
    }

    /** Returns true when the session just ended. */
    fun onShortsMissing(): Boolean {
        if (!isActive) return false
        misses++
        if (misses >= 2) {
            isActive = false
            misses = 0
            return true
        }
        return false
    }

    fun reset() {
        isActive = false
        misses = 0
    }

    fun elapsedMs(): Long = if (isActive) SystemClock.elapsedRealtime() else 0L
}
